package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BatchedSubFramePoint
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.HardwareSensorInfo
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.RawMotionPacket
import com.example.data.model.SuperComplexTelemetryState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.abs

@Composable
fun SuperComplexCommandBanner(
    state: SuperComplexTelemetryState,
    emfSnapshot: EmfTelemetrySnapshot,
    imuSnapshot: ImuMotionSnapshot,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val bgBrush = Brush.horizontalGradient(
        colors = listOf(
            accent.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            secondary.copy(alpha = 0.16f)
        )
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SUPER COMPLEX HYPER-TELEMETRY",
                    style = MonoMetricStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(
                    text = "${state.sensorMatrix.size} SENSORS • ${state.totalPacketsAnalyzed} PKT",
                    color = secondary,
                    compact = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HyperMetricTile(
                    label = "NIB VEL",
                    value = String.format(Locale.US, "%.2f", state.currentVelocityPxMs),
                    unit = "px/ms",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                HyperMetricTile(
                    label = "dP / dt",
                    value = String.format(Locale.US, "%+.0f", state.currentDpDtPerMs),
                    unit = "lvl/ms",
                    color = secondary,
                    modifier = Modifier.weight(1f)
                )
                HyperMetricTile(
                    label = "EMF RMS σ",
                    value = String.format(Locale.US, "%.2f", state.emfNoiseRmsUt),
                    unit = "µT",
                    color = if (state.emfAnomalyDetected) MaterialTheme.colorScheme.error else VioletTilt,
                    modifier = Modifier.weight(1f)
                )
                HyperMetricTile(
                    label = "VSYNC MISS",
                    value = String.format(Locale.US, "%.1f%%", state.vsyncMissRatePct),
                    unit = String.format(Locale.US, "%.2fx", state.batchCompressionRatio),
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = String.format(
                    Locale.US,
                    "EMF %.1f µT (Δ%.1f)  •  Accel %+.2f px/ms²  •  Gyro %.2f/%.2f/%.2f",
                    emfSnapshot.magnitudeUt,
                    emfSnapshot.deltaUt,
                    state.currentAccelPxMs2,
                    imuSnapshot.gyroX,
                    imuSnapshot.gyroY,
                    imuSnapshot.gyroZ
                ),
                style = MonoMetricStyle.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HyperMetricTile(
    label: String,
    value: String,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoMetricStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                color = color,
                maxLines = 1
            )
            Text(
                text = unit,
                style = MonoMetricStyle.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SuperComplexCanvasTelemetryStrip(
    state: SuperComplexTelemetryState,
    emfSnapshot: EmfTelemetrySnapshot,
    rawPacket: RawMotionPacket,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = MaterialTheme.colorScheme.tertiary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.75f))
    ) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(
                        Locale.US,
                        "SUPER • v%.2f • dP%+.0f",
                        state.currentVelocityPxMs,
                        state.currentDpDtPerMs
                    ),
                    style = MonoMetricStyle.copy(
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                Text(
                    text = String.format(Locale.US, "%.1fµT • %.1fms", emfSnapshot.magnitudeUt, rawPacket.dtMs),
                    style = MonoMetricStyle.copy(
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = if (state.emfAnomalyDetected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                    maxLines = 1
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "SUPER • v %.2f px/ms • dP/dt %+.0f",
                            state.currentVelocityPxMs,
                            state.currentDpDtPerMs
                        ),
                        style = MonoMetricStyle.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = accent
                    )
                    Text(
                        text = if (state.emfAnomalyDetected) "EMF SPIKE!" else String.format(Locale.US, "σ %.2f µT", state.emfNoiseRmsUt),
                        style = MonoMetricStyle.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = if (state.emfAnomalyDetected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, "Batch %.2fx • Miss %.1f%%", state.batchCompressionRatio, state.vsyncMissRatePct),
                        style = MonoMetricStyle.copy(
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "EMF %.1f µT • dt %.1fms", emfSnapshot.magnitudeUt, rawPacket.dtMs),
                        style = MonoMetricStyle.copy(
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun HaymanDualInputCard(
    haymanState: HaymanTelemetryState,
    emfSnapshot: EmfTelemetrySnapshot,
    rawPacket: RawMotionPacket,
    modifier: Modifier = Modifier
) {
    val haymanAccent = MaterialTheme.colorScheme.error
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, haymanAccent.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(haymanAccent.copy(alpha = 0.08f))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (haymanState.legacyAndroid8To11Mode) {
                        "Hayman Original (Android 8–11)"
                    } else {
                        "Hayman Dual-Input & Overclock Lab"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = haymanAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(
                    text = when {
                        haymanState.legacyAndroid8To11Mode && haymanState.highRateImuActive -> "8–11 FASTEST"
                        haymanState.legacyAndroid8To11Mode -> "8–11 ORIG"
                        haymanState.highRateImuActive -> "FASTEST IMU"
                        else -> "HAYMAN ON"
                    },
                    color = haymanAccent,
                    compact = true
                )
            }

            SuperStatLine(
                "Pipeline Profile",
                if (haymanState.legacyAndroid8To11Mode) "Android 8–11 Original (0ms raw stream)" else "Hardened (16ms safe UI throttle)"
            )
            SuperStatLine("Active Pointers / Peak", "${haymanState.activePointers.size} live / ${haymanState.maxConcurrentPointers} max")
            SuperStatLine("Finger ↔ Stylus Transitions", "${haymanState.fingerVsStylusSwitches} switches")
            SuperStatLine("Touch vs Tool Major", String.format(Locale.US, "%.1f px / %.1f px", rawPacket.touchMajor, rawPacket.toolMajor))
            SuperStatLine("High-Gain EMF Threshold", String.format(Locale.US, "Δ > %.1f µT (Now Δ%.2f µT)", haymanState.highGainEmfThresholdUt, emfSnapshot.deltaUt))

            if (haymanState.activePointers.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    haymanState.activePointers.take(3).forEach { ptr ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, haymanAccent.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = String.format(Locale.US, "P#%d %s %.0f%%", ptr.id, ptr.toolKind.name.take(3), ptr.pressure * 100f),
                                style = MonoMetricStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StylusDynamicsOscilloscopeCard(
    state: SuperComplexTelemetryState,
    emfSnapshot: EmfTelemetrySnapshot,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val velColor = MaterialTheme.colorScheme.primary
    val dpDtColor = MaterialTheme.colorScheme.secondary
    val warnColor = MaterialTheme.colorScheme.error

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (state.emfAnomalyDetected) warnColor else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
        )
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
                    text = "Nib Velocity & dP/dt Dynamics",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(
                    text = if (state.emfAnomalyDetected) "EMF SPIKE >8µT" else "RMS σ=${String.format(Locale.US, "%.2fµT", state.emfNoiseRmsUt)}",
                    color = if (state.emfAnomalyDetected) warnColor else VioletTilt,
                    compact = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "v: %.2f px/ms (Pk %.2f)", state.currentVelocityPxMs, state.peakVelocityPxMs),
                    style = MonoMetricStyle.copy(fontSize = 11.sp),
                    color = velColor
                )
                Text(
                    text = String.format(Locale.US, "dP/dt: %+.0f/ms", state.currentDpDtPerMs),
                    style = MonoMetricStyle.copy(fontSize = 11.sp),
                    color = dpDtColor
                )
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Accel: %+.2f px/ms²   EMF Δ: %.2f µT   Packets: %d",
                    state.currentAccelPxMs2,
                    emfSnapshot.deltaUt,
                    state.totalPacketsAnalyzed
                ),
                style = MonoMetricStyle.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val midY = h / 2f
                    drawLine(gridColor, Offset(0f, midY), Offset(w, midY), 1.5f)
                    drawLine(gridColor.copy(alpha = 0.25f), Offset(0f, h * 0.25f), Offset(w, h * 0.25f), 1f)
                    drawLine(gridColor.copy(alpha = 0.25f), Offset(0f, h * 0.75f), Offset(w, h * 0.75f), 1f)

                    val hist = state.dynamicsHistory
                    if (hist.size < 2) return@Canvas

                    val maxVel = hist.maxOf { it.velocityPxMs }.coerceAtLeast(3f)
                    val maxSlope = hist.maxOf { abs(it.pressureSlopePerMs) }.coerceAtLeast(80f)

                    val velPath = Path()
                    val dpPath = Path()
                    hist.forEachIndexed { idx, pt ->
                        val x = (idx.toFloat() / (hist.size - 1).toFloat()) * w
                        val vy = h - (pt.velocityPxMs / maxVel).coerceIn(0f, 1f) * h
                        val sy = midY - (pt.pressureSlopePerMs / maxSlope).coerceIn(-1f, 1f) * (h * 0.45f)
                        if (idx == 0) {
                            velPath.moveTo(x, vy)
                            dpPath.moveTo(x, sy)
                        } else {
                            velPath.lineTo(x, vy)
                            dpPath.lineTo(x, sy)
                        }
                    }

                    drawPath(velPath, color = velColor, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(dpPath, color = dpDtColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                if (state.dynamicsHistory.size < 2) {
                    Text(
                        text = "Draw rapid strokes to plot nib velocity (px/ms) and pressure slope dP/dt",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SamplingDtHistogramCard(
    state: SuperComplexTelemetryState,
    displayRefreshHz: Float,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val spikeColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val maxBin = (state.dtHistogramBins.maxOrNull() ?: 1).coerceAtLeast(1)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f))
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
                    text = "Sampling Δt & Contact Transitions",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(
                    text = String.format(Locale.US, "Miss %.1f%%", state.vsyncMissRatePct),
                    color = if (state.vsyncMissRatePct > 10f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                    compact = true
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            ) {
                val bins = state.dtHistogramBins
                val count = bins.size.coerceAtLeast(1)
                val gap = 5.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                bins.forEachIndexed { idx, value ->
                    val x = idx * (barW + gap)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    if (value > 0) {
                        val ratio = (value.toFloat() / maxBin.toFloat()).coerceIn(0.08f, 1f)
                        val barH = size.height * ratio
                        drawRoundRect(
                            color = if (idx >= 8) spikeColor else barColor,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0–2ms (500Hz)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(String.format(Locale.US, "Display %.0fHz", displayRefreshHz), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("≥22ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SuperStatLine("Batch Compression Ratio", String.format(Locale.US, "%.2fx pts/event", state.batchCompressionRatio))
            SuperStatLine("Touch Down Activation (P_down)", "${state.initialTouchActivation4096} / 4096")
            SuperStatLine("Lift-Off Release Force (P_up)", "${state.lastLiftOffPressure4096} / 4096")
            SuperStatLine("Last Approach Hover Z", String.format(Locale.US, "%.3f", state.lastApproachHoverDist))
        }
    }
}

@Composable
fun BatchedSubFrameBurstCard(
    points: List<BatchedSubFramePoint>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f))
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
                    text = "Sub-Frame Batched Burst Inspector",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(text = "${points.size} pts", color = MaterialTheme.colorScheme.secondary, compact = true)
            }

            if (points.isEmpty()) {
                Text(
                    text = "Swipe fast across a pad to inspect Android historical sub-frame digitizer batches.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                points.take(8).forEach { pt ->
                    Text(
                        text = String.format(
                            Locale.US,
                            "#%02d  Δt=%.2fms  Δ(%.1f, %.1f)px  P=%d",
                            pt.index,
                            pt.dtMs,
                            pt.dx,
                            pt.dy,
                            pt.pressure4096
                        ),
                        style = MonoMetricStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun HardwareSensorMatrixCard(
    sensors: List<HardwareSensorInfo>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f))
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
                    text = "Full Hardware Sensor Matrix",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(text = "${sensors.size} sensors", color = MaterialTheme.colorScheme.primary, compact = true)
            }

            if (sensors.isEmpty()) {
                Text(
                    text = "No hardware sensors reported by SensorManager.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                sensors.take(18).forEach { s ->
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
                                    text = s.typeLabel,
                                    style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = s.vendor.take(18),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = s.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Range: %.2f  Res: %.4f  MinDelay: %dµs  %.2fmA",
                                    s.maxRange,
                                    s.resolution,
                                    s.minDelayUs,
                                    s.powerMa
                                ),
                                style = MonoMetricStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuperStatLine(label: String, value: String) {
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
            style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
