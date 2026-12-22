package com.telemetrypro.app.data

import android.content.Context
import com.telemetrypro.app.LocaleHelper
import com.telemetrypro.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Manages GPS tracking sessions: start/stop recording,
 * accumulate distance, maintain session history, mark waypoints,
 * and support backtrack mode (re-tracing a previous session).
 *
 * Persistence v2 (1.11+): one JSON file under filesDir/tracks/.
 * Session and waypoint names are JSON-escaped, so any characters
 * are safe. The legacy SharedPreferences format is migrated
 * automatically on first launch and left untouched as a backup.
 */
class TrackRepository(private val context: Context) {

    private val legacyPrefs = context.getSharedPreferences("telemetry_pro_tracks", Context.MODE_PRIVATE)
    private val tracksDir: File get() = File(context.filesDir, "tracks").apply { mkdirs() }
    private val storeFile: File get() = File(tracksDir, "sessions.json")

    /** Context wrapped with the user locale, for default session names. */
    private val localizedContext by lazy { LocaleHelper.wrapContext(context.applicationContext) }

    /** Safety cap: ~12 h at 1 Hz. The session is closed and saved when reached. */
    private val maxPoints = 43_200

    // --- Active recording state ---
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _currentSessionName = MutableStateFlow("")
    val currentSessionName: StateFlow<String> = _currentSessionName.asStateFlow()

    private val _currentDistanceKm = MutableStateFlow(0.0)
    val currentDistanceKm: StateFlow<Double> = _currentDistanceKm.asStateFlow()

    private val _currentPoints = MutableStateFlow<List<TrackPoint>>(emptyList())
    val currentPoints: StateFlow<List<TrackPoint>> = _currentPoints.asStateFlow()

    private val _currentWaypoints = MutableStateFlow<List<TrackPoint>>(emptyList())
    val currentWaypoints: StateFlow<List<TrackPoint>> = _currentWaypoints.asStateFlow()

    // --- Backtrack state ---
    private val _isBacktracking = MutableStateFlow(false)
    val isBacktracking: StateFlow<Boolean> = _isBacktracking.asStateFlow()

    private val _backtrackSourceId = MutableStateFlow<Long?>(null)
    val backtrackSourceId: StateFlow<Long?> = _backtrackSourceId.asStateFlow()

    private val _backtrackPoints = MutableStateFlow<List<TrackPoint>>(emptyList())
    val backtrackPoints: StateFlow<List<TrackPoint>> = _backtrackPoints.asStateFlow()

    private val _backtrackReversed = MutableStateFlow(false)
    val backtrackReversed: StateFlow<Boolean> = _backtrackReversed.asStateFlow()

    // --- Session history ---
    private val _sessions = MutableStateFlow<List<TrackSession>>(emptyList())
    val sessions: StateFlow<List<TrackSession>> = _sessions.asStateFlow()

    private var lastPoint: TrackPoint? = null

    init {
        // Load off the main thread; merge with anything recorded meanwhile.
        Thread({
            val loaded = synchronized(storeLock) { loadSessionsBlocking() }
            val inMemory = _sessions.value
            val inMemoryIds = inMemory.map { it.id }.toSet()
            _sessions.value = loaded + inMemory.filter { it.id !in inMemoryIds }
        }, "TrackStoreLoader").start()
    }

    private val storeLock = Any()

    /** Start a new recording session with a given name */
    fun startRecording(name: String) {
        _isRecording.value = true
        _currentSessionName.value = name
        _currentDistanceKm.value = 0.0
        _currentPoints.value = emptyList()
        _currentWaypoints.value = emptyList()
        lastPoint = null
    }

    /** Stop current recording and save to history */
    fun stopRecording() {
        if (!_isRecording.value) return

        val points = _currentPoints.value
        val waypoints = _currentWaypoints.value
        val distance = _currentDistanceKm.value
        val name = _currentSessionName.value.ifBlank { defaultSessionName() }

        val session = TrackSession(
            name = name,
            startTime = points.firstOrNull()?.timestamp ?: System.currentTimeMillis(),
            endTime = points.lastOrNull()?.timestamp ?: System.currentTimeMillis(),
            points = points,
            waypoints = waypoints,
            totalDistanceKm = distance
        )

        val updated = _sessions.value.toMutableList()
        updated.add(0, session)
        _sessions.value = updated

        saveSessions()

        _isRecording.value = false
        _currentSessionName.value = ""
        _currentDistanceKm.value = 0.0
        _currentPoints.value = emptyList()
        _currentWaypoints.value = emptyList()
        lastPoint = null
    }

    /** Append a GPS fix to the current recording session */
    fun appendPoint(latitude: Double, longitude: Double, altitude: Double,
                    speedKmh: Float, accuracy: Float, timestamp: Long, bearing: Float = 0f) {
        if (!_isRecording.value) return

        val point = TrackPoint(latitude, longitude, altitude, speedKmh, accuracy, timestamp, bearing)
        val points = _currentPoints.value.toMutableList()
        points.add(point)
        _currentPoints.value = points

        lastPoint?.let { prev ->
            val dist = GeoUtils.haversineM(
                prev.latitude, prev.longitude, latitude, longitude
            ) / 1000.0
            if (dist > 0.001) {
                _currentDistanceKm.value += dist
            }
        }
        lastPoint = point

        if (points.size > maxPoints) {
            stopRecording()
        }
    }

    /**
     * Mark the current GPS position as a named waypoint.
     * The waypoint is stored in currentWaypoints and as a flagged point
     * in currentPoints so the drawn path stays continuous.
     */
    fun markWaypoint(latitude: Double, longitude: Double, altitude: Double,
                     accuracy: Float, timestamp: Long, label: String = "") {
        if (!_isRecording.value) return

        val wp = TrackPoint(
            latitude = latitude,
            longitude = longitude,
            altitude = altitude,
            speedKmh = 0f,
            accuracy = accuracy,
            timestamp = timestamp,
            isWaypoint = true,
            waypointLabel = label.ifBlank { "WP${_currentWaypoints.value.size + 1}" }
        )
        val wps = _currentWaypoints.value.toMutableList()
        wps.add(wp)
        _currentWaypoints.value = wps
    }

    /**
     * Start backtrack mode for a given source session.
     * @param reversed If true, traverse the source path from end to start.
     */
    fun startBacktrack(sourceSessionId: Long, reversed: Boolean = false) {
        val source = _sessions.value.find { it.id == sourceSessionId } ?: return

        _isBacktracking.value = true
        _backtrackSourceId.value = sourceSessionId
        _backtrackReversed.value = reversed
        _backtrackPoints.value = emptyList()
    }

    /** Append current GPS position to the active backtrack trail */
    fun appendBacktrackPoint(latitude: Double, longitude: Double, altitude: Double,
                             speedKmh: Float, accuracy: Float, timestamp: Long) {
        if (!_isBacktracking.value) return

        val point = TrackPoint(latitude, longitude, altitude, speedKmh, accuracy, timestamp)
        val pts = _backtrackPoints.value.toMutableList()
        pts.add(point)
        _backtrackPoints.value = pts
    }

    /** Stop backtracking and save the trail as a new session linked to its source */
    fun stopBacktrack() {
        if (!_isBacktracking.value) return

        val pts = _backtrackPoints.value
        val sourceId = _backtrackSourceId.value
        val source = _sessions.value.find { it.id == sourceId }
        val sourceName = source?.name
            ?: localizedContext.getString(R.string.backtrack_source_fallback)

        var distKm = 0.0
        for (i in 1 until pts.size) {
            distKm += GeoUtils.haversineM(
                pts[i - 1].latitude, pts[i - 1].longitude,
                pts[i].latitude, pts[i].longitude
            ) / 1000.0
        }

        val session = TrackSession(
            name = localizedContext.getString(R.string.backtrack_name_format, sourceName),
            startTime = pts.firstOrNull()?.timestamp ?: System.currentTimeMillis(),
            endTime = pts.lastOrNull()?.timestamp ?: System.currentTimeMillis(),
            points = pts,
            waypoints = if (_backtrackReversed.value) source?.waypoints?.reversed() ?: emptyList()
                        else source?.waypoints ?: emptyList(),
            totalDistanceKm = distKm,
            backtrackSourceId = sourceId
        )

        val updated = _sessions.value.toMutableList()
        updated.add(0, session)
        _sessions.value = updated
        saveSessions()

        _isBacktracking.value = false
        _backtrackSourceId.value = null
        _backtrackPoints.value = emptyList()
        _backtrackReversed.value = false
    }

    /** Delete a session from history */
    fun deleteSession(sessionId: Long) {
        _sessions.value = _sessions.value.filter { it.id != sessionId }
        saveSessions()
    }

    /** Rename a session */
    fun renameSession(sessionId: Long, newName: String) {
        _sessions.value = _sessions.value.map { session ->
            if (session.id == sessionId) session.copy(name = newName) else session
        }
        saveSessions()
    }

    /** Get the source session for an active backtrack */
    fun getBacktrackSourceSession(): TrackSession? {
        val id = _backtrackSourceId.value ?: return null
        return _sessions.value.find { it.id == id }
    }

    // --- Persistence (JSON file, any characters safe in names) ---

    private fun saveSessions() {
        synchronized(storeLock) {
            try {
                val arr = JSONArray()
                _sessions.value.forEach { s ->
                    val o = JSONObject()
                    o.put("id", s.id)
                    o.put("name", s.name)
                    o.put("start", s.startTime)
                    o.put("end", s.endTime)
                    o.put("dist", s.totalDistanceKm)
                    o.put("src", s.backtrackSourceId ?: -1L)
                    val pts = JSONArray()
                    s.points.forEach { p ->
                        pts.put(JSONArray()
                            .put(p.latitude).put(p.longitude).put(p.altitude)
                            .put(p.speedKmh).put(p.accuracy).put(p.timestamp)
                            .put(p.bearing).put(if (p.isWaypoint) 1 else 0)
                            .put(p.waypointLabel))
                    }
                    o.put("pts", pts)
                    val wps = JSONArray()
                    s.waypoints.forEach { w ->
                        wps.put(JSONArray()
                            .put(w.latitude).put(w.longitude).put(w.altitude)
                            .put(w.accuracy).put(w.timestamp).put(w.waypointLabel))
                    }
                    o.put("wps", wps)
                    arr.put(o)
                }
                val tmp = File(tracksDir, "sessions.json.tmp")
                tmp.writeText(arr.toString())
                if (!tmp.renameTo(storeFile)) {
                    storeFile.delete()
                    tmp.renameTo(storeFile)
                }
            } catch (_: Exception) {
                // A failed write keeps the previous file; the in-memory list stays authoritative.
            }
        }
    }

    private fun loadSessionsBlocking(): List<TrackSession> {
        // v2 file store
        if (storeFile.exists()) {
            try {
                val arr = JSONArray(storeFile.readText())
                return (0 until arr.length()).mapNotNull { i ->
                    sessionFromJson(arr.getJSONObject(i))
                }
            } catch (_: Exception) {
                // Corrupt file falls through to legacy migration
            }
        }
        // Legacy SharedPreferences (≤ v1.10) — migrate once, keep prefs as backup
        val legacy = loadLegacySessions()
        if (legacy.isNotEmpty()) {
            val current = _sessions.value
            _sessions.value = legacy + current
            saveSessions()
            return legacy
        }
        return emptyList()
    }

    private fun sessionFromJson(o: JSONObject): TrackSession? {
        return try {
            val ptsArr = o.getJSONArray("pts")
            val points = (0 until ptsArr.length()).mapNotNull { i ->
                val a = ptsArr.getJSONArray(i)
                if (a.length() >= 7) TrackPoint(
                    a.getDouble(0), a.getDouble(1),
                    a.getDouble(2), a.getDouble(3).toFloat(),
                    a.getDouble(4).toFloat(), a.getLong(5),
                    a.getDouble(6).toFloat(),
                    a.optInt(7, 0) == 1,
                    a.optString(8, "")
                ) else null
            }
            val wpsArr = o.getJSONArray("wps")
            val waypoints = (0 until wpsArr.length()).mapNotNull { i ->
                val a = wpsArr.getJSONArray(i)
                if (a.length() >= 6) TrackPoint(
                    a.getDouble(0), a.getDouble(1), a.getDouble(2),
                    0f, a.getDouble(3).toFloat(), a.getLong(4),
                    0f, true, a.getString(5)
                ) else null
            }
            val src = o.optLong("src", -1L)
            TrackSession(
                id = o.getLong("id"),
                name = o.getString("name"),
                startTime = o.getLong("start"),
                endTime = o.getLong("end"),
                points = points,
                waypoints = waypoints,
                totalDistanceKm = o.getDouble("dist"),
                backtrackSourceId = if (src >= 0) src else null
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Parse the ≤1.10 SharedPreferences CSV format. Kept for migration only. */
    private fun loadLegacySessions(): List<TrackSession> {
        val count = legacyPrefs.getInt("session_count", 0)
        if (count == 0) return emptyList()

        val loaded = mutableListOf<TrackSession>()
        for (i in 0 until count) {
            val key = "session_$i"
            val meta = legacyPrefs.getString(key, null) ?: continue
            val parts = meta.split("|")
            if (parts.size < 5) continue

            val ptsStr = legacyPrefs.getString("${key}_pts", "")
            val points = if (!ptsStr.isNullOrBlank()) {
                ptsStr.split(";").mapNotNull { ptStr ->
                    val vals = ptStr.split(",")
                    if (vals.size >= 7) {
                        val isWp = vals.size >= 8 && vals[7] == "1"
                        val label = if (vals.size >= 9) vals[8] else ""
                        TrackPoint(
                            vals[0].toDoubleOrNull() ?: return@mapNotNull null,
                            vals[1].toDoubleOrNull() ?: return@mapNotNull null,
                            vals[2].toDoubleOrNull() ?: 0.0,
                            vals[3].toFloatOrNull() ?: 0f,
                            vals[4].toFloatOrNull() ?: 0f,
                            vals[5].toLongOrNull() ?: 0L,
                            vals[6].toFloatOrNull() ?: 0f,
                            isWp, label
                        )
                    } else null
                }
            } else emptyList()

            val wpStr = legacyPrefs.getString("${key}_wp", "")
            val waypoints = if (!wpStr.isNullOrBlank()) {
                wpStr.split(";").mapNotNull { s ->
                    val vals = s.split(",")
                    if (vals.size >= 6) {
                        TrackPoint(
                            vals[0].toDoubleOrNull() ?: return@mapNotNull null,
                            vals[1].toDoubleOrNull() ?: return@mapNotNull null,
                            vals[2].toDoubleOrNull() ?: 0.0,
                            0f,
                            vals[3].toFloatOrNull() ?: 0f,
                            vals[4].toLongOrNull() ?: 0L,
                            0f, true, vals[5]
                        )
                    } else null
                }
            } else emptyList()

            val backtrackSourceId = if (parts.size >= 6) {
                val v = parts[5].toLongOrNull() ?: -1L
                if (v >= 0) v else null
            } else null

            loaded.add(TrackSession(
                id = parts[0].toLongOrNull() ?: System.currentTimeMillis(),
                name = parts[1],
                startTime = parts[2].toLongOrNull() ?: 0L,
                endTime = parts[3].toLongOrNull() ?: 0L,
                points = points,
                waypoints = waypoints,
                totalDistanceKm = parts[4].toDoubleOrNull() ?: 0.0,
                backtrackSourceId = backtrackSourceId
            ))
        }
        return loaded
    }

    private fun defaultSessionName(): String {
        val count = _sessions.value.size + 1
        return localizedContext.getString(R.string.recording_default_name, count)
    }

    /**
     * Find the nearest point on the source path to a given position.
     * Returns (point, distanceMeters, index) or null if source empty.
     */
    fun nearestPointOnSource(lat: Double, lng: Double): Triple<TrackPoint, Double, Int>? {
        val source = getBacktrackSourceSession() ?: return null
        val sourcePts = if (_backtrackReversed.value) source.points.reversed() else source.points
        if (sourcePts.isEmpty()) return null

        var bestIdx = 0
        var bestDist = Double.MAX_VALUE
        sourcePts.forEachIndexed { idx, pt ->
            val d = GeoUtils.haversineM(lat, lng, pt.latitude, pt.longitude)
            if (d < bestDist) { bestDist = d; bestIdx = idx }
        }
        return Triple(sourcePts[bestIdx], bestDist, bestIdx)
    }
}
