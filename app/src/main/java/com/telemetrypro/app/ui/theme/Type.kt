package com.telemetrypro.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ============================================================
// Telemetry Pro v1.11 — Type System
//
// Two voices only:
//   Sans (system default) for chrome: titles, labels, body.
//   Monospace for anything that is a measurement.
// Scale follows the mobile instrument rhythm
// (11 / 12 / 13 / 15 / 17 / 22 / 30 / 40sp).
// ============================================================

val Sans = FontFamily.Default
val Mono = FontFamily.Monospace

// --- Data (monospace measurements) ---
val DataDisplay = TextStyle(fontFamily = Mono, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
val DataLg = TextStyle(fontFamily = Mono, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold)
val DataMd = TextStyle(fontFamily = Mono, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
val DataSm = TextStyle(fontFamily = Mono, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
val DataXs = TextStyle(fontFamily = Mono, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)

// --- Chrome (sans) ---
val HeadlineSm = TextStyle(fontFamily = Sans, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold)
val TitleMd = TextStyle(fontFamily = Sans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
val BodyMd = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal)
val BodySm = TextStyle(fontFamily = Sans, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
val Caption = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
val Micro = TextStyle(fontFamily = Sans, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Normal)

/** Section eyebrow — used sparingly above card groups. */
val Eyebrow = TextStyle(fontFamily = Sans, fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)

// --- Material 3 bridge ---
val TelemetryTypography = Typography(
    displayLarge = DataDisplay,
    displayMedium = DataLg,
    displaySmall = DataMd,
    headlineMedium = HeadlineSm,
    headlineSmall = TitleMd,
    titleMedium = TitleMd,
    titleSmall = BodySm,
    bodyLarge = BodyMd,
    bodyMedium = BodySm,
    bodySmall = Caption,
    labelLarge = BodySm,
    labelMedium = Caption,
    labelSmall = Micro
)
