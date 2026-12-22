package com.telemetrypro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.R
import com.telemetrypro.app.data.ConstellationStats
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.Eyebrow
import com.telemetrypro.app.ui.theme.FixGreen
import com.telemetrypro.app.ui.theme.TextSecondary

/** Per-constellation summary: visible vs used-in-fix counts. */
@Composable
fun ConstellationStatsCard(
    stats: List<ConstellationStats>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(AppSurface, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            stringResource(R.string.constellations_title),
            style = Eyebrow,
            color = TextSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (stats.isEmpty()) {
            Text(stringResource(R.string.no_data), style = DataXs, color = TextSecondary)
        } else {
            stats.forEach { stat ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stat.constellation.flag} ${stat.constellation.label}",
                        style = DataXs,
                        color = stat.constellation.color,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${stat.usedInFix}/${stat.totalVisible}",
                        style = DataXs,
                        color = if (stat.usedInFix > 0) FixGreen else TextSecondary
                    )
                }
            }
        }
        Spacer(Modifier.height(0.dp))
    }
}
