package com.telemetrypro.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.telemetrypro.app.ui.components.AppTab
import com.telemetrypro.app.ui.components.BottomNavBar
import com.telemetrypro.app.ui.screens.MapScreen
import com.telemetrypro.app.ui.screens.PositionScreen
import com.telemetrypro.app.ui.screens.SatellitesScreen
import com.telemetrypro.app.ui.screens.SettingsScreen
import com.telemetrypro.app.ui.screens.TrackScreen
import com.telemetrypro.app.ui.theme.TelemetryProTheme
import com.telemetrypro.app.viewmodel.GpsViewModel

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context?) {
        try {
            val wrapped = if (newBase != null) {
                LocaleHelper.wrapContext(newBase)
            } else newBase
            super.attachBaseContext(wrapped)
        } catch (e: Exception) {
            super.attachBaseContext(newBase)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.init(this)

        setContent {
            TelemetryProTheme {
                MainApp()
            }
        }
    }
}

@Composable
private fun MainApp() {
    val viewModel: GpsViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isOnlineMode by viewModel.isOnlineMode.collectAsStateWithLifecycle()
    val isNetworkAvailable by viewModel.isNetworkAvailable.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val nmeaLoggingEnabled by viewModel.nmeaLoggingEnabled.collectAsStateWithLifecycle()
    val cellInfo by viewModel.cellInfoProvider.cellInfo.collectAsStateWithLifecycle()
    val coordFormatDms by viewModel.coordFormatDms.collectAsStateWithLifecycle()
    val speedUnit by viewModel.speedUnit.collectAsStateWithLifecycle()
    val altitudeUnit by viewModel.altitudeUnit.collectAsStateWithLifecycle()
    val distanceUnit by viewModel.distanceUnit.collectAsStateWithLifecycle()
    val satSortKey by viewModel.satSortKey.collectAsStateWithLifecycle()
    val satSortAsc by viewModel.satSortAsc.collectAsStateWithLifecycle()
    val sessionSortKey by viewModel.sessionSortKey.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableStateOf(AppTab.POSITION) }

    val hasPermission = remember {
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
    var permissionGranted by remember { mutableStateOf(hasPermission) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        permissionGranted = granted
        if (granted) {
            viewModel.startMonitoring()
            Toast.makeText(context, context.getString(R.string.gps_started), Toast.LENGTH_SHORT).show()
        }
    }

    // Request permission on launch
    LaunchedEffect(Unit) {
        if (!permissionGranted) {
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            viewModel.startMonitoring()
        }
    }

    // Lifecycle-aware start/stop
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (permissionGranted) viewModel.startMonitoring()
                }
                Lifecycle.Event.ON_PAUSE -> viewModel.stopMonitoring()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                AppTab.POSITION -> PositionScreen(
                    state = state,
                    coordFormatDms = coordFormatDms,
                    speedUnit = speedUnit,
                    altitudeUnit = altitudeUnit,
                    cellInfo = cellInfo,
                    onRefreshCellInfo = { viewModel.refreshCellInfo() }
                )
                AppTab.MAP -> MapScreen(
                    state = state,
                    distanceUnit = distanceUnit
                )
                AppTab.SATELLITES -> SatellitesScreen(
                    state = state,
                    sortKey = satSortKey,
                    sortAscending = satSortAsc,
                    onSortChanged = { key, asc -> viewModel.setSatSort(key, asc) }
                )
                AppTab.TRACKS -> TrackScreen(
                    state = state,
                    sessions = sessions,
                    trackRepository = viewModel.trackRepository,
                    distanceUnit = distanceUnit,
                    sessionSortKey = sessionSortKey,
                    onSessionSortChanged = { key -> viewModel.setSessionSort(key) },
                    onStartRecording = { name -> viewModel.startRecording(name) },
                    onStopRecording = { viewModel.stopRecording() },
                    onMarkWaypoint = { label -> viewModel.markWaypoint(label) },
                    onStartBacktrack = { sessionId, reversed -> viewModel.startBacktrack(sessionId, reversed) },
                    onStopBacktrack = { viewModel.stopBacktrack() },
                    onDeleteSession = { id -> viewModel.deleteSession(id) },
                    onRenameSession = { id, name -> viewModel.renameSession(id, name) }
                )
                AppTab.SETTINGS -> SettingsScreen(
                    speedUnit = speedUnit,
                    altitudeUnit = altitudeUnit,
                    distanceUnit = distanceUnit,
                    coordFormatDms = coordFormatDms,
                    isOnlineMode = isOnlineMode,
                    isNetworkAvailable = isNetworkAvailable,
                    nmeaLoggingEnabled = nmeaLoggingEnabled,
                    onSpeedUnitChanged = { key -> viewModel.setSpeedUnit(key) },
                    onAltitudeUnitChanged = { key -> viewModel.setAltitudeUnit(key) },
                    onDistanceUnitChanged = { key -> viewModel.setDistanceUnit(key) },
                    onCoordFormatChanged = { dms -> viewModel.setCoordFormat(dms) },
                    onOnlineModeChanged = { enabled -> viewModel.setOnlineMode(enabled) },
                    onNmeaLoggingChanged = { enabled -> viewModel.setNmeaLoggingEnabled(enabled) },
                    onLanguageChanged = {
                        val intent = Intent(context, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        context.startActivity(intent)
                    }
                )
            }
        }

        BottomNavBar(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it }
        )
    }
}
