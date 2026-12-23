package com.telemetrypro.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.R
import com.telemetrypro.app.ui.theme.Accent
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.Caption
import com.telemetrypro.app.ui.theme.OnAccent
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary

enum class AppTab(
    val labelRes: Int,
    val icon: ImageVector,
    val activeIcon: ImageVector
) {
    POSITION(R.string.nav_position, Icons.Outlined.MyLocation, Icons.Filled.MyLocation),
    MAP(R.string.nav_map, Icons.Outlined.Map, Icons.Filled.Map),
    SATELLITES(R.string.nav_satellites, Icons.Outlined.SatelliteAlt, Icons.Filled.SatelliteAlt),
    TRACKS(R.string.nav_tracks, Icons.Outlined.Route, Icons.Filled.Route),
    SETTINGS(R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings)
}

/** Material 3 bottom navigation — five tabs. The selected tab is unmistakable:
 *  solid amber pill + dark filled icon + bold bright label; unselected stays dim grey.
 *
 *  The pill is always opaque: NavigationBarItem (material3 1.1.2) draws it as
 *  `indicatorColor.copy(alpha = animationProgress)`, discarding the colour's own alpha.
 *  A tint that matches the pill therefore makes the selected icon invisible. */
@Composable
fun BottomNavBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = AppSurface,
        tonalElevation = 0.dp
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.activeIcon else tab.icon,
                        contentDescription = stringResource(tab.labelRes),
                        tint = if (selected) OnAccent else TextSecondary
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = Caption,
                        color = if (selected) TextPrimary else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Accent
                )
            )
        }
    }
}
