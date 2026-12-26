package com.example.zenonotes.data.sync

import com.example.zenonotes.data.local.ChecklistCodec
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.NoteViewMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.data.preferences.UserPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object FirestoreRuleLimits {
    const val MAX_EPOCH_MS: Long = 253_402_300_799_999L
    const val MAX_ID_LENGTH: Int = 128
    const val MAX_PAYLOAD_BYTES: Int = 500_000

    val ALLOWED_VIEWS: Set<String> = setOf("adaptive", "list", "grid")
    val ALLOWED_SORT_KEYS: Set<String> = setOf("custom", "created", "modified", "name")
    val ALLOWED_SORT_DIR_KEYS: Set<String> = setOf("created", "modified", "name")
    val ALLOWED_SORT_DIRS: Set<String> = setOf("asc", "desc")
    val ALLOWED_THEMES: Set<String> = setOf("light", "dark")

    val USER_FIELDS: Set<String> = setOf("view", "sortKey", "sortDirs", "theme", "updatedAt")
    val NOTE_FIELDS: Set<String> = setOf("id", "payload", "modifiedAt", "updatedAt")
    val TRASH_FIELDS: Set<String> = setOf("id", "payload", "deletedAt", "updatedAt")

    fun clampPositiveEpoch(value: Long, fallback: Long = System.currentTimeMillis()): Long {
        val candidate = if (value > 0L) value else fallback.coerceAtLeast(1L)
        return candidate.coerceIn(1L, MAX_EPOCH_MS)
    }

    fun clampNonNegativeEpoch(value: Long): Long = value.coerceIn(0L, MAX_EPOCH_MS)

    fun isValidDocumentId(id: String): Boolean {
        if (id.isBlank()) return false
        if (id.length > MAX_ID_LENGTH) return false
        val utf8Size = id.toByteArray(Charsets.UTF_8).size
        return utf8Size in 1..MAX_ID_LENGTH
    }

    fun isValidPayload(payload: String): Boolean {
        if (payload.isEmpty() || payload.length > MAX_PAYLOAD_BYTES) return false
        val utf8Size = payload.toByteArray(Charsets.UTF_8).size
        return utf8Size in 1..MAX_PAYLOAD_BYTES
    }

    /**
     * Resolves local ThemeMode into a Firestore-safe enum ('light' | 'dark').
     * Strictly honors firestore.rules: 'system' is NEVER pushed to Firestore.
     */
    fun resolveThemeForFirestore(themeMode: ThemeMode, isSystemDark: Boolean): String {
        return when (themeMode) {
            ThemeMode.LIGHT -> "light"
            ThemeMode.DARK -> "dark"
            ThemeMode.SYSTEM -> if (isSystemDark) "dark" else "light"
        }
    }
}

data class FirestoreUserPrefs(
    val view: String,
    val sortKey: String,
    val sortDirs: Map<String, String>,
    val theme: String,
    val updatedAt: Long,
) {
    fun toDocumentMap(): Map<String, Any> {
        val safeView = if (view in FirestoreRuleLimits.ALLOWED_VIEWS) view else "adaptive"
        val safeSortKey = if (sortKey in FirestoreRuleLimits.ALLOWED_SORT_KEYS) sortKey else "custom"
        val safeTheme = if (theme in FirestoreRuleLimits.ALLOWED_THEMES) theme else "light"
        val safeSortDirs = mapOf(
            "created" to if (sortDirs["created"] == "asc") "asc" else "desc",
            "modified" to if (sortDirs["modified"] == "asc") "asc" else "desc",
            "name" to if (sortDirs["name"] == "desc") "desc" else "asc",
        )
        return mapOf(
            "view" to safeView,
            "sortKey" to safeSortKey,
            "sortDirs" to safeSortDirs,
            "theme" to safeTheme,
            "updatedAt" to FirestoreRuleLimits.clampPositiveEpoch(updatedAt),
        )
    }

    fun toLocalViewMode(): NoteViewMode = NoteViewMode.fromKey(view)

    fun toLocalSortMode(): NoteSortMode = when (sortKey) {
        "created" -> NoteSortMode.CREATED
        "modified" -> NoteSortMode.UPDATED
        "name" -> NoteSortMode.TITLE
        else -> NoteSortMode.MANUAL
    }

    companion object {
        fun fromLocal(
            prefs: UserPreferences,
            isSystemDark: Boolean,
            now: Long = System.currentTimeMillis(),
        ): FirestoreUserPrefs {
            val sortKey = when (prefs.sortMode) {
                NoteSortMode.MANUAL -> "custom"
                NoteSortMode.CREATED -> "created"
                NoteSortMode.UPDATED -> "modified"
                NoteSortMode.TITLE -> "name"
            }
            val sortDirs = mapOf(
                "created" to if (prefs.sortDirCreatedAsc) "asc" else "desc",
                "modified" to if (prefs.sortDirModifiedAsc) "asc" else "desc",
                "name" to if (prefs.sortDirNameAsc) "asc" else "desc",
            )
            return FirestoreUserPrefs(
                view = prefs.viewMode.key,
                sortKey = sortKey,
                sortDirs = sortDirs,
                theme = FirestoreRuleLimits.resolveThemeForFirestore(prefs.themeMode, isSystemDark),
                updatedAt = FirestoreRuleLimits.clampPositiveEpoch(
                    value = if (prefs.prefsUpdatedAt > 0L) prefs.prefsUpdatedAt else now,
                    fallback = now,
                ),
            )
        }

        fun fromDocumentMap(data: Map<String, Any?>): FirestoreUserPrefs? {
            val view = data["view"] as? String ?: return null
            val sortKey = data["sortKey"] as? String ?: return null
            val theme = data["theme"] as? String ?: return null
            val rawDirs = data["sortDirs"] as? Map<*, *> ?: return null
            val updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: return null

            if (view !in FirestoreRuleLimits.ALLOWED_VIEWS) return null
            if (sortKey !in FirestoreRuleLimits.ALLOWED_SORT_KEYS) return null
            if (theme !in FirestoreRuleLimits.ALLOWED_THEMES) return null
            if (updatedAt <= 0L || updatedAt > FirestoreRuleLimits.MAX_EPOCH_MS) return null

            val createdDir = rawDirs["created"] as? String ?: return null
            val modifiedDir = rawDirs["modified"] as? String ?: return null
            val nameDir = rawDirs["name"] as? String ?: return null
            if (createdDir !in FirestoreRuleLimits.ALLOWED_SORT_DIRS ||
                modifiedDir !in FirestoreRuleLimits.ALLOWED_SORT_DIRS ||
                nameDir !in FirestoreRuleLimits.ALLOWED_SORT_DIRS
            ) {
                return null
            }

            return FirestoreUserPrefs(
                view = view,
                sortKey = sortKey,
                sortDirs = mapOf(
                    "created" to createdDir,
                    "modified" to modifiedDir,
                    "name" to nameDir,
                ),
                theme = theme,
                updatedAt = updatedAt,
            )
        }

        fun isValidForRules(map: Map<String, Any>): Boolean {
            if (map.keys != FirestoreRuleLimits.USER_FIELDS) return false
            val view = map["view"] as? String ?: return false
            val sortKey = map["sortKey"] as? String ?: return false
            val theme = map["theme"] as? String ?: return false
            val sortDirs = map["sortDirs"] as? Map<*, *> ?: return false
            val updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: return false

            if (view !in FirestoreRuleLimits.ALLOWED_VIEWS) return false
            if (sortKey !in FirestoreRuleLimits.ALLOWED_SORT_KEYS) return false
            if (theme !in FirestoreRuleLimits.ALLOWED_THEMES) return false
            if (updatedAt <= 0L || updatedAt > FirestoreRuleLimits.MAX_EPOCH_MS) return false
            if (sortDirs.keys != FirestoreRuleLimits.ALLOWED_SORT_DIR_KEYS) return false

            return FirestoreRuleLimits.ALLOWED_SORT_DIR_KEYS.all { k ->
                (sortDirs[k] as? String) in FirestoreRuleLimits.ALLOWED_SORT_DIRS
            }
        }
    }
}

@Serializable
data class FirestoreNotePayload(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val colorKey: String = "default",
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val deletedAt: Long? = null,
    val formattingJson: String = "[]",
    val checklist: List<ChecklistItem> = emptyList(),
    val checklistJson: String? = null,
    // Optional compatibility fields if notes were created by Ostracon web client
    val body: String? = null,
    val pinned: Boolean? = null,
    val order: Int? = null,
    val modifiedAt: Long? = null,
)

data class FirestoreActiveNoteDoc(
    val id: String,
    val payload: String,
    val modifiedAt: Long,
    val updatedAt: Long,
) {
    fun toDocumentMap(): Map<String, Any> = mapOf(
        "id" to id,
        "payload" to payload,
        "modifiedAt" to FirestoreRuleLimits.clampNonNegativeEpoch(modifiedAt),
        "updatedAt" to FirestoreRuleLimits.clampPositiveEpoch(updatedAt),
    )

    companion object {
        fun isValidForRules(docId: String, map: Map<String, Any>): Boolean {
            if (map.keys != FirestoreRuleLimits.NOTE_FIELDS) return false
            val id = map["id"] as? String ?: return false
            val payload = map["payload"] as? String ?: return false
            val modifiedAt = (map["modifiedAt"] as? Number)?.toLong() ?: return false
            val updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: return false

            return id == docId &&
                FirestoreRuleLimits.isValidDocumentId(id) &&
                FirestoreRuleLimits.isValidPayload(payload) &&
                modifiedAt in 0L..FirestoreRuleLimits.MAX_EPOCH_MS &&
                updatedAt in 1L..FirestoreRuleLimits.MAX_EPOCH_MS
        }
    }
}

data class FirestoreTrashNoteDoc(
    val id: String,
    val payload: String,
    val deletedAt: Long,
    val updatedAt: Long,
) {
    fun toDocumentMap(): Map<String, Any> = mapOf(
        "id" to id,
        "payload" to payload,
        "deletedAt" to FirestoreRuleLimits.clampNonNegativeEpoch(deletedAt),
        "updatedAt" to FirestoreRuleLimits.clampPositiveEpoch(updatedAt),
    )

    companion object {
        fun isValidForRules(trashId: String, map: Map<String, Any>): Boolean {
            if (map.keys != FirestoreRuleLimits.TRASH_FIELDS) return false
            val id = map["id"] as? String ?: return false
            val payload = map["payload"] as? String ?: return false
            val deletedAt = (map["deletedAt"] as? Number)?.toLong() ?: return false
            val updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: return false

            return id == trashId &&
                FirestoreRuleLimits.isValidDocumentId(id) &&
                FirestoreRuleLimits.isValidPayload(payload) &&
                deletedAt in 0L..FirestoreRuleLimits.MAX_EPOCH_MS &&
                updatedAt in 1L..FirestoreRuleLimits.MAX_EPOCH_MS
        }
    }
}

object FirestoreNoteCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun toActiveDoc(note: NoteEntity, now: Long = System.currentTimeMillis()): FirestoreActiveNoteDoc? {
        if (!FirestoreRuleLimits.isValidDocumentId(note.id)) return null
        val payload = encodeNotePayload(note.copy(deletedAt = null)) ?: return null
        return FirestoreActiveNoteDoc(
            id = note.id,
            payload = payload,
            modifiedAt = FirestoreRuleLimits.clampNonNegativeEpoch(note.updatedAt),
            updatedAt = FirestoreRuleLimits.clampPositiveEpoch(note.syncUpdatedAt, fallback = now),
        )
    }

    fun toTrashDoc(note: NoteEntity, now: Long = System.currentTimeMillis()): FirestoreTrashNoteDoc? {
        if (!FirestoreRuleLimits.isValidDocumentId(note.id)) return null
        val deletedAt = FirestoreRuleLimits.clampNonNegativeEpoch(note.deletedAt ?: now)
        val payload = encodeNotePayload(note.copy(deletedAt = deletedAt)) ?: return null
        return FirestoreTrashNoteDoc(
            id = note.id,
            payload = payload,
            deletedAt = deletedAt,
            updatedAt = FirestoreRuleLimits.clampPositiveEpoch(note.syncUpdatedAt, fallback = now),
        )
    }

    fun decodeActiveDoc(doc: FirestoreActiveNoteDoc): NoteEntity? {
        return decodePayload(
            docId = doc.id,
            rawPayload = doc.payload,
            fallbackModifiedAt = doc.modifiedAt,
            syncUpdatedAt = doc.updatedAt,
            forcedDeletedAt = null,
        )
    }

    fun decodeTrashDoc(doc: FirestoreTrashNoteDoc): NoteEntity? {
        return decodePayload(
            docId = doc.id,
            rawPayload = doc.payload,
            fallbackModifiedAt = doc.deletedAt,
            syncUpdatedAt = doc.updatedAt,
            forcedDeletedAt = doc.deletedAt,
        )
    }

    private fun encodeNotePayload(note: NoteEntity): String? {
        val dto = FirestoreNotePayload(
            id = note.id,
            title = note.title,
            content = note.content,
            colorKey = note.colorKey.ifBlank { "default" },
            isPinned = note.isPinned,
            sortOrder = note.sortOrder,
            createdAt = FirestoreRuleLimits.clampNonNegativeEpoch(note.createdAt),
            updatedAt = FirestoreRuleLimits.clampNonNegativeEpoch(note.updatedAt),
            deletedAt = note.deletedAt?.let { FirestoreRuleLimits.clampNonNegativeEpoch(it) },
            formattingJson = note.formattingJson.ifBlank { "[]" },
            checklist = note.checklistItems,
        )
        val serialized = json.encodeToString(dto)
        if (FirestoreRuleLimits.isValidPayload(serialized)) return serialized

        // Safely truncate excessively large note body so a single huge note never breaks Firestore rules
        val truncatedContent = note.content.take(120_000)
        val trimmedSerialized = json.encodeToString(dto.copy(content = truncatedContent))
        return trimmedSerialized.takeIf { FirestoreRuleLimits.isValidPayload(it) }
    }

    private fun decodePayload(
        docId: String,
        rawPayload: String,
        fallbackModifiedAt: Long,
        syncUpdatedAt: Long,
        forcedDeletedAt: Long?,
    ): NoteEntity? {
        if (!FirestoreRuleLimits.isValidDocumentId(docId)) return null
        val dto = runCatching {
            json.decodeFromString<FirestoreNotePayload>(rawPayload)
        }.getOrNull() ?: return null

        val resolvedUpdatedAt = when {
            dto.updatedAt > 0L -> dto.updatedAt
            dto.modifiedAt != null && dto.modifiedAt > 0L -> dto.modifiedAt
            fallbackModifiedAt > 0L -> fallbackModifiedAt
            else -> syncUpdatedAt
        }
        val resolvedCreatedAt = if (dto.createdAt > 0L) dto.createdAt else resolvedUpdatedAt
        val resolvedContent = dto.content.ifEmpty { dto.body.orEmpty() }
        val resolvedPinned = dto.isPinned || (dto.pinned == true)
        val resolvedOrder = if (dto.sortOrder != 0) dto.sortOrder else (dto.order ?: 0)
        val resolvedChecklistJson = when {
            dto.checklist.isNotEmpty() -> ChecklistCodec.encode(dto.checklist)
            !dto.checklistJson.isNullOrBlank() && dto.checklistJson != "[]" -> {
                ChecklistCodec.encode(ChecklistCodec.decode(dto.checklistJson))
            }
            else -> "[]"
        }

        return NoteEntity(
            id = docId,
            title = dto.title,
            content = resolvedContent,
            colorKey = dto.colorKey.ifBlank { "default" },
            isPinned = resolvedPinned,
            sortOrder = resolvedOrder,
            createdAt = resolvedCreatedAt,
            updatedAt = resolvedUpdatedAt,
            formattingJson = dto.formattingJson.ifBlank { "[]" },
            checklistJson = resolvedChecklistJson,
            deletedAt = forcedDeletedAt,
            syncUpdatedAt = FirestoreRuleLimits.clampPositiveEpoch(syncUpdatedAt),
        )
    }
}

data class SyncPlan(
    val localUpserts: List<NoteEntity> = emptyList(),
    val localHardDeletes: List<String> = emptyList(),
    val remoteActiveUpserts: List<FirestoreActiveNoteDoc> = emptyList(),
    val remoteActiveDeletes: List<String> = emptyList(),
    val remoteTrashUpserts: List<FirestoreTrashNoteDoc> = emptyList(),
    val remoteTrashDeletes: List<String> = emptyList(),
    val nextSyncedIds: Set<String> = emptySet(),
)

object SyncReconciler {
    private sealed class RemoteEntry {
        abstract val id: String
        abstract val updatedAt: Long

        data class Active(val doc: FirestoreActiveNoteDoc) : RemoteEntry() {
            override val id: String get() = doc.id
            override val updatedAt: Long get() = doc.updatedAt
        }

        data class Trash(val doc: FirestoreTrashNoteDoc) : RemoteEntry() {
            override val id: String get() = doc.id
            override val updatedAt: Long get() = doc.updatedAt
        }
    }

    /**
     * Deterministic offline-first 3-way reconciliation between Room (active + trashed)
     * and Firestore (`notes` + `trash`).
     *
     * Never wipes existing local notes on first sign-in (`previouslySyncedIds` empty).
     * Resolves conflicts by latest `syncUpdatedAt` vs remote `updatedAt`.
     */
    fun reconcile(
        localNotes: List<NoteEntity>,
        remoteActive: Map<String, FirestoreActiveNoteDoc>,
        remoteTrash: Map<String, FirestoreTrashNoteDoc>,
        previouslySyncedIds: Set<String>,
        lastSyncedAt: Long,
        now: Long = System.currentTimeMillis(),
        pendingLocalHardDeletes: Set<String> = emptySet(),
    ): SyncPlan {
        val localById = localNotes.associateBy { it.id }
        val localUpserts = mutableListOf<NoteEntity>()
        val localHardDeletes = mutableListOf<String>()
        val remoteActiveUpserts = mutableListOf<FirestoreActiveNoteDoc>()
        val remoteActiveDeletes = mutableListOf<String>()
        val remoteTrashUpserts = mutableListOf<FirestoreTrashNoteDoc>()
        val remoteTrashDeletes = mutableListOf<String>()
        val nextSyncedIds = mutableSetOf<String>()

        // Deduplicate any ID appearing in both remote active and remote trash
        val remoteWinnerById = mutableMapOf<String, RemoteEntry>()
        val allRemoteIds = remoteActive.keys + remoteTrash.keys
        for (id in allRemoteIds) {
            val active = remoteActive[id]
            val trash = remoteTrash[id]
            when {
                active != null && trash != null -> {
                    if (trash.updatedAt >= active.updatedAt) {
                        remoteWinnerById[id] = RemoteEntry.Trash(trash)
                        remoteActiveDeletes += id
                    } else {
                        remoteWinnerById[id] = RemoteEntry.Active(active)
                        remoteTrashDeletes += id
                    }
                }
                active != null -> remoteWinnerById[id] = RemoteEntry.Active(active)
                trash != null -> remoteWinnerById[id] = RemoteEntry.Trash(trash)
            }
        }

        val allIds = localById.keys + remoteWinnerById.keys
        for (id in allIds) {
            val local = localById[id]
            val remote = remoteWinnerById[id]

            when {
                local != null && remote == null -> {
                    // Only exists locally
                    val wasSyncedBefore = id in previouslySyncedIds && lastSyncedAt > 0L
                    if (wasSyncedBefore && local.syncUpdatedAt <= lastSyncedAt) {
                        // Permanently purged from both remote collections on another device
                        localHardDeletes += id
                    } else {
                        if (local.isTrashed) {
                            FirestoreNoteCodec.toTrashDoc(local, now)?.let { doc ->
                                remoteTrashUpserts += doc
                                nextSyncedIds += id
                            }
                        } else {
                            FirestoreNoteCodec.toActiveDoc(local, now)?.let { doc ->
                                remoteActiveUpserts += doc
                                nextSyncedIds += id
                            }
                        }
                    }
                }

                local == null && remote != null -> {
                    val purgedLocally = id in pendingLocalHardDeletes ||
                        (id in previouslySyncedIds && lastSyncedAt > 0L && remote.updatedAt <= lastSyncedAt)
                    if (purgedLocally) {
                        // Permanently deleted locally -> purge from remote collections instead of resurrecting
                        if (id in remoteActive) remoteActiveDeletes += id
                        if (id in remoteTrash) remoteTrashDeletes += id
                    } else {
                        // Only exists remotely -> pull into local Room
                        val decoded = when (remote) {
                            is RemoteEntry.Active -> FirestoreNoteCodec.decodeActiveDoc(remote.doc)
                            is RemoteEntry.Trash -> FirestoreNoteCodec.decodeTrashDoc(remote.doc)
                        }
                        if (decoded != null) {
                            localUpserts += decoded
                            nextSyncedIds += id
                        }
                    }
                }

                local != null && remote != null -> {
                    nextSyncedIds += id
                    val remoteIsTrash = remote is RemoteEntry.Trash
                    val localSyncTs = maxOf(local.syncUpdatedAt, local.updatedAt, local.deletedAt ?: 0L)
                    when {
                        remote.updatedAt > localSyncTs -> {
                            val decoded = when (remote) {
                                is RemoteEntry.Active -> FirestoreNoteCodec.decodeActiveDoc(remote.doc)
                                is RemoteEntry.Trash -> FirestoreNoteCodec.decodeTrashDoc(remote.doc)
                            }
                            if (decoded != null) {
                                localUpserts += decoded.copy(
                                    backgroundUri = decoded.backgroundUri ?: local.backgroundUri,
                                    attachmentsJson = if (decoded.attachmentsJson == "[]" && local.attachmentsJson != "[]") {
                                        local.attachmentsJson
                                    } else {
                                        decoded.attachmentsJson
                                    },
                                    formattingJson = if (decoded.formattingJson == "[]" && local.formattingJson != "[]") {
                                        local.formattingJson
                                    } else {
                                        decoded.formattingJson
                                    },
                                )
                            }
                        }
                        localSyncTs > remote.updatedAt -> {
                            if (local.isTrashed) {
                                FirestoreNoteCodec.toTrashDoc(local, now)?.let { remoteTrashUpserts += it }
                                if (!remoteIsTrash) remoteActiveDeletes += id
                            } else {
                                FirestoreNoteCodec.toActiveDoc(local, now)?.let { remoteActiveUpserts += it }
                                if (remoteIsTrash) remoteTrashDeletes += id
                            }
                        }
                        else -> {
                            // Equal timestamps: ensure active/trash state matches cleanly
                            if (local.isTrashed != remoteIsTrash) {
                                if (local.isTrashed) {
                                    FirestoreNoteCodec.toTrashDoc(local, now)?.let { remoteTrashUpserts += it }
                                    remoteActiveDeletes += id
                                } else {
                                    FirestoreNoteCodec.toActiveDoc(local, now)?.let { remoteActiveUpserts += it }
                                    remoteTrashDeletes += id
                                }
                            }
                        }
                    }
                }
            }
        }

        return SyncPlan(
            localUpserts = localUpserts,
            localHardDeletes = localHardDeletes,
            remoteActiveUpserts = remoteActiveUpserts,
            remoteActiveDeletes = remoteActiveDeletes.distinct(),
            remoteTrashUpserts = remoteTrashUpserts,
            remoteTrashDeletes = remoteTrashDeletes.distinct(),
            nextSyncedIds = nextSyncedIds,
        )
    }
}
