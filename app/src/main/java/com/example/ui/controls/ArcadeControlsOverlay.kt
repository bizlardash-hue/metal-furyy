package com.example.ui.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArcadeCrimson
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeOlive
import com.example.ui.theme.ArcadeOrange
import kotlin.math.hypot

/**
 * Mutable input bridge read directly by the 60fps simulation loop to avoid Compose recomposition lag.
 */
class TouchInputBridge {
  @Volatile var moveX: Float = 0f
  @Volatile var aimY: Float = 0f
  @Volatile var jumpHeld: Boolean = false
  @Volatile var fireHeld: Boolean = false
  @Volatile var grenadeQueued: Boolean = false
  @Volatile var ejectQueued: Boolean = false

  fun consumeGrenade(): Boolean {
    val v = grenadeQueued
    grenadeQueued = false
    return v
  }

  fun consumeEject(): Boolean {
    val v = ejectQueued
    ejectQueued = false
    return v
  }
}

/**
 * Ergonomic multi-touch arcade overlay:
 * - Left virtual 8-directional thumbstick (supports simultaneous movement + up/diagonal/crouch aim)
 * - Right multi-touch action cluster: FIRE, JUMP, GRENADE/CANNON, and EJECT (when riding SV-01 Tank).
 */
@Composable
fun ArcadeControlsOverlay(
  bridge: TouchInputBridge,
  grenadesCount: Int,
  inTank: Boolean,
  modifier: Modifier = Modifier,
) {
  var stickOffset by remember { mutableStateOf(Offset.Zero) }
  var fireActive by remember { mutableStateOf(false) }
  var jumpActive by remember { mutableStateOf(false) }
  var bombActive by remember { mutableStateOf(false) }
  var ejectActive by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize()) {
    // LEFT: 8-way responsive virtual joystick
    Box(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(start = 18.dp, bottom = 14.dp)
        .size(144.dp)
        .testTag("virtual_joystick")
        .semantics { contentDescription = "Movement and 8-way aiming joystick" }
        .pointerInput(Unit) {
          var trackedPointer: PointerId? = null
          val center = Offset(size.width / 2f, size.height / 2f)
          val maxRadius = size.width * 0.38f

          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              val changes = event.changes

              if (trackedPointer == null) {
                val down = changes.firstOrNull { it.pressed }
                if (down != null) {
                  trackedPointer = down.id
                }
              }

              val active = changes.firstOrNull { it.id == trackedPointer }
              if (active != null && active.pressed) {
                val delta = active.position - center
                val dist = hypot(delta.x, delta.y)
                val clamped = if (dist > maxRadius && dist > 0.01f) {
                  delta * (maxRadius / dist)
                } else {
                  delta
                }
                stickOffset = clamped
                bridge.moveX = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                bridge.aimY = (clamped.y / maxRadius).coerceIn(-1f, 1f)
                active.consume()
              } else {
                trackedPointer = null
                stickOffset = Offset.Zero
                bridge.moveX = 0f
                bridge.aimY = 0f
              }
            }
          }
        },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.44f
        drawCircle(
          color = Color(0x550B0F17),
          radius = outerR,
          center = c,
        )
        drawCircle(
          color = Color(0x99FFB800),
          radius = outerR,
          center = c,
          style = Stroke(width = 2.5.dp.toPx()),
        )
        // Crosshair tick markers for 4 primary directions
        val tick = 7.dp.toPx()
        drawLine(Color(0x66FFFFFF), Offset(c.x - outerR + 6f, c.y), Offset(c.x - outerR + 6f + tick, c.y), 2f)
        drawLine(Color(0x66FFFFFF), Offset(c.x + outerR - 6f - tick, c.y), Offset(c.x + outerR - 6f, c.y), 2f)
        drawLine(Color(0x66FFFFFF), Offset(c.x, c.y - outerR + 6f), Offset(c.x, c.y - outerR + 6f + tick), 2f)
        drawLine(Color(0x66FFFFFF), Offset(c.x, c.y + outerR - 6f - tick), Offset(c.x, c.y + outerR - 6f), 2f)

        // Thumb knob
        val knobCenter = c + stickOffset
        drawCircle(
          color = Color(0xCCFFB800),
          radius = 24.dp.toPx(),
          center = knobCenter,
        )
        drawCircle(
          color = Color(0xFF171E2C),
          radius = 19.dp.toPx(),
          center = knobCenter,
        )
        drawCircle(
          color = Color(0xAAFFB800),
          radius = 8.dp.toPx(),
          center = knobCenter,
        )
      }
    }

    // RIGHT: Multi-touch arcade action cluster
    var clusterOrigin by remember { mutableStateOf(Offset.Zero) }
    var fireBounds by remember { mutableStateOf(Pair(Offset.Zero, IntSize.Zero)) }
    var jumpBounds by remember { mutableStateOf(Pair(Offset.Zero, IntSize.Zero)) }
    var bombBounds by remember { mutableStateOf(Pair(Offset.Zero, IntSize.Zero)) }
    var ejectBounds by remember { mutableStateOf(Pair(Offset.Zero, IntSize.Zero)) }

    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 18.dp, bottom = 14.dp)
        .onGloballyPositioned { coords -> clusterOrigin = coords.positionInRoot() }
        .pointerInput(inTank) {
          var prevBomb = false
          var prevEject = false

          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              var anyFire = false
              var anyJump = false
              var anyBomb = false
              var anyEject = false

              for (change in event.changes) {
                if (!change.pressed) continue
                val rootPos = clusterOrigin + change.position
                if (hitTest(rootPos, fireBounds)) anyFire = true
                if (hitTest(rootPos, jumpBounds)) anyJump = true
                if (hitTest(rootPos, bombBounds)) anyBomb = true
                if (inTank && hitTest(rootPos, ejectBounds)) anyEject = true
              }

              fireActive = anyFire
              jumpActive = anyJump
              bombActive = anyBomb
              ejectActive = anyEject

              bridge.fireHeld = anyFire
              bridge.jumpHeld = anyJump
              if (anyBomb && !prevBomb) {
                bridge.grenadeQueued = true
              }
              if (anyEject && !prevEject) {
                bridge.ejectQueued = true
              }
              prevBomb = anyBomb
              prevEject = anyEject
            }
          }
        },
    ) {
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (inTank) {
            ArcadeActionButton(
              label = "EJECT",
              subLabel = null,
              accent = ArcadeOlive,
              pressed = ejectActive,
              sizeDp = 54,
              testTag = "eject_button",
              contentDesc = "Eject from Tank",
              onBounds = { pos, sz -> ejectBounds = pos to sz },
            )
          }

          ArcadeActionButton(
            label = if (inTank) "SHELL" else "BOMB",
            subLabel = if (inTank) "TANK" else "$grenadesCount",
            accent = ArcadeCyan,
            pressed = bombActive,
            sizeDp = 58,
            testTag = "grenade_button",
            contentDesc = "Throw Grenade",
            onBounds = { pos, sz -> bombBounds = pos to sz },
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          ArcadeActionButton(
            label = "JUMP",
            subLabel = null,
            accent = ArcadeGold,
            pressed = jumpActive,
            sizeDp = 64,
            testTag = "jump_button",
            contentDesc = "Jump",
            onBounds = { pos, sz -> jumpBounds = pos to sz },
          )

          ArcadeActionButton(
            label = "FIRE",
            subLabel = null,
            accent = if (fireActive) ArcadeOrange else ArcadeCrimson,
            pressed = fireActive,
            sizeDp = 74,
            testTag = "fire_button",
            contentDesc = "Fire Weapon",
            onBounds = { pos, sz -> fireBounds = pos to sz },
          )
        }
      }
    }
  }
}

private fun hitTest(pos: Offset, bounds: Pair<Offset, IntSize>): Boolean {
  val (origin, sz) = bounds
  if (sz.width == 0 || sz.height == 0) return false
  val pad = 12f
  return pos.x >= origin.x - pad &&
    pos.x <= origin.x + sz.width + pad &&
    pos.y >= origin.y - pad &&
    pos.y <= origin.y + sz.height + pad
}

@Composable
private fun ArcadeActionButton(
  label: String,
  subLabel: String?,
  accent: Color,
  pressed: Boolean,
  sizeDp: Int,
  testTag: String,
  contentDesc: String,
  onBounds: (Offset, IntSize) -> Unit,
) {
  Box(
    modifier = Modifier
      .size(sizeDp.dp)
      .testTag(testTag)
      .semantics { contentDescription = contentDesc }
      .onGloballyPositioned { coords ->
        onBounds(coords.positionInRoot(), coords.size)
      }
      .clip(CircleShape)
      .background(if (pressed) accent.copy(alpha = 0.55f) else Color(0x88121824))
      .border(
        width = if (pressed) 3.dp else 2.dp,
        color = if (pressed) Color.White else accent,
        shape = CircleShape,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontSize = if (sizeDp >= 70) 10.sp else 8.sp,
          color = Color.White,
        ),
      )
      if (subLabel != null) {
        Text(
          text = subLabel,
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            color = accent,
          ),
        )
      }
    }
  }
}
