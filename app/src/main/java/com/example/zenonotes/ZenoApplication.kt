package com.example.zenonotes

import android.app.Application
import com.example.zenonotes.di.AppContainer

class ZenoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this).also { it.prewarmOnBackground() }
    }
}
