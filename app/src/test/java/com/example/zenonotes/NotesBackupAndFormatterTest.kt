package com.example.zenonotes

import com.example.zenonotes.data.backup.NotesBackupManager
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.ui.util.NoteFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesBackupAndFormatterTest {

    @Test
    fun backupExportAndImportRoundTripPreservesNotes() {
        val original = listOf(
            NoteEntity(
                id = "note-1",
                title = "Morning thoughts",
                content = "Coffee on the porch before sunrise.",
                colorKey = "linen",
                isPinned = true,
                sortOrder = 0,
                createdAt = 1_700_000_000_000L,
                updatedAt = 1_700_000_120_000L,
                backgroundUri = "/data/user/0/com.example.zenonotes/files/note_backgrounds/note-1.jpg",
            ),
            NoteEntity(
                id = "note-2",
                title = "Reading list",
                content = "Meditations\nLetters from a Stoic",
                colorKey = "sage",
                isPinned = false,
                sortOrder = 1,
                createdAt = 1_700_000_200_000L,
                updatedAt = 1_700_000_300_000L,
            ),
        )

        val json = NotesBackupManager.exportToJson(original, exportedAt = 1_700_000_500_000L)
        val parsed = NotesBackupManager.parseFromJson(json)

        assertTrue(parsed.isSuccess)
        val restored = parsed.getOrThrow()
        assertEquals(2, restored.size)
        assertEquals(original[0], restored[0])
        assertEquals(original[1], restored[1])
    }

    @Test
    fun backupImportRejectsInvalidJson() {
        val result = NotesBackupManager.parseFromJson("{not valid json")
        assertTrue(result.isFailure)
    }

    @Test
    fun wordCountAndRelativeTimeFormatCorrectly() {
        assertEquals(0, NoteFormatters.countWords("   ", "\n"))
        assertEquals(5, NoteFormatters.countWords("Hello world", "one two\nthree"))
        assertEquals("5w", NoteFormatters.formatCompactWordCount(5))
        assertEquals("1 word", NoteFormatters.formatVerboseWordCount(1))
        assertEquals("5 words", NoteFormatters.formatVerboseWordCount(5))

        val now = 1_700_000_000_000L
        assertEquals("Just now", NoteFormatters.formatRelativeTime(now - 10_000L, now))
        assertEquals("14m ago", NoteFormatters.formatRelativeTime(now - 14 * 60_000L, now))
        assertEquals("3h ago", NoteFormatters.formatRelativeTime(now - 3 * 3_600_000L, now))
    }
}
