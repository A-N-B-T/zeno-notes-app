package com.example.zenonotes.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE deleted_at IS NULL ORDER BY is_pinned DESC, sort_order ASC, updated_at DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    fun observeAllNotesIncludingTrash(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE deleted_at IS NULL ORDER BY is_pinned DESC, sort_order ASC, updated_at DESC")
    suspend fun getAllNotesOnce(): List<NoteEntity>

    @Query("SELECT * FROM notes")
    suspend fun getAllNotesIncludingTrashOnce(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id AND deleted_at IS NULL LIMIT 1")
    suspend fun getNoteById(id: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE id = :id AND deleted_at IS NULL LIMIT 1")
    fun observeNoteById(id: String): Flow<NoteEntity?>

    @Query("SELECT MIN(sort_order) FROM notes WHERE is_pinned = :isPinned AND deleted_at IS NULL")
    suspend fun getMinSortOrder(isPinned: Boolean): Int?

    @Upsert
    suspend fun upsertNote(note: NoteEntity)

    @Upsert
    suspend fun upsertNotes(notes: List<NoteEntity>)

    @Query("UPDATE notes SET sort_order = :sortOrder, sync_updated_at = :syncUpdatedAt WHERE id = :id")
    suspend fun updateNoteSortOrder(id: String, sortOrder: Int, syncUpdatedAt: Long)

    @Transaction
    suspend fun updateSortOrders(orderedIds: List<String>, syncUpdatedAt: Long = System.currentTimeMillis()) {
        orderedIds.forEachIndexed { index, id ->
            updateNoteSortOrder(id = id, sortOrder = index, syncUpdatedAt = syncUpdatedAt)
        }
    }

    @Query("UPDATE notes SET deleted_at = :deletedAt, sync_updated_at = :syncUpdatedAt WHERE id IN (:ids)")
    suspend fun softDeleteByIds(ids: List<String>, deletedAt: Long, syncUpdatedAt: Long)

    @Query("DELETE FROM notes WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("UPDATE notes SET is_pinned = :pinned, updated_at = :updatedAt, sync_updated_at = :syncUpdatedAt WHERE id IN (:ids)")
    suspend fun updatePinned(ids: List<String>, pinned: Boolean, updatedAt: Long, syncUpdatedAt: Long)

    @Transaction
    suspend fun applyRemoteSync(toUpsert: List<NoteEntity>, toHardDeleteIds: List<String>) {
        if (toUpsert.isNotEmpty()) {
            upsertNotes(toUpsert)
        }
        if (toHardDeleteIds.isNotEmpty()) {
            deleteByIds(toHardDeleteIds)
        }
    }
}
