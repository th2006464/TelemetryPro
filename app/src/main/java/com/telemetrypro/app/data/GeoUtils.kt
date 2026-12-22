package com.telemetrypro.app.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared geographic math. Single source of truth for distance,
 * bearing, DMS formatting and 16-point compass indices.
 */
object GeoUtils {

    /** Great-circle distance in meters (haversine, R = 6371008.8 m). */
    fun haversineM(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371008.8
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLng / 2) * sin(dLng / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Initial bearing from (lat1,lng1) to (lat2,lng2), degrees [0,360). */
    fun bearingDeg(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLng = Math.toRadians(lng2 - lng1)
        val y = sin(dLng) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLng)
        return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
    }

    /** Index [0,15] into a 16-point compass rose (0 = N, clockwise). */
    fun directionIndex16(bearingDeg: Float): Int {
        val normalized = ((bearingDeg % 360f) + 360f) % 360f
        return ((normalized + 11.25f) / 22.5f).toInt() % 16
    }

    /** Index [0,7] into an 8-point compass (N, NE, E, SE, S, SW, W, NW). */
    fun directionIndex8(bearingDeg: Float): Int {
        val normalized = ((bearingDeg % 360f) + 360f) % 360f
        return ((normalized + 22.5f) / 45f).toInt() % 8
    }

    /** Decimal degrees to DMS string, e.g. 40°42'46"N. */
    fun decimalToDms(degrees: Double, isLatitude: Boolean): String {
        val abs = kotlin.math.abs(degrees)
        val d = abs.toInt()
        val mTotal = (abs - d) * 60
        val m = mTotal.toInt()
        val s = ((mTotal - m) * 60).toInt()
        val dir = when {
            isLatitude && degrees >= 0 -> "N"
            isLatitude -> "S"
            degrees >= 0 -> "E"
            else -> "W"
        }
        return "${d}°${m}'${s}\"$dir"
    }

    /** Compact bearing label like "038°" for data readouts. */
    fun bearingLabel(bearingDeg: Float): String =
        "%03d°".format(((bearingDeg % 360f) + 360f) % 360f)
}
