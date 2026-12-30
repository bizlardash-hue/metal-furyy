package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sound effect identifiers for Slug Fury's synthesized retro arcade audio.
 */
enum class GameSfx {
  PISTOL,
  HEAVY_MG,
  SHOTGUN,
  ROCKET,
  LASER,
  GRENADE_THROW,
  EXPLOSION,
  JUMP,
  PICKUP,
  PLAYER_HIT,
  BOSS_SIREN,
  MISSION_CLEAR,
  TANK_BOARD,
  HORROR_STINGER,
  GHOST_WAIL,
}

/**
 * Zero-dependency retro 16-bit PCM audio synthesizer backed by Android [SoundPool].
 * Generates crisp waveform + noise sound effects into cache WAV files once at startup
 * for ultra-low-latency polyphonic arcade playback.
 */
class RetroSoundEngine(context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val soundPool: SoundPool = SoundPool.Builder()
    .setMaxStreams(10)
    .setAudioAttributes(
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    )
    .build()

  private val soundIds = mutableMapOf<GameSfx, Int>()

  @Volatile
  var enabled: Boolean = true

  @Volatile
  private var initialized = false

  init {
    scope.launch {
      buildAndLoadAll()
    }
  }

  private fun buildAndLoadAll() {
    if (initialized) return
    val cacheDir = File(appContext.cacheDir, "retro_sfx").apply { mkdirs() }
    val sampleRate = 22050

    for (sfx in GameSfx.entries) {
      val file = File(cacheDir, "sfx_${sfx.name.lowercase()}_v1.wav")
      if (!file.exists()) {
        val pcm = synthesize(sfx, sampleRate)
        writeWav(file, pcm, sampleRate)
      }
      val id = soundPool.load(file.absolutePath, 1)
      soundIds[sfx] = id
    }
    initialized = true
  }

  fun play(sfx: GameSfx, volume: Float = 0.75f, rate: Float = 1.0f) {
    if (!enabled) return
    val id = soundIds[sfx] ?: return
    soundPool.play(id, volume, volume, 1, 0, rate)
  }

  fun release() {
    soundPool.release()
  }

  private fun synthesize(sfx: GameSfx, sr: Int): ShortArray {
    return when (sfx) {
      GameSfx.PISTOL -> generateSweep(sr, 0.09f, 720f, 190f, wave = Wave.SQUARE, noiseMix = 0.35f)
      GameSfx.HEAVY_MG -> generateSweep(sr, 0.065f, 520f, 140f, wave = Wave.SAWTOOTH, noiseMix = 0.45f)
      GameSfx.SHOTGUN -> generateSweep(sr, 0.19f, 280f, 65f, wave = Wave.SQUARE, noiseMix = 0.75f)
      GameSfx.ROCKET -> generateSweep(sr, 0.24f, 240f, 80f, wave = Wave.SAWTOOTH, noiseMix = 0.65f)
      GameSfx.LASER -> generateSweep(sr, 0.16f, 1450f, 340f, wave = Wave.SINE, noiseMix = 0.08f)
      GameSfx.GRENADE_THROW -> generateSweep(sr, 0.11f, 310f, 620f, wave = Wave.TRIANGLE, noiseMix = 0.15f)
      GameSfx.EXPLOSION -> generateExplosion(sr, 0.38f)
      GameSfx.JUMP -> generateSweep(sr, 0.13f, 240f, 640f, wave = Wave.SQUARE, noiseMix = 0.0f)
      GameSfx.PICKUP -> generateArpeggio(sr, floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.055f)
      GameSfx.PLAYER_HIT -> generateSweep(sr, 0.22f, 220f, 75f, wave = Wave.SAWTOOTH, noiseMix = 0.4f)
      GameSfx.BOSS_SIREN -> generateSiren(sr, 0.55f)
      GameSfx.MISSION_CLEAR -> generateArpeggio(
        sr,
        floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 783.99f, 1046.5f),
        0.095f
      )
      GameSfx.TANK_BOARD -> generateArpeggio(sr, floatArrayOf(220f, 330f, 440f, 660f), 0.06f)
      GameSfx.HORROR_STINGER -> generateHorrorStinger(sr, 0.72f)
      GameSfx.GHOST_WAIL -> generateGhostWail(sr, 0.35f)
    }
  }

  private enum class Wave { SQUARE, SAWTOOTH, SINE, TRIANGLE }

  private fun generateSweep(
    sr: Int,
    durationSec: Float,
    startHz: Float,
    endHz: Float,
    wave: Wave,
    noiseMix: Float,
  ): ShortArray {
    val count = (sr * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val rng = Random(42)
    var phase = 0.0

    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = startHz + (endHz - startHz) * t
      phase += freq / sr
      val frac = phase - phase.toLong()
      val tone = when (wave) {
        Wave.SQUARE -> if (frac < 0.5) 1f else -1f
        Wave.SAWTOOTH -> (frac * 2.0 - 1.0).toFloat()
        Wave.SINE -> sin(2.0 * PI * frac).toFloat()
        Wave.TRIANGLE -> (1.0 - 4.0 * kotlin.math.abs(frac - 0.5)).toFloat()
      }
      val noise = (rng.nextFloat() * 2f - 1f)
      val mixed = tone * (1f - noiseMix) + noise * noiseMix
      val env = (1f - t) * (1f - t * 0.3f)
      out[i] = (mixed * env * 18000f).toInt().coerceIn(-32767, 32767).toShort()
    }
    return out
  }

  private fun generateExplosion(sr: Int, durationSec: Float): ShortArray {
    val count = (sr * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val rng = Random(1337)
    var held = 0f
    var phase = 0.0

    for (i in 0 until count) {
      val t = i.toFloat() / count
      // Step-and-hold gritty 8-bit noise crunch as explosion decays
      val holdStep = 2 + (t * 6).toInt()
      if (i % holdStep == 0) {
        held = rng.nextFloat() * 2f - 1f
      }
      phase += (95.0 * (1.0 - t * 0.6)) / sr
      val sub = if ((phase - phase.toLong()) < 0.5) 0.45f else -0.45f
      val env = (1f - t) * (1f - t)
      out[i] = ((held * 0.72f + sub * 0.28f) * env * 24000f)
        .toInt()
        .coerceIn(-32767, 32767)
        .toShort()
    }
    return out
  }

  private fun generateArpeggio(sr: Int, freqs: FloatArray, stepSec: Float): ShortArray {
    val stepSamples = (sr * stepSec).toInt().coerceAtLeast(1)
    val out = ShortArray(stepSamples * freqs.size)
    var phase = 0.0
    for (n in freqs.indices) {
      val freq = freqs[n]
      for (i in 0 until stepSamples) {
        val idx = n * stepSamples + i
        val localT = i.toFloat() / stepSamples
        phase += freq / sr
        val frac = phase - phase.toLong()
        val sq = if (frac < 0.5) 1f else -1f
        val env = 1f - localT * 0.35f
        out[idx] = (sq * env * 14000f).toInt().coerceIn(-32767, 32767).toShort()
      }
    }
    return out
  }

  private fun generateSiren(sr: Int, durationSec: Float): ShortArray {
    val count = (sr * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val lfo = sin(2.0 * PI * t * 3.0).toFloat()
      val freq = 420f + lfo * 180f
      phase += freq / sr
      val sq = if ((phase - phase.toLong()) < 0.5) 1f else -1f
      val env = kotlin.math.min(1f, (1f - t) * 4f)
      out[i] = (sq * env * 13000f).toInt().coerceIn(-32767, 32767).toShort()
    }
    return out
  }

  private fun generateHorrorStinger(sr: Int, durationSec: Float): ShortArray {
    val count = (sr * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val rng = Random(666)
    var p1 = 0.0
    var p2 = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      p1 += 110.0 / sr
      p2 += 155.56 / sr
      val s1 = sin(2.0 * PI * (p1 - p1.toLong())).toFloat()
      val s2 = if ((p2 - p2.toLong()) < 0.5) 0.5f else -0.5f
      val thunder = (rng.nextFloat() * 2f - 1f) * (1f - t) * 0.45f
      val env = 1f - t * 0.85f
      out[i] = ((s1 * 0.45f + s2 * 0.25f + thunder) * env * 18500f)
        .toInt()
        .coerceIn(-32767, 32767)
        .toShort()
    }
    return out
  }

  private fun generateGhostWail(sr: Int, durationSec: Float): ShortArray {
    val count = (sr * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val vibrato = sin(2.0 * PI * t * 9.0).toFloat() * 35f
      val freq = 620f - t * 280f + vibrato
      phase += freq / sr
      val s = sin(2.0 * PI * (phase - phase.toLong())).toFloat()
      val env = sin(PI * t).toFloat()
      out[i] = (s * env * 14000f).toInt().coerceIn(-32767, 32767).toShort()
    }
    return out
  }

  private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int) {
    val dataSize = pcm.size * 2
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
      put("RIFF".toByteArray())
      putInt(36 + dataSize)
      put("WAVE".toByteArray())
      put("fmt ".toByteArray())
      putInt(16)
      putShort(1) // PCM
      putShort(1) // Mono
      putInt(sampleRate)
      putInt(sampleRate * 2)
      putShort(2)
      putShort(16)
      put("data".toByteArray())
      putInt(dataSize)
    }.array()

    val body = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
    for (s in pcm) body.putShort(s)

    FileOutputStream(file).use { fos ->
      fos.write(header)
      fos.write(body.array())
    }
  }
}
