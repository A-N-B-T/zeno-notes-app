package com.example.zenonotes

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.example.zenonotes.ui.ZenoApp
import com.example.zenonotes.ui.util.LocalSmoothImeController
import com.example.zenonotes.ui.util.SmoothImeController
import com.example.zenonotes.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var smoothImeController: SmoothImeController

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        smoothImeController = SmoothImeController(this)
        smoothImeController.attach()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val appContainer = (application as ZenoApplication).container
        val homeViewModel: HomeViewModel by viewModels {
            HomeViewModel.Factory(
                noteRepository = appContainer.noteRepository,
                preferencesRepository = appContainer.userPreferencesRepository,
                authManager = appContainer.googleAuthManager,
                syncManager = appContainer.firestoreSyncManager,
            )
        }
        // Start eager Room + DataStore + cached Auth collection immediately before first Compose frame
        homeViewModel.uiState

        val splashStartElapsedMs = SystemClock.elapsedRealtime()
        var splashTimedOut by mutableStateOf(false)
        lifecycleScope.launch {
            delay(SPLASH_SAFETY_TIMEOUT_MS)
            if (!homeViewModel.uiState.value.isInitialDataReady) {
                splashTimedOut = true
            }
        }

        splashScreen.setKeepOnScreenCondition {
            !homeViewModel.uiState.value.isInitialDataReady &&
                (SystemClock.elapsedRealtime() - splashStartElapsedMs) < SPLASH_SAFETY_TIMEOUT_MS
        }

        setContent {
            CompositionLocalProvider(LocalSmoothImeController provides smoothImeController) {
                ZenoApp(
                    appContainer = appContainer,
                    homeViewModel = homeViewModel,
                    allowRenderFallback = splashTimedOut,
                    onResolvedDarkTheme = { isDark ->
                        enableEdgeToEdge(
                            statusBarStyle = if (isDark) {
                                SystemBarStyle.dark(Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                            },
                            navigationBarStyle = if (isDark) {
                                SystemBarStyle.dark(Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                            },
                        )
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::smoothImeController.isInitialized) {
            smoothImeController.refreshImeVisibility()
        }
    }

    override fun onDestroy() {
        if (::smoothImeController.isInitialized) {
            smoothImeController.detach()
        }
        super.onDestroy()
    }

    companion object {
        private const val SPLASH_SAFETY_TIMEOUT_MS = 1_500L
    }
}
