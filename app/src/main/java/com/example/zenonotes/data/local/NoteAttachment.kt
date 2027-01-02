package com.example.zenonotes.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
enum class AttachmentType {
    IMAGE,
    SKETCH,
    AUDIO,
}

@Serializable
data class NoteAttachment(
    val id: String = UUID.randomUUID().toString(),
    val type: AttachmentType,
    val filePath: String,
    val displayName: String = "",
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * Character offset inside `NoteEntity.content` where this attachment is anchored inline.
     * `-1` denotes a legacy attachment saved before inline positioning (resolves to end of content).
     */
    val anchorOffset: Int = -1,
    /**
     * Deterministic ordering among attachments that share the exact same [anchorOffset].
     */
    val anchorOrder: Int = 0,
    /**
     * In Horizontal paged mode, disambiguates an attachment anchored right at the boundary
     * between page `i` and page `i + 1`: `true` keeps it at the bottom of page `i`, while
     * `false` places it at the top of page `i + 1`.
     */
    val preferPreviousPage: Boolean = false,
    /**
     * In Horizontal paged mode, `true` when the user has written text on the single trailing line
     * directly below an end-of-page pinned attachment ([preferPreviousPage] == true), so that
     * single visual line stays on the attachment's page while any subsequent line overflows to
     * the next page.
     */
    val hasTrailingLineOnPage: Boolean = false,
)

object NoteAttachmentCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(rawJson: String?): List<NoteAttachment> {
        if (rawJson.isNullOrBlank() || rawJson == "[]") return emptyList()
        return runCatching {
            json.decodeFromString<List<NoteAttachment>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun encode(attachments: List<NoteAttachment>): String {
        if (attachments.isEmpty()) return "[]"
        return json.encodeToString(attachments)
    }
}
