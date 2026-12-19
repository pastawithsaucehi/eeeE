package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SubsystemHubState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WacomHarmonicSweepAndRegisterCard(
    currentSample: StylusTelemetrySample,
    emfSnapshot: EmfTelemetrySnapshot,
    rawMotionPacket: RawMotionPacket,
    stressMode: AsicStressMode,
    onSelectStressMode: (AsicStressMode) -> Unit,
    liquidGlassEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val bandsKhz = listOf(480, 531, 560, 240)
    var selectedBandIdx by remember { mutableIntStateOf(1) } // default 531 kHz EMR resonance
    val centerKhz = bandsKhz[selectedBandIdx]
    val qFactor = when (selectedBandIdx) {
        1 -> 44.8f + currentSample.pressure * 4.2f
        3 -> 28.4f + (currentSample.tiltDeg / 90f) * 3.5f
        else -> 34.2f + currentSample.pressure * 2.1f
    }

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, VioletTilt.copy(alpha = 0.75f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_harmonic_sweep_card")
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
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(18.dp))
                    Text(
                        text = "RLC Harmonic Sweep & Register Bank",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = String.format(Locale.US, "Q=%.1f • %dkHz", qFactor, centerKhz),
                    color = VioletTilt,
                    compact = true
                )
            }

            // Carrier Band Selector + Stress Preset Pills
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bandsKhz.forEachIndexed { idx, khz ->
                    val active = selectedBandIdx == idx
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, if (active) primary else outline.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedBandIdx = idx }
                            .testTag("wacom_band_${khz}")
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (khz == 240) "240Hz AES" else "${khz}kHz EMR",
                                style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = if (active) primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                AsicStressMode.entries.forEach { mode ->
                    val active = stressMode == mode
                    val accent = if (mode == AsicStressMode.NOMINAL) secondary else tertiary
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) accent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, if (active) accent else outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectStressMode(mode) }
                            .testTag("wacom_stress_${mode.name.lowercase()}")
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = mode.label,
                                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Live RLC Resonance Bell Curve
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                val w = size.width
                val h = size.height
                val peakX = when (selectedBandIdx) {
                    0 -> 0.25f
                    1 -> 0.50f
                    2 -> 0.72f
                    else -> 0.86f
                }
                val path = Path()
                val steps = 60
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val dx = (t - peakX) * 5.8f
                    val gain = exp((-dx * dx).toDouble()).toFloat()
                    val x = t * w
                    val y = h - (0.14f + gain * 0.78f) * h
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = VioletTilt, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                val rx = peakX * w
                drawLine(secondary.copy(alpha = 0.55f), Offset(rx, 4f), Offset(rx, h), strokeWidth = 1.4.dp.toPx())
            }

            // 8-Register Silicon Map
            Text(
                text = String.format(
                    Locale.US,
                    "REG[0x10]=%04X  REG[0x11]=%04X  REG[0x12]=%04X  REG[0x13]=%s",
                    (currentSample.pressureLevel4096 and 0xFFFF),
                    ((currentSample.tiltDeg * 100f).toInt() and 0xFFFF),
                    ((emfSnapshot.deltaUt * 16f).toInt() and 0xFFFF),
                    rawMotionPacket.buttonStateHex
                ),
                style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubsysFrameDecoderAndLogicCard(
    hubState: SubsystemHubState,
    rawMotionPacket: RawMotionPacket,
    liquidGlassEnabled: Boolean = false,
    onInjectTestBurst: () -> Unit,
    onStressDmaRing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surface

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, secondary.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("subsys_frame_decoder_card")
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
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = secondary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "SPI/HID Frame Hex Decoder & 4-Rail Logic",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = "BURST #${hubState.injectedBurstCount}",
                    color = secondary,
                    compact = true
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "HEX: ${hubState.lastFrameHexBytes}",
                        style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = primary,
                        modifier = Modifier.testTag("subsys_decoded_hex_text")
                    )
                    Text(
                        text = "PARSED • P4096=${rawMotionPacket.pressure4096} • SRC=${rawMotionPacket.sourceHex} • BTN=${rawMotionPacket.buttonStateHex}",
                        style = MonoMetricStyle.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 4-Rail Digital Logic Analyzer (SCLK, MOSI, CS_N, IRQ)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val rails = 4
                val railH = size.height / rails
                val railColors = listOf(primary, secondary, VioletTilt, tertiary)
                val cols = 24
                val stepX = size.width / cols.toFloat()
                for (r in 0 until rails) {
                    val yBase = r * railH + railH * 0.78f
                    val yHigh = r * railH + railH * 0.22f
                    val col = railColors[r]
                    val path = Path()
                    for (c in 0 until cols) {
                        val bitHigh = when (r) {
                            0 -> c % 2 == 0
                            1 -> ((c + hubState.injectedBurstCount) * 3) % 5 < 3
                            2 -> c in 1..(cols - 2)
                            else -> (c + hubState.crcPassCount) % 7 < 2
                        }
                        val y = if (bitHigh) yHigh else yBase
                        val x0 = c * stepX
                        val x1 = (c + 1) * stepX
                        if (c == 0) path.moveTo(x0, y) else path.lineTo(x0, y)
                        path.lineTo(x1, y)
                    }
                    drawPath(path, color = col, style = Stroke(1.6.dp.toPx()))
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onInjectTestBurst,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = secondary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("subsys_inject_burst_button")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Inject Test Burst", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedButton(
                    onClick = onStressDmaRing,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("subsys_stress_dma_button")
                ) {
                    Text("Stress DMA Ring", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
