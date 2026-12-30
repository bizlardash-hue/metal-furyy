package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/** Retro 8-bit/16-bit pixel font for arcade titles, scores, and mission banners. */
val ArcadePixelFont = FontFamily(
  Font(R.font.press_start_2p, FontWeight.Normal)
)

/** Crisp angular military-tech font for tactical HUD badges and menu controls. */
val TacticalBodyFont = FontFamily(
  Font(R.font.chakra_petch, FontWeight.Normal)
)

val SlugFuryTypography = Typography(
  displayLarge = TextStyle(
    fontFamily = ArcadePixelFont,
    fontWeight = FontWeight.Normal,
    fontSize = 32.sp,
    lineHeight = 40.sp,
    letterSpacing = 1.5.sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = ArcadePixelFont,
    fontWeight = FontWeight.Normal,
    fontSize = 18.sp,
    lineHeight = 26.sp,
    letterSpacing = 1.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = ArcadePixelFont,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.8.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = TacticalBodyFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.3.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = TacticalBodyFont,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.25.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = ArcadePixelFont,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.6.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = TacticalBodyFont,
    fontWeight = FontWeight.Bold,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.5.sp,
  ),
)
