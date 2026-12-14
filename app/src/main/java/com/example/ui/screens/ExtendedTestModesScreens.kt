package com.example.ui.screens

import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BurstSpeedTestState
import com.example.data.model.NibTiltTestState
import com.example.data.model.PalmRejectionTestState
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Test 3: Palm Rejection & Multi-Input Isolation Arena.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PalmTestModeScreen(
    palmState: PalmRejectionTestState,
    onMotionEvent: (MotionEvent) -> Unit,
    onToggleStrictGuard: () -> Unit,
    onResetTest: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("palm_test_mode_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, tertiary.copy(alpha = 0.78f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(tertiary.copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3. Palm Rejection & Isolation Test",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = "${palmState.isolationScore}%",
                        color = if (palmState.isolationScore >= 85) secondary else tertiary
                    )
                }
                Text(
                    text = palmState.verdict,
                    style = MonoMetricStyle.copy(fontSize = 11.sp),
                    color = primary
                )
                LinearProgressIndicator(
                    progress = { (palmState.isolationScore / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (palmState.strictPalmGuard) secondary else tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("S PEN EVTS", "${palmState.stylusEvents}", primary),
                CockpitCellData("PALM/FING", "${palmState.fingerOrPalmEvents}", tertiary),
                CockpitCellData("DUAL HITS", "${palmState.simultaneousConflicts}", secondary),
                CockpitCellData("PALM LEAK", "${palmState.palmLeakCount}", error)
            ),
            accentColor = tertiary,
            shape = RoundedCornerShape(6.dp)
        )

        // Interactive Palm vs S Pen Pad
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, tertiary.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 28.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }

                    palmState.recentPoints.forEach { pt ->
                        val px = pt.x.coerceIn(0f, size.width)
                        val py = pt.y.coerceIn(0f, size.height)
                        if (pt.isStylus) {
                            drawCircle(secondary, radius = 6.dp.toPx(), center = Offset(px, py))
                            drawCircle(primary, radius = 11.dp.toPx(), center = Offset(px, py), style = Stroke(1.5.dp.toPx()))
                        } else {
                            val r = pt.radiusPx.coerceIn(14f, 54f)
                            drawCircle(
                                color = if (palmState.strictPalmGuard) error.copy(alpha = 0.22f) else tertiary.copy(alpha = 0.25f),
                                radius = r,
                                center = Offset(px, py)
                            )
                            drawCircle(
                                color = if (palmState.strictPalmGuard) error else tertiary,
                                radius = r,
                                center = Offset(px, py),
                                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                            )
                        }
                    }
                }

                Text(
                    text = if (palmState.recentPoints.isEmpty()) {
                        "PALM ISOLATION PAD — Rest palm/finger & write with S Pen simultaneously"
                    } else {
                        "Cyan = S Pen Precision • Dashed Amber/Red = Palm/Finger Contact"
                    },
                    style = MonoMetricStyle.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("palm_test_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onToggleStrictGuard,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("palm_guard_toggle_button")
            ) {
                Icon(
                    if (palmState.strictPalmGuard) Icons.Filled.Shield else Icons.Filled.PanTool,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (palmState.strictPalmGuard) "Palm Guard: ON" else "Dual Detection")
            }
            OutlinedButton(
                onClick = onResetTest,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("palm_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
            OutlinedButton(
                onClick = onSaveReport,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("palm_save_log_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Report")
            }
        }
    }
}

/**
 * Test 4: Nib Wear, Force Hysteresis & 360° Polar Tilt Compass Test.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NibTiltTestModeScreen(
    nibState: NibTiltTestState,
    currentSample: StylusTelemetrySample,
    pressureBuckets: List<Int>,
    onMotionEvent: (MotionEvent) -> Unit,
    onResetTest: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val sectorsLit = nibState.tiltSectors.count { it }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("nib_tilt_test_mode_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, secondary.copy(alpha = 0.78f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(secondary.copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4. Nib Wear & 360° Tilt Compass",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(text = "${nibState.nibHealthScore}/100", color = secondary)
                }
                Text(
                    text = nibState.verdict,
                    style = MonoMetricStyle.copy(fontSize = 11.sp),
                    color = primary
                )
            }
        }

        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("MIN ACT", "${nibState.minActivation4096}", secondary),
                CockpitCellData("PEAK 4096", "${nibState.maxPressure4096}", primary),
                CockpitCellData("HYST GAP", "${nibState.hysteresisGap4096}", tertiary),
                CockpitCellData("SECTORS", "$sectorsLit/12", VioletTilt)
            ),
            accentColor = secondary,
            shape = RoundedCornerShape(6.dp)
        )

        // Interactive 360° Polar Tilt Compass + 16-Zone Force Pad
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, secondary.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val bgColor = MaterialTheme.colorScheme.background
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.34f
                    val cy = h * 0.50f
                    val compassR = (minOf(w * 0.28f, h * 0.42f)).coerceAtLeast(36f)

                    // Draw 12 azimuth wedges (30 deg each)
                    for (sec in 0 until 12) {
                        val lit = nibState.tiltSectors.getOrElse(sec) { false }
                        drawArc(
                            color = if (lit) VioletTilt.copy(alpha = 0.55f) else outline.copy(alpha = 0.16f),
                            startAngle = sec * 30f - 90f,
                            sweepAngle = 26f,
                            useCenter = true,
                            topLeft = Offset(cx - compassR, cy - compassR),
                            size = Size(compassR * 2f, compassR * 2f)
                        )
                    }
                    drawCircle(VioletTilt.copy(alpha = 0.7f), radius = compassR, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                    drawCircle(bgColor, radius = compassR * 0.32f, center = Offset(cx, cy))

                    if (currentSample.tiltDeg > 1f || currentSample.isContact || currentSample.isHovering) {
                        val rad = Math.toRadians(currentSample.orientationDeg.toDouble() - 90.0)
                        val rMag = (currentSample.tiltDeg.coerceIn(10f, 90f) / 90f) * compassR
                        val tx = cx + (cos(rad) * rMag).toFloat()
                        val ty = cy + (sin(rad) * rMag).toFloat()
                        drawLine(primary, Offset(cx, cy), Offset(tx, ty), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(secondary, radius = 4.dp.toPx(), center = Offset(tx, ty))
                    }

                    // Right half: 16-Bin Force Ramp Ladder
                    val ladderLeft = w * 0.64f
                    val ladderW = w * 0.31f
                    val ladderTop = h * 0.12f
                    val ladderH = h * 0.72f
                    val rowH = ladderH / 16f
                    val maxHit = (pressureBuckets.maxOrNull() ?: 1).coerceAtLeast(1)
                    for (b in 0 until 16) {
                        val hits = pressureBuckets.getOrElse(b) { 0 }
                        val y = ladderTop + (15 - b) * rowH
                        drawRect(
                            color = outline.copy(alpha = 0.16f),
                            topLeft = Offset(ladderLeft, y),
                            size = Size(ladderW, (rowH - 2f).coerceAtLeast(2f))
                        )
                        if (hits > 0) {
                            val fillW = (hits.toFloat() / maxHit.toFloat()).coerceIn(0.25f, 1f) * ladderW
                            drawRect(
                                color = if (b >= 12) VioletTilt else secondary,
                                topLeft = Offset(ladderLeft, y),
                                size = Size(fillW, (rowH - 2f).coerceAtLeast(2f))
                            )
                        }
                    }
                }

                Text(
                    text = String.format(
                        Locale.US,
                        "NIB/TILT PAD — Peak Tilt %.0f° • Force Zones %d/16",
                        nibState.peakTiltDeg,
                        nibState.pressureBucketsHit
                    ),
                    style = MonoMetricStyle.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("nib_tilt_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onResetTest,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("nib_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset Nib Test")
            }
            Button(
                onClick = onSaveReport,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("nib_save_log_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Report")
            }
        }
    }
}

/**
 * Test 5: 5-Target Burst Speed & Flick Polling Race Test.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BurstSpeedTestModeScreen(
    burstState: BurstSpeedTestState,
    currentSample: StylusTelemetrySample,
    onMotionEvent: (width: Float, height: Float, event: MotionEvent) -> Unit,
    onStartRace: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var padW by remember { mutableFloatStateOf(0f) }
    var padH by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("burst_speed_mode_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, primary.copy(alpha = 0.8f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(primary.copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "5. Burst Speed & Flick Race",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = if (burstState.finished) "${burstState.speedScore}/100" else "${burstState.targetIndex}/${burstState.totalTargets}",
                        color = if (burstState.finished) secondary else primary
                    )
                }
                Text(
                    text = burstState.verdict,
                    style = MonoMetricStyle.copy(fontSize = 11.sp),
                    color = if (burstState.isRunning) tertiary else primary
                )
                LinearProgressIndicator(
                    progress = { (burstState.targetIndex / burstState.totalTargets.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onStartRace,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("burst_start_button")
                    ) {
                        Icon(
                            if (burstState.isRunning) Icons.Filled.Bolt else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (burstState.finished) "Race Again" else if (burstState.isRunning) "Restart Race" else "Start Burst Race")
                    }
                    OutlinedButton(
                        onClick = onSaveReport,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("burst_save_log_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Report")
                    }
                }
            }
        }

        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("TARGETS", "${burstState.targetIndex}/${burstState.totalTargets}", primary),
                CockpitCellData("AVG ms", String.format(Locale.US, "%.0f", burstState.avgReactionMs), secondary),
                CockpitCellData("BEST ms", String.format(Locale.US, "%.0f", burstState.bestReactionMs), tertiary),
                CockpitCellData("PEAK HZ", String.format(Locale.US, "%.0f", burstState.peakPollingHz), VioletTilt)
            ),
            accentColor = primary,
            shape = RoundedCornerShape(6.dp)
        )

        // Interactive 5-Target Burst Race Arena
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, if (burstState.isRunning) tertiary else primary.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { sz ->
                        padW = sz.width.toFloat()
                        padH = sz.height.toFloat()
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 28.dp.toPx()
                    var x = step
                    while (x < w) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(x, 0f), Offset(x, h), 1f)
                        x += step
                    }
                    var y = step
                    while (y < h) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), 1f)
                        y += step
                    }

                    if (burstState.isRunning) {
                        val tx = burstState.targetNormX * w
                        val ty = burstState.targetNormY * h
                        val ringR = 22.dp.toPx()
                        drawCircle(tertiary.copy(alpha = 0.25f), radius = ringR, center = Offset(tx, ty))
                        drawCircle(tertiary, radius = ringR, center = Offset(tx, ty), style = Stroke(2.5.dp.toPx()))
                        drawCircle(primary, radius = 6.dp.toPx(), center = Offset(tx, ty))
                        drawLine(tertiary, Offset(tx - ringR - 6f, ty), Offset(tx + ringR + 6f, ty), 2f)
                        drawLine(tertiary, Offset(tx, ty - ringR - 6f), Offset(tx, ty + ringR + 6f), 2f)
                    }

                    // Reaction bars at bottom of arena if any recorded
                    if (burstState.reactionTimesMs.isNotEmpty()) {
                        val maxR = (burstState.reactionTimesMs.maxOrNull() ?: 500.0).coerceAtLeast(250.0)
                        val barW = 18.dp.toPx()
                        val gap = 6.dp.toPx()
                        burstState.reactionTimesMs.forEachIndexed { idx, ms ->
                            val bh = ((ms / maxR).toFloat().coerceIn(0.15f, 1f)) * 42.dp.toPx()
                            val bx = 12.dp.toPx() + idx * (barW + gap)
                            drawRoundRect(
                                color = secondary.copy(alpha = 0.8f),
                                topLeft = Offset(bx, h - bh - 10.dp.toPx()),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                        }
                    }

                    if (currentSample.isHovering || currentSample.isContact) {
                        val sx = currentSample.x.coerceIn(0f, w)
                        val sy = currentSample.y.coerceIn(0f, h)
                        drawCircle(primary, radius = 9.dp.toPx(), center = Offset(sx, sy), style = Stroke(2.dp.toPx()))
                    }
                }

                Text(
                    text = if (burstState.isRunning) {
                        "STRIKE TARGET ${burstState.targetIndex + 1}/${burstState.totalTargets}!"
                    } else if (burstState.finished) {
                        String.format(Locale.US, "RACE COMPLETE • Peak Flick %.2f px/ms", burstState.peakFlickVelocityPxMs)
                    } else {
                        "BURST ARENA — Tap Start Race then strike each flashing target"
                    },
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (burstState.isRunning) tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(8.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("burst_test_pad"),
                    onMotionEvent = { ev -> onMotionEvent(padW, padH, ev) }
                )
            }
        }
    }
}
