package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.audio.GameSfx
import com.example.game.audio.VoiceCue
import com.example.game.level.MissionCatalog
import com.example.game.level.MissionConfig
import com.example.game.model.CaptiveAlly
import com.example.game.model.Crate
import com.example.game.model.Enemy
import com.example.game.model.EnemyType
import com.example.game.model.FloatingPopup
import com.example.game.model.GamePhase
import com.example.game.model.Grenade
import com.example.game.model.HudSnapshot
import com.example.game.model.InputState
import com.example.game.model.Particle
import com.example.game.model.Pickup
import com.example.game.model.PickupType
import com.example.game.model.PlayerState
import com.example.game.model.Projectile
import com.example.game.model.SlugTank
import com.example.game.model.WeaponType
import com.example.game.model.WorldConstants
import com.example.game.model.WorldConstants.GRAVITY
import com.example.game.model.WorldConstants.GROUND_Y
import com.example.game.model.WorldConstants.JUMP_VELOCITY
import com.example.game.model.WorldConstants.PLAYER_SPEED
import com.example.game.model.WorldConstants.TANK_JUMP_VELOCITY
import com.example.game.model.WorldConstants.TANK_SPEED
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Core deterministic-friendly 60fps side-scrolling run-and-gun game simulation.
 * Uses pre-allocated entity pools so gameplay frames incur near-zero GC pressure.
 */
class GameSimulation(
  private val onSfx: (GameSfx) -> Unit = {},
  private val onVoice: (VoiceCue) -> Unit = {},
  private val onHighScoreCheck: (Int) -> Unit = {},
  private val onMissionUnlocked: (Int) -> Unit = {},
) {
  private val rng = Random(2026)

  var missionConfig: MissionConfig = MissionCatalog.buildMission(1)
    private set

  val player = PlayerState()
  var tank: SlugTank? = null
    private set

  val crates = mutableListOf<Crate>()
  val allies = mutableListOf<CaptiveAlly>()
  val enemies = mutableListOf<Enemy>()
  val pickups = mutableListOf<Pickup>()

  // Pre-allocated pools for zero-allocation 60fps gameplay
  val projectiles = Array(160) { Projectile() }
  val grenades = Array(16) { Grenade() }
  val particles = Array(220) { Particle() }
  val popups = Array(24) { FloatingPopup() }

  var cameraX: Float = 0f
    private set
  var viewportWidth: Float = 480f
  var shakeIntensity: Float = 0f
    private set
  var worldTime: Float = 0f
    private set

  var phase: GamePhase = GamePhase.PLAYING
    private set
  var score: Int = 0
    private set
  var highScore: Int = 0
  var rescuedCount: Int = 0
    private set
  var enemiesDefeated: Int = 0
    private set

  private var bossLocked = false
  private var bossWarningTimer = 0f
  private var bannerTimer = 2.2f
  private var bannerText: String? = "MISSION 1 START!"
  private var hmgBurstAngleIndex = 0
  private var prevJumpHeld = false
  private var dropThroughTimer = 0f
  private var totalMissionEnemies = 1

  init {
    startMission(missionNumber = 1, keepScore = false)
  }

  fun startMission(missionNumber: Int, keepScore: Boolean) {
    val clamped = missionNumber.coerceIn(1, MissionCatalog.TOTAL_MISSIONS)
    missionConfig = MissionCatalog.buildMission(clamped)
    crates.clear()
    crates.addAll(missionConfig.crates.map { it.copy() })
    allies.clear()
    allies.addAll(missionConfig.allies.map { it.copy() })
    enemies.clear()
    enemies.addAll(missionConfig.enemies.map { it.copy() })
    totalMissionEnemies = enemies.size.coerceAtLeast(1)
    pickups.clear()
    tank = missionConfig.tank?.copy()

    projectiles.forEach { it.active = false }
    grenades.forEach { it.active = false }
    particles.forEach { it.active = false }
    popups.forEach { it.active = false }

    if (!keepScore) {
      score = 0
      player.lives = 3
      player.weapon = WeaponType.PISTOL
      player.ammo = -1
      player.grenades = 10
      rescuedCount = 0
      enemiesDefeated = 0
    } else {
      player.grenades = max(player.grenades, 8)
    }

    player.x = 48f
    player.y = GROUND_Y - player.height
    player.vx = 0f
    player.vy = 0f
    player.hp = player.maxHp
    player.facingRight = true
    player.onGround = true
    player.crouching = false
    player.invulnTimer = 1.2f
    player.fireCooldown = 0f
    player.muzzleFlashTimer = 0f
    player.coyoteTimer = 0f
    player.jumpBufferTimer = 0f

    cameraX = 0f
    shakeIntensity = 0f
    bossLocked = false
    bossWarningTimer = 0f
    phase = GamePhase.PLAYING
    bannerText = "MISSION ${missionConfig.number}: ${missionConfig.title}"
    bannerTimer = 2.4f
    prevJumpHeld = false
    dropThroughTimer = 0f

    if (missionConfig.isHorror) {
      onSfx(GameSfx.HORROR_STINGER)
    }
    val missionCue = when (missionConfig.number) {
      1 -> VoiceCue.MISSION_1
      2 -> VoiceCue.MISSION_2
      3 -> VoiceCue.MISSION_3
      4 -> VoiceCue.MISSION_4
      5 -> VoiceCue.MISSION_5
      else -> VoiceCue.MISSION_6
    }
    onVoice(missionCue)
  }

  fun togglePause() {
    phase = when (phase) {
      GamePhase.PLAYING -> GamePhase.PAUSED
      GamePhase.PAUSED -> GamePhase.PLAYING
      else -> phase
    }
  }

  fun step(rawDt: Float, input: InputState) {
    if (phase == GamePhase.PAUSED || phase == GamePhase.GAME_OVER ||
      phase == GamePhase.MISSION_COMPLETE || phase == GamePhase.VICTORY
    ) {
      return
    }

    val dt = rawDt.coerceIn(0.001f, 0.033f)
    worldTime += dt

    if (bannerTimer > 0f) {
      bannerTimer -= dt
      if (bannerTimer <= 0f) bannerText = null
    }
    if (shakeIntensity > 0f) {
      shakeIntensity = max(0f, shakeIntensity - dt * 18f)
    }

    if (phase == GamePhase.BOSS_WARNING) {
      bossWarningTimer -= dt
      val arenaCam = max(0f, missionConfig.worldWidth - viewportWidth)
      cameraX += (arenaCam - cameraX) * min(1f, 5.5f * dt)
      updateParticlesAndPopups(dt)
      if (bossWarningTimer <= 0f) {
        cameraX = arenaCam
        phase = GamePhase.PLAYING
        bannerText = null
      }
      return
    }

    updatePlayer(dt, input)
    updateTank(dt)
    updateEnemies(dt)
    updateProjectiles(dt)
    updateGrenades(dt)
    updatePickups(dt)
    updateAllies(dt)
    updateCrates(dt)
    updateParticlesAndPopups(dt)
    updateCamera(dt)
  }

  private fun updatePlayer(dt: Float, input: InputState) {
    val activeTank = tank?.takeIf { it.occupied && !it.destroyed }
    val inTank = activeTank != null

    if (player.invulnTimer > 0f) player.invulnTimer -= dt
    if (player.fireCooldown > 0f) player.fireCooldown -= dt
    if (player.muzzleFlashTimer > 0f) player.muzzleFlashTimer -= dt
    if (dropThroughTimer > 0f) dropThroughTimer -= dt

    // Jump edge & buffer handling
    val jumpJustPressed = input.jumpHeld && !prevJumpHeld
    prevJumpHeld = input.jumpHeld
    if (jumpJustPressed) {
      player.jumpBufferTimer = 0.11f
    } else if (player.jumpBufferTimer > 0f) {
      player.jumpBufferTimer -= dt
    }

    // Eject from tank if requested
    if (activeTank != null && input.ejectPressed) {
      activeTank.occupied = false
      player.x = activeTank.x + 8f
      player.y = activeTank.y - player.height - 2f
      player.vy = -190f
      player.onGround = false
      player.invulnTimer = 1.0f
      onSfx(GameSfx.JUMP)
      spawnPopup("EJECT!", player.x, player.y - 8f, Color(0xFF00E5FF))
      return
    }

    val moveDeadzone = 0.15f
    val moveDir = if (abs(input.moveX) > moveDeadzone) input.moveX.coerceIn(-1f, 1f) else 0f
    if (moveDir > 0.05f) player.facingRight = true
    else if (moveDir < -0.05f) player.facingRight = false

    val aimDown = input.aimY > 0.55f
    val aimUp = input.aimY < -0.45f
    player.crouching = !inTank && player.onGround && aimDown && abs(moveDir) < 0.3f

    // Determine 8-directional aim vector
    val dirSign = if (player.facingRight) 1f else -1f
    if (aimUp) {
      if (abs(moveDir) > 0.35f) {
        player.aimDx = dirSign * 0.707f
        player.aimDy = -0.707f
      } else {
        player.aimDx = 0f
        player.aimDy = -1f
      }
    } else if (!player.onGround && aimDown) {
      player.aimDx = 0f
      player.aimDy = 1f
    } else {
      player.aimDx = dirSign
      player.aimDy = 0f
    }

    val maxSpeed = if (inTank) TANK_SPEED else if (player.crouching) PLAYER_SPEED * 0.45f else PLAYER_SPEED
    val targetVx = moveDir * maxSpeed
    val accel = if (player.onGround) 16f else 10f
    player.vx += (targetVx - player.vx) * min(1f, accel * dt)
    if (abs(player.vx) < 2f && moveDir == 0f) player.vx = 0f

    if (player.onGround) {
      player.coyoteTimer = 0.09f
    } else if (player.coyoteTimer > 0f) {
      player.coyoteTimer -= dt
    }

    // Drop through one-way platforms when holding down and pressing jump
    if (player.jumpBufferTimer > 0f && aimDown && !inTank && player.onGround &&
      player.y + player.height < GROUND_Y - 2f
    ) {
      dropThroughTimer = 0.22f
      player.onGround = false
      player.coyoteTimer = 0f
      player.jumpBufferTimer = 0f
      player.y += 4f
    } else if (player.jumpBufferTimer > 0f && player.coyoteTimer > 0f) {
      player.vy = if (inTank) TANK_JUMP_VELOCITY else JUMP_VELOCITY
      player.onGround = false
      player.coyoteTimer = 0f
      player.jumpBufferTimer = 0f
      onSfx(GameSfx.JUMP)
    }

    // Variable jump release smoothing
    if (!input.jumpHeld && player.vy < -95f) {
      player.vy *= 0.88f
    }

    player.vy = min(460f, player.vy + GRAVITY * dt)

    val entityW = activeTank?.width ?: player.width
    val entityH = activeTank?.height ?: player.height

    val prevBottom = player.y + entityH
    player.x += player.vx * dt
    player.y += player.vy * dt

    // Keep player inside active camera bounds
    val minX = cameraX + 4f
    val maxX = if (bossLocked) {
      cameraX + viewportWidth - entityW - 4f
    } else {
      missionConfig.worldWidth - entityW - 8f
    }
    player.x = player.x.coerceIn(minX, max(minX, maxX))

    // Ground & one-way platform collision
    player.onGround = false
    if (player.vy >= 0f && dropThroughTimer <= 0f) {
      for (plat in missionConfig.platforms) {
        val overlapX = player.x + entityW - 4f > plat.x && player.x + 4f < plat.x + plat.width
        if (overlapX && prevBottom <= plat.y + 4f && player.y + entityH >= plat.y) {
          player.y = plat.y - entityH
          player.vy = 0f
          player.onGround = true
          break
        }
      }
    }

    if (player.y + entityH >= GROUND_Y) {
      player.y = GROUND_Y - entityH
      player.vy = 0f
      player.onGround = true
    }

    if (abs(player.vx) > 12f && player.onGround) {
      player.animTimer += dt * (abs(player.vx) / 36f)
    }

    // Sync tank position if occupied
    if (activeTank != null) {
      activeTank.x = player.x
      activeTank.y = player.y
      activeTank.facingRight = player.facingRight
      activeTank.onGround = player.onGround
      activeTank.vy = player.vy
      if (abs(player.vx) > 10f) {
        activeTank.treadTimer += dt * 10f
      }
    } else {
      // Check boarding an unoccupied parked tank
      val parked = tank
      if (parked != null && !parked.destroyed && !parked.occupied && parked.hp > 0) {
        if (rectsOverlap(
            player.x, player.y, player.width, player.height,
            parked.x + 4f, parked.y, parked.width - 8f, parked.height
          )
        ) {
          parked.occupied = true
          player.x = parked.x
          player.y = parked.y
          player.invulnTimer = 0.6f
          onSfx(GameSfx.TANK_BOARD)
          onVoice(VoiceCue.TANK_BOARD)
          spawnPopup("SV-01 TANK!", parked.x + 8f, parked.y - 12f, Color(0xFF7CB342))
        }
      }
    }

    // Firing weapons
    if (input.fireHeld && player.fireCooldown <= 0f) {
      firePlayerWeapon(inTank)
    }

    // Grenade / Tank heavy shell
    if (input.grenadePressed) {
      if (activeTank != null && activeTank.cannonCooldown <= 0f) {
        activeTank.cannonCooldown = 0.55f
        val dir = if (player.facingRight) 1f else -1f
        spawnProjectile(
          fromPlayer = true,
          x = activeTank.x + if (player.facingRight) activeTank.width + 2f else -4f,
          y = activeTank.y + 8f,
          vx = dir * 270f,
          vy = -24f,
          damage = 6,
          radius = 5f,
          color = Color(0xFFFFB800),
          explosive = true,
        )
        onSfx(GameSfx.ROCKET)
        shakeIntensity = max(shakeIntensity, 2.5f)
      } else if (!inTank && player.grenades > 0) {
        player.grenades -= 1
        throwGrenade()
      }
    }
  }

  private fun firePlayerWeapon(inTank: Boolean) {
    if (inTank) {
      // Tank twin vulcan rapid fire
      player.fireCooldown = 0.085f
      player.muzzleFlashTimer = 0.06f
      val startX = player.x + if (player.facingRight) 40f else 2f
      val startY = player.y + 11f
      val angleOffset = (rng.nextFloat() - 0.5f) * 0.07f
      val baseAngle = kotlin.math.atan2(player.aimDy.toDouble(), player.aimDx.toDouble()).toFloat() + angleOffset
      spawnProjectile(
        fromPlayer = true,
        x = startX,
        y = startY,
        vx = cos(baseAngle) * 340f,
        vy = sin(baseAngle) * 340f,
        damage = 2,
        radius = 3.2f,
        color = Color(0xFFFFEB3B),
      )
      onSfx(GameSfx.HEAVY_MG)
      return
    }

    val weapon = player.weapon
    player.fireCooldown = weapon.cooldownSec
    player.muzzleFlashTimer = 0.07f

    val originX = player.x + player.width * 0.5f + player.aimDx * 11f
    val crouchOffset = if (player.crouching) 5f else 0f
    val originY = player.y + 9f + crouchOffset + player.aimDy * 9f
    val baseAngle = kotlin.math.atan2(player.aimDy.toDouble(), player.aimDx.toDouble()).toFloat()

    when (weapon) {
      WeaponType.PISTOL -> {
        spawnProjectile(
          fromPlayer = true,
          x = originX,
          y = originY,
          vx = cos(baseAngle) * 310f,
          vy = sin(baseAngle) * 310f,
          damage = 1,
          radius = 2.6f,
          color = Color(0xFFFFF176),
        )
        onSfx(GameSfx.PISTOL)
      }

      WeaponType.HEAVY_MG -> {
        val sweep = listOf(-0.08f, 0f, 0.08f)[hmgBurstAngleIndex % 3]
        hmgBurstAngleIndex++
        val ang = baseAngle + sweep
        spawnProjectile(
          fromPlayer = true,
          x = originX,
          y = originY,
          vx = cos(ang) * 360f,
          vy = sin(ang) * 360f,
          damage = 2,
          radius = 3.2f,
          color = Color(0xFFFFB800),
        )
        onSfx(GameSfx.HEAVY_MG)
      }

      WeaponType.SHOTGUN -> {
        for (i in -2..2) {
          val ang = baseAngle + i * 0.11f
          spawnProjectile(
            fromPlayer = true,
            x = originX,
            y = originY,
            vx = cos(ang) * 290f,
            vy = sin(ang) * 290f,
            damage = 2,
            radius = 3.4f,
            color = Color(0xFFFF7043),
            life = 0.42f,
          )
        }
        shakeIntensity = max(shakeIntensity, 2.2f)
        onSfx(GameSfx.SHOTGUN)
      }

      WeaponType.ROCKET -> {
        spawnProjectile(
          fromPlayer = true,
          x = originX,
          y = originY,
          vx = cos(baseAngle) * 245f,
          vy = sin(baseAngle) * 245f,
          damage = 6,
          radius = 4.6f,
          color = Color(0xFFFF5722),
          explosive = true,
        )
        onSfx(GameSfx.ROCKET)
      }

      WeaponType.LASER -> {
        spawnProjectile(
          fromPlayer = true,
          x = originX,
          y = originY,
          vx = cos(baseAngle) * 440f,
          vy = sin(baseAngle) * 440f,
          damage = 3,
          radius = 3.8f,
          color = Color(0xFF00E5FF),
          piercing = true,
        )
        onSfx(GameSfx.LASER)
      }
    }

    if (weapon != WeaponType.PISTOL) {
      player.ammo -= 1
      if (player.ammo <= 0) {
        player.weapon = WeaponType.PISTOL
        player.ammo = -1
        spawnPopup("PISTOL", player.x, player.y - 10f, Color.White)
      }
    }
  }

  private fun throwGrenade() {
    val slot = grenades.firstOrNull { !it.active } ?: return
    val dir = if (player.facingRight) 1f else -1f
    slot.active = true
    slot.x = player.x + player.width * 0.5f
    slot.y = player.y + 6f
    slot.vx = dir * 155f + player.vx * 0.35f
    slot.vy = -215f
    slot.bounces = 0
    slot.fuse = 1.5f
    slot.spin = 0f
    onSfx(GameSfx.GRENADE_THROW)
  }

  private fun updateTank(dt: Float) {
    val t = tank ?: return
    if (t.hitFlash > 0f) t.hitFlash -= dt
    if (t.cannonCooldown > 0f) t.cannonCooldown -= dt
    if (!t.occupied && !t.destroyed) {
      t.vy = min(400f, t.vy + GRAVITY * dt)
      t.y += t.vy * dt
      if (t.y + t.height >= GROUND_Y) {
        t.y = GROUND_Y - t.height
        t.vy = 0f
        t.onGround = true
      }
    }
  }

  private fun updateEnemies(dt: Float) {
    val playerCenterX = player.x + (if (tank?.occupied == true) 21f else player.width * 0.5f)
    val playerCenterY = player.y + 12f

    // Trigger boss arena lock
    if (!bossLocked && player.x >= missionConfig.bossTriggerX) {
      val bossAlive = enemies.any { it.active && it.type.isBoss }
      if (bossAlive) {
        bossLocked = true
        phase = GamePhase.BOSS_WARNING
        bossWarningTimer = 1.9f
        bannerText = "WARNING: ${missionConfig.bossName}!"
        bannerTimer = 2.1f
        onSfx(if (missionConfig.isHorror) GameSfx.HORROR_STINGER else GameSfx.BOSS_SIREN)
        onVoice(VoiceCue.BOSS_WARNING)
        enemies.filter { it.type.isBoss }.forEach { it.spawned = true }
      }
    }

    for (enemy in enemies) {
      if (!enemy.active) continue
      if (enemy.hitFlash > 0f) enemy.hitFlash -= dt

      // Wake enemy when near camera view
      if (!enemy.spawned) {
        if (enemy.x <= cameraX + viewportWidth + 32f) {
          enemy.spawned = true
          if (enemy.type == EnemyType.PHANTOM_WRAITH) {
            onSfx(GameSfx.GHOST_WAIL)
          }
        } else {
          continue
        }
      }

      enemy.aiTimer += dt
      enemy.animTimer += dt * 6f
      enemy.fireCooldown -= dt

      val ex = enemy.x + enemy.type.width * 0.5f
      val ey = enemy.y + enemy.type.height * 0.5f
      enemy.facingRight = playerCenterX > ex

      when (enemy.type) {
        EnemyType.RIFLE_TROOPER -> {
          val dist = abs(playerCenterX - ex)
          enemy.vx = when {
            dist > 145f -> if (enemy.facingRight) 48f else -48f
            dist < 65f -> if (enemy.facingRight) -32f else 32f
            else -> 0f
          }
          enemy.x = (enemy.x + enemy.vx * dt).coerceIn(cameraX - 20f, missionConfig.worldWidth - 20f)
          if (enemy.fireCooldown <= 0f && dist < viewportWidth * 0.85f) {
            enemy.fireCooldown = 1.65f + rng.nextFloat() * 0.6f
            fireEnemyShot(ex, enemy.y + 8f, playerCenterX, playerCenterY, speed = 155f, color = Color(0xFFFF5252))
          }
        }

        EnemyType.ROCKET_BOT -> {
          val dist = abs(playerCenterX - ex)
          enemy.vx = if (dist > 180f) (if (enemy.facingRight) 32f else -32f) else 0f
          enemy.x += enemy.vx * dt
          if (enemy.fireCooldown <= 0f && dist < viewportWidth * 0.9f) {
            enemy.fireCooldown = 2.2f + rng.nextFloat() * 0.5f
            fireEnemyShot(
              ex, enemy.y + 6f, playerCenterX, playerCenterY - 8f,
              speed = 135f, radius = 4f, color = Color(0xFFFF9800), explosive = true
            )
          }
        }

        EnemyType.HOVER_DRONE -> {
          val targetX = playerCenterX + sin(enemy.aiTimer * 1.4f) * 85f
          enemy.vx = ((targetX - ex).coerceIn(-68f, 68f))
          enemy.x += enemy.vx * dt
          enemy.y = enemy.baseY + sin(enemy.aiTimer * 3.2f) * 14f
          if (enemy.fireCooldown <= 0f) {
            enemy.fireCooldown = 1.85f
            fireEnemyShot(ex, enemy.y + 10f, playerCenterX, playerCenterY, speed = 145f, color = Color(0xFF00E5FF))
          }
        }

        EnemyType.SHIELD_MECH -> {
          val dist = abs(playerCenterX - ex)
          enemy.vx = if (dist > 70f) (if (enemy.facingRight) 28f else -28f) else 0f
          enemy.x += enemy.vx * dt
          if (enemy.fireCooldown <= 0f && dist < viewportWidth * 0.8f) {
            enemy.fireCooldown = 2.0f
            fireEnemyShot(ex, enemy.y + 10f, playerCenterX, playerCenterY, speed = 165f, color = Color(0xFFE040FB))
            fireEnemyShot(ex, enemy.y + 10f, playerCenterX, playerCenterY - 25f, speed = 155f, color = Color(0xFFE040FB))
          }
        }

        EnemyType.LASER_TURRET -> {
          if (enemy.fireCooldown <= 0f && abs(playerCenterX - ex) < viewportWidth * 0.85f) {
            enemy.fireCooldown = 1.55f
            fireEnemyShot(ex, enemy.y + 4f, playerCenterX, playerCenterY, speed = 195f, color = Color(0xFF00E5FF))
          }
        }

        EnemyType.GHOUL_SOLDIER -> {
          val dist = abs(playerCenterX - ex)
          enemy.vx = when {
            dist > 55f -> if (enemy.facingRight) 64f else -64f
            else -> 0f
          }
          enemy.x = (enemy.x + enemy.vx * dt).coerceIn(cameraX - 20f, missionConfig.worldWidth - 20f)
          if (enemy.fireCooldown <= 0f && dist < viewportWidth * 0.85f) {
            enemy.fireCooldown = 1.45f + rng.nextFloat() * 0.5f
            fireEnemyShot(ex, enemy.y + 8f, playerCenterX, playerCenterY, speed = 165f, color = Color(0xFFE040FB))
          }
        }

        EnemyType.PHANTOM_WRAITH -> {
          val targetX = playerCenterX + sin(enemy.aiTimer * 1.6f) * 78f
          enemy.vx = (targetX - ex).coerceIn(-76f, 76f)
          enemy.x += enemy.vx * dt
          enemy.y = enemy.baseY + sin(enemy.aiTimer * 3.8f) * 18f
          if (enemy.fireCooldown <= 0f) {
            enemy.fireCooldown = 1.7f
            fireEnemyShot(ex, enemy.y + 10f, playerCenterX, playerCenterY, speed = 155f, color = Color(0xFF00E5FF))
            fireEnemyShot(ex, enemy.y + 10f, playerCenterX, playerCenterY - 26f, speed = 148f, color = Color(0xFFAB47BC))
          }
        }

        EnemyType.BOSS_CRAB -> updateBossCrab(enemy, dt, playerCenterX, playerCenterY)
        EnemyType.BOSS_SIEGE_TANK -> updateBossTank(enemy, dt, playerCenterX, playerCenterY)
        EnemyType.BOSS_DREADNOUGHT -> updateBossDreadnought(enemy, dt, playerCenterX, playerCenterY)
        EnemyType.BOSS_BONE_REAPER -> updateBossBoneReaper(enemy, dt, playerCenterX, playerCenterY)
        EnemyType.BOSS_PHANTOM_TITAN -> updateBossPhantomTitan(enemy, dt, playerCenterX, playerCenterY)
        EnemyType.BOSS_ABYSSAL_OVERLORD -> updateBossAbyssalOverlord(enemy, dt, playerCenterX, playerCenterY)
      }
    }
  }

  private fun updateBossCrab(boss: Enemy, dt: Float, px: Float, py: Float) {
    val minArenaX = cameraX + viewportWidth * 0.42f
    val maxArenaX = cameraX + viewportWidth - boss.type.width - 10f
    val targetX = minArenaX + (maxArenaX - minArenaX) * (0.5f + 0.45f * sin(boss.aiTimer * 0.9f))
    boss.x += (targetX - boss.x).coerceIn(-65f * dt, 65f * dt)

    if (boss.fireCooldown <= 0f) {
      val phaseFast = boss.hp < boss.maxHp / 2
      boss.fireCooldown = if (phaseFast) 1.05f else 1.45f
      val bx = boss.x + 12f
      val by = boss.y + 18f
      // Fan spread of 3 plasma shells
      for (offsetY in listOf(-32f, 0f, 32f)) {
        fireEnemyShot(bx, by, px, py + offsetY, speed = 160f, radius = 4f, color = Color(0xFFFF9800))
      }
      if (phaseFast) {
        fireEnemyShot(boss.x + 30f, boss.y + 8f, px, py - 15f, speed = 140f, radius = 5f, color = Color(0xFFFF5252), explosive = true)
      }
    }
  }

  private fun updateBossTank(boss: Enemy, dt: Float, px: Float, py: Float) {
    val minArenaX = cameraX + viewportWidth * 0.44f
    val maxArenaX = cameraX + viewportWidth - boss.type.width - 8f
    val patrol = (sin(boss.aiTimer * 0.75f) * 0.5f + 0.5f)
    val desiredX = minArenaX + (maxArenaX - minArenaX) * patrol
    boss.x += (desiredX - boss.x).coerceIn(-55f * dt, 55f * dt)

    if (boss.fireCooldown <= 0f) {
      val enraged = boss.hp < boss.maxHp / 2
      boss.fireCooldown = if (enraged) 0.95f else 1.35f
      // Main heavy cannon + upper laser pod
      fireEnemyShot(boss.x + 4f, boss.y + 14f, px, py, speed = 180f, radius = 5f, color = Color(0xFFFF5722), explosive = true)
      fireEnemyShot(boss.x + 28f, boss.y + 6f, px, py - 24f, speed = 175f, radius = 3.5f, color = Color(0xFF00E5FF))
      if (enraged) {
        fireEnemyShot(boss.x + 28f, boss.y + 6f, px, py + 18f, speed = 175f, radius = 3.5f, color = Color(0xFF00E5FF))
      }
    }
  }

  private fun updateBossDreadnought(boss: Enemy, dt: Float, px: Float, py: Float) {
    val minArenaX = cameraX + viewportWidth * 0.25f
    val maxArenaX = cameraX + viewportWidth - boss.type.width - 12f
    val targetX = minArenaX + (maxArenaX - minArenaX) * (0.5f + 0.48f * sin(boss.aiTimer * 0.85f))
    val targetY = 66f + sin(boss.aiTimer * 1.9f) * 26f
    boss.x += (targetX - boss.x).coerceIn(-80f * dt, 80f * dt)
    boss.y += (targetY - boss.y).coerceIn(-55f * dt, 55f * dt)

    if (boss.fireCooldown <= 0f) {
      val enraged = boss.hp < boss.maxHp / 2
      boss.fireCooldown = if (enraged) 0.9f else 1.25f
      val bx = boss.x + boss.type.width * 0.5f
      val by = boss.y + boss.type.height - 6f
      for (dx in listOf(-65f, 0f, 65f)) {
        fireEnemyShot(bx, by, px + dx, py, speed = 165f, radius = 4f, color = Color(0xFFE040FB))
      }
      if (enraged) {
        fireEnemyShot(bx - 16f, by, px, py, speed = 190f, radius = 5f, color = Color(0xFFFF5252), explosive = true)
      }
    }
  }

  private fun updateBossBoneReaper(boss: Enemy, dt: Float, px: Float, py: Float) {
    val minArenaX = cameraX + viewportWidth * 0.4f
    val maxArenaX = cameraX + viewportWidth - boss.type.width - 10f
    val targetX = minArenaX + (maxArenaX - minArenaX) * (0.5f + 0.46f * sin(boss.aiTimer * 1.05f))
    boss.x += (targetX - boss.x).coerceIn(-74f * dt, 74f * dt)

    if (boss.fireCooldown <= 0f) {
      val enraged = boss.hp < boss.maxHp / 2
      boss.fireCooldown = if (enraged) 0.9f else 1.25f
      val bx = boss.x + 14f
      val by = boss.y + 18f
      for (dy in listOf(-36f, 0f, 36f)) {
        fireEnemyShot(bx, by, px, py + dy, speed = 175f, radius = 4f, color = Color(0xFFAB47BC))
      }
      if (enraged) {
        onSfx(GameSfx.GHOST_WAIL)
        fireEnemyShot(boss.x + 32f, boss.y + 10f, px, py - 10f, speed = 160f, radius = 5f, color = Color(0xFFFF1744), explosive = true)
      }
    }
  }

  private fun updateBossPhantomTitan(boss: Enemy, dt: Float, px: Float, py: Float) {
    val minArenaX = cameraX + viewportWidth * 0.42f
    val maxArenaX = cameraX + viewportWidth - boss.type.width - 8f
    val desiredX = minArenaX + (maxArenaX - minArenaX) * (sin(boss.aiTimer * 0.8f) * 0.5f + 0.5f)
    boss.x += (desiredX - boss.x).coerceIn(-64f * dt, 64f * dt)

    if (boss.fireCooldown <= 0f) {
      val enraged = boss.hp < boss.maxHp / 2
      boss.fireCooldown = if (enraged) 0.85f else 1.18f
      fireEnemyShot(boss.x + 6f, boss.y + 18f, px, py, speed = 185f, radius = 5f, color = Color(0xFFFF3D57), explosive = true)
      for (dy in listOf(-28f, 22f)) {
        fireEnemyShot(boss.x + 26f, boss.y + 8f, px, py + dy, speed = 185f, radius = 3.5f, color = Color(0xFF00E5FF))
      }
    }
  }

  private fun updateBossAbyssalOverlord(boss: Enemy, dt: Float, px: Float, py: Float) {
    val minArenaX = cameraX + viewportWidth * 0.22f
    val maxArenaX = cameraX + viewportWidth - boss.type.width - 10f
    val targetX = minArenaX + (maxArenaX - minArenaX) * (0.5f + 0.48f * sin(boss.aiTimer * 0.95f))
    val targetY = 60f + sin(boss.aiTimer * 2.1f) * 28f
    boss.x += (targetX - boss.x).coerceIn(-88f * dt, 88f * dt)
    boss.y += (targetY - boss.y).coerceIn(-62f * dt, 62f * dt)

    if (boss.fireCooldown <= 0f) {
      val enraged = boss.hp < boss.maxHp / 2
      boss.fireCooldown = if (enraged) 0.78f else 1.12f
      val bx = boss.x + boss.type.width * 0.5f
      val by = boss.y + boss.type.height - 6f
      val spread = if (enraged) listOf(-95f, -48f, 0f, 48f, 95f) else listOf(-70f, 0f, 70f)
      for (dx in spread) {
        fireEnemyShot(bx, by, px + dx, py, speed = 175f, radius = 4f, color = Color(0xFFFF1744))
      }
      fireEnemyShot(bx, by, px, py, speed = 195f, radius = 5.5f, color = Color(0xFFAB47BC), explosive = true)
    }
  }

  private fun fireEnemyShot(
    x: Float,
    y: Float,
    targetX: Float,
    targetY: Float,
    speed: Float,
    radius: Float = 3f,
    color: Color,
    explosive: Boolean = false,
  ) {
    val dx = targetX - x
    val dy = targetY - y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    spawnProjectile(
      fromPlayer = false,
      x = x,
      y = y,
      vx = (dx / len) * speed,
      vy = (dy / len) * speed,
      damage = 1,
      radius = radius,
      color = color,
      explosive = explosive,
    )
  }

  private fun updateProjectiles(dt: Float) {
    val activeTank = tank?.takeIf { it.occupied && !it.destroyed }
    val pWidth = activeTank?.width ?: player.width
    val pHeight = activeTank?.height ?: if (player.crouching) 16f else player.height
    val pTop = if (activeTank == null && player.crouching) player.y + 8f else player.y

    for (proj in projectiles) {
      if (!proj.active) continue
      proj.life -= dt
      if (proj.life <= 0f) {
        proj.active = false
        continue
      }

      proj.x += proj.vx * dt
      proj.y += proj.vy * dt

      if (proj.explosive && rng.nextFloat() < 0.45f) {
        spawnParticle(proj.x, proj.y, 0f, -12f, size = 2.5f, color = Color(0xFFB0BEC5), life = 0.2f)
      }

      // Offscreen or ground impact
      if (proj.x < cameraX - 30f || proj.x > cameraX + viewportWidth + 40f ||
        proj.y < -20f || proj.y >= GROUND_Y
      ) {
        if (proj.explosive && proj.y >= GROUND_Y) {
          triggerExplosion(proj.x, GROUND_Y - 4f, radius = 34f, damage = proj.damage, fromPlayer = proj.fromPlayer)
        }
        proj.active = false
        continue
      }

      if (proj.fromPlayer) {
        var consumed = false

        // Hit crates
        for (crate in crates) {
          if (crate.hp > 0 && pointInRect(proj.x, proj.y, crate.x, crate.y, crate.width, crate.height)) {
            damageCrate(crate, proj.damage)
            if (proj.explosive) {
              triggerExplosion(proj.x, proj.y, radius = 36f, damage = proj.damage, fromPlayer = true)
            }
            if (!proj.piercing) {
              proj.active = false
              consumed = true
              break
            }
          }
        }
        if (consumed) continue

        // Free captive allies by shooting bonds
        for (ally in allies) {
          if (!ally.rescued && pointInRect(proj.x, proj.y, ally.x, ally.y, ally.width, ally.height)) {
            rescueAlly(ally)
            if (!proj.piercing) {
              proj.active = false
              consumed = true
              break
            }
          }
        }
        if (consumed) continue

        // Hit enemies
        for (enemy in enemies) {
          if (!enemy.active || !enemy.spawned) continue
          if (proj.hitEnemyIds == enemy.id) continue
          if (pointInRect(proj.x, proj.y, enemy.x, enemy.y, enemy.type.width, enemy.type.height)) {
            if (proj.explosive) {
              triggerExplosion(proj.x, proj.y, radius = 42f, damage = proj.damage, fromPlayer = true)
              proj.active = false
              break
            } else {
              damageEnemy(enemy, proj.damage)
              spawnSparkBurst(proj.x, proj.y, proj.color, count = 4)
              if (proj.piercing) {
                proj.hitEnemyIds = enemy.id
              } else {
                proj.active = false
                break
              }
            }
          }
        }
      } else {
        // Enemy projectile vs Player / Tank
        if (pointInRect(proj.x, proj.y, player.x + 2f, pTop + 2f, pWidth - 4f, pHeight - 4f)) {
          if (proj.explosive) {
            triggerExplosion(proj.x, proj.y, radius = 26f, damage = 1, fromPlayer = false)
          } else {
            damagePlayer(1)
          }
          proj.active = false
        }
      }
    }
  }

  private fun updateGrenades(dt: Float) {
    for (g in grenades) {
      if (!g.active) continue
      g.fuse -= dt
      g.spin += dt * 12f
      g.vy = min(380f, g.vy + GRAVITY * 0.85f * dt)
      g.x += g.vx * dt
      g.y += g.vy * dt

      if (g.y >= GROUND_Y - 4f) {
        g.y = GROUND_Y - 4f
        g.vy = -abs(g.vy) * 0.52f
        g.vx *= 0.72f
        g.bounces++
      }

      val hitEnemy = enemies.any {
        it.active && it.spawned && pointInRect(g.x, g.y, it.x, it.y, it.type.width, it.type.height)
      }
      val hitCrate = crates.any {
        it.hp > 0 && pointInRect(g.x, g.y, it.x, it.y, it.width, it.height)
      }

      if (hitEnemy || hitCrate || g.bounces >= 2 || g.fuse <= 0f) {
        triggerExplosion(g.x, g.y, radius = 50f, damage = 8, fromPlayer = true)
        g.active = false
      }
    }
  }

  private fun triggerExplosion(cx: Float, cy: Float, radius: Float, damage: Int, fromPlayer: Boolean) {
    onSfx(GameSfx.EXPLOSION)
    shakeIntensity = max(shakeIntensity, if (radius > 40f) 6.5f else 4f)

    // Visual expanding ring + fireballs + debris
    spawnParticle(cx, cy, 0f, 0f, size = radius, color = Color(0xFFFFB800), life = 0.28f, isRing = true)
    for (i in 0 until 14) {
      val ang = rng.nextFloat() * 2f * PI.toFloat()
      val spd = 35f + rng.nextFloat() * 110f
      val c = when (i % 3) {
        0 -> Color(0xFFFFEB3B)
        1 -> Color(0xFFFF5722)
        else -> Color(0xFFFFFFFF)
      }
      spawnParticle(
        cx, cy, cos(ang) * spd, sin(ang) * spd - 20f,
        size = 3f + rng.nextFloat() * 4f,
        color = c,
        life = 0.25f + rng.nextFloat() * 0.25f,
        gravityScale = 0.35f,
      )
    }

    if (fromPlayer) {
      for (crate in crates) {
        if (crate.hp > 0) {
          val dist = hypot(cx - (crate.x + crate.width * 0.5f), cy - (crate.y + crate.height * 0.5f))
          if (dist <= radius + 12f) damageCrate(crate, damage)
        }
      }
      for (enemy in enemies) {
        if (enemy.active && enemy.spawned) {
          val dist = hypot(
            cx - (enemy.x + enemy.type.width * 0.5f),
            cy - (enemy.y + enemy.type.height * 0.5f)
          )
          if (dist <= radius + enemy.type.width * 0.45f) {
            damageEnemy(enemy, damage)
          }
        }
      }
    } else {
      val activeTank = tank?.takeIf { it.occupied && !it.destroyed }
      val pw = activeTank?.width ?: player.width
      val ph = activeTank?.height ?: player.height
      val dist = hypot(cx - (player.x + pw * 0.5f), cy - (player.y + ph * 0.5f))
      if (dist <= radius + 10f) {
        damagePlayer(1)
      }
    }
  }

  private fun damageCrate(crate: Crate, dmg: Int) {
    crate.hp -= dmg
    crate.hitFlash = 0.1f
    if (crate.hp <= 0) {
      score += 50
      spawnSparkBurst(crate.x + crate.width * 0.5f, crate.y + 8f, Color(0xFFD7CCC8), 8)
      pickups.add(Pickup(type = crate.dropType, x = crate.x + 3f, y = crate.y))
    }
  }

  private fun rescueAlly(ally: CaptiveAlly) {
    if (ally.rescued) return
    ally.rescued = true
    ally.saluteTimer = 1.1f
    rescuedCount++
    score += 300
    onSfx(GameSfx.PICKUP)
    onVoice(VoiceCue.ALLY_RESCUED)
    spawnPopup("THANK YOU! +300", ally.x - 10f, ally.y - 10f, Color(0xFF00E5FF))
    pickups.add(Pickup(type = ally.dropType, x = ally.x + 2f, y = ally.y - 4f))
  }

  private fun damageEnemy(enemy: Enemy, dmg: Int) {
    enemy.hp -= dmg
    enemy.hitFlash = 0.08f
    if (enemy.hp <= 0) {
      enemy.active = false
      enemiesDefeated++
      score += enemy.type.scoreValue
      onHighScoreCheck(score)
      spawnPopup("+${enemy.type.scoreValue}", enemy.x, enemy.y - 6f, Color(0xFFFFB800))

      if (enemy.type.isBoss) {
        triggerExplosion(
          enemy.x + enemy.type.width * 0.5f,
          enemy.y + enemy.type.height * 0.5f,
          radius = 65f,
          damage = 0,
          fromPlayer = true,
        )
        bossLocked = false
        onSfx(GameSfx.MISSION_CLEAR)
        onMissionUnlocked(missionConfig.number)
        if (missionConfig.number < MissionCatalog.TOTAL_MISSIONS) {
          onVoice(VoiceCue.MISSION_COMPLETE)
          phase = GamePhase.MISSION_COMPLETE
          bannerText = "MISSION ${missionConfig.number} COMPLETE!"
        } else {
          onVoice(VoiceCue.VICTORY)
          phase = GamePhase.VICTORY
          bannerText = "ALL MISSIONS CLEAR!"
        }
        bannerTimer = 4.0f
      } else {
        triggerExplosion(
          enemy.x + enemy.type.width * 0.5f,
          enemy.y + enemy.type.height * 0.5f,
          radius = 24f,
          damage = 0,
          fromPlayer = true,
        )
      }
    }
  }

  private fun damagePlayer(dmg: Int) {
    if (player.invulnTimer > 0f) return
    val activeTank = tank?.takeIf { it.occupied && !it.destroyed }
    if (activeTank != null) {
      activeTank.hp -= dmg
      activeTank.hitFlash = 0.14f
      player.invulnTimer = 0.55f
      shakeIntensity = max(shakeIntensity, 4f)
      onSfx(GameSfx.PLAYER_HIT)
      if (activeTank.hp <= 0) {
        activeTank.occupied = false
        activeTank.destroyed = true
        triggerExplosion(activeTank.x + 20f, activeTank.y + 12f, 44f, 0, fromPlayer = false)
        player.vy = -190f
        player.invulnTimer = 1.4f
        spawnPopup("TANK LOST!", activeTank.x, activeTank.y - 12f, Color(0xFFFF5252))
      }
      return
    }

    player.hp -= dmg
    player.invulnTimer = 1.25f
    shakeIntensity = max(shakeIntensity, 5f)
    onSfx(GameSfx.PLAYER_HIT)
    spawnSparkBurst(player.x + 9f, player.y + 10f, Color(0xFFFF5252), 7)

    if (player.hp <= 0) {
      player.lives -= 1
      if (player.lives > 0) {
        player.hp = player.maxHp
        player.weapon = WeaponType.PISTOL
        player.ammo = -1
        player.grenades = max(player.grenades, 8)
        player.vy = -160f
        player.invulnTimer = 2.0f
        spawnPopup("READY!", player.x, player.y - 12f, Color(0xFFFFB800))
      } else {
        phase = GamePhase.GAME_OVER
        onHighScoreCheck(score)
        onVoice(VoiceCue.GAME_OVER)
        bannerText = "GAME OVER"
        bannerTimer = 5.0f
      }
    }
  }

  private fun updatePickups(dt: Float) {
    val activeTank = tank?.takeIf { it.occupied && !it.destroyed }
    val pw = activeTank?.width ?: player.width
    val ph = activeTank?.height ?: player.height

    val it = pickups.iterator()
    while (it.hasNext()) {
      val p = it.next()
      if (!p.active) {
        it.remove()
        continue
      }
      p.bobPhase += dt * 5f
      p.vy = min(320f, p.vy + GRAVITY * 0.65f * dt)
      p.y += p.vy * dt
      if (p.y >= GROUND_Y - 14f) {
        p.y = GROUND_Y - 14f
        p.vy = 0f
      }

      if (rectsOverlap(player.x, player.y, pw, ph, p.x, p.y, 14f, 14f)) {
        applyPickup(p)
        p.active = false
        it.remove()
      }
    }
  }

  private fun applyPickup(p: Pickup) {
    score += p.type.scoreValue
    onHighScoreCheck(score)
    onSfx(GameSfx.PICKUP)
    spawnPopup(p.type.label, p.x - 10f, p.y - 10f, Color(0xFFFFEB3B))

    when (p.type) {
      PickupType.HMG -> {
        player.weapon = WeaponType.HEAVY_MG
        player.ammo = WeaponType.HEAVY_MG.defaultAmmo
        onVoice(VoiceCue.WEAPON_HMG)
      }
      PickupType.SHOTGUN -> {
        player.weapon = WeaponType.SHOTGUN
        player.ammo = WeaponType.SHOTGUN.defaultAmmo
        onVoice(VoiceCue.WEAPON_SHOTGUN)
      }
      PickupType.ROCKET -> {
        player.weapon = WeaponType.ROCKET
        player.ammo = WeaponType.ROCKET.defaultAmmo
        onVoice(VoiceCue.WEAPON_ROCKET)
      }
      PickupType.LASER -> {
        player.weapon = WeaponType.LASER
        player.ammo = WeaponType.LASER.defaultAmmo
        onVoice(VoiceCue.WEAPON_LASER)
      }
      PickupType.GRENADE_PACK -> {
        player.grenades = min(30, player.grenades + 5)
      }
      PickupType.MEDKIT -> {
        val activeTank = tank?.takeIf { it.occupied && !it.destroyed }
        if (activeTank != null) {
          activeTank.hp = min(activeTank.maxHp, activeTank.hp + 2)
        } else {
          player.hp = min(player.maxHp, player.hp + 1)
        }
      }
      PickupType.MEDAL -> Unit
    }
  }

  private fun updateAllies(dt: Float) {
    val activeTank = tank?.takeIf { it.occupied && !it.destroyed }
    val pw = activeTank?.width ?: player.width
    val ph = activeTank?.height ?: player.height

    for (ally in allies) {
      if (!ally.rescued) {
        if (rectsOverlap(player.x, player.y, pw, ph, ally.x, ally.y, ally.width, ally.height)) {
          rescueAlly(ally)
        }
      } else if (ally.saluteTimer > 0f) {
        ally.saluteTimer -= dt
      } else {
        ally.walkAwayX -= 65f * dt
      }
    }
  }

  private fun updateCrates(dt: Float) {
    for (crate in crates) {
      if (crate.hitFlash > 0f) crate.hitFlash -= dt
    }
  }

  private fun updateParticlesAndPopups(dt: Float) {
    for (p in particles) {
      if (!p.active) continue
      p.life -= dt
      if (p.life <= 0f) {
        p.active = false
        continue
      }
      p.vy += GRAVITY * p.gravityScale * dt
      p.x += p.vx * dt
      p.y += p.vy * dt
    }

    for (pop in popups) {
      if (!pop.active) continue
      pop.life -= dt
      pop.y -= 18f * dt
      if (pop.life <= 0f) pop.active = false
    }
  }

  private fun updateCamera(dt: Float) {
    if (bossLocked) return
    val desired = (player.x - viewportWidth * 0.34f)
      .coerceIn(0f, max(0f, missionConfig.worldWidth - viewportWidth))
    if (desired > cameraX) {
      cameraX += (desired - cameraX) * min(1f, 8f * dt)
    } else {
      // Allow slight backtrack inside local view without snapping harshly
      val minCam = max(0f, desired - 40f)
      if (cameraX > desired + 48f) {
        cameraX += (minCam - cameraX) * min(1f, 4f * dt)
      }
    }
  }

  private fun spawnProjectile(
    fromPlayer: Boolean,
    x: Float,
    y: Float,
    vx: Float,
    vy: Float,
    damage: Int,
    radius: Float,
    color: Color,
    explosive: Boolean = false,
    piercing: Boolean = false,
    life: Float = 1.6f,
  ) {
    val slot = projectiles.firstOrNull { !it.active } ?: return
    slot.active = true
    slot.fromPlayer = fromPlayer
    slot.x = x
    slot.y = y
    slot.vx = vx
    slot.vy = vy
    slot.damage = damage
    slot.radius = radius
    slot.color = color
    slot.explosive = explosive
    slot.piercing = piercing
    slot.life = life
    slot.hitEnemyIds = 0
  }

  private fun spawnParticle(
    x: Float,
    y: Float,
    vx: Float,
    vy: Float,
    size: Float,
    color: Color,
    life: Float,
    gravityScale: Float = 0f,
    isRing: Boolean = false,
  ) {
    val slot = particles.firstOrNull { !it.active } ?: return
    slot.active = true
    slot.x = x
    slot.y = y
    slot.vx = vx
    slot.vy = vy
    slot.size = size
    slot.color = color
    slot.life = life
    slot.maxLife = life
    slot.gravityScale = gravityScale
    slot.isRing = isRing
  }

  private fun spawnSparkBurst(x: Float, y: Float, color: Color, count: Int) {
    for (i in 0 until count) {
      val ang = rng.nextFloat() * 2f * PI.toFloat()
      val spd = 30f + rng.nextFloat() * 75f
      spawnParticle(x, y, cos(ang) * spd, sin(ang) * spd, size = 2.4f, color = color, life = 0.22f, gravityScale = 0.25f)
    }
  }

  private fun spawnPopup(text: String, x: Float, y: Float, color: Color) {
    val slot = popups.firstOrNull { !it.active } ?: return
    slot.active = true
    slot.text = text
    slot.x = x
    slot.y = y
    slot.color = color
    slot.life = 1.0f
  }

  fun toHudSnapshot(): HudSnapshot {
    val activeTank = tank?.takeIf { it.occupied && !it.destroyed }
    val activeBoss = enemies.firstOrNull { it.active && it.type.isBoss && it.spawned }
    val progress = (player.x / missionConfig.bossTriggerX).coerceIn(0f, 1f)
    return HudSnapshot(
      missionNumber = missionConfig.number,
      missionTitle = missionConfig.title,
      score = score,
      highScore = max(highScore, score),
      hp = player.hp,
      maxHp = player.maxHp,
      lives = player.lives,
      weapon = player.weapon,
      ammo = player.ammo,
      grenades = player.grenades,
      inTank = activeTank != null,
      tankHp = activeTank?.hp ?: 0,
      tankMaxHp = activeTank?.maxHp ?: 5,
      bossName = activeBoss?.let { missionConfig.bossName },
      bossHp = activeBoss?.hp ?: 0,
      bossMaxHp = activeBoss?.maxHp ?: 1,
      phase = phase,
      bannerText = bannerText,
      progressRatio = progress,
      rescuedCount = rescuedCount,
      enemiesDefeated = enemiesDefeated,
    )
  }

  private fun pointInRect(px: Float, py: Float, rx: Float, ry: Float, rw: Float, rh: Float): Boolean =
    px >= rx && px <= rx + rw && py >= ry && py <= ry + rh

  private fun rectsOverlap(
    ax: Float, ay: Float, aw: Float, ah: Float,
    bx: Float, by: Float, bw: Float, bh: Float,
  ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

  private fun hypot(dx: Float, dy: Float): Float = sqrt(dx * dx + dy * dy)
}
