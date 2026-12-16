package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.GyroSamplePoint
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusAxisCapability
import com.example.data.model.StylusTelemetrySample
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MetricReadoutCard(
    label: String,
    value: String,
    unit: String = "",
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    style = MonoMetricStyle.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 10.sp else 11.sp,
                lineHeight = if (compact) 12.sp else 14.sp,
                fontWeight = FontWeight.SemiBold,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 2.5.dp else 4.dp
            )
        )
    }
}

@Composable
fun Pressure4096Oscilloscope(
    samples: List<StylusTelemetrySample>,
    currentLevel4096: Int,
    peakLevel4096: Int,
    modifier: Modifier = Modifier,
    onMotionEvent: ((MotionEvent) -> Unit)? = null
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val traceColor = MaterialTheme.colorScheme.secondary
    val glowColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val bgColor = MaterialTheme.colorScheme.background
    val textMeasurer = rememberTextMeasurer()
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        color = labelColor
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = "0–4096 Pressure Oscilloscope",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (onMotionEvent != null) {
                            "Interactive: drag S Pen directly on graph or strip"
                        } else {
                            "Continuous MotionEvent pressure graph"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusBadge(
                        text = "$currentLevel4096 / 4096",
                        color = traceColor,
                        compact = true
                    )
                    StatusBadge(
                        text = "Peak $peakLevel4096",
                        color = glowColor,
                        compact = true
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftAxisPad = 38.dp.toPx()
                    val plotW = (size.width - leftAxisPad).coerceAtLeast(10f)
                    val plotH = size.height
                    if (plotH <= 0f) return@Canvas

                    val levels = listOf(4096, 3072, 2048, 1024, 0)
                    levels.forEachIndexed { idx, lvl ->
                        val y = plotH * (idx.toFloat() / (levels.size - 1).toFloat())
                        drawLine(
                            color = gridColor,
                            start = Offset(leftAxisPad, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        val measured = textMeasurer.measure(lvl.toString(), style = axisLabelStyle)
                        val textY = (y - measured.size.height / 2f)
                            .coerceIn(0f, (plotH - measured.size.height).coerceAtLeast(0f))
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(0f, textY)
                        )
                    }

                    // Vertical time division lines
                    val cols = 6
                    for (c in 0..cols) {
                        val x = leftAxisPad + plotW * c / cols
                        drawLine(gridColor, Offset(x, 0f), Offset(x, plotH), strokeWidth = 1f)
                    }

                    // Peak reference ceiling line
                    if (peakLevel4096 > 0) {
                        val peakY = plotH - (peakLevel4096.coerceIn(0, 4096) / 4096f) * plotH
                        drawLine(
                            color = glowColor.copy(alpha = 0.55f),
                            start = Offset(leftAxisPad, peakY),
                            end = Offset(size.width, peakY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )
                    }

                    if (samples.size < 2) return@Canvas

                    val count = samples.size
                    val pts = samples.mapIndexed { idx, sample ->
                        val x = leftAxisPad + (idx.toFloat() / (count - 1).toFloat()) * plotW
                        val norm = (sample.pressureLevel4096.coerceIn(0, 4096) / 4096f)
                        val y = plotH - (norm * plotH)
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 0 until pts.size - 1) {
                            val p0 = pts[i]
                            val p1 = pts[i + 1]
                            val ctrlX = (p0.x + p1.x) * 0.5f
                            cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(pts.last().x, plotH)
                        lineTo(pts.first().x, plotH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                traceColor.copy(alpha = 0.28f),
                                traceColor.copy(alpha = 0.02f)
                            ),
                            startY = 0f,
                            endY = plotH
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = traceColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    drawCircle(
                        color = glowColor,
                        radius = 4.5.dp.toPx(),
                        center = pts.last()
                    )
                }

                if (samples.size < 2) {
                    Text(
                        text = if (onMotionEvent != null) {
                            "Draw directly here or on the strip below to plot 0–4096 pressure curves"
                        } else {
                            "Touch or drag S Pen on the sweep strip below to stream 0–4096 levels"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(start = 42.dp, end = 12.dp)
                    )
                }

                if (onMotionEvent != null) {
                    RawStylusCaptureOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("pressure_4096_oscilloscope_pad"),
                        onMotionEvent = onMotionEvent
                    )
                }
            }
        }
    }
}

@Composable
fun TiltAzimuthCompass(
    tiltDeg: Float,
    orientationDeg: Float,
    modifier: Modifier = Modifier
) {
    val ringColor = MaterialTheme.colorScheme.outline
    val vectorColor = VioletTilt
    val accentColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Canvas(modifier = Modifier.size(92.dp)) {
                val r = size.minDimension / 2f - 4.dp.toPx()
                val cx = size.width / 2f
                val cy = size.height / 2f

                drawCircle(ringColor.copy(alpha = 0.4f), radius = r, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                drawCircle(ringColor.copy(alpha = 0.25f), radius = r * 0.5f, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
                drawLine(ringColor.copy(alpha = 0.35f), Offset(cx - r, cy), Offset(cx + r, cy), 1f)
                drawLine(ringColor.copy(alpha = 0.35f), Offset(cx, cy - r), Offset(cx, cy + r), 1f)

                val normTilt = (tiltDeg.coerceIn(0f, 90f) / 90f)
                val rad = Math.toRadians(orientationDeg.toDouble() - 90.0)
                val tipX = cx + (cos(rad) * r * normTilt).toFloat()
                val tipY = cy + (sin(rad) * r * normTilt).toFloat()

                drawLine(
                    color = vectorColor,
                    start = Offset(cx, cy),
                    end = Offset(tipX, tipY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = accentColor,
                    radius = 5.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Tilt & Azimuth Vector", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = String.format(Locale.US, "Tilt Angle: %.1f° (0–90°)", tiltDeg),
                    style = MonoMetricStyle.copy(fontSize = 13.sp),
                    color = VioletTilt
                )
                Text(
                    text = String.format(Locale.US, "Azimuth:    %.1f°", orientationDeg),
                    style = MonoMetricStyle.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Angle the S Pen nib at 30°–60° to verify shading tilt accuracy.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MultiChannelOscilloscope(
    samples: List<StylusTelemetrySample>,
    showPressure: Boolean,
    showLatency: Boolean,
    showTilt: Boolean,
    showHoverDist: Boolean,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val pressureColor = MaterialTheme.colorScheme.secondary
    val latencyColor = MaterialTheme.colorScheme.primary
    val tiltColor = VioletTilt
    val hoverColor = MaterialTheme.colorScheme.tertiary
    val surfaceBg = MaterialTheme.colorScheme.background

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = surfaceBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val rows = 4
                val cols = 6
                for (r in 0..rows) {
                    val y = h * r / rows
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }
                for (c in 0..cols) {
                    val x = w * c / cols
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                }

                if (samples.size < 2) return@Canvas

                val maxCount = samples.size.coerceAtLeast(2)
                fun xAt(idx: Int): Float = (idx.toFloat() / (maxCount - 1).toFloat()) * w

                if (showPressure) {
                    val path = Path()
                    samples.forEachIndexed { idx, s ->
                        val x = xAt(idx)
                        val y = h - (s.pressure.coerceIn(0f, 1f) * h)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = pressureColor,
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                if (showLatency) {
                    val maxLat = (samples.maxOfOrNull { it.inputLatencyMs } ?: 25.0).coerceAtLeast(25.0)
                    val path = Path()
                    samples.forEachIndexed { idx, s ->
                        val x = xAt(idx)
                        val norm = (s.inputLatencyMs / maxLat).toFloat().coerceIn(0f, 1f)
                        val y = h - (norm * h)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = latencyColor,
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                if (showTilt) {
                    val path = Path()
                    samples.forEachIndexed { idx, s ->
                        val x = xAt(idx)
                        val norm = (s.tiltDeg / 90f).coerceIn(0f, 1f)
                        val y = h - (norm * h)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = tiltColor,
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                if (showHoverDist) {
                    val maxHover = (samples.maxOfOrNull { it.hoverDistance } ?: 1f).coerceAtLeast(1f)
                    val path = Path()
                    samples.forEachIndexed { idx, s ->
                        val x = xAt(idx)
                        val norm = (s.hoverDistance / maxHover).coerceIn(0f, 1f)
                        val y = h - (norm * h)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = hoverColor,
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            if (samples.size < 2) {
                Text(
                    text = "Hover or draw with S Pen to stream live oscilloscope traces",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
            }
        }
    }
}

@Composable
fun PressureHistogramChart(
    buckets: List<Int>,
    uniqueLevels: Int,
    maxPressure: Float,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.secondary
    val peakBarColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val maxBucket = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "4,096-Level Pressure Distribution",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(
                    text = "$uniqueLevels / 4096 steps",
                    color = peakBarColor,
                    compact = true
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val count = buckets.size.coerceAtLeast(1)
                val gap = 6.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                buckets.forEachIndexed { idx, value ->
                    val x = idx * (barW + gap)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    if (value > 0) {
                        val ratio = (value.toFloat() / maxBucket.toFloat()).coerceIn(0.08f, 1f)
                        val barH = size.height * ratio
                        drawRoundRect(
                            color = if (idx >= 13) peakBarColor else barColor,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0% Light", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "Peak: ${String.format(Locale.US, "%.4f", maxPressure)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("100% Max", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun EmfWaveformCanvas(
    snapshot: EmfTelemetrySnapshot,
    onCalibrateBaseline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val traceColor = MaterialTheme.colorScheme.primary
    val baselineColor = MaterialTheme.colorScheme.tertiary
    val lockedColor = MaterialTheme.colorScheme.secondary

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (snapshot.emrCoilLocked) 1.5.dp else 1.dp,
            color = if (snapshot.emrCoilLocked) lockedColor else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("EMF & EMR Coil Search", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = snapshot.sensorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = when {
                        snapshot.emrCoilLocked -> "EMR COIL LOCKED"
                        snapshot.sensorAvailable -> "SEARCHING EMR"
                        else -> "NO MAGNETOMETER"
                    },
                    color = when {
                        snapshot.emrCoilLocked -> lockedColor
                        snapshot.sensorAvailable -> traceColor
                        else -> MaterialTheme.colorScheme.error
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "|B| %.1f µT", snapshot.magnitudeUt),
                    style = MonoMetricStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = traceColor
                )
                Text(
                    text = String.format(Locale.US, "Δ %.2f µT (Peak %.2f)", snapshot.deltaUt, snapshot.peakDeltaUt),
                    style = MonoMetricStyle.copy(fontSize = 12.sp),
                    color = baselineColor
                )
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Bx: %+.1f   By: %+.1f   Bz: %+.1f µT   EMR Dist: %.2f",
                    snapshot.magX,
                    snapshot.magY,
                    snapshot.magZ,
                    snapshot.emrHoverDistance
                ),
                style = MonoMetricStyle.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    for (r in 0..3) {
                        val y = h * r / 3f
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }

                    val history = snapshot.historyMagnitudeUt
                    if (history.size < 2) return@Canvas

                    val minV = (history.minOrNull() ?: 0f) - 2f
                    val maxV = (history.maxOrNull() ?: 100f) + 2f
                    val span = (maxV - minV).coerceAtLeast(6f)

                    if (snapshot.baselineUt > 0f) {
                        val baseNorm = ((snapshot.baselineUt - minV) / span).coerceIn(0f, 1f)
                        val baseY = h - baseNorm * h
                        drawLine(
                            color = baselineColor.copy(alpha = 0.7f),
                            start = Offset(0f, baseY),
                            end = Offset(w, baseY),
                            strokeWidth = 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    }

                    val linePath = Path()
                    val fillPath = Path()
                    var lastX = 0f
                    var lastY = h
                    history.forEachIndexed { idx, value ->
                        val x = (idx.toFloat() / (history.size - 1).toFloat()) * w
                        val norm = ((value - minV) / span).coerceIn(0f, 1f)
                        val y = h - norm * h
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                        lastX = x
                        lastY = y
                    }
                    fillPath.lineTo(lastX, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(traceColor.copy(alpha = 0.25f), traceColor.copy(alpha = 0.02f)),
                            startY = 0f,
                            endY = h
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = traceColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(lockedColor, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
                }

                if (snapshot.historyMagnitudeUt.size < 2) {
                    Text(
                        text = if (snapshot.sensorAvailable) {
                            "Move S Pen or magnet near the display to observe real-time µT flux"
                        } else {
                            "Hardware magnetometer unavailable; EMR coil lock still tracks active S Pen hover"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(12.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = onCalibrateBaseline,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calibrate_emf_button")
            ) {
                Text("Calibrate Ambient EMF Baseline")
            }
        }
    }
}

@Composable
fun GyroMultiAxisOscilloscope(
    gyroHistory: List<GyroSamplePoint>,
    imu: ImuMotionSnapshot,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val xColor = MaterialTheme.colorScheme.primary
    val yColor = MaterialTheme.colorScheme.secondary
    val zColor = MaterialTheme.colorScheme.tertiary

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gyroscope & Air Actions IMU",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(
                    text = if (imu.sensorsAvailable) "IMU LIVE" else "IMU IDLE",
                    color = if (imu.sensorsAvailable) yColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    compact = true
                )
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Gyro: X=%+.2f  Y=%+.2f  Z=%+.2f rad/s",
                    imu.gyroX,
                    imu.gyroY,
                    imu.gyroZ
                ),
                style = MonoMetricStyle.copy(fontSize = 12.sp),
                color = xColor
            )
            Text(
                text = String.format(
                    Locale.US,
                    "Orientation: Pitch %+.1f°   Roll %+.1f°   Yaw %+.1f°",
                    imu.pitchDeg,
                    imu.rollDeg,
                    imu.yawDeg
                ),
                style = MonoMetricStyle.copy(fontSize = 12.sp),
                color = VioletTilt
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusBadge(text = "X rad/s", color = xColor)
                StatusBadge(text = "Y rad/s", color = yColor)
                StatusBadge(text = "Z rad/s", color = zColor)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val midY = h / 2f
                    drawLine(gridColor, Offset(0f, midY), Offset(w, midY), strokeWidth = 1.5f)
                    drawLine(gridColor.copy(alpha = 0.25f), Offset(0f, h * 0.25f), Offset(w, h * 0.25f), strokeWidth = 1f)
                    drawLine(gridColor.copy(alpha = 0.25f), Offset(0f, h * 0.75f), Offset(w, h * 0.75f), strokeWidth = 1f)

                    if (gyroHistory.size < 2) return@Canvas

                    val peak = gyroHistory.maxOf { maxOf(abs(it.gx), abs(it.gy), abs(it.gz)) }.coerceAtLeast(2f)
                    fun plotAxis(color: Color, selector: (GyroSamplePoint) -> Float) {
                        val path = Path()
                        gyroHistory.forEachIndexed { idx, pt ->
                            val x = (idx.toFloat() / (gyroHistory.size - 1).toFloat()) * w
                            val norm = (selector(pt) / peak).coerceIn(-1f, 1f)
                            val y = midY - norm * (h * 0.46f)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    plotAxis(xColor) { it.gx }
                    plotAxis(yColor) { it.gy }
                    plotAxis(zColor) { it.gz }
                }

                if (gyroHistory.size < 2) {
                    Text(
                        text = "Rotate device or perform Air Actions to stream 3-axis gyroscope traces",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(12.dp)
                    )
                }
            }

            Text(
                text = "Note 10–20 BLE Air Actions dispatch KeyEvent/gesture triggers to apps, while host 6-axis Gyro + Rotation Vector and S Pen Tilt/Azimuth measure physical motion.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun RawMotionPacketCard(
    packet: RawMotionPacket,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Raw MotionEvent Packet",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(text = packet.actionLabel, color = MaterialTheme.colorScheme.primary, compact = true)
            }

            PacketLine("Device ID / Source", "${packet.deviceId}  (${packet.sourceHex})")
            PacketLine("ButtonState / Pointers", "${packet.buttonStateHex}  •  ptr=${packet.pointerCount}  hist=${packet.historySize}")
            PacketLine("Raw Pressure / 4096", String.format(Locale.US, "%.5f  (%d / 4096)", packet.rawPressure, packet.pressure4096))
            PacketLine("Tilt / Orient (rad)", String.format(Locale.US, "%.4f  /  %.4f", packet.tiltRad, packet.orientationRad))
            PacketLine("Hover Dist (AXIS_DISTANCE)", String.format(Locale.US, "%.4f", packet.hoverDistance))
            PacketLine("Touch Major / Minor", String.format(Locale.US, "%.2f  /  %.2f px", packet.touchMajor, packet.touchMinor))
            PacketLine("Tool Major / Minor", String.format(Locale.US, "%.2f  /  %.2f px", packet.toolMajor, packet.toolMinor))
            PacketLine("Packet dt / Jitter σ", String.format(Locale.US, "%.2f ms  •  σ=%.2f ms", packet.dtMs, packet.dtJitterStdDevMs))
            PacketLine("VSync Budget Misses", "${packet.vsyncMissCount}")
        }
    }
}

@Composable
fun AxisCapabilitiesCard(
    axes: List<StylusAxisCapability>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Digitizer MotionRange Axes",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(text = "${axes.size} axes", color = MaterialTheme.colorScheme.secondary, compact = true)
            }

            if (axes.isEmpty()) {
                Text(
                    text = "No dedicated SOURCE_STYLUS InputDevice axes enumerated on this device yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                axes.take(14).forEach { axis ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = axis.axisName,
                                    style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = axis.deviceName.take(20),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Range [%.2f .. %.2f]  Res: %.5f  Flat: %.3f  Fuzz: %.3f",
                                    axis.min,
                                    axis.max,
                                    axis.resolution,
                                    axis.flat,
                                    axis.fuzz
                                ),
                                style = MonoMetricStyle.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ComplexEngineerFooterStrip(
    emfSnapshot: EmfTelemetrySnapshot,
    imuSnapshot: ImuMotionSnapshot,
    rawPacket: RawMotionPacket,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(Locale.US, "EMF %.1fµT • %s", emfSnapshot.magnitudeUt, if (emfSnapshot.emrCoilLocked) "EMR LOCK" else "SCAN"),
                    style = MonoMetricStyle.copy(
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                Text(
                    text = String.format(Locale.US, "G %.1f • dt %.1fms", imuSnapshot.gyroZ, rawPacket.dtMs),
                    style = MonoMetricStyle.copy(
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, "EMF %.1f µT (Δ%.1f)", emfSnapshot.magnitudeUt, emfSnapshot.deltaUt),
                        style = MonoMetricStyle.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        text = if (emfSnapshot.emrCoilLocked) "EMR LOCK" else "EMR SCAN",
                        style = MonoMetricStyle.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = if (emfSnapshot.emrCoilLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, "Gyro %.2f/%.2f/%.2f", imuSnapshot.gyroX, imuSnapshot.gyroY, imuSnapshot.gyroZ),
                        style = MonoMetricStyle.copy(
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = String.format(Locale.US, "dt %.1f±%.2fms • %s", rawPacket.dtMs, rawPacket.dtJitterStdDevMs, rawPacket.sourceHex),
                        style = MonoMetricStyle.copy(
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PacketLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoMetricStyle.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
