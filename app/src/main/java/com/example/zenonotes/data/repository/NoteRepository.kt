package com.example.zenonotes.data.repository

import com.example.zenonotes.data.backup.NotesBackupManager
import com.example.zenonotes.data.local.NoteDao
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.local.SampleNotes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.UUID

class NoteRepository(private val noteDaoLazy: Lazy<NoteDao>) {

    constructor(noteDao: NoteDao) : this(lazyOf(noteDao))

    private val noteDao: NoteDao
        get() = noteDaoLazy.value

    fun observeAllNotes(): Flow<List<NoteEntity>> = flow {
        emitAll(noteDao.observeAllNotes())
    }.flowOn(Dispatchers.IO)

    fun observeAllNotesIncludingTrash(): Flow<List<NoteEntity>> = flow {
        emitAll(noteDao.observeAllNotesIncludingTrash())
    }.flowOn(Dispatchers.IO)

    fun observeNoteById(id: String): Flow<NoteEntity?> = flow {
        emitAll(noteDao.observeNoteById(id))
    }.flowOn(Dispatchers.IO)

    suspend fun getNoteById(id: String): NoteEntity? = noteDao.getNoteById(id)

    suspend fun getAllNotesIncludingTrashOnce(): List<NoteEntity> = noteDao.getAllNotesIncludingTrashOnce()

    suspend fun seedSampleNotesIfEmpty() {
        if (noteDao.getAllNotesIncludingTrashOnce().isEmpty()) {
            noteDao.upsertNotes(SampleNotes.create())
        }
    }

    suspend fun createEmptyDraft(): NoteEntity {
        val now = System.currentTimeMillis()
        val minOrder = noteDao.getMinSortOrder(isPinned = false) ?: 0
        return NoteEntity(
            id = UUID.randomUUID().toString(),
            title = "",
            content = "",
            colorKey = "default",
            isPinned = false,
            sortOrder = minOrder - 1,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            syncUpdatedAt = now,
        )
    }

    suspend fun saveNote(note: NoteEntity) {
        val now = System.currentTimeMillis()
        noteDao.upsertNote(
            note.copy(
                deletedAt = null,
                syncUpdatedAt = maxOf(note.updatedAt, now),
            ),
        )
    }

    /**
     * Soft-deletes notes into local trash state so deletion syncs cleanly
     * with Firestore `users/{uid}/trash/{trashId}` and supports Undo restore.
     */
    suspend fun deleteNotes(ids: List<String>) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        noteDao.softDeleteByIds(ids = ids, deletedAt = now, syncUpdatedAt = now)
    }

    suspend fun restoreNotes(notes: List<NoteEntity>) {
        if (notes.isEmpty()) return
        val now = System.currentTimeMillis()
        noteDao.upsertNotes(
            notes.map { note ->
                note.copy(
                    deletedAt = null,
                    syncUpdatedAt = now,
                )
            },
        )
    }

    suspend fun permanentlyDeleteNotes(ids: List<String>) {
        if (ids.isEmpty()) return
        noteDao.deleteByIds(ids)
    }

    suspend fun setPinned(ids: List<String>, pinned: Boolean) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        noteDao.updatePinned(ids = ids, pinned = pinned, updatedAt = now, syncUpdatedAt = now)
        normalizeSortOrders(syncUpdatedAt = now)
    }

    suspend fun persistOrder(orderedNoteIds: List<String>) {
        if (orderedNoteIds.isEmpty()) return
        val now = System.currentTimeMillis()
        noteDao.updateSortOrders(orderedIds = orderedNoteIds, syncUpdatedAt = now)
    }

    suspend fun applyRemoteSync(toUpsert: List<NoteEntity>, toHardDeleteIds: List<String>) {
        if (toUpsert.isEmpty() && toHardDeleteIds.isEmpty()) return
        noteDao.applyRemoteSync(toUpsert = toUpsert, toHardDeleteIds = toHardDeleteIds)
    }

    private suspend fun normalizeSortOrders(syncUpdatedAt: Long = System.currentTimeMillis()) {
        val all = noteDao.getAllNotesOnce()
        val pinnedIds = all.filter { it.isPinned }.map { it.id }
        val regularIds = all.filterNot { it.isPinned }.map { it.id }
        noteDao.updateSortOrders(orderedIds = pinnedIds + regularIds, syncUpdatedAt = syncUpdatedAt)
    }

    suspend fun exportNotesJson(): Pair<String, Int> {
        val notes = noteDao.getAllNotesOnce()
        val json = NotesBackupManager.exportToJson(notes)
        return json to notes.size
    }

    suspend fun importNotesJson(rawJson: String): Result<Int> {
        return NotesBackupManager.parseFromJson(rawJson).mapCatching { imported ->
            if (imported.isNotEmpty()) {
                val now = System.currentTimeMillis()
                noteDao.upsertNotes(
                    imported.map { it.copy(deletedAt = null, syncUpdatedAt = maxOf(it.updatedAt, now)) },
                )
                normalizeSortOrders(syncUpdatedAt = now)
            }
            imported.size
        }
    }
}
