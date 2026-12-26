package com.example.zenonotes.data.repository

import com.example.zenonotes.data.backup.NotesBackupManager
import com.example.zenonotes.data.local.NoteDao
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.local.SampleNotes
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class NoteRepository(private val noteDao: NoteDao) {

    fun observeAllNotes(): Flow<List<NoteEntity>> = noteDao.observeAllNotes()

    fun observeNoteById(id: String): Flow<NoteEntity?> = noteDao.observeNoteById(id)

    suspend fun getNoteById(id: String): NoteEntity? = noteDao.getNoteById(id)

    suspend fun seedSampleNotesIfEmpty() {
        if (noteDao.getAllNotesOnce().isEmpty()) {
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
        )
    }

    suspend fun saveNote(note: NoteEntity) {
        noteDao.upsertNote(note)
    }

    suspend fun deleteNotes(ids: List<String>) {
        if (ids.isEmpty()) return
        noteDao.deleteByIds(ids)
    }

    suspend fun restoreNotes(notes: List<NoteEntity>) {
        if (notes.isEmpty()) return
        noteDao.upsertNotes(notes)
    }

    suspend fun setPinned(ids: List<String>, pinned: Boolean) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        noteDao.updatePinned(ids = ids, pinned = pinned, updatedAt = now)
        normalizeSortOrders()
    }

    suspend fun persistOrder(orderedNoteIds: List<String>) {
        if (orderedNoteIds.isEmpty()) return
        noteDao.updateSortOrders(orderedNoteIds)
    }

    private suspend fun normalizeSortOrders() {
        val all = noteDao.getAllNotesOnce()
        val pinnedIds = all.filter { it.isPinned }.map { it.id }
        val regularIds = all.filterNot { it.isPinned }.map { it.id }
        noteDao.updateSortOrders(pinnedIds + regularIds)
    }

    suspend fun exportNotesJson(): Pair<String, Int> {
        val notes = noteDao.getAllNotesOnce()
        val json = NotesBackupManager.exportToJson(notes)
        return json to notes.size
    }

    suspend fun importNotesJson(rawJson: String): Result<Int> {
        return NotesBackupManager.parseFromJson(rawJson).mapCatching { imported ->
            if (imported.isNotEmpty()) {
                noteDao.upsertNotes(imported)
                normalizeSortOrders()
            }
            imported.size
        }
    }
}
