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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LatencyMetrics
import com.example.data.model.LiveStudioState
import com.example.data.model.StudioBrushStyle
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bottom-Bar Mode ("Studio"): Creative & Diagnostic Multi-Brush Live Pen Studio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LivePenStudioScreen(
    studioState: LiveStudioState,
    currentSample: StylusTelemetrySample,
    latencyMetrics: LatencyMetrics,
    liquidGlassEnabled: Boolean = false,
    onSelectBrush: (StudioBrushStyle) -> Unit,
    onSelectPalette: (Int) -> Unit,
    onToggleMirror: () -> Unit,
    onMotionEvent: (MotionEvent) -> Unit,
    onUndoStroke: () -> Unit,
    onClearCanvas: () -> Unit,
    onSaveSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surface
    val bgColor = MaterialTheme.colorScheme.background

    val studioPalette = listOf(primary, secondary, VioletTilt, tertiary)
    val activeTint = studioPalette[studioState.paletteIndex % studioPalette.size]
    val cornerRadius = if (liquidGlassEnabled) 18.dp else 12.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("live_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Studio Header + Brush Selector + Color Swatches
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
            border = BorderStroke(1.5.dp, activeTint.copy(alpha = 0.82f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                activeTint.copy(alpha = 0.16f),
                                surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
                                VioletTilt.copy(alpha = 0.12f)
                            )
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Brush, contentDescription = null, tint = activeTint, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = "Live Pen Studio & Brush Forge",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = studioState.statusBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusBadge(text = studioState.brushStyle.label, color = activeTint, compact = true)
                }

                // 4 Brush Modes
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioBrushStyle.entries.forEach { style ->
                        val active = studioState.brushStyle == style
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) activeTint.copy(alpha = 0.22f) else bgColor,
                            border = BorderStroke(1.2.dp, if (active) activeTint else outline.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectBrush(style) }
                                .testTag("studio_brush_${style.name.lowercase()}")
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = style.label,
                                    style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                    color = if (active) activeTint else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Ink Swatches + Mirror Mode Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("INK", style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        studioPalette.forEachIndexed { idx, swatchColor ->
                            val selected = studioState.paletteIndex % studioPalette.size == idx
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor.copy(alpha = if (selected) 1f else 0.45f))
                                    .clickable { onSelectPalette(idx) }
                                    .testTag("studio_swatch_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Mirror X/Y", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        Switch(
                            checked = studioState.mirrorSymmetry,
                            onCheckedChange = { onToggleMirror() },
                            modifier = Modifier.testTag("studio_mirror_switch")
                        )
                    }
                }
            }
        }

        // 2. Live Telemetry HUD Matrix
        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("FORCE", "${currentSample.pressureLevel4096}", activeTint),
                CockpitCellData("TILT", String.format(Locale.US, "%.1f°", currentSample.tiltDeg), VioletTilt),
                CockpitCellData("AZIMUTH", String.format(Locale.US, "%.0f°", currentSample.orientationDeg), secondary),
                CockpitCellData("RATE", String.format(Locale.US, "%.0fHz", latencyMetrics.currentSamplingHz), tertiary)
            ),
            accentColor = activeTint,
            shape = RoundedCornerShape(8.dp)
        )

        // 3. Large Interactive Creative & Telemetry Canvas
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = bgColor,
            border = BorderStroke(1.5.dp, activeTint.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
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

                    if (studioState.mirrorSymmetry) {
                        drawLine(
                            color = activeTint.copy(alpha = 0.38f),
                            start = Offset(w / 2f, 0f),
                            end = Offset(w / 2f, h),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )
                        drawLine(
                            color = VioletTilt.copy(alpha = 0.38f),
                            start = Offset(0f, h / 2f),
                            end = Offset(w, h / 2f),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )
                    }

                    fun drawSegmentPair(sx: Float, sy: Float, ex: Float, ey: Float, widthPx: Float, baseColor: Color, style: StudioBrushStyle) {
                        when (style) {
                            StudioBrushStyle.GLOW_NEON -> {
                                drawLine(baseColor.copy(alpha = 0.22f), Offset(sx, sy), Offset(ex, ey), strokeWidth = widthPx * 2.4f, cap = StrokeCap.Round)
                                drawLine(baseColor, Offset(sx, sy), Offset(ex, ey), strokeWidth = widthPx, cap = StrokeCap.Round)
                            }
                            StudioBrushStyle.CHISEL_NIB -> {
                                val rad = Math.toRadians(currentSample.orientationDeg.toDouble())
                                val tiltFactor = (1f + abs(cos(rad).toFloat()) * 0.8f)
                                drawLine(baseColor, Offset(sx, sy), Offset(ex, ey), strokeWidth = widthPx * tiltFactor, cap = StrokeCap.Square)
                            }
                            StudioBrushStyle.FORCE_SPECTRUM -> {
                                drawLine(baseColor, Offset(sx, sy), Offset(ex, ey), strokeWidth = widthPx * 1.15f, cap = StrokeCap.Round)
                            }
                            StudioBrushStyle.VECTOR_NODES -> {
                                drawLine(baseColor.copy(alpha = 0.72f), Offset(sx, sy), Offset(ex, ey), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                                drawCircle(baseColor, radius = 3.2.dp.toPx(), center = Offset(ex, ey))
                            }
                        }
                    }

                    studioState.segments.forEach { seg ->
                        val segCol = when (seg.brushStyle) {
                            StudioBrushStyle.FORCE_SPECTRUM -> when {
                                seg.pressure >= 0.7f -> tertiary
                                seg.pressure >= 0.35f -> secondary
                                else -> primary
                            }
                            else -> studioPalette[seg.paletteIndex % studioPalette.size]
                        }
                        val widthPx = (2f + seg.pressure.coerceIn(0.05f, 1.1f) * 14f).dp.toPx()
                        drawSegmentPair(seg.startX, seg.startY, seg.endX, seg.endY, widthPx, segCol, seg.brushStyle)
                        if (studioState.mirrorSymmetry) {
                            drawSegmentPair(w - seg.startX, seg.startY, w - seg.endX, seg.endY, widthPx, segCol, seg.brushStyle)
                            drawSegmentPair(seg.startX, h - seg.startY, seg.endX, h - seg.endY, widthPx, segCol, seg.brushStyle)
                            drawSegmentPair(w - seg.startX, h - seg.startY, w - seg.endX, h - seg.endY, widthPx, segCol, seg.brushStyle)
                        }
                    }

                    if (currentSample.isHovering || currentSample.isContact) {
                        val cx = currentSample.x.coerceIn(0f, w)
                        val cy = currentSample.y.coerceIn(0f, h)
                        drawCircle(
                            color = activeTint,
                            radius = (10f + currentSample.pressure * 14f).dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(2.dp.toPx())
                        )
                        val aRad = Math.toRadians((currentSample.orientationDeg - 90f).toDouble())
                        val nibTipLen = (10f + (currentSample.tiltDeg / 90f) * 20f).dp.toPx()
                        drawLine(
                            color = VioletTilt,
                            start = Offset(cx, cy),
                            end = Offset(cx + cos(aRad).toFloat() * nibTipLen, cy + sin(aRad).toFloat() * nibTipLen),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                StatusBadge(
                    text = "${studioState.strokeCount} STROKES • ${studioState.sampleCount} PTS",
                    color = activeTint,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("live_studio_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        // 4. Undo / Clear / Save Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onUndoStroke,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_undo_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Undo", maxLines = 1)
            }
            OutlinedButton(
                onClick = onClearCanvas,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_clear_button")
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear", maxLines = 1)
            }
            Button(
                onClick = onSaveSession,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = activeTint),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("studio_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Studio", maxLines = 1)
            }
        }
    }
}
