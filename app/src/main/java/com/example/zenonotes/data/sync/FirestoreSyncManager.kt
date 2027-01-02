package com.example.zenonotes.data.sync

import android.util.Log
import com.example.zenonotes.data.auth.AuthUser
import com.example.zenonotes.data.preferences.UserPreferences
import com.example.zenonotes.data.preferences.UserPreferencesRepository
import com.example.zenonotes.data.repository.NoteRepository
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

data class SyncUiState(
    val isSyncing: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val autoSyncEnabled: Boolean = true,
    val lastError: String? = null,
)

@OptIn(FlowPreview::class)
class FirestoreSyncManager(
    private val noteRepository: NoteRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val authUserFlow: StateFlow<AuthUser?>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val isApplyingRemote = AtomicBoolean(false)
    private val firstFrameRendered = CompletableDeferred<Unit>()
    private val uiTransitionBusy = MutableStateFlow(false)

    private val _syncState = MutableStateFlow(SyncUiState())
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    @Volatile
    private var resolvedSystemDark: Boolean = false

    private var activeListeners: MutableList<ListenerRegistration> = mutableListOf()
    private var localAutoPushJob: Job? = null
    private var prefsAutoPushJob: Job? = null
    private var activeListeningUid: String? = null

    private fun firestoreOrNull(): FirebaseFirestore? = runCatching { Firebase.firestore }.getOrNull()

    init {
        // Mirror DataStore lastSyncedAt and autoSyncEnabled into SyncUiState
        scope.launch {
            preferencesRepository.preferencesFlow
                .collectLatest { prefs ->
                    _syncState.update {
                        it.copy(
                            lastSyncedAt = prefs.lastSyncedAt,
                            autoSyncEnabled = prefs.autoSyncEnabled,
                        )
                    }
                }
        }

        // React to auth & autoSyncEnabled changes ONLY after the first Home screen frame has been drawn
        // and any active editor-open / keyboard-rise transition has finished.
        scope.launch {
            firstFrameRendered.await()
            delay(STARTUP_SYNC_DEFER_MS)
            uiTransitionBusy.first { !it }

            combine(
                authUserFlow,
                preferencesRepository.preferencesFlow,
            ) { user, prefs ->
                Pair(user?.uid, prefs.autoSyncEnabled)
            }
                .distinctUntilChanged()
                .collectLatest { (uid, autoSyncEnabled) ->
                    if (uid == null) {
                        detachListenersAndObservers()
                        _syncState.update { it.copy(isSyncing = false, lastError = null) }
                        return@collectLatest
                    }

                    // If signed into a different account than last synced, reset synced-ID baseline
                    val prefs = preferencesRepository.preferencesFlow.first()
                    if (prefs.lastSyncedUid != null && prefs.lastSyncedUid != uid) {
                        preferencesRepository.resetSyncSessionForAccountChange()
                    }

                    if (autoSyncEnabled) {
                        uiTransitionBusy.first { !it }
                        attachRealtimeSync(uid)
                        syncNowInternal(uid = uid, manualTrigger = false)
                    } else {
                        detachListenersAndObservers()
                    }
                }
        }
    }

    fun onFirstFrameRendered() {
        if (!firstFrameRendered.isCompleted) {
            firstFrameRendered.complete(Unit)
        }
    }

    fun setUiTransitionBusy(busy: Boolean) {
        uiTransitionBusy.value = busy
    }

    fun updateResolvedSystemDark(isDark: Boolean) {
        resolvedSystemDark = isDark
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        preferencesRepository.setAutoSyncEnabled(enabled)
    }

    suspend fun syncNow(): Result<Unit> {
        val uid = authUserFlow.value?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to sync notes."))
        return syncNowInternal(uid = uid, manualTrigger = true)
    }

    fun notifyLocalPermanentDelete() {
        val uid = authUserFlow.value?.uid ?: return
        if (!_syncState.value.autoSyncEnabled) return
        scope.launch {
            syncNowInternal(uid = uid, manualTrigger = false)
        }
    }

    private suspend fun syncNowInternal(uid: String, manualTrigger: Boolean): Result<Unit> {
        if (!manualTrigger) {
            uiTransitionBusy.first { !it }
        }
        val db = firestoreOrNull()
            ?: return Result.failure(IllegalStateException("Firebase is not initialized."))

        return withContext(Dispatchers.IO) {
            syncMutex.withLock {
                _syncState.update { it.copy(isSyncing = true, lastError = null) }
                runCatching {
                    val userDocRef = db.collection("users").document(uid)
                    val notesCol = userDocRef.collection("notes")
                    val trashCol = userDocRef.collection("trash")

                    val remoteUserSnap = userDocRef.get().await()
                    val remoteNotesSnap = notesCol.get().await()
                    val remoteTrashSnap = trashCol.get().await()

                    val prefs = preferencesRepository.preferencesFlow.first()
                    val localNotes = noteRepository.getAllNotesIncludingTrashOnce()
                    val now = System.currentTimeMillis()

                    // 1. Reconcile user preferences (respecting 'system' stays local)
                    reconcileUserPrefs(
                        userDocRef = userDocRef,
                        remoteUserSnap = remoteUserSnap,
                        localPrefs = prefs,
                        now = now,
                    )

                    // 2. Reconcile active notes + trash collections
                    val remoteActiveMap = parseActiveDocs(remoteNotesSnap)
                    val remoteTrashMap = parseTrashDocs(remoteTrashSnap)

                    val sameAccount = prefs.lastSyncedUid == uid
                    val pendingHardDeletes = if (prefs.lastSyncedUid == null || sameAccount) {
                        prefs.pendingPermanentDeleteIds
                    } else {
                        emptySet()
                    }
                    val plan = SyncReconciler.reconcile(
                        localNotes = localNotes,
                        remoteActive = remoteActiveMap,
                        remoteTrash = remoteTrashMap,
                        previouslySyncedIds = if (sameAccount) prefs.syncedNoteIds else emptySet(),
                        lastSyncedAt = if (sameAccount) prefs.lastSyncedAt else 0L,
                        now = now,
                        pendingLocalHardDeletes = pendingHardDeletes,
                    )

                    // Apply remote -> local atomically in Room
                    if (plan.localUpserts.isNotEmpty() || plan.localHardDeletes.isNotEmpty()) {
                        isApplyingRemote.set(true)
                        try {
                            noteRepository.applyRemoteSync(
                                toUpsert = plan.localUpserts,
                                toHardDeleteIds = plan.localHardDeletes,
                            )
                        } finally {
                            isApplyingRemote.set(false)
                        }
                    }

                    // Apply local -> remote in safe Firestore batches (<= 450 ops per batch)
                    commitPlanToFirestore(
                        db = db,
                        uid = uid,
                        plan = plan,
                    )

                    val syncedAt = System.currentTimeMillis()
                    if (pendingHardDeletes.isNotEmpty()) {
                        preferencesRepository.removePendingPermanentDeleteIds(pendingHardDeletes)
                    }
                    preferencesRepository.recordSyncSuccess(
                        uid = uid,
                        syncedAt = syncedAt,
                        syncedNoteIds = plan.nextSyncedIds,
                    )
                    _syncState.update {
                        it.copy(
                            isSyncing = false,
                            lastSyncedAt = syncedAt,
                            lastError = null,
                        )
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Firestore sync failed (manual=$manualTrigger)", err)
                    _syncState.update {
                        it.copy(
                            isSyncing = false,
                            lastError = err.localizedMessage ?: "Sync failed",
                        )
                    }
                }
            }
        }
    }

    private suspend fun reconcileUserPrefs(
        userDocRef: com.google.firebase.firestore.DocumentReference,
        remoteUserSnap: DocumentSnapshot,
        localPrefs: UserPreferences,
        now: Long,
    ) {
        val remotePrefs = remoteUserSnap.data?.let { FirestoreUserPrefs.fromDocumentMap(it) }
        val localUpdatedAt = localPrefs.prefsUpdatedAt

        when {
            remotePrefs == null -> {
                val outgoing = FirestoreUserPrefs.fromLocal(
                    prefs = localPrefs,
                    isSystemDark = resolvedSystemDark,
                    now = now,
                ).toDocumentMap()
                if (FirestoreUserPrefs.isValidForRules(outgoing)) {
                    userDocRef.set(outgoing).await()
                }
            }
            remotePrefs.updatedAt > localUpdatedAt -> {
                isApplyingRemote.set(true)
                try {
                    preferencesRepository.applyRemotePreferences(remotePrefs)
                } finally {
                    isApplyingRemote.set(false)
                }
            }
            localUpdatedAt > remotePrefs.updatedAt -> {
                val outgoing = FirestoreUserPrefs.fromLocal(
                    prefs = localPrefs,
                    isSystemDark = resolvedSystemDark,
                    now = now,
                ).toDocumentMap()
                if (FirestoreUserPrefs.isValidForRules(outgoing)) {
                    userDocRef.set(outgoing).await()
                }
            }
        }
    }

    private suspend fun commitPlanToFirestore(
        db: FirebaseFirestore,
        uid: String,
        plan: SyncPlan,
    ) {
        val userDoc = db.collection("users").document(uid)
        val notesCol = userDoc.collection("notes")
        val trashCol = userDoc.collection("trash")

        val operations = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

        for (doc in plan.remoteActiveUpserts) {
            val map = doc.toDocumentMap()
            if (FirestoreActiveNoteDoc.isValidForRules(doc.id, map)) {
                operations += { batch -> batch.set(notesCol.document(doc.id), map) }
            }
        }
        for (id in plan.remoteActiveDeletes) {
            if (FirestoreRuleLimits.isValidDocumentId(id)) {
                operations += { batch -> batch.delete(notesCol.document(id)) }
            }
        }
        for (doc in plan.remoteTrashUpserts) {
            val map = doc.toDocumentMap()
            if (FirestoreTrashNoteDoc.isValidForRules(doc.id, map)) {
                operations += { batch -> batch.set(trashCol.document(doc.id), map) }
            }
        }
        for (id in plan.remoteTrashDeletes) {
            if (FirestoreRuleLimits.isValidDocumentId(id)) {
                operations += { batch -> batch.delete(trashCol.document(id)) }
            }
        }

        // Firestore WriteBatch supports up to 500 ops; chunk conservatively at 400
        operations.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    private fun attachRealtimeSync(uid: String) {
        if (activeListeningUid == uid && activeListeners.isNotEmpty()) return
        detachListenersAndObservers()

        val db = firestoreOrNull() ?: return
        activeListeningUid = uid

        val userDocRef = db.collection("users").document(uid)

        // 1. Remote snapshot listeners (ignore local pending-write echoes)
        val userListener = userDocRef.addSnapshotListener { snap, error ->
            if (error != null || snap == null || snap.metadata.hasPendingWrites()) return@addSnapshotListener
            if (isApplyingRemote.get()) return@addSnapshotListener
            scope.launch {
                val remotePrefs = snap.data?.let { FirestoreUserPrefs.fromDocumentMap(it) } ?: return@launch
                val localPrefs = preferencesRepository.preferencesFlow.first()
                if (remotePrefs.updatedAt > localPrefs.prefsUpdatedAt) {
                    isApplyingRemote.set(true)
                    try {
                        preferencesRepository.applyRemotePreferences(remotePrefs)
                    } finally {
                        isApplyingRemote.set(false)
                    }
                }
            }
        }

        var notesInitialDelivered = false
        val notesListener = userDocRef.collection("notes").addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            if (!notesInitialDelivered) {
                notesInitialDelivered = true
                return@addSnapshotListener
            }
            if (snap.metadata.hasPendingWrites() || isApplyingRemote.get()) return@addSnapshotListener
            scope.launch { syncNowInternal(uid = uid, manualTrigger = false) }
        }

        var trashInitialDelivered = false
        val trashListener = userDocRef.collection("trash").addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            if (!trashInitialDelivered) {
                trashInitialDelivered = true
                return@addSnapshotListener
            }
            if (snap.metadata.hasPendingWrites() || isApplyingRemote.get()) return@addSnapshotListener
            scope.launch { syncNowInternal(uid = uid, manualTrigger = false) }
        }

        activeListeners.addAll(listOf(userListener, notesListener, trashListener))

        // 2. Debounced local Room change auto-push
        localAutoPushJob = scope.launch {
            noteRepository.observeAllNotesIncludingTrash()
                .drop(1)
                .debounce(900L)
                .collectLatest {
                    if (!isApplyingRemote.get() && authUserFlow.value?.uid == uid) {
                        syncNowInternal(uid = uid, manualTrigger = false)
                    }
                }
        }

        // 3. Debounced local preferences change auto-push
        prefsAutoPushJob = scope.launch {
            preferencesRepository.preferencesFlow
                .distinctUntilChanged { old, new ->
                    old.themeMode == new.themeMode &&
                        old.viewMode == new.viewMode &&
                        old.sortMode == new.sortMode &&
                        old.sortAscending == new.sortAscending &&
                        old.sortDirCreatedAsc == new.sortDirCreatedAsc &&
                        old.sortDirModifiedAsc == new.sortDirModifiedAsc &&
                        old.sortDirNameAsc == new.sortDirNameAsc
                }
                .drop(1)
                .debounce(600L)
                .collectLatest {
                    if (!isApplyingRemote.get() && authUserFlow.value?.uid == uid) {
                        syncNowInternal(uid = uid, manualTrigger = false)
                    }
                }
        }
    }

    private fun detachListenersAndObservers() {
        activeListeners.forEach { runCatching { it.remove() } }
        activeListeners.clear()
        localAutoPushJob?.cancel()
        localAutoPushJob = null
        prefsAutoPushJob?.cancel()
        prefsAutoPushJob = null
        activeListeningUid = null
    }

    private fun parseActiveDocs(snapshot: QuerySnapshot): Map<String, FirestoreActiveNoteDoc> {
        val result = LinkedHashMap<String, FirestoreActiveNoteDoc>()
        for (doc in snapshot.documents) {
            val id = doc.getString("id") ?: doc.id
            val payload = doc.getString("payload") ?: continue
            val modifiedAt = (doc.get("modifiedAt") as? Number)?.toLong() ?: 0L
            val updatedAt = (doc.get("updatedAt") as? Number)?.toLong() ?: continue
            if (id == doc.id && FirestoreRuleLimits.isValidDocumentId(id)) {
                result[id] = FirestoreActiveNoteDoc(
                    id = id,
                    payload = payload,
                    modifiedAt = modifiedAt,
                    updatedAt = updatedAt,
                )
            }
        }
        return result
    }

    private fun parseTrashDocs(snapshot: QuerySnapshot): Map<String, FirestoreTrashNoteDoc> {
        val result = LinkedHashMap<String, FirestoreTrashNoteDoc>()
        for (doc in snapshot.documents) {
            val id = doc.getString("id") ?: doc.id
            val payload = doc.getString("payload") ?: continue
            val deletedAt = (doc.get("deletedAt") as? Number)?.toLong() ?: 0L
            val updatedAt = (doc.get("updatedAt") as? Number)?.toLong() ?: continue
            if (id == doc.id && FirestoreRuleLimits.isValidDocumentId(id)) {
                result[id] = FirestoreTrashNoteDoc(
                    id = id,
                    payload = payload,
                    deletedAt = deletedAt,
                    updatedAt = updatedAt,
                )
            }
        }
        return result
    }

    companion object {
        private const val TAG = "FirestoreSyncManager"
        internal const val STARTUP_SYNC_DEFER_MS = 850L
    }
}
