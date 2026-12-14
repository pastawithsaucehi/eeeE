package com.example.ui.screens

import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.TouchToVisualState
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max

/**
 * Interactive Touch-to-Visual Latency Testing Screen with millisecond-precision
 * Input Dispatch -> VSync Frame Schedule -> Canvas Draw Commit measurements.
 */
@Composable
fun TouchToVisualLatencyScreen(
    state: TouchToVisualState,
    currentSample: StylusTelemetrySample,
    onMotionEvent: (MotionEvent) -> Unit,
    onVisualFrameRendered: (Long) -> Unit,
    onResetTest: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var lastReportedDrawToken by remember { mutableLongStateOf(0L) }

    DisposableEffect(Unit) {
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
        }
    }

    LaunchedEffect(state.pendingDrawToken) {
        if (state.pendingDrawToken > 0L && state.pendingDrawToken != lastReportedDrawToken) {
            lastReportedDrawToken = state.pendingDrawToken
            mainHandler.post {
                onVisualFrameRendered(System.nanoTime())
            }
        }
    }

    val withinBudget = state.sampleCount > 0 && state.lastTotalMs <= state.frameBudgetMs
    val budgetStatusText = when {
        state.sampleCount == 0 -> "READY"
        withinBudget -> "WITHIN BUDGET"
        else -> "OVER BUDGET"
    }
    val budgetStatusColor = when {
        state.sampleCount == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        withinBudget -> secondary
        else -> errorColor
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("touch_to_visual_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Header & Display Budget Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Touch-to-Visual Stroke Latency",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Measures end-to-end millisecond delay from hardware stylus stroke to rendered Canvas pixels.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(
                text = String.format(Locale.US, "%.0fHz • %.2fms", state.displayRefreshHz, state.frameBudgetMs),
                color = primary
            )
        }

        // 2. Hero Millisecond Pipeline Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, budgetStatusColor.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("t2v_pipeline_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                primary.copy(alpha = 0.08f),
                                MaterialTheme.colorScheme.surface,
                                budgetStatusColor.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TOTAL TOUCH->VISUAL",
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "%.2f ms", state.lastTotalMs),
                            style = MonoMetricStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
                            color = budgetStatusColor
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusBadge(text = budgetStatusText, color = budgetStatusColor)
                        StatusBadge(
                            text = if (state.sampleCount > 0) state.lastToolLabel else currentSample.toolKind.displayName,
                            color = VioletTilt
                        )
                    }
                }

                // 3-Stage Pipeline Breakdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PipelineStageTile(
                        stage = "1. INPUT->APP",
                        valueMs = state.lastInputDispatchMs,
                        accent = tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    PipelineStageTile(
                        stage = "2. VSYNC SCHED",
                        valueMs = state.lastFrameScheduleMs,
                        accent = primary,
                        modifier = Modifier.weight(1f)
                    )
                    PipelineStageTile(
                        stage = "3. DRAW COMMIT",
                        valueMs = state.lastDrawCommitMs,
                        accent = secondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Summary Matrix
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("MIN ms", String.format(Locale.US, "%.2f", state.minTotalMs), secondary),
                        CockpitCellData("AVG ms", String.format(Locale.US, "%.2f", state.avgTotalMs), primary),
                        CockpitCellData("P95 ms", String.format(Locale.US, "%.2f", state.p95TotalMs), VioletTilt),
                        CockpitCellData("PEAK HZ", String.format(Locale.US, "%.0fHz", state.peakSamplingHz), tertiary)
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(6.dp)
                )
            }
        }

        // 2B. Trajectory Smoothness & Curvature Jerk Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.68f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("t2v_smoothness_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trajectory Smoothness & Predicted Ink",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = String.format(Locale.US, "CV %.1f%%", state.spacingCvPct),
                        color = VioletTilt
                    )
                }
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("SMOOTH", String.format(Locale.US, "%.0f%%", state.trajectorySmoothnessPct), secondary),
                        CockpitCellData("CURVATURE", String.format(Locale.US, "%.1f°", state.meanCurvatureDeg), primary),
                        CockpitCellData("JERK", String.format(Locale.US, "%.2f", state.trajectoryJerkPxMs3), tertiary),
                        CockpitCellData("PRED ERR", String.format(Locale.US, "%.1fpx", state.predictedVsActualErrorPx), VioletTilt)
                    ),
                    accentColor = VioletTilt,
                    shape = RoundedCornerShape(6.dp)
                )
            }
        }

        // 3. Interactive High-Speed Stylus Stroke Latency Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, primary.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 28.dp.toPx()

                    var gx = step
                    while (gx < w) {
                        drawLine(outline.copy(alpha = 0.2f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += step
                    }
                    var gy = step
                    while (gy < h) {
                        drawLine(outline.copy(alpha = 0.2f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += step
                    }

                    val trail = state.strokeTrail
                    if (trail.size >= 2) {
                        val predictedPath = Path()
                        trail.forEachIndexed { idx, pt ->
                            val px = pt.predictedX.coerceIn(0f, w)
                            val py = pt.predictedY.coerceIn(0f, h)
                            if (idx == 0) predictedPath.moveTo(px, py) else predictedPath.lineTo(px, py)
                        }
                        drawPath(
                            path = predictedPath,
                            color = VioletTilt.copy(alpha = 0.72f),
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                                cap = StrokeCap.Round
                            )
                        )
                    }
                    for (i in 1 until trail.size) {
                        val p0 = trail[i - 1]
                        val p1 = trail[i]
                        val segColor = when {
                            p1.totalMs > state.frameBudgetMs -> errorColor
                            p1.isStylus -> secondary
                            else -> primary
                        }
                        val widthPx = (2f + p1.pressure.coerceIn(0f, 1f) * 8f).dp.toPx()
                        drawLine(
                            color = segColor,
                            start = Offset(p0.x, p0.y),
                            end = Offset(p1.x, p1.y),
                            strokeWidth = widthPx,
                            cap = StrokeCap.Round
                        )
                    }

                    // Physical Nib Tip vs Predicted Visual Lag Ghost Ring
                    if (trail.isNotEmpty()) {
                        val tip = trail.last()
                        drawCircle(
                            color = primary,
                            radius = 7.dp.toPx(),
                            center = Offset(tip.x, tip.y)
                        )
                        drawCircle(
                            color = VioletTilt,
                            radius = 5.dp.toPx(),
                            center = Offset(tip.predictedX.coerceIn(0f, w), tip.predictedY.coerceIn(0f, h)),
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                        if (trail.size >= 2 && state.lastLagGapPx > 0.5f) {
                            val prev = trail[trail.lastIndex - 1]
                            val dx = tip.x - prev.x
                            val dy = tip.y - prev.y
                            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                            val clampedGap = state.lastLagGapPx.coerceIn(4f, 120f)
                            val ghostX = (tip.x - (dx / dist) * clampedGap).coerceIn(0f, w)
                            val ghostY = (tip.y - (dy / dist) * clampedGap).coerceIn(0f, h)

                            drawLine(
                                color = errorColor,
                                start = Offset(ghostX, ghostY),
                                end = Offset(tip.x, tip.y),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )
                            drawCircle(
                                color = errorColor,
                                radius = 10.dp.toPx(),
                                center = Offset(ghostX, ghostY),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }

                // Top HUD badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Lag: %.2f ms (%.1f px) • Smooth: %.0f%% • PredErr: %.1fpx",
                            state.lastTotalMs,
                            state.lastLagGapPx,
                            state.trajectorySmoothnessPct,
                            state.predictedVsActualErrorPx
                        ),
                        style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = budgetStatusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Bottom counter badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                ) {
                    Text(
                        text = "Strokes: ${state.strokeCount} • Stylus Pkts: ${state.stylusSampleCount}",
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (state.strokeTrail.isEmpty()) {
                    Text(
                        text = "Swipe S Pen rapidly across this pad to measure Touch->Visual ms & pixel lag gap",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp)
                    )
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("t2v_stroke_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        // 4. Real-Time Millisecond Oscilloscope vs Frame Budgets
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("t2v_latency_chart")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Millisecond Latency Oscilloscope",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusBadge(text = "Total ms", color = primary)
                        StatusBadge(text = "Input ms", color = tertiary)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 38.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        if (w <= 0f || h <= 0f) return@Canvas

                        val recent = state.recentSamples
                        val peakSample = recent.maxOfOrNull { it.totalTouchToVisualMs } ?: 0.0
                        val maxMs = max(25.0, max(state.frameBudgetMs * 1.4, peakSample * 1.15)).toFloat()

                        for (r in 0..4) {
                            val y = h * (r / 4f)
                            drawLine(outline.copy(alpha = 0.22f), Offset(0f, y), Offset(w, y), 1f)
                        }

                        // 8.33ms (120Hz) & 16.67ms (60Hz) budget lines
                        val y120 = h - ((8.33f / maxMs).coerceIn(0f, 1f) * h)
                        val y60 = h - ((16.67f / maxMs).coerceIn(0f, 1f) * h)
                        drawLine(
                            color = secondary.copy(alpha = 0.7f),
                            start = Offset(0f, y120),
                            end = Offset(w, y120),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                        drawLine(
                            color = errorColor.copy(alpha = 0.7f),
                            start = Offset(0f, y60),
                            end = Offset(w, y60),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )

                        if (recent.size >= 2) {
                            val totalPath = Path()
                            val inputPath = Path()
                            recent.forEachIndexed { idx, s ->
                                val x = (idx.toFloat() / (recent.size - 1).toFloat()) * w
                                val ty = h - ((s.totalTouchToVisualMs.toFloat() / maxMs).coerceIn(0f, 1f) * h)
                                val iy = h - ((s.inputDispatchMs.toFloat() / maxMs).coerceIn(0f, 1f) * h)
                                if (idx == 0) {
                                    totalPath.moveTo(x, ty)
                                    inputPath.moveTo(x, iy)
                                } else {
                                    totalPath.lineTo(x, ty)
                                    inputPath.lineTo(x, iy)
                                }
                            }
                            drawPath(
                                path = inputPath,
                                color = tertiary,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = totalPath,
                                color = primary,
                                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            val lastTotalY = h - ((recent.last().totalTouchToVisualMs.toFloat() / maxMs).coerceIn(0f, 1f) * h)
                            drawCircle(
                                color = if (recent.last().totalTouchToVisualMs <= state.frameBudgetMs) secondary else errorColor,
                                radius = 4.dp.toPx(),
                                center = Offset(w, lastTotalY)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                            .height(124.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        val peakScale = max(25.0, max(state.frameBudgetMs * 1.4, (state.maxTotalMs * 1.15)))
                        Text(String.format(Locale.US, "%.0fms", peakScale), style = MonoMetricStyle.copy(fontSize = 8.sp), color = errorColor)
                        Text("16.7", style = MonoMetricStyle.copy(fontSize = 8.sp), color = errorColor)
                        Text("8.33", style = MonoMetricStyle.copy(fontSize = 8.sp), color = secondary)
                        Text("0 ms", style = MonoMetricStyle.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (state.recentSamples.size < 2) {
                        Text(
                            text = "Stroke on the pad above to graph real-time ms vs 8.33ms / 16.67ms budgets",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(start = 40.dp, end = 12.dp)
                        )
                    }
                }
            }
        }

        // 5. Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onResetTest,
                modifier = Modifier
                    .weight(1f)
                    .testTag("t2v_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset touch-to-visual test", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Stats")
            }
            Button(
                onClick = onSaveReport,
                colors = ButtonDefaults.buttonColors(containerColor = secondary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("t2v_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = "Save touch-to-visual report", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Report")
            }
        }

        // 6. Recent Stroke Packets Log
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Stroke Packet Timing (${state.sampleCount} total)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "120Hz=8.33ms • 60Hz=16.67ms",
                        style = MonoMetricStyle.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.recentSamples.isEmpty()) {
                    Text(
                        text = "No stroke packets recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.recentSamples.takeLast(6).reversed().forEach { pkt ->
                        val pktColor = if (pkt.totalTouchToVisualMs <= state.frameBudgetMs) secondary else errorColor
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${pkt.seq} ${if (pkt.isStylus) "STYLUS" else "TOUCH"}",
                                style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (pkt.isStylus) primary else tertiary,
                                maxLines = 1
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "In:%.2f  VS+Dr:%.2f  Tot:%.2fms  Gap:%.1fpx",
                                    pkt.inputDispatchMs,
                                    pkt.frameScheduleMs + pkt.drawCommitMs,
                                    pkt.totalTouchToVisualMs,
                                    pkt.predictedLeadPx
                                ),
                                style = MonoMetricStyle.copy(fontSize = 10.sp),
                                color = pktColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineStageTile(
    stage: String,
    valueMs: Double,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stage,
                style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = String.format(Locale.US, "%.2f ms", valueMs),
                style = MonoMetricStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1
            )
        }
    }
}
