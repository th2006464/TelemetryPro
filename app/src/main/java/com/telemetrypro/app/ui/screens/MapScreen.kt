package com.telemetrypro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.LocaleHelper
import com.telemetrypro.app.R
import com.telemetrypro.app.data.GeoUtils
import com.telemetrypro.app.data.GpsFixStatus
import com.telemetrypro.app.data.LocationState
import com.telemetrypro.app.data.Units
import com.telemetrypro.app.ui.components.StatusHeader
import com.telemetrypro.app.ui.map.DotMatrixMap
import com.telemetrypro.app.ui.map.WorldMapCities
import com.telemetrypro.app.ui.theme.Accent
import com.telemetrypro.app.ui.theme.AppBackground
import com.telemetrypro.app.ui.theme.Caption
import com.telemetrypro.app.ui.theme.DataLg
import com.telemetrypro.app.ui.theme.DataMd
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.HeadlineSm
import com.telemetrypro.app.ui.theme.InfoBlue
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary
import com.telemetrypro.app.ui.theme.WarnAmber

/**
 * Offline world map — the "where am I" screen that works in flight.
 * Dot-matrix continents, tiered city labels, a live tie-line to the
 * nearest major city, and distance chips for the closest anchors.
 * Everything renders locally; zero network.
 */
@Composable
fun MapScreen(
    state: LocationState,
    distanceUnit: Int = 0,
    modifier: Modifier = Modifier
) {
    val isZh = LocaleHelper.isZh(androidx.compose.ui.platform.LocalContext.current)
    val directions = stringArrayResource(R.array.directions_8)
    val distUnit = Units.distanceFromKey(distanceUnit)

    val isFixed = state.fixStatus == GpsFixStatus.FIXED &&
            state.latitude != 0.0 && state.longitude != 0.0

    val nearest = remember(state.latitude, state.longitude, isFixed) {
        if (isFixed) WorldMapCities.nearestCities(state.latitude, state.longitude, 3)
        else emptyList()
    }

    Column(modifier = modifier.fillMaxSize().background(AppBackground)) {
        StatusHeader(
            title = stringResource(R.string.nav_map),
            statusLabel = if (isFixed) stringResource(R.string.fix_status_fixed)
                          else stringResource(R.string.fix_status_searching),
            statusActive = isFixed
        )

        // Flight hint
        if (state.flightMode.label.isNotEmpty()) {
            FlightBanner()
        }

        // Nearest anchor city — the one-line answer to "where am I"
        if (nearest.isNotEmpty()) {
            val (city, distM) = nearest.first()
            val bearing = GeoUtils.bearingDeg(state.latitude, state.longitude, city.lat.toDouble(), city.lon.toDouble())
            val dir = directions[GeoUtils.directionIndex8(bearing)]

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .background(com.telemetrypro.app.ui.theme.AppSurface, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.map_nearest_city), style = Caption, color = TextSecondary)
                    Spacer(Modifier.height(2.dp))
                    Text(city.displayName(isZh), style = HeadlineSm, color = TextPrimary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        Units.formatDistance(distM, distUnit),
                        style = DataLg, color = Accent
                    )
                    Text(
                        stringResource(R.string.map_direction_of, dir),
                        style = DataXs, color = InfoBlue
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .background(com.telemetrypro.app.ui.theme.AppSurface, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.map_waiting_fix),
                    style = DataMd, color = TextSecondary
                )
            }
        }

        // The map itself
        DotMatrixMap(
            latitude = state.latitude,
            longitude = state.longitude,
            isFixed = isFixed,
            hasBearing = isFixed && state.speed > 1.5f,
            bearing = state.bearing,
            isZh = isZh,
            showCities = true,
            nearestCity = nearest.firstOrNull()?.first,
            trackPoints = if (state.isRecording) state.recordingPoints else emptyList(),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp)
        )

        // Runner-up anchors
        if (nearest.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                nearest.drop(1).forEach { (city, distM) ->
                    val bearing = GeoUtils.bearingDeg(
                        state.latitude, state.longitude, city.lat.toDouble(), city.lon.toDouble()
                    )
                    val dir = directions[GeoUtils.directionIndex8(bearing)]
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(com.telemetrypro.app.ui.theme.AppSurface, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            city.displayName(isZh),
                            style = DataXs, color = TextPrimary, fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                        Text(
                            "${Units.formatDistance(distM, distUnit)} · $dir",
                            style = DataXs, color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Text(
            stringResource(R.string.map_pinch_hint),
            style = Caption,
            color = TextSecondary.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
fun FlightBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .background(WarnAmber.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.flight_mode_detected),
            style = DataXs,
            color = WarnAmber
        )
    }
}
