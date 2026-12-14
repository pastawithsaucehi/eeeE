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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveCalibrationWizardState
import com.example.data.model.CalibrationTelemetryState
import com.example.data.model.LatencyMetrics
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.TimedAuditState
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.RealTimeTelemetryVisualizationCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import com.example.ui.viewmodel.HoverPoint
import java.util.Locale

/**
 * Interactive 5-Target Alignment, Corner Tolerance & Force Calibration Wizard (top-level mode, not a setting).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalibratingModeScreen(
    wizardState: ActiveCalibrationWizardState,
    currentSample: StylusTelemetrySample,
    calibrationState: CalibrationTelemetryState,
    onMotionEvent: (MotionEvent) -> Unit,
    onRecordTargetHit: (width: Float, height: Float, hitX: Float, hitY: Float) -> Unit,
    onStartResetWizard: () -> Unit,
    onZeroEmf: () -> Unit,
    onSaveCalibrationReport: () -> Unit,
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
            .testTag("calibrating_mode_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Calibration Header & Progress
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, VioletTilt.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VioletTilt.copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "S Pen Calibration Mode",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = "${wizardState.completionPct.toInt()}% READY",
                        color = if (wizardState.completionPct >= 80f) secondary else VioletTilt
                    )
                }
                Text(
                    text = wizardState.statusLabel,
                    style = MonoMetricStyle.copy(fontSize = 11.sp),
                    color = primary
                )
                LinearProgressIndicator(
                    progress = { (wizardState.completionPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = VioletTilt,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        // Telemetry Readout Strip
        val lockedCount = wizardState.targets.count { it.locked }
        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("TARGETS", "$lockedCount / ${wizardState.targets.size}", secondary),
                CockpitCellData("AVG OFFSET", String.format(Locale.US, "%.1f px", wizardState.avgOffsetPx), primary),
                CockpitCellData("FORCE BINS", "${wizardState.pressureBinsHit}/16", tertiary),
                CockpitCellData("TILT SPAN", String.format(Locale.US, "%.0f°", calibrationState.tiltAzimuthCoverageDeg), VioletTilt)
            ),
            accentColor = VioletTilt,
            shape = RoundedCornerShape(6.dp)
        )

        // Interactive 5-Target Alignment Canvas
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, VioletTilt.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp)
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
                    var gx = step
                    while (gx < w) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += step
                    }
                    var gy = step
                    while (gy < h) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += step
                    }

                    // Draw 5 Crosshair Targets + any recorded hit offset vectors
                    wizardState.targets.forEach { t ->
                        val cx = t.targetNormX * w
                        val cy = t.targetNormY * h
                        val cColor = if (t.locked) secondary else VioletTilt
                        val ringR = 16.dp.toPx()

                        drawCircle(
                            color = cColor.copy(alpha = 0.2f),
                            radius = ringR,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = cColor,
                            radius = ringR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawLine(cColor, Offset(cx - ringR - 4f, cy), Offset(cx + ringR + 4f, cy), 1.5f)
                        drawLine(cColor, Offset(cx, cy - ringR - 4f), Offset(cx, cy + ringR + 4f), 1.5f)

                        if (t.locked && t.hitX != null && t.hitY != null) {
                            val hx = t.hitX.coerceIn(0f, w)
                            val hy = t.hitY.coerceIn(0f, h)
                            drawLine(
                                color = tertiary,
                                start = Offset(cx, cy),
                                end = Offset(hx, hy),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                            )
                            drawCircle(color = tertiary, radius = 4.dp.toPx(), center = Offset(hx, hy))
                        }
                    }

                    // Active live stylus reticle
                    if (currentSample.isHovering || currentSample.isContact) {
                        val sx = currentSample.x.coerceIn(0f, w)
                        val sy = currentSample.y.coerceIn(0f, h)
                        drawCircle(
                            color = primary,
                            radius = 10.dp.toPx(),
                            center = Offset(sx, sy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("calibrate_target_pad"),
                    onMotionEvent = { ev ->
                        onMotionEvent(ev)
                        if (ev.actionMasked == MotionEvent.ACTION_DOWN ||
                            ev.actionMasked == MotionEvent.ACTION_MOVE ||
                            ev.actionMasked == MotionEvent.ACTION_UP
                        ) {
                            onRecordTargetHit(padW, padH, ev.x, ev.y)
                        }
                    }
                )
            }
        }

        // Calibration Actions
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onStartResetWizard,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("calibrate_start_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Recalibrate")
            }
            OutlinedButton(
                onClick = onZeroEmf,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("calibrate_zero_emf_button")
            ) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Zero EMF")
            }
            OutlinedButton(
                onClick = onSaveCalibrationReport,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("calibrate_save_log_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Report")
            }
        }

        // Step-by-step Calibration Checklist
        val steps = listOf(
            Triple("1. Hover Baseline & EMF Zero", wizardState.hoverBaselineVerified, "Hover pen above screen"),
            Triple("2. 5-Point Crosshair Lock", lockedCount == wizardState.targets.size, "$lockedCount/5 targets locked"),
            Triple("3. 0–4096 Force Ramp", wizardState.pressureBinsHit >= 6, "${wizardState.pressureBinsHit}/16 pressure zones"),
            Triple("4. Tilt Azimuth Sweep", wizardState.tiltSectorsHit >= 2, "${wizardState.tiltSectorsHit}/12 sectors")
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                steps.forEach { (title, done, detail) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (done) secondary else outline.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(text = title, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = detail,
                            style = MonoMetricStyle.copy(fontSize = 10.sp),
                            color = if (done) secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Timed 10-Second S Pen Stress Audit Mode (top-level mode, not a setting).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAuditModeScreen(
    auditState: TimedAuditState,
    currentSample: StylusTelemetrySample,
    waveformBuffer: List<StylusTelemetrySample> = emptyList(),
    hoverTrail: List<HoverPoint> = emptyList(),
    latencyMetrics: LatencyMetrics = LatencyMetrics(),
    onMotionEvent: (MotionEvent) -> Unit,
    onStartAudit: () -> Unit,
    onStopAudit: () -> Unit,
    onSaveAuditReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val progress = if (auditState.totalDurationSec > 0) {
        ((auditState.totalDurationSec - auditState.remainingSec).toFloat() / auditState.totalDurationSec.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("quick_audit_mode_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.5.dp,
                when {
                    auditState.isRunning -> tertiary
                    auditState.finished && auditState.overallScore >= 80 -> secondary
                    else -> primary.copy(alpha = 0.7f)
                }
            ),
            modifier = Modifier.fillMaxWidth()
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
                    Column {
                        Text(
                            text = "10-Second S Pen Audit Mode",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (auditState.isRunning) {
                                "Time remaining: ${auditState.remainingSec}s — draw, hover & click button!"
                            } else if (auditState.finished) {
                                "Final Audit Score: ${auditState.overallScore}/100"
                            } else {
                                "Tap Start and test drawing, hover & pressure for 10s"
                            },
                            style = MonoMetricStyle.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge(
                        text = if (auditState.isRunning) "${auditState.remainingSec}s" else auditState.verdict,
                        color = when {
                            auditState.isRunning -> tertiary
                            auditState.finished && auditState.overallScore >= 80 -> secondary
                            else -> primary
                        }
                    )
                }

                LinearProgressIndicator(
                    progress = { if (auditState.isRunning) progress else if (auditState.finished) 1f else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (auditState.isRunning) tertiary else secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!auditState.isRunning) {
                        Button(
                            onClick = onStartAudit,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("audit_start_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (auditState.finished) "Run Again" else "Start 10s Audit")
                        }
                    } else {
                        Button(
                            onClick = onStopAudit,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("audit_stop_button")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Finish Now")
                        }
                    }

                    OutlinedButton(
                        onClick = onSaveAuditReport,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("audit_save_log_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Audit Log")
                    }
                }
            }
        }

        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("SAMPLES", "${auditState.sampleCount}", primary),
                CockpitCellData("AVG LAT", String.format(Locale.US, "%.1fms", auditState.avgLatencyMs), secondary),
                CockpitCellData("PEAK HZ", String.format(Locale.US, "%.0fHz", auditState.peakHz), tertiary),
                CockpitCellData("FORCE", "${auditState.pressureBinsHit}/16", VioletTilt)
            ),
            accentColor = if (auditState.isRunning) tertiary else primary,
            shape = RoundedCornerShape(6.dp)
        )

        // Interactive Audit Touch & Hover Surface
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                1.5.dp,
                if (auditState.isRunning) tertiary else outline.copy(alpha = 0.65f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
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
                    if (currentSample.isHovering || currentSample.isContact) {
                        val cx = currentSample.x.coerceIn(0f, size.width)
                        val cy = currentSample.y.coerceIn(0f, size.height)
                        val c = if (currentSample.isHovering) primary else secondary
                        drawCircle(c, radius = (10f + currentSample.pressure * 18f).dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                    }
                }
                Text(
                    text = if (auditState.isRunning) {
                        "AUDIT ACTIVE — Sweep pressure, hover & corners (${auditState.sampleCount} pkts)"
                    } else {
                        "AUDIT CAPTURE PAD — Press Start then draw & hover here"
                    },
                    style = MonoMetricStyle.copy(fontSize = 11.sp),
                    color = if (auditState.isRunning) tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(12.dp)
                )
                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("audit_touch_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("audit_realtime_telemetry_card")
        ) {
            RealTimeTelemetryVisualizationCard(
                currentSample = currentSample,
                waveformBuffer = waveformBuffer,
                hoverTrail = hoverTrail,
                latencyMetrics = latencyMetrics,
                title = "Audit Session Live Telemetry",
                compactMode = true
            )
        }

        // Live Feature Detection Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Hover Z" to auditState.hoverDetected,
                "Tilt Axis" to auditState.tiltDetected,
                "Button / Key" to auditState.buttonDetected
            ).forEach { (label, hit) ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (hit) secondary else outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hit) "$label: OK" else "$label: —",
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (hit) secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
