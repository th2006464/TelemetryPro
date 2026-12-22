package com.telemetrypro.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telemetrypro.app.R
import com.telemetrypro.app.data.SatelliteInfo
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.AppSurfaceHighest
import com.telemetrypro.app.ui.theme.Caption
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.Eyebrow
import com.telemetrypro.app.ui.theme.TextSecondary

/** Signal-strength bars for the strongest satellites, constellation-coloured. */
@Composable
fun SnrBarGraph(
    satellites: List<SatelliteInfo>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(AppSurface, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.snr_signal_strength), style = Eyebrow, color = TextSecondary)
            Text(stringResource(R.string.snr_dbhz), style = DataXs, color = TextSecondary)
        }

        Spacer(Modifier.height(14.dp))

        if (satellites.isEmpty()) {
            Text(stringResource(R.string.snr_no_data), style = DataXs, color = TextSecondary)
        } else {
            val sorted = satellites.sortedByDescending { it.snr }
            val displayCount = minOf(sorted.size, 16)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (i in 0 until displayCount) {
                    val sat = sorted[i]
                    val ratio = (sat.snr / 50f).coerceIn(0f, 1f)
                    val height = (ratio * 110).coerceAtLeast(4f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${sat.snr.toInt()}",
                            style = DataXs.copy(fontSize = 9.sp),
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(3.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(height.dp)
                        ) {
                            drawRoundRect(
                                color = AppSurfaceHighest,
                                cornerRadius = CornerRadius(2f, 2f),
                                size = Size(size.width, height.dp.toPx())
                            )
                            drawRoundRect(
                                color = sat.constellation.color,
                                cornerRadius = CornerRadius(2f, 2f),
                                size = Size(size.width, size.height)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "${sat.constellation.label.first()}${sat.svid}",
                            style = DataXs.copy(fontSize = 8.sp),
                            color = sat.constellation.color,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                satellites.map { it.constellation }.distinct().forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(modifier = Modifier.size(7.dp)) { drawCircle(color = c.color) }
                        Spacer(Modifier.width(4.dp))
                        Text(c.label, style = Caption, color = c.color)
                    }
                }
            }
        }
    }
}
