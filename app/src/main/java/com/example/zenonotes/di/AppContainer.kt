package com.example.zenonotes.di

import android.content.Context
import com.example.zenonotes.data.auth.GoogleAuthManager
import com.example.zenonotes.data.local.ZenoDatabase
import com.example.zenonotes.data.preferences.UserPreferencesRepository
import com.example.zenonotes.data.repository.NoteRepository
import com.example.zenonotes.data.sync.FirestoreSyncManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: ZenoDatabase by lazy { ZenoDatabase.getInstance(appContext) }
    val noteRepository: NoteRepository by lazy { NoteRepository(database.noteDao()) }
    val userPreferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val googleAuthManager: GoogleAuthManager by lazy { GoogleAuthManager(appContext) }
    val firestoreSyncManager: FirestoreSyncManager by lazy {
        FirestoreSyncManager(
            noteRepository = noteRepository,
            preferencesRepository = userPreferencesRepository,
            authUserFlow = googleAuthManager.currentUser,
        )
    }
}
