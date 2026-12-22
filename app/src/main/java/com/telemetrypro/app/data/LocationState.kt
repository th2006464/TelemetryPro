package com.telemetrypro.app.data

/**
 * GPS fix quality enum — the three core states.
 */
enum class GpsFixStatus(val label: String) {
    FIXED("3D FIX"),        // Valid lat/lng available
    SEARCHING("ACQUIRING"), // Satellites visible but no fix yet
    NO_SIGNAL("NO SIGNAL")  // No GNSS at all
}

/**
 * Flight mode detection result.
 */
enum class FlightMode(val label: String) {
    NONE(""),                    // Normal ground movement
    POSSIBLE_FLIGHT("FLIGHT?"),  // Speed > 200 km/h detected
    HIGH_ALTITUDE("HIGH ALT")    // Barometric cruise altitude
}

/**
 * UI state class consumed by all screens.
 */
data class LocationState(
    // GPS Fix
    val fixStatus: GpsFixStatus = GpsFixStatus.NO_SIGNAL,
    val flightMode: FlightMode = FlightMode.NONE,

    // Position
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float = 0f,   // meters
    val provider: String = "",  // "gps" / "network" / "fused"

    // Altitude
    val altitude: Double = 0.0, // metres above WGS84 ellipsoid

    // Speed & vertical speed
    val speed: Float = 0f,              // m/s
    val verticalSpeedMps: Float = 0f,   // m/s, + climb / − descend (smoothed)
    val bearing: Float = 0f,            // degrees, 0=N, clockwise

    // Time
    val timestamp: Long = 0L,

    // First fix time (ms) — time to first fix, 0 if not yet
    val ttffMillis: Long = 0L,

    // Satellites
    val totalSatellites: Int = 0,
    val usedSatellites: Int = 0,
    val satellites: List<SatelliteInfo> = emptyList(),
    val constellationStats: List<ConstellationStats> = emptyList(),

    // NMEA log buffer (last ~30 lines)
    val nmeaLogLines: List<String> = emptyList(),

    // Derived display values (computed in repository)
    val speedKmh: Float = 0f,
    val altitudeMeters: Double = 0.0,
    val latitudeDms: String = "",
    val longitudeDms: String = "",

    // Network mode
    val isOnlineMode: Boolean = false,
    val isNetworkAvailable: Boolean = false,

    // Recording / distance tracking
    val isRecording: Boolean = false,
    val recordingDistanceKm: Double = 0.0,
    val recordingPoints: List<TrackPoint> = emptyList()
)
