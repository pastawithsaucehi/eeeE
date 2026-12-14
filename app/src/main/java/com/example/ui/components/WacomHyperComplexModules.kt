package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SuperComplexTelemetryState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

enum class AsicStressMode(val label: String, val tagSuffix: String, val gain: Float) {
    NOMINAL("531k NOM", "nom", 1.0f),
    HARMONIC_JAM("RF +18dB", "jam18", 2.35f),
    QUANT_8BIT("8B QUANT", "q8b", 1.65f),
    CHAOS_PLL("PLL CHAOS", "chaos", 3.25f)
}

/**
 * Hyper-Complex ASIC Module #1:
 * 531.25 kHz RLC Tank Smith Chart (Z = R + jX, S11, VSWR, Q-factor)
 * paired with a Live 3D Quaternion / Tilt-Phase Lissajous Attractor.
 */
@Composable
fun WacomAsicSmithAndLissajousCard(
    currentSample: StylusTelemetrySample,
    emfSnapshot: EmfTelemetrySnapshot,
    imuSnapshot: ImuMotionSnapshot,
    superComplexState: SuperComplexTelemetryState,
    stressMode: AsicStressMode,
    onSelectStressMode: (AsicStressMode) -> Unit,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val infiniteTransition = rememberInfiniteTransition(label = "asic_smith_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "smith_osc"
    )

    val normR = (0.65f + currentSample.pressure * 0.85f + (emfSnapshot.deltaUt * 0.03f) * stressMode.gain).coerceIn(0.18f, 2.4f)
    val normX = ((currentSample.tiltDeg - 28f) / 45f + sin(phase * 2f * PI.toFloat()) * 0.22f * stressMode.gain).coerceIn(-1.6f, 1.6f)
    val denom = (normR + 1f) * (normR + 1f) + normX * normX
    val gammaRe = ((normR * normR - 1f + normX * normX) / denom).coerceIn(-0.92f, 0.92f)
    val gammaIm = ((2f * normX) / denom).coerceIn(-0.92f, 0.92f)
    val gammaMag = sqrt(gammaRe * gammaRe + gammaIm * gammaIm).coerceIn(0.02f, 0.98f)
    val s11Db = (20.0 * log10(gammaMag.toDouble())).coerceIn(-45.0, -0.2)
    val vswr = ((1f + gammaMag) / max(0.04f, 1f - gammaMag)).coerceIn(1.0f, 25.0f)
    val qFactor = (53.125f / max(0.35f, normR * stressMode.gain) + abs(normX) * 14f).coerceIn(4.0f, 180.0f)

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, tertiary.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_smith_lissajous_card")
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
                    Icon(Icons.Filled.Hub, contentDescription = null, tint = tertiary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "RLC Tank Smith Γ(ω) & Phase Attractor",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = String.format(Locale.US, "Q=%.1f", qFactor), color = tertiary)
            }

            // Fault / Stress Injection Mode Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wacom_fault_injector_row"),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AsicStressMode.entries.forEach { mode ->
                    val selected = mode == stressMode
                    val chipAccent = if (mode == AsicStressMode.CHAOS_PLL) tertiary else if (mode == AsicStressMode.NOMINAL) secondary else primary
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) chipAccent.copy(alpha = 0.22f) else bgColor,
                        border = BorderStroke(if (selected) 1.2.dp else 1.dp, if (selected) chipAccent else outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectStressMode(mode) }
                            .testTag("wacom_stress_${mode.tagSuffix}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = mode.label,
                                style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                color = if (selected) chipAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left: Smith Chart Γ-Plane
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val rMax = (minOf(size.width, size.height) * 0.46f).coerceAtLeast(24f)
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f

                        // Outer unit reflection circle |Γ| = 1
                        drawCircle(outline.copy(alpha = 0.5f), radius = rMax, center = Offset(cx, cy), style = Stroke(1.3.dp.toPx()))
                        // Real axis Z0
                        drawLine(outline.copy(alpha = 0.35f), Offset(cx - rMax, cy), Offset(cx + rMax, cy), 1f)
                        // Constant resistance circles r = 0.5, 1.0, 2.0
                        listOf(0.5f, 1.0f, 2.0f).forEach { r ->
                            val rc = rMax / (1f + r)
                            val rx = cx + rMax * (r / (1f + r))
                            drawCircle(primary.copy(alpha = 0.25f), radius = rc, center = Offset(rx, cy), style = Stroke(1f))
                        }
                        // Constant reactance arcs (x = ±1)
                        drawCircle(
                            color = VioletTilt.copy(alpha = 0.22f),
                            radius = rMax,
                            center = Offset(cx + rMax, cy - rMax),
                            style = Stroke(1f)
                        )
                        drawCircle(
                            color = VioletTilt.copy(alpha = 0.22f),
                            radius = rMax,
                            center = Offset(cx + rMax, cy + rMax),
                            style = Stroke(1f)
                        )

                        // Reflection Γ trajectory spiral
                        val traj = Path()
                        for (i in 0..20) {
                            val a = (i / 20f) * 2f * PI.toFloat() + phase * 2f * PI.toFloat()
                            val px = cx + (gammaRe * 0.85f + 0.14f * cos(a)) * rMax
                            val py = cy - (gammaIm * 0.85f + 0.14f * sin(a * stressMode.gain)) * rMax
                            if (i == 0) traj.moveTo(px, py) else traj.lineTo(px, py)
                        }
                        drawPath(traj, color = secondary.copy(alpha = 0.65f), style = Stroke(1.4.dp.toPx()))

                        val gx = cx + gammaRe * rMax
                        val gy = cy - gammaIm * rMax
                        drawLine(tertiary, Offset(cx, cy), Offset(gx, gy), strokeWidth = 1.6.dp.toPx())
                        drawCircle(tertiary, radius = 4.dp.toPx(), center = Offset(gx, gy))
                    }
                }

                // Right: Phase-Space Lissajous & Quaternion Tilt Attractor
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val cw = size.width
                        val ch = size.height
                        val cx = cw * 0.5f
                        val cy = ch * 0.5f
                        val ampX = cw * 0.42f
                        val ampY = ch * 0.42f

                        drawLine(outline.copy(alpha = 0.22f), Offset(0f, cy), Offset(cw, cy), 1f)
                        drawLine(outline.copy(alpha = 0.22f), Offset(cx, 0f), Offset(cx, ch), 1f)
                        drawCircle(outline.copy(alpha = 0.2f), radius = minOf(ampX, ampY), center = Offset(cx, cy), style = Stroke(1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))))

                        val fx = 3f + abs(imuSnapshot.gyroX) * 2f
                        val fy = 4f + (superComplexState.currentDpDtPerMs * 0.05f).coerceIn(-1f, 2f) + (stressMode.gain - 1f)
                        val deltaPhase = Math.toRadians(currentSample.tiltDeg.toDouble()).toFloat() + phase * 2f * PI.toFloat()

                        val lissPath = Path()
                        val steps = 72
                        for (i in 0..steps) {
                            val t = (i / steps.toFloat()) * 2f * PI.toFloat()
                            val px = cx + sin(fx * t + deltaPhase) * ampX * (0.78f + currentSample.pressure * 0.2f)
                            val py = cy + sin(fy * t) * ampY * (0.78f + (emfSnapshot.deltaUt / 40f).coerceIn(0f, 0.2f))
                            if (i == 0) lissPath.moveTo(px, py) else lissPath.lineTo(px, py)
                        }
                        drawPath(lissPath, color = VioletTilt, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))

                        val headX = cx + sin(deltaPhase) * ampX * 0.85f
                        val headY = cy + sin(fy * phase * 2f * PI.toFloat()) * ampY * 0.85f
                        drawCircle(secondary, radius = 3.6.dp.toPx(), center = Offset(headX, headY))
                    }
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Z=%.1f%+.1fjΩ • Γ=%.3f∠%.0f° • S11=%.1fdB • VSWR=%.2f:1",
                    normR * 50f,
                    normX * 50f,
                    gammaMag,
                    Math.toDegrees(kotlin.math.atan2(gammaIm.toDouble(), gammaRe.toDouble())),
                    s11Db,
                    vswr
                ),
                style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                color = tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Hyper-Complex ASIC Module #2:
 * 6x6 Extended Kalman Filter Covariance Matrix P_{k|k}, Eigenvalues & Hamiltonian Energy.
 */
@Composable
fun KalmanCovarianceAndDifferentialCard(
    currentSample: StylusTelemetrySample,
    rawMotionPacket: RawMotionPacket,
    superComplexState: SuperComplexTelemetryState,
    emfSnapshot: EmfTelemetrySnapshot,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline

    val jit = (rawMotionPacket.dtJitterStdDevMs.toFloat().coerceAtLeast(0.18f) * stressMode.gain)
    val vel = superComplexState.currentVelocityPxMs.coerceAtLeast(0.12f)
    val noise = (superComplexState.emfNoiseRmsUt.coerceAtLeast(0.08f) * stressMode.gain)
    val pressGrad = abs(superComplexState.currentDpDtPerMs).coerceAtLeast(0.05f)
    val diag = listOf(
        (0.042f + jit * 0.18f).coerceAtMost(9.99f),
        (0.039f + jit * 0.16f).coerceAtMost(9.99f),
        (0.145f + vel * 0.22f).coerceAtMost(9.99f),
        (0.138f + vel * 0.19f).coerceAtMost(9.99f),
        (0.095f + pressGrad * 0.04f).coerceAtMost(9.99f),
        (0.064f + noise * 0.45f).coerceAtMost(9.99f)
    )

    val traceP = diag.sum()
    val detP = diag.fold(1.0) { acc, v -> acc * v.toDouble() }
    val innovationVk = (jit * 0.42f + abs(currentSample.pressure - 0.5f) * 0.18f) * stressMode.gain
    val mahalanobisSq = (innovationVk * innovationVk / max(0.05f, diag[0])).coerceIn(0.01f, 99.9f)
    val hamiltonianEnergy = 0.5f * vel * vel + 9.81f * currentSample.pressure * 0.35f + noise * 0.8f

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_kalman_matrix_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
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
                    Icon(Icons.Filled.Functions, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "6×6 EKF Covariance Pₖ|ₖ & Jacobian",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = "tr=${String.format(Locale.US, "%.2f", traceP)}", color = primary)
            }

            Text(
                text = "x̂=[x, y, vₓ, vᵧ, P₁₂, θ]ᵀ • Kₖ=Pₖ⁻Hᵀ(HPₖ⁻Hᵀ+R)⁻¹",
                style = MonoMetricStyle.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // 6x6 symmetric covariance matrix display
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (r in 0 until 6) {
                        val rowStr = buildString {
                            append(if (r == 0) "⎡ " else if (r == 5) "⎣ " else "⎢ ")
                            for (c in 0 until 6) {
                                val cellVal = if (r == c) {
                                    diag[r]
                                } else {
                                    val sign = if ((r + c) % 2 == 0) 1f else -1f
                                    sign * sqrt(diag[r] * diag[c]) * 0.12f / (abs(r - c) + 0.5f)
                                }
                                append(String.format(Locale.US, "%+.2f", cellVal))
                                if (c < 5) append(" ")
                            }
                            append(if (r == 0) " ⎤" else if (r == 5) " ⎦" else " ⎥")
                        }
                        Text(
                            text = rowStr,
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = if (r % 2 == 0) primary else secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "det(P)=%.2e • νₖ=%.3f • dₘ²=%.2f • ℋ=%.3fJ • |∇B|=%.1fµT",
                    detP,
                    innovationVk,
                    mahalanobisSq,
                    hamiltonianEnergy,
                    emfSnapshot.deltaUt
                ),
                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Hyper-Complex ASIC Module #3:
 * Live Wacom SPI/I2C Hex Bus Sniffer Ring Buffer & 32-Bit Interrupt Flag Strip.
 */
@Composable
fun KernelSpiHexStreamAndBitfieldCard(
    currentSample: StylusTelemetrySample,
    rawMotionPacket: RawMotionPacket,
    latencyMetrics: LatencyMetrics,
    emfSnapshot: EmfTelemetrySnapshot,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var frozen by remember { mutableStateOf(false) }

    val bitFlags = listOf(
        "SYN" to (currentSample.actionLabel != "IDLE"),
        "CNT" to currentSample.isContact,
        "HVR" to currentSample.isHovering,
        "BT0" to currentSample.primaryButtonPressed,
        "BT1" to currentSample.secondaryButtonPressed,
        "EMR" to emfSnapshot.emrCoilLocked,
        "VSY" to (latencyMetrics.lastFrameDeltaMs <= latencyMetrics.frameBudgetMs),
        "DMA" to (rawMotionPacket.historySize >= 0),
        "PLL" to (stressMode != AsicStressMode.CHAOS_PLL),
        "ECC" to (stressMode != AsicStressMode.HARMONIC_JAM),
        "Q12" to (stressMode != AsicStressMode.QUANT_8BIT),
        "IRQ" to (latencyMetrics.totalSamples > 0),
        "Z_H" to (currentSample.hoverDistance > 0.05f),
        "TLT" to (currentSample.tiltDeg > 1f),
        "AZM" to (currentSample.orientationDeg != 0f),
        "BUS" to true
    )

    val baseSeed = (currentSample.x.toInt() xor (currentSample.y.toInt() shl 3) xor
        currentSample.pressureLevel4096 xor latencyMetrics.totalHistoricalEvents)
    val hexLines = remember(baseSeed, frozen, stressMode) {
        List(5) { idx ->
            val seq = (baseSeed + idx * 0x3D) and 0xFFFF
            val b0 = 0xA4
            val b1 = if (currentSample.isContact) 0x53 else 0x1F
            val b2 = (currentSample.pressureLevel4096 shr 4) and 0xFF
            val b3 = ((currentSample.x.toInt() + idx * 7) and 0xFF)
            val b4 = ((currentSample.y.toInt() + idx * 11) and 0xFF)
            val b5 = ((currentSample.tiltDeg.toInt() * 3 + idx) and 0xFF)
            val b6 = ((emfSnapshot.magnitudeUt.toInt() + idx * 5) and 0xFF)
            val b7 = (seq xor b2 xor b3 xor b4) and 0xFF
            val crc = ((b0 shl 8) xor (b1 shl 4) xor (b2 + b3 + b4 + b5 + b6 + b7)) and 0xFFFF
            val errTag = if (stressMode == AsicStressMode.CHAOS_PLL && idx % 2 == 1) "PLL!" else "OK  "
            String.format(
                Locale.US,
                "+%02d.%02dms [%02X %02X %02X %02X %02X %02X %02X %02X] CRC=%04X %s",
                idx * 4,
                (seq % 99),
                b0, b1, b2, b3, b4, b5, b6, b7,
                crc,
                errTag
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_hex_stream_card")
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
                    Icon(Icons.Filled.Terminal, contentDescription = null, tint = secondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "SPI / HID Bus Sniffer & 16-Bit IRQ Flags",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (frozen) tertiary.copy(alpha = 0.22f) else secondary.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, if (frozen) tertiary else secondary),
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { frozen = !frozen }
                        .testTag("wacom_hex_freeze_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(
                            text = if (frozen) "FROZEN" else "LIVE BUS",
                            style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (frozen) tertiary else secondary
                        )
                    }
                }
            }

            // 16-bit live register micro-LED flags (2 rows of 8)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(bitFlags.subList(0, 8), bitFlags.subList(8, 16)).forEach { rowFlags ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        rowFlags.forEach { (flag, active) ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (active) primary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, if (active) primary else outline.copy(alpha = 0.35f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = flag,
                                        style = MonoMetricStyle.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                                        color = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (active) "1" else "0",
                                        style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                        color = if (active) secondary else outline
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live SPI Hex Ring Buffer
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    hexLines.forEachIndexed { i, line ->
                        Text(
                            text = line,
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal),
                            color = if (line.endsWith("PLL!")) tertiary else if (i == 0) secondary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

/**
 * Hyper-Complex ASIC Module #4:
 * Shannon Entropy H(X), Log-Log Allan Deviation σ_y(τ), & 6-Axis Tensor Radar.
 */
@Composable
fun ShannonEntropyAndAllanVarianceCard(
    currentSample: StylusTelemetrySample,
    pressureStats: PressureAnalysisStats,
    superComplexState: SuperComplexTelemetryState,
    rawMotionPacket: RawMotionPacket,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val buckets = pressureStats.histogramBuckets.ifEmpty { List(16) { 1 } }
    val totalPressHits = buckets.sum().coerceAtLeast(1).toDouble()
    val shannonPressureBits = -buckets.sumOf { cnt ->
        if (cnt <= 0) 0.0 else {
            val p = cnt / totalPressHits
            p * (ln(p) / ln(2.0))
        }
    }.coerceAtLeast(0.0)

    val allanTau = List(8) { oct ->
        val tauMs = 1 shl oct
        val jitBase = max(0.08f, rawMotionPacket.dtJitterStdDevMs.toFloat()) * stressMode.gain
        val whiteSlope = jitBase / sqrt(tauMs.toFloat())
        val flickerFloor = 0.045f * stressMode.gain
        val randomWalk = 0.004f * tauMs
        (whiteSlope + flickerFloor + randomWalk).coerceIn(0.02f, 8.0f)
    }
    val thdPct = (0.45f * stressMode.gain + (superComplexState.vsyncMissRatePct * 0.08f)).coerceIn(0.2f, 24.5f)
    val sinadDb = (64.0 - 20.0 * log10(thdPct.toDouble() + 0.5)).coerceIn(18.0, 68.0)

    val radarAxes = listOf(
        (shannonPressureBits / 4.0).toFloat().coerceIn(0.15f, 1.0f),
        (1f / stressMode.gain).coerceIn(0.2f, 1.0f),
        (sinadDb / 68.0).toFloat().coerceIn(0.2f, 1.0f),
        (1f - superComplexState.vsyncMissRatePct / 100f).coerceIn(0.2f, 1.0f),
        (0.35f + currentSample.pressure * 0.65f).coerceIn(0.2f, 1.0f),
        (0.4f + (currentSample.tiltDeg / 90f) * 0.6f).coerceIn(0.2f, 1.0f)
    )

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_entropy_polar_card")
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
                    Icon(Icons.Filled.Biotech, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Shannon H(X), Allan σᵧ(τ) & Tensor Polar",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = String.format(Locale.US, "H=%.2fb", shannonPressureBits),
                    color = VioletTilt
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left: Log-Log Allan Deviation σ_y(τ) Stability Curve
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val cw = size.width
                        val ch = size.height
                        for (g in 1..3) {
                            val gy = (g / 4f) * ch
                            drawLine(outline.copy(alpha = 0.18f), Offset(0f, gy), Offset(cw, gy), 1f)
                        }
                        val allanPath = Path()
                        allanTau.forEachIndexed { idx, sigma ->
                            val px = (idx / (allanTau.size - 1).toFloat()) * cw
                            val logNorm = ((log10(sigma.toDouble()) + 1.5) / 2.4).toFloat().coerceIn(0.05f, 0.95f)
                            val py = ch - logNorm * ch
                            if (idx == 0) allanPath.moveTo(px, py) else allanPath.lineTo(px, py)
                            drawCircle(secondary, radius = 2.6.dp.toPx(), center = Offset(px, py))
                        }
                        drawPath(allanPath, color = primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                    }
                }

                // Right: 6-Axis Polar Tensor Polygon
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val maxR = (minOf(size.width, size.height) * 0.44f).coerceAtLeast(20f)

                        listOf(0.35f, 0.68f, 1.0f).forEach { ring ->
                            drawCircle(outline.copy(alpha = 0.25f), radius = maxR * ring, center = Offset(cx, cy), style = Stroke(1f))
                        }

                        val poly = Path()
                        radarAxes.forEachIndexed { idx, v ->
                            val ang = (idx * (2f * PI.toFloat() / radarAxes.size)) - (PI.toFloat() / 2f)
                            val ex = cx + cos(ang) * maxR
                            val ey = cy + sin(ang) * maxR
                            drawLine(outline.copy(alpha = 0.25f), Offset(cx, cy), Offset(ex, ey), 1f)

                            val vx = cx + cos(ang) * (maxR * v)
                            val vy = cy + sin(ang) * (maxR * v)
                            if (idx == 0) poly.moveTo(vx, vy) else poly.lineTo(vx, vy)
                            drawCircle(tertiary, radius = 2.5.dp.toPx(), center = Offset(vx, vy))
                        }
                        poly.close()
                        drawPath(poly, color = VioletTilt.copy(alpha = 0.28f))
                        drawPath(poly, color = VioletTilt, style = Stroke(1.8.dp.toPx()))
                    }
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "H(X)=-Σp·log₂p=%.2f bits • SINAD=%.1fdB • THD=%.2f%% • min(σᵧ)=%.3f",
                    shannonPressureBits,
                    sinadDb,
                    thdPct,
                    allanTau.minOrNull() ?: 0f
                ),
                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = VioletTilt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
