package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.SlugFuryTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    WindowCompat.getInsetsController(window, window.decorView).apply {
      systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      hide(WindowInsetsCompat.Type.statusBars())
    }

    setContent {
      SlugFuryTheme {
        val vm: MainViewModel = viewModel()
        val settings by vm.settings.collectAsStateWithLifecycle()
        val route by vm.route.collectAsStateWithLifecycle()

        when (val r = route) {
          AppRoute.Title -> TitleScreen(
            settings = settings,
            onStartMission = vm::startMission,
            onToggleSound = vm::toggleSound,
            onToggleVoice = vm::toggleVoice,
            onToggleScanlines = vm::toggleScanlines,
            modifier = Modifier.fillMaxSize(),
          )

          is AppRoute.Playing -> GameScreen(
            initialMission = r.missionNumber,
            settings = settings,
            onPlaySfx = vm::playSfx,
            onSpeakVoice = vm::speakVoice,
            onRecordHighScore = vm::recordHighScore,
            onMissionCleared = vm::markMissionCleared,
            onToggleSound = vm::toggleSound,
            onToggleVoice = vm::toggleVoice,
            onToggleScanlines = vm::toggleScanlines,
            onExitToTitle = vm::returnToTitle,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}
