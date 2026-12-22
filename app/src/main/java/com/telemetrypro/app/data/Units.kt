package com.telemetrypro.app.data

/**
 * Measurement unit preferences — persisted and applied globally.
 * Internal values are always SI-adjacent (km/h, metres, km);
 * conversion happens only at display time.
 */
object Units {

    enum class Speed(val key: Int) { KMH(0), MPH(1), KNOTS(2) }

    enum class Altitude(val key: Int) { METRES(0), FEET(1) }

    enum class Distance(val key: Int) { KILOMETRES(0), MILES(1) }

    fun speedFromKey(key: Int): Speed = Speed.values().firstOrNull { it.key == key } ?: Speed.KMH
    fun altitudeFromKey(key: Int): Altitude = Altitude.values().firstOrNull { it.key == key } ?: Altitude.METRES
    fun distanceFromKey(key: Int): Distance = Distance.values().firstOrNull { it.key == key } ?: Distance.KILOMETRES

    // --- Conversions from base units ---
    fun speed(valueKmh: Float, unit: Speed): Float = when (unit) {
        Speed.KMH -> valueKmh
        Speed.MPH -> valueKmh * 0.621371f
        Speed.KNOTS -> valueKmh * 0.539957f
    }

    fun altitude(valueMetres: Double, unit: Altitude): Double = when (unit) {
        Altitude.METRES -> valueMetres
        Altitude.FEET -> valueMetres * 3.28084
    }

    fun distance(valueKm: Double, unit: Distance): Double = when (unit) {
        Distance.KILOMETRES -> valueKm
        Distance.MILES -> valueKm * 0.621371
    }

    /** Vertical speed follows the altitude unit: m/s or ft/s. */
    fun vsiValue(valueMps: Float, altUnit: Altitude): Float = when (altUnit) {
        Altitude.METRES -> valueMps
        Altitude.FEET -> valueMps * 3.28084f
    }

    /** Choose a friendly distance string: metres under 1 km/kmi. */
    fun formatDistance(metres: Double, unit: Distance): String = when (unit) {
        Distance.KILOMETRES ->
            if (metres < 1000) "${"%.0f".format(metres)} m"
            else "${"%.0f".format(metres / 1000.0)} km"
        Distance.MILES -> {
            val miles = metres / 1609.344
            if (miles < 0.5) "${"%.0f".format(metres * 3.28084)} ft"
            else "${"%.0f".format(miles)} mi"
        }
    }
}
