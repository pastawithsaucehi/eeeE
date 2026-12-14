package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LatencyMetrics
import com.example.data.model.StylusTelemetrySample
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import com.example.ui.viewmodel.HoverPoint
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Smooth Real-Time Android Canvas Telemetry Plotter:
 * Plots live S-Pen Pressure Sensitivity (0-4096), Hover Coordinates (X, Y, Z),
 * and Touch Latency (ms vs frame budget) using cubic Bezier spline interpolation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RealTimeTelemetryVisualizationCard(
    currentSample: StylusTelemetrySample,
    waveformBuffer: List<StylusTelemetrySample>,
    hoverTrail: List<HoverPoint>,
    latencyMetrics: LatencyMetrics,
    modifier: Modifier = Modifier,
    title: String = "Real-Time S-Pen Telemetry Plot",
    compactMode: Boolean = false,
    liquidGlassEnabled: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    var paused by remember { mutableStateOf(false) }
    var showPressure by remember { mutableStateOf(true) }
    var showHover by remember { mutableStateOf(true) }
    var showLatency by remember { mutableStateOf(true) }

    var frozenSamples by remember { mutableStateOf<List<StylusTelemetrySample>>(emptyList()) }
    var frozenHover by remember { mutableStateOf<List<HoverPoint>>(emptyList()) }

    val activeSamples = if (paused && frozenSamples.isNotEmpty()) frozenSamples else waveformBuffer.takeLast(64)
    val activeHover = if (paused && frozenHover.isNotEmpty()) frozenHover else hoverTrail.takeLast(28)

    val animatedPressure by animateFloatAsState(
        targetValue = currentSample.pressure.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "smooth_pressure"
    )
    val animatedLatencyMs by animateFloatAsState(
        targetValue = latencyMetrics.lastInputLatencyMs.toFloat().coerceIn(0f, 50f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "smooth_latency"
    )
    val animatedHoverZ by animateFloatAsState(
        targetValue = currentSample.hoverDistance.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "smooth_hover_z"
    )

    val sweepTransition = rememberInfiniteTransition(label = "rt_viz_sweep")
    val sweepFrac by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_x"
    )

    val accent = when {
        currentSample.isContact -> secondary
        currentSample.isHovering -> primary
        else -> VioletTilt
    }

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("realtime_telemetry_viz_card")
    ) {
        Column(
            modifier = Modifier.padding(if (compactMode) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactMode) 6.dp else 8.dp)
        ) {
            // Header row + Live/Pause toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timeline,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Press %d/4096 • Hover(%.0f,%.0f,%.2f) • Lat %.1fms",
                                currentSample.pressureLevel4096,
                                currentSample.x,
                                currentSample.y,
                                animatedHoverZ,
                                animatedLatencyMs
                            ),
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = (if (paused) tertiary else secondary).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, if (paused) tertiary else secondary),
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            if (!paused) {
                                frozenSamples = waveformBuffer.takeLast(64)
                                frozenHover = hoverTrail.takeLast(28)
                            }
                            paused = !paused
                        }
                        .testTag("rt_viz_pause_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (paused) "Resume stream" else "Pause stream",
                            tint = if (paused) tertiary else secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (paused) "PAUSED" else "LIVE",
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = if (paused) tertiary else secondary
                        )
                    }
                }
            }

            // Channel Selector Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChannelTogglePill(
                    label = "PRESSURE (${(animatedPressure * 100f).toInt()}%)",
                    active = showPressure,
                    color = secondary,
                    onClick = { showPressure = !showPressure },
                    modifier = Modifier.testTag("rt_viz_chip_pressure")
                )
                ChannelTogglePill(
                    label = String.format(Locale.US, "HOVER XYZ (%.2f)", animatedHoverZ),
                    active = showHover,
                    color = primary,
                    onClick = { showHover = !showHover },
                    modifier = Modifier.testTag("rt_viz_chip_hover")
                )
                ChannelTogglePill(
                    label = String.format(Locale.US, "LATENCY (%.1fms)", animatedLatencyMs),
                    active = showLatency,
                    color = tertiary,
                    onClick = { showLatency = !showLatency },
                    modifier = Modifier.testTag("rt_viz_chip_latency")
                )
            }

            // Dual Android Canvas Plotter:
            // Left: Smooth XY Spatial Hover & Contact Coordinate Plotter
            // Right: Smooth Cubic-Bezier 3-Channel Real-Time Telemetry Waveform Graph
            Surface(
                shape = RoundedCornerShape(if (liquidGlassEnabled) 14.dp else 10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.42f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactMode) 152.dp else 204.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // LEFT PANEL: Live Hover & Contact (X, Y, Z) Coordinate Trajectory Canvas
                    Box(
                        modifier = Modifier
                            .weight(0.36f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("rt_viz_hover_xy_canvas")
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f) return@Canvas

                            // Spatial radar crosshair grid
                            drawLine(outline.copy(alpha = 0.22f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1f)
                            drawLine(outline.copy(alpha = 0.22f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1f)
                            drawRect(outline.copy(alpha = 0.28f), Offset(1f, 1f), Size(w - 2f, h - 2f), style = Stroke(1f))

                            // Normalize screen coordinates cleanly into spatial viewport
                            val pts = if (activeHover.isNotEmpty()) {
                                val maxX = maxOf(activeHover.maxOf { it.x }, currentSample.x, 420f)
                                val maxY = maxOf(activeHover.maxOf { it.y }, currentSample.y, 420f)
                                activeHover.map { Offset((it.x / maxX).coerceIn(0.05f, 0.95f) * w, (it.y / maxY).coerceIn(0.05f, 0.95f) * h) }
                            } else {
                                val recentPos = activeSamples.filter { it.x > 0f || it.y > 0f }.takeLast(24)
                                val maxX = maxOf(recentPos.maxOfOrNull { it.x } ?: 420f, 420f)
                                val maxY = maxOf(recentPos.maxOfOrNull { it.y } ?: 420f, 420f)
                                recentPos.map { Offset((it.x / maxX).coerceIn(0.05f, 0.95f) * w, (it.y / maxY).coerceIn(0.05f, 0.95f) * h) }
                            }

                            if (showHover && pts.size >= 2) {
                                val path = smoothLinePath(pts)
                                drawPath(
                                    path = path,
                                    color = primary.copy(alpha = 0.85f),
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                pts.forEachIndexed { idx, p ->
                                    val alpha = ((idx + 1).toFloat() / pts.size) * 0.7f
                                    drawCircle(primary.copy(alpha = alpha), radius = 2.dp.toPx(), center = p)
                                }
                            } else if (showHover) {
                                // Smooth idle orbit dot showing hover scanner readiness
                                val theta = sweepFrac * 2f * PI.toFloat()
                                val ox = w * 0.5f + kotlin.math.cos(theta) * (w * 0.26f)
                                val oy = h * 0.5f + sin(theta) * (h * 0.26f)
                                drawCircle(
                                    color = primary.copy(alpha = 0.35f),
                                    radius = minOf(w, h) * 0.28f,
                                    center = Offset(w * 0.5f, h * 0.5f),
                                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
                                )
                                drawCircle(primary.copy(alpha = 0.65f), radius = 3.dp.toPx(), center = Offset(ox, oy))
                            }

                            if (pts.isNotEmpty()) {
                                val lastPt = pts.last()
                                val zHaloR = (8f + (1f - animatedHoverZ) * 10f).dp.toPx()
                                drawCircle(
                                    color = (if (currentSample.isContact) secondary else primary).copy(alpha = 0.32f),
                                    radius = zHaloR,
                                    center = lastPt
                                )
                                drawCircle(
                                    color = if (currentSample.isContact) secondary else primary,
                                    radius = 4.dp.toPx(),
                                    center = lastPt
                                )
                            }
                        }

                        Text(
                            text = "HOVER XY",
                            style = MonoMetricStyle.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                            color = primary,
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.0f,%.0f", currentSample.x, currentSample.y),
                            style = MonoMetricStyle.copy(fontSize = 7.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                        )
                    }

                    // RIGHT PANEL: Smooth Multi-Series Cubic Bezier Oscilloscope
                    Box(
                        modifier = Modifier
                            .weight(0.64f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("rt_viz_waveforms_canvas")
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f) return@Canvas

                            // Horizontal gridlines & VSync 16.67ms threshold guide
                            for (r in 0..4) {
                                val y = h * r / 4f
                                drawLine(outline.copy(alpha = 0.16f), Offset(0f, y), Offset(w, y), 1f)
                            }
                            for (c in 1..4) {
                                val x = w * c / 5f
                                drawLine(outline.copy(alpha = 0.14f), Offset(x, 0f), Offset(x, h), 1f)
                            }

                            if (showLatency) {
                                // 16.67ms VSync ceiling against a 40ms vertical scale
                                val budgetY = h - ((16.67f / 40f).coerceIn(0f, 1f) * h)
                                drawLine(
                                    color = tertiary.copy(alpha = 0.45f),
                                    start = Offset(0f, budgetY),
                                    end = Offset(w, budgetY),
                                    strokeWidth = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                )
                            }

                            if (activeSamples.size >= 2) {
                                val count = activeSamples.size
                                fun xAt(i: Int): Float = (i.toFloat() / (count - 1).toFloat()) * w

                                if (showHover) {
                                    val hoverPts = activeSamples.mapIndexed { idx, s ->
                                        val norm = if (s.isHovering) (1f - s.hoverDistance.coerceIn(0f, 1f)) else 0.06f
                                        Offset(xAt(idx), h - norm * h)
                                    }
                                    drawPath(
                                        path = smoothLinePath(hoverPts),
                                        color = primary.copy(alpha = 0.82f),
                                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }

                                if (showLatency) {
                                    val maxLat = maxOf(activeSamples.maxOf { it.inputLatencyMs }.toFloat(), 40f)
                                    val latPts = activeSamples.mapIndexed { idx, s ->
                                        val norm = (s.inputLatencyMs.toFloat() / maxLat).coerceIn(0f, 1f)
                                        Offset(xAt(idx), h - norm * h)
                                    }
                                    drawPath(
                                        path = smoothLinePath(latPts),
                                        color = tertiary,
                                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawCircle(tertiary, radius = 3.2.dp.toPx(), center = latPts.last())
                                }

                                if (showPressure) {
                                    val pressPts = activeSamples.mapIndexed { idx, s ->
                                        Offset(xAt(idx), h - s.pressure.coerceIn(0f, 1f) * h)
                                    }
                                    val smoothPress = smoothLinePath(pressPts)
                                    val fillPath = Path().apply {
                                        addPath(smoothPress)
                                        lineTo(pressPts.last().x, h)
                                        lineTo(pressPts.first().x, h)
                                        close()
                                    }
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(secondary.copy(alpha = 0.28f), secondary.copy(alpha = 0.02f)),
                                            startY = 0f,
                                            endY = h
                                        )
                                    )
                                    drawPath(
                                        path = smoothPress,
                                        color = secondary,
                                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                    drawCircle(secondary, radius = 3.8.dp.toPx(), center = pressPts.last())
                                }
                            } else {
                                // Smooth standby carrier sweep wave so the chart never feels dead before input
                                val sweepPts = List(28) { idx ->
                                    val f = idx / 27f
                                    val wave = 0.5f + 0.12f * sin((f * 3f + sweepFrac) * 2f * PI.toFloat())
                                    Offset(f * w, h * wave)
                                }
                                drawPath(
                                    path = smoothLinePath(sweepPts),
                                    color = primary.copy(alpha = 0.42f),
                                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }

                        if (activeSamples.size < 2) {
                            Text(
                                text = "Hover or draw to plot live splines",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }

            // Smooth animated real-time progress indicator strip for Pressure & Frame Budget
            if (!compactMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmoothMetricBar(
                        label = "NIB FORCE",
                        valueText = "${currentSample.pressureLevel4096}/4096",
                        fraction = animatedPressure,
                        color = secondary,
                        modifier = Modifier.weight(1f)
                    )
                    SmoothMetricBar(
                        label = "LATENCY",
                        valueText = String.format(Locale.US, "%.1f / %.0fms", animatedLatencyMs, latencyMetrics.frameBudgetMs),
                        fraction = (animatedLatencyMs / 25f).coerceIn(0f, 1f),
                        color = if (animatedLatencyMs > latencyMetrics.frameBudgetMs) tertiary else primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun smoothLinePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x, points[0].y)
    if (points.size == 1) return path
    for (i in 0 until points.size - 1) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val ctrlX = (p0.x + p1.x) * 0.5f
        path.cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
    }
    return path
}

@Composable
private fun ChannelTogglePill(
    label: String,
    active: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) color.copy(alpha = 0.20f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (active) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (active) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            )
            Text(
                text = label,
                style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = if (active) color else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SmoothMetricBar(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = label,
                style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = color
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
    }
}
