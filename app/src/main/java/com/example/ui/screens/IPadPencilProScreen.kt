package com.example.ui.screens

import android.view.MotionEvent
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IPadPencilProState
import com.example.data.model.IPadPencilTool
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Dedicated iPad Pencil Pro & M2/M4 Hover Diagnostics Mode:
 * 1) Hover & Distance Preview (0-12mm magnification reticle & cast azimuth shadow)
 * 2) Squeeze Radial Palette, 360° Barrel Roll Dial & Double-Tap Pen<->Eraser Switcher
 * 3) Haptic Feedback Trigger Engine (Detent, Squeeze, Align Snap, Tool Switch)
 * 4) Predicted vs. Actual Touch Trajectory Overlay
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IPadPencilProScreen(
    state: IPadPencilProState,
    currentSample: StylusTelemetrySample,
    onMotionEvent: (MotionEvent, Float, Float) -> Unit,
    onSimulateSqueeze: () -> Unit,
    onSimulateDoubleTap: () -> Unit,
    onRotateBarrelRoll: (Float) -> Unit,
    onSelectTool: (IPadPencilTool) -> Unit,
    onTriggerHaptic: (pattern: String, durationMs: Int) -> Unit,
    onResetTest: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val haptics = LocalHapticFeedback.current

    var padW by remember { mutableFloatStateOf(0f) }
    var padH by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("ipad_pencil_pro_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "iPad Pencil Pro & M2/M4 Hover Lab",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Hover Distance Preview • Squeeze / Barrel Roll / Double-Tap • Haptics • Predicted vs. Actual Overlay",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(text = state.activeTool.label, color = VioletTilt)
        }

        // 1. Hover & Distance Preview (M2/M4 iPads & Pencil Pro)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, primary.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ipad_hover_preview_card")
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            listOf(primary.copy(alpha = 0.10f), VioletTilt.copy(alpha = 0.08f))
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
                    Text(
                        text = "1. Hover & Distance Preview (M2/M4 & Pencil Pro)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusBadge(
                        text = String.format(Locale.US, "%.2f / 12mm", state.hoverDistanceMm),
                        color = if (state.hoverPreviewActive) secondary else primary
                    )
                }

                LinearProgressIndicator(
                    progress = { (state.hoverDistanceMm / 12f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("HOVER Z", String.format(Locale.US, "%.2fmm", state.hoverDistanceMm), primary),
                        CockpitCellData("MAX Z", String.format(Locale.US, "%.2fmm", state.maxHoverDistanceMm), secondary),
                        CockpitCellData("MAGNIFY", String.format(Locale.US, "%.2fx", state.hoverMagnifyScale), VioletTilt),
                        CockpitCellData("STABLE", String.format(Locale.US, "%.0f%%", state.hoverStabilityPct), tertiary)
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(8.dp)
                )

                // Hover Reticle & Azimuth Shadow Preview Strip
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.52f
                        val azRad = Math.toRadians(currentSample.orientationDeg.toDouble() - 90.0)
                        val shadowDist = (state.hoverDistanceMm * 2.2f + currentSample.tiltDeg * 0.4f).coerceIn(4f, 36f)
                        val shadowPos = Offset(
                            cx + (cos(azRad) * shadowDist).toFloat(),
                            cy + (sin(azRad) * shadowDist).toFloat()
                        )
                        drawLine(
                            color = outline.copy(alpha = 0.45f),
                            start = Offset(cx, cy),
                            end = shadowPos,
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val reticleR = (14f + state.hoverDistanceMm * 1.8f).dp.toPx().coerceAtMost(size.height * 0.42f)
                        drawCircle(
                            color = VioletTilt.copy(alpha = 0.35f),
                            radius = reticleR,
                            center = Offset(cx, cy),
                            style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                        )
                        drawCircle(
                            color = if (state.hoverPreviewActive) secondary else primary,
                            radius = (5f * state.hoverMagnifyScale).dp.toPx().coerceAtMost(14.dp.toPx()),
                            center = Offset(cx, cy)
                        )
                    }
                }
            }
        }

        // 2. Squeeze, Barrel Roll & Double-Tap Tester
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, VioletTilt.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ipad_squeeze_barrel_card")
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
                        text = "2. Squeeze, Barrel Roll & Double-Tap Tester",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusBadge(
                        text = String.format(Locale.US, "ROLL %.0f°", state.barrelRollDeg),
                        color = VioletTilt
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Barrel Roll 360° Gyroscope Dial
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(96.dp)
                            .testTag("ipad_barrel_roll_dial")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = min(size.width, size.height) * 0.38f
                            val c = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(outline.copy(alpha = 0.4f), radius = r, center = c, style = Stroke(2.dp.toPx()))
                            val rad = Math.toRadians(state.barrelRollDeg.toDouble() - 90.0)
                            val tip = Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat())
                            drawLine(VioletTilt, start = c, end = tip, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(secondary, radius = 4.5.dp.toPx(), center = tip)
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModeTelemetryMatrixRow(
                            cells = listOf(
                                CockpitCellData("SQUEEZE", "${state.squeezeCount}", primary),
                                CockpitCellData("2x TAP", "${state.doubleTapCount}", secondary),
                                CockpitCellData("ROLL Σ", "${state.totalBarrelRotationDeg.toInt()}°", VioletTilt)
                            ),
                            accentColor = VioletTilt,
                            shape = RoundedCornerShape(8.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRotateBarrelRoll(45f) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ipad_sim_barrel_button")
                            ) {
                                Icon(Icons.Filled.RotateRight, contentDescription = "Rotate Barrel 45 degrees", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Roll +45°")
                            }
                            Button(
                                onClick = onSimulateSqueeze,
                                colors = ButtonDefaults.buttonColors(containerColor = VioletTilt),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ipad_sim_squeeze_button")
                            ) {
                                Icon(Icons.Filled.TouchApp, contentDescription = "Simulate Pencil Squeeze", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (state.paletteExpanded) "Close Palette" else "Squeeze")
                            }
                            OutlinedButton(
                                onClick = onSimulateDoubleTap,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ipad_sim_double_tap_button")
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = "Simulate Pencil Double Tap", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Double-Tap")
                            }
                        }
                    }
                }

                // Inline Squeeze Tool Palette
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IPadPencilTool.entries.forEach { tool ->
                        val active = state.activeTool == tool
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) secondary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) secondary else outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectTool(tool) }
                                .testTag("ipad_tool_${tool.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Brush,
                                    contentDescription = tool.label,
                                    tint = if (active) secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tool.label,
                                    style = MonoMetricStyle.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) secondary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Haptic Feedback Trigger (Pencil Pro)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, tertiary.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ipad_haptic_trigger_card")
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Vibration, contentDescription = "Haptic Trigger", tint = tertiary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "3. Haptic Feedback Trigger (Pencil Pro)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusBadge(text = "${state.hapticPulseCount} PULSES", color = tertiary)
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("PATTERN", state.lastHapticPattern, tertiary),
                        CockpitCellData("PULSES", "${state.hapticPulseCount}", primary),
                        CockpitCellData("WIDTH", "${state.lastHapticStrengthMs} ms", secondary)
                    ),
                    accentColor = tertiary,
                    shape = RoundedCornerShape(8.dp)
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTriggerHaptic("DETENT_TICK", 14)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ipad_haptic_detent_button")
                    ) { Text("Detent Tick") }

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTriggerHaptic("SQUEEZE_PULSE", 28)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletTilt),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ipad_haptic_squeeze_button")
                    ) { Text("Squeeze Pulse") }

                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTriggerHaptic("ALIGN_SNAP", 20)
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ipad_haptic_snap_button")
                    ) { Text("Align Snap") }

                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTriggerHaptic("TOOL_SWITCH", 18)
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ipad_haptic_tool_button")
                    ) { Text("Tool Switch") }
                }
            }
        }

        // 4. Predicted vs. Actual Touch Overlay Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, secondary.copy(alpha = 0.72f)),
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
                    Text(
                        text = "4. Predicted vs. Actual Touch Overlay",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = String.format(Locale.US, "ERR %.1fpx", state.meanPredictionErrorPx),
                        color = secondary
                    )
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("MEAN ERR", String.format(Locale.US, "%.2fpx", state.meanPredictionErrorPx), secondary),
                        CockpitCellData("LAST ERR", String.format(Locale.US, "%.2fpx", state.lastPredictionErrorPx), primary),
                        CockpitCellData("LEAD", String.format(Locale.US, "%.2fms", state.predictedLeadMs), VioletTilt),
                        CockpitCellData("STROKES", "${state.strokeCount}", tertiary)
                    ),
                    accentColor = secondary,
                    shape = RoundedCornerShape(8.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged { sz ->
                            padW = sz.width.toFloat()
                            padH = sz.height.toFloat()
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 28.dp.toPx()
                        var gx = step
                        while (gx < size.width) {
                            drawLine(outline.copy(alpha = 0.16f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                            gx += step
                        }
                        var gy = step
                        while (gy < size.height) {
                            drawLine(outline.copy(alpha = 0.16f), Offset(0f, gy), Offset(size.width, gy), 1f)
                            gy += step
                        }

                        val pts = state.trajectoryPoints
                        if (pts.size >= 2) {
                            val actualPath = Path()
                            val predPath = Path()
                            pts.forEachIndexed { idx, p ->
                                val ax = p.actualX.coerceIn(0f, size.width)
                                val ay = p.actualY.coerceIn(0f, size.height)
                                val px = p.predictedX.coerceIn(0f, size.width)
                                val py = p.predictedY.coerceIn(0f, size.height)
                                if (idx == 0) {
                                    actualPath.moveTo(ax, ay)
                                    predPath.moveTo(px, py)
                                } else {
                                    actualPath.lineTo(ax, ay)
                                    predPath.lineTo(px, py)
                                }
                                if (idx % 3 == 0) {
                                    drawLine(
                                        color = tertiary.copy(alpha = 0.65f),
                                        start = Offset(ax, ay),
                                        end = Offset(px, py),
                                        strokeWidth = 1.4.dp.toPx()
                                    )
                                }
                            }
                            drawPath(
                                path = predPath,
                                color = VioletTilt,
                                style = Stroke(
                                    width = 2.4.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 6f)),
                                    cap = StrokeCap.Round
                                )
                            )
                            drawPath(
                                path = actualPath,
                                color = secondary,
                                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }

                    if (state.trajectoryPoints.isEmpty()) {
                        Text(
                            text = "Hover & stroke S Pen here to plot Predicted (violet) vs Actual (green) trajectory",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp)
                        )
                    }

                    RawStylusCaptureOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("ipad_prediction_pad"),
                        onMotionEvent = { ev -> onMotionEvent(ev, padW, padH) }
                    )
                }
            }
        }

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onResetTest,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ipad_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset iPad Pencil Lab", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Lab")
            }
            Button(
                onClick = onSaveReport,
                colors = ButtonDefaults.buttonColors(containerColor = VioletTilt),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ipad_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = "Save iPad Pencil Lab Report", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Report")
            }
        }
    }
}
