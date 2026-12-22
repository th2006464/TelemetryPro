package com.telemetrypro.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// ============================================================
// Telemetry Pro v1.11 — Theme
// Dark-only instrument theme (product identity), mapped onto
// Material 3 roles so system components inherit the tokens.
// ============================================================

private val InstrumentDarkScheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentDim,
    onPrimaryContainer = TextPrimary,

    secondary = FixGreen,
    onSecondary = OnAccent,
    secondaryContainer = AppSurfaceHighest,
    onSecondaryContainer = TextPrimary,

    tertiary = InfoBlue,
    onTertiary = OnAccent,
    tertiaryContainer = AppSurfaceHighest,
    onTertiaryContainer = TextPrimary,

    error = ErrorRed,
    onError = OnAccent,
    errorContainer = ErrorRed.copy(alpha = 0.15f),
    onErrorContainer = ErrorRed,

    background = AppBackground,
    onBackground = TextPrimary,
    surface = AppSurface,
    onSurface = TextPrimary,
    surfaceVariant = AppSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    // surfaceContainer* / surfaceDim / surfaceBright require material3 1.2+;
    // this project pins BOM 2023.10.01 (m3 1.1.x) — see README guardian rules.
    inverseSurface = TextPrimary,
    inverseOnSurface = AppBackground,
    outline = AppHairline,
    outlineVariant = AppHairline
)

@Composable
fun TelemetryProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = InstrumentDarkScheme,
        typography = TelemetryTypography,
        shapes = TelemetryShapes,
        content = content
    )
}
