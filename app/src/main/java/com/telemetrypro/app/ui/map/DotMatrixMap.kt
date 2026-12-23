package com.telemetrypro.app.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telemetrypro.app.data.TrackPoint
import com.telemetrypro.app.ui.theme.Accent
import com.telemetrypro.app.ui.theme.AppBackground
import com.telemetrypro.app.ui.theme.InfoBlue
import com.telemetrypro.app.ui.theme.MapBacktrack
import com.telemetrypro.app.ui.theme.MapCityTier1
import com.telemetrypro.app.ui.theme.MapCityTier2
import com.telemetrypro.app.ui.theme.MapCityTier3
import com.telemetrypro.app.ui.theme.MapDot
import com.telemetrypro.app.ui.theme.MapGraticule
import com.telemetrypro.app.ui.theme.MapTrack
import com.telemetrypro.app.ui.theme.TextSecondary
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Offline dot-matrix world map. Mercator grid 720×360 (+85N…−60S),
 * entirely self-rendered — no tiles, no network.
 *
 * v1.11: graticule with labelled tropics, tiered city labels,
 * heading arrow at the fix, and an optional nearest-city tie-line.
 */
@Composable
fun DotMatrixMap(
    latitude: Double,
    longitude: Double,
    isFixed: Boolean,
    hasBearing: Boolean = false,
    bearing: Float = 0f,
    isZh: Boolean = true,
    showCities: Boolean = true,
    nearestCity: WorldMapCities.City? = null,
    trackPoints: List<TrackPoint> = emptyList(),
    modifier: Modifier = Modifier
) {
    val gridWidth = WorldMapGrid.GRID_W
    val gridHeight = WorldMapGrid.GRID_H
    val worldAspect = gridWidth.toFloat() / gridHeight.toFloat()

    var scale by remember { mutableFloatStateOf(4.0f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var initialized by remember { mutableStateOf(false) }
    var centeredOnFix by remember { mutableStateOf(false) }

    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 10.sp, color = TextSecondary)

    // Breathing beacon phase — drives the position-marker halo.
    val pulse by rememberInfiniteTransition(label = "fixPulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "fixPulseAnim"
    )

    // Pre-rendered land dots — one bitmap, one GPU call per frame.
    val mapBitmap = remember(gridWidth, gridHeight) {
        val supersample = 3 // px per grid cell in the bitmap
        val bmp = ImageBitmap(gridWidth * supersample, gridHeight * supersample)
        val canvas = GraphicsCanvas(bmp)
        val paint = Paint().apply { color = MapDot; isAntiAlias = true }
        for (y in 0 until gridHeight) {
            for (x in 0 until gridWidth) {
                if (WorldMapGrid.isLand(x, y)) {
                    canvas.drawCircle(
                        Offset(
                            x * supersample + supersample / 2f,
                            y * supersample + supersample / 2f
                        ),
                        supersample * 0.42f,
                        paint
                    )
                }
            }
        }
        bmp
    }

    Box(
        modifier = modifier
            .background(AppBackground, RoundedCornerShape(16.dp))
            .clipToBounds()
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (oldScale * zoom).coerceIn(0.6f, 24f)
                        val actualZoom = newScale / oldScale

                        val cw = size.width.toFloat()
                        val ch = size.height.toFloat()
                        val canvasAspect = cw / ch

                        fun mapDims(s: Float): Triple<Float, Float, Float> {
                            val (mw, mh) = if (canvasAspect > worldAspect) {
                                val h = ch * s; h * worldAspect to h
                            } else {
                                val w = cw * s; w to w / worldAspect
                            }
                            return Triple((cw - mw) / 2f, (ch - mh) / 2f, mw)
                        }
                        val (oldLeft, oldTop, _) = mapDims(oldScale)
                        val (newLeft, newTop, _) = mapDims(newScale)

                        if (actualZoom != 1f) {
                            offsetX = centroid.x - newLeft - actualZoom * (centroid.x - oldLeft - offsetX)
                            offsetY = centroid.y - newTop - actualZoom * (centroid.y - oldTop - offsetY)
                        }
                        offsetX += pan.x
                        offsetY += pan.y
                        scale = newScale
                    }
                }
        ) {
            val canvasW = size.width
            val canvasH = size.height
            if (canvasW <= 0f || canvasH <= 0f) return@Canvas

            try {
                val canvasAspect = canvasW / canvasH
                val mapW: Float
                val mapH: Float
                if (canvasAspect > worldAspect) {
                    mapH = canvasH * scale; mapW = mapH * worldAspect
                } else {
                    mapW = canvasW * scale; mapH = mapW / worldAspect
                }
                val mapLeft = (canvasW - mapW) / 2f
                val mapTop = (canvasH - mapH) / 2f
                val cellW = mapW / gridWidth
                val cellH = mapH / gridHeight

                // Center on the fix once; afterwards the user owns the viewport.
                if (!initialized || (isFixed && !centeredOnFix && latitude != 0.0 && longitude != 0.0)) {
                    val cLat = if (isFixed && latitude != 0.0 && longitude != 0.0) latitude else 35.0
                    val cLng = if (isFixed && latitude != 0.0 && longitude != 0.0) longitude else 105.0
                    val cGx = WorldMapProjection.longitudeToGridX(cLng, gridWidth)
                    val cGy = WorldMapProjection.mercatorY(cLat, gridHeight)
                    offsetX = canvasW / 2f - mapLeft - cGx * cellW
                    offsetY = canvasH / 2f - mapTop - cGy * cellH
                    initialized = true
                    if (isFixed) centeredOnFix = true
                }

                val gridStartX = mapLeft + offsetX
                val gridStartY = mapTop + offsetY

                fun latLngToCanvas(lat: Double, lng: Double): Offset {
                    val gx = WorldMapProjection.longitudeToGridX(lng, gridWidth)
                    val gy = WorldMapProjection.mercatorY(lat, gridHeight)
                    return Offset(gridStartX + gx * cellW, gridStartY + gy * cellH)
                }

                // ---- Land ----
                drawImage(
                    image = mapBitmap,
                    dstOffset = IntOffset(gridStartX.roundToInt(), gridStartY.roundToInt()),
                    dstSize = IntSize(mapW.roundToInt(), mapH.roundToInt())
                )

                // ---- Graticule: meridians every 30°, key parallels ----
                if (scale >= 0.9f) {
                    val graticuleAlpha = (0.5f + (scale - 0.9f) * 0.25f).coerceAtMost(0.8f)
                    val gColor = MapGraticule.copy(alpha = graticuleAlpha + 0.4f)
                    for (lng in -150..150 step 30) {
                        val x = gridStartX + WorldMapProjection.longitudeToGridX(lng.toDouble(), gridWidth) * cellW
                        if (x >= 0f && x <= canvasW) {
                            drawLine(gColor, Offset(x, gridStartY), Offset(x, gridStartY + mapH), 1f)
                            if (scale >= 1.4f) {
                                val label = if (lng == 0) "0°" else "${if (lng > 0) "$lng°E" else "${-lng}°W"}"
                                val tl = textMeasurer.measure(label, labelStyle)
                                drawText(tl, topLeft = Offset(x + 3f, gridStartY.coerceIn(0f, canvasH - 14f)))
                            }
                        }
                    }
                    for (lat in listOf(60, 30, 0, -30)) {
                        val y = gridStartY + WorldMapProjection.mercatorY(lat.toDouble(), gridHeight) * cellH
                        if (y >= 0f && y <= canvasH) {
                            drawLine(gColor, Offset(gridStartX, y), Offset(gridStartX + mapW, y), 1f)
                            if (scale >= 1.4f) {
                                val label = when (lat) {
                                    0 -> "0°"; 30 -> "30°N"; 60 -> "60°N"; else -> "${-lat}°S"
                                }
                                val tl = textMeasurer.measure(label, labelStyle)
                                drawText(tl, topLeft = Offset(gridStartX.coerceIn(0f, canvasW - 30f), y + 2f))
                            }
                        }
                    }
                }

                // ---- Recorded track ----
                if (trackPoints.size >= 2) {
                    val trackPath = Path().apply {
                        val p0 = latLngToCanvas(trackPoints[0].latitude, trackPoints[0].longitude)
                        moveTo(p0.x, p0.y)
                        for (i in 1 until trackPoints.size) {
                            val p = latLngToCanvas(trackPoints[i].latitude, trackPoints[i].longitude)
                            lineTo(p.x, p.y)
                        }
                    }
                    drawPath(trackPath, MapTrack.copy(alpha = 0.85f), style = Stroke(width = 2.5f))
                }

                // ---- Cities (tiered) ----
                if (showCities) {
                    val labelThreshold = when {
                        scale >= 4f -> 3   // every city
                        scale >= 1.7f -> 2
                        else -> 1
                    }
                    for (city in WorldMapCities.majorCities) {
                        val pos = latLngToCanvas(city.lat.toDouble(), city.lon.toDouble())
                        if (pos.x in -60f..(canvasW + 60f) && pos.y in -60f..(canvasH + 60f)) {
                            val (color, radius) = when (city.tier) {
                                1 -> MapCityTier1 to if (scale >= 1.5f) 3f else 2.2f
                                2 -> MapCityTier2 to 2f
                                else -> MapCityTier3 to 1.6f
                            }
                            drawCircle(color, radius, pos)
                            if (city.tier <= labelThreshold) {
                                val tl = textMeasurer.measure(city.displayName(isZh), labelStyle)
                                drawText(
                                    tl,
                                    topLeft = Offset(pos.x + radius + 3f, pos.y - tl.size.height / 2f)
                                )
                            }
                        }
                    }
                }

                // ---- Nearest-city tie-line (the "where am I" thread) ----
                if (nearestCity != null && isFixed && latitude != 0.0) {
                    val from = latLngToCanvas(latitude, longitude)
                    val to = latLngToCanvas(nearestCity.lat.toDouble(), nearestCity.lon.toDouble())
                    drawLine(
                        InfoBlue.copy(alpha = 0.55f), from, to,
                        strokeWidth = 1.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                    )
                    drawCircle(InfoBlue, 5f, to, style = Stroke(1.5f))
                }

                // ---- Position marker: pulsing amber beacon with hot white core ----
                if (isFixed && latitude != 0.0 && longitude != 0.0) {
                    val pos = latLngToCanvas(latitude, longitude)

                    // Breathing beacon — the one thing your eye lands on.
                    val pulseR = 12f + 14f * pulse
                    drawCircle(Accent.copy(alpha = (0.38f * (1f - pulse)).coerceAtLeast(0.06f)), pulseR, pos)
                    drawCircle(Accent.copy(alpha = 0.22f), 15f, pos)
                    drawCircle(Accent, 7f, pos)
                    drawCircle(Color.White, 2.6f, pos)

                    // Heading arrow when actually moving
                    if (hasBearing) {
                        val rad = Math.toRadians(bearing.toDouble())
                        val tip = Offset(pos.x + 18f * sin(rad).toFloat(), pos.y - 18f * cos(rad).toFloat())
                        val a1 = rad + Math.PI * 0.82
                        val a2 = rad - Math.PI * 0.82
                        val arrow = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(tip.x - 10f * sin(a1).toFloat(), tip.y + 10f * cos(a1).toFloat())
                            lineTo(tip.x - 10f * sin(a2).toFloat(), tip.y + 10f * cos(a2).toFloat())
                            close()
                        }
                        drawPath(arrow, Accent.copy(alpha = 0.95f))
                    }
                }
            } catch (_: Exception) {
                // Defensive: never crash the map canvas
            }
        }
    }
}
