package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CanvasHeatmapCell
import com.example.data.model.CanvasHeatmapMode
import com.example.data.model.CanvasHeatmapState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun thermalSpectrumColor(t: Float, alpha: Float = 0.65f): Color {
    val clamped = t.coerceIn(0f, 1f)
    // Cool Blue-Cyan (210°) -> Emerald Uniform Zone (140°) -> Amber (42°) -> Crimson Hot (0°)
    val hue = (210f - clamped * 210f).coerceIn(0f, 210f)
    val sat = (0.78f + clamped * 0.22f).coerceIn(0f, 1f)
    val value = (0.72f + clamped * 0.28f).coerceIn(0f, 1f)
    return Color.hsv(hue = hue, saturation = sat, value = value, alpha = alpha)
}

@Composable
fun CanvasHeatmapOverlayBar(
    activeMode: CanvasHeatmapMode,
    uniformityPct: Float,
    ultraCompact: Boolean,
    onSelectMode: (CanvasHeatmapMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("canvas_heatmap_mode_bar"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CanvasHeatmapMode.entries.forEach { mode ->
            val selected = activeMode == mode
            val accent = when (mode) {
                CanvasHeatmapMode.OFF -> MaterialTheme.colorScheme.outline
                CanvasHeatmapMode.PRESSURE_DISTRIBUTION -> secondary
                CanvasHeatmapMode.VELOCITY_FIELD -> primary
                CanvasHeatmapMode.TILT_GRADIENT -> VioletTilt
                CanvasHeatmapMode.LATENCY_DWELL -> tertiary
                CanvasHeatmapMode.EMR_COIL_FLUX -> errorColor
            }
            val shape = RoundedCornerShape(6.dp)
            Surface(
                shape = shape,
                color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 1.3.dp else 0.9.dp,
                    color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .height(if (ultraCompact) 18.dp else 26.dp)
                    .clip(shape)
                    .clickable { onSelectMode(mode) }
                    .testTag("canvas_heatmap_${mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (mode != CanvasHeatmapMode.OFF) {
                        Icon(
                            imageVector = Icons.Filled.Gradient,
                            contentDescription = mode.label,
                            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Text(
                        text = if (mode == CanvasHeatmapMode.PRESSURE_DISTRIBUTION && selected && uniformityPct > 0f) {
                            "${mode.label} ${uniformityPct.toInt()}%"
                        } else {
                            mode.label
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (ultraCompact) 9.sp else 9.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

fun DrawScope.drawCanvasSpatialHeatmap(
    heatmapState: CanvasHeatmapState,
    uniformContourColor: Color,
    hotSpikeColor: Color,
    gridTickColor: Color
) {
    if (heatmapState.activeMode == CanvasHeatmapMode.OFF) return
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val cols = heatmapState.cols.coerceAtLeast(1)
    val rows = heatmapState.rows.coerceAtLeast(1)
    val cellW = w / cols.toFloat()
    val cellH = h / rows.toFloat()
    val haloRadius = min(cellW, cellH) * 1.15f

    // Faint analytical iso-mesh subdivisions when any heatmap overlay is engaged
    for (c in 1 until cols) {
        drawLine(
            color = gridTickColor.copy(alpha = 0.14f),
            start = Offset(c * cellW, 0f),
            end = Offset(c * cellW, h),
            strokeWidth = 0.75f
        )
    }
    for (r in 1 until rows) {
        drawLine(
            color = gridTickColor.copy(alpha = 0.14f),
            start = Offset(0f, r * cellH),
            end = Offset(w, r * cellH),
            strokeWidth = 0.75f
        )
    }

    val maxSamples = heatmapState.cells.maxOfOrNull { it.sampleCount }?.coerceAtLeast(1) ?: 1
    heatmapState.cells.forEach { cell ->
        val normIntensity = cellNormalizedValue(cell, heatmapState, maxSamples)
        val fillColor = thermalSpectrumColor(normIntensity, alpha = 0.44f)
        val haloColor = thermalSpectrumColor(normIntensity, alpha = 0.34f)
        val left = cell.col * cellW
        val top = cell.row * cellH
        val cx = left + cellW * 0.5f
        val cy = top + cellH * 0.5f

        // Smooth Gaussian-style thermal halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(haloColor, Color.Transparent),
                center = Offset(cx, cy),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, cy)
        )

        // Spatial thermal block
        drawRect(
            color = fillColor,
            topLeft = Offset(left + 1f, top + 1f),
            size = Size((cellW - 2f).coerceAtLeast(1f), (cellH - 2f).coerceAtLeast(1f))
        )

        when (heatmapState.activeMode) {
            CanvasHeatmapMode.PRESSURE_DISTRIBUTION -> {
                if (cell.isUniformBand) {
                    drawRect(
                        color = uniformContourColor.copy(alpha = 0.92f),
                        topLeft = Offset(left + 1.5f, top + 1.5f),
                        size = Size((cellW - 3f).coerceAtLeast(1f), (cellH - 3f).coerceAtLeast(1f)),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                } else if (cell.isHotOutlier) {
                    drawRect(
                        color = hotSpikeColor.copy(alpha = 0.9f),
                        topLeft = Offset(left + 1.5f, top + 1.5f),
                        size = Size((cellW - 3f).coerceAtLeast(1f), (cellH - 3f).coerceAtLeast(1f)),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                        )
                    )
                }
            }

            CanvasHeatmapMode.TILT_GRADIENT -> {
                val rad = Math.toRadians(cell.lastAzimuthDeg.toDouble() - 90.0)
                val vecLen = min(cellW, cellH) * (0.28f + (cell.meanTiltDeg / 90f) * 0.4f)
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(cx, cy),
                    end = Offset(
                        cx + (cos(rad) * vecLen).toFloat(),
                        cy + (sin(rad) * vecLen).toFloat()
                    ),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round
                )
            }

            else -> Unit
        }
    }
}

private fun cellNormalizedValue(
    cell: CanvasHeatmapCell,
    state: CanvasHeatmapState,
    maxSamples: Int
): Float = when (state.activeMode) {
    CanvasHeatmapMode.OFF -> 0f
    CanvasHeatmapMode.PRESSURE_DISTRIBUTION -> (cell.meanPressure4096 / 4096f).coerceIn(0.05f, 1f)
    CanvasHeatmapMode.VELOCITY_FIELD -> {
        val maxV = state.peakVelocityPxMs.coerceAtLeast(2.5f)
        (cell.maxVelocityPxMs / maxV).coerceIn(0.08f, 1f)
    }
    CanvasHeatmapMode.TILT_GRADIENT -> (cell.meanTiltDeg / 65f).coerceIn(0.08f, 1f)
    CanvasHeatmapMode.LATENCY_DWELL -> {
        val dwellNorm = (cell.sampleCount.toFloat() / maxSamples.toFloat())
        val lagNorm = (cell.meanLatencyMs.toFloat() / 20f).coerceIn(0f, 1f)
        (dwellNorm * 0.65f + lagNorm * 0.35f).coerceIn(0.08f, 1f)
    }
    CanvasHeatmapMode.EMR_COIL_FLUX -> {
        val maxEmr = state.peakEmrDeltaUt.coerceAtLeast(5f)
        (cell.meanEmrDeltaUt / maxEmr).coerceIn(0.12f, 1f)
    }
}

@Composable
fun CanvasHeatmapComplexHudOverlay(
    heatmapState: CanvasHeatmapState,
    modifier: Modifier = Modifier
) {
    if (heatmapState.activeMode == CanvasHeatmapMode.OFF) return

    val secondary = MaterialTheme.colorScheme.secondary
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("canvas_heatmap_hud_overlay")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Line 1: Mode + Hyper-Complex Statistical Telemetry
            val summaryText = when (heatmapState.activeMode) {
                CanvasHeatmapMode.PRESSURE_DISTRIBUTION -> String.format(
                    Locale.US,
                    "UNIF %.1f%% • μ=%d σ=%.0f • CV=%.2f • H=%.2fb • %d/192",
                    heatmapState.uniformityIndexPct,
                    heatmapState.meanPressure4096,
                    heatmapState.stdDevPressure4096,
                    heatmapState.coefficientOfVariation,
                    heatmapState.shannonEntropyBits,
                    heatmapState.activeCellsCount
                )
                CanvasHeatmapMode.VELOCITY_FIELD -> String.format(
                    Locale.US,
                    "VEL μ=%.2f • PEAK=%.2f px/ms • H=%.2fb • %d/192",
                    heatmapState.meanVelocityPxMs,
                    heatmapState.peakVelocityPxMs,
                    heatmapState.shannonEntropyBits,
                    heatmapState.activeCellsCount
                )
                CanvasHeatmapMode.TILT_GRADIENT -> String.format(
                    Locale.US,
                    "TILT μ=%.1f° • MAX=%.1f° • VEC=ON • %d/192",
                    heatmapState.meanTiltDeg,
                    heatmapState.maxTiltDeg,
                    heatmapState.activeCellsCount
                )
                CanvasHeatmapMode.LATENCY_DWELL -> String.format(
                    Locale.US,
                    "LAG μ=%.1fms • MAX=%.1fms • PKTS=%d • %d/192",
                    heatmapState.meanLatencyMs,
                    heatmapState.maxLatencyMs,
                    heatmapState.totalSamples,
                    heatmapState.activeCellsCount
                )
                CanvasHeatmapMode.EMR_COIL_FLUX -> String.format(
                    Locale.US,
                    "EMR ΔPK=%.1fµT • H=%.2fb • %d/192 CELLS",
                    heatmapState.peakEmrDeltaUt,
                    heatmapState.shannonEntropyBits,
                    heatmapState.activeCellsCount
                )
                CanvasHeatmapMode.OFF -> ""
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summaryText,
                    style = MonoMetricStyle.copy(fontSize = 8.8.sp, fontWeight = FontWeight.Bold),
                    color = primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (heatmapState.activeMode == CanvasHeatmapMode.PRESSURE_DISTRIBUTION) {
                    Text(
                        text = "BAND ${heatmapState.uniformCellsCount}",
                        style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = secondary
                    )
                }
            }

            // Line 2: Scientific Thermal Colormap Scale Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = when (heatmapState.activeMode) {
                        CanvasHeatmapMode.PRESSURE_DISTRIBUTION -> "0"
                        CanvasHeatmapMode.VELOCITY_FIELD -> "0 px/ms"
                        CanvasHeatmapMode.TILT_GRADIENT -> "0°"
                        CanvasHeatmapMode.LATENCY_DWELL -> "0ms"
                        else -> "0µT"
                    },
                    style = MonoMetricStyle.copy(fontSize = 7.8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    thermalSpectrumColor(0.05f, 0.9f),
                                    thermalSpectrumColor(0.35f, 0.95f),
                                    thermalSpectrumColor(0.65f, 0.95f),
                                    thermalSpectrumColor(1.0f, 0.95f)
                                )
                            )
                        )
                )
                Text(
                    text = when (heatmapState.activeMode) {
                        CanvasHeatmapMode.PRESSURE_DISTRIBUTION -> "UNIFORM | 4096"
                        CanvasHeatmapMode.VELOCITY_FIELD -> "MAX"
                        CanvasHeatmapMode.TILT_GRADIENT -> "65°+"
                        CanvasHeatmapMode.LATENCY_DWELL -> "DWELL+"
                        else -> "PEAK"
                    },
                    style = MonoMetricStyle.copy(fontSize = 7.8.sp, fontWeight = FontWeight.SemiBold),
                    color = tertiary
                )
            }
        }
    }
}
