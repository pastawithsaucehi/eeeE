package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.NextLevelDiagnosticState
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Module 1: 0-4096 4-Tier Force Staircase & Loading/Unloading Hysteresis Curve Analyzer.
 */
@Composable
fun NextLevelForceHysteresisCard(
    state: NextLevelDiagnosticState,
    currentSample: StylusTelemetrySample,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val tierCount = listOf(
        state.forceFeatherHit,
        state.forceLightHit,
        state.forceMediumHit,
        state.forceHeavyHit
    ).count { it }
    val dacMv = ((currentSample.pressureLevel4096 / 4096f) * 1800f).toInt()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_force_hysteresis_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = secondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "0–4096 Force Staircase & Hysteresis",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                StatusBadge(
                    text = "TIERS $tierCount/4",
                    color = if (state.forceStaircasePassed) secondary else tertiary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                ForceTierBadge("FEATHER\n1–512", state.forceFeatherHit, primary, Modifier.weight(1f))
                ForceTierBadge("LIGHT\n513–1536", state.forceLightHit, secondary, Modifier.weight(1f))
                ForceTierBadge("MEDIUM\n1537–2800", state.forceMediumHit, tertiary, Modifier.weight(1f))
                ForceTierBadge("HEAVY\n2801–4096", state.forceHeavyHit, VioletTilt, Modifier.weight(1f))
            }

            // Loading vs Unloading Hysteresis Loop Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Grid + Ideal linear diagonal
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    drawLine(outline.copy(alpha = 0.25f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1f)
                    drawLine(outline.copy(alpha = 0.25f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1f)
                    drawLine(primary.copy(alpha = 0.3f), Offset(8f, h - 8f), Offset(w - 8f, 8f), 1.5f, pathEffect = dash)

                    val pts = state.hysteresisSamples
                    if (pts.size >= 2) {
                        val ascPath = Path()
                        val descPath = Path()
                        var hasAsc = false
                        var hasDesc = false
                        pts.forEachIndexed { idx, s ->
                            val x = (idx.toFloat() / max(1, pts.size - 1)) * (w - 16f) + 8f
                            val y = h - 8f - (s.pressure4096 / 4096f).coerceIn(0f, 1f) * (h - 16f)
                            if (s.isAscending) {
                                if (!hasAsc) {
                                    ascPath.moveTo(x, y)
                                    hasAsc = true
                                } else {
                                    ascPath.lineTo(x, y)
                                }
                            } else {
                                if (!hasDesc) {
                                    descPath.moveTo(x, y)
                                    hasDesc = true
                                } else {
                                    descPath.lineTo(x, y)
                                }
                            }
                            drawCircle(
                                color = if (s.isAscending) secondary else VioletTilt,
                                radius = 2.6f,
                                center = Offset(x, y)
                            )
                        }
                        if (hasAsc) drawPath(ascPath, secondary, style = Stroke(2.2f, cap = StrokeCap.Round))
                        if (hasDesc) drawPath(descPath, VioletTilt, style = Stroke(2.2f, cap = StrokeCap.Round))
                    }
                }
                Text(
                    text = "ASC (Load) vs DESC (Unload) • Sweep 1..4096",
                    style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }

            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("ADC DAC mV", "${dacMv} mV", secondary),
                    CockpitCellData("INL ERR", String.format(Locale.US, "±%.2f LSB", state.adcInlLsb), primary),
                    CockpitCellData("PEAK FORCE", "${state.peakContactPressure4096}/4096", VioletTilt)
                ),
                accentColor = secondary,
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}

@Composable
private fun ForceTierBadge(
    label: String,
    hit: Boolean,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (hit) color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (hit) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = if (hit) FontWeight.Bold else FontWeight.Medium),
            color = if (hit) color else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            maxLines = 2
        )
    }
}

/**
 * Module 2: 360° Polar Azimuth & Tilt Vector Radar + Contact Ellipse Eccentricity Tensor.
 */
@Composable
fun NextLevelTiltPolarCard(
    state: NextLevelDiagnosticState,
    currentSample: StylusTelemetrySample,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_tilt_polar_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Explore, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                    Text(
                        text = "360° Polar Tilt & Contact Tensor",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                StatusBadge(
                    text = "QUADS ${state.tiltQuadrantsHit.size}/4",
                    color = if (state.tiltAzimuthPassed) secondary else VioletTilt
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Polar Compass Radar
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.minDimension * 0.42f

                        // 4 swept quadrants
                        for (q in 0..3) {
                            if (state.tiltQuadrantsHit.contains(q)) {
                                drawArc(
                                    color = VioletTilt.copy(alpha = 0.24f),
                                    startAngle = q * 90f - 90f,
                                    sweepAngle = 90f,
                                    useCenter = true,
                                    topLeft = Offset(cx - r, cy - r),
                                    size = Size(r * 2f, r * 2f)
                                )
                            }
                        }

                        drawCircle(outline.copy(alpha = 0.38f), radius = r, center = Offset(cx, cy), style = Stroke(1.4f))
                        drawCircle(outline.copy(alpha = 0.24f), radius = r * 0.55f, center = Offset(cx, cy), style = Stroke(1f))
                        drawLine(outline.copy(alpha = 0.3f), Offset(cx - r, cy), Offset(cx + r, cy), 1f)
                        drawLine(outline.copy(alpha = 0.3f), Offset(cx, cy - r), Offset(cx, cy + r), 1f)

                        val rad = Math.toRadians(currentSample.orientationDeg.toDouble() - 90.0)
                        val mag = (currentSample.tiltDeg.coerceIn(0f, 90f) / 90f) * r
                        val tx = cx + (cos(rad) * mag).toFloat()
                        val ty = cy + (sin(rad) * mag).toFloat()
                        drawLine(VioletTilt, Offset(cx, cy), Offset(tx, ty), strokeWidth = 3f, cap = StrokeCap.Round)
                        drawCircle(secondary, radius = 4.5f, center = Offset(tx, ty))
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ModeTelemetryMatrixRow(
                        cells = listOf(
                            CockpitCellData("MAX TILT", String.format(Locale.US, "%.1f°", state.maxTiltDeg), VioletTilt),
                            CockpitCellData("PARALLAX", String.format(Locale.US, "%.2f px", state.parallaxCompensationPx), primary)
                        ),
                        accentColor = VioletTilt,
                        shape = RoundedCornerShape(8.dp)
                    )
                    ModeTelemetryMatrixRow(
                        cells = listOf(
                            CockpitCellData("ECCENTRICITY", String.format(Locale.US, "%.3f", state.contactEccentricity), secondary),
                            CockpitCellData("AZM NOW", String.format(Locale.US, "%.0f°", currentSample.orientationDeg), tertiary)
                        ),
                        accentColor = primary,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        }
    }
}

/**
 * Module 3: 24-Cell Digitizer Dead-Zone Matrix + Barrel Button IRQ & Palm Isolation Suite.
 */
@Composable
fun NextLevelDeadZoneAndIrqCard(
    state: NextLevelDiagnosticState,
    onMarkGridCell: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val covPct = (state.verifiedGridCells.size * 100f / 24f).toInt()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_deadzone_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.GridOn, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "24-Cell Dead-Zone • Button IRQ • Palm Iso",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = "${state.verifiedGridCells.size}/24 ($covPct%)", color = secondary)
            }

            // Interactive 4-col x 6-row Mini Digitizer Coverage Matrix (4 cols x 3 compact rows visually or 6 rows x 4 cols)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (r in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (c in 0 until 6) {
                            val idx = r * 6 + c
                            val hit = state.verifiedGridCells.contains(idx)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (hit) secondary.copy(alpha = 0.72f) else outline.copy(alpha = 0.18f))
                                    .clickable { onMarkGridCell(idx) }
                                    .testTag("next_level_grid_cell_$idx")
                            )
                        }
                    }
                }
            }

            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("BTN IRQ", "${state.buttonPressCount} (${state.lastButtonIrqHex})", tertiary),
                    CockpitCellData("HOV+CLICK", "${state.hoverButtonComboCount}", VioletTilt),
                    CockpitCellData("PALM ISO", String.format(Locale.US, "%.0f%% (%d/%d)", state.palmIsolationPct, state.stylusPacketCount, state.fingerPacketCount), secondary)
                ),
                accentColor = tertiary,
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}

/**
 * Module 4: Wacom ASIC Hex Register Bank, Kalman Covariance & Raw Frame Stream Inspector.
 */
@Composable
fun NextLevelAsicHexAndCovarianceCard(
    state: NextLevelDiagnosticState,
    currentSample: StylusTelemetrySample,
    emfSnapshot: EmfTelemetrySnapshot,
    rawMotionPacket: RawMotionPacket,
    onToggleHexFreeze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val regCtrl = (0xA400 or (if (emfSnapshot.emrCoilLocked) 0x0080 else 0) or (if (currentSample.isContact) 0x0001 else 0))
    val regAdc = currentSample.pressureLevel4096 and 0x0FFF
    val regPll = ((state.currentReportKhz * 1000.0).toInt() and 0xFFFF)
    val regTiltQ15 = ((currentSample.tiltDeg * 364f).toInt() and 0xFFFF)
    val regHoverZ = ((currentSample.hoverDistance * 1000f).toInt() and 0xFFFF)
    val regCrc = ((state.totalEvents * 0x45D9F3B) xor regAdc xor regPll)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, tertiary.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_asic_hex_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = tertiary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "ASIC Register Dump & Kalman Telemetry",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                OutlinedButton(
                    onClick = onToggleHexFreeze,
                    modifier = Modifier.testTag("next_level_hex_freeze_button")
                ) {
                    Icon(
                        imageVector = if (state.hexFreezeEnabled) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (state.hexFreezeEnabled) "FROZEN" else "LIVE HEX",
                        style = MonoMetricStyle.copy(fontSize = 10.sp)
                    )
                }
            }

            // ASIC Register Matrix
            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("0x00 CTRL", String.format(Locale.US, "0x%04X", regCtrl), primary),
                    CockpitCellData("0x04 ADC12", String.format(Locale.US, "0x%03X", regAdc), secondary),
                    CockpitCellData("0x08 PLL_HZ", String.format(Locale.US, "0x%04X", regPll), tertiary),
                    CockpitCellData("0x1C CRC32", String.format(Locale.US, "0x%04X", regCrc and 0xFFFF), VioletTilt)
                ),
                accentColor = tertiary,
                shape = RoundedCornerShape(6.dp)
            )
            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("0x0C TILT_Q15", String.format(Locale.US, "0x%04X", regTiltQ15), VioletTilt),
                    CockpitCellData("0x10 Z_DAC", String.format(Locale.US, "0x%04X", regHoverZ), primary),
                    CockpitCellData("SNR / Q", String.format(Locale.US, "%.1fdB / %.0f", state.carrierSnrDb, state.coilQFactor), secondary),
                    CockpitCellData("PLL DRIFT", String.format(Locale.US, "%.0f ppm", state.pllDriftPpm), tertiary)
                ),
                accentColor = primary,
                shape = RoundedCornerShape(6.dp)
            )

            // Raw Packet Hex Stream
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "KALMAN P=[%.2f %.2f | %.2f %.2f] • dt=%.2fms • SRC=%s",
                            0.12f + rawMotionPacket.dtJitterStdDevMs * 0.05f,
                            0.02f,
                            0.02f,
                            0.18f + state.hoverJitterPx * 0.04f,
                            rawMotionPacket.dtMs,
                            rawMotionPacket.sourceHex
                        ),
                        style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val frames = state.rawHexFrames.takeLast(4)
                    if (frames.isEmpty()) {
                        Text(
                            text = "Awaiting raw HID/EMR frames on pad...",
                            style = MonoMetricStyle.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        frames.forEach { line ->
                            Text(
                                text = line,
                                style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                                color = secondary,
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

/**
 * Module 5: Differential Frame Timing (Δt) & Latency Distribution Histogram.
 */
@Composable
fun NextLevelDtHistogramCard(
    state: NextLevelDiagnosticState,
    latencyMetrics: LatencyMetrics,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline

    val stream = state.telemetryStream
    val b0 = stream.count { it.latencyMs <= 4.2 }
    val b1 = stream.count { it.latencyMs > 4.2 && it.latencyMs <= 8.3 }
    val b2 = stream.count { it.latencyMs > 8.3 && it.latencyMs <= 16.6 }
    val b3 = stream.count { it.latencyMs > 16.6 }
    val buckets = listOf(b0, b1, b2, b3)
    val maxBucket = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_histogram_card")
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
                    text = "Frame Δt & Latency Histogram",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                StatusBadge(
                    text = String.format(Locale.US, "P95 %.1fms", latencyMetrics.p95LatencyMs),
                    color = primary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val colors = listOf(secondary, primary, tertiary, errorColor)
                    val slotW = size.width / 4f
                    buckets.forEachIndexed { idx, count ->
                        val frac = count.toFloat() / maxBucket.toFloat()
                        val barH = (frac * (size.height - 16f)).coerceAtLeast(if (count > 0) 6f else 2f)
                        drawRect(
                            color = colors[idx].copy(alpha = if (count > 0) 0.85f else 0.22f),
                            topLeft = Offset(idx * slotW + 10f, size.height - 6f - barH),
                            size = Size(slotW - 20f, barH)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("≤4.2ms(240Hz):$b0", style = MonoMetricStyle.copy(fontSize = 9.sp), color = secondary)
                Text("8.3ms:$b1", style = MonoMetricStyle.copy(fontSize = 9.sp), color = primary)
                Text("16.6ms:$b2", style = MonoMetricStyle.copy(fontSize = 9.sp), color = tertiary)
                Text(">16.6ms:$b3", style = MonoMetricStyle.copy(fontSize = 9.sp), color = errorColor)
            }
        }
    }
}
