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
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PollingJitterArenaState
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PollingJitterArenaScreen(
    state: PollingJitterArenaState,
    onMotionEvent: (MotionEvent) -> Unit,
    onReset: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surface

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag("polling_jitter_arena_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.4.dp, primary.copy(alpha = 0.78f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = 0.16f),
                                surface,
                                secondary.copy(alpha = 0.10f)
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
                        Icon(Icons.Filled.Speed, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Hz Polling & Jitter Arena",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.statusBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusBadge(
                        text = String.format(Locale.US, "%.0f Hz", state.currentHz),
                        color = if (state.currentHz >= 110.0) secondary else primary,
                        compact = true
                    )
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("LIVE HZ", String.format(Locale.US, "%.0f", state.currentHz), primary),
                        CockpitCellData("PEAK HZ", String.format(Locale.US, "%.0f", state.peakHz), secondary),
                        CockpitCellData("JITTER σ", String.format(Locale.US, "%.2fms", state.jitterStdDevMs), VioletTilt),
                        CockpitCellData("OUTLIERS", "${state.outlierCount}", if (state.outlierCount > 0) error else tertiary)
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        // Live Hz Speedometer + Δt Cadence Waterfall
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DIGITIZER HZ GAUGE & Δt PACKET CADENCE",
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = secondary
                    )
                    Text(
                        text = String.format(Locale.US, "min %.1f • max %.1f ms", state.minDtMs, state.maxDtMs),
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(110.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = minOf(size.width, size.height) * 0.42f
                            val arcTopLeft = Offset(center.x - r, center.y - r)
                            val arcSize = Size(r * 2f, r * 2f)
                            drawArc(
                                color = outline.copy(alpha = 0.25f),
                                startAngle = 150f,
                                sweepAngle = 240f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val hzFrac = (state.currentHz.toFloat() / 240f).coerceIn(0f, 1f)
                            drawArc(
                                color = if (state.currentHz >= 110.0) secondary else primary,
                                startAngle = 150f,
                                sweepAngle = 240f * hzFrac,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val needleRad = ((150f + 240f * hzFrac) * PI / 180.0)
                            drawLine(
                                color = tertiary,
                                start = center,
                                end = Offset(
                                    center.x + (cos(needleRad) * r * 0.78f).toFloat(),
                                    center.y + (sin(needleRad) * r * 0.78f).toFloat()
                                ),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(Locale.US, "%.0f", state.currentHz),
                                style = MonoMetricStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                                color = primary
                            )
                            Text("Hz", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                    ) {
                        val bars = state.recentDtBarsMs
                        val count = bars.size.coerceAtLeast(1)
                        val stepX = size.width / count.toFloat()
                        bars.forEachIndexed { idx, dtMs ->
                            val frac = (dtMs / 24f).coerceIn(0.12f, 1f)
                            val bh = size.height * frac
                            val col = when {
                                dtMs >= 16.7f -> error
                                dtMs <= 9.0f -> secondary
                                else -> primary
                            }
                            drawRoundRect(
                                color = col.copy(alpha = 0.85f),
                                topLeft = Offset(idx * stepX + 1f, size.height - bh),
                                size = Size((stepX - 2f).coerceAtLeast(2f), bh),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        // Swirl Test Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.4.dp, primary.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .testTag("polling_jitter_pad")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                RawStylusCaptureOverlay(
                    onMotionEvent = onMotionEvent,
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    text = if (state.packetCount == 0) {
                        "Draw fast circles here to measure digitizer Hz & Δt stability"
                    } else {
                        "${state.packetCount} packets analyzed • Avg ${String.format(Locale.US, "%.0f Hz", state.avgHz)}"
                    },
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = primary,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.weight(1f).testTag("polling_jitter_reset_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
            Button(
                onClick = onSaveReport,
                modifier = Modifier.weight(1f).testTag("polling_jitter_save_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Hz Log")
            }
        }
    }
}
