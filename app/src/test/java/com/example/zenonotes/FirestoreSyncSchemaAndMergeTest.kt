package com.example.zenonotes

import com.example.zenonotes.data.local.ChecklistCodec
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.NoteViewMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.data.preferences.UserPreferences
import com.example.zenonotes.data.sync.FirestoreActiveNoteDoc
import com.example.zenonotes.data.sync.FirestoreNoteCodec
import com.example.zenonotes.data.sync.FirestoreRuleLimits
import com.example.zenonotes.data.sync.FirestoreTrashNoteDoc
import com.example.zenonotes.data.sync.FirestoreUserPrefs
import com.example.zenonotes.data.sync.SyncReconciler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreSyncSchemaAndMergeTest {

    @Test
    fun systemThemeNeverPushedToFirestoreOnlyResolvedLightOrDark() {
        val systemPrefs = UserPreferences(
            themeMode = ThemeMode.SYSTEM,
            viewMode = NoteViewMode.GRID,
            sortMode = NoteSortMode.UPDATED,
            sortAscending = true,
            sortDirCreatedAsc = false,
            sortDirModifiedAsc = true,
            sortDirNameAsc = true,
            prefsUpdatedAt = 1_700_000_000_000L,
        )

        val lightDoc = FirestoreUserPrefs.fromLocal(systemPrefs, isSystemDark = false).toDocumentMap()
        val darkDoc = FirestoreUserPrefs.fromLocal(systemPrefs, isSystemDark = true).toDocumentMap()

        assertEquals("light", lightDoc["theme"])
        assertEquals("dark", darkDoc["theme"])
        assertTrue(FirestoreUserPrefs.isValidForRules(lightDoc))
        assertTrue(FirestoreUserPrefs.isValidForRules(darkDoc))

        // Verify exact allowed keys from firestore.rules
        assertEquals(FirestoreRuleLimits.USER_FIELDS, lightDoc.keys)
        assertEquals("grid", lightDoc["view"])
        assertEquals("modified", lightDoc["sortKey"])

        @Suppress("UNCHECKED_CAST")
        val sortDirs = lightDoc["sortDirs"] as Map<String, String>
        assertEquals(mapOf("created" to "desc", "modified" to "asc", "name" to "asc"), sortDirs)
    }

    @Test
    fun explicitLightAndDarkThemesMapDirectly() {
        assertEquals("light", FirestoreRuleLimits.resolveThemeForFirestore(ThemeMode.LIGHT, isSystemDark = true))
        assertEquals("dark", FirestoreRuleLimits.resolveThemeForFirestore(ThemeMode.DARK, isSystemDark = false))
    }

    @Test
    fun firestoreUserPrefsRejectsSystemThemeOnValidation() {
        val invalidMap = mapOf<String, Any>(
            "view" to "adaptive",
            "sortKey" to "custom",
            "sortDirs" to mapOf("created" to "desc", "modified" to "desc", "name" to "asc"),
            "theme" to "system",
            "updatedAt" to 1_700_000_000_000L,
        )
        assertFalse(FirestoreUserPrefs.isValidForRules(invalidMap))
        assertNull(FirestoreUserPrefs.fromDocumentMap(invalidMap))
    }

    @Test
    fun activeNoteDocMatchesFirestoreRulesAndRoundTripsMetadata() {
        val note = NoteEntity(
            id = "note-abc-123",
            title = "Evening notes",
            content = "Warm tea and a quiet desk.",
            colorKey = "linen",
            isPinned = true,
            sortOrder = 2,
            createdAt = 1_700_000_100_000L,
            updatedAt = 1_700_000_200_000L,
            checklistJson = ChecklistCodec.encode(
                listOf(
                    ChecklistItem(id = "chk-1", text = "Steep oolong tea", isChecked = true, order = 0),
                    ChecklistItem(id = "chk-2", text = "Write reflection", isChecked = false, order = 1),
                ),
            ),
            deletedAt = null,
            syncUpdatedAt = 1_700_000_250_000L,
        )

        val doc = FirestoreNoteCodec.toActiveDoc(note)
        assertNotNull(doc)
        val docMap = doc!!.toDocumentMap()

        assertTrue(FirestoreActiveNoteDoc.isValidForRules(note.id, docMap))
        assertEquals(FirestoreRuleLimits.NOTE_FIELDS, docMap.keys)
        assertEquals(note.id, docMap["id"])
        assertEquals(note.updatedAt, docMap["modifiedAt"])
        assertEquals(note.syncUpdatedAt, docMap["updatedAt"])

        val decoded = FirestoreNoteCodec.decodeActiveDoc(doc)
        assertNotNull(decoded)
        assertEquals(note, decoded)
    }

    @Test
    fun trashedNoteDocMatchesFirestoreRulesAndPreservesDeletedAt() {
        val trashed = NoteEntity(
            id = "trash-xyz-9",
            title = "Old grocery list",
            content = "Milk, oats",
            colorKey = "sage",
            isPinned = false,
            sortOrder = 4,
            createdAt = 1_700_000_100_000L,
            updatedAt = 1_700_000_200_000L,
            deletedAt = 1_700_000_900_000L,
            syncUpdatedAt = 1_700_000_900_000L,
        )

        val trashDoc = FirestoreNoteCodec.toTrashDoc(trashed)
        assertNotNull(trashDoc)
        val map = trashDoc!!.toDocumentMap()

        assertTrue(FirestoreTrashNoteDoc.isValidForRules(trashed.id, map))
        assertEquals(FirestoreRuleLimits.TRASH_FIELDS, map.keys)
        assertEquals(trashed.deletedAt, map["deletedAt"])
        assertEquals(trashed.syncUpdatedAt, map["updatedAt"])

        val decoded = FirestoreNoteCodec.decodeTrashDoc(trashDoc)
        assertNotNull(decoded)
        assertEquals(trashed.deletedAt, decoded!!.deletedAt)
        assertTrue(decoded.isTrashed)
        assertEquals(trashed.title, decoded.title)
        assertEquals(trashed.colorKey, decoded.colorKey)
    }

    @Test
    fun reconcilerPreservesLocalNotesOnFirstSignInAndPullsRemoteNotes() {
        val localNote = NoteEntity(
            id = "local-1",
            title = "Offline draft",
            content = "Written on a flight",
            isPinned = true,
            sortOrder = 0,
            createdAt = 1_000L,
            updatedAt = 2_000L,
            syncUpdatedAt = 2_000L,
        )
        val remoteNoteEntity = NoteEntity(
            id = "remote-1",
            title = "Cloud note",
            content = "Created on another device",
            colorKey = "mist",
            isPinned = false,
            sortOrder = 1,
            createdAt = 1_500L,
            updatedAt = 3_000L,
            syncUpdatedAt = 3_000L,
        )
        val remoteDoc = FirestoreNoteCodec.toActiveDoc(remoteNoteEntity)!!

        val plan = SyncReconciler.reconcile(
            localNotes = listOf(localNote),
            remoteActive = mapOf(remoteDoc.id to remoteDoc),
            remoteTrash = emptyMap(),
            previouslySyncedIds = emptySet(),
            lastSyncedAt = 0L,
            now = 4_000L,
        )

        assertEquals(listOf("local-1"), plan.remoteActiveUpserts.map { it.id })
        assertEquals(listOf("remote-1"), plan.localUpserts.map { it.id })
        assertTrue(plan.localHardDeletes.isEmpty())
        assertEquals(setOf("local-1", "remote-1"), plan.nextSyncedIds)
    }

    @Test
    fun reconcilerMovesLocalSoftDeletedNoteFromRemoteNotesToRemoteTrash() {
        val original = NoteEntity(
            id = "note-move",
            title = "Delete me",
            content = "Swiped away offline",
            createdAt = 1_000L,
            updatedAt = 2_000L,
            deletedAt = null,
            syncUpdatedAt = 2_000L,
        )
        val remoteActiveDoc = FirestoreNoteCodec.toActiveDoc(original)!!

        val locallyTrashed = original.copy(
            deletedAt = 5_000L,
            syncUpdatedAt = 5_000L,
        )

        val plan = SyncReconciler.reconcile(
            localNotes = listOf(locallyTrashed),
            remoteActive = mapOf(remoteActiveDoc.id to remoteActiveDoc),
            remoteTrash = emptyMap(),
            previouslySyncedIds = setOf("note-move"),
            lastSyncedAt = 3_000L,
            now = 6_000L,
        )

        assertEquals(listOf("note-move"), plan.remoteTrashUpserts.map { it.id })
        assertEquals(listOf("note-move"), plan.remoteActiveDeletes)
        assertTrue(plan.localUpserts.isEmpty())
    }

    @Test
    fun reconcilerRestoresUndoneNoteFromRemoteTrashToRemoteNotes() {
        val trashed = NoteEntity(
            id = "note-undo",
            title = "Saved by undo",
            content = "Back to active",
            createdAt = 1_000L,
            updatedAt = 2_000L,
            deletedAt = 4_000L,
            syncUpdatedAt = 4_000L,
        )
        val remoteTrashDoc = FirestoreNoteCodec.toTrashDoc(trashed)!!

        val restoredLocally = trashed.copy(
            deletedAt = null,
            syncUpdatedAt = 7_000L,
        )

        val plan = SyncReconciler.reconcile(
            localNotes = listOf(restoredLocally),
            remoteActive = emptyMap(),
            remoteTrash = mapOf(remoteTrashDoc.id to remoteTrashDoc),
            previouslySyncedIds = setOf("note-undo"),
            lastSyncedAt = 5_000L,
            now = 8_000L,
        )

        assertEquals(listOf("note-undo"), plan.remoteActiveUpserts.map { it.id })
        assertEquals(listOf("note-undo"), plan.remoteTrashDeletes)
    }

    @Test
    fun reconcilerAppliesNewerRemoteTrashAndRemotePurge() {
        val localStale = NoteEntity(
            id = "note-remote-trashed",
            title = "Trashed elsewhere",
            content = "Body",
            createdAt = 1_000L,
            updatedAt = 2_000L,
            deletedAt = null,
            syncUpdatedAt = 2_000L,
        )
        val localPurged = NoteEntity(
            id = "note-purged",
            title = "Purged elsewhere",
            content = "Gone",
            createdAt = 1_000L,
            updatedAt = 2_000L,
            deletedAt = 2_500L,
            syncUpdatedAt = 2_500L,
        )
        val remoteTrashed = localStale.copy(deletedAt = 9_000L, syncUpdatedAt = 9_000L)
        val remoteTrashDoc = FirestoreNoteCodec.toTrashDoc(remoteTrashed)!!

        val plan = SyncReconciler.reconcile(
            localNotes = listOf(localStale, localPurged),
            remoteActive = emptyMap(),
            remoteTrash = mapOf(remoteTrashDoc.id to remoteTrashDoc),
            previouslySyncedIds = setOf("note-remote-trashed", "note-purged"),
            lastSyncedAt = 4_000L,
            now = 10_000L,
        )

        assertEquals(1, plan.localUpserts.size)
        assertEquals("note-remote-trashed", plan.localUpserts.first().id)
        assertEquals(9_000L, plan.localUpserts.first().deletedAt)
        assertEquals(listOf("note-purged"), plan.localHardDeletes)
    }

    @Test
    fun reconcilerPurgesLocallyPermanentlyDeletedTrashNotesFromRemoteInsteadOfResurrecting() {
        val trashedNote = NoteEntity(
            id = "trash-permanent-1",
            title = "Gone forever",
            content = "Must not come back",
            createdAt = 1_000L,
            updatedAt = 2_000L,
            deletedAt = 3_000L,
            syncUpdatedAt = 3_000L,
        )
        val remoteTrashDoc = FirestoreNoteCodec.toTrashDoc(trashedNote)!!

        // Case 1: Explicitly tracked in pendingLocalHardDeletes -> purges remote and never upserts locally
        val planExplicit = SyncReconciler.reconcile(
            localNotes = emptyList(),
            remoteActive = emptyMap(),
            remoteTrash = mapOf(remoteTrashDoc.id to remoteTrashDoc),
            previouslySyncedIds = setOf(trashedNote.id),
            lastSyncedAt = 2_500L,
            now = 5_000L,
            pendingLocalHardDeletes = setOf(trashedNote.id),
        )
        assertTrue(planExplicit.localUpserts.isEmpty())
        assertEquals(listOf(trashedNote.id), planExplicit.remoteTrashDeletes)
        assertFalse(trashedNote.id in planExplicit.nextSyncedIds)

        // Case 2: Previously synced and missing locally with no newer remote edit -> purges remote
        val planSyncedBaseline = SyncReconciler.reconcile(
            localNotes = emptyList(),
            remoteActive = emptyMap(),
            remoteTrash = mapOf(remoteTrashDoc.id to remoteTrashDoc),
            previouslySyncedIds = setOf(trashedNote.id),
            lastSyncedAt = 4_000L,
            now = 5_000L,
            pendingLocalHardDeletes = emptySet(),
        )
        assertTrue(planSyncedBaseline.localUpserts.isEmpty())
        assertEquals(listOf(trashedNote.id), planSyncedBaseline.remoteTrashDeletes)
        assertFalse(trashedNote.id in planSyncedBaseline.nextSyncedIds)
    }
}
