package com.telemetrypro.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.R
import com.telemetrypro.app.data.GpsFixStatus
import com.telemetrypro.app.data.LocationState
import com.telemetrypro.app.data.NetworkCellInfoProvider
import com.telemetrypro.app.data.Units
import com.telemetrypro.app.ui.components.DataCard
import com.telemetrypro.app.ui.components.StatusHeader
import com.telemetrypro.app.ui.theme.Accent
import com.telemetrypro.app.ui.theme.AppBackground
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.Caption
import com.telemetrypro.app.ui.theme.DataLg
import com.telemetrypro.app.ui.theme.DataMd
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.Eyebrow
import com.telemetrypro.app.ui.theme.FixGreen
import com.telemetrypro.app.ui.theme.InfoBlue
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary

/**
 * Position dashboard: the live fix in big monospace figures —
 * coordinates, motion (speed, vertical speed), quality (accuracy,
 * satellites) and a collapsible source panel with cell diagnostics.
 */
@Composable
fun PositionScreen(
    state: LocationState,
    coordFormatDms: Int = 0,
    speedUnit: Int = 0,
    altitudeUnit: Int = 0,
    cellInfo: NetworkCellInfoProvider.CellTowerInfo = NetworkCellInfoProvider.CellTowerInfo(),
    onRefreshCellInfo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isFixed = state.fixStatus == GpsFixStatus.FIXED
    val sUnit = Units.speedFromKey(speedUnit)
    val aUnit = Units.altitudeFromKey(altitudeUnit)

    val speedLabel = stringResource(
        when (sUnit) { Units.Speed.KMH -> R.string.unit_kmh; Units.Speed.MPH -> R.string.unit_mph; Units.Speed.KNOTS -> R.string.unit_knots }
    )
    val altLabel = stringResource(if (aUnit == Units.Altitude.METRES) R.string.unit_m else R.string.unit_ft)
    val vsiLabel = stringResource(if (aUnit == Units.Altitude.METRES) R.string.unit_ms else R.string.unit_fts)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
    ) {
        StatusHeader(
            title = stringResource(R.string.nav_position),
            statusLabel = when (state.fixStatus) {
                GpsFixStatus.FIXED -> stringResource(R.string.fix_status_fixed)
                GpsFixStatus.SEARCHING -> stringResource(R.string.fix_status_searching)
                GpsFixStatus.NO_SIGNAL -> stringResource(R.string.fix_status_no_signal)
            },
            statusActive = isFixed
        )

        if (state.flightMode.label.isNotEmpty()) {
            FlightBanner()
        }

        // --- Coordinates (big card) ---
        val latText = if (coordFormatDms == 1) state.latitudeDms
                      else "%.5f".format(state.latitude) + if (state.latitude >= 0) "°N" else "°S"
        val lngText = if (coordFormatDms == 1) state.longitudeDms
                      else "%.5f".format(state.longitude) + if (state.longitude >= 0) "°E" else "°W"
        DataCard(
            label = stringResource(R.string.dashboard_gnss_coords),
            value = latText,
            secondaryValue = lngText,
            compact = true,
            footnote = providerFootnote(state),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            valueColor = if (isFixed) TextPrimary else TextSecondary
        )

        // --- Motion ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DataCard(
                label = stringResource(R.string.dashboard_ground_speed),
                value = "%.1f".format(Units.speed(state.speedKmh, sUnit)),
                unit = speedLabel,
                modifier = Modifier.weight(1f)
            )
            DataCard(
                label = stringResource(R.string.dashboard_altitude),
                value = "%.0f".format(Units.altitude(state.altitudeMeters, aUnit)),
                unit = altLabel,
                modifier = Modifier.weight(1f)
            )
        }

        // --- Vertical speed & quality ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val vsi = Units.vsiValue(state.verticalSpeedMps, aUnit)
            DataCard(
                label = stringResource(R.string.trends_vsi),
                value = (if (vsi >= 0) "+" else "") + "%.1f".format(vsi),
                unit = vsiLabel,
                valueColor = when {
                    vsi > 0.5f -> FixGreen
                    vsi < -0.5f -> InfoBlue
                    else -> TextSecondary
                },
                compact = true,
                modifier = Modifier.weight(1f)
            )
            DataCard(
                label = stringResource(R.string.dashboard_accuracy),
                value = "%.0f".format(state.accuracy),
                unit = stringResource(R.string.dashboard_unit_m),
                valueColor = if (state.accuracy < 10f) FixGreen else TextSecondary,
                compact = true,
                modifier = Modifier.weight(1f)
            )
            DataCard(
                label = stringResource(R.string.dashboard_sat_count),
                value = "${state.usedSatellites}/${state.totalSatellites}",
                valueColor = if (state.usedSatellites > 0) FixGreen else TextSecondary,
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }

        // --- Source panel (collapsible diagnostics) ---
        SourcePanel(
            state = state,
            cellInfo = cellInfo,
            onRefreshCellInfo = onRefreshCellInfo,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun providerFootnote(state: LocationState): String {
    val ttff = if (state.ttffMillis > 0)
        " · " + stringResource(R.string.ttff_format, state.ttffMillis / 1000.0) else ""
    return when (state.provider) {
        "gps" -> stringResource(R.string.provider_gps) + ttff
        "network" -> stringResource(R.string.provider_network)
        "fused" -> stringResource(R.string.provider_fused)
        else -> if (state.fixStatus == GpsFixStatus.FIXED) state.provider
                else stringResource(R.string.provider_none)
    }
}

@Composable
private fun SourcePanel(
    state: LocationState,
    cellInfo: NetworkCellInfoProvider.CellTowerInfo,
    onRefreshCellInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .background(AppSurface, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.source_panel_title), style = Eyebrow, color = TextSecondary)
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = TextSecondary
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                InfoLine(stringResource(R.string.source_assist), if (state.isOnlineMode) stringResource(R.string.state_on) else stringResource(R.string.state_off))
                InfoLine(stringResource(R.string.source_network), if (state.isNetworkAvailable) stringResource(R.string.state_connected) else stringResource(R.string.state_disconnected))
                InfoLine(stringResource(R.string.source_bearing), if (state.bearing > 0) "${state.bearing.toInt()}°" else "—")

                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.cell_panel_title),
                    style = Eyebrow,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                        .clickable { onRefreshCellInfo() }
                )
                if (!cellInfo.available) {
                    Text(
                        stringResource(R.string.cell_unavailable),
                        style = DataXs, color = TextSecondary
                    )
                } else {
                    InfoLine(stringResource(R.string.cell_operator), cellInfo.operatorName)
                    InfoLine(stringResource(R.string.cell_network_type),
                        cellInfo.networkTypeName + if (cellInfo.isRoaming) " · " + stringResource(R.string.cell_roaming) else "")
                    InfoLine(stringResource(R.string.cell_signal),
                        if (cellInfo.rsrpDbm != Int.MIN_VALUE) "${cellInfo.rsrpDbm} dBm" else "—")
                    InfoLine(stringResource(R.string.cell_id), "${cellInfo.mcc}-${cellInfo.mnc} · CI ${cellInfo.cellId} · TAC ${cellInfo.tac}")
                }
                Text(
                    stringResource(R.string.cell_refresh_hint),
                    style = Caption,
                    color = TextSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = DataXs, color = TextSecondary)
        Text(value, style = DataXs, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}
