package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.WacomFilterMode
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun WacomCoilPhaseFieldMapCard(
    currentSample: StylusTelemetrySample,
    emfSnapshot: EmfTelemetrySnapshot,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var coilTrimOffset by remember { mutableIntStateOf(0) }
    var phaseSweepDeg by remember { mutableFloatStateOf(0f) }

    val penU = ((currentSample.x / 1080f).takeIf { currentSample.actionLabel != "IDLE" } ?: 0.5f).coerceIn(0.08f, 0.92f)
    val penV = ((currentSample.y / 1920f).takeIf { currentSample.actionLabel != "IDLE" } ?: 0.5f).coerceIn(0.08f, 0.92f)
    val couplingK = (0.72f + currentSample.pressure * 0.22f - currentSample.hoverDistance * 0.02f).coerceIn(0.35f, 0.96f)
    val inductanceUh = 38.4f + coilTrimOffset * 0.15f + (currentSample.tiltDeg / 90f) * 1.4f
    val capPf = 2330f + currentSample.pressure * 48f

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, primary.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_coil_phase_field_card")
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
                    Icon(Icons.Filled.Sensors, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "12×8 Inductive Loop Winding & Flux Array",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = String.format(Locale.US, "k=%.2f • φ=%.0f°", couplingK, phaseSweepDeg),
                    color = primary,
                    compact = true
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val w = size.width
                val h = size.height
                val cols = 12
                val rows = 8
                val cw = w / cols
                val ch = h / rows
                val focalX = penU * w
                val focalY = penV * h
                val maxD = hypot(w.toDouble(), h.toDouble()).toFloat().coerceAtLeast(1f)

                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val cx = (c + 0.5f) * cw
                        val cy = (r + 0.5f) * ch
                        val dist = hypot((cx - focalX).toDouble(), (cy - focalY).toDouble()).toFloat()
                        val flux = (1f - (dist / (maxD * 0.42f))).coerceIn(0f, 1f)
                        val barCol = when {
                            flux > 0.65f -> secondary
                            flux > 0.28f -> primary
                            else -> outline
                        }
                        drawRect(
                            color = barCol.copy(alpha = 0.08f + flux * 0.52f),
                            topLeft = Offset(c * cw + 2f, r * ch + 2f),
                            size = Size(cw - 4f, ch - 4f)
                        )
                    }
                }

                // Orthogonal TX/RX loop winding wires
                for (c in 1 until cols) {
                    drawLine(primary.copy(alpha = 0.22f), Offset(c * cw, 0f), Offset(c * cw, h), strokeWidth = 1f)
                }
                for (r in 1 until rows) {
                    drawLine(VioletTilt.copy(alpha = 0.20f), Offset(0f, r * ch), Offset(w, r * ch), strokeWidth = 1f)
                }

                // Magnetic flux contour circles around active S Pen tip
                listOf(14f, 28f, 44f).forEachIndexed { idx, rad ->
                    drawCircle(
                        color = if (idx == 0) secondary else VioletTilt.copy(alpha = 0.6f),
                        radius = rad.dp.toPx(),
                        center = Offset(focalX, focalY),
                        style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                    )
                }
                drawCircle(color = secondary, radius = 5.dp.toPx(), center = Offset(focalX, focalY))
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Ls=%.2fµH • Ct=%.0fpF • Trim=%+d LSB • EmfΔ=%.1fµT • %s",
                    inductanceUh,
                    capPf,
                    coilTrimOffset,
                    emfSnapshot.deltaUt,
                    stressMode.label
                ),
                style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                color = VioletTilt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { coilTrimOffset = (coilTrimOffset + 4) % 32 },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wacom_trim_coil_button")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Trim Coil Offset", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { phaseSweepDeg = (phaseSweepDeg + 45f) % 360f },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wacom_sweep_phase_button")
                ) {
                    Text("Sweep Phase +45°", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WacomDualTraceTimingAndFilterCard(
    waveformBuffer: List<StylusTelemetrySample>,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var filterMode by remember { mutableStateOf(WacomFilterMode.KALMAN) }

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, secondary.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_filter_timing_card")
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
                    text = "Hardware DSP Filter Stage & Envelope",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    text = String.format(Locale.US, "Δτ %.1fms • %.1fdB", filterMode.lagMs, filterMode.attenuationDb),
                    color = secondary,
                    compact = true
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WacomFilterMode.entries.forEach { mode ->
                    val selected = filterMode == mode
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) secondary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, if (selected) secondary else outline.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { filterMode = mode }
                            .testTag("wacom_filter_${mode.name.lowercase()}")
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = mode.label,
                                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = if (selected) secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            ) {
                val w = size.width
                val h = size.height
                drawLine(outline.copy(alpha = 0.25f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1f)

                val pts = waveformBuffer.takeLast(32)
                val count = 32
                val rawPath = Path()
                val filtPath = Path()
                var prevFilt = 0.35f
                for (i in 0 until count) {
                    val sampleP = pts.getOrNull(i)?.pressure
                        ?: (0.45f + 0.32f * sin(i * 0.35f) + 0.08f * cos(i * 1.9f) * stressMode.gain).coerceIn(0.05f, 0.98f)
                    val filteredP = when (filterMode) {
                        WacomFilterMode.RAW -> sampleP
                        WacomFilterMode.KALMAN -> prevFilt * 0.55f + sampleP * 0.45f
                        WacomFilterMode.FIR_LP -> prevFilt * 0.72f + sampleP * 0.28f
                        WacomFilterMode.SAVGOL -> prevFilt * 0.40f + sampleP * 0.60f
                    }
                    prevFilt = filteredP
                    val x = (i / (count - 1).toFloat()) * w
                    val yRaw = h - (0.12f + sampleP.coerceIn(0f, 1f) * 0.78f) * h
                    val yFilt = h - (0.12f + filteredP.coerceIn(0f, 1f) * 0.78f) * h
                    if (i == 0) {
                        rawPath.moveTo(x, yRaw)
                        filtPath.moveTo(x, yFilt)
                    } else {
                        rawPath.lineTo(x, yRaw)
                        filtPath.lineTo(x, yFilt)
                    }
                }
                drawPath(rawPath, color = tertiary.copy(alpha = 0.55f), style = Stroke(1.4.dp.toPx()))
                drawPath(filtPath, color = secondary, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
            }

            Text(
                text = "Amber = Raw Digitizer Input  •  Emerald = ${filterMode.label} Output (Lag ${filterMode.lagMs}ms)",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
