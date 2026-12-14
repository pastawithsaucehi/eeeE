package com.example.ui.components

import android.view.MotionEvent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeviceResponseSnapshot
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SuperComplexTelemetryState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Dedicated live 3-way hardware telemetry bridge:
 * 1) S Pen Hovering Reading (Z-height, hover coil coupling, tilt/azimuth, hover pkts)
 * 2) S Pen Touching Reading (0-4096 ADC, nib force mN, ellipse, dP/dt, touch pkts)
 * 3) Device Responding Reaction (IRQ->UI ms, VSync Choreographer frame, ACK seq, Display Echo)
 */
@Composable
fun SPenHoverTouchDeviceResponseCard(
    deviceProfile: NoteDeviceProfile,
    currentSample: StylusTelemetrySample,
    lastHoverReading: StylusTelemetrySample?,
    lastTouchReading: StylusTelemetrySample?,
    deviceResponseState: DeviceResponseSnapshot,
    waveformBuffer: List<StylusTelemetrySample>,
    rawMotionPacket: RawMotionPacket,
    superComplexState: SuperComplexTelemetryState,
    liquidGlassEnabled: Boolean,
    onMotionEvent: (MotionEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val infiniteTransition = rememberInfiniteTransition(label = "hover_touch_device_pulse")
    val sweepPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_phase"
    )

    val isHoverNow = deviceResponseState.isHoverActiveNow
    val isTouchNow = deviceResponseState.isTouchActiveNow
    val activeAccent = when {
        isTouchNow -> secondary
        isHoverNow -> primary
        deviceResponseState.deviceAckSeq > 0L -> VioletTilt
        else -> outline
    }
    val topBadgeText = when {
        isTouchNow -> "TOUCHING NOW"
        isHoverNow -> "HOVERING NOW"
        deviceResponseState.deviceAckSeq > 0L -> "ACK #${deviceResponseState.deviceAckSeq}"
        else -> "WAIT INPUT"
    }

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.5.dp, activeAccent.copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_hover_touch_device_card")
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
                    Icon(Icons.Filled.Sensors, contentDescription = null, tint = activeAccent, modifier = Modifier.size(16.dp))
                    Column {
                        Text(
                            text = "S Pen Hover, Touch & Device Response",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Real-time Hover Z vs Contact Force vs Kernel/VSync Echo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusBadge(text = topBadgeText, color = activeAccent)
            }

            // 3-Column Live Hardware Readout: HOVER | TOUCHING | DEVICE RESPONDING
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Panel 1: S PEN HOVER READING
                val h = lastHoverReading
                val hoverBadge = when {
                    isHoverNow -> "LIVE"
                    h != null -> "LATCH"
                    else -> "IDLE"
                }
                val hoverCol = if (isHoverNow) primary else if (h != null) VioletTilt else outline
                TelemetryColumnBox(
                    title = "S PEN HOVER",
                    badge = hoverBadge,
                    accent = hoverCol,
                    rows = listOf(
                        "Z-Dist" to if (h != null) String.format(Locale.US, "%.2fmm", h.hoverDistance) else "--",
                        "XY" to if (h != null) String.format(Locale.US, "%.0f,%.0f", h.x, h.y) else "--",
                        "Tilt/Az" to if (h != null) String.format(Locale.US, "%.0f°/%.0f°", h.tiltDeg, h.orientationDeg) else "--",
                        "Coil" to String.format(Locale.US, "%.0f%%", deviceResponseState.emrCoilCouplingPct),
                        "Pkts" to "${deviceResponseState.hoverEventsTotal}"
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wacom_hover_reading_panel")
                )

                // Panel 2: S PEN TOUCHING READING
                val t = lastTouchReading
                val touchBadge = when {
                    isTouchNow -> "LIVE"
                    t != null -> "LATCH"
                    else -> "IDLE"
                }
                val touchCol = if (isTouchNow) secondary else if (t != null) primary else outline
                TelemetryColumnBox(
                    title = "S PEN TOUCH",
                    badge = touchBadge,
                    accent = touchCol,
                    rows = listOf(
                        "ADC" to if (t != null) "${t.pressureLevel4096}/4096" else "--",
                        "Force" to if (t != null) String.format(Locale.US, "%.0fmN", t.pressure * 356.8f) else "--",
                        "Ellip" to String.format(Locale.US, "%.0f×%.0f", rawMotionPacket.toolMajor, rawMotionPacket.toolMinor),
                        "dP/dt" to String.format(Locale.US, "%.1f/ms", superComplexState.currentDpDtPerMs),
                        "Pkts" to "${deviceResponseState.touchEventsTotal}"
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wacom_touch_reading_panel")
                )

                // Panel 3: DEVICE RESPONDING
                val devCol = if (isTouchNow || isHoverNow) secondary else if (deviceResponseState.deviceAckSeq > 0L) VioletTilt else outline
                val shortStage = when {
                    isTouchNow -> "INK RASTER"
                    isHoverNow -> "HOVER TRK"
                    deviceResponseState.deviceAckSeq > 0L -> "ACK IDLE"
                    else -> "WAIT IRQ"
                }
                TelemetryColumnBox(
                    title = "DEVICE ECHO",
                    badge = shortStage,
                    accent = devCol,
                    rows = listOf(
                        "ACK#" to "${deviceResponseState.deviceAckSeq}",
                        "IRQ" to String.format(Locale.US, "%.2fms", deviceResponseState.irqDispatchLatencyMs),
                        "VSync" to String.format(Locale.US, "%.2fms", deviceResponseState.choreographerFrameMs),
                        "Margn" to String.format(Locale.US, "%.1fms", deviceResponseState.frameBudgetMarginMs),
                        "Hz" to String.format(Locale.US, "%.0fHz", deviceProfile.measuredRefreshHz)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wacom_device_response_panel")
                )
            }

            // Interactive Dual Hover/Touch -> Device Response Visualizer Pad
            Surface(
                shape = RoundedCornerShape(if (liquidGlassEnabled) 14.dp else 10.dp),
                color = bgColor,
                border = BorderStroke(1.2.dp, activeAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("wacom_hover_touch_probe_canvas")
                    ) {
                        val w = size.width
                        val h = size.height

                        // Dividers separating Hover Radar | Impulse Scope | Device Echo
                        drawLine(outline.copy(alpha = 0.25f), Offset(w * 0.32f, 0f), Offset(w * 0.32f, h), 1f)
                        drawLine(outline.copy(alpha = 0.25f), Offset(w * 0.68f, 0f), Offset(w * 0.68f, h), 1f)

                        // ZONE 1: Hover Z-Field Concentric Ring
                        val hCx = w * 0.16f
                        val hCy = h * 0.52f
                        val maxR = minOf(w * 0.13f, h * 0.36f).coerceAtLeast(18f)
                        val hoverFrac = (lastHoverReading?.hoverDistance ?: 0.5f).coerceIn(0.05f, 1.0f)
                        listOf(0.35f, 0.68f, 1.0f).forEach { ring ->
                            drawCircle(
                                color = primary.copy(alpha = if (isHoverNow) 0.5f else 0.22f),
                                radius = maxR * ring,
                                center = Offset(hCx, hCy),
                                style = Stroke(1.2.dp.toPx())
                            )
                        }
                        val activeRingR = maxR * (1.05f - hoverFrac * 0.75f)
                        drawCircle(
                            color = if (isHoverNow) primary else VioletTilt.copy(alpha = 0.6f),
                            radius = activeRingR,
                            center = Offset(hCx, hCy),
                            style = Stroke(2.2.dp.toPx())
                        )
                        drawCircle(
                            color = if (isHoverNow) primary else outline,
                            radius = 4.dp.toPx(),
                            center = Offset(hCx, hCy)
                        )

                        // ZONE 2: Hover (Cyan) vs Touch Force (Green) vs Device Response (Violet) Waveform
                        val midL = w * 0.34f
                        val midW = w * 0.32f
                        val midTop = h * 0.20f
                        val midH = h * 0.64f
                        drawRect(
                            color = outline.copy(alpha = 0.25f),
                            topLeft = Offset(midL, midTop),
                            size = Size(midW, midH),
                            style = Stroke(1f)
                        )
                        val recent = waveformBuffer.takeLast(24)
                        if (recent.size >= 2) {
                            val touchPath = Path()
                            val hoverPath = Path()
                            recent.forEachIndexed { idx, s ->
                                val px = midL + (idx / (recent.size - 1).toFloat()) * midW
                                val ty = midTop + midH - s.pressure.coerceIn(0f, 1f) * midH
                                val hy = midTop + midH - (if (s.isHovering) (1f - s.hoverDistance.coerceIn(0f, 1f)) else 0.08f) * midH
                                if (idx == 0) {
                                    touchPath.moveTo(px, ty)
                                    hoverPath.moveTo(px, hy)
                                } else {
                                    touchPath.lineTo(px, ty)
                                    hoverPath.lineTo(px, hy)
                                }
                            }
                            drawPath(hoverPath, color = primary, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(touchPath, color = secondary, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                        } else {
                            // Standby scan trace
                            val scanPath = Path()
                            for (i in 0..20) {
                                val f = i / 20f
                                val px = midL + f * midW
                                val py = midTop + midH * (0.5f + 0.14f * sin((f * 3f + sweepPhase) * 2f * PI.toFloat()))
                                if (i == 0) scanPath.moveTo(px, py) else scanPath.lineTo(px, py)
                            }
                            drawPath(scanPath, color = primary.copy(alpha = 0.5f), style = Stroke(1.4.dp.toPx()))
                        }

                        // ZONE 3: Device Responding Pulse & VSync Echo Box
                        val dCx = w * 0.84f
                        val dCy = h * 0.52f
                        val dR = minOf(w * 0.13f, h * 0.36f).coerceAtLeast(18f)
                        val pulseR = dR * (0.45f + 0.55f * sweepPhase)
                        drawCircle(
                            color = activeAccent.copy(alpha = (1f - sweepPhase) * (if (isTouchNow || isHoverNow) 0.85f else 0.35f)),
                            radius = pulseR,
                            center = Offset(dCx, dCy),
                            style = Stroke(2.dp.toPx())
                        )
                        drawRoundRect(
                            color = activeAccent.copy(alpha = if (deviceResponseState.deviceAckSeq > 0L) 0.8f else 0.35f),
                            topLeft = Offset(dCx - dR * 0.72f, dCy - dR * 0.62f),
                            size = Size(dR * 1.44f, dR * 1.24f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(1.6.dp.toPx())
                        )
                        // Device echoed cursor cross
                        val ex = (deviceResponseState.deviceEchoX / 600f).coerceIn(0.15f, 0.85f)
                        val ey = (deviceResponseState.deviceEchoY / 600f).coerceIn(0.15f, 0.85f)
                        val echoPx = (dCx - dR * 0.65f) + ex * dR * 1.3f
                        val echoPy = (dCy - dR * 0.55f) + ey * dR * 1.1f
                        drawCircle(
                            color = if (isTouchNow) secondary else if (isHoverNow) primary else tertiary,
                            radius = if (isTouchNow) 4.2.dp.toPx() else 3.dp.toPx(),
                            center = Offset(echoPx, echoPy)
                        )
                    }

                    Text(
                        text = "HOVER Z",
                        style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = primary,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 5.dp)
                    )
                    Text(
                        text = "HOVER vs TOUCH",
                        style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = secondary,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 5.dp)
                    )
                    Text(
                        text = "DEVICE ECHO",
                        style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = activeAccent,
                        modifier = Modifier.align(Alignment.TopEnd).padding(end = 8.dp, top = 5.dp)
                    )

                    Text(
                        text = "${deviceResponseState.responseStage} • TOOL=${deviceResponseState.activeToolLabel} • H→T=${String.format(Locale.US, "%.1fms", deviceResponseState.hoverToTouchSnapMs)}",
                        style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = activeAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("wacom_device_response_stage_text")
                    )

                    RawStylusCaptureOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("wacom_hover_touch_overlay"),
                        onMotionEvent = onMotionEvent
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryColumnBox(
    title: String,
    badge: String,
    accent: Color,
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
                Text(
                    text = badge,
                    style = MonoMetricStyle.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1
                )
            }
            rows.forEach { (k, v) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = k,
                        style = MonoMetricStyle.copy(fontSize = 8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = v,
                        style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

/**
 * Ultra-Complex ASIC Module #5:
 * Euler-Rodrigues Quaternion q = w + xi + yj + zk, SO(3) Rotation Matrix, & EMR Laplacian ∇²Φ.
 */
@Composable
fun EmrLaplacianAndQuaternionCard(
    currentSample: StylusTelemetrySample,
    imuSnapshot: ImuMotionSnapshot,
    emfSnapshot: EmfTelemetrySnapshot,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val halfTilt = Math.toRadians(currentSample.tiltDeg.toDouble()) * 0.5
    val azRad = Math.toRadians(currentSample.orientationDeg.toDouble())
    val rollRad = Math.toRadians(imuSnapshot.rollDeg.toDouble()) * 0.5

    val qw = (cos(halfTilt) * cos(rollRad)).toFloat()
    val qx = (sin(halfTilt) * cos(azRad)).toFloat()
    val qy = (sin(halfTilt) * sin(azRad)).toFloat()
    val qz = (cos(halfTilt) * sin(rollRad)).toFloat()
    val qNorm = max(0.001f, sqrt(qw * qw + qx * qx + qy * qy + qz * qz))
    val w = qw / qNorm
    val x = qx / qNorm
    val y = qy / qNorm
    val z = qz / qNorm

    val r00 = 1f - 2f * (y * y + z * z)
    val r01 = 2f * (x * y - z * w)
    val r02 = 2f * (x * z + y * w)
    val r10 = 2f * (x * y + z * w)
    val r11 = 1f - 2f * (x * x + z * z)
    val r12 = 2f * (y * z - x * w)
    val r20 = 2f * (x * z - y * w)
    val r21 = 2f * (y * z + x * w)
    val r22 = 1f - 2f * (x * x + y * y)

    val laplacianPhi = (-4f * (emfSnapshot.deltaUt + 1.2f) * stressMode.gain)
    val curlB = sqrt(imuSnapshot.gyroX * imuSnapshot.gyroX + imuSnapshot.gyroY * imuSnapshot.gyroY + emfSnapshot.deltaUt * 0.1f) * stressMode.gain
    val poyntingFlux = abs(laplacianPhi * curlB) * 0.125f

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_laplacian_quaternion_card")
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
                    Icon(Icons.Filled.Explore, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                    Text(
                        text = "SO(3) Quaternion ℍ & EMR Laplacian ∇²Φ",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = String.format(Locale.US, "S=%.1fµW", poyntingFlux), color = VioletTilt)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 3D Projected Pen Vector Gimbal Sphere
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(0.42f).fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val r = (minOf(size.width, size.height) * 0.42f).coerceAtLeast(18f)
                        drawCircle(outline.copy(alpha = 0.32f), radius = r, center = Offset(cx, cy), style = Stroke(1f))
                        drawOval(
                            color = primary.copy(alpha = 0.28f),
                            topLeft = Offset(cx - r, cy - r * 0.38f),
                            size = Size(r * 2f, r * 0.76f),
                            style = Stroke(1f)
                        )
                        // Projected Z-axis tip of stylus normal (r02, r12, r22)
                        val tipX = cx + r02 * r * 0.92f
                        val tipY = cy - r12 * r * 0.92f
                        drawLine(VioletTilt, Offset(cx, cy), Offset(tipX, tipY), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(secondary, radius = 4.dp.toPx(), center = Offset(tipX, tipY))
                        // Orthogonal X-axis basis vector
                        drawLine(primary.copy(alpha = 0.7f), Offset(cx, cy), Offset(cx + r00 * r * 0.65f, cy - r10 * r * 0.65f), strokeWidth = 1.4.dp.toPx())
                    }
                }

                // SO(3) Matrix + Maxwell Equations Readout
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(0.58f).fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "q=%.2f%+.2fi%+.2fj%+.2fk", w, x, y, z),
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = VioletTilt,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        Text(
                            text = String.format(Locale.US, "⎡%+.2f %+.2f %+.2f⎤", r00, r01, r02),
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                            color = primary,
                            maxLines = 1
                        )
                        Text(
                            text = String.format(Locale.US, "⎢%+.2f %+.2f %+.2f⎥", r10, r11, r12),
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                            color = primary,
                            maxLines = 1
                        )
                        Text(
                            text = String.format(Locale.US, "⎣%+.2f %+.2f %+.2f⎦", r20, r21, r22),
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                            color = primary,
                            maxLines = 1
                        )
                        Text(
                            text = String.format(Locale.US, "∇²Φ=%.1f V/m² • |∇×B|=%.2f", laplacianPhi, curlB),
                            style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                            color = tertiary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Ultra-Complex ASIC Module #6:
 * 531.25 kHz PLL Phase-Noise Spectrum L(f) dBc/Hz & Wacom 1/100mm Sub-Pixel Bilinear Kernel.
 */
@Composable
fun PllPhaseNoiseAndSubpixelDitherCard(
    currentSample: StylusTelemetrySample,
    latencyMetrics: LatencyMetrics,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val offsetBandsDb = listOf(
        (-74f + (stressMode.gain - 1f) * 9f).coerceAtMost(-52f),
        (-86f + (stressMode.gain - 1f) * 8f).coerceAtMost(-60f),
        (-98f + (stressMode.gain - 1f) * 11f).coerceAtMost(-68f),
        (-114f + (stressMode.gain - 1f) * 10f).coerceAtMost(-76f),
        (-129f + (stressMode.gain - 1f) * 8f).coerceAtMost(-88f)
    )

    val fx = (currentSample.x - currentSample.x.toInt()).let { if (it < 0f) it + 1f else it }
    val fy = (currentSample.y - currentSample.y.toInt()).let { if (it < 0f) it + 1f else it }
    val w00 = (1f - fx) * (1f - fy)
    val w01 = fx * (1f - fy)
    val w10 = (1f - fx) * fy
    val w11 = fx * fy
    val micronX = currentSample.x * 18.5f
    val micronY = currentSample.y * 18.5f
    val loopBwKhz = (42.5f / stressMode.gain).coerceIn(8.0f, 64.0f)
    val phaseMarginDeg = (62.0f - (stressMode.gain - 1f) * 16f).coerceIn(14.0f, 75.0f)

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_pll_dither_card")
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
                    Icon(Icons.Filled.Waves, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "PLL Phase-Noise ℒ(f) & 10µm Bilinear Kernel",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = String.format(Locale.US, "φₘ=%.0f°", phaseMarginDeg), color = primary)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val cw = size.width
                    val ch = size.height
                    // -140 dBc/Hz floor dashed line
                    val floorY = ch * 0.88f
                    drawLine(
                        color = secondary.copy(alpha = 0.5f),
                        start = Offset(0f, floorY),
                        end = Offset(cw, floorY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    val pnPath = Path()
                    offsetBandsDb.forEachIndexed { idx, db ->
                        val px = (idx / (offsetBandsDb.size - 1).toFloat()) * cw
                        val norm = ((-db - 50f) / 95f).coerceIn(0.06f, 0.94f)
                        val py = norm * ch
                        if (idx == 0) pnPath.moveTo(px, py) else pnPath.lineTo(px, py)
                        drawCircle(if (stressMode == AsicStressMode.CHAOS_PLL) tertiary else primary, radius = 3.2.dp.toPx(), center = Offset(px, py))
                    }
                    drawPath(pnPath, color = primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "ℒ(10k)=%.0fdBc/Hz • BW=%.1fkHz • (µm):%.0f,%.0f • w=[%.2f,%.2f,%.2f,%.2f]",
                    offsetBandsDb[3],
                    loopBwKhz,
                    micronX,
                    micronY,
                    w00,
                    w01,
                    w10,
                    w11
                ),
                style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = String.format(
                    Locale.US,
                    "PLL Lock: %s • Clock Drift: %.2f ppm • Sub-Pixel Kernel: Σwᵢⱼ=1.000",
                    if (stressMode == AsicStressMode.CHAOS_PLL) "UNLOCKED" else "531.25kHz PHASE-LOCKED",
                    (latencyMetrics.lastFrameDeltaMs * 0.8 + 1.2) * stressMode.gain
                ),
                style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                color = if (stressMode == AsicStressMode.CHAOS_PLL) tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
