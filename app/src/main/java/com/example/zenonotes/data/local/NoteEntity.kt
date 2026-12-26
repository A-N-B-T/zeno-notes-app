package com.example.zenonotes.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    @ColumnInfo(name = "color_key")
    val colorKey: String = "default",
    @ColumnInfo(name = "is_pinned")
    val isPinned: Boolean = false,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "background_uri")
    val backgroundUri: String? = null,
    @ColumnInfo(name = "attachments_json")
    val attachmentsJson: String = "[]",
    @ColumnInfo(name = "formatting_json")
    val formattingJson: String = "[]",
    @ColumnInfo(name = "checklist_json")
    val checklistJson: String = "[]",
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long? = null,
    @ColumnInfo(name = "sync_updated_at")
    val syncUpdatedAt: Long = updatedAt,
) {
    val isTrashed: Boolean get() = deletedAt != null
    val attachments: List<NoteAttachment> get() = NoteAttachmentCodec.decode(attachmentsJson)
    val richTextSpans: List<RichTextSpan> get() = RichTextCodec.decode(formattingJson)
    val checklistItems: List<ChecklistItem> get() = ChecklistCodec.decode(checklistJson)
}
