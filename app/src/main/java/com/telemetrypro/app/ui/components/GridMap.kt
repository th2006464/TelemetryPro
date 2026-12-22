package com.telemetrypro.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.data.TrackPoint
import com.telemetrypro.app.ui.theme.AppBackground
import com.telemetrypro.app.ui.theme.AppHairline
import com.telemetrypro.app.ui.theme.ErrorRed
import com.telemetrypro.app.ui.theme.MapBacktrack
import com.telemetrypro.app.ui.theme.MapTrack
import com.telemetrypro.app.ui.theme.MarkerOrange
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.min

/**
 * Local navigation grid for track recording & backtracking.
 * Pure-black field, no base map: recorded path (amber), source
 * reference (dashed), backtrack trail (green), waypoint diamonds
 * (orange), current position with off-path warning ring.
 * Pinch to zoom, drag to pan.
 */
@Composable
fun GridMap(
    recordedPoints: List<TrackPoint> = emptyList(),
    waypoints: List<TrackPoint> = emptyList(),
    backtrackPoints: List<TrackPoint> = emptyList(),
    sourcePath: List<TrackPoint> = emptyList(),
    currentPosition: TrackPoint? = null,
    offPath: Boolean = false,
    modifier: Modifier = Modifier,
    mapHeight: Int = 300
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(mapHeight.dp)
            .background(AppBackground, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    zoom = (zoom * gestureZoom).coerceIn(0.3f, 8f)
                    panX += pan.x
                    panY += pan.y
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
            val cw = size.width
            val ch = size.height
            val cx = cw / 2f
            val cy = ch / 2f

            // ===== Grid =====
            val gridSpacing = 40f * zoom
            val gridColor = Color(0xFF181A1E)
            val gridColorMajor = Color(0xFF22252A)

            var xStart = (panX % gridSpacing)
            if (xStart < 0) xStart += gridSpacing
            var gx = xStart
            while (gx < cw) {
                drawLine(
                    color = if ((gx / gridSpacing).toInt() % 5 == 0) gridColorMajor else gridColor,
                    start = Offset(gx, 0f), end = Offset(gx, ch), strokeWidth = 1f
                )
                gx += gridSpacing
            }
            var yStart = (panY % gridSpacing)
            if (yStart < 0) yStart += gridSpacing
            var gy = yStart
            while (gy < ch) {
                drawLine(
                    color = if ((gy / gridSpacing).toInt() % 5 == 0) gridColorMajor else gridColor,
                    start = Offset(0f, gy), end = Offset(cw, gy), strokeWidth = 1f
                )
                gy += gridSpacing
            }

            // ===== Projection =====
            val allPts = recordedPoints + waypoints + backtrackPoints + sourcePath +
                    listOfNotNull(currentPosition)

            if (allPts.isEmpty()) return@Canvas

            var minLat = Double.MAX_VALUE; var maxLat = -Double.MAX_VALUE
            var minLng = Double.MAX_VALUE; var maxLng = -Double.MAX_VALUE
            allPts.forEach {
                if (it.latitude < minLat) minLat = it.latitude
                if (it.latitude > maxLat) maxLat = it.latitude
                if (it.longitude < minLng) minLng = it.longitude
                if (it.longitude > maxLng) maxLng = it.longitude
            }

            val latRange = (maxLat - minLat).coerceAtLeast(0.0001)
            val lngRange = (maxLng - minLng).coerceAtLeast(0.0001)
            val latCenter = (minLat + maxLat) / 2.0
            val lngCenter = (minLng + maxLng) / 2.0
            val latRad = Math.toRadians(latCenter)

            val pad = 34f
            val availW = cw - pad * 2
            val availH = ch - pad * 2
            val metersPerDegLat = 111320.0
            val metersPerDegLng = 111320.0 * cos(latRad)
            val rangeMetersW = lngRange * metersPerDegLng
            val rangeMetersH = latRange * metersPerDegLat
            val baseScale = min(
                (availW / rangeMetersW).toFloat().coerceAtLeast(0.0001f),
                (availH / rangeMetersH).toFloat().coerceAtLeast(0.0001f)
            )
            val scale = baseScale * zoom

            fun project(lat: Double, lng: Double): Offset {
                val dLatM = (lat - latCenter) * metersPerDegLat
                val dLngM = (lng - lngCenter) * metersPerDegLng
                return Offset(
                    cx + (dLngM * scale).toFloat() + panX,
                    cy - (dLatM * scale).toFloat() + panY
                )
            }

            // ===== Source reference path (dashed) =====
            if (sourcePath.size >= 2) {
                val srcPath = Path().apply {
                    val p0 = project(sourcePath[0].latitude, sourcePath[0].longitude)
                    moveTo(p0.x, p0.y)
                    for (i in 1 until sourcePath.size) {
                        val p = project(sourcePath[i].latitude, sourcePath[i].longitude)
                        lineTo(p.x, p.y)
                    }
                }
                drawPath(
                    srcPath, MapTrack.copy(alpha = 0.35f),
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f)))
                )
            }

            // ===== Recorded path =====
            if (recordedPoints.size >= 2) {
                val recPath = Path().apply {
                    val p0 = project(recordedPoints[0].latitude, recordedPoints[0].longitude)
                    moveTo(p0.x, p0.y)
                    for (i in 1 until recordedPoints.size) {
                        val p = project(recordedPoints[i].latitude, recordedPoints[i].longitude)
                        lineTo(p.x, p.y)
                    }
                }
                drawPath(recPath, MapTrack, style = Stroke(width = 3f))
                val sp = project(recordedPoints[0].latitude, recordedPoints[0].longitude)
                drawCircle(MapTrack.copy(alpha = 0.3f), 9f, sp)
                drawCircle(MapTrack, 4f, sp)
            }

            // ===== Backtrack trail =====
            if (backtrackPoints.size >= 2) {
                val btPath = Path().apply {
                    val p0 = project(backtrackPoints[0].latitude, backtrackPoints[0].longitude)
                    moveTo(p0.x, p0.y)
                    for (i in 1 until backtrackPoints.size) {
                        val p = project(backtrackPoints[i].latitude, backtrackPoints[i].longitude)
                        lineTo(p.x, p.y)
                    }
                }
                drawPath(btPath, MapBacktrack, style = Stroke(width = 3f))
            }

            // ===== Waypoint diamonds =====
            waypoints.forEach { wp ->
                val p = project(wp.latitude, wp.longitude)
                val d = 7f
                val diamond = Path().apply {
                    moveTo(p.x, p.y - d)
                    lineTo(p.x + d, p.y)
                    lineTo(p.x, p.y + d)
                    lineTo(p.x - d, p.y)
                    close()
                }
                drawPath(diamond, MarkerOrange.copy(alpha = 0.3f), style = Stroke(width = 6f))
                drawPath(diamond, MarkerOrange)
            }

            // ===== Current position =====
            currentPosition?.let { pos ->
                val p = project(pos.latitude, pos.longitude)
                drawCircle(TextPrimary.copy(alpha = 0.12f), 13f, p)
                drawCircle(TextPrimary.copy(alpha = 0.25f), 8f, p)
                drawCircle(TextPrimary, 5f, p)
                if (offPath) {
                    drawCircle(ErrorRed.copy(alpha = 0.55f), 17f, p, style = Stroke(width = 2f))
                }
            }

            // ===== North indicator =====
            val nX = cw - 24f
            val nY = 26f
            drawPath(Path().apply {
                moveTo(nX, nY - 9f)
                lineTo(nX - 5f, nY + 2f)
                lineTo(nX + 5f, nY + 2f)
                close()
            }, MarkerOrange)
            drawContext.canvas.nativeCanvas.drawText(
                "N", nX, nY + 15f,
                android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(255, 255, 144, 82)
                    textSize = 12f
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                }
            )

            // ===== Scale bar =====
            val mPerPx = (rangeMetersW / (availW / zoom)).coerceAtLeast(0.01)
            val scaleBarMeters = computeNiceScaleMeters(mPerPx)
            val scaleBarPx = (scaleBarMeters / mPerPx).toFloat().coerceAtMost(availW * 0.3f)
            val sbY = ch - 20f
            val sbX = 20f
            val barColor = TextSecondary
            drawLine(barColor, Offset(sbX, sbY), Offset(sbX + scaleBarPx, sbY), strokeWidth = 2f)
            drawLine(barColor, Offset(sbX, sbY - 4f), Offset(sbX, sbY + 4f), strokeWidth = 2f)
            drawLine(barColor, Offset(sbX + scaleBarPx, sbY - 4f), Offset(sbX + scaleBarPx, sbY + 4f), strokeWidth = 2f)
            val scaleLabel = if (scaleBarMeters >= 1000) "${scaleBarMeters / 1000} km" else "$scaleBarMeters m"
            drawContext.canvas.nativeCanvas.drawText(
                scaleLabel, sbX, sbY - 7f,
                android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(220, 162, 164, 170)
                    textSize = 10f
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.LEFT
                }
            )
        }
    }
}

/** A "nice" scale bar length (10, 20, 50, 100 … 5 km). */
private fun computeNiceScaleMeters(metersPerPixel: Double): Int {
    val targetMeters = 80.0 * metersPerPixel
    val candidates = intArrayOf(5, 10, 20, 50, 100, 200, 500, 1000, 2000, 5000)
    for (c in candidates) {
        if (c >= targetMeters) return c
    }
    return 10000
}
