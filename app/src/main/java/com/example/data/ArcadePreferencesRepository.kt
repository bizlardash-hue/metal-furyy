package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.arcadeDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "slug_fury_prefs"
)

/**
 * Snapshot of persisted client-side arcade settings and best score.
 */
data class ArcadeSettings(
  val highScore: Int = 0,
  val clearedMissionsMask: Int = 0,
  val soundEnabled: Boolean = true,
  val voiceEnabled: Boolean = true,
  val scanlinesEnabled: Boolean = true,
) {
  fun isMissionCleared(missionNumber: Int): Boolean =
    (clearedMissionsMask and (1 shl (missionNumber - 1))) != 0
}

/**
 * Persists arcade preferences (high score, cleared missions, audio/voice/CRT toggles) via DataStore.
 */
class ArcadePreferencesRepository(private val context: Context) {

  private object Keys {
    val HIGH_SCORE = intPreferencesKey("high_score")
    val CLEARED_MASK = intPreferencesKey("cleared_missions_mask")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
    val SCANLINES_ENABLED = booleanPreferencesKey("scanlines_enabled")
  }

  val settingsFlow: Flow<ArcadeSettings> = context.arcadeDataStore.data.map { prefs ->
    ArcadeSettings(
      highScore = prefs[Keys.HIGH_SCORE] ?: 0,
      clearedMissionsMask = prefs[Keys.CLEARED_MASK] ?: 0,
      soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
      voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
      scanlinesEnabled = prefs[Keys.SCANLINES_ENABLED] ?: true,
    )
  }

  suspend fun recordScoreIfBest(score: Int) {
    context.arcadeDataStore.edit { prefs ->
      val current = prefs[Keys.HIGH_SCORE] ?: 0
      if (score > current) {
        prefs[Keys.HIGH_SCORE] = score
      }
    }
  }

  suspend fun markMissionCleared(missionNumber: Int) {
    context.arcadeDataStore.edit { prefs ->
      val current = prefs[Keys.CLEARED_MASK] ?: 0
      prefs[Keys.CLEARED_MASK] = current or (1 shl (missionNumber.coerceIn(1, 6) - 1))
    }
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.arcadeDataStore.edit { prefs ->
      prefs[Keys.SOUND_ENABLED] = enabled
    }
  }

  suspend fun setVoiceEnabled(enabled: Boolean) {
    context.arcadeDataStore.edit { prefs ->
      prefs[Keys.VOICE_ENABLED] = enabled
    }
  }

  suspend fun setScanlinesEnabled(enabled: Boolean) {
    context.arcadeDataStore.edit { prefs ->
      prefs[Keys.SCANLINES_ENABLED] = enabled
    }
  }
}
