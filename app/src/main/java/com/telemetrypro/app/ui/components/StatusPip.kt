package com.telemetrypro.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.ui.theme.FixGreen
import com.telemetrypro.app.ui.theme.TextTertiary
import com.telemetrypro.app.ui.theme.WarnAmber

/**
 * LED-style status dot. Only the ACTIVE state breathes —
 * motion carries meaning (a live fix), and elsewhere the UI stays still.
 */
@Composable
fun StatusPip(
    status: PipStatus = PipStatus.ACTIVE,
    size: Int = 8,
    modifier: Modifier = Modifier
) {
    val color = when (status) {
        PipStatus.ACTIVE -> FixGreen
        PipStatus.WARNING -> WarnAmber
        PipStatus.INACTIVE -> TextTertiary
    }

    val breathing = rememberInfiniteTransition(label = "pip")
    val alpha by breathing.animateFloat(
        initialValue = 1f,
        targetValue = if (status == PipStatus.ACTIVE) 0.45f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pipAlpha"
    )

    Canvas(modifier = modifier.size(size.dp).alpha(alpha)) {
        drawCircle(color = color.copy(alpha = 0.25f), radius = size.toFloat() + 3f)
        drawCircle(color = color)
    }
}

enum class PipStatus { ACTIVE, WARNING, INACTIVE }
