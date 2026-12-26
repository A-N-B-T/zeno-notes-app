package com.example.zenonotes.di

import android.content.Context
import com.example.zenonotes.data.local.ZenoDatabase
import com.example.zenonotes.data.preferences.UserPreferencesRepository
import com.example.zenonotes.data.repository.NoteRepository

class AppContainer(context: Context) {
    private val database: ZenoDatabase = ZenoDatabase.getInstance(context)
    val noteRepository: NoteRepository = NoteRepository(database.noteDao())
    val userPreferencesRepository: UserPreferencesRepository = UserPreferencesRepository(context)
}
