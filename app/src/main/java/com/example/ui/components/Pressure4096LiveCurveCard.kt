package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.PressureCurvePoint
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import kotlin.math.roundToInt

/**
 * Compact, high-precision 0..4096 real-time pressure curve plotter synchronized
 * with interactive strokes on the Precision Digitizer Canvas.
 */
@Composable
fun Pressure4096LiveCurveCard(
    curvePoints: List<PressureCurvePoint>,
    currentLevel4096: Int,
    pressureStats: PressureAnalysisStats,
    chartHeight: Dp = 118.dp,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val lightColor = MaterialTheme.colorScheme.primary
    val medColor = MaterialTheme.colorScheme.secondary
    val heavyColor = VioletTilt
    val peakLevel = (pressureStats.maxPressure.coerceIn(0f, 1f) * 4096f).roundToInt()
    val minNonZero = (pressureStats.minNonZeroPressure.coerceIn(0f, 1f) * 4096f).roundToInt()

    val zoneLabel = when {
        currentLevel4096 >= 2801 -> "HEAVY"
        currentLevel4096 >= 1025 -> "MED"
        currentLevel4096 >= 1 -> "LIGHT"
        else -> "IDLE"
    }
    val zoneColor = when {
        currentLevel4096 >= 2801 -> heavyColor
        currentLevel4096 >= 1025 -> medColor
        currentLevel4096 >= 1 -> lightColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pressure_4096_live_curve_card"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, zoneColor.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "0–4096 Live Curve",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(text = "$zoneLabel $currentLevel4096", color = zoneColor)
                }
                Text(
                    text = "Peak:$peakLevel • Min:$minNonZero • ${pressureStats.uniqueDiscreteLevels} steps",
                    style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 34.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                        .testTag("pressure_4096_live_curve_canvas")
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    // Horizontal 0..4096 grid lines (4096, 3072, 2048, 1024, 0)
                    for (i in 0..4) {
                        val y = h * (i / 4f)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }
                    // Zone dividers: Heavy ceiling 2800 & Med ceiling 1024
                    val heavyY = h - (2800f / 4096f) * h
                    val medY = h - (1024f / 4096f) * h
                    drawLine(
                        color = heavyColor.copy(alpha = 0.35f),
                        start = Offset(0f, heavyY),
                        end = Offset(w, heavyY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawLine(
                        color = medColor.copy(alpha = 0.35f),
                        start = Offset(0f, medY),
                        end = Offset(w, medY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )

                    // Peak pressure reference line
                    if (peakLevel > 0) {
                        val peakY = h - (peakLevel.coerceIn(0, 4096) / 4096f) * h
                        drawLine(
                            color = heavyColor.copy(alpha = 0.6f),
                            start = Offset(0f, peakY),
                            end = Offset(w, peakY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )
                    }

                    // Draw smooth cubic-Bezier curve for 0..4096 force stream
                    val pts = curvePoints.takeLast(120)
                    if (pts.size >= 2) {
                        val coords = pts.mapIndexed { idx, p ->
                            val x = (idx.toFloat() / (pts.size - 1).toFloat()) * w
                            val norm = (p.level4096.coerceIn(0, 4096) / 4096f)
                            val y = h - norm * h
                            Offset(x, y)
                        }
                        val curvePath = Path().apply {
                            moveTo(coords[0].x, coords[0].y)
                            for (i in 0 until coords.size - 1) {
                                val p0 = coords[i]
                                val p1 = coords[i + 1]
                                val cx = (p0.x + p1.x) * 0.5f
                                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(curvePath)
                            lineTo(coords.last().x, h)
                            lineTo(coords.first().x, h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    heavyColor.copy(alpha = 0.25f),
                                    medColor.copy(alpha = 0.16f),
                                    lightColor.copy(alpha = 0.03f)
                                ),
                                startY = 0f,
                                endY = h
                            )
                        )
                        drawPath(
                            path = curvePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(heavyColor, medColor, lightColor),
                                startY = 0f,
                                endY = h
                            ),
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        drawCircle(
                            color = zoneColor,
                            radius = 4.dp.toPx(),
                            center = coords.last()
                        )
                    }
                }

                // Left axis labels 4096 / 2048 / 0
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
                        .height(chartHeight),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("4096", style = MonoMetricStyle.copy(fontSize = 8.sp), color = heavyColor)
                    Text("2048", style = MonoMetricStyle.copy(fontSize = 8.sp), color = medColor)
                    Text("   0", style = MonoMetricStyle.copy(fontSize = 8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (curvePoints.size < 2) {
                    Text(
                        text = "Sweep light-to-heavy on the canvas above to plot 0–4096 pressure curve",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(start = 36.dp, end = 8.dp)
                    )
                }
            }
        }
    }
}
