package com.example.ui.screens

import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NibHealthAnalyzerState
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale

@Composable
fun NibHealthAnalyzerScreen(
    state: NibHealthAnalyzerState,
    currentSample: StylusTelemetrySample,
    onMotionEvent: (MotionEvent, Float, Float) -> Unit,
    onResetAnalyzer: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline

    var padW by remember { mutableFloatStateOf(1f) }
    var padH by remember { mutableFloatStateOf(1f) }

    val gradeColor = when (state.wearGrade) {
        "MINT" -> secondary
        "GOOD" -> primary
        "WORN" -> tertiary
        else -> error
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag("nib_health_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, gradeColor.copy(alpha = 0.78f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                gradeColor.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.surface,
                                primary.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(58.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val pad = 5.dp.toPx()
                            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                            drawArc(
                                color = outline.copy(alpha = 0.25f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(5.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = gradeColor,
                                startAngle = -90f,
                                sweepAngle = (state.healthScorePct / 100f) * 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(5.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${state.healthScorePct}%",
                            style = MonoMetricStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            color = gradeColor
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Nib Health & Micro-Skip",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusBadge(text = state.wearGrade, color = gradeColor, compact = true)
                        }
                        Text(
                            text = state.statusVerdict,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            "IAF FORCE",
                            "${state.initialActivation4096} (${String.format(Locale.US, "%.0fg", state.estimatedIafGrams)})",
                            primary
                        ),
                        CockpitCellData(
                            "SKIPS/CHAT",
                            "${state.microSkipCount}/${state.chatterBounceCount}",
                            if (state.microSkipCount > 0) error else secondary
                        ),
                        CockpitCellData(
                            "WOBBLE",
                            String.format(Locale.US, "%.1f px", state.wobbleRmsPx),
                            VioletTilt
                        ),
                        CockpitCellData(
                            "HYST LAG",
                            "${state.hysteresisGap4096} (${String.format(Locale.US, "%.0f%%", state.hysteresisLagPct)})",
                            tertiary
                        )
                    ),
                    accentColor = gradeColor,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.1.dp, VioletTilt.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PRESS (GREEN) VS RELEASE (AMBER) HYSTERESIS TRACE",
                        style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = VioletTilt
                    )
                    Text(
                        text = String.format(Locale.US, "Slip %.0f%%", state.frictionStickSlipPct),
                        style = MonoMetricStyle.copy(fontSize = 10.sp),
                        color = tertiary
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    val w = size.width
                    val h = size.height
                    drawLine(outline.copy(alpha = 0.25f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1.dp.toPx())
                    val pts = state.hysteresisLoop
                    if (pts.size >= 2) {
                        val denom = (pts.size - 1).coerceAtLeast(1).toFloat()
                        for (i in 1 until pts.size) {
                            val a = pts[i - 1]
                            val b = pts[i]
                            val ax = ((i - 1) / denom) * w
                            val ay = h - (a.pressure4096 / 4096f).coerceIn(0f, 1f) * h
                            val bx = (i / denom) * w
                            val by = h - (b.pressure4096 / 4096f).coerceIn(0f, 1f) * h
                            drawLine(
                                color = if (b.isAscending) secondary else tertiary,
                                start = Offset(ax, ay),
                                end = Offset(bx, by),
                                strokeWidth = 2.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }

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
                        text = "NIB STRESS & MICRO-SKIP PAD",
                        style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    Text(
                        text = "${state.strokeCount} strokes • ${state.sampleCount} pts • Tip P=${currentSample.pressureLevel4096}",
                        style = MonoMetricStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged {
                            padW = it.width.toFloat().coerceAtLeast(1f)
                            padH = it.height.toFloat().coerceAtLeast(1f)
                        }
                        .testTag("nib_health_stress_pad")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                        drawLine(outline.copy(alpha = 0.25f), Offset(w * 0.1f, h * 0.25f), Offset(w * 0.9f, h * 0.25f), 1.dp.toPx(), pathEffect = dash)
                        drawLine(outline.copy(alpha = 0.25f), Offset(w * 0.1f, h * 0.50f), Offset(w * 0.9f, h * 0.50f), 1.dp.toPx(), pathEffect = dash)
                        drawLine(outline.copy(alpha = 0.25f), Offset(w * 0.1f, h * 0.75f), Offset(w * 0.9f, h * 0.75f), 1.dp.toPx(), pathEffect = dash)

                        val trail = state.trail
                        for (i in 1 until trail.size) {
                            val p0 = trail[i - 1]
                            val p1 = trail[i]
                            if (!p1.isNewStroke) {
                                val segCol = if (p1.isAnomaly) error else secondary
                                val strokeW = (2f + p1.pressure * 8f).dp.toPx()
                                drawLine(
                                    color = segCol,
                                    start = Offset(p0.normX * w, p0.normY * h),
                                    end = Offset(p1.normX * w, p1.normY * h),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        state.skipMarkers.forEach { mk ->
                            val cx = mk.normX * w
                            val cy = mk.normY * h
                            val col = when (mk.kind) {
                                "SKIP" -> error
                                "CHATTER" -> tertiary
                                else -> VioletTilt
                            }
                            drawCircle(col.copy(alpha = 0.28f), radius = 12.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(col, radius = 6.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                        }
                    }

                    RawStylusCaptureOverlay(
                        onMotionEvent = { ev -> onMotionEvent(ev, padW, padH) },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (state.trail.isEmpty()) {
                        Text(
                            text = "Trace the dashed guides slowly & lift lightly to test skips & hysteresis",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp)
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
                onClick = onResetAnalyzer,
                modifier = Modifier.weight(1f).testTag("nib_health_reset_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset Scan", maxLines = 1)
            }
            Button(
                onClick = onSaveReport,
                modifier = Modifier.weight(1f).testTag("nib_health_save_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Nib Report", maxLines = 1)
            }
        }
    }
}
