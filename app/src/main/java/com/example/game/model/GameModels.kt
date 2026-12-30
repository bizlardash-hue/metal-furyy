package com.example.game.model

import androidx.compose.ui.graphics.Color

/** Logical arcade coordinate constants (16:9 270p retro resolution baseline). */
object WorldConstants {
  const val VIRTUAL_HEIGHT = 270f
  const val GROUND_Y = 226f
  const val GRAVITY = 780f
  const val PLAYER_SPEED = 128f
  const val TANK_SPEED = 152f
  const val JUMP_VELOCITY = -275f
  const val TANK_JUMP_VELOCITY = -235f
}

enum class WeaponType(
  val code: String,
  val displayName: String,
  val defaultAmmo: Int,
  val cooldownSec: Float,
  val badgeColorHex: Long,
) {
  PISTOL("P", "PISTOL", -1, 0.21f, 0xFFB0BEC5),
  HEAVY_MG("H", "HEAVY MG", 140, 0.075f, 0xFFFFB800),
  SHOTGUN("S", "SHOTGUN", 28, 0.36f, 0xFFFF5722),
  ROCKET("R", "ROCKET", 18, 0.42f, 0xFF7CB342),
  LASER("L", "LASER", 45, 0.14f, 0xFF00E5FF),
}

enum class EnemyType(
  val maxHp: Int,
  val width: Float,
  val height: Float,
  val scoreValue: Int,
  val isBoss: Boolean = false,
) {
  RIFLE_TROOPER(3, 18f, 20f, 100),
  ROCKET_BOT(5, 20f, 22f, 200),
  HOVER_DRONE(3, 20f, 14f, 150),
  SHIELD_MECH(9, 22f, 24f, 300),
  LASER_TURRET(6, 20f, 14f, 250),
  GHOUL_SOLDIER(4, 18f, 20f, 180),
  PHANTOM_WRAITH(4, 22f, 20f, 240),
  BOSS_CRAB(85, 62f, 44f, 3000, isBoss = true),
  BOSS_SIEGE_TANK(115, 72f, 44f, 4500, isBoss = true),
  BOSS_DREADNOUGHT(145, 74f, 48f, 6000, isBoss = true),
  BOSS_BONE_REAPER(165, 64f, 48f, 7500, isBoss = true),
  BOSS_PHANTOM_TITAN(190, 72f, 50f, 9000, isBoss = true),
  BOSS_ABYSSAL_OVERLORD(225, 78f, 52f, 12000, isBoss = true),
}

enum class PickupType(val label: String, val scoreValue: Int) {
  HMG("HEAVY MG!", 250),
  SHOTGUN("SHOTGUN!", 250),
  ROCKET("ROCKETS!", 250),
  LASER("LASER!", 300),
  GRENADE_PACK("+5 GRENADES", 200),
  MEDKIT("MEDKIT +1", 300),
  MEDAL("GOLD MEDAL", 500),
}

enum class GamePhase {
  PLAYING,
  PAUSED,
  BOSS_WARNING,
  MISSION_COMPLETE,
  GAME_OVER,
  VICTORY,
}

data class InputState(
  val moveX: Float = 0f, // -1..1
  val aimY: Float = 0f, // -1 (up) .. 1 (down/crouch)
  val jumpHeld: Boolean = false,
  val fireHeld: Boolean = false,
  val grenadePressed: Boolean = false,
  val ejectPressed: Boolean = false,
)

data class Platform(
  val x: Float,
  val y: Float,
  val width: Float,
  val style: Int = 0, // 0 = steel girder, 1 = dock wood, 2 = energy bridge
)

data class Crate(
  val x: Float,
  val y: Float,
  val width: Float = 20f,
  val height: Float = 18f,
  var hp: Int = 2,
  val dropType: PickupType,
  val isSandbag: Boolean = false,
  var hitFlash: Float = 0f,
)

data class CaptiveAlly(
  val x: Float,
  val y: Float,
  val width: Float = 16f,
  val height: Float = 20f,
  val dropType: PickupType,
  var rescued: Boolean = false,
  var saluteTimer: Float = 0f,
  var walkAwayX: Float = 0f,
)

data class SlugTank(
  var x: Float,
  var y: Float,
  val width: Float = 42f,
  val height: Float = 26f,
  var hp: Int = 5,
  val maxHp: Int = 5,
  var facingRight: Boolean = true,
  var occupied: Boolean = false,
  var destroyed: Boolean = false,
  var vy: Float = 0f,
  var onGround: Boolean = true,
  var treadTimer: Float = 0f,
  var hitFlash: Float = 0f,
  var cannonCooldown: Float = 0f,
)

data class Enemy(
  val id: Int,
  val type: EnemyType,
  var x: Float,
  var y: Float,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var hp: Int = type.maxHp,
  val maxHp: Int = type.maxHp,
  var facingRight: Boolean = false,
  var onGround: Boolean = true,
  var active: Boolean = true,
  var spawned: Boolean = false,
  var aiTimer: Float = 0f,
  var fireCooldown: Float = 0.8f,
  var animTimer: Float = 0f,
  var hitFlash: Float = 0f,
  val homeX: Float = x,
  val baseY: Float = y,
  var burstRemaining: Int = 0,
)

data class Projectile(
  var active: Boolean = false,
  var fromPlayer: Boolean = true,
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var damage: Int = 1,
  var radius: Float = 3f,
  var color: Color = Color.Yellow,
  var explosive: Boolean = false,
  var piercing: Boolean = false,
  var life: Float = 0f,
  var hitEnemyIds: Int = 0,
)

data class Grenade(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var bounces: Int = 0,
  var fuse: Float = 1.6f,
  var spin: Float = 0f,
)

data class Pickup(
  var active: Boolean = true,
  val type: PickupType,
  var x: Float,
  var y: Float,
  var vy: Float = -95f,
  var bobPhase: Float = 0f,
)

data class Particle(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var size: Float = 3f,
  var color: Color = Color.Yellow,
  var life: Float = 0f,
  var maxLife: Float = 0.4f,
  var gravityScale: Float = 0f,
  var isRing: Boolean = false,
)

data class FloatingPopup(
  var active: Boolean = false,
  var text: String = "",
  var x: Float = 0f,
  var y: Float = 0f,
  var color: Color = Color.Yellow,
  var life: Float = 0f,
)

data class PlayerState(
  var x: Float = 48f,
  var y: Float = WorldConstants.GROUND_Y - 24f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  val width: Float = 18f,
  val height: Float = 24f,
  var facingRight: Boolean = true,
  var onGround: Boolean = true,
  var crouching: Boolean = false,
  var aimDx: Float = 1f,
  var aimDy: Float = 0f,
  var hp: Int = 3,
  val maxHp: Int = 3,
  var lives: Int = 3,
  var invulnTimer: Float = 0f,
  var fireCooldown: Float = 0f,
  var weapon: WeaponType = WeaponType.PISTOL,
  var ammo: Int = -1,
  var grenades: Int = 10,
  var animTimer: Float = 0f,
  var muzzleFlashTimer: Float = 0f,
  var coyoteTimer: Float = 0f,
  var jumpBufferTimer: Float = 0f,
)

/**
 * Lightweight immutable HUD snapshot observed by Jetpack Compose overlay UI.
 */
data class HudSnapshot(
  val missionNumber: Int = 1,
  val missionTitle: String = "IRON HARBOR",
  val score: Int = 0,
  val highScore: Int = 0,
  val hp: Int = 3,
  val maxHp: Int = 3,
  val lives: Int = 3,
  val weapon: WeaponType = WeaponType.PISTOL,
  val ammo: Int = -1,
  val grenades: Int = 10,
  val inTank: Boolean = false,
  val tankHp: Int = 0,
  val tankMaxHp: Int = 5,
  val bossName: String? = null,
  val bossHp: Int = 0,
  val bossMaxHp: Int = 1,
  val phase: GamePhase = GamePhase.PLAYING,
  val bannerText: String? = "MISSION 1 START!",
  val progressRatio: Float = 0f,
  val rescuedCount: Int = 0,
  val enemiesDefeated: Int = 0,
)
