package com.example.game.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Dramatic horror-arcade voice-over announcer identifiers.
 */
enum class VoiceCue(
  val text: String,
  val urgent: Boolean = false,
) {
  MISSION_1("Mission one. Iron Harbor. Move out!", urgent = true),
  MISSION_2("Mission two. Neon Foundry. Stay sharp!", urgent = true),
  MISSION_3("Mission three. Citadel Core. Final breach!", urgent = true),
  MISSION_4("Mission four. Cursed Bayou. Beware the mist!", urgent = true),
  MISSION_5("Mission five. Crypt of Iron. Shadows awaken!", urgent = true),
  MISSION_6("Mission six. Blood Citadel. Face the abyss!", urgent = true),
  WEAPON_HMG("Heavy machine gun!"),
  WEAPON_SHOTGUN("Shotgun!"),
  WEAPON_ROCKET("Rocket launcher!"),
  WEAPON_LASER("Laser rifle!"),
  TANK_BOARD("Tank ready!"),
  ALLY_RESCUED("Thank you, soldier!"),
  BOSS_WARNING("Warning! Terror approaching!", urgent = true),
  MISSION_COMPLETE("Mission complete!", urgent = true),
  GAME_OVER("Game over. The darkness claims you.", urgent = true),
  VICTORY("All missions clear! You survived the night!", urgent = true),
}

/**
 * On-device retro horror-arcade voice-over engine backed by Android [TextToSpeech].
 * Uses a deep, ominous announcer pitch and cadence with zero network dependencies.
 */
class ArcadeVoiceOverEngine(context: Context) {

  private var tts: TextToSpeech? = null
  @Volatile private var ready = false
  @Volatile var enabled: Boolean = true
  private var lastSpokenCue: VoiceCue? = null
  private var lastSpokenMs: Long = 0L

  init {
    try {
      tts = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          tts?.let { engine ->
            engine.language = Locale.US
            engine.setPitch(0.64f)
            engine.setSpeechRate(0.88f)
            ready = true
          }
        }
      }
    } catch (_: Throwable) {
      ready = false
    }
  }

  fun speak(cue: VoiceCue) {
    if (!enabled || !ready) return
    val now = System.currentTimeMillis()
    if (cue == lastSpokenCue && (now - lastSpokenMs) < 900L) return
    lastSpokenCue = cue
    lastSpokenMs = now

    val queueMode = if (cue.urgent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
    try {
      tts?.speak(cue.text, queueMode, null, "cue_${cue.name}_$now")
    } catch (_: Throwable) {
      // Gracefully ignore on devices without TTS service
    }
  }

  fun stop() {
    try {
      tts?.stop()
    } catch (_: Throwable) {
    }
  }

  fun release() {
    try {
      tts?.stop()
      tts?.shutdown()
    } catch (_: Throwable) {
    } finally {
      ready = false
      tts = null
    }
  }
}
