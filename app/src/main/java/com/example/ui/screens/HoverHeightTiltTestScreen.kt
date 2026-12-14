package com.example.ui.screens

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HoverTiltLabState
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Interactive S Pen Hover Height Detection & 360° Tilt Angle Test Screen.
 * Measures AXIS_DISTANCE, AXIS_TILT, AXIS_ORIENTATION, hover stability, and Z-band coverage
 * while the stylus is hovering above the screen.
 */
@Composable
fun HoverHeightTiltTestScreen(
    state: HoverTiltLabState,
    currentSample: StylusTelemetrySample,
    onMotionEvent: (MotionEvent) -> Unit,
    onResetTest: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val sectorsLit = state.tiltSectorsHit.count { it }
    val statusText = when {
        currentSample.isHovering -> "EMR HOVER"
        currentSample.isContact -> "CONTACT"
        state.hoverEventCount > 0 -> "HOVER MEASURED"
        else -> "READY"
    }
    val statusColor = when {
        currentSample.isHovering -> primary
        currentSample.isContact -> secondary
        state.hoverEventCount > 0 -> VioletTilt
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("hover_height_tilt_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hover Height & Tilt Angle Test",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Hold S Pen above the screen and tilt 0–90° across 360° to measure air-gap Z detection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(text = statusText, color = statusColor)
        }

        // 2. Live Hover Z & Tilt Matrix Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hover_tilt_metrics_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                primary.copy(alpha = 0.08f),
                                MaterialTheme.colorScheme.surface,
                                VioletTilt.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("HOVER Z", String.format(Locale.US, "%.3f", state.currentHoverDist), primary),
                        CockpitCellData("PEAK Z", String.format(Locale.US, "%.3f", state.maxHoverDist), secondary),
                        CockpitCellData("TILT DEG", String.format(Locale.US, "%.1f°", state.currentTiltDeg), VioletTilt),
                        CockpitCellData("AZIMUTH", String.format(Locale.US, "%.0f°", state.currentAzimuthDeg), tertiary)
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(6.dp)
                )
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("Z BANDS", "${state.hoverBandHits.size}/8", primary),
                        CockpitCellData("STABILITY", String.format(Locale.US, "%.0f%%", state.hoverStabilityPct), secondary),
                        CockpitCellData("SECTORS", "$sectorsLit/12", VioletTilt),
                        CockpitCellData("HOVER HZ", String.format(Locale.US, "%.0fHz", state.peakHoverHz), tertiary)
                    ),
                    accentColor = VioletTilt,
                    shape = RoundedCornerShape(6.dp)
                )
            }
        }

        // 3. Interactive Hover Air-Zone & 360° Tilt Reticle Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, primary.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.44f
                    val cy = h * 0.50f
                    val maxR = minOf(w * 0.36f, h * 0.44f).coerceAtLeast(36f)

                    // 4 Concentric hover radar rings
                    listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { frac ->
                        drawCircle(
                            color = primary.copy(alpha = 0.22f),
                            radius = maxR * frac,
                            center = Offset(cx, cy),
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )
                        )
                    }
                    drawLine(outline.copy(alpha = 0.22f), Offset(cx - maxR, cy), Offset(cx + maxR, cy), 1f)
                    drawLine(outline.copy(alpha = 0.22f), Offset(cx, cy - maxR), Offset(cx, cy + maxR), 1f)

                    // Hover air trail dots
                    state.hoverTrail.forEachIndexed { idx, pt ->
                        val px = pt.x.coerceIn(0f, w * 0.85f)
                        val py = pt.y.coerceIn(0f, h)
                        val alpha = ((idx + 1).toFloat() / state.hoverTrail.size.coerceAtLeast(1)) * 0.55f
                        val r = (3f + pt.hoverDist.coerceIn(0f, 1.5f) * 6f).dp.toPx()
                        drawCircle(
                            color = (if (pt.isHovering) primary else secondary).copy(alpha = alpha),
                            radius = r,
                            center = Offset(px, py)
                        )
                    }

                    // Active Stylus Hover Height Reticle + Tilt Azimuth Vector
                    if (currentSample.isHovering || currentSample.isContact || state.sampleCount > 0) {
                        val px = (if (currentSample.x > 0f) currentSample.x else cx).coerceIn(0f, w * 0.85f)
                        val py = (if (currentSample.y > 0f) currentSample.y else cy).coerceIn(0f, h)
                        val reticleR = (14f + state.currentHoverDist.coerceIn(0f, 1.5f) * 20f).dp.toPx()

                        drawCircle(
                            color = statusColor,
                            radius = reticleR,
                            center = Offset(px, py),
                            style = Stroke(width = 2.2.dp.toPx())
                        )

                        // Tilt angle directional needle
                        val tiltMag = (state.currentTiltDeg.coerceIn(4f, 90f) / 90f) * (reticleR + 18.dp.toPx())
                        val rad = Math.toRadians(state.currentAzimuthDeg.toDouble() - 90.0)
                        val tx = px + (cos(rad) * tiltMag).toFloat()
                        val ty = py + (sin(rad) * tiltMag).toFloat()
                        drawLine(
                            color = VioletTilt,
                            start = Offset(px, py),
                            end = Offset(tx, ty),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(VioletTilt, radius = 4.5.dp.toPx(), center = Offset(tx, ty))
                    }

                    // Right-side 8-Band Vertical Hover Z Elevation Meter
                    val ladderX = w * 0.88f
                    val ladderW = w * 0.08f
                    val ladderTop = h * 0.12f
                    val ladderH = h * 0.76f
                    val rungH = (ladderH / 8f) - 4f
                    for (band in 0 until 8) {
                        val y = ladderTop + (7 - band) * (ladderH / 8f)
                        val lit = state.hoverBandHits.contains(band)
                        drawRoundRect(
                            color = if (lit) primary else outline.copy(alpha = 0.22f),
                            topLeft = Offset(ladderX, y),
                            size = Size(ladderW, rungH.coerceAtLeast(3f)),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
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
                            "Z=%.3f (Min %.3f / Max %.3f) • Tilt %.1f° (Peak %.1f°)",
                            state.currentHoverDist,
                            state.minHoverDist,
                            state.maxHoverDist,
                            state.currentTiltDeg,
                            state.peakTiltDeg
                        ),
                        style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Bottom counter badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Hover Pkts: %d • Jitter: %.2f px",
                            state.hoverEventCount,
                            state.hoverJitterPx
                        ),
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (state.sampleCount == 0) {
                    Text(
                        text = "Hover S Pen 1–18mm above this pad & rotate tilt angle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(end = 36.dp)
                    )
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("hover_tilt_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        // 4. Real-Time Dual Waveform Chart (Hover Z & Tilt Angle)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hover_tilt_chart")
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
                        text = "Live Hover Z & Tilt Angle Curves",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusBadge(text = "Hover Z", color = primary)
                        StatusBadge(text = "Tilt 0–90°", color = VioletTilt)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 34.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        if (w <= 0f || h <= 0f) return@Canvas

                        for (r in 0..4) {
                            val y = h * (r / 4f)
                            drawLine(outline.copy(alpha = 0.22f), Offset(0f, y), Offset(w, y), 1f)
                        }

                        val pts = state.recentSamples
                        if (pts.size >= 2) {
                            val maxZ = max(1.2f, state.maxHoverDist * 1.15f)
                            val zPath = Path()
                            val tiltPath = Path()
                            pts.forEachIndexed { idx, s ->
                                val x = (idx.toFloat() / (pts.size - 1).toFloat()) * w
                                val zy = h - ((s.hoverDist / maxZ).coerceIn(0f, 1f) * h)
                                val ty = h - ((s.tiltDeg / 90f).coerceIn(0f, 1f) * h)
                                if (idx == 0) {
                                    zPath.moveTo(x, zy)
                                    tiltPath.moveTo(x, ty)
                                } else {
                                    zPath.lineTo(x, zy)
                                    tiltPath.lineTo(x, ty)
                                }
                            }
                            drawPath(
                                path = tiltPath,
                                color = VioletTilt,
                                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = zPath,
                                color = primary,
                                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                            .height(118.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("90°", style = MonoMetricStyle.copy(fontSize = 8.sp), color = VioletTilt)
                        Text("45°", style = MonoMetricStyle.copy(fontSize = 8.sp), color = primary)
                        Text("0", style = MonoMetricStyle.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (state.recentSamples.size < 2) {
                        Text(
                            text = "Hover & tilt stylus on pad above to stream live Z-height & tilt waveforms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(start = 36.dp, end = 10.dp)
                        )
                    }
                }
            }
        }

        // 5. 360° Azimuth Tilt Rose & 8-Band Z Elevation Coverage Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, VioletTilt.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hover_tilt_rose_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val bgColor = MaterialTheme.colorScheme.background
                Canvas(modifier = Modifier.size(92.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension / 2f - 4.dp.toPx()
                    for (sec in 0 until 12) {
                        val lit = state.tiltSectorsHit.getOrElse(sec) { false }
                        drawArc(
                            color = if (lit) VioletTilt.copy(alpha = 0.6f) else outline.copy(alpha = 0.18f),
                            startAngle = sec * 30f - 90f,
                            sweepAngle = 26f,
                            useCenter = true,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f)
                        )
                    }
                    drawCircle(VioletTilt.copy(alpha = 0.7f), radius = r, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                    drawCircle(bgColor, radius = r * 0.30f, center = Offset(cx, cy))
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "360° Tilt Rose & Z Coverage",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Azimuth Sectors: $sectorsLit / 12  •  Peak Tilt: ${String.format(Locale.US, "%.1f°", state.peakTiltDeg)}",
                        style = MonoMetricStyle.copy(fontSize = 11.sp),
                        color = VioletTilt
                    )
                    Text(
                        text = "Hover Z Bands: ${state.hoverBandHits.size} / 8  •  Stability: ${String.format(Locale.US, "%.0f%%", state.hoverStabilityPct)}",
                        style = MonoMetricStyle.copy(fontSize = 11.sp),
                        color = primary
                    )
                    Text(
                        text = "Lift slowly from glass to ceiling while rotating stylus wrist.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 6. Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onResetTest,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hover_tilt_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset hover height and tilt test", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Stats")
            }
            Button(
                onClick = onSaveReport,
                colors = ButtonDefaults.buttonColors(containerColor = secondary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hover_tilt_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = "Save hover height and tilt report", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Report")
            }
        }
    }
}
