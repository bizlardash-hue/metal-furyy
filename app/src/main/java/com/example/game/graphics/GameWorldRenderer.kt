package com.example.game.graphics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.engine.GameSimulation
import com.example.game.model.EnemyType
import com.example.game.model.PickupType
import com.example.game.model.WorldConstants.GROUND_Y
import com.example.game.model.WorldConstants.VIRTUAL_HEIGHT
import kotlin.math.abs
import kotlin.math.sin

/**
 * High-performance Jetpack Compose [DrawScope] renderer for Slug Fury.
 * Scales the logical 270p retro pixel world uniformly to any screen aspect ratio
 * and draws all pre-baked sprites with `FilterQuality.None`.
 */
object GameWorldRenderer {

  private val whiteFlashFilter = ColorFilter.tint(Color(0xBBFFFFFF))
  private val popupPaint = android.graphics.Paint().apply {
    textSize = 8.5f
    isFakeBoldText = true
    typeface = android.graphics.Typeface.MONOSPACE
    isAntiAlias = false
    setShadowLayer(1.5f, 1f, 1f, android.graphics.Color.BLACK)
  }

  fun DrawScope.render(sim: GameSimulation, scanlinesEnabled: Boolean, ironHarborBackdrop: ImageBitmap) {
    val scale = size.height / VIRTUAL_HEIGHT
    val vw = size.width / scale
    sim.viewportWidth = vw

    val shakeX = if (sim.shakeIntensity > 0f) {
      sin(sim.worldTime * 55f) * sim.shakeIntensity
    } else 0f
    val shakeY = if (sim.shakeIntensity > 0f) {
      sin(sim.worldTime * 43f + 1.1f) * sim.shakeIntensity * 0.7f
    } else 0f

    withTransform({
      scale(scale, scale, pivot = Offset.Zero)
      translate(shakeX, shakeY)
    }) {
      if (sim.missionConfig.number == 1) {
        drawIronHarborBackdrop(sim, vw, ironHarborBackdrop)
      } else {
        drawParallaxBackground(sim, vw)
      }
      drawTerrainAndPlatforms(sim, vw)
      drawPropsAndAllies(sim)
      drawPickups(sim)
      drawTankAndPlayer(sim)
      drawEnemies(sim)
      drawProjectilesAndGrenades(sim)
      drawParticles(sim)
      drawPopups(sim)
    }

    if (scanlinesEnabled) {
      drawCrtScanlines()
    }
  }

  // A mirrored, repeating panorama moves slowly behind the playable dock.
  private fun DrawScope.drawIronHarborBackdrop(sim: GameSimulation, vw: Float, backdrop: ImageBitmap) {
    val tileWidth = backdrop.width.toFloat()
    val shift = (sim.cameraX * 0.18f) % tileWidth
    var x = -shift - tileWidth
    while (x < vw + 16f) {
      drawImage(
        image = backdrop,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(backdrop.width, backdrop.height),
        dstOffset = IntOffset(x.toInt(), 0),
        dstSize = IntSize(backdrop.width, backdrop.height),
        filterQuality = FilterQuality.None,
      )
      x += tileWidth
    }
  }

  private fun DrawScope.drawParallaxBackground(sim: GameSimulation, vw: Float) {
    val theme = sim.missionConfig.theme

    // Sky gradient + occasional horror lightning flash
    drawRect(
      brush = Brush.verticalGradient(listOf(theme.skyTop, theme.skyBottom)),
      topLeft = Offset(-12f, -12f),
      size = Size(vw + 24f, GROUND_Y + 12f),
    )
    if (theme.hasLightning) {
      val cycle = sim.worldTime % 5.5f
      if (cycle < 0.08f || (cycle in 0.14f..0.2f)) {
        drawRect(
          color = Color(0x55FFFFFF),
          topLeft = Offset(-12f, -12f),
          size = Size(vw + 24f, GROUND_Y + 12f),
        )
      }
    }

    // Retro pixelated sun / reactor moon
    val sunX = vw * 0.68f - sim.cameraX * 0.03f
    val sunY = 58f
    drawCircle(color = theme.sunColor.copy(alpha = 0.22f), radius = 34f, center = Offset(sunX, sunY))
    drawCircle(color = theme.sunColor, radius = 22f, center = Offset(sunX, sunY))

    // Far parallax mountain/skyline silhouette (0.18x camera scroll)
    val farShift = (sim.cameraX * 0.18f) % 140f
    var fx = -farShift - 140f
    var idx = 0
    while (fx < vw + 140f) {
      val peakH = 54f + ((idx * 37) % 44)
      drawRect(
        color = theme.farMountain,
        topLeft = Offset(fx, GROUND_Y - peakH),
        size = Size(78f, peakH),
      )
      drawRect(
        color = theme.farMountain,
        topLeft = Offset(fx + 52f, GROUND_Y - peakH * 0.72f),
        size = Size(92f, peakH * 0.72f),
      )
      // Distant glowing windows on skyline
      if (idx % 2 == 0) {
        drawRect(
          color = theme.accentGlow.copy(alpha = 0.35f),
          topLeft = Offset(fx + 14f, GROUND_Y - peakH + 12f),
          size = Size(6f, 4f),
        )
        drawRect(
          color = theme.accentGlow.copy(alpha = 0.35f),
          topLeft = Offset(fx + 28f, GROUND_Y - peakH + 22f),
          size = Size(6f, 4f),
        )
      }
      fx += 140f
      idx++
    }

    // Mid-ground industrial cranes, gantry pillars & harbor water (0.45x scroll)
    if (theme.hasWaterReflection) {
      drawRect(
        color = Color(0xFF173047),
        topLeft = Offset(0f, GROUND_Y - 26f),
        size = Size(vw, 26f),
      )
      // Shimmering water bands
      val shimmer = (sim.worldTime * 18f) % 24f
      var wx = -shimmer
      while (wx < vw) {
        drawRect(
          color = theme.sunColor.copy(alpha = 0.25f),
          topLeft = Offset(wx, GROUND_Y - 18f),
          size = Size(12f, 2f),
        )
        drawRect(
          color = theme.sunColor.copy(alpha = 0.16f),
          topLeft = Offset(wx + 6f, GROUND_Y - 10f),
          size = Size(16f, 2f),
        )
        wx += 36f
      }
    }

    val midShift = (sim.cameraX * 0.45f) % 180f
    var mx = -midShift - 180f
    var mIdx = 0
    while (mx < vw + 180f) {
      val pillarH = 74f + ((mIdx * 23) % 26)
      // Vertical steel gantry
      drawRect(
        color = theme.midStructure,
        topLeft = Offset(mx + 20f, GROUND_Y - pillarH),
        size = Size(14f, pillarH),
      )
      // Crossbeam
      drawRect(
        color = theme.midStructure,
        topLeft = Offset(mx, GROUND_Y - pillarH),
        size = Size(110f, 8f),
      )
      // Accent beacon light
      drawRect(
        color = theme.accentGlow.copy(alpha = 0.65f),
        topLeft = Offset(mx + 24f, GROUND_Y - pillarH - 4f),
        size = Size(4f, 4f),
      )
      mx += 180f
      mIdx++
    }

    // Drifting spectral mist along the ground in horror levels
    if (theme.hasMist) {
      val mistShift = (sim.worldTime * 22f + sim.cameraX * 0.65f) % 120f
      var fxPos = -mistShift - 120f
      while (fxPos < vw + 120f) {
        drawCircle(
          color = theme.accentGlow.copy(alpha = 0.08f),
          radius = 36f,
          center = Offset(fxPos + 40f, GROUND_Y - 4f),
        )
        drawCircle(
          color = Color(0x18D1C4E9),
          radius = 28f,
          center = Offset(fxPos + 92f, GROUND_Y - 2f),
        )
        fxPos += 120f
      }
    }
  }

  private fun DrawScope.drawTerrainAndPlatforms(sim: GameSimulation, vw: Float) {
    val theme = sim.missionConfig.theme
    val cam = sim.cameraX

    // Foreground ground slab
    drawRect(
      color = theme.groundDirt,
      topLeft = Offset(0f, GROUND_Y),
      size = Size(vw, VIRTUAL_HEIGHT - GROUND_Y + 12f),
    )
    drawRect(
      color = theme.groundTop,
      topLeft = Offset(0f, GROUND_Y),
      size = Size(vw, 7f),
    )

    // Scrolling armored floor plates and rivets
    val tileW = 32f
    val startTile = (cam / tileW).toInt() - 1
    val endTile = ((cam + vw) / tileW).toInt() + 1
    for (t in startTile..endTile) {
      val sx = t * tileW - cam
      drawRect(
        color = Color(0x33000000),
        topLeft = Offset(sx, GROUND_Y + 7f),
        size = Size(2f, 36f),
      )
      drawRect(
        color = theme.accentGlow.copy(alpha = 0.25f),
        topLeft = Offset(sx + 6f, GROUND_Y + 12f),
        size = Size(4f, 2f),
      )
    }

    // Elevated platforms
    for (plat in sim.missionConfig.platforms) {
      val sx = plat.x - cam
      if (sx + plat.width < -10f || sx > vw + 10f) continue
      val bodyColor = when (plat.style) {
        1 -> Color(0xFF6D4C41)
        2 -> Color(0xFF263238)
        else -> Color(0xFF37474F)
      }
      val trimColor = when (plat.style) {
        1 -> Color(0xFFA1887F)
        2 -> theme.accentGlow
        else -> Color(0xFF90A4AE)
      }
      // Support struts
      drawRect(
        color = Color(0x55000000),
        topLeft = Offset(sx + 8f, plat.y + 8f),
        size = Size(4f, (GROUND_Y - plat.y - 8f).coerceAtLeast(0f)),
      )
      drawRect(
        color = Color(0x55000000),
        topLeft = Offset(sx + plat.width - 12f, plat.y + 8f),
        size = Size(4f, (GROUND_Y - plat.y - 8f).coerceAtLeast(0f)),
      )
      // Deck
      drawRect(color = bodyColor, topLeft = Offset(sx, plat.y), size = Size(plat.width, 8f))
      drawRect(color = trimColor, topLeft = Offset(sx, plat.y), size = Size(plat.width, 2.5f))
    }
  }

  private fun DrawScope.drawPropsAndAllies(sim: GameSimulation) {
    val cam = sim.cameraX
    for (crate in sim.crates) {
      if (crate.hp <= 0) continue
      val sx = crate.x - cam
      if (sx + crate.width < -20f || sx > sim.viewportWidth + 20f) continue
      val img = when {
        crate.isSandbag -> PixelSpriteAtlas.sandbag
        sim.missionConfig.isHorror -> PixelSpriteAtlas.skullCrate
        else -> PixelSpriteAtlas.supplyCrate
      }
      drawPixelSprite(
        img = img,
        x = sx,
        y = crate.y,
        w = crate.width,
        h = crate.height,
        colorFilter = if (crate.hitFlash > 0f) whiteFlashFilter else null,
      )
    }

    for (ally in sim.allies) {
      val sx = ally.x + ally.walkAwayX - cam
      if (sx + ally.width < -30f || sx > sim.viewportWidth + 30f) continue
      val img = if (ally.rescued) PixelSpriteAtlas.captiveAllySalute else PixelSpriteAtlas.captiveAllyTied
      drawPixelSprite(img = img, x = sx, y = ally.y, w = ally.width, h = ally.height)
    }
  }

  private fun DrawScope.drawPickups(sim: GameSimulation) {
    val cam = sim.cameraX
    for (p in sim.pickups) {
      if (!p.active) continue
      val sx = p.x - cam
      val bob = sin(p.bobPhase) * 2.2f
      val img = when (p.type) {
        PickupType.HMG -> PixelSpriteAtlas.pickupHmg
        PickupType.SHOTGUN -> PixelSpriteAtlas.pickupShotgun
        PickupType.ROCKET -> PixelSpriteAtlas.pickupRocket
        PickupType.LASER -> PixelSpriteAtlas.pickupLaser
        PickupType.GRENADE_PACK -> PixelSpriteAtlas.pickupGrenade
        PickupType.MEDKIT -> PixelSpriteAtlas.pickupMedkit
        PickupType.MEDAL -> PixelSpriteAtlas.pickupMedal
      }
      // Subtle glow ring behind pickup
      drawCircle(
        color = Color(0x44FFEB3B),
        radius = 10f,
        center = Offset(sx + 7f, p.y + 7f + bob),
      )
      drawPixelSprite(img = img, x = sx, y = p.y + bob, w = 14f, h = 14f)
    }
  }

  private fun DrawScope.drawTankAndPlayer(sim: GameSimulation) {
    val cam = sim.cameraX
    val p = sim.player
    val tank = sim.tank

    // Draw parked or occupied tank
    if (tank != null && !tank.destroyed) {
      val tx = tank.x - cam
      val frame = if ((tank.treadTimer.toInt() % 2) == 0) {
        PixelSpriteAtlas.tankFrame1
      } else {
        PixelSpriteAtlas.tankFrame2
      }
      val flash = if (tank.hitFlash > 0f) whiteFlashFilter else null
      drawPixelSprite(
        img = frame.facing(tank.facingRight),
        x = tx,
        y = tank.y,
        w = tank.width,
        h = tank.height,
        colorFilter = flash,
      )
      if (!tank.occupied) {
        // Bobbing "ENTER" indicator arrow above parked tank
        val bob = sin(sim.worldTime * 6f) * 2.5f
        drawRect(
          color = Color(0xFFFFB800),
          topLeft = Offset(tx + tank.width * 0.5f - 3f, tank.y - 10f + bob),
          size = Size(6f, 4f),
        )
      }
    }

    // Draw commando if not inside tank (blink when invulnerable)
    if (tank == null || !tank.occupied || tank.destroyed) {
      val blinkSkip = p.invulnTimer > 0f && ((sim.worldTime * 18f).toInt() % 2 == 0)
      if (!blinkSkip) {
        val spritePair = when {
          p.aimDy < -0.5f -> PixelSpriteAtlas.playerAimUp
          p.crouching -> PixelSpriteAtlas.playerCrouch
          abs(p.vx) > 15f && p.onGround -> {
            if ((p.animTimer.toInt() % 2) == 0) PixelSpriteAtlas.playerRun1 else PixelSpriteAtlas.playerRun2
          }
          else -> PixelSpriteAtlas.playerIdle
        }
        drawPixelSprite(
          img = spritePair.facing(p.facingRight),
          x = p.x - cam - 2f,
          y = p.y,
          w = 22f,
          h = p.height,
        )
      }
    }

    // Muzzle flash burst
    if (p.muzzleFlashTimer > 0f) {
      val mx = p.x - cam + p.width * 0.5f + p.aimDx * 16f
      val my = p.y + 9f + p.aimDy * 12f
      drawCircle(color = Color(0xFFFFEB3B), radius = 5.5f, center = Offset(mx, my))
      drawCircle(color = Color.White, radius = 2.8f, center = Offset(mx, my))
    }
  }

  private fun DrawScope.drawEnemies(sim: GameSimulation) {
    val cam = sim.cameraX
    for (enemy in sim.enemies) {
      if (!enemy.active || !enemy.spawned) continue
      val sx = enemy.x - cam
      if (sx + enemy.type.width < -40f || sx > sim.viewportWidth + 40f) continue

      val frameToggle = (enemy.animTimer.toInt() % 2) == 0
      val spritePair = when (enemy.type) {
        EnemyType.RIFLE_TROOPER -> if (frameToggle) PixelSpriteAtlas.rifleEnemy1 else PixelSpriteAtlas.rifleEnemy2
        EnemyType.ROCKET_BOT -> PixelSpriteAtlas.rocketEnemy1
        EnemyType.HOVER_DRONE -> if (frameToggle) PixelSpriteAtlas.droneEnemy1 else PixelSpriteAtlas.droneEnemy2
        EnemyType.SHIELD_MECH -> PixelSpriteAtlas.shieldEnemy1
        EnemyType.LASER_TURRET -> PixelSpriteAtlas.turretEnemy
        EnemyType.GHOUL_SOLDIER -> if (frameToggle) PixelSpriteAtlas.ghoulEnemy1 else PixelSpriteAtlas.ghoulEnemy2
        EnemyType.PHANTOM_WRAITH -> if (frameToggle) PixelSpriteAtlas.wraithEnemy1 else PixelSpriteAtlas.wraithEnemy2
        EnemyType.BOSS_CRAB -> PixelSpriteAtlas.bossCrab1
        EnemyType.BOSS_SIEGE_TANK -> PixelSpriteAtlas.bossTank1
        EnemyType.BOSS_DREADNOUGHT -> PixelSpriteAtlas.bossDreadnought1
        EnemyType.BOSS_BONE_REAPER -> PixelSpriteAtlas.bossBoneReaper
        EnemyType.BOSS_PHANTOM_TITAN -> PixelSpriteAtlas.bossPhantomTitan
        EnemyType.BOSS_ABYSSAL_OVERLORD -> PixelSpriteAtlas.bossAbyssalOverlord
      }

      drawPixelSprite(
        img = spritePair.facing(enemy.facingRight),
        x = sx,
        y = enemy.y,
        w = enemy.type.width,
        h = enemy.type.height,
        colorFilter = if (enemy.hitFlash > 0f) whiteFlashFilter else null,
      )

      // Compact micro HP bar for wounded non-boss multi-HP enemies
      if (!enemy.type.isBoss && enemy.hp < enemy.maxHp) {
        val ratio = (enemy.hp.toFloat() / enemy.maxHp).coerceIn(0f, 1f)
        drawRect(
          color = Color(0xAA000000),
          topLeft = Offset(sx, enemy.y - 5f),
          size = Size(enemy.type.width, 2.5f),
        )
        drawRect(
          color = Color(0xFFFF5252),
          topLeft = Offset(sx, enemy.y - 5f),
          size = Size(enemy.type.width * ratio, 2.5f),
        )
      }
    }
  }

  private fun DrawScope.drawProjectilesAndGrenades(sim: GameSimulation) {
    val cam = sim.cameraX
    for (proj in sim.projectiles) {
      if (!proj.active) continue
      val sx = proj.x - cam
      if (proj.piercing) {
        // Laser beam streak
        val tailX = sx - proj.vx * 0.035f
        val tailY = proj.y - proj.vy * 0.035f
        drawLine(
          color = proj.color,
          start = Offset(tailX, tailY),
          end = Offset(sx, proj.y),
          strokeWidth = 3.2f,
        )
        drawLine(
          color = Color.White,
          start = Offset(tailX, tailY),
          end = Offset(sx, proj.y),
          strokeWidth = 1.2f,
        )
      } else {
        drawCircle(
          color = proj.color,
          radius = proj.radius,
          center = Offset(sx, proj.y),
        )
        drawCircle(
          color = Color.White,
          radius = proj.radius * 0.45f,
          center = Offset(sx, proj.y),
        )
      }
    }

    for (g in sim.grenades) {
      if (!g.active) continue
      val sx = g.x - cam
      drawCircle(color = Color(0xFF263238), radius = 4f, center = Offset(sx, g.y))
      drawCircle(color = Color(0xFFFFB800), radius = 2f, center = Offset(sx, g.y - 1f))
    }
  }

  private fun DrawScope.drawParticles(sim: GameSimulation) {
    val cam = sim.cameraX
    for (pt in sim.particles) {
      if (!pt.active) continue
      val sx = pt.x - cam
      val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
      if (pt.isRing) {
        val progress = 1f - alpha
        drawCircle(
          color = pt.color.copy(alpha = alpha * 0.85f),
          radius = pt.size * (0.35f + progress * 0.85f),
          center = Offset(sx, pt.y),
          style = Stroke(width = 3.5f * alpha),
        )
      } else {
        val s = pt.size * (0.5f + 0.5f * alpha)
        drawRect(
          color = pt.color.copy(alpha = alpha),
          topLeft = Offset(sx - s * 0.5f, pt.y - s * 0.5f),
          size = Size(s, s),
        )
      }
    }
  }

  private fun DrawScope.drawPopups(sim: GameSimulation) {
    val cam = sim.cameraX
    drawIntoCanvas { canvas ->
      for (pop in sim.popups) {
        if (!pop.active) continue
        val alpha = (pop.life * 255f).toInt().coerceIn(0, 255)
        popupPaint.color = pop.color.toArgb()
        popupPaint.alpha = alpha
        canvas.nativeCanvas.drawText(pop.text, pop.x - cam, pop.y, popupPaint)
      }
    }
  }

  private fun DrawScope.drawCrtScanlines() {
    var y = 0f
    while (y < size.height) {
      drawLine(
        color = Color(0x16000000),
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 1.2f,
      )
      y += 4f
    }
  }

  private fun DrawScope.drawPixelSprite(
    img: ImageBitmap,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    colorFilter: ColorFilter? = null,
  ) {
    drawImage(
      image = img,
      srcOffset = IntOffset.Zero,
      srcSize = IntSize(img.width, img.height),
      dstOffset = IntOffset(x.toInt(), y.toInt()),
      dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
      filterQuality = FilterQuality.None,
      colorFilter = colorFilter,
    )
  }
}
