package com.example.zenonotes.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Manages local storage, fast LRU-cached decoding, soft ambient blur generation,
 * and native FileProvider sharing for custom note background images.
 */
object NoteBackgroundManager {
    private const val BACKGROUNDS_DIR = "note_backgrounds"
    private const val MAX_SAVED_DIMENSION = 1440

    private val bitmapCache = object : LruCache<String, ImageBitmap>(24) {}

    private fun backgroundsDir(context: Context): File =
        File(context.filesDir, BACKGROUNDS_DIR).apply { mkdirs() }

    suspend fun savePickedBackground(
        context: Context,
        noteId: String,
        sourceUri: Uri,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmapFromUri(context, sourceUri, MAX_SAVED_DIMENSION)
                ?: error("Unable to decode selected image.")
            val safeId = noteId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val outputFile = File(backgroundsDir(context), "${safeId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bitmap.recycle()
            outputFile.absolutePath
        }
    }

    suspend fun deleteBackgroundFileIfUnused(context: Context, path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        evictFromCache(path)
        runCatching {
            val file = File(path)
            val dir = backgroundsDir(context).canonicalFile
            if (file.exists() && file.canonicalFile.parentFile == dir) {
                file.delete()
            }
        }
    }

    fun evictFromCache(path: String) {
        bitmapCache.remove("card:$path")
        bitmapCache.remove("thumb:$path")
        bitmapCache.remove("ambient:$path")
    }

    suspend fun loadCardBitmap(
        context: Context,
        pathOrUri: String?,
        thumbnail: Boolean = false,
    ): ImageBitmap? {
        if (pathOrUri.isNullOrBlank()) return null
        val cacheKey = "${if (thumbnail) "thumb" else "card"}:$pathOrUri"
        bitmapCache.get(cacheKey)?.let { return it }

        val maxDim = if (thumbnail) 520 else 1280
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                decodeBitmapFromPathOrUri(context, pathOrUri, maxDim)?.asImageBitmap()
            }.getOrNull()
        }
        if (decoded != null) {
            bitmapCache.put(cacheKey, decoded)
        }
        return decoded
    }

    suspend fun loadAmbientBlurredBitmap(
        context: Context,
        pathOrUri: String?,
    ): ImageBitmap? {
        if (pathOrUri.isNullOrBlank()) return null
        val cacheKey = "ambient:$pathOrUri"
        bitmapCache.get(cacheKey)?.let { return it }

        val blurred = withContext(Dispatchers.IO) {
            runCatching {
                val tiny = decodeBitmapFromPathOrUri(context, pathOrUri, 96) ?: return@runCatching null
                val soft = fastBoxBlur(tiny, radius = 8, passes = 3)
                if (soft !== tiny) tiny.recycle()
                soft.asImageBitmap()
            }.getOrNull()
        }
        if (blurred != null) {
            bitmapCache.put(cacheKey, blurred)
        }
        return blurred
    }

    fun buildShareIntent(
        context: Context,
        title: String,
        content: String,
        backgroundPath: String?,
    ): Intent? {
        val trimmedTitle = title.trim()
        val trimmedContent = content.trim()
        val combinedText = buildString {
            if (trimmedTitle.isNotEmpty()) {
                append(trimmedTitle)
                if (trimmedContent.isNotEmpty()) append("\n\n")
            }
            if (trimmedContent.isNotEmpty()) {
                append(trimmedContent)
            }
        }

        val bgFile = backgroundPath?.let { File(it) }?.takeIf { it.exists() && it.isFile }
        if (combinedText.isEmpty() && bgFile == null) {
            return null
        }

        val shareIntent = if (bgFile != null) {
            val contentUri = runCatching {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    bgFile,
                )
            }.getOrNull()

            if (contentUri != null) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    if (trimmedTitle.isNotEmpty()) {
                        putExtra(Intent.EXTRA_SUBJECT, trimmedTitle)
                    }
                    if (combinedText.isNotEmpty()) {
                        putExtra(Intent.EXTRA_TEXT, combinedText)
                    }
                    clipData = ClipData.newUri(context.contentResolver, "Note background", contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                createTextShareIntent(trimmedTitle, combinedText)
            }
        } else {
            createTextShareIntent(trimmedTitle, combinedText)
        }

        return Intent.createChooser(shareIntent, "Share note")
    }

    private fun createTextShareIntent(title: String, combinedText: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            if (title.isNotEmpty()) {
                putExtra(Intent.EXTRA_SUBJECT, title)
            }
            putExtra(Intent.EXTRA_TEXT, combinedText)
        }

    private fun decodeBitmapFromPathOrUri(
        context: Context,
        pathOrUri: String,
        maxDimension: Int,
    ): Bitmap? {
        val file = File(pathOrUri)
        if (file.exists() && file.isFile) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            return scaleDownIfNeeded(raw, maxDimension)
        }
        return runCatching {
            decodeScaledBitmapFromUri(context, Uri.parse(pathOrUri), maxDimension)
        }.getOrNull()
    }

    private fun decodeScaledBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int,
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val longest = max(width, height)
                if (longest > maxDimension && longest > 0) {
                    val scale = maxDimension.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (width * scale).roundToInt().coerceAtLeast(1),
                        (height * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null
        return scaleDownIfNeeded(raw, maxDimension)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var longest = max(width, height)
        while (longest / 2 >= maxDim) {
            inSampleSize *= 2
            longest /= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim || longest <= 0) return bitmap
        val scale = maxDim.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    /**
     * Fast separable multi-pass box blur on a tiny downsampled bitmap (~96px).
     * Approximates a lush Gaussian ambient glow on all Android API levels in < 2ms.
     */
    private fun fastBoxBlur(source: Bitmap, radius: Int, passes: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width < 2 || height < 2 || radius <= 0) return source

        val safeRadius = min(radius, min(width, height) - 1).coerceAtLeast(1)
        val pixels = IntArray(width * height)
        val temp = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)

        val window = safeRadius * 2 + 1
        repeat(passes) {
            // Horizontal pass
            for (y in 0 until height) {
                val rowOffset = y * width
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (i in -safeRadius..safeRadius) {
                    val px = pixels[rowOffset + i.coerceIn(0, width - 1)]
                    sumR += (px shr 16) and 0xFF
                    sumG += (px shr 8) and 0xFF
                    sumB += px and 0xFF
                }
                for (x in 0 until width) {
                    temp[rowOffset + x] = (0xFF shl 24) or
                        ((sumR / window) shl 16) or
                        ((sumG / window) shl 8) or
                        (sumB / window)

                    val removePx = pixels[rowOffset + (x - safeRadius).coerceIn(0, width - 1)]
                    val addPx = pixels[rowOffset + (x + safeRadius + 1).coerceIn(0, width - 1)]
                    sumR += ((addPx shr 16) and 0xFF) - ((removePx shr 16) and 0xFF)
                    sumG += ((addPx shr 8) and 0xFF) - ((removePx shr 8) and 0xFF)
                    sumB += (addPx and 0xFF) - (removePx and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until width) {
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (i in -safeRadius..safeRadius) {
                    val px = temp[i.coerceIn(0, height - 1) * width + x]
                    sumR += (px shr 16) and 0xFF
                    sumG += (px shr 8) and 0xFF
                    sumB += px and 0xFF
                }
                for (y in 0 until height) {
                    pixels[y * width + x] = (0xFF shl 24) or
                        ((sumR / window) shl 16) or
                        ((sumG / window) shl 8) or
                        (sumB / window)

                    val removePx = temp[(y - safeRadius).coerceIn(0, height - 1) * width + x]
                    val addPx = temp[(y + safeRadius + 1).coerceIn(0, height - 1) * width + x]
                    sumR += ((addPx shr 16) and 0xFF) - ((removePx shr 16) and 0xFF)
                    sumG += ((addPx shr 8) and 0xFF) - ((removePx shr 8) and 0xFF)
                    sumB += (addPx and 0xFF) - (removePx and 0xFF)
                }
            }
        }

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, width, 0, 0, width, height)
        return out
    }
}
