package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArcadePreferencesRepository
import com.example.data.ArcadeSettings
import com.example.game.audio.ArcadeVoiceOverEngine
import com.example.game.audio.GameSfx
import com.example.game.audio.RetroSoundEngine
import com.example.game.audio.VoiceCue
import com.example.game.level.MissionCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Top-level route state for Slug Fury.
 */
sealed interface AppRoute {
  data object Title : AppRoute
  data class Playing(val missionNumber: Int) : AppRoute
}

/**
 * Coordinates persisted arcade settings, synthesized SFX, horror voice-over announcer, and routing.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val prefs = ArcadePreferencesRepository(application)
  private val soundEngine = RetroSoundEngine(application)
  private val voiceEngine = ArcadeVoiceOverEngine(application)

  val settings: StateFlow<ArcadeSettings> = prefs.settingsFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = ArcadeSettings(),
  )

  private val _route = MutableStateFlow<AppRoute>(AppRoute.Title)
  val route: StateFlow<AppRoute> = _route.asStateFlow()

  init {
    viewModelScope.launch {
      settings.collect { current ->
        soundEngine.enabled = current.soundEnabled
        voiceEngine.enabled = current.voiceEnabled
      }
    }
  }

  fun startMission(missionNumber: Int) {
    _route.value = AppRoute.Playing(missionNumber.coerceIn(1, MissionCatalog.TOTAL_MISSIONS))
  }

  fun returnToTitle() {
    voiceEngine.stop()
    _route.value = AppRoute.Title
  }

  fun playSfx(sfx: GameSfx) {
    soundEngine.play(sfx)
  }

  fun speakVoice(cue: VoiceCue) {
    voiceEngine.speak(cue)
  }

  fun recordHighScore(score: Int) {
    viewModelScope.launch {
      prefs.recordScoreIfBest(score)
    }
  }

  fun markMissionCleared(missionNumber: Int) {
    viewModelScope.launch {
      prefs.markMissionCleared(missionNumber)
    }
  }

  fun toggleSound() {
    val next = !settings.value.soundEnabled
    soundEngine.enabled = next
    viewModelScope.launch {
      prefs.setSoundEnabled(next)
    }
  }

  fun toggleVoice() {
    val next = !settings.value.voiceEnabled
    voiceEngine.enabled = next
    if (!next) voiceEngine.stop()
    viewModelScope.launch {
      prefs.setVoiceEnabled(next)
    }
  }

  fun toggleScanlines() {
    val next = !settings.value.scanlinesEnabled
    viewModelScope.launch {
      prefs.setScanlinesEnabled(next)
    }
  }

  override fun onCleared() {
    super.onCleared()
    soundEngine.release()
    voiceEngine.release()
  }
}
