package com.example.ui.screens

import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PressureCurveLabState
import com.example.data.model.PressureCurvePreset
import com.example.data.model.StylusTelemetrySample
import com.example.hardware.ProLabsEngine
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PressureCurveLabScreen(
    state: PressureCurveLabState,
    currentSample: StylusTelemetrySample,
    onSelectPreset: (PressureCurvePreset) -> Unit,
    onUpdateControl: (Int, Float) -> Unit,
    onToggleSyncToCanvas: () -> Unit,
    onMotionEvent: (MotionEvent, Float, Float) -> Unit,
    onClearStrokes: () -> Unit,
    onResetCurve: () -> Unit,
    onSaveProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var padW by remember { mutableFloatStateOf(1f) }
    var padH by remember { mutableFloatStateOf(1f) }
    var editorW by remember { mutableFloatStateOf(1f) }
    var editorH by remember { mutableFloatStateOf(1f) }

    val feelDescription = when (state.preset) {
        PressureCurvePreset.LINEAR -> "Exact 1:1 response: half finger force draws half-thickness ink."
        PressureCurvePreset.SOFT_TOUCH -> "Easy Thick Ink: even very light S Pen touches create rich, bold lines."
        PressureCurvePreset.FIRM_PRO -> "Precision Control: keeps hairlines crisp until you press firmly."
        PressureCurvePreset.CALLIGRAPHY_S -> "Brush S-Curve: gentle thin start, snaps thick in mid-stroke."
        PressureCurvePreset.CUSTOM -> "Custom Curve: adjusted manually for your hand pressure preference."
    }

    val previewRaw = if (state.lastRawPressure > 0.01f) state.lastRawPressure else 0.50f
    val previewMapped = if (state.lastRawPressure > 0.01f) {
        state.lastMappedPressure
    } else {
        ProLabsEngine.evaluatePressureCurve(0.50f, state)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag("pressure_curve_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Crystal-Clear Plain-English Guide Banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VioletTilt.copy(alpha = 0.11f),
            border = BorderStroke(1.dp, VioletTilt.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pressure_curve_explain_banner")
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "What this does: Controls how hard you press vs. how thick your line draws.",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = feelDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Live Telemetry + Header
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, primary.copy(alpha = 0.72f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.surface,
                                VioletTilt.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Custom Pressure Curve Designer",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Pick a preset, tap/drag dots, or use - / + buttons below",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusBadge(text = state.preset.label.uppercase(), color = primary, compact = true)
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("HAND PRESS", "${state.lastRaw4096}", primary),
                        CockpitCellData("INK OUTPUT", "${state.lastMapped4096}", secondary),
                        CockpitCellData("CURVE GAIN", String.format(Locale.US, "%.2f", state.gammaApprox), VioletTilt),
                        CockpitCellData("MID 50%", "${(state.p2Y * 100f).toInt()}%", tertiary)
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        // 3. Before -> After Side-by-Side Ink Width Visual Preview
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, secondary.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pressure_curve_preview_card")
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = if (state.lastRawPressure > 0.01f) "LIVE PRESS PREVIEW" else "50% TEST FORCE PREVIEW",
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = secondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Your Hand Force", style = MaterialTheme.typography.labelSmall)
                        Text("${(previewRaw * 100f).toInt()}%", style = MonoMetricStyle.copy(fontSize = 10.sp), color = primary)
                    }
                    LinearProgressIndicator(
                        progress = { previewRaw.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                        color = primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Resulting Ink Size", style = MaterialTheme.typography.labelSmall)
                        Text("${(previewMapped * 100f).toInt()}%", style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = secondary)
                    }
                    LinearProgressIndicator(
                        progress = { previewMapped.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                        color = secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                // Live Nib Dot Diameter Indicator
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .testTag("pressure_curve_nib_preview"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rawR = (4.dp.toPx() + previewRaw * 18.dp.toPx())
                        val mappedR = (4.dp.toPx() + previewMapped * 18.dp.toPx())
                        drawCircle(
                            color = primary.copy(alpha = 0.38f),
                            radius = rawR,
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawCircle(
                            color = secondary.copy(alpha = 0.85f),
                            radius = mappedR,
                            center = center
                        )
                    }
                }
            }
        }

        // 4. Feel Presets
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PressureCurvePreset.entries.forEach { preset ->
                val selected = state.preset == preset
                val accent = when (preset) {
                    PressureCurvePreset.LINEAR -> primary
                    PressureCurvePreset.SOFT_TOUCH -> secondary
                    PressureCurvePreset.FIRM_PRO -> tertiary
                    PressureCurvePreset.CALLIGRAPHY_S -> VioletTilt
                    PressureCurvePreset.CUSTOM -> primary
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (selected) 1.4.dp else 1.dp,
                        if (selected) accent else outline.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectPreset(preset) }
                        .testTag("pressure_curve_preset_${preset.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 5. Interactive Spline Curve Editor + Axis Labels + -/+ Steppers
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RESPONSE CURVE (HIGHER = THICKER INK)",
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = VioletTilt
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Low %.0f%% • Mid %.0f%% • High %.0f%%",
                            state.p1Y * 100f,
                            state.p2Y * 100f,
                            state.p3Y * 100f
                        ),
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp),
                        color = secondary
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged {
                            editorW = it.width.toFloat().coerceAtLeast(1f)
                            editorH = it.height.toFloat().coerceAtLeast(1f)
                        }
                        .pointerInput(state.p1Y, state.p2Y, state.p3Y) {
                            detectTapGestures { pos ->
                                val nx = (pos.x / editorW).coerceIn(0f, 1f)
                                val ny = (1f - (pos.y / editorH)).coerceIn(0.03f, 0.97f)
                                val targetIdx = when {
                                    nx < 0.375f -> 1
                                    nx < 0.625f -> 2
                                    else -> 3
                                }
                                onUpdateControl(targetIdx, ny)
                            }
                        }
                        .pointerInput(Unit) {
                            var activeIdx = 2
                            detectDragGestures(
                                onDragStart = { start ->
                                    val nx = (start.x / editorW).coerceIn(0f, 1f)
                                    activeIdx = when {
                                        abs(nx - 0.25f) <= abs(nx - 0.50f) && abs(nx - 0.25f) <= abs(nx - 0.75f) -> 1
                                        abs(nx - 0.50f) <= abs(nx - 0.75f) -> 2
                                        else -> 3
                                    }
                                },
                                onDrag = { change, _ ->
                                    val ny = (1f - (change.position.y / editorH)).coerceIn(0.03f, 0.97f)
                                    onUpdateControl(activeIdx, ny)
                                }
                            )
                        }
                        .testTag("pressure_curve_editor_canvas")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                        for (i in 1..3) {
                            val gx = w * (i / 4f)
                            val gy = h * (i / 4f)
                            drawLine(outline.copy(alpha = 0.22f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.dp.toPx())
                            drawLine(outline.copy(alpha = 0.22f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1.dp.toPx())
                        }

                        // 1:1 Straight Reference Line
                        drawLine(
                            color = outline.copy(alpha = 0.45f),
                            start = Offset(0f, h),
                            end = Offset(w, 0f),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dash
                        )

                        val curvePath = Path()
                        val fillPath = Path()
                        val steps = 48
                        for (i in 0..steps) {
                            val rx = i / steps.toFloat()
                            val ry = ProLabsEngine.evaluatePressureCurve(rx, state)
                            val px = rx * w
                            val py = (1f - ry) * h
                            if (i == 0) {
                                curvePath.moveTo(px, py)
                                fillPath.moveTo(px, h)
                                fillPath.lineTo(px, py)
                            } else {
                                curvePath.lineTo(px, py)
                                fillPath.lineTo(px, py)
                            }
                        }
                        fillPath.lineTo(w, h)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(primary.copy(alpha = 0.28f), primary.copy(alpha = 0.03f))
                            )
                        )
                        drawPath(
                            path = curvePath,
                            color = primary,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )

                        val handles = listOf(0.25f to state.p1Y, 0.50f to state.p2Y, 0.75f to state.p3Y)
                        handles.forEachIndexed { idx, (hx, hy) ->
                            val cx = hx * w
                            val cy = (1f - hy) * h
                            val handleCol = if (idx == 1) VioletTilt else secondary
                            drawLine(handleCol.copy(alpha = 0.3f), Offset(cx, h), Offset(cx, cy), strokeWidth = 1.dp.toPx())
                            drawCircle(handleCol.copy(alpha = 0.24f), radius = 12.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(handleCol, radius = 6.dp.toPx(), center = Offset(cx, cy))
                        }

                        if (state.lastRawPressure > 0.005f || currentSample.pressure > 0.005f) {
                            val rx = state.lastRawPressure.coerceIn(0f, 1f)
                            val ry = state.lastMappedPressure.coerceIn(0f, 1f)
                            val lx = rx * w
                            val ly = (1f - ry) * h
                            drawLine(tertiary.copy(alpha = 0.45f), Offset(lx, 0f), Offset(lx, h), strokeWidth = 1.dp.toPx())
                            drawCircle(tertiary, radius = 7.dp.toPx(), center = Offset(lx, ly), style = Stroke(2.dp.toPx()))
                        }
                    }

                    Text(
                        text = "↑ Thick Ink",
                        style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                        color = primary,
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    )
                    Text(
                        text = "Light Press -> Medium -> Hard Press",
                        style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp)
                    )
                }

                // Precision Stepper Row for P1 / P2 / P3 (48.dp touch targets via IconButton)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CurvePointStepper(
                        label = "Light ${(state.p1Y * 100f).toInt()}%",
                        minusTag = "pressure_curve_p1_minus",
                        plusTag = "pressure_curve_p1_plus",
                        onMinus = { onUpdateControl(1, (state.p1Y - 0.08f).coerceIn(0.03f, 0.97f)) },
                        onPlus = { onUpdateControl(1, (state.p1Y + 0.08f).coerceIn(0.03f, 0.97f)) },
                        modifier = Modifier.weight(1f)
                    )
                    CurvePointStepper(
                        label = "Mid ${(state.p2Y * 100f).toInt()}%",
                        minusTag = "pressure_curve_p2_minus",
                        plusTag = "pressure_curve_p2_plus",
                        onMinus = { onUpdateControl(2, (state.p2Y - 0.08f).coerceIn(0.03f, 0.97f)) },
                        onPlus = { onUpdateControl(2, (state.p2Y + 0.08f).coerceIn(0.03f, 0.97f)) },
                        modifier = Modifier.weight(1f)
                    )
                    CurvePointStepper(
                        label = "Hard ${(state.p3Y * 100f).toInt()}%",
                        minusTag = "pressure_curve_p3_minus",
                        plusTag = "pressure_curve_p3_plus",
                        onMinus = { onUpdateControl(3, (state.p3Y - 0.08f).coerceIn(0.03f, 0.97f)) },
                        onPlus = { onUpdateControl(3, (state.p3Y + 0.08f).coerceIn(0.03f, 0.97f)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Apply Curve to Precision Canvas",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Shapes ink thickness when drawing in the Canvas tab",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = state.syncToPrecisionCanvas,
                        onCheckedChange = { onToggleSyncToCanvas() },
                        modifier = Modifier.testTag("pressure_curve_sync_switch")
                    )
                }
            }
        }

        // 6. Test Drawing Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TRY DRAWING BELOW TO FEEL THE CURVE",
                        style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = secondary
                    )
                    Text(
                        text = "${state.segments.size} segs",
                        style = MonoMetricStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged {
                            padW = it.width.toFloat().coerceAtLeast(1f)
                            padH = it.height.toFloat().coerceAtLeast(1f)
                        }
                        .testTag("pressure_curve_sandbox_pad")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        for (r in 1..3) {
                            val y = h * (r / 4f)
                            drawLine(outline.copy(alpha = 0.16f), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                        }
                        state.segments.forEach { seg ->
                            val widthPx = (1.5f + seg.mappedPressure * 16f + (seg.tiltDeg / 60f) * 3f).dp.toPx()
                            val strokeCol = if (seg.mappedPressure >= seg.rawPressure) {
                                secondary.copy(alpha = (0.45f + seg.mappedPressure * 0.55f).coerceIn(0.3f, 1f))
                            } else {
                                primary.copy(alpha = (0.45f + seg.mappedPressure * 0.55f).coerceIn(0.3f, 1f))
                            }
                            drawLine(
                                color = strokeCol,
                                start = Offset(seg.startX * w, seg.startY * h),
                                end = Offset(seg.endX * w, seg.endY * h),
                                strokeWidth = widthPx,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    RawStylusCaptureOverlay(
                        onMotionEvent = { ev -> onMotionEvent(ev, padW, padH) },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (state.segments.isEmpty()) {
                        Text(
                            text = "Draw light & heavy lines here to test your new ink feel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onClearStrokes,
                modifier = Modifier.weight(1f).testTag("pressure_curve_clear_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear Ink", maxLines = 1)
            }
            OutlinedButton(
                onClick = onResetCurve,
                modifier = Modifier.weight(1f).testTag("pressure_curve_reset_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset LUT", maxLines = 1)
            }
            Button(
                onClick = onSaveProfile,
                modifier = Modifier.weight(1f).testTag("pressure_curve_save_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Log", maxLines = 1)
            }
        }
    }
}

@Composable
private fun CurvePointStepper(
    label: String,
    minusTag: String,
    plusTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onMinus,
                    modifier = Modifier.testTag(minusTag)
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = onPlus,
                    modifier = Modifier.testTag(plusTag)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase $label", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
