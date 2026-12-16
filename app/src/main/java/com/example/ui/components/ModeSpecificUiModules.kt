package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TestSessionEntity
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.SuperComplexTelemetryState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

fun modePanelShape(
    complexTestingEnabled: Boolean,
    superComplexModeEnabled: Boolean,
    haymanModeEnabled: Boolean,
    calibrationModeEnabled: Boolean = false
): Shape = when {
    haymanModeEnabled || superComplexModeEnabled -> RoundedCornerShape(4.dp)
    complexTestingEnabled || calibrationModeEnabled -> RoundedCornerShape(6.dp)
    else -> RoundedCornerShape(16.dp)
}

fun modePanelAccentColor(
    complexTestingEnabled: Boolean,
    superComplexModeEnabled: Boolean,
    haymanModeEnabled: Boolean,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    error: Color,
    outline: Color,
    calibrationModeEnabled: Boolean = false
): Color = when {
    haymanModeEnabled -> error
    superComplexModeEnabled -> tertiary
    calibrationModeEnabled -> VioletTilt
    complexTestingEnabled -> secondary
    else -> outline
}

data class CockpitCellData(
    val label: String,
    val value: String,
    val color: Color
)

/**
 * Distinct 4-cell technical header strip rendered above the fold in Complex / Super Complex / Hayman modes.
 */
@Composable
fun ModeTelemetryMatrixRow(
    cells: List<CockpitCellData>,
    accentColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        cells.forEach { cell ->
            Surface(
                modifier = Modifier.weight(1f),
                shape = shape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 4.dp else 5.dp,
                        vertical = if (compact) 1.dp else 2.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Text(
                        text = cell.label,
                        style = MonoMetricStyle.copy(
                            fontSize = if (compact) 7.5.sp else 8.sp,
                            lineHeight = if (compact) 9.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = cell.value,
                        style = MonoMetricStyle.copy(
                            fontSize = if (compact) 9.sp else 10.sp,
                            lineHeight = if (compact) 10.5.sp else 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = cell.color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Vertical Instrument Rail shown beside the Canvas in Complex / Super Complex / Hayman modes.
 * Provides live 0-4096 force column, secondary EMF/velocity column, tilt dial, and EMR/VSync status LEDs.
 */
@Composable
fun CanvasSideInstrumentRail(
    sample: StylusTelemetrySample,
    emfSnapshot: EmfTelemetrySnapshot,
    superComplexState: SuperComplexTelemetryState,
    superComplexModeEnabled: Boolean,
    haymanModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val forceColor = MaterialTheme.colorScheme.secondary
    val hoverColor = MaterialTheme.colorScheme.primary
    val accentColor = when {
        haymanModeEnabled -> MaterialTheme.colorScheme.error
        superComplexModeEnabled -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val panelShape = if (superComplexModeEnabled || haymanModeEnabled) RoundedCornerShape(4.dp) else RoundedCornerShape(6.dp)

    Surface(
        modifier = modifier.width(66.dp).fillMaxHeight(),
        shape = panelShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.72f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            val showTiltDial = maxHeight >= 145.dp
            val showSecondaryFooter = maxHeight >= 90.dp
            val showHeaderPill = maxHeight >= 48.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (maxHeight < 64.dp) 1.dp else 3.dp)
            ) {
                if (showHeaderPill) {
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = accentColor.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                haymanModeEnabled -> "HAYMAN"
                                superComplexModeEnabled -> "HYPER"
                                else -> "BENCH"
                            },
                            style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Dual vertical telemetry meters: Pressure (Left) + EMF/Velocity (Right)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    // 0-4096 Pressure meter
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(20.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val norm = (sample.pressureLevel4096 / 4096f).coerceIn(0f, 1f)
                            drawRect(color = trackColor.copy(alpha = 0.45f))
                            val barH = size.height * norm
                            if (barH > 0f) {
                                drawRect(
                                    color = forceColor,
                                    topLeft = Offset(0f, size.height - barH),
                                    size = Size(size.width, barH)
                                )
                            }
                            listOf(0.25f, 0.5f, 0.75f).forEach { tick ->
                                val y = size.height * tick
                                drawLine(
                                    color = Color.White.copy(alpha = 0.25f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                            }
                        }
                    }

                    // Secondary live meter: Velocity (Super) or EMF Delta (Complex/Hayman)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val secNorm = if (superComplexModeEnabled) {
                                (superComplexState.currentVelocityPxMs / 8f).coerceIn(0f, 1f)
                            } else {
                                (emfSnapshot.deltaUt / 25f).coerceIn(0f, 1f)
                            }
                            drawRect(color = trackColor.copy(alpha = 0.45f))
                            val barH = size.height * secNorm
                            if (barH > 0f) {
                                drawRect(
                                    color = accentColor,
                                    topLeft = Offset(0f, size.height - barH),
                                    size = Size(size.width, barH)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "P:${sample.pressureLevel4096}",
                    style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = forceColor,
                    maxLines = 1
                )

                if (showTiltDial) {
                    Canvas(modifier = Modifier.size(36.dp)) {
                        val r = size.minDimension / 2f - 2.dp.toPx()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawCircle(accentColor.copy(alpha = 0.4f), radius = r, center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
                        drawLine(accentColor.copy(alpha = 0.25f), Offset(cx - r, cy), Offset(cx + r, cy), 1f)
                        drawLine(accentColor.copy(alpha = 0.25f), Offset(cx, cy - r), Offset(cx, cy + r), 1f)
                        val normTilt = (sample.tiltDeg.coerceIn(0f, 90f) / 90f)
                        val rad = Math.toRadians(sample.orientationDeg.toDouble() - 90.0)
                        val tx = cx + (cos(rad) * r * normTilt).toFloat()
                        val ty = cy + (sin(rad) * r * normTilt).toFloat()
                        drawLine(VioletTilt, Offset(cx, cy), Offset(tx, ty), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(hoverColor, radius = 2.5.dp.toPx(), center = Offset(tx, ty))
                    }

                    Text(
                        text = String.format(Locale.US, "T:%.0f°", sample.tiltDeg),
                        style = MonoMetricStyle.copy(fontSize = 9.sp),
                        color = VioletTilt
                    )
                }

                if (showSecondaryFooter) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = (if (emfSnapshot.emrCoilLocked) forceColor else hoverColor).copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, (if (emfSnapshot.emrCoilLocked) forceColor else hoverColor).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (emfSnapshot.emrCoilLocked) "EMR" else "SCAN",
                            style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                            color = if (emfSnapshot.emrCoilLocked) forceColor else hoverColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Multi-pointer matrix bar for Hayman Mode on Canvas showing every active finger/stylus pointer live.
 */
@Composable
fun HaymanPointerMatrixBar(
    haymanState: HaymanTelemetryState,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (haymanState.legacyAndroid8To11Mode) "8–11 MATRIX" else "PTR MATRIX",
                style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.error
            )
            if (haymanState.activePointers.isEmpty()) {
                Text(
                    text = "Max:${haymanState.maxConcurrentPointers} • F↔S:${haymanState.fingerVsStylusSwitches} • Touch Finger + S Pen",
                    style = MonoMetricStyle.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    haymanState.activePointers.take(3).forEach { ptr ->
                        val color = if (ptr.toolKind == StylusToolKind.FINGER) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = color.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "#%d %s (%.0f,%.0f)",
                                    ptr.id,
                                    ptr.toolKind.name.take(3),
                                    ptr.x,
                                    ptr.y
                                ),
                                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = color,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Real-time rolling latency & frame-delta oscilloscope used in Hover & Touch Delay Lab (Complex / Super Complex).
 */
@Composable
fun LatencyWaveformCanvasCard(
    samples: List<StylusTelemetrySample>,
    latencyMetrics: LatencyMetrics,
    superComplexState: SuperComplexTelemetryState,
    superComplexModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val latColor = MaterialTheme.colorScheme.primary
    val frameColor = MaterialTheme.colorScheme.secondary
    val budgetColor = MaterialTheme.colorScheme.error
    val accent = if (superComplexModeEnabled) MaterialTheme.colorScheme.tertiary else latColor

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.78f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (superComplexModeEnabled) "HYPER-CHRONO LATENCY & VSYNC SCOPE" else "LIVE LATENCY & VSYNC WAVEFORM",
                    style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(
                    text = String.format(Locale.US, "Budget %.1fms", latencyMetrics.frameBudgetMs),
                    color = latColor,
                    compact = true
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    for (r in 0..3) {
                        val y = h * r / 3f
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), 1f)
                    }

                    val maxMs = ((samples.maxOfOrNull { maxOf(it.inputLatencyMs, it.frameRenderDeltaMs) } ?: 25.0)
                        .coerceAtLeast(latencyMetrics.frameBudgetMs * 1.4)).toFloat()

                    val budgetY = h - (latencyMetrics.frameBudgetMs.toFloat() / maxMs).coerceIn(0f, 1f) * h
                    drawLine(
                        color = budgetColor.copy(alpha = 0.7f),
                        start = Offset(0f, budgetY),
                        end = Offset(w, budgetY),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )

                    if (samples.size < 2) return@Canvas
                    val latPath = Path()
                    val framePath = Path()
                    samples.forEachIndexed { idx, s ->
                        val x = (idx.toFloat() / (samples.size - 1).toFloat()) * w
                        val ly = h - (s.inputLatencyMs.toFloat() / maxMs).coerceIn(0f, 1f) * h
                        val fy = h - (s.frameRenderDeltaMs.toFloat() / maxMs).coerceIn(0f, 1f) * h
                        if (idx == 0) {
                            latPath.moveTo(x, ly)
                            framePath.moveTo(x, fy)
                        } else {
                            latPath.lineTo(x, ly)
                            framePath.lineTo(x, fy)
                        }
                    }
                    drawPath(latPath, color = latColor, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(framePath, color = frameColor, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                if (samples.size < 2) {
                    Text(
                        text = "Hover or tap target pad to stream input vs VSync latency curve",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "P_down: %d • P_up: %d", superComplexState.initialTouchActivation4096, superComplexState.lastLiftOffPressure4096),
                    style = MonoMetricStyle.copy(fontSize = 10.sp),
                    color = frameColor
                )
                Text(
                    text = String.format(Locale.US, "Miss: %.1f%% • %.2fx", superComplexState.vsyncMissRatePct, superComplexState.batchCompressionRatio),
                    style = MonoMetricStyle.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

/**
 * Aircraft-style Pitch/Roll Attitude Horizon + HID Signal Matrix for Air & BT screen in Complex / Super Complex modes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AirBtHorizonAndSignalMatrix(
    imu: ImuMotionSnapshot,
    rawPacket: RawMotionPacket,
    emfSnapshot: EmfTelemetrySnapshot,
    superComplexState: SuperComplexTelemetryState,
    sample: StylusTelemetrySample,
    superComplexModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val horizonColor = MaterialTheme.colorScheme.primary
    val rollColor = MaterialTheme.colorScheme.secondary
    val activeColor = MaterialTheme.colorScheme.tertiary
    val borderAccent = if (superComplexModeEnabled) activeColor else horizonColor

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, borderAccent.copy(alpha = 0.78f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (superComplexModeEnabled) "6-AXIS AIR ATTITUDE HORIZON & HID MATRIX" else "IMU ATTITUDE HORIZON & HID SIGNALS",
                    style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                    color = borderAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(
                    text = if (emfSnapshot.emrCoilLocked) "EMR LOCK" else "IDLE",
                    color = if (emfSnapshot.emrCoilLocked) rollColor else horizonColor,
                    compact = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(35.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    val r = size.minDimension / 2f - 4.dp.toPx()
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    drawCircle(horizonColor.copy(alpha = 0.45f), radius = r, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                    val pitchOffset = (imu.pitchDeg.coerceIn(-45f, 45f) / 45f) * (r * 0.55f)
                    val rollRad = Math.toRadians(imu.rollDeg.toDouble())
                    val dx = (cos(rollRad) * r * 0.78f).toFloat()
                    val dy = (sin(rollRad) * r * 0.78f).toFloat()

                    drawLine(
                        color = horizonColor,
                        start = Offset(cx - dx, cy + pitchOffset - dy),
                        end = Offset(cx + dx, cy + pitchOffset + dy),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(rollColor, Offset(cx - 10.dp.toPx(), cy), Offset(cx + 10.dp.toPx(), cy), strokeWidth = 2.dp.toPx())
                    drawCircle(activeColor, radius = 3.dp.toPx(), center = Offset(cx, cy))
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "Yaw:   %+.1f°", imu.yawDeg),
                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = horizonColor
                    )
                    Text(
                        text = String.format(Locale.US, "Pitch: %+.1f°", imu.pitchDeg),
                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = rollColor
                    )
                    Text(
                        text = String.format(Locale.US, "Roll:  %+.1f°", imu.rollDeg),
                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = VioletTilt
                    )
                    Text(
                        text = String.format(Locale.US, "EMF: %.1f µT • Miss %.1f%%", emfSnapshot.magnitudeUt, superComplexState.vsyncMissRatePct),
                        style = MonoMetricStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SignalBitChip("BTN_1", sample.primaryButtonPressed)
                SignalBitChip("BTN_2", sample.secondaryButtonPressed)
                SignalBitChip("EMR_COIL", emfSnapshot.emrCoilLocked)
                SignalBitChip("ERASER", sample.toolKind == StylusToolKind.ERASER)
                SignalBitChip("SRC:${rawPacket.sourceHex}", rawPacket.sourceHex != "0x0000")
                SignalBitChip("MASK:${rawPacket.buttonStateHex}", rawPacket.buttonStateHex != "0x0000")
            }
        }
    }
}

@Composable
private fun SignalBitChip(label: String, active: Boolean) {
    val activeColor = MaterialTheme.colorScheme.secondary
    val idleColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = if (active) activeColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (active) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = if (active) activeColor else idleColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * Cross-session Latency & Sampling Rate comparison chart for DataLogsScreen in Complex / Super Complex / Hayman modes.
 */
@Composable
fun DataLogsComparisonChartCard(
    sessions: List<TestSessionEntity>,
    superComplexModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val latColor = MaterialTheme.colorScheme.primary
    val hzColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val recent = sessions.take(8).reversed()
    val accent = if (superComplexModeEnabled) MaterialTheme.colorScheme.tertiary else latColor

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.78f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (superComplexModeEnabled) "HYPER BENCHMARK MATRIX (LATENCY vs HZ)" else "SESSION LATENCY & HZ BENCHMARK",
                    style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(text = "${sessions.size} runs", color = hzColor, compact = true)
            }

            if (recent.isEmpty()) {
                Text(
                    text = "Save 1 or more test sessions to visualize latency vs polling rate trends across Note 8–20 runs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxLat = recent.maxOf { it.avgLatencyMs }.coerceAtLeast(10.0).toFloat()
                val maxHz = recent.maxOf { it.avgSamplingHz }.coerceAtLeast(120.0).toFloat()

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                ) {
                    val count = recent.size.coerceAtLeast(1)
                    val groupGap = 8.dp.toPx()
                    val groupW = ((size.width - groupGap * (count - 1)) / count).coerceAtLeast(8f)
                    val barW = (groupW * 0.44f).coerceAtLeast(3f)

                    recent.forEachIndexed { idx, s ->
                        val gx = idx * (groupW + groupGap)
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(gx, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        val latH = (s.avgLatencyMs.toFloat() / maxLat).coerceIn(0.08f, 1f) * size.height
                        drawRoundRect(
                            color = latColor,
                            topLeft = Offset(gx, size.height - latH),
                            size = Size(barW, latH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )

                        val hzX = gx + barW + 2.dp.toPx()
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(hzX, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        val hzH = (s.avgSamplingHz.toFloat() / maxHz).coerceIn(0.08f, 1f) * size.height
                        drawRoundRect(
                            color = hzColor,
                            topLeft = Offset(hzX, size.height - hzH),
                            size = Size(barW, hzH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, "Best Avg Lat: %.2f ms", recent.minOf { it.avgLatencyMs }),
                        style = MonoMetricStyle.copy(fontSize = 11.sp),
                        color = latColor
                    )
                    Text(
                        text = String.format(Locale.US, "Peak Poll: %.0f Hz", recent.maxOf { it.peakSamplingHz }),
                        style = MonoMetricStyle.copy(fontSize = 11.sp),
                        color = hzColor
                    )
                }
            }
        }
    }
}

/**
 * Pro Calibration Mode Force-Curve Linearity, Corner Tolerance & Drift Audit Card.
 */
@Composable
fun CalibrationAuditCard(
    calibrationState: com.example.data.model.CalibrationTelemetryState,
    buckets: List<Int>,
    modifier: Modifier = Modifier
) {
    val accent = VioletTilt
    val forceColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.copy(alpha = 0.06f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PRO CALIBRATION & LINEARITY AUDIT",
                    style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                StatusBadge(text = calibrationState.calibrationGrade, color = accent, compact = true)
            }

            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData(
                        "FORCE CURVE",
                        String.format(Locale.US, "%.0f%%", calibrationState.pressureCurveLinearityPct),
                        forceColor
                    ),
                    CockpitCellData(
                        "EDGE SWEEP",
                        String.format(Locale.US, "%.0f%%", calibrationState.edgeCornerCoveragePct),
                        MaterialTheme.colorScheme.primary
                    ),
                    CockpitCellData(
                        "RAD DRIFT",
                        String.format(Locale.US, "%.2fpx", calibrationState.radialDriftPx),
                        MaterialTheme.colorScheme.tertiary
                    ),
                    CockpitCellData(
                        "AZIMUTH",
                        String.format(Locale.US, "%.0f°", calibrationState.tiltAzimuthCoverageDeg),
                        accent
                    )
                ),
                accentColor = accent,
                shape = RoundedCornerShape(4.dp)
            )

            // 16-bucket pressure ramp audit bars with ideal linear target line
            val maxHit = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas
                    val count = buckets.size.coerceAtLeast(1)
                    val gap = 3.dp.toPx()
                    val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(2f)

                    buckets.forEachIndexed { idx, hits ->
                        val bx = idx * (barW + gap)
                        drawRect(color = trackColor.copy(alpha = 0.4f), topLeft = Offset(bx, 0f), size = Size(barW, h))
                        val normH = (hits.toFloat() / maxHit.toFloat()).coerceIn(0f, 1f) * h
                        if (hits > 0) {
                            drawRect(
                                color = if (idx >= 12) accent else forceColor,
                                topLeft = Offset(bx, h - normH),
                                size = Size(barW, normH)
                            )
                        }
                    }
                    // Ideal diagonal ramp overlay
                    drawLine(
                        color = accent.copy(alpha = 0.8f),
                        start = Offset(0f, h),
                        end = Offset(w, 0f),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Bins Hit: %d/16 • Hover Z Stability: %.0f%% • Sweep 4x6 edges + 0→4096 ramp",
                    calibrationState.testedPressureBins,
                    calibrationState.hoverHeightStabilityPct
                ),
                style = MonoMetricStyle.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
