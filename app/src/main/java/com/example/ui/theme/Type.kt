package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val DisplayPixelFont = FontFamily(Font(R.font.silkscreen, FontWeight.Normal))
val DisplayHeadingFont = FontFamily(Font(R.font.space_grotesk, FontWeight.Bold))
val BodyUiFont = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val MonoTickerFont = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Medium))

fun buildAppTypography(scale: Float = 1.0f): Typography {
  val s = scale.coerceIn(0.85f, 1.35f)
  return Typography(
    displaySmall = TextStyle(
      fontFamily = DisplayPixelFont,
      fontWeight = FontWeight.Normal,
      fontSize = (24 * s).sp,
      lineHeight = (30 * s).sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = DisplayHeadingFont,
      fontWeight = FontWeight.Bold,
      fontSize = (20 * s).sp,
      lineHeight = (26 * s).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = DisplayHeadingFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = (16 * s).sp,
      lineHeight = (22 * s).sp,
    ),
    titleSmall = TextStyle(
      fontFamily = DisplayHeadingFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = (14 * s).sp,
      lineHeight = (19 * s).sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = BodyUiFont,
      fontWeight = FontWeight.Normal,
      fontSize = (14 * s).sp,
      lineHeight = (20 * s).sp,
    ),
    bodySmall = TextStyle(
      fontFamily = BodyUiFont,
      fontWeight = FontWeight.Normal,
      fontSize = (12 * s).sp,
      lineHeight = (17 * s).sp,
    ),
    labelMedium = TextStyle(
      fontFamily = MonoTickerFont,
      fontWeight = FontWeight.Medium,
      fontSize = (12 * s).sp,
      lineHeight = (16 * s).sp,
    ),
    labelSmall = TextStyle(
      fontFamily = MonoTickerFont,
      fontWeight = FontWeight.Medium,
      fontSize = (11 * s).sp,
      lineHeight = (14 * s).sp,
    ),
  )
}
