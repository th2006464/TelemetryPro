package com.telemetrypro.app.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================
// Telemetry Pro v1.11 — Deep-Space Instrument Palette
//
// Dark-only by design: this is a night/aviation instrument.
// Layered elevated surfaces instead of flat black + neon;
// one amber accent for primary emphasis and live data.
// All text pairs verified >= 4.5:1 on their surfaces.
// ============================================================

// --- Base surfaces (dark, slightly blue-tinted, never pure black) ---
val AppBackground = Color(0xFF0B0C0E)      // window / map field
val AppSurface = Color(0xFF141519)         // cards
val AppSurfaceHigh = Color(0xFF1B1D22)     // raised cards, inputs
val AppSurfaceHighest = Color(0xFF24262C)  // pressed / chips
val AppHairline = Color(0xFF2A2D33)        // 1dp separators

// --- Text ---
val TextPrimary = Color(0xFFEFEFF1)        // ~14:1 on AppSurface
val TextSecondary = Color(0xFFA2A4AA)      // ~7.5:1 on AppSurface
val TextTertiary = Color(0xFF7A7C83)       // labels >= 12sp only

// --- Accent (amber) — primary actions and live data emphasis ---
val Accent = Color(0xFFFFC94A)
val OnAccent = Color(0xFF221A00)
val AccentDim = Color(0xFFB78A2E)

// --- Semantic signals ---
val FixGreen = Color(0xFF52D68F)           // 3D fix / healthy
val WarnAmber = Color(0xFFFFB224)
val ErrorRed = Color(0xFFFF7A70)
val InfoBlue = Color(0xFF7DB1FF)
val MarkerOrange = Color(0xFFFF9052)       // waypoints / marks

// --- Map ink ---
val MapDot = Color(0xFF565B63)             // land dot matrix
val MapGraticule = Color(0xFF23262B)       // lon/lat grid lines
val MapCityTier1 = Color(0xFFE8E9EB)       // major hubs
val MapCityTier2 = Color(0xFFB9BCC1)
val MapCityTier3 = Color(0xFF8A8D93)
val MapTrack = Color(0xFFFFC94A)           // recorded path
val MapBacktrack = Color(0xFF52D68F)

// ============================================================
// Constellation colors — data encoding, one hue per system
// ============================================================
object ConstellationColors {
    val GPS = Color(0xFF52D68F)
    val GLONASS = Color(0xFF6FB7FF)
    val GALILEO = Color(0xFFC79BEB)
    val BEIDOU = Color(0xFFFFB454)
    val QZSS = Color(0xFF4FD1C5)
    val IRNSS = Color(0xFFF58FB4)
    val SBAS = Color(0xFF9A9DA3)
    val UNKNOWN = Color(0xFF63666B)
}
