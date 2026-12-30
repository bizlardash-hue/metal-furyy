package com.example.game.level

import androidx.compose.ui.graphics.Color
import com.example.game.model.CaptiveAlly
import com.example.game.model.Crate
import com.example.game.model.Enemy
import com.example.game.model.EnemyType
import com.example.game.model.PickupType
import com.example.game.model.Platform
import com.example.game.model.SlugTank
import com.example.game.model.WorldConstants.GROUND_Y

data class MissionTheme(
  val skyTop: Color,
  val skyBottom: Color,
  val sunColor: Color,
  val farMountain: Color,
  val midStructure: Color,
  val groundTop: Color,
  val groundDirt: Color,
  val accentGlow: Color,
  val hasWaterReflection: Boolean,
  val hasLightning: Boolean = false,
  val hasMist: Boolean = false,
)

data class MissionConfig(
  val number: Int,
  val title: String,
  val subtitle: String,
  val bossName: String,
  val worldWidth: Float,
  val bossTriggerX: Float,
  val isHorror: Boolean = false,
  val theme: MissionTheme,
  val platforms: List<Platform>,
  val crates: List<Crate>,
  val allies: List<CaptiveAlly>,
  val tank: SlugTank?,
  val enemies: List<Enemy>,
)

/**
 * Handcrafted mission layouts for Slug Fury's 6 retro arcade & horror stages.
 */
object MissionCatalog {

  const val TOTAL_MISSIONS = 6

  fun buildMission(missionNumber: Int): MissionConfig {
    return when (missionNumber.coerceIn(1, TOTAL_MISSIONS)) {
      1 -> buildMission1()
      2 -> buildMission2()
      3 -> buildMission3()
      4 -> buildMission4()
      5 -> buildMission5()
      else -> buildMission6()
    }
  }

  private fun buildMission1(): MissionConfig {
    var id = 1
    fun enemy(type: EnemyType, x: Float, y: Float = GROUND_Y - type.height) =
      Enemy(id = id++, type = type, x = x, y = y)

    val platforms = listOf(
      Platform(x = 240f, y = 176f, width = 92f, style = 1),
      Platform(x = 420f, y = 156f, width = 110f, style = 1),
      Platform(x = 690f, y = 172f, width = 96f, style = 0),
      Platform(x = 960f, y = 158f, width = 115f, style = 1),
      Platform(x = 1280f, y = 172f, width = 100f, style = 0),
      Platform(x = 1540f, y = 158f, width = 110f, style = 1),
      Platform(x = 1860f, y = 172f, width = 90f, style = 0),
    )

    val crates = listOf(
      Crate(x = 185f, y = GROUND_Y - 18f, dropType = PickupType.HMG),
      Crate(x = 340f, y = GROUND_Y - 12f, width = 24f, height = 12f, hp = 3, dropType = PickupType.MEDAL, isSandbag = true),
      Crate(x = 465f, y = 156f - 18f, dropType = PickupType.GRENADE_PACK),
      Crate(x = 735f, y = 172f - 18f, dropType = PickupType.SHOTGUN),
      Crate(x = 1015f, y = 158f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 1320f, y = 172f - 18f, dropType = PickupType.ROCKET),
      Crate(x = 1605f, y = GROUND_Y - 18f, dropType = PickupType.HMG),
      Crate(x = 1895f, y = 172f - 18f, dropType = PickupType.GRENADE_PACK),
    )

    val allies = listOf(
      CaptiveAlly(x = 280f, y = 176f - 20f, dropType = PickupType.HMG),
      CaptiveAlly(x = 840f, y = GROUND_Y - 20f, dropType = PickupType.MEDAL),
      CaptiveAlly(x = 1430f, y = GROUND_Y - 20f, dropType = PickupType.MEDKIT),
      CaptiveAlly(x = 1760f, y = GROUND_Y - 20f, dropType = PickupType.LASER),
    )

    val enemies = listOf(
      enemy(EnemyType.RIFLE_TROOPER, 270f),
      enemy(EnemyType.RIFLE_TROOPER, 360f),
      enemy(EnemyType.RIFLE_TROOPER, 470f, 156f - EnemyType.RIFLE_TROOPER.height),
      enemy(EnemyType.HOVER_DRONE, 540f, 118f),
      enemy(EnemyType.ROCKET_BOT, 620f),
      enemy(EnemyType.RIFLE_TROOPER, 740f, 172f - EnemyType.RIFLE_TROOPER.height),
      enemy(EnemyType.LASER_TURRET, 800f),
      enemy(EnemyType.SHIELD_MECH, 910f),
      enemy(EnemyType.HOVER_DRONE, 1020f, 112f),
      enemy(EnemyType.RIFLE_TROOPER, 1060f),
      enemy(EnemyType.ROCKET_BOT, 1180f),
      enemy(EnemyType.RIFLE_TROOPER, 1310f),
      enemy(EnemyType.HOVER_DRONE, 1380f, 110f),
      enemy(EnemyType.LASER_TURRET, 1480f),
      enemy(EnemyType.SHIELD_MECH, 1580f),
      enemy(EnemyType.RIFLE_TROOPER, 1660f),
      enemy(EnemyType.ROCKET_BOT, 1790f),
      enemy(EnemyType.HOVER_DRONE, 1870f, 116f),
      enemy(EnemyType.BOSS_CRAB, 2120f),
    )

    return MissionConfig(
      number = 1,
      title = "IRON HARBOR",
      subtitle = "SUNSET DOCKYARD ASSAULT",
      bossName = "M-01 IRON CRAB",
      worldWidth = 2240f,
      bossTriggerX = 1880f,
      theme = MissionTheme(
        skyTop = Color(0xFF1A1436),
        skyBottom = Color(0xFFE65C2B),
        sunColor = Color(0xFFFFD54F),
        farMountain = Color(0xFF392344),
        midStructure = Color(0xFF212B3D),
        groundTop = Color(0xFF5D6B7D),
        groundDirt = Color(0xFF242D3C),
        accentGlow = Color(0xFFFF9800),
        hasWaterReflection = true,
      ),
      platforms = platforms,
      crates = crates,
      allies = allies,
      tank = SlugTank(x = 1120f, y = GROUND_Y - 26f),
      enemies = enemies,
    )
  }

  private fun buildMission2(): MissionConfig {
    var id = 100
    fun enemy(type: EnemyType, x: Float, y: Float = GROUND_Y - type.height) =
      Enemy(id = id++, type = type, x = x, y = y)

    val platforms = listOf(
      Platform(x = 220f, y = 172f, width = 110f, style = 0),
      Platform(x = 400f, y = 148f, width = 120f, style = 0),
      Platform(x = 640f, y = 172f, width = 105f, style = 2),
      Platform(x = 890f, y = 152f, width = 120f, style = 0),
      Platform(x = 1180f, y = 168f, width = 110f, style = 2),
      Platform(x = 1450f, y = 148f, width = 115f, style = 0),
      Platform(x = 1720f, y = 168f, width = 110f, style = 2),
      Platform(x = 1980f, y = 158f, width = 100f, style = 0),
    )

    val crates = listOf(
      Crate(x = 170f, y = GROUND_Y - 18f, dropType = PickupType.SHOTGUN),
      Crate(x = 450f, y = 148f - 18f, dropType = PickupType.LASER),
      Crate(x = 690f, y = 172f - 18f, dropType = PickupType.GRENADE_PACK),
      Crate(x = 950f, y = 152f - 18f, dropType = PickupType.HMG),
      Crate(x = 1230f, y = 168f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 1500f, y = 148f - 18f, dropType = PickupType.ROCKET),
      Crate(x = 1775f, y = 168f - 18f, dropType = PickupType.GRENADE_PACK),
      Crate(x = 2020f, y = 158f - 18f, dropType = PickupType.HMG),
    )

    val allies = listOf(
      CaptiveAlly(x = 265f, y = 172f - 20f, dropType = PickupType.HMG),
      CaptiveAlly(x = 790f, y = GROUND_Y - 20f, dropType = PickupType.ROCKET),
      CaptiveAlly(x = 1360f, y = GROUND_Y - 20f, dropType = PickupType.MEDKIT),
      CaptiveAlly(x = 1860f, y = GROUND_Y - 20f, dropType = PickupType.LASER),
    )

    val enemies = listOf(
      enemy(EnemyType.RIFLE_TROOPER, 260f),
      enemy(EnemyType.LASER_TURRET, 330f),
      enemy(EnemyType.HOVER_DRONE, 450f, 108f),
      enemy(EnemyType.SHIELD_MECH, 550f),
      enemy(EnemyType.ROCKET_BOT, 680f, 172f - EnemyType.ROCKET_BOT.height),
      enemy(EnemyType.RIFLE_TROOPER, 740f),
      enemy(EnemyType.HOVER_DRONE, 870f, 110f),
      enemy(EnemyType.LASER_TURRET, 940f, 152f - EnemyType.LASER_TURRET.height),
      enemy(EnemyType.SHIELD_MECH, 1030f),
      enemy(EnemyType.ROCKET_BOT, 1140f),
      enemy(EnemyType.HOVER_DRONE, 1240f, 105f),
      enemy(EnemyType.RIFLE_TROOPER, 1310f),
      enemy(EnemyType.SHIELD_MECH, 1460f),
      enemy(EnemyType.LASER_TURRET, 1510f, 148f - EnemyType.LASER_TURRET.height),
      enemy(EnemyType.ROCKET_BOT, 1650f),
      enemy(EnemyType.HOVER_DRONE, 1760f, 112f),
      enemy(EnemyType.SHIELD_MECH, 1910f),
      enemy(EnemyType.BOSS_SIEGE_TANK, 2240f),
    )

    return MissionConfig(
      number = 2,
      title = "NEON FOUNDRY",
      subtitle = "HEAVY REACTOR CORRIDOR",
      bossName = "T-88 SIEGE TANK",
      worldWidth = 2380f,
      bossTriggerX = 2000f,
      theme = MissionTheme(
        skyTop = Color(0xFF0A1422),
        skyBottom = Color(0xFF14424E),
        sunColor = Color(0xFF00E5FF),
        farMountain = Color(0xFF112636),
        midStructure = Color(0xFF1E2D3D),
        groundTop = Color(0xFF476072),
        groundDirt = Color(0xFF1B2430),
        accentGlow = Color(0xFF00E5FF),
        hasWaterReflection = false,
      ),
      platforms = platforms,
      crates = crates,
      allies = allies,
      tank = SlugTank(x = 1090f, y = GROUND_Y - 26f),
      enemies = enemies,
    )
  }

  private fun buildMission3(): MissionConfig {
    var id = 200
    fun enemy(type: EnemyType, x: Float, y: Float = GROUND_Y - type.height) =
      Enemy(id = id++, type = type, x = x, y = y)

    val platforms = listOf(
      Platform(x = 200f, y = 168f, width = 100f, style = 2),
      Platform(x = 390f, y = 146f, width = 115f, style = 2),
      Platform(x = 630f, y = 168f, width = 115f, style = 0),
      Platform(x = 880f, y = 148f, width = 120f, style = 2),
      Platform(x = 1140f, y = 170f, width = 105f, style = 0),
      Platform(x = 1410f, y = 148f, width = 120f, style = 2),
      Platform(x = 1690f, y = 168f, width = 110f, style = 0),
      Platform(x = 1970f, y = 156f, width = 115f, style = 2),
      Platform(x = 2210f, y = 168f, width = 95f, style = 2),
    )

    val crates = listOf(
      Crate(x = 165f, y = GROUND_Y - 18f, dropType = PickupType.HMG),
      Crate(x = 435f, y = 146f - 18f, dropType = PickupType.ROCKET),
      Crate(x = 675f, y = 168f - 18f, dropType = PickupType.LASER),
      Crate(x = 935f, y = 148f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 1190f, y = 170f - 18f, dropType = PickupType.GRENADE_PACK),
      Crate(x = 1460f, y = 148f - 18f, dropType = PickupType.SHOTGUN),
      Crate(x = 1735f, y = 168f - 18f, dropType = PickupType.HMG),
      Crate(x = 2020f, y = 156f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 2250f, y = 168f - 18f, dropType = PickupType.GRENADE_PACK),
    )

    val allies = listOf(
      CaptiveAlly(x = 240f, y = 168f - 20f, dropType = PickupType.LASER),
      CaptiveAlly(x = 765f, y = GROUND_Y - 20f, dropType = PickupType.HMG),
      CaptiveAlly(x = 1290f, y = GROUND_Y - 20f, dropType = PickupType.MEDAL),
      CaptiveAlly(x = 1835f, y = GROUND_Y - 20f, dropType = PickupType.ROCKET),
      CaptiveAlly(x = 2120f, y = GROUND_Y - 20f, dropType = PickupType.MEDKIT),
    )

    val enemies = listOf(
      enemy(EnemyType.RIFLE_TROOPER, 250f),
      enemy(EnemyType.HOVER_DRONE, 340f, 108f),
      enemy(EnemyType.ROCKET_BOT, 440f, 146f - EnemyType.ROCKET_BOT.height),
      enemy(EnemyType.SHIELD_MECH, 540f),
      enemy(EnemyType.LASER_TURRET, 675f),
      enemy(EnemyType.HOVER_DRONE, 780f, 104f),
      enemy(EnemyType.ROCKET_BOT, 910f),
      enemy(EnemyType.SHIELD_MECH, 1010f),
      enemy(EnemyType.LASER_TURRET, 1170f, 170f - EnemyType.LASER_TURRET.height),
      enemy(EnemyType.HOVER_DRONE, 1280f, 110f),
      enemy(EnemyType.RIFLE_TROOPER, 1340f),
      enemy(EnemyType.SHIELD_MECH, 1460f),
      enemy(EnemyType.ROCKET_BOT, 1580f),
      enemy(EnemyType.HOVER_DRONE, 1700f, 106f),
      enemy(EnemyType.LASER_TURRET, 1760f),
      enemy(EnemyType.SHIELD_MECH, 1920f),
      enemy(EnemyType.ROCKET_BOT, 2040f),
      enemy(EnemyType.HOVER_DRONE, 2140f, 104f),
      enemy(EnemyType.BOSS_DREADNOUGHT, 2410f, 76f),
    )

    return MissionConfig(
      number = 3,
      title = "CITADEL CORE",
      subtitle = "HIGH-ALTITUDE FORTRESS",
      bossName = "VALKYRIE DREADNOUGHT",
      worldWidth = 2560f,
      bossTriggerX = 2160f,
      theme = MissionTheme(
        skyTop = Color(0xFF160B29),
        skyBottom = Color(0xFF6B1D4A),
        sunColor = Color(0xFFFF4081),
        farMountain = Color(0xFF28133D),
        midStructure = Color(0xFF2A1D36),
        groundTop = Color(0xFF624D78),
        groundDirt = Color(0xFF1D1529),
        accentGlow = Color(0xFFFF5252),
        hasWaterReflection = false,
      ),
      platforms = platforms,
      crates = crates,
      allies = allies,
      tank = SlugTank(x = 1230f, y = GROUND_Y - 26f),
      enemies = enemies,
    )
  }

  private fun buildMission4(): MissionConfig {
    var id = 300
    fun enemy(type: EnemyType, x: Float, y: Float = GROUND_Y - type.height) =
      Enemy(id = id++, type = type, x = x, y = y)

    val platforms = listOf(
      Platform(x = 220f, y = 170f, width = 105f, style = 1),
      Platform(x = 420f, y = 148f, width = 110f, style = 1),
      Platform(x = 670f, y = 170f, width = 100f, style = 2),
      Platform(x = 930f, y = 152f, width = 120f, style = 1),
      Platform(x = 1210f, y = 168f, width = 110f, style = 2),
      Platform(x = 1500f, y = 148f, width = 115f, style = 1),
      Platform(x = 1790f, y = 168f, width = 115f, style = 2),
      Platform(x = 2070f, y = 156f, width = 105f, style = 1),
    )

    val crates = listOf(
      Crate(x = 175f, y = GROUND_Y - 18f, dropType = PickupType.SHOTGUN),
      Crate(x = 460f, y = 148f - 18f, dropType = PickupType.HMG),
      Crate(x = 715f, y = 170f - 18f, dropType = PickupType.GRENADE_PACK),
      Crate(x = 980f, y = 152f - 18f, dropType = PickupType.LASER),
      Crate(x = 1255f, y = 168f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 1545f, y = 148f - 18f, dropType = PickupType.ROCKET),
      Crate(x = 1835f, y = 168f - 18f, dropType = PickupType.HMG),
      Crate(x = 2110f, y = 156f - 18f, dropType = PickupType.GRENADE_PACK),
    )

    val allies = listOf(
      CaptiveAlly(x = 260f, y = 170f - 20f, dropType = PickupType.HMG),
      CaptiveAlly(x = 820f, y = GROUND_Y - 20f, dropType = PickupType.MEDAL),
      CaptiveAlly(x = 1380f, y = GROUND_Y - 20f, dropType = PickupType.MEDKIT),
      CaptiveAlly(x = 1950f, y = GROUND_Y - 20f, dropType = PickupType.LASER),
    )

    val enemies = listOf(
      enemy(EnemyType.GHOUL_SOLDIER, 250f),
      enemy(EnemyType.GHOUL_SOLDIER, 340f),
      enemy(EnemyType.PHANTOM_WRAITH, 460f, 108f),
      enemy(EnemyType.GHOUL_SOLDIER, 560f),
      enemy(EnemyType.LASER_TURRET, 710f),
      enemy(EnemyType.PHANTOM_WRAITH, 840f, 106f),
      enemy(EnemyType.SHIELD_MECH, 960f),
      enemy(EnemyType.GHOUL_SOLDIER, 1080f),
      enemy(EnemyType.PHANTOM_WRAITH, 1220f, 110f),
      enemy(EnemyType.ROCKET_BOT, 1340f),
      enemy(EnemyType.GHOUL_SOLDIER, 1490f),
      enemy(EnemyType.PHANTOM_WRAITH, 1620f, 102f),
      enemy(EnemyType.SHIELD_MECH, 1740f),
      enemy(EnemyType.GHOUL_SOLDIER, 1890f),
      enemy(EnemyType.PHANTOM_WRAITH, 2020f, 108f),
      enemy(EnemyType.ROCKET_BOT, 2110f),
      enemy(EnemyType.BOSS_BONE_REAPER, 2360f),
    )

    return MissionConfig(
      number = 4,
      title = "CURSED BAYOU",
      subtitle = "BLOOD MOON SWAMP HORROR",
      bossName = "BONE REAPER MECH",
      worldWidth = 2500f,
      bossTriggerX = 2120f,
      isHorror = true,
      theme = MissionTheme(
        skyTop = Color(0xFF070812),
        skyBottom = Color(0xFF2B1331),
        sunColor = Color(0xFFFF3D57),
        farMountain = Color(0xFF150E21),
        midStructure = Color(0xFF1E1729),
        groundTop = Color(0xFF3E4E3D),
        groundDirt = Color(0xFF161D19),
        accentGlow = Color(0xFFAB47BC),
        hasWaterReflection = true,
        hasLightning = true,
        hasMist = true,
      ),
      platforms = platforms,
      crates = crates,
      allies = allies,
      tank = SlugTank(x = 1130f, y = GROUND_Y - 26f),
      enemies = enemies,
    )
  }

  private fun buildMission5(): MissionConfig {
    var id = 400
    fun enemy(type: EnemyType, x: Float, y: Float = GROUND_Y - type.height) =
      Enemy(id = id++, type = type, x = x, y = y)

    val platforms = listOf(
      Platform(x = 210f, y = 166f, width = 105f, style = 0),
      Platform(x = 400f, y = 144f, width = 115f, style = 2),
      Platform(x = 640f, y = 168f, width = 110f, style = 0),
      Platform(x = 890f, y = 146f, width = 120f, style = 2),
      Platform(x = 1160f, y = 168f, width = 110f, style = 0),
      Platform(x = 1430f, y = 146f, width = 115f, style = 2),
      Platform(x = 1710f, y = 168f, width = 115f, style = 0),
      Platform(x = 1990f, y = 154f, width = 110f, style = 2),
      Platform(x = 2240f, y = 168f, width = 95f, style = 0),
    )

    val crates = listOf(
      Crate(x = 170f, y = GROUND_Y - 18f, dropType = PickupType.HMG),
      Crate(x = 445f, y = 144f - 18f, dropType = PickupType.LASER),
      Crate(x = 685f, y = 168f - 18f, dropType = PickupType.SHOTGUN),
      Crate(x = 940f, y = 146f - 18f, dropType = PickupType.GRENADE_PACK),
      Crate(x = 1205f, y = 168f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 1475f, y = 146f - 18f, dropType = PickupType.ROCKET),
      Crate(x = 1755f, y = 168f - 18f, dropType = PickupType.HMG),
      Crate(x = 2035f, y = 154f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 2280f, y = 168f - 18f, dropType = PickupType.GRENADE_PACK),
    )

    val allies = listOf(
      CaptiveAlly(x = 250f, y = 166f - 20f, dropType = PickupType.SHOTGUN),
      CaptiveAlly(x = 790f, y = GROUND_Y - 20f, dropType = PickupType.ROCKET),
      CaptiveAlly(x = 1320f, y = GROUND_Y - 20f, dropType = PickupType.MEDAL),
      CaptiveAlly(x = 1875f, y = GROUND_Y - 20f, dropType = PickupType.LASER),
      CaptiveAlly(x = 2160f, y = GROUND_Y - 20f, dropType = PickupType.MEDKIT),
    )

    val enemies = listOf(
      enemy(EnemyType.GHOUL_SOLDIER, 250f),
      enemy(EnemyType.PHANTOM_WRAITH, 350f, 106f),
      enemy(EnemyType.LASER_TURRET, 450f, 144f - EnemyType.LASER_TURRET.height),
      enemy(EnemyType.SHIELD_MECH, 560f),
      enemy(EnemyType.GHOUL_SOLDIER, 675f),
      enemy(EnemyType.PHANTOM_WRAITH, 790f, 104f),
      enemy(EnemyType.ROCKET_BOT, 930f),
      enemy(EnemyType.GHOUL_SOLDIER, 1050f),
      enemy(EnemyType.PHANTOM_WRAITH, 1180f, 108f),
      enemy(EnemyType.SHIELD_MECH, 1300f),
      enemy(EnemyType.LASER_TURRET, 1470f, 146f - EnemyType.LASER_TURRET.height),
      enemy(EnemyType.GHOUL_SOLDIER, 1580f),
      enemy(EnemyType.PHANTOM_WRAITH, 1700f, 104f),
      enemy(EnemyType.ROCKET_BOT, 1830f),
      enemy(EnemyType.SHIELD_MECH, 1960f),
      enemy(EnemyType.GHOUL_SOLDIER, 2090f),
      enemy(EnemyType.PHANTOM_WRAITH, 2190f, 104f),
      enemy(EnemyType.BOSS_PHANTOM_TITAN, 2460f),
    )

    return MissionConfig(
      number = 5,
      title = "CRYPT OF IRON",
      subtitle = "HAUNTED CATACOMB DEPTHS",
      bossName = "DREAD PHANTOM TITAN",
      worldWidth = 2620f,
      bossTriggerX = 2220f,
      isHorror = true,
      theme = MissionTheme(
        skyTop = Color(0xFF070B14),
        skyBottom = Color(0xFF172738),
        sunColor = Color(0xFF00E5FF),
        farMountain = Color(0xFF0E1621),
        midStructure = Color(0xFF1B2330),
        groundTop = Color(0xFF535B6E),
        groundDirt = Color(0xFF181C24),
        accentGlow = Color(0xFF00E5FF),
        hasWaterReflection = false,
        hasLightning = false,
        hasMist = true,
      ),
      platforms = platforms,
      crates = crates,
      allies = allies,
      tank = SlugTank(x = 1220f, y = GROUND_Y - 26f),
      enemies = enemies,
    )
  }

  private fun buildMission6(): MissionConfig {
    var id = 500
    fun enemy(type: EnemyType, x: Float, y: Float = GROUND_Y - type.height) =
      Enemy(id = id++, type = type, x = x, y = y)

    val platforms = listOf(
      Platform(x = 200f, y = 166f, width = 100f, style = 2),
      Platform(x = 390f, y = 144f, width = 115f, style = 2),
      Platform(x = 630f, y = 166f, width = 110f, style = 0),
      Platform(x = 880f, y = 146f, width = 120f, style = 2),
      Platform(x = 1150f, y = 168f, width = 110f, style = 0),
      Platform(x = 1420f, y = 144f, width = 120f, style = 2),
      Platform(x = 1700f, y = 168f, width = 115f, style = 0),
      Platform(x = 1990f, y = 152f, width = 115f, style = 2),
      Platform(x = 2260f, y = 166f, width = 105f, style = 2),
    )

    val crates = listOf(
      Crate(x = 165f, y = GROUND_Y - 18f, dropType = PickupType.HMG),
      Crate(x = 435f, y = 144f - 18f, dropType = PickupType.ROCKET),
      Crate(x = 675f, y = 166f - 18f, dropType = PickupType.LASER),
      Crate(x = 930f, y = 146f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 1195f, y = 168f - 18f, dropType = PickupType.GRENADE_PACK),
      Crate(x = 1470f, y = 144f - 18f, dropType = PickupType.SHOTGUN),
      Crate(x = 1745f, y = 168f - 18f, dropType = PickupType.HMG),
      Crate(x = 2040f, y = 152f - 18f, dropType = PickupType.MEDKIT),
      Crate(x = 2300f, y = 166f - 18f, dropType = PickupType.LASER),
    )

    val allies = listOf(
      CaptiveAlly(x = 240f, y = 166f - 20f, dropType = PickupType.LASER),
      CaptiveAlly(x = 770f, y = GROUND_Y - 20f, dropType = PickupType.HMG),
      CaptiveAlly(x = 1310f, y = GROUND_Y - 20f, dropType = PickupType.MEDAL),
      CaptiveAlly(x = 1860f, y = GROUND_Y - 20f, dropType = PickupType.ROCKET),
      CaptiveAlly(x = 2160f, y = GROUND_Y - 20f, dropType = PickupType.MEDKIT),
    )

    val enemies = listOf(
      enemy(EnemyType.GHOUL_SOLDIER, 250f),
      enemy(EnemyType.PHANTOM_WRAITH, 340f, 102f),
      enemy(EnemyType.ROCKET_BOT, 440f, 144f - EnemyType.ROCKET_BOT.height),
      enemy(EnemyType.SHIELD_MECH, 550f),
      enemy(EnemyType.GHOUL_SOLDIER, 670f),
      enemy(EnemyType.PHANTOM_WRAITH, 790f, 102f),
      enemy(EnemyType.LASER_TURRET, 920f, 146f - EnemyType.LASER_TURRET.height),
      enemy(EnemyType.SHIELD_MECH, 1040f),
      enemy(EnemyType.GHOUL_SOLDIER, 1180f),
      enemy(EnemyType.PHANTOM_WRAITH, 1290f, 105f),
      enemy(EnemyType.ROCKET_BOT, 1430f),
      enemy(EnemyType.SHIELD_MECH, 1560f),
      enemy(EnemyType.PHANTOM_WRAITH, 1690f, 100f),
      enemy(EnemyType.LASER_TURRET, 1770f),
      enemy(EnemyType.GHOUL_SOLDIER, 1900f),
      enemy(EnemyType.ROCKET_BOT, 2030f),
      enemy(EnemyType.PHANTOM_WRAITH, 2140f, 102f),
      enemy(EnemyType.SHIELD_MECH, 2240f),
      enemy(EnemyType.BOSS_ABYSSAL_OVERLORD, 2520f, 70f),
    )

    return MissionConfig(
      number = 6,
      title = "BLOOD CITADEL",
      subtitle = "ECLIPSE ABYSS FINALE",
      bossName = "ABYSSAL OVERLORD",
      worldWidth = 2700f,
      bossTriggerX = 2300f,
      isHorror = true,
      theme = MissionTheme(
        skyTop = Color(0xFF0A030E),
        skyBottom = Color(0xFF560A24),
        sunColor = Color(0xFFFF1744),
        farMountain = Color(0xFF21071B),
        midStructure = Color(0xFF290F22),
        groundTop = Color(0xFF69334B),
        groundDirt = Color(0xFF1A0914),
        accentGlow = Color(0xFFFF1744),
        hasWaterReflection = false,
        hasLightning = true,
        hasMist = true,
      ),
      platforms = platforms,
      crates = crates,
      allies = allies,
      tank = SlugTank(x = 1260f, y = GROUND_Y - 26f),
      enemies = enemies,
    )
  }
}
