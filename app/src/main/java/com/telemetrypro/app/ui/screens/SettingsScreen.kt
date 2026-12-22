package com.telemetrypro.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.LocaleHelper
import com.telemetrypro.app.R
import com.telemetrypro.app.ui.components.StatusHeader
import com.telemetrypro.app.ui.theme.Accent
import com.telemetrypro.app.ui.theme.AppBackground
import com.telemetrypro.app.ui.theme.AppHairline
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.AppSurfaceHighest
import com.telemetrypro.app.ui.theme.BodySm
import com.telemetrypro.app.ui.theme.Caption
import com.telemetrypro.app.ui.theme.DataMd
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.Eyebrow
import com.telemetrypro.app.ui.theme.FixGreen
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary
import com.telemetrypro.app.ui.theme.TextTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Settings — every control here is real and persisted: measurement
 * units applied app-wide, coordinate format, NMEA logging, network
 * mode, and language. Plus an honest about block.
 */
@Composable
fun SettingsScreen(
    speedUnit: Int = 0,
    altitudeUnit: Int = 0,
    distanceUnit: Int = 0,
    coordFormatDms: Int = 0,
    isOnlineMode: Boolean = false,
    isNetworkAvailable: Boolean = false,
    nmeaLoggingEnabled: Boolean = false,
    onSpeedUnitChanged: (Int) -> Unit = {},
    onAltitudeUnitChanged: (Int) -> Unit = {},
    onDistanceUnitChanged: (Int) -> Unit = {},
    onCoordFormatChanged: (Int) -> Unit = {},
    onOnlineModeChanged: (Boolean) -> Unit = {},
    onNmeaLoggingChanged: (Boolean) -> Unit = {},
    onLanguageChanged: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isZh = LocaleHelper.isZh(context)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
    ) {
        StatusHeader(
            title = stringResource(R.string.nav_settings),
            statusLabel = if (isNetworkAvailable) stringResource(R.string.state_connected)
                          else stringResource(R.string.state_disconnected),
            statusActive = isNetworkAvailable
        )

        // ===== Units =====
        SettingsSection(stringResource(R.string.settings_section_units)) {
            SettingRow(stringResource(R.string.settings_speed_unit)) {
                SegmentControl(
                    options = listOf(
                        stringResource(R.string.unit_kmh),
                        stringResource(R.string.unit_mph),
                        stringResource(R.string.unit_knots)
                    ),
                    selectedIndex = speedUnit,
                    onSelect = onSpeedUnitChanged
                )
            }
            SettingRow(stringResource(R.string.settings_altitude_unit)) {
                SegmentControl(
                    options = listOf(
                        stringResource(R.string.unit_m),
                        stringResource(R.string.unit_ft)
                    ),
                    selectedIndex = altitudeUnit,
                    onSelect = onAltitudeUnitChanged
                )
            }
            SettingRow(stringResource(R.string.settings_distance_unit)) {
                SegmentControl(
                    options = listOf(
                        stringResource(R.string.unit_km),
                        stringResource(R.string.unit_mi)
                    ),
                    selectedIndex = distanceUnit,
                    onSelect = onDistanceUnitChanged
                )
            }
        }

        // ===== Display =====
        SettingsSection(stringResource(R.string.settings_section_display)) {
            SettingRow(stringResource(R.string.settings_coord_system)) {
                SegmentControl(
                    options = listOf(
                        stringResource(R.string.settings_crs_dd),
                        stringResource(R.string.settings_crs_dms)
                    ),
                    selectedIndex = coordFormatDms,
                    onSelect = onCoordFormatChanged
                )
            }
            SettingRow(
                title = stringResource(R.string.settings_nmea_record),
                subtitle = stringResource(R.string.settings_nmea_record_subtitle)
            ) {
                Switch(
                    checked = nmeaLoggingEnabled,
                    onCheckedChange = onNmeaLoggingChanged
                )
            }
        }

        // ===== Network =====
        SettingsSection(stringResource(R.string.settings_section_network)) {
            SettingRow(
                title = stringResource(R.string.network_mode),
                subtitle = if (isOnlineMode) stringResource(R.string.network_mode_online_desc)
                           else stringResource(R.string.network_mode_offline_desc)
            ) {
                Switch(
                    checked = isOnlineMode,
                    onCheckedChange = onOnlineModeChanged
                )
            }
            Text(
                stringResource(R.string.settings_privacy_desc),
                style = Caption,
                color = TextTertiary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        }

        // ===== Language =====
        SettingsSection(stringResource(R.string.settings_language)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "zh" to stringResource(R.string.settings_lang_chinese),
                    "en" to stringResource(R.string.settings_lang_english)
                ).forEach { (code, label) ->
                    val isSelected = (code == "zh" && isZh) || (code == "en" && !isZh)
                    Text(
                        label,
                        style = DataMd,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) Accent else TextSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (isSelected) Accent.copy(alpha = 0.14f) else AppSurfaceHighest,
                                RoundedCornerShape(10.dp)
                            )
                            .border(
                                1.dp,
                                if (isSelected) Accent.copy(alpha = 0.5f) else AppHairline,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if ((code == "zh") != isZh) {
                                    LocaleHelper.setLanguage(context, code)
                                    Toast.makeText(
                                        context, context.getString(R.string.lang_changed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onLanguageChanged()
                                }
                            }
                            .padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }

        // ===== About =====
        SettingsSection(stringResource(R.string.settings_section_about)) {
            val pkgInfo = remember {
                try {
                    context.packageManager.getPackageInfo(context.packageName, 0)
                } catch (_: Exception) { null }
            }
            val versionName = pkgInfo?.versionName ?: "?"
            val buildDate = remember {
                try {
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        .format(Date(pkgInfo?.lastUpdateTime ?: 0L))
                } catch (_: Exception) { "" }
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                AboutLine(stringResource(R.string.settings_version), "v$versionName")
                if (buildDate.isNotEmpty()) {
                    AboutLine(stringResource(R.string.settings_build_date), buildDate)
                }
                AboutLine(
                    stringResource(R.string.settings_project_url),
                    stringResource(R.string.settings_project_url_value)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.settings_privacy_title),
                    style = BodySm, color = TextPrimary, fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.settings_privacy_note),
                    style = Caption, color = TextTertiary
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

// ============================================================
// Building blocks
// ============================================================

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(top = 10.dp)) {
        Text(
            title,
            style = Eyebrow,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .background(AppSurface, RoundedCornerShape(16.dp))
        ) {
            content()
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = DataXs, color = TextPrimary, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, style = Caption, color = TextTertiary, modifier = Modifier.padding(top = 2.dp))
            }
        }
        trailing()
    }
}

/** Segmented picker — one option highlighted in accent. */
@Composable
private fun SegmentControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selectedIndex
            Text(
                option,
                style = DataXs,
                color = if (isSelected) Accent else TextSecondary,
                modifier = Modifier
                    .background(
                        if (isSelected) Accent.copy(alpha = 0.14f) else AppSurfaceHighest,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelect(index) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = Caption, color = TextSecondary)
        Text(value, style = Caption, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}
