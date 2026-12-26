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
