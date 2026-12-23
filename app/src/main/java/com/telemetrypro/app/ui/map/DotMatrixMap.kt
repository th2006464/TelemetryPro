package com.telemetrypro.app.ui.map

import android.util.Log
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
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
import java.util.concurrent.atomic.AtomicBoolean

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

    // A label's layout depends only on its text: measure once, reuse on every frame
    val labelLayouts = remember { HashMap<String, TextLayoutResult>() }
    // Labels claim space in tier order; both lists are rebuilt on every frame
    val citiesByTier = remember { WorldMapCities.majorCities.sortedBy { it.tier } }
    val placedLabels = remember { ArrayList<Rect>(64) }
    // Degree tags wait here until the city names have claimed their space
    val graticuleRects = remember { ArrayList<Rect>(8) }
    val graticuleLayouts = remember { ArrayList<TextLayoutResult>(8) }

    // Flipped by the draw's catch block so a failure is logged once, not on every frame
    val drawFailureLogged = remember { AtomicBoolean(false) }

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

                fun labelLayout(text: String): TextLayoutResult = labelLayouts.getOrPut(text) {
                    textMeasurer.measure(text, labelStyle, constraints = Constraints())
                }

                val labelGap = 1.5.dp.toPx()

                // One label per spot: claims the space and returns true only when it was free.
                // Boxes are stored inflated, so two labels keep at least 2 * labelGap apart.
                fun claimLabel(left: Float, top: Float, tl: TextLayoutResult): Boolean {
                    val box = Rect(left, top, left + tl.size.width, top + tl.size.height).inflate(labelGap)
                    val free = placedLabels.none { it.overlaps(box) }
                    if (free) placedLabels.add(box)
                    return free
                }

                // ---- Land ----
                drawImage(
                    image = mapBitmap,
                    dstOffset = IntOffset(gridStartX.roundToInt(), gridStartY.roundToInt()),
                    dstSize = IntSize(mapW.roundToInt(), mapH.roundToInt())
                )

                // ---- Graticule: meridians every 30°, key parallels ----
                // The lines go down now; their degree tags are only collected here
                // and drawn after the cities, because the tags sit on the map's
                // top-left edge while city names roam with pan and zoom.
                graticuleRects.clear()
                graticuleLayouts.clear()
                if (scale >= 0.9f) {
                    val graticuleAlpha = (0.5f + (scale - 0.9f) * 0.25f).coerceAtMost(0.8f)
                    // Color.copy throws above 1f alpha; unclamped this hit 1.2f for scale > 1.3
                    val gColor = MapGraticule.copy(alpha = (graticuleAlpha + 0.4f).coerceAtMost(1f))
                    for (lng in -150..150 step 30) {
                        val x = gridStartX + WorldMapProjection.longitudeToGridX(lng.toDouble(), gridWidth) * cellW
                        if (x >= 0f && x <= canvasW) {
                            drawLine(gColor, Offset(x, gridStartY), Offset(x, gridStartY + mapH), 1f)
                            if (scale >= 1.4f) {
                                val tl = labelLayout(
                                    if (lng == 0) "0°" else "${if (lng > 0) "$lng°E" else "${-lng}°W"}"
                                )
                                val left = x + 3f
                                val top = gridStartY.coerceIn(0f, canvasH - 14f)
                                graticuleRects.add(
                                    Rect(left, top, left + tl.size.width, top + tl.size.height).inflate(labelGap)
                                )
                                graticuleLayouts.add(tl)
                            }
                        }
                    }
                    for (lat in listOf(60, 30, 0, -30)) {
                        val y = gridStartY + WorldMapProjection.mercatorY(lat.toDouble(), gridHeight) * cellH
                        if (y >= 0f && y <= canvasH) {
                            drawLine(gColor, Offset(gridStartX, y), Offset(gridStartX + mapW, y), 1f)
                            if (scale >= 1.4f) {
                                val tl = labelLayout(
                                    when (lat) {
                                        0 -> "0°"; 30 -> "30°N"; 60 -> "60°N"; else -> "${-lat}°S"
                                    }
                                )
                                val left = gridStartX.coerceIn(0f, canvasW - 30f)
                                val top = y + 2f
                                graticuleRects.add(
                                    Rect(left, top, left + tl.size.width, top + tl.size.height).inflate(labelGap)
                                )
                                graticuleLayouts.add(tl)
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

                // ---- Labels: the beacon keeps its space clear, then cities in tier order ----
                placedLabels.clear()
                if (isFixed && latitude != 0.0 && longitude != 0.0) {
                    // No label may sit on the beacon
                    val fix = latLngToCanvas(latitude, longitude)
                    val r = 16.dp.toPx()
                    placedLabels.add(Rect(fix.x - r, fix.y - r, fix.x + r, fix.y + r))
                }

                // ---- Cities (tiered) ----
                if (showCities) {
                    // Tier 3 is regional fill: it only earns a label once zoomed past the default view
                    val labelThreshold = when {
                        scale >= 6f -> 3
                        scale >= 1.7f -> 2
                        else -> 1
                    }
                    for (city in citiesByTier) {
                        val pos = latLngToCanvas(city.lat.toDouble(), city.lon.toDouble())
                        if (pos.x in -60f..(canvasW + 60f) && pos.y in -60f..(canvasH + 60f)) {
                            val (color, radius) = when (city.tier) {
                                1 -> MapCityTier1 to if (scale >= 1.5f) 3f else 2.2f
                                2 -> MapCityTier2 to 2f
                                else -> MapCityTier3 to 1.6f
                            }
                            drawCircle(color, radius, pos)
                            if (city.tier <= labelThreshold) {
                                val tl = labelLayout(city.displayName(isZh))
                                val left = pos.x + radius + 3f
                                val top = pos.y - tl.size.height / 2f
                                if (claimLabel(left, top, tl)) {
                                    drawText(tl, topLeft = Offset(left, top))
                                }
                            }
                        }
                    }
                }

                // Degree tags only where no city name already sits
                for (i in graticuleRects.indices) {
                    if (placedLabels.none { it.overlaps(graticuleRects[i]) }) {
                        drawText(
                            graticuleLayouts[i],
                            topLeft = Offset(graticuleRects[i].left + labelGap, graticuleRects[i].top + labelGap)
                        )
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
                    // Sized in dp: in raw px it was a ~2dp dot on dense screens.
                    val pulseR = (12.0 + 14.0 * pulse).dp.toPx()
                    drawCircle(Accent.copy(alpha = (0.38f * (1f - pulse)).coerceAtLeast(0.06f)), pulseR, pos)
                    drawCircle(Accent.copy(alpha = 0.22f), 15.dp.toPx(), pos)
                    drawCircle(Accent, 7.dp.toPx(), pos)
                    drawCircle(Color.White, 2.6.dp.toPx(), pos)

                    // Heading arrow when actually moving: an arrowhead whose apex points the
                    // way you go, starting at the disc's edge and riding on the halo.
                    // (The base sits behind the apex; anchoring it ahead of the apex — as the
                    // old 10f/18f geometry did — turned the arrow around to face the beacon.)
                    if (hasBearing) {
                        val rad = Math.toRadians(bearing.toDouble())
                        val reach = 24.dp.toPx()      // centre -> apex
                        val back = 9.dp.toPx()        // apex -> base
                        val halfWidth = 6.dp.toPx()
                        val forward = Offset(sin(rad).toFloat(), -cos(rad).toFloat())   // screen y grows downwards
                        val sideways = Offset(cos(rad).toFloat(), sin(rad).toFloat())
                        val tip = pos + forward * reach
                        val base = tip - forward * back
                        val arrow = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(base.x + sideways.x * halfWidth, base.y + sideways.y * halfWidth)
                            lineTo(base.x - sideways.x * halfWidth, base.y - sideways.y * halfWidth)
                            close()
                        }
                        drawPath(arrow, Accent.copy(alpha = 0.95f))
                    }
                }
            } catch (e: Exception) {
                // Defensive: never crash the map canvas — but leave a trace instead of
                // silently dropping every overlay, the beacon included.
                if (drawFailureLogged.compareAndSet(false, true)) {
                    Log.w("DotMatrixMap", "Map draw aborted, overlays missing", e)
                }
            }
        }
    }
}
