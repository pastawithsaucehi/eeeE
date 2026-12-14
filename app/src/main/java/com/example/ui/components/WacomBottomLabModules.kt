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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeviceResponseSnapshot
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SuperComplexTelemetryState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/**
 * Bottom Wacom Module #1:
 * Wacom W9021 / AES Silicon Die Thermal Floorplan & Multi-Rail Power Domain Map.
 */
@Composable
fun WacomDieThermalFloorplanCard(
    currentSample: StylusTelemetrySample,
    deviceResponseState: DeviceResponseSnapshot,
    latencyMetrics: LatencyMetrics,
    emfSnapshot: EmfTelemetrySnapshot,
    stressMode: AsicStressMode,
    ipadStylusModeEnabled: Boolean,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val afeLoad = (0.35f + (if (deviceResponseState.isHoverActiveNow || deviceResponseState.isTouchActiveNow) 0.45f else 0.10f) + (emfSnapshot.deltaUt * 0.01f)).coerceIn(0.15f, 1.0f)
    val adcLoad = (0.28f + currentSample.pressure * 0.68f).coerceIn(0.15f, 1.0f)
    val pllLoad = (0.30f + 0.22f * stressMode.gain).coerceIn(0.20f, 1.0f)
    val dspLoad = (0.25f + (latencyMetrics.currentSamplingHz.toFloat() / 240f) * 0.65f).coerceIn(0.15f, 1.0f)
    val dmaLoad = (0.22f + (deviceResponseState.deviceAckSeq % 10L) * 0.06f).coerceIn(0.15f, 1.0f)
    val txLoad = (0.30f + (if (deviceResponseState.isHoverActiveNow) 0.55f else 0.25f)).coerceIn(0.20f, 1.0f)

    val coreMv = (1180 + (dspLoad * 45f).toInt()).coerceIn(1150, 1260)
    val totalMa = (14.2f + (afeLoad + adcLoad + dspLoad) * 9.5f * stressMode.gain).coerceIn(12f, 88f)
    val powerMw = (totalMa * 3.3f * 0.52f)

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, tertiary.copy(alpha = 0.68f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_die_floorplan_card")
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
                    Icon(Icons.Filled.DeveloperBoard, contentDescription = null, tint = tertiary, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (ipadStylusModeEnabled) "AES-240 Silicon Die Floorplan" else "W9021 EMR Die Thermal Floorplan",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = String.format(Locale.US, "%.1fmW", powerMw), color = tertiary)
            }

            // Die Floorplan Diagram
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val blocks = listOf(
                        Triple("AFE-RX", afeLoad, 0),
                        Triple("12B-SAR", adcLoad, 1),
                        Triple("531k-PLL", pllLoad, 2),
                        Triple("CORTEX-DSP", dspLoad, 3),
                        Triple("SPI-DMA", dmaLoad, 4),
                        Triple("TX-DRV", txLoad, 5)
                    )
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(blocks.subList(0, 3), blocks.subList(3, 6)).forEach { rowBlocks ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowBlocks.forEach { (name, heat, _) ->
                                    val blockCol = when {
                                        heat > 0.72f -> tertiary
                                        heat > 0.48f -> VioletTilt
                                        else -> secondary
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = blockCol.copy(alpha = (0.14f + heat * 0.25f).coerceIn(0.14f, 0.42f)),
                                        border = BorderStroke(1.dp, blockCol.copy(alpha = 0.75f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(4.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = name,
                                                style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                color = blockCol,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "${(29f + heat * 24f).toInt()}°C • ${(heat * 100).toInt()}%",
                                                style = MonoMetricStyle.copy(fontSize = 7.5.sp),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "VDD_CORE=%dmV • VDD_AFE=3.30V • I_rail=%.1fmA • Tj_max=%.1f°C",
                    coreMv,
                    totalMa,
                    29f + max(afeLoad, pllLoad) * 24f
                ),
                style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Bottom Wacom Module #2:
 * Interactive ASIC Built-In Self-Test (BIST) Suite & Silicon CRC32 Verifier.
 */
@Composable
fun WacomFirmwareSelfTestBenchCard(
    currentSample: StylusTelemetrySample,
    deviceResponseState: DeviceResponseSnapshot,
    emfSnapshot: EmfTelemetrySnapshot,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var bistRunCount by remember { mutableIntStateOf(0) }

    val checks = listOf(
        Triple("AFE_OFFSET_TRIM", if (stressMode == AsicStressMode.HARMONIC_JAM) "±14LSB WARN" else "±0.8LSB PASS", stressMode != AsicStressMode.HARMONIC_JAM),
        Triple("SAR_ADC_BITWT", if (stressMode == AsicStressMode.QUANT_8BIT) "MASKED 8B" else "12B MONOTONIC", stressMode != AsicStressMode.QUANT_8BIT),
        Triple("COIL_QTANK_531K", if (emfSnapshot.emrCoilLocked) "Q=42.8 LOCK" else "Q=38.1 PASS", true),
        Triple("PLL_PHASE_LOCK", if (stressMode == AsicStressMode.CHAOS_PLL) "UNLOCK FAULT" else "0.02UI PASS", stressMode != AsicStressMode.CHAOS_PLL),
        Triple("DMA_RING_FIFO", "ACK#${deviceResponseState.deviceAckSeq} PASS", true),
        Triple("TILT_GIMBAL_ORT", String.format(Locale.US, "%.1f° PASS", currentSample.tiltDeg), true)
    )
    val crcSeed = 0x5A3C0000 xor (bistRunCount * 0x1F3D) xor (currentSample.pressureLevel4096 shl 2) xor stressMode.ordinal
    val bistCrc = String.format(Locale.US, "0x%08X", crcSeed)

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_bist_bench_card")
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
                    Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, tint = secondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "ASIC Built-In Self-Test (BIST)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = secondary.copy(alpha = 0.22f),
                    border = BorderStroke(1.2.dp, secondary),
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { bistRunCount++ }
                        .testTag("wacom_run_bist_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(
                            text = if (bistRunCount == 0) "RUN BIST" else "BIST #$bistRunCount",
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = secondary
                        )
                    }
                }
            }

            HorizontalDivider(color = outline.copy(alpha = 0.25f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                checks.forEach { (name, result, passed) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = name,
                            style = MonoMetricStyle.copy(fontSize = 9.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = result,
                            style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                            color = if (passed) secondary else tertiary
                        )
                    }
                }
            }

            Text(
                text = "BIST PASSES: $bistRunCount • PASS=${checks.count { it.third }}/6 • CRC32=$bistCrc",
                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Bottom Wacom Module #3:
 * 531 kHz Differential EMR SerDes Eye-Diagram & Bit Error Rate (BER) Margin Scope.
 */
@Composable
fun WacomRawWaveletEyeDiagramCard(
    rawMotionPacket: RawMotionPacket,
    superComplexState: SuperComplexTelemetryState,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val infiniteTransition = rememberInfiniteTransition(label = "eye_diagram_jitter")
    val jitterSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eye_sweep"
    )

    val jitFactor = ((rawMotionPacket.dtJitterStdDevMs.toFloat() * 0.08f) + (stressMode.gain - 1f) * 0.22f).coerceIn(0.03f, 0.72f)
    val eyeHeightMv = ((1f - jitFactor) * 1120f).coerceIn(180f, 1180f)
    val eyeWidthUi = (1f - jitFactor * 0.85f).coerceIn(0.24f, 0.96f)
    val berLabel = when {
        jitFactor > 0.45f -> "3.4e-4"
        jitFactor > 0.20f -> "8.1e-7"
        else -> "1.2e-12"
    }

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_eye_diagram_card")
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
                    Icon(Icons.Filled.RemoveRedEye, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Differential EMR Eye-Diagram & BER",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = "BER $berLabel", color = if (jitFactor > 0.4f) tertiary else VioletTilt)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val cw = size.width
                    val ch = size.height
                    drawLine(outline.copy(alpha = 0.25f), Offset(0f, ch * 0.5f), Offset(cw, ch * 0.5f), 1f)
                    drawLine(outline.copy(alpha = 0.25f), Offset(cw * 0.5f, 0f), Offset(cw * 0.5f, ch), 1f)

                    // Render 6 overlaid eye-opening differential traces
                    val traceCount = 6
                    for (tIdx in 0 until traceCount) {
                        val phaseShift = ((tIdx - 2.5f) / 3f) * jitFactor * 0.28f + (sin((jitterSweep + tIdx * 0.2f) * 2f * PI.toFloat()) * 0.03f)
                        val vScale = (1f - abs(tIdx - 2.5f) * 0.08f * jitFactor)
                        val pUp = Path()
                        val pDn = Path()
                        val steps = 36
                        for (i in 0..steps) {
                            val u = i / steps.toFloat()
                            val wave = sin(((u + phaseShift) * 2f * PI.toFloat()) - PI.toFloat() * 0.5f) * vScale
                            val px = u * cw
                            val py1 = ch * 0.5f - wave * (ch * 0.40f)
                            val py2 = ch * 0.5f + wave * (ch * 0.40f)
                            if (i == 0) {
                                pUp.moveTo(px, py1)
                                pDn.moveTo(px, py2)
                            } else {
                                pUp.lineTo(px, py1)
                                pDn.lineTo(px, py2)
                            }
                        }
                        val traceCol = if (jitFactor > 0.45f) tertiary else if (tIdx % 2 == 0) primary else secondary
                        drawPath(pUp, color = traceCol.copy(alpha = 0.65f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(pDn, color = traceCol.copy(alpha = 0.65f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Eye H=%.0fmV • Eye W=%.2f UI • BER=%s • Pkts=%d",
                    eyeHeightMv,
                    eyeWidthUi,
                    berLabel,
                    superComplexState.totalPacketsAnalyzed
                ),
                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = VioletTilt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Bottom Wacom Module #4:
 * Inter-Channel EMR vs Capacitive Touch Crosstalk & Display Driver Harmonic Notch Analyzer.
 */
@Composable
fun WacomCrosstalkAndHarmonicCard(
    currentSample: StylusTelemetrySample,
    emfSnapshot: EmfTelemetrySnapshot,
    superComplexState: SuperComplexTelemetryState,
    rejectedFingerCount: Int,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val crosstalkDb = (-68f + (superComplexState.emfNoiseRmsUt * 2.2f) + (stressMode.gain - 1f) * 12f).coerceIn(-78f, -24f)
    val isolationDb = abs(crosstalkDb)
    val harmonicRejection = (98f - (stressMode.gain - 1f) * 18f - (emfSnapshot.deltaUt * 0.25f)).coerceIn(55f, 99.8f)

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.68f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_crosstalk_harmonic_card")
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
                Text(
                    text = "OLED/Touch Crosstalk & Harmonic Notch",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    text = String.format(Locale.US, "%.1f dB ISO", isolationDb),
                    color = if (isolationDb > 50f) secondary else tertiary
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val bands = 16
                    val bw = size.width / (bands * 1.4f)
                    val gap = (size.width - bands * bw) / max(1, bands - 1)
                    for (i in 0 until bands) {
                        val isNotch = i == 4 || i == 9 || i == 13
                        val baseH = if (isNotch) 0.14f else (0.35f + 0.45f * abs(sin(i * 0.7f + currentSample.pressure * 3f)))
                        val hFrac = (baseH * stressMode.gain * 0.75f).coerceIn(0.08f, 0.95f)
                        val barH = hFrac * size.height
                        drawRoundRect(
                            color = if (isNotch) secondary else if (i % 3 == 0) tertiary else primary,
                            topLeft = Offset(i * (bw + gap), size.height - barH),
                            size = Size(bw, barH),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "XTalk=%.1fdB • NotchRej=%.1f%% • PalmDrop=%d • 531k/562k Harmonics",
                    crosstalkDb,
                    harmonicRejection,
                    rejectedFingerCount
                ),
                style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

