package com.telemetrypro.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.R
import com.telemetrypro.app.data.LocationState
import com.telemetrypro.app.data.LockStatus
import com.telemetrypro.app.data.SatelliteInfo
import com.telemetrypro.app.ui.components.SnrBarGraph
import com.telemetrypro.app.ui.components.StatusHeader
import com.telemetrypro.app.ui.theme.Accent
import com.telemetrypro.app.ui.theme.AppBackground
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.AppSurfaceHighest
import com.telemetrypro.app.ui.theme.Caption
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.Eyebrow
import com.telemetrypro.app.ui.theme.FixGreen
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary
import com.telemetrypro.app.ui.theme.TextTertiary

/**
 * Satellite inventory: constellation summary chips, SNR bars and the
 * full satellite table with user-controlled sorting
 * (signal / constellation / PRN / elevation, asc or desc — persisted).
 */
@Composable
fun SatellitesScreen(
    state: LocationState,
    sortKey: Int = 0,
    sortAscending: Boolean = false,
    onSortChanged: (Int, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val sortedSats = remember(state.satellites, sortKey, sortAscending) {
        val comparator: Comparator<SatelliteInfo> = when (sortKey) {
            1 -> compareBy<SatelliteInfo> { it.constellation.constellationType }
            2 -> compareBy<SatelliteInfo> { it.svid }
            3 -> compareBy<SatelliteInfo> { it.elevation }
            else -> compareBy<SatelliteInfo> { it.snr }
        }
        val withFallback = comparator.thenBy { it.svid }
        if (sortAscending) state.satellites.sortedWith(withFallback)
        else state.satellites.sortedWith(withFallback.reversed())
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        item(key = "header") {
            StatusHeader(
                title = stringResource(R.string.nav_satellites),
                statusLabel = stringResource(R.string.skyview_svs_count, state.usedSatellites, state.totalSatellites),
                statusActive = state.usedSatellites > 0
            )
        }

        // Constellation chips
        if (state.constellationStats.isNotEmpty()) {
            item(key = "constellations") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.constellationStats.forEach { stat ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .background(AppSurface, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Canvas(modifier = Modifier.size(8.dp)) {
                                drawCircle(color = stat.constellation.color)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stat.constellation.label,
                                style = DataXs,
                                color = stat.constellation.color,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${stat.usedInFix}/${stat.totalVisible}",
                                style = DataXs,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // SNR graph
        if (state.satellites.isNotEmpty()) {
            item(key = "snr") {
                SnrBarGraph(
                    satellites = state.satellites,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }
        }

        // Sort controls + table
        item(key = "sortbar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.skyview_inventory),
                    style = Eyebrow,
                    color = TextSecondary
                )
                SortControl(sortKey, sortAscending, onSortChanged)
            }
        }

        if (state.satellites.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(R.string.skyview_searching),
                    style = DataXs,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        } else {
            items(
                items = sortedSats,
                key = { "${it.constellation.constellationType}_${it.svid}" }
            ) { sat ->
                SatelliteRow(sat, Modifier.padding(horizontal = 20.dp))
            }
            item(key = "bottom") { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SortControl(
    sortKey: Int,
    sortAscending: Boolean,
    onSortChanged: (Int, Boolean) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val labels = listOf(
        stringResource(R.string.sort_snr),
        stringResource(R.string.sort_constellation),
        stringResource(R.string.sort_prn),
        stringResource(R.string.sort_elevation)
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onSortChanged(sortKey, !sortAscending) }) {
            Icon(
                imageVector = if (sortAscending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                contentDescription = stringResource(
                    if (sortAscending) R.string.sort_ascending else R.string.sort_descending
                ),
                tint = TextSecondary
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(AppSurfaceHighest, RoundedCornerShape(50))
                .clickable { menuOpen = true }
                .padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Sort,
                contentDescription = stringResource(R.string.sort_by),
                tint = Accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(labels.getOrElse(sortKey) { labels[0] }, style = Caption, color = TextPrimary)
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                labels.forEachIndexed { index, label ->
                    DropdownMenuItem(
                        text = { Text(label, style = Caption) },
                        onClick = {
                            menuOpen = false
                            if (index == sortKey) onSortChanged(index, !sortAscending)
                            else onSortChanged(index, sortAscending)
                        },
                        leadingIcon = {
                            Canvas(modifier = Modifier.size(8.dp)) {
                                if (index == sortKey) drawCircle(color = Accent)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SatelliteRow(sat: SatelliteInfo, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "${sat.constellation.label.first()}${sat.svid.toString().padStart(2, '0')}",
            style = DataXs,
            color = TextPrimary,
            modifier = Modifier.width(44.dp)
        )
        Text(
            sat.constellation.label,
            style = DataXs,
            color = sat.constellation.color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(58.dp)
        )
        Text("${sat.elevation.toInt()}°", style = DataXs, color = TextSecondary, modifier = Modifier.width(38.dp))
        Text("${sat.azimuth.toInt()}°", style = DataXs, color = TextSecondary, modifier = Modifier.width(42.dp))
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
        ) {
            val ratio = (sat.snr / 50f).let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }
            drawRect(color = AppSurfaceHighest)
            drawRect(color = sat.constellation.color, size = Size(size.width * ratio, size.height))
        }
        Canvas(modifier = Modifier.width(16.dp).size(8.dp).padding(end = 2.dp)) {
            drawCircle(
                color = when (sat.lockStatus) {
                    LockStatus.LOCKED -> FixGreen
                    LockStatus.SYNCING -> Accent
                    LockStatus.SEARCHING -> TextTertiary
                }
            )
        }
    }
}
