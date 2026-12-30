package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ArcadeSettings
import com.example.game.audio.GameSfx
import com.example.game.audio.VoiceCue
import com.example.game.engine.GameSimulation
import com.example.game.graphics.GameWorldRenderer.render
import com.example.game.level.MissionCatalog
import com.example.game.model.GamePhase
import com.example.game.model.HudSnapshot
import com.example.game.model.InputState
import com.example.ui.controls.ArcadeControlsOverlay
import com.example.ui.controls.TouchInputBridge
import com.example.ui.theme.ArcadeCrimson
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeNightBg
import com.example.ui.theme.ArcadeOlive
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSteelPanel

/**
 * Full-screen 60fps side-scrolling action screen combining:
 * - Zero-allocation [Canvas] rendering via [GameWorldRenderer]
 * - Multi-touch [ArcadeControlsOverlay] + full hardware keyboard controls
 * - Horror-arcade voice-over callouts, HUD bar & mission transition overlays
 */
@Composable
fun GameScreen(
  initialMission: Int,
  settings: ArcadeSettings,
  onPlaySfx: (GameSfx) -> Unit,
  onSpeakVoice: (VoiceCue) -> Unit,
  onRecordHighScore: (Int) -> Unit,
  onMissionCleared: (Int) -> Unit,
  onToggleSound: () -> Unit,
  onToggleVoice: () -> Unit,
  onToggleScanlines: () -> Unit,
  onExitToTitle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  // Decode the level-one backdrop once, outside the draw loop.
  val ironHarborBackdrop = ImageBitmap.imageResource(R.drawable.iron_harbor)
  val touchBridge = remember { TouchInputBridge() }
  val pressedKeys = remember { mutableSetOf<Key>() }
  val focusRequester = remember { FocusRequester() }

  val simulation = remember {
    GameSimulation(
      onSfx = onPlaySfx,
      onVoice = onSpeakVoice,
      onHighScoreCheck = onRecordHighScore,
      onMissionUnlocked = onMissionCleared,
    )
  }

  var hud by remember { mutableStateOf(simulation.toHudSnapshot()) }
  var frameTick by remember { mutableLongStateOf(0L) }

  LaunchedEffect(initialMission) {
    simulation.highScore = settings.highScore
    simulation.startMission(initialMission, keepScore = false)
    hud = simulation.toHudSnapshot()
  }

  LaunchedEffect(settings.highScore) {
    simulation.highScore = settings.highScore
  }

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
    var lastNanos = 0L
    while (true) {
      withFrameNanos { now ->
        if (lastNanos == 0L) {
          lastNanos = now
        }
        val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
        lastNanos = now

        val kbLeft = Key.DirectionLeft in pressedKeys || Key.A in pressedKeys
        val kbRight = Key.DirectionRight in pressedKeys || Key.D in pressedKeys
        val kbUp = Key.DirectionUp in pressedKeys || Key.W in pressedKeys
        val kbDown = Key.DirectionDown in pressedKeys || Key.S in pressedKeys
        val kbJump = Key.Spacebar in pressedKeys || Key.Z in pressedKeys
        val kbFire = Key.J in pressedKeys || Key.X in pressedKeys || Key.Enter in pressedKeys
        val kbGrenade = Key.K in pressedKeys || Key.C in pressedKeys
        val kbEject = Key.E in pressedKeys

        val moveX = when {
          kbLeft && !kbRight -> -1f
          kbRight && !kbLeft -> 1f
          else -> touchBridge.moveX
        }
        val aimY = when {
          kbUp && !kbDown -> -1f
          kbDown && !kbUp -> 1f
          else -> touchBridge.aimY
        }

        val input = InputState(
          moveX = moveX,
          aimY = aimY,
          jumpHeld = kbJump || touchBridge.jumpHeld,
          fireHeld = kbFire || touchBridge.fireHeld,
          grenadePressed = touchBridge.consumeGrenade() || kbGrenade,
          ejectPressed = touchBridge.consumeEject() || kbEject,
        )
        pressedKeys.remove(Key.K)
        pressedKeys.remove(Key.C)
        pressedKeys.remove(Key.E)

        simulation.step(dt, input)
        frameTick = now

        val nextHud = simulation.toHudSnapshot()
        if (nextHud != hud) {
          hud = nextHud
        }
      }
    }
  }

  BackHandler {
    when (simulation.phase) {
      GamePhase.PLAYING, GamePhase.BOSS_WARNING -> {
        simulation.togglePause()
        hud = simulation.toHudSnapshot()
      }
      GamePhase.PAUSED -> {
        simulation.togglePause()
        hud = simulation.toHudSnapshot()
      }
      else -> onExitToTitle()
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ArcadeNightBg)
      .focusRequester(focusRequester)
      .focusable()
      .onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown) {
          if (event.key == Key.Escape || event.key == Key.P) {
            simulation.togglePause()
            hud = simulation.toHudSnapshot()
            true
          } else {
            pressedKeys.add(event.key)
            true
          }
        } else if (event.type == KeyEventType.KeyUp) {
          pressedKeys.remove(event.key)
          true
        } else {
          false
        }
      },
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      @Suppress("UNUSED_EXPRESSION")
      frameTick
      render(simulation, scanlinesEnabled = settings.scanlinesEnabled, ironHarborBackdrop = ironHarborBackdrop)
    }

    if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.BOSS_WARNING) {
      ArcadeControlsOverlay(
        bridge = touchBridge,
        grenadesCount = hud.grenades,
        inTank = hud.inTank,
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      )
    }

    ArcadeHudBar(
      hud = hud,
      soundEnabled = settings.soundEnabled,
      voiceEnabled = settings.voiceEnabled,
      scanlinesEnabled = settings.scanlinesEnabled,
      onToggleSound = onToggleSound,
      onToggleVoice = onToggleVoice,
      onToggleScanlines = onToggleScanlines,
      onPauseClick = {
        simulation.togglePause()
        hud = simulation.toHudSnapshot()
      },
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 12.dp, vertical = 6.dp),
    )

    AnimatedVisibility(
      visible = hud.bannerText != null &&
        (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.BOSS_WARNING),
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center),
    ) {
      Surface(
        color = if (hud.phase == GamePhase.BOSS_WARNING) Color(0xCC7F0000) else Color(0xCC111622),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.border(
          2.dp,
          if (hud.phase == GamePhase.BOSS_WARNING) ArcadeOrange else ArcadeGold,
          RoundedCornerShape(8.dp),
        ),
      ) {
        Text(
          text = hud.bannerText.orEmpty(),
          style = MaterialTheme.typography.headlineMedium.copy(
            color = if (hud.phase == GamePhase.BOSS_WARNING) Color.White else ArcadeGold,
            fontSize = 15.sp,
          ),
          modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
        )
      }
    }

    if (hud.phase != GamePhase.PLAYING && hud.phase != GamePhase.BOSS_WARNING) {
      GamePhaseModal(
        hud = hud,
        onResume = {
          simulation.togglePause()
          hud = simulation.toHudSnapshot()
        },
        onRetry = {
          simulation.startMission(hud.missionNumber, keepScore = false)
          hud = simulation.toHudSnapshot()
        },
        onNextMission = {
          simulation.startMission(
            (hud.missionNumber + 1).coerceAtMost(MissionCatalog.TOTAL_MISSIONS),
            keepScore = true,
          )
          hud = simulation.toHudSnapshot()
        },
        onExitToTitle = onExitToTitle,
      )
    }
  }
}

@Composable
private fun ArcadeHudBar(
  hud: HudSnapshot,
  soundEnabled: Boolean,
  voiceEnabled: Boolean,
  scanlinesEnabled: Boolean,
  onToggleSound: () -> Unit,
  onToggleVoice: () -> Unit,
  onToggleScanlines: () -> Unit,
  onPauseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color(0xBF0B0F17),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.border(1.dp, ArcadeGold.copy(alpha = 0.6f), RoundedCornerShape(6.dp)),
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(
              text = "SCORE ${hud.score.toString().padStart(6, '0')}",
              style = MaterialTheme.typography.labelLarge.copy(color = ArcadeGold, fontSize = 10.sp),
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "1UP x${hud.lives}",
                style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.sp),
              )
              Spacer(Modifier.width(4.dp))
              for (i in 0 until hud.maxHp) {
                Icon(
                  imageVector = Icons.Default.Favorite,
                  contentDescription = null,
                  tint = if (i < hud.hp) ArcadeCrimson else Color(0xFF3A4356),
                  modifier = Modifier.size(13.dp),
                )
              }
            }
          }
        }

        Surface(
          color = Color(0xBF0B0F17),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.border(1.dp, Color(hud.weapon.badgeColorHex), RoundedCornerShape(6.dp)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (hud.inTank) "SV-01 TANK" else hud.weapon.displayName,
              style = MaterialTheme.typography.labelLarge.copy(
                color = if (hud.inTank) ArcadeOlive else Color(hud.weapon.badgeColorHex),
                fontSize = 9.sp,
              ),
            )
            Text(
              text = if (hud.inTank) {
                "ARMOR ${hud.tankHp}/${hud.tankMaxHp}"
              } else if (hud.ammo < 0) {
                "INF"
              } else {
                "${hud.ammo}"
              },
              style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 11.sp),
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Surface(
          color = Color(0xAA0B0F17),
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = "M0${hud.missionNumber}",
            style = MaterialTheme.typography.labelLarge.copy(
              color = if (hud.missionNumber >= 4) ArcadeCrimson else ArcadeCyan,
              fontSize = 10.sp,
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          )
        }
        IconButton(onClick = onToggleVoice, modifier = Modifier.testTag("hud_voice_toggle")) {
          Icon(
            imageVector = if (voiceEnabled) Icons.Default.RecordVoiceOver else Icons.Default.VoiceOverOff,
            contentDescription = stringResource(R.string.cd_voice_toggle),
            tint = if (voiceEnabled) ArcadeOrange else Color(0xFF707D94),
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onToggleScanlines, modifier = Modifier.testTag("hud_scanlines_toggle")) {
          Icon(
            imageVector = Icons.Default.GridOn,
            contentDescription = stringResource(R.string.cd_crt_toggle),
            tint = if (scanlinesEnabled) ArcadeCyan else Color(0xFF707D94),
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onToggleSound, modifier = Modifier.testTag("hud_audio_toggle")) {
          Icon(
            imageVector = if (soundEnabled) {
              Icons.AutoMirrored.Filled.VolumeUp
            } else {
              Icons.AutoMirrored.Filled.VolumeOff
            },
            contentDescription = stringResource(R.string.cd_audio_toggle),
            tint = if (soundEnabled) ArcadeGold else Color(0xFF707D94),
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onPauseClick, modifier = Modifier.testTag("pause_button")) {
          Icon(
            imageVector = Icons.Default.Pause,
            contentDescription = stringResource(R.string.cd_pause),
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }

    if (hud.bossName != null) {
      val ratio = (hud.bossHp.toFloat() / hud.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
      Row(
        modifier = Modifier
          .fillMaxWidth(0.55f)
          .align(Alignment.CenterHorizontally)
          .background(Color(0xCC0B0F17), RoundedCornerShape(4.dp))
          .border(1.dp, ArcadeCrimson, RoundedCornerShape(4.dp))
          .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = hud.bossName,
          style = MaterialTheme.typography.labelSmall.copy(color = ArcadeOrange, fontSize = 10.sp),
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .height(8.dp)
            .background(Color(0xFF2D1B22), RoundedCornerShape(2.dp)),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(ratio)
              .height(8.dp)
              .background(ArcadeCrimson, RoundedCornerShape(2.dp)),
          )
        }
      }
    }
  }
}

@Composable
private fun GamePhaseModal(
  hud: HudSnapshot,
  onResume: () -> Unit,
  onRetry: () -> Unit,
  onNextMission: () -> Unit,
  onExitToTitle: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xB8060910)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = ArcadeSteelPanel,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .width(360.dp)
        .border(2.dp, ArcadeGold, RoundedCornerShape(12.dp)),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val heading = when (hud.phase) {
          GamePhase.PAUSED -> "MISSION PAUSED"
          GamePhase.MISSION_COMPLETE -> "MISSION 0${hud.missionNumber} CLEAR!"
          GamePhase.VICTORY -> "OPERATION VICTORY!"
          GamePhase.GAME_OVER -> "GAME OVER"
          else -> ""
        }
        Text(
          text = heading,
          style = MaterialTheme.typography.headlineMedium.copy(
            color = if (hud.phase == GamePhase.GAME_OVER) ArcadeCrimson else ArcadeGold,
            fontSize = 15.sp,
          ),
        )

        Text(
          text = "SCORE: ${hud.score}   •   ENEMIES: ${hud.enemiesDefeated}   •   ALLIES: ${hud.rescuedCount}",
          style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFD5DFF2)),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          when (hud.phase) {
            GamePhase.PAUSED -> {
              Button(
                onClick = onResume,
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeOrange),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("resume_button"),
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("RESUME", style = MaterialTheme.typography.labelLarge.copy(fontSize = 9.sp))
              }
            }

            GamePhase.MISSION_COMPLETE -> {
              Button(
                onClick = onNextMission,
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeOrange),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("next_mission_button"),
              ) {
                Text("NEXT MISSION", style = MaterialTheme.typography.labelLarge.copy(fontSize = 9.sp))
              }
            }

            GamePhase.GAME_OVER, GamePhase.VICTORY -> {
              Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeOrange),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("retry_button"),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("PLAY AGAIN", style = MaterialTheme.typography.labelLarge.copy(fontSize = 9.sp))
              }
            }

            else -> Unit
          }

          OutlinedButton(
            onClick = onExitToTitle,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("exit_title_button"),
          ) {
            Text(
              text = "TITLE",
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 9.sp, color = Color.White),
            )
          }
        }
      }
    }
  }
}
