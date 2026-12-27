package com.example.zenonotes.di

import android.content.Context
import com.example.zenonotes.data.auth.GoogleAuthManager
import com.example.zenonotes.data.local.ZenoDatabase
import com.example.zenonotes.data.preferences.UserPreferencesRepository
import com.example.zenonotes.data.repository.NoteRepository
import com.example.zenonotes.data.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: ZenoDatabase by lazy { ZenoDatabase.getInstance(appContext) }
    val noteRepository: NoteRepository by lazy { NoteRepository(lazy { database.noteDao() }) }
    val userPreferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val googleAuthManager: GoogleAuthManager by lazy {
        GoogleAuthManager(
            appContext = appContext,
            preferencesRepository = userPreferencesRepository,
        )
    }
    val firestoreSyncManager: FirestoreSyncManager by lazy {
        FirestoreSyncManager(
            noteRepository = noteRepository,
            preferencesRepository = userPreferencesRepository,
            authUserFlow = googleAuthManager.verifiedAuthUser,
        )
    }

    /**
     * Warms Room, DataStore preferences, and cached/live Auth state in parallel off the main thread
     * during Application.onCreate(), without touching Firestore before the first Home frame draws.
     */
    fun prewarmOnBackground() {
        startupScope.launch {
            launch { runCatching { database.openHelper.readableDatabase } }
            launch { runCatching { userPreferencesRepository.preferencesFlow.first() } }
            launch { runCatching { googleAuthManager } }
        }
    }
}
