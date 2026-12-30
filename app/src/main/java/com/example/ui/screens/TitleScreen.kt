package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ArcadeSettings
import com.example.game.level.MissionCatalog
import com.example.ui.theme.ArcadeCrimson
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeGunmetal
import com.example.ui.theme.ArcadeNightBg
import com.example.ui.theme.ArcadeOlive
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSteelPanel

/**
 * Retro arcade title & 6-stage mission selection screen featuring pixel hero artwork,
 * high-score badge, audio/voice-over/CRT toggles, and Sci-Fi + Horror missions.
 */
@Composable
fun TitleScreen(
  settings: ArcadeSettings,
  onStartMission: (Int) -> Unit,
  onToggleSound: () -> Unit,
  onToggleVoice: () -> Unit,
  onToggleScanlines: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedMission by remember { mutableIntStateOf(1) }

  val previewPainter = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_title_hero_1798652786068)
  } else {
    null
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ArcadeNightBg),
  ) {
    AsyncImage(
      model = R.drawable.img_title_hero_1798652786068,
      contentDescription = stringResource(R.string.cd_title_hero),
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.horizontalGradient(
            colors = listOf(
              Color(0xEE0B0F17),
              Color(0xCC0B0F17),
              Color(0x880B0F17),
            )
          )
        ),
    )

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
      val isCompactHeight = maxHeight < 420.dp

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Top HUD header: High Score & Audio/Voice/CRT Toggles
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color(0xCC171E2C),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.border(1.5.dp, ArcadeGold.copy(alpha = 0.7f), RoundedCornerShape(6.dp)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = ArcadeGold,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "HI-SCORE ${settings.highScore.toString().padStart(6, '0')}",
                style = MaterialTheme.typography.labelLarge.copy(color = ArcadeGold),
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
              onClick = onToggleVoice,
              modifier = Modifier.testTag("title_voice_toggle"),
            ) {
              Icon(
                imageVector = if (settings.voiceEnabled) {
                  Icons.Default.RecordVoiceOver
                } else {
                  Icons.Default.VoiceOverOff
                },
                contentDescription = stringResource(R.string.cd_voice_toggle),
                tint = if (settings.voiceEnabled) ArcadeOrange else Color(0xFF6B778D),
                modifier = Modifier.size(22.dp),
              )
            }
            IconButton(
              onClick = onToggleScanlines,
              modifier = Modifier.testTag("title_scanlines_toggle"),
            ) {
              Icon(
                imageVector = Icons.Default.GridOn,
                contentDescription = stringResource(R.string.cd_crt_toggle),
                tint = if (settings.scanlinesEnabled) ArcadeCyan else Color(0xFF6B778D),
                modifier = Modifier.size(22.dp),
              )
            }
            IconButton(
              onClick = onToggleSound,
              modifier = Modifier.testTag("title_audio_toggle"),
            ) {
              Icon(
                imageVector = if (settings.soundEnabled) {
                  Icons.AutoMirrored.Filled.VolumeUp
                } else {
                  Icons.AutoMirrored.Filled.VolumeOff
                },
                contentDescription = stringResource(R.string.cd_audio_toggle),
                tint = if (settings.soundEnabled) ArcadeGold else Color(0xFF6B778D),
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }

        // Main Hero Content: Title + 6-Mission Grid
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (isCompactHeight) 6.dp else 12.dp),
          horizontalArrangement = Arrangement.spacedBy(18.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Left Column: Game Title & Start Button
          Column(
            modifier = Modifier.weight(0.88f),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 12.dp),
          ) {
            Text(
              text = "6 MISSIONS • HORROR EDITION",
              style = MaterialTheme.typography.labelSmall.copy(
                color = ArcadeCyan,
                letterSpacing = 1.6.sp,
              ),
            )
            Text(
              text = "SLUG FURY",
              style = MaterialTheme.typography.displayLarge.copy(
                fontSize = if (isCompactHeight) 26.sp else 34.sp,
                color = ArcadeGold,
              ),
            )
            Text(
              text = "6 retro side-scrolling stages with horror voice-overs, heavy weapons, and the SV-01 tank.",
              style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFD8E0EE)),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )

            Button(
              onClick = { onStartMission(selectedMission) },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (selectedMission >= 4) ArcadeCrimson else ArcadeOrange,
                contentColor = Color.White,
              ),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .height(50.dp)
                .testTag("start_mission_button"),
            ) {
              Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "START MISSION 0$selectedMission",
                style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 10.sp),
              )
            }
          }

          // Right Column: 2-Column 6-Mission Selector Grid
          Column(
            modifier = Modifier.weight(1.12f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "SELECT OPERATION (01-03 ARCADE  •  04-06 HORROR)",
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                color = Color(0xFFB6C2D9),
              ),
            )
            val missions = remember { (1..MissionCatalog.TOTAL_MISSIONS).map { MissionCatalog.buildMission(it) } }
            for (rowIndex in 0 until 3) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                for (colIndex in 0 until 2) {
                  val cfg = missions[rowIndex * 2 + colIndex]
                  MissionSelectorCard(
                    number = cfg.number,
                    title = cfg.title,
                    isHorror = cfg.isHorror,
                    cleared = settings.isMissionCleared(cfg.number),
                    selected = selectedMission == cfg.number,
                    onClick = { selectedMission = cfg.number },
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }
        }

        // Bottom Controls Strip
        Surface(
          color = Color(0xB8111622),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "CONTROLS: LEFT STICK (MOVE / AIM UP / CROUCH)  •  FIRE  •  JUMP  •  BOMB  •  WALK INTO TANK TO RIDE",
            style = MaterialTheme.typography.labelSmall.copy(
              color = Color(0xFF9EB0CC),
              fontSize = 10.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun MissionSelectorCard(
  number: Int,
  title: String,
  isHorror: Boolean,
  cleared: Boolean,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accentColor = if (isHorror) ArcadeCrimson else ArcadeGold
  val borderColor = when {
    selected -> accentColor
    isHorror -> Color(0xFF5C283B)
    else -> Color(0xFF3E4C66)
  }
  val bgColor = when {
    selected -> ArcadeSteelPanel.copy(alpha = 0.94f)
    isHorror -> Color(0xCC1E101B)
    else -> ArcadeGunmetal.copy(alpha = 0.85f)
  }

  Row(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(bgColor)
      .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(8.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 8.dp)
      .testTag("mission_card_$number"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "0$number $title",
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 10.sp,
          color = if (selected) accentColor else Color.White,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = if (isHorror) "HORROR ZONE" else "ARCADE OPS",
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 9.sp,
          color = if (isHorror) Color(0xFFFF8A80) else Color(0xFF9FB0CB),
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (cleared) {
      Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = "Mission Cleared",
        tint = ArcadeOlive,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
