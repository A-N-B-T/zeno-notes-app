package com.example.zenonotes.data.backup

import com.example.zenonotes.data.local.ChecklistCodec
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.NoteEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class BackupNoteDto(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val colorKey: String = "default",
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val backgroundUri: String? = null,
    val attachmentsJson: String = "[]",
    val formattingJson: String = "[]",
    val checklist: List<ChecklistItem> = emptyList(),
    val checklistJson: String = "[]",
)

@Serializable
data class NotesBackupPayload(
    val app: String = "Zeno",
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val notes: List<BackupNoteDto> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

object NotesBackupManager {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportToJson(notes: List<NoteEntity>, exportedAt: Long = System.currentTimeMillis()): String {
        val payload = NotesBackupPayload(
            app = "Zeno",
            schemaVersion = NotesBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAt = exportedAt,
            notes = notes.map { note ->
                BackupNoteDto(
                    id = note.id,
                    title = note.title,
                    content = note.content,
                    colorKey = note.colorKey,
                    isPinned = note.isPinned,
                    sortOrder = note.sortOrder,
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt,
                    backgroundUri = note.backgroundUri,
                    attachmentsJson = note.attachmentsJson,
                    formattingJson = note.formattingJson,
                    checklist = note.checklistItems,
                    checklistJson = note.checklistJson,
                )
            },
        )
        return json.encodeToString(payload)
    }

    fun parseFromJson(rawJson: String, now: Long = System.currentTimeMillis()): Result<List<NoteEntity>> {
        return runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) {
                throw IllegalArgumentException("Backup file is empty.")
            }
            val dtos: List<BackupNoteDto> = if (trimmed.startsWith("[")) {
                json.decodeFromString<List<BackupNoteDto>>(trimmed)
            } else {
                val payload = json.decodeFromString<NotesBackupPayload>(trimmed)
                payload.notes
            }

            dtos.mapIndexed { index, dto ->
                val resolvedId = dto.id.trim().ifEmpty { UUID.randomUUID().toString() }
                val created = if (dto.createdAt > 0L) dto.createdAt else now
                val updated = if (dto.updatedAt > 0L) dto.updatedAt else created
                NoteEntity(
                    id = resolvedId,
                    title = dto.title,
                    content = dto.content,
                    colorKey = dto.colorKey.ifBlank { "default" },
                    isPinned = dto.isPinned,
                    sortOrder = if (dto.sortOrder >= 0) dto.sortOrder else index,
                    createdAt = created,
                    updatedAt = updated,
                    backgroundUri = dto.backgroundUri?.takeIf { it.isNotBlank() },
                    attachmentsJson = dto.attachmentsJson.ifBlank { "[]" },
                    formattingJson = dto.formattingJson.ifBlank { "[]" },
                    checklistJson = when {
                        dto.checklist.isNotEmpty() -> ChecklistCodec.encode(dto.checklist)
                        dto.checklistJson.isNotBlank() && dto.checklistJson != "[]" -> {
                            ChecklistCodec.encode(ChecklistCodec.decode(dto.checklistJson))
                        }
                        else -> "[]"
                    },
                )
            }
        }
    }
}
