package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.data.model.AlertSeverity
import com.example.data.model.CheckpointAlert
import com.example.data.model.LatLngPoint
import com.example.data.model.RoadCorridor
import com.example.data.model.RoutePreset
import com.example.data.model.TrafficLevel
import kotlin.math.hypot

@Composable
fun TacticalVectorMap(
    preset: RoutePreset,
    useDetourRoute: Boolean,
    vehiclePosition: LatLngPoint,
    roadCorridors: List<RoadCorridor>,
    isUsingCachedTraffic: Boolean,
    checkpoints: List<CheckpointAlert>,
    selectedCheckpoint: CheckpointAlert?,
    showTrafficLayer: Boolean,
    isDarkTheme: Boolean,
    onCheckpointTapped: (CheckpointAlert?) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    var zoom by remember(preset.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(preset.id) { mutableStateOf(Offset.Zero) }

    val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 16f,
        targetValue = 44f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    // Compute geographic bounds around the active preset's routes + regional road corridors
    val allRoutePoints = remember(preset, roadCorridors) {
        val corridorPts = roadCorridors.flatMap { it.points }
        preset.primaryRoute.waypoints + preset.detourRoute.waypoints + corridorPts
    }
    val bounds = remember(allRoutePoints) {
        val rawMinLat = allRoutePoints.minOfOrNull { it.lat } ?: 13.71
        val rawMaxLat = allRoutePoints.maxOfOrNull { it.lat } ?: 13.82
        val rawMinLng = allRoutePoints.minOfOrNull { it.lng } ?: 100.51
        val rawMaxLng = allRoutePoints.maxOfOrNull { it.lng } ?: 100.65
        val latPad = ((rawMaxLat - rawMinLat) * 0.22).coerceAtLeast(0.025)
        val lngPad = ((rawMaxLng - rawMinLng) * 0.22).coerceAtLeast(0.025)
        GeoBounds(
            minLat = rawMinLat - latPad,
            maxLat = rawMaxLat + latPad,
            minLng = rawMinLng - lngPad,
            maxLng = rawMaxLng + lngPad
        )
    }

    val mapBgColor = if (isDarkTheme) Color(0xFF091124) else Color(0xFFEAF1F8)
    val gridColor = if (isDarkTheme) Color(0xFF162444) else Color(0xFFD2DFEE)
    val baseRoadColor = if (isDarkTheme) Color(0xFF23355B) else Color(0xFFBAC8DC)
    val riverColor = if (isDarkTheme) Color(0xFF0E294B) else Color(0xFFBBDDF8)
    val labelTextColor = if (isDarkTheme) Color(0xFF9FB4D6) else Color(0xFF334155)
    val emeraldRoute = if (isDarkTheme) Color(0xFF00E5A0) else Color(0xFF059669)
    val amberRoute = if (isDarkTheme) Color(0xFFFFB020) else Color(0xFFD97706)
    val crimsonAlert = if (isDarkTheme) Color(0xFFFF4D5E) else Color(0xFFDC2626)
    val cyanVehicle = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)

    // Pre-measure Thai road labels once outside Canvas.onDraw to prevent 60fps layout stalls
    val measuredCorridorLabels = remember(roadCorridors, isDarkTheme) {
        val style = TextStyle(
            color = labelTextColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
        roadCorridors.associate { corridor ->
            val label = "${corridor.nameTh} (${corridor.avgSpeedKmh} กม./ชม.)"
            corridor.id to textMeasurer.measure(text = label, style = style)
        }
    }

    var lastCanvasSize by remember { mutableStateOf(Offset(1f, 1f)) }

    fun project(point: LatLngPoint, width: Float, height: Float): Offset {
        val normX = ((point.lng - bounds.minLng) / (bounds.maxLng - bounds.minLng)).toFloat()
        val normY = (1.0 - (point.lat - bounds.minLat) / (bounds.maxLat - bounds.minLat)).toFloat()
        val baseX = normX * width
        val baseY = normY * height
        val cx = width / 2f
        val cy = height / 2f
        return Offset(
            x = cx + (baseX - cx) * zoom + panOffset.x,
            y = cy + (baseY - cy) * zoom + panOffset.y
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(mapBgColor)
            .pointerInput(preset.id) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    zoom = (zoom * gestureZoom).coerceIn(0.75f, 3.2f)
                    panOffset += pan
                }
            }
            .pointerInput(preset.id, checkpoints, zoom, panOffset) {
                detectTapGestures { tapOffset ->
                    val w = lastCanvasSize.x
                    val h = lastCanvasSize.y
                    val hit = checkpoints.firstOrNull { cp ->
                        val p = project(LatLngPoint(cp.lat, cp.lng), w, h)
                        hypot(p.x - tapOffset.x, p.y - tapOffset.y) <= 52f
                    }
                    onCheckpointTapped(hit)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            lastCanvasSize = Offset(size.width, size.height)

            // 1. Topographic / Cartographic grid
            val step = 64f * zoom.coerceAtMost(1.8f)
            var gx = (panOffset.x % step)
            while (gx < size.width) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                gx += step
            }
            var gy = (panOffset.y % step)
            while (gy < size.height) {
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                gy += step
            }

            // 2. Stylized river / valley contour ribbon for local Thai spatial context
            val riverPath = Path().apply {
                moveTo(size.width * 0.12f + panOffset.x * 0.4f, 0f)
                cubicTo(
                    size.width * 0.22f + panOffset.x * 0.4f, size.height * 0.35f,
                    size.width * 0.05f + panOffset.x * 0.4f, size.height * 0.65f,
                    size.width * 0.18f + panOffset.x * 0.4f, size.height
                )
            }
            drawPath(
                path = riverPath,
                color = riverColor,
                style = Stroke(width = 30f * zoom.coerceAtMost(1.6f), cap = StrokeCap.Round)
            )

            // 3. Regional Vector Road Corridors & Live/Cached Traffic Heat Layer
            val cachedTrafficDash = if (isUsingCachedTraffic) {
                PathEffect.dashPathEffect(floatArrayOf(20f, 10f), 0f)
            } else {
                null
            }
            roadCorridors.forEach { corridor ->
                val projected = corridor.points.map { project(it, size.width, size.height) }
                if (projected.size >= 2) {
                    val path = buildSmoothPath(projected)
                    // Base asphalt road casing
                    drawPath(
                        path = path,
                        color = baseRoadColor,
                        style = Stroke(
                            width = 14f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    if (showTrafficLayer) {
                        val trafficColor = when (corridor.trafficLevel) {
                            TrafficLevel.CLEAR -> emeraldRoute.copy(alpha = if (isUsingCachedTraffic) 0.42f else 0.55f)
                            TrafficLevel.MODERATE -> amberRoute.copy(alpha = if (isUsingCachedTraffic) 0.58f else 0.72f)
                            TrafficLevel.HEAVY -> crimsonAlert.copy(alpha = if (isUsingCachedTraffic) 0.64f else 0.80f)
                        }
                        drawPath(
                            path = path,
                            color = trafficColor,
                            style = Stroke(
                                width = 6f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = cachedTrafficDash
                            )
                        )
                    }
                    val mid = projected[projected.size / 2]
                    val measured = measuredCorridorLabels[corridor.id]
                    if (measured != null && mid.x in 24f..(size.width - 140f) && mid.y in 90f..(size.height - 130f)) {
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(mid.x - measured.size.width / 2f, mid.y - 24f)
                        )
                    }
                }
            }

            // 4. Primary Route vs Recommended Detour Route
            val primaryPts = preset.primaryRoute.waypoints.map { project(it, size.width, size.height) }
            val detourPts = preset.detourRoute.waypoints.map { project(it, size.width, size.height) }

            val primaryPath = buildSmoothPath(primaryPts)
            val detourPath = buildSmoothPath(detourPts)

            if (useDetourRoute) {
                drawPath(
                    path = primaryPath,
                    color = amberRoute.copy(alpha = 0.55f),
                    style = Stroke(
                        width = 8f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                    )
                )
                drawPath(
                    path = detourPath,
                    color = emeraldRoute.copy(alpha = 0.25f),
                    style = Stroke(width = 24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = detourPath,
                    color = emeraldRoute,
                    style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawPath(
                    path = detourPath,
                    color = emeraldRoute.copy(alpha = 0.45f),
                    style = Stroke(
                        width = 7f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                    )
                )
                drawPath(
                    path = primaryPath,
                    color = amberRoute.copy(alpha = 0.25f),
                    style = Stroke(width = 24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = primaryPath,
                    color = amberRoute,
                    style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 5. Origin & Destination pins
            val originPt = project(preset.detourRoute.waypoints.first(), size.width, size.height)
            val destPt = project(preset.detourRoute.waypoints.last(), size.width, size.height)
            drawEndpointPin(originPt, cyanVehicle, Color.White)
            drawEndpointPin(destPt, emeraldRoute, Color.White)

            // 6. Police Checkpoints & Traffic Alerts with animated radar rings
            checkpoints.forEach { cp ->
                val p = project(LatLngPoint(cp.lat, cp.lng), size.width, size.height)
                if (p.x in -60f..(size.width + 60f) && p.y in -60f..(size.height + 60f)) {
                    val pinColor = when (cp.severityEnum()) {
                        AlertSeverity.HIGH -> crimsonAlert
                        AlertSeverity.MEDIUM -> amberRoute
                        AlertSeverity.LOW -> cyanVehicle
                    }
                    val isSelected = selectedCheckpoint?.id == cp.id

                    drawCircle(
                        color = pinColor.copy(alpha = pulseAlpha),
                        radius = if (isSelected) pulseRadius * 1.35f else pulseRadius,
                        center = p
                    )
                    drawCircle(
                        color = Color.White,
                        radius = if (isSelected) 20f else 15f,
                        center = p
                    )
                    drawCircle(
                        color = pinColor,
                        radius = if (isSelected) 16f else 11.5f,
                        center = p
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.5f,
                        center = p
                    )
                }
            }

            // 7. Live Vehicle Navigation Marker
            val vPt = project(vehiclePosition, size.width, size.height)
            drawCircle(
                color = cyanVehicle.copy(alpha = 0.24f),
                radius = 32f,
                center = vPt
            )
            drawCircle(
                color = Color.White,
                radius = 15f,
                center = vPt
            )
            drawCircle(
                color = cyanVehicle,
                radius = 11f,
                center = vPt
            )
        }
    }
}

private data class GeoBounds(
    val minLat: Double,
    val maxLat: Double,
    val minLng: Double,
    val maxLng: Double
)

private fun buildSmoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        path.lineTo(points[i].x, points[i].y)
    }
    return path
}

private fun DrawScope.drawEndpointPin(center: Offset, fill: Color, stroke: Color) {
    drawCircle(color = fill.copy(alpha = 0.25f), radius = 22f, center = center)
    drawCircle(color = stroke, radius = 12f, center = center)
    drawCircle(color = fill, radius = 8f, center = center)
}
