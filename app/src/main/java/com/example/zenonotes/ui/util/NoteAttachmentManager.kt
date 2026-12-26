package com.example.zenonotes.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.zenonotes.data.local.AttachmentType
import com.example.zenonotes.data.local.NoteAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Handles local persistence for inline note attachments: picked photos, camera captures,
 * exported sketch PNGs, and copied audio files with duration/display-name metadata.
 */
object NoteAttachmentManager {
    private const val ATTACHMENTS_DIR = "note_attachments"
    private const val CAMERA_CACHE_DIR = "camera_captures"
    private const val MAX_IMAGE_DIMENSION = 1600

    private fun attachmentsDir(context: Context): File =
        File(context.filesDir, ATTACHMENTS_DIR).apply { mkdirs() }

    private fun cameraCacheDir(context: Context): File =
        File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }

    private fun sanitizeId(noteId: String): String =
        noteId.ifBlank { "draft" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    fun createCameraCaptureTarget(context: Context, noteId: String): Pair<File, Uri> {
        val file = File(
            cameraCacheDir(context),
            "cam_${sanitizeId(noteId)}_${System.currentTimeMillis()}.jpg",
        )
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return file to uri
    }

    suspend fun savePickedImage(
        context: Context,
        noteId: String,
        sourceUri: Uri,
    ): Result<NoteAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(context, sourceUri, MAX_IMAGE_DIMENSION)
                ?: error("Unable to decode selected image.")
            val width = bitmap.width
            val height = bitmap.height
            val file = File(
                attachmentsDir(context),
                "img_${sanitizeId(noteId)}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg",
            )
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bitmap.recycle()
            NoteAttachment(
                type = AttachmentType.IMAGE,
                filePath = file.absolutePath,
                displayName = queryDisplayName(context, sourceUri).ifBlank { "Image" },
                width = width,
                height = height,
            )
        }
    }

    suspend fun finalizeCameraCapture(
        context: Context,
        noteId: String,
        tempFile: File,
    ): Result<NoteAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            if (!tempFile.exists() || tempFile.length() == 0L) {
                error("Camera photo was not captured.")
            }
            val uri = Uri.fromFile(tempFile)
            val bitmap = decodeScaledBitmap(context, uri, MAX_IMAGE_DIMENSION)
                ?: BitmapFactory.decodeFile(tempFile.absolutePath)
                ?: error("Unable to decode camera photo.")
            val width = bitmap.width
            val height = bitmap.height
            val outputFile = File(
                attachmentsDir(context),
                "cam_${sanitizeId(noteId)}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg",
            )
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bitmap.recycle()
            runCatching { tempFile.delete() }
            NoteAttachment(
                type = AttachmentType.IMAGE,
                filePath = outputFile.absolutePath,
                displayName = "Camera photo",
                width = width,
                height = height,
            )
        }
    }

    suspend fun saveSketchBitmap(
        context: Context,
        noteId: String,
        bitmap: Bitmap,
    ): Result<NoteAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val width = bitmap.width
            val height = bitmap.height
            val outputFile = File(
                attachmentsDir(context),
                "sketch_${sanitizeId(noteId)}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png",
            )
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            NoteAttachment(
                type = AttachmentType.SKETCH,
                filePath = outputFile.absolutePath,
                displayName = "Sketch",
                width = width,
                height = height,
            )
        }
    }

    suspend fun savePickedAudio(
        context: Context,
        noteId: String,
        sourceUri: Uri,
    ): Result<NoteAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = queryDisplayName(context, sourceUri).ifBlank { "Audio recording" }
            val ext = rawName.substringAfterLast('.', missingDelimiterValue = "m4a")
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]"), "")
                .ifBlank { "m4a" }
                .take(5)
            val outputFile = File(
                attachmentsDir(context),
                "audio_${sanitizeId(noteId)}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext",
            )
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outputFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to read selected audio file.")

            val durationMs = extractAudioDurationMs(outputFile.absolutePath)
            val cleanName = rawName.substringBeforeLast('.').ifBlank { rawName }
            NoteAttachment(
                type = AttachmentType.AUDIO,
                filePath = outputFile.absolutePath,
                displayName = cleanName,
                durationMs = durationMs,
            )
        }
    }

    suspend fun deleteAttachmentFile(context: Context, filePath: String?) = withContext(Dispatchers.IO) {
        if (filePath.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(filePath)
            val dir = attachmentsDir(context).canonicalFile
            if (file.exists() && file.canonicalFile.parentFile == dir) {
                file.delete()
            }
        }
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    private fun extractAudioDurationMs(filePath: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (col >= 0) cursor.getString(col).orEmpty() else ""
                    } else {
                        ""
                    }
                }
                .orEmpty()
        }.getOrDefault("")
    }

    private fun decodeScaledBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int,
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val longest = max(w, h)
                if (longest > maxDimension && longest > 0) {
                    val scale = maxDimension.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).roundToInt().coerceAtLeast(1),
                        (h * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        var longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / 2 >= maxDimension) {
            sampleSize *= 2
            longest /= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val rawLongest = max(raw.width, raw.height)
        if (rawLongest <= maxDimension || rawLongest <= 0) return raw
        val scale = maxDimension.toFloat() / rawLongest.toFloat()
        val scaled = Bitmap.createScaledBitmap(
            raw,
            (raw.width * scale).roundToInt().coerceAtLeast(1),
            (raw.height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== raw) raw.recycle()
        return scaled
    }
}
