package com.telemetrypro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.R
import com.telemetrypro.app.ui.theme.Accent
import com.telemetrypro.app.ui.theme.AppBackground
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.Eyebrow
import com.telemetrypro.app.ui.theme.TextSecondary

/** Live tail of the raw NMEA stream (last lines, monospace). */
@Composable
fun NmeaFeed(
    lines: List<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(AppSurface, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.nmea_raw_stream), style = Eyebrow, color = TextSecondary)
            Text(
                if (lines.isNotEmpty()) stringResource(R.string.nmea_logging) else stringResource(R.string.nmea_idle),
                style = DataXs,
                color = if (lines.isNotEmpty()) Accent else TextSecondary
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .background(AppBackground, RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (lines.isEmpty()) {
                    Text(
                        stringResource(R.string.nmea_waiting),
                        style = DataXs,
                        color = TextSecondary.copy(alpha = 0.6f)
                    )
                } else {
                    lines.takeLast(15).forEach { line ->
                        Text(
                            text = line,
                            style = DataXs.copy(color = TextSecondary),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
