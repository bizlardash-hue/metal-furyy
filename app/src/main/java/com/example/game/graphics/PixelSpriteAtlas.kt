package com.example.game.graphics

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Directional sprite pair holding pre-baked right-facing and mirrored left-facing
 * pixel-art [ImageBitmap]s for allocation-free 60fps Canvas drawing.
 */
data class SpritePair(
  val right: ImageBitmap,
  val left: ImageBitmap,
) {
  fun facing(rightFacing: Boolean): ImageBitmap = if (rightFacing) right else left
}

/**
 * Pre-renders crisp 16-bit retro pixel-art sprites from deterministic ASCII pixel matrices
 * into GPU-ready [ImageBitmap]s once at startup. All game sprites render with
 * `FilterQuality.None` for sharp nearest-neighbor pixels.
 */
object PixelSpriteAtlas {

  private val palette: Map<Char, Int> = mapOf(
    '.' to 0x00000000, // Transparent
    'K' to 0xFF10131C.toInt(), // Deep pixel outline
    'W' to 0xFFF8FAFC.toInt(), // Crisp highlight white
    'S' to 0xFFF5C191.toInt(), // Skin light
    's' to 0xFFD08C5C.toInt(), // Skin shadow
    'R' to 0xFFE53935.toInt(), // Bandana / crimson visor
    'r' to 0xFF8E1B1B.toInt(), // Dark crimson
    'O' to 0xFFFF9800.toInt(), // Bright amber / muzzle
    'o' to 0xFFE65100.toInt(), // Deep burnt orange
    'Y' to 0xFFFFEB3B.toInt(), // Gold / flash yellow
    'G' to 0xFF6E8C4F.toInt(), // Olive armor highlight
    'g' to 0xFF455D30.toInt(), // Olive armor shadow
    'B' to 0xFF546E7A.toInt(), // Gunmetal steel
    'b' to 0xFF2B3844.toInt(), // Dark gunmetal
    'C' to 0xFF00E5FF.toInt(), // Cyan plasma / laser
    'c' to 0xFF00838F.toInt(), // Deep teal
    'T' to 0xFF8D6E63.toInt(), // Wood / crate tan
    't' to 0xFF5D4037.toInt(), // Dark wood / leather
    'M' to 0xFFB0BEC5.toInt(), // Chrome metallic
    'm' to 0xFF607D8B.toInt(), // Mid steel
    'P' to 0xFFAB47BC.toInt(), // Enemy violet core
    'p' to 0xFF6A1B9A.toInt(), // Dark violet
  )

  // --- PLAYER COMMANDO (18x20) ---
  val playerIdle: SpritePair by lazy {
    bakePair(
      listOf(
        "......KKKKKK......",
        ".....KBBBBBBK.....",
        "....KBBMMMMBBK....",
        "....KRRRRRRRRK....",
        "...KRrKSSSSSK.....",
        "....K.KSSKSSK.....",
        "......KSSSSsK.....",
        ".....KGGGGGGK.....",
        "....KGGYGGGGGK....",
        "....KGGGGGgGGK....",
        "...KSSKMMMBBBBBK..",
        "...KssKbbbbbKbbK..",
        ".....KGGGGGGK.....",
        ".....KggKKggK.....",
        ".....KggKKggK.....",
        ".....KbbKKbbK.....",
        ".....KbbKKbbK.....",
        "....KttK..KttK....",
        "....KKKK..KKKK....",
        "..................",
      )
    )
  }

  val playerRun1: SpritePair by lazy {
    bakePair(
      listOf(
        "......KKKKKK......",
        ".....KBBBBBBK.....",
        "....KBBMMMMBBK....",
        "....KRRRRRRRRK....",
        "...KRrKSSSSSK.....",
        "....K.KSSKSSK.....",
        "......KSSSSsK.....",
        ".....KGGGGGGK.....",
        "....KGGYGGGGGK....",
        "....KGGGGGgGGK....",
        "...KSSKMMMBBBBBK..",
        "...KssKbbbbbKbbK..",
        ".....KGGGGGGK.....",
        "....KggK..KggK....",
        "...KggK....KggK...",
        "...KbbK.....KbbK..",
        "..KttK.......KttK.",
        "..KKKK.......KKKK.",
        "..................",
        "..................",
      )
    )
  }

  val playerRun2: SpritePair by lazy {
    bakePair(
      listOf(
        "..................",
        "......KKKKKK......",
        ".....KBBBBBBK.....",
        "....KBBMMMMBBK....",
        "....KRRRRRRRRK....",
        "...KRrKSSSSSK.....",
        "....K.KSSKSSK.....",
        "......KSSSSsK.....",
        ".....KGGGGGGK.....",
        "....KGGYGGGGGK....",
        "...KSSKMMMBBBBBK..",
        "...KssKbbbbbKbbK..",
        ".....KGGGGGGK.....",
        "......KggggK......",
        ".....KggKKggK.....",
        ".....KbbKKbbK.....",
        "....KttK..KttK....",
        "....KKKK..KKKK....",
        "..................",
        "..................",
      )
    )
  }

  val playerAimUp: SpritePair by lazy {
    bakePair(
      listOf(
        "........KBBK......",
        "........KMMK......",
        "......KKKBBK......",
        ".....KBBBBBBK.....",
        "....KBBMMMMBBK....",
        "....KRRRRRRRRK....",
        "...KRrKSSSSSK.....",
        "....K.KSSKSSK.....",
        "......KSSSSsK.....",
        ".....KGGGGGGK.....",
        "....KGGYGGSSK.....",
        "....KGGGGGGgK.....",
        ".....KGGGGGGK.....",
        ".....KggKKggK.....",
        ".....KggKKggK.....",
        ".....KbbKKbbK.....",
        "....KttK..KttK....",
        "....KKKK..KKKK....",
        "..................",
        "..................",
      )
    )
  }

  val playerCrouch: SpritePair by lazy {
    bakePair(
      listOf(
        "..................",
        "..................",
        "..................",
        "..................",
        "..................",
        "......KKKKKK......",
        ".....KBBBBBBK.....",
        "....KBBMMMMBBK....",
        "....KRRRRRRRRK....",
        "...KRrKSSSSSK.....",
        "....K.KSSKSSK.....",
        ".....KGGGGGGK.....",
        "....KGGYGGGGGK....",
        "...KSSKMMMBBBBBK..",
        "...KssKbbbbbKbbK..",
        "....KgggggggK.....",
        "...KttKK..KKttK...",
        "...KKKK....KKKK...",
        "..................",
        "..................",
      )
    )
  }

  // --- SV-01 MINI-SLUG TANK (32x24) ---
  val tankFrame1: SpritePair by lazy {
    bakePair(
      listOf(
        "...........KKKKKKKK.............",
        "..........KGGGGGGGGK............",
        ".........KGGWWGGGGGGK...........",
        "........KGGGGGGGGGGGGK..KKKKKK..",
        ".......KGGCCGGGGGGGGGGKKMMMMMMK.",
        ".......KGGGGGGGGGGGGGGKKbbbbbbK.",
        ".......KggggggggggggggK.KKKKKK..",
        "....KKKKKKKKKKKKKKKKKKKK........",
        "...KGGGGGGGGGGGGGGGGGGGGK.......",
        "..KGGGGGGYGGGGGGGGGGGGGGGK......",
        "..KGGGGGYYYGGGGGGGGGGGOOGK......",
        "..KGGGGGGYGGGGGGGGGGGGGGGK......",
        "..KggggggggggggggggggggggK......",
        "...KKKKKKKKKKKKKKKKKKKKKK.......",
        "..KbbbbbbbbbbbbbbbbbbbbbbK......",
        ".KbMMbKbMMbKbMMbKbMMbKbMMbK.....",
        ".KbmMbKbmMbKbmMbKbmMbKbmMbK.....",
        ".KbbbbbbbbbbbbbbbbbbbbbbbbK.....",
        "..KKKKKKKKKKKKKKKKKKKKKKKK......",
      )
    )
  }

  val tankFrame2: SpritePair by lazy {
    bakePair(
      listOf(
        "...........KKKKKKKK.............",
        "..........KGGGGGGGGK............",
        ".........KGGWWGGGGGGK...........",
        "........KGGGGGGGGGGGGK..KKKKKK..",
        ".......KGGCCGGGGGGGGGGKKMMMMMMK.",
        ".......KGGGGGGGGGGGGGGKKbbbbbbK.",
        ".......KggggggggggggggK.KKKKKK..",
        "....KKKKKKKKKKKKKKKKKKKK........",
        "...KGGGGGGGGGGGGGGGGGGGGK.......",
        "..KGGGGGGYGGGGGGGGGGGGGGGK......",
        "..KGGGGGYYYGGGGGGGGGGGOOGK......",
        "..KGGGGGGYGGGGGGGGGGGGGGGK......",
        "..KggggggggggggggggggggggK......",
        "...KKKKKKKKKKKKKKKKKKKKKK.......",
        "..KbbbbbbbbbbbbbbbbbbbbbbK......",
        ".KbmMbKbmMbKbmMbKbmMbKbmMbK.....",
        ".KbMMbKbMMbKbMMbKbMMbKbMMbK.....",
        ".KbbbbbbbbbbbbbbbbbbbbbbbbK.....",
        "..KKKKKKKKKKKKKKKKKKKKKKKK......",
      )
    )
  }

  // --- ENEMIES ---
  // Rifle Trooper Bot (16x18)
  val rifleEnemy1: SpritePair by lazy {
    bakePair(
      listOf(
        ".....KKKKKK.....",
        "....KbbbbbbK....",
        "...KbMMMMMMbK...",
        "...KbKRRRRKbK...",
        "...KbKYYYYKbK...",
        "....KbbbbbbK....",
        "....KmmmmmmK....",
        "...KmmRmmRmmK...",
        "..KMMKbbbbbbbbK.",
        "..KmmKbbbbKbbbK.",
        "....KmmmmmmK....",
        "....KbbKKbbK....",
        "...KbbK..KbbK...",
        "...KbbK..KbbK...",
        "..KrrK....KrrK..",
        "..KKKK....KKKK..",
      )
    )
  }

  val rifleEnemy2: SpritePair by lazy {
    bakePair(
      listOf(
        ".....KKKKKK.....",
        "....KbbbbbbK....",
        "...KbMMMMMMbK...",
        "...KbKRRRRKbK...",
        "...KbKYYYYKbK...",
        "....KbbbbbbK....",
        "....KmmmmmmK....",
        "...KmmRmmRmmK...",
        "..KMMKbbbbbbbbK.",
        "..KmmKbbbbKbbbK.",
        "....KmmmmmmK....",
        ".....KbbbbK.....",
        "....KbbKKbbK....",
        "....KbbKKbbK....",
        "...KrrK..KrrK...",
        "...KKKK..KKKK...",
      )
    )
  }

  // Rocket Bazooka Mech (18x20)
  val rocketEnemy1: SpritePair by lazy {
    bakePair(
      listOf(
        "......KKKKKKK.....",
        "....KKOOOOOOOK....",
        "...KbbOOOOOOObK...",
        "..KbbbbbbKbbbbbbK.",
        "..KbbbbbbKbbbbbbK.",
        "....KmmmmmmmmK....",
        "...KmKRRRRRRKmK...",
        "...KmmMMMMMMmmK...",
        "..KOOmmmmmmmmOOK..",
        "..KoommmmmmmmooK..",
        "....KbbbbbbbbK....",
        "....KbbKKKKbbK....",
        "...KbbK....KbbK...",
        "...KbbK....KbbK...",
        "..KooK......KooK..",
        "..KKKK......KKKK..",
      )
    )
  }

  // Hover Jetpack Drone (18x16)
  val droneEnemy1: SpritePair by lazy {
    bakePair(
      listOf(
        "......KKKKKK......",
        "....KKmmmmmmKK....",
        "...KmMMCCCCMMmK...",
        "..KmMCCCCCCCCMmK..",
        "..KmmmmmmmmmmmmK..",
        "...KbbbbbbbbbbK...",
        "..KbbKYYKKYYKbbK..",
        "...KKK.KKKK.KKK...",
        "...O...O..O...O...",
        "...Y..........Y...",
      )
    )
  }

  val droneEnemy2: SpritePair by lazy {
    bakePair(
      listOf(
        "......KKKKKK......",
        "....KKmmmmmmKK....",
        "...KmMMCCCCMMmK...",
        "..KmMCCCCCCCCMmK..",
        "..KmmmmmmmmmmmmK..",
        "...KbbbbbbbbbbK...",
        "..KbbKOOCCOOOKbbK.",
        "...KKK.KKKK.KKK...",
        "...Y...O..O...Y...",
        ".......Y..Y.......",
      )
    )
  }

  // Shield Heavy Mech (20x22)
  val shieldEnemy1: SpritePair by lazy {
    bakePair(
      listOf(
        "......KKKKKKKK......",
        ".....KbbbbbbbbK.....",
        "....KbMMMMMMMMbK....",
        "....KbKRRRRRRKbK....",
        "...KKKKKKKKKKKKK....",
        "..KCCMMMMMMMMMMMK...",
        "..KCCmPPPPPPPPmmK...",
        "..KCCmPYYYYYYPmmK...",
        "..KCCmPPPPPPPPmmK...",
        "..KCCmmmmmmmmmmmK...",
        "..KCCmbbbbbbbbmmK...",
        "..KCCmbbbbbbbbmmK...",
        "..KKKKKKKKKKKKKK....",
        "....KbbbKKKKbbbK....",
        "....KbbbK..KbbbK....",
        "...KrrrK....KrrrK...",
        "...KKKKK....KKKKK...",
      )
    )
  }

  // Sentry Laser Turret (18x14)
  val turretEnemy: SpritePair by lazy {
    bakePair(
      listOf(
        ".....KKKKKKKK.....",
        "....KmmmmmmmmK....",
        "...KmMMCCCCMMmK...",
        "..KmmMCCCCCCMmmmK.",
        "..KbbbbbbbbbbbbbK.",
        "...KKKKKKKKKKKKK..",
        "....KbbbbbbbbbbK..",
        "...KbMMbKKKKbMMbK.",
        "..KbbbbbbbbbbbbbbK",
        "..KKKKKKKKKKKKKKKK",
      )
    )
  }

  // --- BOSSES ---
  // Boss 1: M-01 Iron Crab Walker (44x32)
  val bossCrab1: SpritePair by lazy {
    bakePair(
      listOf(
        ".............KKKKKKKKKKKKKKKKKK.............",
        "..........KKKmmmmmmmmmmmmmmmmmmKKK..........",
        ".........KmMMWWWWmmmmmmmmmmmmWWMMmK.........",
        "........KmmRRRRRRRRmmmmmmmmRRRRRRRRK........",
        ".......KmmRYYYYYYYYRmmmmmmRYYYYYYYYRK.......",
        "......KbbbRRRRRRRRRRbbbbbbRRRRRRRRRRbK......",
        "..KKKKKbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbKKKKK..",
        ".KMMMMMbbbKOOOOOOOOOOOOOOOOOOOOOOKbbbMMMMMK.",
        ".KbbbbbbbbKOOYYYYYYYYYYYYYYYYYYOOKbbbbbbbbK.",
        "..KKKKKbbbKOOOOOOOOOOOOOOOOOOOOOOKbbbKKKKK..",
        "......KbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbK......",
        ".....KbbKmmKbbbbbbbbbbbbbbbbbbbbKmmKbbK.....",
        "....KbbK.KmmKbbbbbbbbbbbbbbbbbbKmmK.KbbK....",
        "...KbbK...KmmK................KmmK...KbbK...",
        "..KbbK.....KmmK..............KmmK.....KbbK..",
        ".KrrK.......KrrK............KrrK.......KrrK.",
        ".KKKK.......KKKK............KKKK.......KKKK.",
      )
    )
  }

  // Boss 2: T-88 Siege Tank (48x30)
  val bossTank1: SpritePair by lazy {
    bakePair(
      listOf(
        "...............KKKKKKKKKKKKKKKKKK...............",
        ".............KKggggggggggggggggggKK.............",
        "............KgGGGGGGGGGGGGGGGGGGGGgK............",
        "....KKKKKKKKKgGGGCCCCGGGGGGGGGGGGGGgK...........",
        "...KMMMMMMMMMKgGGCCCCGGGGGGGGGGGGGGgK...........",
        "...KbbbbbbbbbbKgggggggggggggggggggggK...........",
        "....KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK...........",
        "..KKggggggggggggggggggggggggggggggggggKK........",
        ".KgGGGGGGGGGGGOOOOOOOOGGGGGGGGGGGGGGGGGgK.......",
        ".KgGGGGGGGGGGGOYYYYYYOGGGGGGGGGGGRRRRGGgK.......",
        ".KgGGGGGGGGGGGOOOOOOOOGGGGGGGGGGGrrrrGGgK.......",
        ".KggggggggggggggggggggggggggggggggggggggK.......",
        "..KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK........",
        ".KbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbK.......",
        "KbMMbKbMMbKbMMbKbMMbKbMMbKbMMbKbMMbKbMMbK.......",
        "KbmMbKbmMbKbmMbKbmMbKbmMbKbmMbKbmMbKbmMbK.......",
        "KbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbK......",
        ".KKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKKK.......",
      )
    )
  }

  // Boss 3: Valkyrie Dreadnought (48x32)
  val bossDreadnought1: SpritePair by lazy {
    bakePair(
      listOf(
        "..................KKKKKKKKKKKK..................",
        "...............KKKPPPPPPPPPPPPKKK...............",
        ".............KKPPWWPPPPPPPPPPWWPPKK.............",
        "...........KKPPRRRRRRPPPPPPPRRRRRRPKK...........",
        ".........KKPPPRYYYYYYRPPPPPRYYYYYYRPPPK.........",
        ".......KKbbbbPPPPPPPPPPPPPPPPPPPPPPbbbbKK.......",
        ".....KKmmmmmmbbbbbbKKKKKKKKKKbbbbbbmmmmmmKK.....",
        "...KKMMCCCCMMbbbbbbKCCCCCCCCKbbbbbbMMCCCCMMKK...",
        "..KmmMMCCCCMMbbbbbbKCWWWWWWCKbbbbbbMMCCCCMMmmK..",
        "..KbbbbbbbbbbbbbbbbKCCCCCCCCKbbbbbbbbbbbbbbbbK..",
        "...KKKKmmmmmmbbbbbbKKKKKKKKKKbbbbbbmmmmmmKKKK...",
        ".......KbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbK.......",
        "......KOOOK..KOOOK...KKKKKK...KOOOK..KOOOK......",
        "......KYYYK..KYYYK............KYYYK..KYYYK......",
        ".......KKK....KKK..............KKK....KKK.......",
      )
    )
  }

  // --- HORROR ENEMIES & BOSSES ---
  // Ghoul Trooper (16x18)
  val ghoulEnemy1: SpritePair by lazy {
    bakePair(
      listOf(
        ".....KKKKKK.....",
        "....KWWWWWWK....",
        "...KWKRRRRKWK...",
        "...KWWKKKKWWK...",
        "....KWWKKWWK....",
        "....KppppppK....",
        "...KpPPPPPPpK...",
        "..KWWKbbbbbbbbK.",
        "..KmmKbbbbKbbbK.",
        "....KppppppK....",
        "....KppKKppK....",
        "...KppK..KppK...",
        "...KbbK..KbbK...",
        "..KrrK....KrrK..",
        "..KKKK....KKKK..",
      )
    )
  }

  val ghoulEnemy2: SpritePair by lazy {
    bakePair(
      listOf(
        ".....KKKKKK.....",
        "....KWWWWWWK....",
        "...KWKRRRRKWK...",
        "...KWWKKKKWWK...",
        "....KWWKKWWK....",
        "....KppppppK....",
        "...KpPPPPPPpK...",
        "..KWWKbbbbbbbbK.",
        "..KmmKbbbbKbbbK.",
        "....KppppppK....",
        ".....KppppK.....",
        "....KppKKppK....",
        "....KbbKKbbK....",
        "...KrrK..KrrK...",
        "...KKKK..KKKK...",
      )
    )
  }

  // Phantom Wraith (18x16)
  val wraithEnemy1: SpritePair by lazy {
    bakePair(
      listOf(
        ".....KKKKKKKK.....",
        "...KKPPPPPPPPKK...",
        "..KPWWWWWWWWWWPK..",
        ".KPWWKRRKKRRKWWPK.",
        ".KPWWKYYKKYYKWWPK.",
        ".KPPWWWWWWWWWWPPK.",
        "..KPPPPPPPPPPPPK..",
        "..KpPPpKPPKpPPpK..",
        "...KppK.KK.KppK...",
        "..KCCK......KCCK..",
        "...KK........KK...",
      )
    )
  }

  val wraithEnemy2: SpritePair by lazy {
    bakePair(
      listOf(
        ".....KKKKKKKK.....",
        "...KKPPPPPPPPKK...",
        "..KPWWWWWWWWWWPK..",
        ".KPWWKCCKKCCKWWPK.",
        ".KPWWKWWKKWWKWWPK.",
        ".KPPWWWWWWWWWWPPK.",
        "..KPPPPPPPPPPPPK..",
        "..KpPPpKPPKpPPpK..",
        "..KppK..KK..KppK..",
        "...KCCK....KCCK...",
        "....KK......KK....",
      )
    )
  }

  // Boss 4: Bone Reaper Mech (44x34)
  val bossBoneReaper: SpritePair by lazy {
    bakePair(
      listOf(
        "..............KKKKKKKKKKKKKKKK..............",
        "...........KKKWWWWWWWWWWWWWWWWKKK...........",
        "..........KWWWWWWWWWWWWWWWWWWWWWWK..........",
        ".........KWWKRRRRRRKWWWWKRRRRRRKWWK.........",
        ".........KWWKRYYYYRKWWWWKRYYYYRKWWK.........",
        "..........KWWKKKKWWKWWWWKWWKKKKWWK..........",
        "...........KWWWWWWKKKWWKKKWWWWWWK...........",
        "....KKKKKK..KWWWWWWWWWWWWWWWWWWK..KKKKKK....",
        "..KKMMMMMMKKKppppppppppppppppppKKKMMMMMMKK..",
        ".KMMWWWWWWWWKppPPPPPPPPPPPPPPppKWWWWWWWWMMK.",
        ".KmmmmmmmmmmKppPYYYYYYYYYYYYPppKmmmmmmmmmmK.",
        "..KKKKKKKKKKKppppppppppppppppppKKKKKKKKKKK..",
        ".......KbbbbWWKbbbbbbbbbbbbbbKWWbbbbK.......",
        "......KbbK..KWWK............KWWK..KbbK......",
        ".....KbbK....KWWK..........KWWK....KbbK.....",
        "....KrrK......KrrK........KrrK......KrrK....",
        "....KKKK......KKKK........KKKK......KKKK....",
      )
    )
  }

  // Boss 5: Dread Phantom Titan (46x34)
  val bossPhantomTitan: SpritePair by lazy {
    bakePair(
      listOf(
        "................KKKKKKKKKKKKKK................",
        ".............KKKPPPPPPPPPPPPPPKKK.............",
        "...........KKPPpPPPPPPPPPPPPPPpPPKK...........",
        "..........KPPpKCCCCKPPPPPPKCCCCKpPPK..........",
        "..........KPPpKCWWCKPPPPPPKCWWCKpPPK..........",
        ".........KbbbbpKKKKpPPPPPPpKKKKpbbbbK.........",
        "......KKKbbbbbbPPPPPPPPPPPPPPPPbbbbbbKKK......",
        "....KKmmMMMMbbbbKKRRRRRRRRRRKKbbbbMMMMmmKK....",
        "...KmmMMMMMMbbbbKRRYYYYYYYYRRKbbbbMMMMMMmmK...",
        "...KbbbbbbbbbbbbKKRRRRRRRRRRKKbbbbbbbbbbbbK...",
        "....KKKKmmmmbbbbbbbbbbbbbbbbbbbbbbmmmmKKKK....",
        ".......KbbbbKppppKbbbbbbbbbbKppppKbbbbK.......",
        "......KbbK..KppppK..........KppppK..KbbK......",
        ".....KCCK....KCCK............KCCK....KCCK.....",
        ".....KKKK....KKKK............KKKK....KKKK.....",
      )
    )
  }

  // Boss 6: Abyssal Overlord (48x34)
  val bossAbyssalOverlord: SpritePair by lazy {
    bakePair(
      listOf(
        ".................KKKKKKKKKKKKKK.................",
        ".............KKKKrrrrrrrrrrrrrrKKKK.............",
        "..........KKKrrrRRRRRRRRRRRRRRRRrrrKKK..........",
        "........KKrrRRWWKRRRRRRRRRRRRRRKWWRRrrKK........",
        ".......KrrRRWYYYYWRRRRRRRRRRRRWYYYYWRRrrK.......",
        "......KbbRRRWWKKWWRRKKKKKKKKRRWWKKWWRRRbbK......",
        "....KKbbbRRRRRRRRRRKPPPPPPPPKRRRRRRRRRRbbbKK....",
        "..KKmmbbbbKKKKKKKKKPPWWWWWWPPKKKKKKKKKbbbbmmKK..",
        ".KmmCCbbbbKRRRRRRRRPPYYYYYYPPRRRRRRRRKbbbbCCmmK.",
        ".KbbbbbbbbKKKKKKKKKPPPPPPPPPPKKKKKKKKKbbbbbbbbK.",
        "...KKKKmmbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbmmKKKK...",
        "......KOOOK..KPPPK...KKKKKK...KPPPK..KOOOK......",
        "......KYYYK..KCCCK............KCCCK..KYYYK......",
        ".......KKK....KKK..............KKK....KKK.......",
      )
    )
  }

  // --- PROPS, ALLIES & PICKUPS ---
  val supplyCrate: ImageBitmap by lazy {
    bake(
      listOf(
        "KKKKKKKKKKKKKKKK",
        "KTTTTTTTTTTTTTTK",
        "KTTttTTTTTTttTTK",
        "KTTtKTTTTTTKtTTK",
        "KTTTTKTTTTKTTTTK",
        "KTTTTTKTTKTTTTTK",
        "KTTTTTTOOTTTTTTK",
        "KTTTTTTOOTTTTTTK",
        "KTTTTTKTTKTTTTTK",
        "KTTTTKTTTTKTTTTK",
        "KTTtKTTTTTTKtTTK",
        "KTTttTTTTTTttTTK",
        "KttttttttttttttK",
        "KKKKKKKKKKKKKKKK",
      )
    )
  }

  val skullCrate: ImageBitmap by lazy {
    bake(
      listOf(
        "KKKKKKKKKKKKKKKK",
        "KppppppppppppppK",
        "KpbbbbbbbbbbbbpK",
        "KpbKKKKKKKKKKbpK",
        "KpbKWWWWWWWWKbpK",
        "KpbKWKKWWKKWKbpK",
        "KpbKWKKWWKKWKbpK",
        "KpbKWWWWWWWWKbpK",
        "KpbKKWKWKWKWKbpK",
        "KpbKKKKKKKKKKbpK",
        "KpbbbbbbbbbbbbpK",
        "KppppppppppppppK",
        "KKKKKKKKKKKKKKKK",
      )
    )
  }

  val sandbag: ImageBitmap by lazy {
    bake(
      listOf(
        "....KKKKKKKKKKKK....",
        "..KKTTTTTTTTTTTTKK..",
        ".KTTTTTTTTTTTTTTTTK.",
        ".KTTTTTTTTTTTTTTTTK.",
        "KKKKKKKKKKKKKKKKKKKK",
        "KTTTTTTTTtKTTTTTTTTK",
        "KtttttttttKttttttttK",
        "KKKKKKKKKKKKKKKKKKKK",
      )
    )
  }

  val captiveAllyTied: ImageBitmap by lazy {
    bake(
      listOf(
        "....KKKKKK....",
        "...KSSSSSSK...",
        "...KSSKKSSK...",
        "...KSSSSsK....",
        "...KTTTTTTK...",
        "..KTTKYYKTTK..",
        "..KTTKYYKTTK..",
        "...KTTTTTTK...",
        "...KttttttK...",
        "...KttKKttK...",
        "...KbbKKbbK...",
        "..KbbK..KbbK..",
        "..KKKK..KKKK..",
      )
    )
  }

  val captiveAllySalute: ImageBitmap by lazy {
    bake(
      listOf(
        "..K.KKKKKK....",
        ".KSKSSSSSSK...",
        ".KSKKSSKKSSK..",
        "..KKKSSSSsK...",
        "....KCCCCCCK..",
        "...KCCWWWWCCK.",
        "...KCCCCCCCCK.",
        "....KCCCCCCK..",
        "....KccKKccK..",
        "....KccKKccK..",
        "....KbbKKbbK..",
        "...KbbK..KbbK.",
        "...KKKK..KKKK.",
      )
    )
  }

  val pickupHmg: ImageBitmap by lazy { makeBadge('H', 'O', 'Y') }
  val pickupShotgun: ImageBitmap by lazy { makeBadge('S', 'R', 'W') }
  val pickupRocket: ImageBitmap by lazy { makeBadge('R', 'G', 'O') }
  val pickupLaser: ImageBitmap by lazy { makeBadge('L', 'C', 'W') }
  val pickupGrenade: ImageBitmap by lazy { makeBadge('G', 'B', 'Y') }
  val pickupMedkit: ImageBitmap by lazy { makeBadge('+', 'W', 'R') }
  val pickupMedal: ImageBitmap by lazy {
    bake(
      listOf(
        "....KKKK....",
        "...KRRRRK...",
        "...KRRRRK...",
        "..KKYYYYKK..",
        ".KYYWWWWYYK.",
        ".KYYWYYWYYK.",
        ".KYYWWWWYYK.",
        "..KKYYYYKK..",
        "....KKKK....",
      )
    )
  }

  private fun makeBadge(letter: Char, bg: Char, fg: Char): ImageBitmap {
    val g = when (letter) {
      'H' -> listOf(
        "10001",
        "10001",
        "11111",
        "10001",
        "10001",
      )
      'S' -> listOf(
        "01111",
        "10000",
        "01110",
        "00001",
        "11110",
      )
      'R' -> listOf(
        "11110",
        "10001",
        "11110",
        "10010",
        "10001",
      )
      'L' -> listOf(
        "10000",
        "10000",
        "10000",
        "10000",
        "11111",
      )
      'G' -> listOf(
        "01111",
        "10000",
        "10111",
        "10001",
        "01110",
      )
      else -> listOf(
        "00100",
        "00100",
        "11111",
        "00100",
        "00100",
      )
    }
    val rows = mutableListOf<String>()
    rows.add("KKKKKKKKKKK")
    rows.add("K" + bg.toString().repeat(9) + "K")
    for (r in g) {
      val line = buildString {
        append("K")
        append(bg)
        append(bg)
        for (ch in r) append(if (ch == '1') fg else bg)
        append(bg)
        append(bg)
        append("K")
      }
      rows.add(line)
    }
    rows.add("K" + bg.toString().repeat(9) + "K")
    rows.add("KKKKKKKKKKK")
    return bake(rows)
  }

  private fun bakePair(rows: List<String>): SpritePair {
    val right = bake(rows)
    val left = bake(rows.map { it.reversed() })
    return SpritePair(right = right, left = left)
  }

  private fun bake(rows: List<String>): ImageBitmap {
    val height = rows.size
    val width = rows.maxOfOrNull { it.length } ?: 1
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
      val row = rows[y]
      for (x in 0 until width) {
        val ch = if (x < row.length) row[x] else '.'
        pixels[y * width + x] = palette[ch] ?: 0
      }
    }
    val bmp = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    return bmp.asImageBitmap()
  }
}
