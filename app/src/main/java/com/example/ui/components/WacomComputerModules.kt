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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.SuperComplexTelemetryState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Live workstation host computer & screen mirror visualization that responds in real time
 * to digitizer screen status (IDLE, HOVER, INK CONTACT, ERASER, TOUCH, PALM REJECT).
 */
@Composable
fun LiveDigitizerComputerCard(
    deviceProfile: NoteDeviceProfile,
    currentSample: StylusTelemetrySample,
    waveformBuffer: List<StylusTelemetrySample>,
    latencyMetrics: LatencyMetrics,
    rawMotionPacket: RawMotionPacket,
    emfSnapshot: EmfTelemetrySnapshot,
    superComplexState: SuperComplexTelemetryState,
    rejectedFingerCount: Int,
    complexTestingEnabled: Boolean,
    superComplexModeEnabled: Boolean,
    ipadStylusModeEnabled: Boolean,
    ipadOs26To27Enabled: Boolean,
    liquidGlassEnabled: Boolean,
    onMotionEvent: (MotionEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    val bgColor = MaterialTheme.colorScheme.background

    val infiniteTransition = rememberInfiniteTransition(label = "wacom_computer_bus")
    val busPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bus_phase"
    )

    val screenStatusLabel = when {
        currentSample.isContact && currentSample.toolKind == StylusToolKind.ERASER -> "ERASER INK"
        currentSample.isContact && currentSample.toolKind == StylusToolKind.FINGER -> "TOUCH ACTIVE"
        currentSample.isContact -> "INK CONTACT"
        currentSample.isHovering -> "HOVER FIELD"
        else -> "SCREEN READY"
    }
    val screenActiveColor = when {
        currentSample.isContact && currentSample.toolKind == StylusToolKind.ERASER -> tertiary
        currentSample.isContact && currentSample.toolKind == StylusToolKind.FINGER -> VioletTilt
        currentSample.isContact -> secondary
        currentSample.isHovering -> primary
        else -> outline
    }
    val hostAccent = when {
        superComplexModeEnabled -> tertiary
        complexTestingEnabled -> secondary
        liquidGlassEnabled -> primary
        else -> primary
    }

    val busIrqHz = if (latencyMetrics.currentSamplingHz > 1.0) {
        latencyMetrics.currentSamplingHz.toInt()
    } else {
        deviceProfile.expectedRefreshHz
    }
    val cpuLoadPct = (
        (latencyMetrics.currentSamplingHz / 240.0 * 44.0) +
            (if (currentSample.isContact) 24.0 else if (currentSample.isHovering) 12.0 else 5.0) +
            (if (superComplexModeEnabled) 18.0 else if (complexTestingEnabled) 9.0 else 0.0) +
            min(12.0, emfSnapshot.deltaUt * 1.4)
        ).toInt().coerceIn(5, 99)

    val crcSeed = ((currentSample.x.toInt() and 0xFFFF) shl 16) xor
        ((currentSample.pressureLevel4096 and 0xFFF) shl 4) xor
        (latencyMetrics.totalHistoricalEvents * 2654435761L).toInt() xor
        rawMotionPacket.actionLabel.hashCode()
    val crcHex = String.format(Locale.US, "%08X", crcSeed)

    val hostOsLabel = when {
        ipadOs26To27Enabled -> "iPadOS 26–27 Glass"
        ipadStylusModeEnabled -> "iPadOS Pencil HID"
        else -> "Wacom EMR Host ECU"
    }

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 20.dp else 12.dp),
        color = surfaceColor.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.5.dp, screenActiveColor.copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_live_computer_card")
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
                    Icon(
                        imageVector = Icons.Filled.Computer,
                        contentDescription = "Host Digitizer Computer",
                        tint = screenActiveColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Live Screen-Responsive Computer",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$hostOsLabel • Touch mirror or screen to drive live",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusBadge(
                    text = screenStatusLabel,
                    color = screenActiveColor
                )
            }

            // Interactive Computer & Screen Mirror Canvas
            Surface(
                shape = RoundedCornerShape(if (liquidGlassEnabled) 16.dp else 10.dp),
                color = bgColor,
                border = BorderStroke(1.2.dp, hostAccent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("wacom_computer_canvas")
                    ) {
                        val w = size.width
                        val h = size.height

                        // Subtle schematic blueprint grid
                        val gridStep = 18.dp.toPx()
                        var gx = gridStep
                        while (gx < w) {
                            drawLine(outline.copy(alpha = 0.12f), Offset(gx, 0f), Offset(gx, h), 1f)
                            gx += gridStep
                        }
                        var gy = gridStep
                        while (gy < h) {
                            drawLine(outline.copy(alpha = 0.12f), Offset(0f, gy), Offset(w, gy), 1f)
                            gy += gridStep
                        }

                        // === LEFT: Live Digitizer Screen Mirror ===
                        val scrLeft = w * 0.035f
                        val scrTop = h * 0.14f
                        val scrW = w * 0.31f
                        val scrH = h * 0.72f

                        // Screen chassis
                        drawRoundRect(
                            color = surfaceColor.copy(alpha = 0.92f),
                            topLeft = Offset(scrLeft, scrTop),
                            size = Size(scrW, scrH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        drawRoundRect(
                            color = screenActiveColor.copy(alpha = if (currentSample.isContact || currentSample.isHovering) 0.95f else 0.5f),
                            topLeft = Offset(scrLeft, scrTop),
                            size = Size(scrW, scrH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(width = if (currentSample.isContact) 2.4.dp.toPx() else 1.5.dp.toPx())
                        )

                        // Active screen inner glass fill
                        val padIn = 5.dp.toPx()
                        val innerL = scrLeft + padIn
                        val innerT = scrTop + padIn * 2.2f
                        val innerW = scrW - padIn * 2f
                        val innerH = scrH - padIn * 3.2f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    screenActiveColor.copy(alpha = if (currentSample.isContact) 0.24f else 0.10f),
                                    bgColor.copy(alpha = 0.9f)
                                )
                            ),
                            topLeft = Offset(innerL, innerT),
                            size = Size(innerW, innerH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )

                        // Mirror recent stroke samples inside screen mirror
                        val recent = waveformBuffer.takeLast(24)
                        if (recent.size >= 2) {
                            val maxRx = (recent.maxOfOrNull { it.x } ?: 1f).coerceAtLeast(320f)
                            val maxRy = (recent.maxOfOrNull { it.y } ?: 1f).coerceAtLeast(220f)
                            val trace = Path()
                            recent.forEachIndexed { idx, pt ->
                                val px = innerL + (pt.x / maxRx).coerceIn(0.05f, 0.95f) * innerW
                                val py = innerT + (pt.y / maxRy).coerceIn(0.05f, 0.95f) * innerH
                                if (idx == 0) trace.moveTo(px, py) else trace.lineTo(px, py)
                            }
                            drawPath(
                                path = trace,
                                color = screenActiveColor,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Mirror live pointer crosshair on screen
                        val normX = if (currentSample.actionLabel == "IDLE") {
                            0.5f + 0.25f * sin(busPhase * 2f * PI.toFloat())
                        } else {
                            (currentSample.x / max(w, 400f)).coerceIn(0.08f, 0.92f)
                        }
                        val normY = if (currentSample.actionLabel == "IDLE") {
                            0.5f + 0.18f * cos(busPhase * 2f * PI.toFloat())
                        } else {
                            (currentSample.y / max(h * 2.2f, 260f)).coerceIn(0.10f, 0.90f)
                        }
                        val ptrX = innerL + normX * innerW
                        val ptrY = innerT + normY * innerH
                        drawLine(
                            color = screenActiveColor.copy(alpha = 0.45f),
                            start = Offset(innerL, ptrY),
                            end = Offset(innerL + innerW, ptrY),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = screenActiveColor.copy(alpha = 0.45f),
                            start = Offset(ptrX, innerT),
                            end = Offset(ptrX, innerT + innerH),
                            strokeWidth = 1f
                        )
                        drawCircle(
                            color = screenActiveColor.copy(alpha = 0.35f),
                            radius = (6f + currentSample.pressure * 8f).dp.toPx(),
                            center = Offset(ptrX, ptrY),
                            style = Stroke(1.6.dp.toPx())
                        )
                        drawCircle(
                            color = screenActiveColor,
                            radius = 3.2.dp.toPx(),
                            center = Offset(ptrX, ptrY)
                        )

                        // === CENTER: Animated Telemetry Bus Wire (Screen -> Computer) ===
                        val busStartX = scrLeft + scrW
                        val busEndX = w * 0.49f
                        val busMidY = h * 0.48f
                        drawLine(
                            color = hostAccent.copy(alpha = 0.35f),
                            start = Offset(busStartX, busMidY),
                            end = Offset(busEndX, busMidY),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = screenActiveColor,
                            start = Offset(busStartX, busMidY),
                            end = Offset(busEndX, busMidY),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Animated data packets pulsing along the bus cable
                        val packetCount = if (currentSample.isContact || superComplexModeEnabled) 4 else 2
                        for (i in 0 until packetCount) {
                            val t = (busPhase + i.toFloat() / packetCount) % 1f
                            val px = busStartX + (busEndX - busStartX) * t
                            drawCircle(
                                color = if (i % 2 == 0) screenActiveColor else VioletTilt,
                                radius = (if (currentSample.isContact) 3.8f else 2.6f).dp.toPx(),
                                center = Offset(px, busMidY)
                            )
                        }

                        // === RIGHT: Workstation Monitor + ECU Computer Tower ===
                        val monLeft = w * 0.49f
                        val monTop = h * 0.09f
                        val monW = w * 0.35f
                        val monH = h * 0.62f

                        // Monitor outer frame
                        drawRoundRect(
                            color = surfaceColor,
                            topLeft = Offset(monLeft, monTop),
                            size = Size(monW, monH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                        drawRoundRect(
                            color = hostAccent.copy(alpha = 0.85f),
                            topLeft = Offset(monLeft, monTop),
                            size = Size(monW, monH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                            style = Stroke(1.8.dp.toPx())
                        )

                        // Monitor inner display screen
                        val dispPad = 4.dp.toPx()
                        val dispL = monLeft + dispPad
                        val dispT = monTop + dispPad
                        val dispW = monW - dispPad * 2f
                        val dispH = monH - dispPad * 2.5f
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(
                                    bgColor,
                                    hostAccent.copy(alpha = 0.14f)
                                )
                            ),
                            topLeft = Offset(dispL, dispT),
                            size = Size(dispW, dispH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )

                        // Monitor header status strip
                        drawRect(
                            color = screenActiveColor.copy(alpha = 0.32f),
                            topLeft = Offset(dispL, dispT),
                            size = Size(dispW, dispH * 0.18f)
                        )

                        // Live pressure & CPU bars inside Monitor screen
                        val barTop = dispT + dispH * 0.25f
                        val barH = 5.dp.toPx()
                        val pressFill = currentSample.pressure.coerceIn(0.05f, 1f)
                        drawRect(
                            color = outline.copy(alpha = 0.28f),
                            topLeft = Offset(dispL + 4.dp.toPx(), barTop),
                            size = Size(dispW - 8.dp.toPx(), barH)
                        )
                        drawRect(
                            color = screenActiveColor,
                            topLeft = Offset(dispL + 4.dp.toPx(), barTop),
                            size = Size((dispW - 8.dp.toPx()) * pressFill, barH)
                        )

                        // Live host DSP waveform inside monitor display
                        val scopeTop = dispT + dispH * 0.42f
                        val scopeH = dispH * 0.48f
                        val monPath = Path()
                        val wavePts = 28
                        for (i in 0 until wavePts) {
                            val frac = i / (wavePts - 1f)
                            val px = dispL + 4.dp.toPx() + frac * (dispW - 8.dp.toPx())
                            val amp = if (currentSample.isContact) 0.42f else if (currentSample.isHovering) 0.25f else 0.10f
                            val sig = sin((frac * 4f + busPhase * 2f) * PI.toFloat()) * amp +
                                (if (i < recent.size) recent[i].pressure * 0.32f else 0f)
                            val py = scopeTop + scopeH * (0.55f - sig.coerceIn(-0.45f, 0.45f))
                            if (i == 0) monPath.moveTo(px, py) else monPath.lineTo(px, py)
                        }
                        drawPath(
                            path = monPath,
                            color = secondary,
                            style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Monitor neck & pedestal base
                        val neckW = monW * 0.18f
                        val neckX = monLeft + (monW - neckW) / 2f
                        drawRect(
                            color = outline.copy(alpha = 0.7f),
                            topLeft = Offset(neckX, monTop + monH),
                            size = Size(neckW, h * 0.10f)
                        )
                        drawRoundRect(
                            color = hostAccent.copy(alpha = 0.65f),
                            topLeft = Offset(monLeft + monW * 0.22f, monTop + monH + h * 0.09f),
                            size = Size(monW * 0.56f, 5.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )

                        // Workstation ECU Computer Tower (far right)
                        val twLeft = w * 0.86f
                        val twTop = h * 0.13f
                        val twW = w * 0.11f
                        val twH = h * 0.68f
                        drawRoundRect(
                            color = surfaceColor,
                            topLeft = Offset(twLeft, twTop),
                            size = Size(twW, twH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = hostAccent.copy(alpha = 0.75f),
                            topLeft = Offset(twLeft, twTop),
                            size = Size(twW, twH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(1.5.dp.toPx())
                        )

                        // Blinking ECU status LEDs (PWR, IRQ, EMR, VSYNC)
                        val ledColors = listOf(
                            secondary,
                            if (currentSample.isContact || busPhase > 0.5f) screenActiveColor else outline.copy(alpha = 0.4f),
                            if (emfSnapshot.emrCoilLocked) VioletTilt else outline.copy(alpha = 0.4f),
                            if (superComplexModeEnabled) tertiary else primary
                        )
                        ledColors.forEachIndexed { idx, ledCol ->
                            drawCircle(
                                color = ledCol,
                                radius = 2.6.dp.toPx(),
                                center = Offset(twLeft + twW * 0.5f, twTop + 14.dp.toPx() + idx * 12.dp.toPx())
                            )
                        }

                        // Tower CPU Load vertical bar meter
                        val meterTop = twTop + twH * 0.54f
                        val meterH = twH * 0.38f
                        drawRect(
                            color = outline.copy(alpha = 0.25f),
                            topLeft = Offset(twLeft + twW * 0.28f, meterTop),
                            size = Size(twW * 0.44f, meterH)
                        )
                        val fillH = meterH * (cpuLoadPct / 100f)
                        drawRect(
                            color = screenActiveColor,
                            topLeft = Offset(twLeft + twW * 0.28f, meterTop + (meterH - fillH)),
                            size = Size(twW * 0.44f, fillH)
                        )
                    }

                    // Top captions inside Computer Canvas
                    Text(
                        text = "DIGITIZER SCREEN",
                        style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = screenActiveColor,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 12.dp, top = 6.dp)
                    )
                    Text(
                        text = "HOST MONITOR • ${cpuLoadPct}% DSP",
                        style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = hostAccent,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 12.dp, top = 6.dp)
                    )

                    // Bottom live terminal bar inside canvas
                    Text(
                        text = "BUS ${busIrqHz}Hz • SCR=$screenStatusLabel • ADC=${currentSample.pressureLevel4096} • CRC=0x$crcHex",
                        style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = screenActiveColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("wacom_computer_terminal")
                    )

                    RawStylusCaptureOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("wacom_computer_touch_mirror"),
                        onMotionEvent = onMotionEvent
                    )
                }
            }

            // 4 Computer Telemetry Matrix Cells
            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData(
                        label = "SCREEN LINK",
                        value = screenStatusLabel.substringBefore(" "),
                        color = screenActiveColor
                    ),
                    CockpitCellData(
                        label = "HOST DSP",
                        value = "$cpuLoadPct%",
                        color = primary
                    ),
                    CockpitCellData(
                        label = "IRQ BUS",
                        value = "${busIrqHz}Hz",
                        color = secondary
                    ),
                    CockpitCellData(
                        label = "PALM DROP",
                        value = "$rejectedFingerCount",
                        color = VioletTilt
                    )
                ),
                accentColor = screenActiveColor,
                shape = RoundedCornerShape(if (liquidGlassEnabled) 12.dp else 6.dp)
            )
        }
    }
}

/**
 * Complex Engineering Module #1:
 * 12-Bit ADC Linearity Curve (INL / ENOB) + 16-Band Harmonic Jitter & dP/dt Spectrum Analyzer.
 */
@Composable
fun DigitizerLinearityAndFftCard(
    currentSample: StylusTelemetrySample,
    pressureStats: PressureAnalysisStats,
    waveformBuffer: List<StylusTelemetrySample>,
    superComplexState: SuperComplexTelemetryState,
    emfSnapshot: EmfTelemetrySnapshot,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val buckets = pressureStats.histogramBuckets.ifEmpty { List(16) { 0 } }
    val maxBucket = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)

    // Derive deterministic 16-band harmonic spectrum from dP/dt, waveform velocity & EMF fluctuations
    val dyn = superComplexState.dynamicsHistory.takeLast(16)
    val emfHist = emfSnapshot.historyMagnitudeUt.takeLast(16)
    val spectrumBands = List(16) { band ->
        val dynTerm = if (band < dyn.size) abs(dyn[band].pressureSlopePerMs) / 35f else 0f
        val emfTerm = if (band < emfHist.size) abs(emfHist[band] - emfSnapshot.baselineUt) / 25f else 0f
        val waveTerm = if (band < waveformBuffer.size) {
            waveformBuffer[waveformBuffer.size - 1 - band].pressure * 0.65f
        } else {
            0f
        }
        val baselineHarmonic = (0.12f + 0.08f * sin((band + 1) * 0.9f + currentSample.pressure * 4f))
        (dynTerm + emfTerm + waveTerm + baselineHarmonic).coerceIn(0.06f, 1.0f)
    }

    val nonZeroBuckets = buckets.count { it > 0 }
    val inlErrorLsb = ((16 - nonZeroBuckets) * 0.35f + abs(currentSample.pressure - (currentSample.pressureLevel4096 / 4096f)) * 40f)
        .coerceIn(0.4f, 14.5f)
    val enobBits = (12.0 - log10(max(1.0, inlErrorLsb.toDouble())) * 1.4).coerceIn(8.5, 11.9)

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_fft_linearity_card")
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
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                    Text(
                        text = "ADC Linearity & 16-Band Harmonic FFT",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = String.format(Locale.US, "ENOB %.1fb", enobBits),
                    color = VioletTilt
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left: 12-Bit ADC Linearity Curve
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val cw = size.width
                        val ch = size.height
                        drawLine(
                            color = outline.copy(alpha = 0.45f),
                            start = Offset(0f, ch),
                            end = Offset(cw, 0f),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        )
                        val curvePath = Path()
                        buckets.forEachIndexed { idx, cnt ->
                            val x = (idx / (buckets.size - 1).toFloat()) * cw
                            val idealY = ch - (idx / (buckets.size - 1).toFloat()) * ch
                            val dev = ((cnt / maxBucket.toFloat()) - 0.35f) * ch * 0.18f
                            val y = (idealY - dev).coerceIn(2f, ch - 2f)
                            if (idx == 0) curvePath.moveTo(x, y) else curvePath.lineTo(x, y)
                        }
                        drawPath(curvePath, color = primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))

                        val opX = currentSample.pressure.coerceIn(0f, 1f) * cw
                        val opY = ch - (currentSample.pressureLevel4096 / 4096f).coerceIn(0f, 1f) * ch
                        drawCircle(secondary, radius = 4.5.dp.toPx(), center = Offset(opX, opY))
                    }
                }

                // Right: 16-Band Harmonic Spectrum Bars
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val cw = size.width
                        val ch = size.height
                        val barSlot = cw / spectrumBands.size
                        val barW = barSlot * 0.68f
                        spectrumBands.forEachIndexed { idx, amp ->
                            val bh = (amp * ch).coerceAtLeast(3.dp.toPx())
                            val bx = idx * barSlot + (barSlot - barW) / 2f
                            val by = ch - bh
                            val col = when {
                                amp > 0.72f -> tertiary
                                amp > 0.42f -> secondary
                                else -> primary
                            }
                            drawRoundRect(
                                color = col.copy(alpha = 0.85f),
                                topLeft = Offset(bx, by),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                            // Peak cap
                            drawRect(
                                color = VioletTilt,
                                topLeft = Offset(bx, (by - 3.dp.toPx()).coerceAtLeast(0f)),
                                size = Size(barW, 2.dp.toPx())
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "INL: ±%.2f LSB • Zones: %d/16", inlErrorLsb, nonZeroBuckets),
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = primary
                )
                Text(
                    text = String.format(Locale.US, "Peak Band: %.0f Hz", (spectrumBands.indices.maxByOrNull { spectrumBands[it] } ?: 0) * 15f + 15f),
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = secondary
                )
            }
        }
    }
}

/**
 * Complex Engineering Module #2:
 * Decoded SPI / I2C / EMR Kernel Register Dump + 4-Stage Pipeline Latency Breakdown.
 */
@Composable
fun KernelRegisterAndPipelineCard(
    currentSample: StylusTelemetrySample,
    latencyMetrics: LatencyMetrics,
    rawMotionPacket: RawMotionPacket,
    emfSnapshot: EmfTelemetrySnapshot,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val statWord = (if (currentSample.isContact) 0x0001 else 0) or
        (if (currentSample.isHovering) 0x0002 else 0) or
        (if (currentSample.primaryButtonPressed) 0x0004 else 0) or
        (if (currentSample.secondaryButtonPressed) 0x0008 else 0) or
        (if (emfSnapshot.emrCoilLocked) 0x0010 else 0) or
        ((rawMotionPacket.historySize and 0xFF) shl 8)
    val xyWord = ((currentSample.x.toInt() and 0xFFFF) shl 16) or (currentSample.y.toInt() and 0xFFFF)
    val pressWord = ((currentSample.pressureLevel4096 and 0xFFFF) shl 16) or ((currentSample.pressure * 3300f).toInt() and 0xFFFF)
    val tiltWord = (((currentSample.tiltDeg * 10f).toInt() and 0xFFFF) shl 16) or (((currentSample.orientationDeg * 10f).toInt() and 0xFFFF))
    val emfWord = (((emfSnapshot.deltaUt * 100f).toInt() and 0xFFFF) shl 16) or ((emfSnapshot.magnitudeUt * 10f).toInt() and 0xFFFF)
    val syncWord = (((latencyMetrics.avgLatencyMs * 100.0).toInt() and 0xFFFF) shl 16) or ((rawMotionPacket.dtJitterStdDevMs * 100.0).toInt() and 0xFFFF)

    val totalLat = max(latencyMetrics.avgLatencyMs.toFloat(), 4.0f)
    val irqMs = totalLat * 0.18f
    val evdevMs = totalLat * 0.24f
    val dispatchMs = totalLat * 0.28f
    val renderMs = totalLat * 0.30f

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_register_dump_card")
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "SPI / EMR Register Bank & Pipeline",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                StatusBadge(text = "32-BIT HEX", color = primary)
            }
            HorizontalDivider(color = outline.copy(alpha = 0.25f))

            RegisterRow("0x01 STAT_FLAGS", String.format(Locale.US, "0x%08X", statWord), "ACT=${rawMotionPacket.actionLabel}")
            RegisterRow("0x04 COORD_SUBPX", String.format(Locale.US, "0x%08X", xyWord), "HOVER=${String.format(Locale.US, "%.2f", currentSample.hoverDistance)}")
            RegisterRow("0x08 DAC_PRESS", String.format(Locale.US, "0x%08X", pressWord), "LVL=${currentSample.pressureLevel4096}/4096")
            RegisterRow("0x0C TILT_AZIM", String.format(Locale.US, "0x%08X", tiltWord), "T=${String.format(Locale.US, "%.1f°", currentSample.tiltDeg)}")
            RegisterRow("0x10 EMF_FLUX", String.format(Locale.US, "0x%08X", emfWord), "Δ=${String.format(Locale.US, "%.1fµT", emfSnapshot.deltaUt)}")
            RegisterRow("0x14 VSYNC_JIT", String.format(Locale.US, "0x%08X", syncWord), "JIT=${String.format(Locale.US, "%.2fms", rawMotionPacket.dtJitterStdDevMs)}")

            Spacer(Modifier.height(2.dp))
            Text(
                text = "Input-to-Photon Pipeline (${String.format(Locale.US, "%.1f", totalLat)} ms avg)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
            ) {
                Box(modifier = Modifier.weight(0.18f).fillMaxSize().background(primary))
                Box(modifier = Modifier.weight(0.24f).fillMaxSize().background(secondary))
                Box(modifier = Modifier.weight(0.28f).fillMaxSize().background(VioletTilt))
                Box(modifier = Modifier.weight(0.30f).fillMaxSize().background(tertiary))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("IRQ ${String.format(Locale.US, "%.1f", irqMs)}ms", style = MonoMetricStyle.copy(fontSize = 8.5.sp), color = primary)
                Text("evdev ${String.format(Locale.US, "%.1f", evdevMs)}ms", style = MonoMetricStyle.copy(fontSize = 8.5.sp), color = secondary)
                Text("Disp ${String.format(Locale.US, "%.1f", dispatchMs)}ms", style = MonoMetricStyle.copy(fontSize = 8.5.sp), color = VioletTilt)
                Text("GPU ${String.format(Locale.US, "%.1f", renderMs)}ms", style = MonoMetricStyle.copy(fontSize = 8.5.sp), color = tertiary)
            }
        }
    }
}

@Composable
private fun RegisterRow(regName: String, hexVal: String, decoded: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = regName,
            style = MonoMetricStyle.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.36f),
            maxLines = 1
        )
        Text(
            text = hexVal,
            style = MonoMetricStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(0.32f),
            maxLines = 1
        )
        Text(
            text = decoded,
            style = MonoMetricStyle.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.32f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Complex Engineering Module #3:
 * Live 10x6 Mutual-Capacitance & EMR Coil Node Matrix Heatmap.
 */
@Composable
fun CapacitiveEmrMatrixHeatmapCard(
    currentSample: StylusTelemetrySample,
    rawMotionPacket: RawMotionPacket,
    emfSnapshot: EmfTelemetrySnapshot,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val cols = 10
    val rows = 6
    val normX = if (currentSample.actionLabel == "IDLE") 0.5f else (currentSample.x / 900f).coerceIn(0.05f, 0.95f)
    val normY = if (currentSample.actionLabel == "IDLE") 0.5f else (currentSample.y / 650f).coerceIn(0.05f, 0.95f)
    val peakCol = (normX * cols).toInt().coerceIn(0, cols - 1)
    val peakRow = (normY * rows).toInt().coerceIn(0, rows - 1)
    val sigmaSq = if (currentSample.toolKind == StylusToolKind.FINGER || rawMotionPacket.touchMajor > 30f) 0.14f else 0.045f
    val fieldBoost = (0.30f + currentSample.pressure * 0.70f + (if (currentSample.isHovering) 0.25f else 0f)).coerceIn(0.25f, 1.0f)

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_capacitive_grid_card")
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
                    Icon(Icons.Filled.GridOn, contentDescription = null, tint = secondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "10×6 Mutual-Cap & EMR Node Matrix",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = "NODE R$peakRow:C$peakCol", color = secondary)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val cellW = size.width / cols
                    val cellH = size.height / rows
                    val gap = 2.dp.toPx()
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val cx = (c + 0.5f) / cols
                            val cy = (r + 0.5f) / rows
                            val dx = cx - normX
                            val dy = cy - normY
                            val distSq = dx * dx + dy * dy
                            val intensity = (exp((-distSq / sigmaSq).toDouble()).toFloat() * fieldBoost).coerceIn(0.05f, 1f)
                            val nodeColor = when {
                                intensity > 0.72f -> tertiary
                                intensity > 0.45f -> secondary
                                intensity > 0.22f -> primary
                                else -> outline.copy(alpha = 0.22f)
                            }
                            drawRoundRect(
                                color = nodeColor.copy(alpha = (0.25f + intensity * 0.75f).coerceIn(0.2f, 1f)),
                                topLeft = Offset(c * cellW + gap * 0.5f, r * cellH + gap * 0.5f),
                                size = Size(cellW - gap, cellH - gap),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                        }
                    }
                }
            }

            val peakCapPf = 1.2f + fieldBoost * 4.8f + (emfSnapshot.deltaUt * 0.05f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "Coupling ΔC: %.2f pF • Foot: %.0fpx", peakCapPf, sqrt(max(1f, rawMotionPacket.touchMajor * rawMotionPacket.touchMinor))),
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = secondary
                )
                Text(
                    text = if (currentSample.toolKind == StylusToolKind.FINGER) "BROAD TOUCH" else "SHARP NIB",
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = primary
                )
            }
        }
    }
}
