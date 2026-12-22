package com.telemetrypro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.ui.theme.AppSurfaceHighest
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.FixGreen
import com.telemetrypro.app.ui.theme.HeadlineSm
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary
import com.telemetrypro.app.ui.theme.WarnAmber

/**
 * Screen header: large title with a live status capsule.
 * One header pattern across all five tabs.
 */
@Composable
fun StatusHeader(
    title: String,
    statusLabel: String,
    statusActive: Boolean,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = HeadlineSm, color = TextPrimary, modifier = Modifier.weight(1f))
            if (trailing != null) trailing()
        }
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusCapsule(text = statusLabel, active = statusActive)
        }
    }
}

/** Pill with a state dot — fix quality, online state, satellite count. */
@Composable
fun StatusCapsule(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = FixGreen,
    inactiveColor: Color = WarnAmber
) {
    Row(
        modifier = modifier
            .background(AppSurfaceHighest, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatusDot(color = if (active) activeColor else inactiveColor)
        Text(text, style = DataXs, color = TextSecondary)
    }
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .size(7.dp)
            .background(color, RoundedCornerShape(50))
    )
}
