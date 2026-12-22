package com.telemetrypro.app.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.telemetrypro.app.data.TrackPoint
import com.telemetrypro.app.data.TrackRepository
import com.telemetrypro.app.data.TrackSession
import com.telemetrypro.app.data.Units
import com.telemetrypro.app.ui.components.GridMap
import com.telemetrypro.app.ui.components.NmeaFeed
import com.telemetrypro.app.ui.components.StatusHeader
import com.telemetrypro.app.ui.theme.Accent
import com.telemetrypro.app.ui.theme.AppBackground
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.Caption
import com.telemetrypro.app.ui.theme.DataMd
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.ErrorRed
import com.telemetrypro.app.ui.theme.FixGreen
import com.telemetrypro.app.ui.theme.MarkerOrange
import com.telemetrypro.app.ui.theme.OnAccent
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Track recording & history. Records with waypoints, replays with
 * backtrack, and a sortable history list (time / distance /
 * duration / name). Destructive actions always confirm first.
 */
@Composable
fun TrackScreen(
    state: LocationState,
    sessions: List<TrackSession>,
    trackRepository: TrackRepository,
    distanceUnit: Int = 0,
    sessionSortKey: Int = 0,
    onSessionSortChanged: (Int) -> Unit = {},
    onStartRecording: (String) -> Unit,
    onStopRecording: () -> Unit,
    onMarkWaypoint: (String) -> Unit,
    onStartBacktrack: (Long, Boolean) -> Unit,
    onStopBacktrack: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onRenameSession: (Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isZh = LocaleHelper.isZh(context)
    val directions = stringArrayResource(R.array.directions_8)
    val distUnit = Units.distanceFromKey(distanceUnit)
    val isRecording = state.isRecording

    val isBacktracking by trackRepository.isBacktracking.collectAsState()
    val backtrackPoints by trackRepository.backtrackPoints.collectAsState()
    val backtrackSourceId by trackRepository.backtrackSourceId.collectAsState()
    val backtrackReversed by trackRepository.backtrackReversed.collectAsState()
    val currentWaypoints by trackRepository.currentWaypoints.collectAsState()

    var showWaypointDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Long?>(null) }
    var renameTarget by remember { mutableStateOf<Long?>(null) }
    var renameText by remember { mutableStateOf("") }
    var backtrackConfirm by remember { mutableStateOf<Pair<Long, Boolean>?>(null) }
    var expandedSessionId by remember { mutableStateOf<Long?>(null) }

    val sortedSessions = remember(sessions, sessionSortKey) {
        when (sessionSortKey) {
            1 -> sessions.sortedByDescending { it.totalDistanceKm }
            2 -> sessions.sortedByDescending { it.endTime - it.startTime }
            3 -> sessions.sortedBy { it.name.lowercase() }
            else -> sessions.sortedByDescending { it.startTime }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(AppBackground),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)
    ) {
        item(key = "header") {
            StatusHeader(
                title = stringResource(R.string.nav_tracks),
                statusLabel = when {
                    isRecording -> stringResource(R.string.recording_recording)
                    isBacktracking -> stringResource(R.string.backtrack_active)
                    state.fixStatus == GpsFixStatus.FIXED -> stringResource(R.string.fix_status_fixed)
                    else -> stringResource(R.string.fix_status_searching)
                },
                statusActive = isRecording || isBacktracking ||
                        state.fixStatus == GpsFixStatus.FIXED
            )
        }

        // ===== Active backtrack =====
        if (isBacktracking) {
            item(key = "backtrack") {
                val sourceSession = sessions.find { it.id == backtrackSourceId }
                val sourcePath = sourceSession?.points ?: emptyList()
                val sourceWps = sourceSession?.waypoints ?: emptyList()
                val effectiveSource = if (backtrackReversed) sourcePath.reversed() else sourcePath
                val effectiveWps = if (backtrackReversed) sourceWps.reversed() else sourceWps

                val currentPos = if (state.fixStatus == GpsFixStatus.FIXED) {
                    TrackPoint(state.latitude, state.longitude, state.altitudeMeters,
                        state.speedKmh, state.accuracy, System.currentTimeMillis())
                } else null
                val nearest = currentPos?.let {
                    trackRepository.nearestPointOnSource(it.latitude, it.longitude)
                }
                val deviation = nearest?.second ?: 0.0
                val offPath = deviation > 15.0

                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(
                                R.string.backtrack_of,
                                sourceSession?.name
                                    ?: stringResource(R.string.backtrack_source_fallback)
                            ),
                            style = DataMd, color = FixGreen, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    GridMap(
                        sourcePath = effectiveSource,
                        waypoints = effectiveWps,
                        backtrackPoints = backtrackPoints,
                        currentPosition = currentPos,
                        offPath = offPath
                    )
                    if (offPath) {
                        Text(
                            stringResource(R.string.backtrack_off_path, deviation.toInt()),
                            style = DataXs, color = ErrorRed,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                    BacktrackStats(
                        walkedKm = pathDistanceKm(backtrackPoints),
                        remainingKm = remainingKm(effectiveSource, nearest?.third ?: 0),
                        nextWaypoint = nextWaypoint(effectiveWps, effectiveSource, nearest?.third, currentPos, isZh, directions.toList()),
                        distUnit = distUnit
                    )
                    Button(
                        onClick = onStopBacktrack,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ErrorRed.copy(alpha = 0.16f),
                            contentColor = ErrorRed
                        ),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Text(stringResource(R.string.backtrack_stop_save))
                    }
                }
            }
        }

        // ===== Recorder =====
        item(key = "recorder") {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                GridMap(
                    recordedPoints = if (isRecording) state.recordingPoints else emptyList(),
                    waypoints = currentWaypoints,
                    currentPosition = if (state.fixStatus == GpsFixStatus.FIXED) {
                        TrackPoint(state.latitude, state.longitude, state.altitudeMeters,
                            state.speedKmh, state.accuracy, System.currentTimeMillis())
                    } else null,
                    mapHeight = 240
                )

                if (!isRecording) {
                    var inputName by remember { mutableStateOf("") }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = inputName,
                            onValueChange = { inputName = it },
                            placeholder = { Text(stringResource(R.string.recording_name_hint), style = Caption) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        // Blank names get a numbered default when saved.
                        Button(
                            onClick = {
                                onStartRecording(inputName.trim())
                                inputName = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Accent, contentColor = OnAccent
                            )
                        ) {
                            Text(stringResource(R.string.recording_start))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                stringResource(R.string.recording_recording),
                                style = DataMd, color = FixGreen, fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "${Units.formatDistance(state.recordingDistanceKm * 1000, distUnit)} · " +
                                        "${state.recordingPoints.size} pts · ${currentWaypoints.size} WP",
                                style = DataXs, color = TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { showWaypointDialog = true },
                                enabled = state.fixStatus == GpsFixStatus.FIXED
                            ) {
                                Text(stringResource(R.string.waypoint_mark))
                            }
                            Button(
                                onClick = onStopRecording,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ErrorRed.copy(alpha = 0.16f),
                                    contentColor = ErrorRed
                                )
                            ) {
                                Text(stringResource(R.string.recording_stop))
                            }
                        }
                    }
                }

                NmeaFeed(
                    lines = state.nmeaLogLines,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                )
            }
        }

        // ===== History =====
        item(key = "history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.recording_history, sessions.size),
                    style = com.telemetrypro.app.ui.theme.Eyebrow,
                    color = TextSecondary
                )
                SessionSortControl(sessionSortKey, onSessionSortChanged)
            }
        }

        if (sessions.isEmpty()) {
            item(key = "history_empty") {
                Text(
                    stringResource(R.string.recording_empty),
                    style = DataXs, color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        } else {
            items(items = sortedSessions, key = { it.id }) { session ->
                SessionCard(
                    session = session,
                    expanded = expandedSessionId == session.id,
                    isBacktrackingThis = isBacktracking && backtrackSourceId == session.id,
                    distUnit = distUnit,
                    onToggle = {
                        expandedSessionId = if (expandedSessionId == session.id) null else session.id
                    },
                    onStartBacktrack = { reversed -> backtrackConfirm = session.id to reversed },
                    onRename = { renameTarget = session.id; renameText = session.name },
                    onDelete = { deleteTarget = session.id }
                )
            }
        }
    }

    // ===== Waypoint dialog =====
    if (showWaypointDialog) {
        var waypointName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWaypointDialog = false },
            title = { Text(stringResource(R.string.waypoint_dialog_title)) },
            text = {
                Column {
                    Text(
                        stringResource(
                            R.string.waypoint_position,
                            state.latitude, state.longitude
                        ),
                        style = DataXs, color = TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = waypointName,
                        onValueChange = { waypointName = it },
                        placeholder = { Text(stringResource(R.string.waypoint_name_hint), style = Caption) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onMarkWaypoint(waypointName)
                    showWaypointDialog = false
                }) { Text(stringResource(R.string.action_mark), color = MarkerOrange, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showWaypointDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // ===== Delete confirmation =====
    deleteTarget?.let { targetId ->
        val session = sessions.find { it.id == targetId }
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.delete_track_title)) },
            text = {
                Text(stringResource(R.string.delete_track_message, session?.name ?: ""))
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSession(targetId)
                    deleteTarget = null
                }) { Text(stringResource(R.string.action_delete), color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // ===== Rename dialog =====
    renameTarget?.let { targetId ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.rename_track_title)) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) onRenameSession(targetId, renameText.trim())
                    renameTarget = null
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // ===== Backtrack confirmation =====
    backtrackConfirm?.let { (sessionId, reversed) ->
        val session = sessions.find { it.id == sessionId }
        val sessionEndPt = if (reversed) session?.points?.firstOrNull() else session?.points?.lastOrNull()
        val mismatchMeters = if (sessionEndPt != null && state.fixStatus == GpsFixStatus.FIXED) {
            GeoUtils.haversineM(state.latitude, state.longitude, sessionEndPt.latitude, sessionEndPt.longitude)
        } else null
        val hasMismatch = mismatchMeters != null && mismatchMeters > 50.0

        AlertDialog(
            onDismissRequest = { backtrackConfirm = null },
            title = { Text(stringResource(R.string.backtrack_confirm_title)) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.backtrack_confirm_track, session?.name ?: ""),
                        style = DataMd, color = Accent, fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(
                            if (reversed) R.string.backtrack_mode_reverse
                            else R.string.backtrack_mode_forward
                        ),
                        style = DataXs, color = TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    if (mismatchMeters != null) {
                        Text(
                            stringResource(R.string.backtrack_gap, mismatchMeters.toInt()),
                            style = DataXs,
                            color = if (hasMismatch) ErrorRed else FixGreen
                        )
                        if (hasMismatch) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                stringResource(R.string.backtrack_gap_warning),
                                style = DataXs, color = ErrorRed
                            )
                        }
                    } else {
                        Text(
                            stringResource(R.string.backtrack_no_fix),
                            style = DataXs, color = ErrorRed
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onStartBacktrack(sessionId, reversed)
                    backtrackConfirm = null
                }) { Text(stringResource(R.string.action_confirm), color = FixGreen, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { backtrackConfirm = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

// ============================================================
// History card
// ============================================================

@Composable
private fun SessionCard(
    session: TrackSession,
    expanded: Boolean,
    isBacktrackingThis: Boolean,
    distUnit: Units.Distance,
    onToggle: () -> Unit,
    onStartBacktrack: (Boolean) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val distUnitLabel = stringResource(
        if (distUnit == Units.Distance.KILOMETRES) R.string.unit_km else R.string.unit_mi
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .background(AppSurface, RoundedCornerShape(16.dp))
            .clickable { onToggle() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    session.name.ifBlank { stringResource(R.string.track_unnamed) },
                    style = DataMd, color = TextPrimary, fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    "${dateFormat.format(Date(session.startTime))} · " +
                            "${"%.2f".format(Units.distance(session.totalDistanceKm, distUnit))} $distUnitLabel · " +
                            formatDuration(session.startTime, session.endTime),
                    style = DataXs, color = TextSecondary,
                    maxLines = 1
                )
            }
            Row {
                IconButton(onClick = onRename) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.rename_track_title),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
            Text("${session.points.size} pts", style = DataXs, color = TextSecondary)
            if (session.waypoints.isNotEmpty()) {
                Text("${session.waypoints.size} WP", style = DataXs, color = MarkerOrange)
            }
            if (session.backtrackSourceId != null) {
                Text(stringResource(R.string.backtrack_badge), style = DataXs, color = FixGreen)
            }
            if (isBacktrackingThis) {
                Text(stringResource(R.string.backtrack_active_badge), style = DataXs, color = FixGreen)
            }
        }

        if (expanded && !isBacktrackingThis) {
            Spacer(Modifier.height(10.dp))
            if (session.points.size >= 2) {
                GridMap(
                    recordedPoints = session.points,
                    waypoints = session.waypoints,
                    mapHeight = 200
                )
                Spacer(Modifier.height(10.dp))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = { onStartBacktrack(false) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.backtrack_forward))
                }
                OutlinedButton(
                    onClick = { onStartBacktrack(true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.backtrack_reverse))
                }
            }
        }
    }
}

@Composable
private fun SessionSortControl(sortKey: Int, onSortChanged: (Int) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val labels = listOf(
        stringResource(R.string.sort_time),
        stringResource(R.string.sort_distance),
        stringResource(R.string.sort_duration),
        stringResource(R.string.sort_name)
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(com.telemetrypro.app.ui.theme.AppSurfaceHighest, RoundedCornerShape(50))
            .clickable { menuOpen = true }
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Icon(
            Icons.Filled.Sort,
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
                        onSortChanged(index)
                    }
                )
            }
        }
    }
}

@Composable
private fun BacktrackStats(
    walkedKm: Double,
    remainingKm: Double,
    nextWaypoint: String?,
    distUnit: Units.Distance
) {
    val unitLabel = stringResource(
        if (distUnit == Units.Distance.KILOMETRES) R.string.unit_km else R.string.unit_mi
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.backtrack_walked), style = DataXs, color = TextSecondary)
            Text(
                "%.2f %s".format(Units.distance(walkedKm, distUnit), unitLabel),
                style = DataMd, color = FixGreen, fontWeight = FontWeight.SemiBold
            )
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.backtrack_remaining), style = DataXs, color = TextSecondary)
            Text(
                "%.2f %s".format(Units.distance(remainingKm, distUnit), unitLabel),
                style = DataMd, color = Accent
            )
        }
        if (nextWaypoint != null) {
            Column(Modifier.weight(1.3f)) {
                Text(stringResource(R.string.backtrack_next_wp), style = DataXs, color = TextSecondary)
                Text(nextWaypoint, style = DataXs, color = MarkerOrange, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

// ============================================================
// Helpers
// ============================================================

private fun pathDistanceKm(points: List<TrackPoint>): Double {
    if (points.size < 2) return 0.0
    var d = 0.0
    for (i in 1 until points.size) {
        d += GeoUtils.haversineM(
            points[i - 1].latitude, points[i - 1].longitude,
            points[i].latitude, points[i].longitude
        )
    }
    return d / 1000.0
}

private fun remainingKm(sourcePts: List<TrackPoint>, currentIdx: Int): Double {
    if (currentIdx >= sourcePts.size - 1) return 0.0
    var d = 0.0
    for (i in currentIdx until sourcePts.size - 1) {
        d += GeoUtils.haversineM(
            sourcePts[i].latitude, sourcePts[i].longitude,
            sourcePts[i + 1].latitude, sourcePts[i + 1].longitude
        )
    }
    return d / 1000.0
}

/**
 * The next waypoint ahead along the backtrack direction.
 * Waypoints carry the timestamp of when they were marked on the
 * source recording, so "ahead" compares against the source point
 * nearest to the current position.
 */
private fun nextWaypoint(
    waypoints: List<TrackPoint>,
    sourcePts: List<TrackPoint>,
    nearestIdx: Int?,
    currentPos: TrackPoint?,
    isZh: Boolean,
    directions: List<String>
): String? {
    if (waypoints.isEmpty() || currentPos == null || nearestIdx == null) return null
    if (nearestIdx >= sourcePts.size) return null
    val here = sourcePts[nearestIdx]
    val next = waypoints.firstOrNull { wp ->
        // Forward: waypoints marked after the current source point.
        // Reversed lists arrive here already reversed, so the same
        // timestamp comparison against the (reversed) source holds.
        wp.timestamp >= here.timestamp
    } ?: waypoints.lastOrNull() ?: return null

    val dist = GeoUtils.haversineM(currentPos.latitude, currentPos.longitude, next.latitude, next.longitude)
    val bearing = GeoUtils.bearingDeg(currentPos.latitude, currentPos.longitude, next.latitude, next.longitude)
    val dir = directions[GeoUtils.directionIndex8(bearing)]
    return "${next.waypointLabel.ifBlank { "WP" }} · ${"%.0f".format(dist)}m · $dir"
}

private fun formatDuration(startMs: Long, endMs: Long): String {
    val end = if (endMs > 0) endMs else System.currentTimeMillis()
    val secs = ((end - startMs) / 1000).coerceAtLeast(0)
    val h = secs / 3600
    val m = (secs % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
