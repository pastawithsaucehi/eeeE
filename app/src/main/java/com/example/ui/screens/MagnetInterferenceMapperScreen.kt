package com.example.ui.screens

import android.graphics.Paint
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.MagnetInterferenceMapState
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MagnetInterferenceMapperScreen(
    state: MagnetInterferenceMapState,
    emfSnapshot: EmfTelemetrySnapshot,
    currentSample: StylusTelemetrySample,
    highGainAlertEnabled: Boolean = false,
    onZeroBaseline: () -> Unit,
    onMotionEvent: (MotionEvent, Float, Float) -> Unit,
    onResetMap: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline
    val onSurface = MaterialTheme.colorScheme.onSurface

    var padW by remember { mutableFloatStateOf(1f) }
    var padH by remember { mutableFloatStateOf(1f) }

    val highGainTriggered = highGainAlertEnabled && state.currentDeltaUt >= 4f
    val riskColor = when {
        highGainTriggered && state.riskLevel == "CLEAR" -> tertiary
        state.riskLevel == "CLEAR" -> secondary
        state.riskLevel == "MILD" -> primary
        state.riskLevel == "MAGNET WARP" -> tertiary
        else -> error
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag("magnet_map_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Plain-English How-It-Works Guide Banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = primary.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("magnet_map_guide_card")
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "What this checks: Does your phone case have hidden magnets that bend S Pen lines?",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = onSurface
                    )
                    Text(
                        text = "Step 1: Hold phone away from magnets & tap 'Zero Earth'. Step 2: Glide pen slowly over every square below — green squares are clean; orange/red squares show magnetic distortion (ΔµT).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Live Magnetic Field Header & Meter
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, riskColor.copy(alpha = 0.78f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                riskColor.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.surface,
                                primary.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                        Icon(Icons.Filled.Explore, contentDescription = null, tint = riskColor, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Magnetic Case & EMR Mapper",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (highGainTriggered) {
                                    "HIGH-GAIN ALERT: Magnetic spike >4µT detected!"
                                } else {
                                    state.statusBanner
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (highGainTriggered) tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusBadge(
                        text = if (highGainTriggered) "4µT ALERT" else state.riskLevel,
                        color = riskColor,
                        compact = true
                    )
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            "EARTH + CASE",
                            String.format(Locale.US, "%.1f µT", emfSnapshot.magnitudeUt),
                            primary
                        ),
                        CockpitCellData(
                            "SPIKE ΔµT",
                            String.format(Locale.US, "%.1f µT", state.currentDeltaUt),
                            if (state.currentDeltaUt >= 15f) error else riskColor
                        ),
                        CockpitCellData(
                            "BAD CELLS",
                            "${state.distortedCellsCount}/48",
                            if (state.distortedCellsCount > 0) tertiary else secondary
                        ),
                        CockpitCellData(
                            "PEN WOBBLE",
                            String.format(Locale.US, "%.1f px", state.peakCoordinateDriftPx),
                            VioletTilt
                        )
                    ),
                    accentColor = riskColor,
                    shape = RoundedCornerShape(10.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val meterFraction = (state.currentDeltaUt / 45f).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Live Spike Strength (0 -> 45+ µT)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = when {
                                state.currentDeltaUt >= 35f -> "Pen May Drop Out"
                                state.currentDeltaUt >= 15f -> "Cursor May Curve"
                                state.currentDeltaUt >= (if (highGainAlertEnabled) 4f else 5f) -> "Light Case Pull"
                                else -> "Clean / Safe"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = riskColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { meterFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = riskColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "XYZ: (%.0f, %.0f, %.0f) µT • Base: %.1f µT",
                            emfSnapshot.magX,
                            emfSnapshot.magY,
                            emfSnapshot.magZ,
                            state.baselineUt
                        ),
                        style = MonoMetricStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onZeroBaseline,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        modifier = Modifier.height(32.dp).testTag("magnet_map_zero_button")
                    ) {
                        Text("Zero Earth", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // 3. Visual Legend + 6x8 Phone-Back Stencil Grid
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, primary.copy(alpha = 0.65f)),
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
                        text = "PHONE-BACK MAGNET HEATMAP (6×8 ZONES)",
                        style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    Text(
                        text = "${state.cellsScanned}/48 scanned • Drops: ${state.hoverDropoutsDetected}",
                        style = MonoMetricStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("magnet_map_legend_row"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LegendDotChip(label = "Safe <5µT", color = secondary)
                    LegendDotChip(label = "Mild 5–15", color = primary)
                    LegendDotChip(label = "Warp 15–35", color = tertiary)
                    LegendDotChip(label = "Jam >35µT", color = error)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(295.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged {
                            padW = it.width.toFloat().coerceAtLeast(1f)
                            padH = it.height.toFloat().coerceAtLeast(1f)
                        }
                        .testTag("magnet_map_grid_pad")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cols = state.cols.coerceAtLeast(1)
                        val rows = state.rows.coerceAtLeast(1)
                        val cellW = size.width / cols.toFloat()
                        val cellH = size.height / rows.toFloat()
                        val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)

                        // Subtle Ghost Outlines for typical MagSafe ring & folio side clasp
                        val ringCenter = Offset(size.width * 0.50f, size.height * 0.48f)
                        val ringRadius = minOf(size.width, size.height) * 0.24f
                        drawCircle(
                            color = outline.copy(alpha = 0.20f),
                            radius = ringRadius,
                            center = ringCenter,
                            style = Stroke(width = 2.dp.toPx(), pathEffect = dash)
                        )
                        drawRoundRect(
                            color = outline.copy(alpha = 0.18f),
                            topLeft = Offset(size.width * 0.87f, size.height * 0.32f),
                            size = Size(size.width * 0.10f, size.height * 0.36f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash)
                        )

                        val textPaint = Paint().apply {
                            isAntiAlias = true
                            textAlign = Paint.Align.CENTER
                            textSize = 9.sp.toPx()
                            typeface = android.graphics.Typeface.create(
                                android.graphics.Typeface.MONOSPACE,
                                android.graphics.Typeface.BOLD
                            )
                        }

                        drawContext.canvas.nativeCanvas.drawText(
                            "MAG RING ZONE",
                            ringCenter.x,
                            ringCenter.y + 4.dp.toPx(),
                            textPaint.apply { color = outline.copy(alpha = 0.45f).toArgb() }
                        )

                        state.cells.forEach { cell ->
                            val left = cell.col * cellW
                            val top = cell.row * cellH
                            val cellColor = when {
                                cell.sampleCount == 0 -> Color.Transparent
                                cell.maxDeltaUt >= 35f || cell.hoverDropouts > 0 -> error.copy(alpha = 0.52f)
                                cell.isDistorted -> tertiary.copy(alpha = 0.45f)
                                cell.maxDeltaUt >= 5f -> primary.copy(alpha = 0.30f)
                                else -> secondary.copy(alpha = 0.28f)
                            }
                            if (cell.sampleCount > 0) {
                                drawRoundRect(
                                    color = cellColor,
                                    topLeft = Offset(left + 2f, top + 2f),
                                    size = Size(cellW - 4f, cellH - 4f),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                            drawRect(
                                color = if (cell.isDistorted) error.copy(alpha = 0.72f) else outline.copy(alpha = 0.22f),
                                topLeft = Offset(left + 1f, top + 1f),
                                size = Size(cellW - 2f, cellH - 2f),
                                style = Stroke(
                                    width = if (cell.isDistorted) 1.6.dp.toPx() else 0.8.dp.toPx(),
                                    pathEffect = if (cell.isDistorted) dash else null
                                )
                            )
                            if (cell.sampleCount > 0) {
                                val labelText = if (cell.hoverDropouts > 0) {
                                    "DROP"
                                } else {
                                    "${cell.maxDeltaUt.roundToInt()}µT"
                                }
                                textPaint.color = onSurface.copy(alpha = 0.88f).toArgb()
                                drawContext.canvas.nativeCanvas.drawText(
                                    labelText,
                                    left + cellW * 0.5f,
                                    top + cellH * 0.56f,
                                    textPaint
                                )
                            }
                        }

                        state.anomalyDots.forEach { dot ->
                            val cx = dot.normX * size.width
                            val cy = dot.normY * size.height
                            drawCircle(error.copy(alpha = 0.35f), radius = 14.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(error, radius = 5.dp.toPx(), center = Offset(cx, cy))
                        }

                        if (currentSample.isHovering || currentSample.isContact) {
                            val cx = currentSample.x.coerceIn(0f, size.width)
                            val cy = currentSample.y.coerceIn(0f, size.height)
                            drawCircle(primary, radius = 10.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                        }
                    }

                    RawStylusCaptureOverlay(
                        onMotionEvent = { ev -> onMotionEvent(ev, padW, padH) },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (state.totalSamples == 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = "Swipe S Pen slowly across every square with your case attached",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onResetMap,
                modifier = Modifier.weight(1f).testTag("magnet_map_reset_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear Map", maxLines = 1)
            }
            Button(
                onClick = onSaveReport,
                modifier = Modifier.weight(1f).testTag("magnet_map_save_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Magnet Map", maxLines = 1)
            }
        }
    }
}

@Composable
private fun LegendDotChip(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
