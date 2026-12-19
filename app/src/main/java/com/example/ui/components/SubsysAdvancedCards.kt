package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.data.model.SubsystemHubState
import com.example.data.model.WacomSubsystemNode
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SubsysPowerDomainAndClockTreeCard(
    hubState: SubsystemHubState,
    currentSample: StylusTelemetrySample,
    latencyMetrics: LatencyMetrics,
    liquidGlassEnabled: Boolean = false,
    onToggleTurboRail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surface
    val boostActive = hubState.turboRailBoosted
    val totalCurrentMa = (14.2f + currentSample.pressure * 8.5f + (if (boostActive) 9.4f else 0f) + (hubState.spiClockMhz / 12f))
    val totalPowerMw = totalCurrentMa * 3.3f

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, tertiary.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("subsys_power_clock_card")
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
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = tertiary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "PMIC Power Rails & 48MHz Clock Tree",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = String.format(Locale.US, "%.1f mW • ±%.1fppm", totalPowerMw, hubState.clockDriftPpm),
                    color = if (boostActive) tertiary else secondary,
                    compact = true
                )
            }

            val rails = listOf(
                Triple("VDD_IO", "1.80V", "${(3.1f + hubState.spiClockMhz * 0.08f).toInt()}.2mA"),
                Triple("VDD_CORE", if (boostActive) "1.32V" else "1.20V", String.format(Locale.US, "%.1fmA", 5.8f + (if (boostActive) 3.1f else 0f))),
                Triple("VTX_BOOST", String.format(Locale.US, "%.2fV", hubState.vtxBoostVolts), String.format(Locale.US, "%.1fmA", 4.4f + currentSample.pressure * 6f)),
                Triple("AVDD_ADC", "3.30V", String.format(Locale.US, "%.1fmA", 2.9f + (latencyMetrics.currentSamplingHz.toFloat() / 240f)))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rails.forEach { (rail, volt, curr) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, (if (boostActive) tertiary else primary).copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(rail, style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text(volt, style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold), color = primary, maxLines = 1)
                            Text(curr, style = MonoMetricStyle.copy(fontSize = 8.5.sp), color = secondary, maxLines = 1)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "XTAL 48MHz -> SPI ${hubState.spiClockMhz.toInt()}MHz -> TX 562kHz",
                    style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = VioletTilt,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Button(
                    onClick = onToggleTurboRail,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (boostActive) tertiary else primary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("subsys_turbo_rail_button")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (boostActive) "Turbo Rail: ON" else "Boost 12V Rail",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubsysIrqVectorAndDmaRingCard(
    hubState: SubsystemHubState,
    latencyMetrics: LatencyMetrics,
    deviceResponseState: DeviceResponseSnapshot,
    liquidGlassEnabled: Boolean = false,
    onTriggerIrqStorm: () -> Unit,
    onFlushDmaRing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, VioletTilt.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("subsys_irq_dma_card")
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
                    Icon(Icons.Filled.Security, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                    Text(
                        text = "32-Slot DMA Ring & Kernel IRQ Vector Table",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = "HEAD ${hubState.dmaRingHead} • IRQ#${hubState.irqStormCount}",
                    color = VioletTilt,
                    compact = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular 32-Slot DMA Ring Visualizer
                Canvas(
                    modifier = Modifier
                        .size(86.dp)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.39f
                    drawCircle(outline.copy(alpha = 0.25f), radius = r, center = Offset(cx, cy), style = Stroke(8.dp.toPx()))
                    val activeSlots = ((hubState.dmaFillPct / 100f) * 32f).toInt().coerceIn(2, 32)
                    for (slot in 0 until 32) {
                        val angle = -90.0 + (slot / 32.0) * 360.0
                        val rad = Math.toRadians(angle)
                        val px = cx + (cos(rad) * r).toFloat()
                        val py = cy + (sin(rad) * r).toFloat()
                        val isHead = slot == (hubState.dmaRingHead % 32)
                        val isOccupied = slot < activeSlots
                        drawCircle(
                            color = when {
                                isHead -> tertiary
                                isOccupied -> secondary
                                else -> outline.copy(alpha = 0.3f)
                            },
                            radius = if (isHead) 3.8.dp.toPx() else 2.2.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                    drawArc(
                        color = primary,
                        startAngle = -90f,
                        sweepAngle = (hubState.dmaFillPct / 100f) * 360f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
                        size = Size(r * 1.24f, r * 1.24f),
                        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Live Kernel IRQ Table
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val irqRows = listOf(
                        "IRQ#42 WACOM_EMR" to "${latencyMetrics.currentSamplingHz.toInt().coerceAtLeast(120)}Hz",
                        "IRQ#43 SPI0_DMA_RX" to "${hubState.dmaFillPct}% RING",
                        "IRQ#44 PEN_HOVER_Z" to "${latencyMetrics.hoverEventsCount} HITS",
                        "IRQ#45 VSYNC_TE" to String.format(Locale.US, "%.1fms", latencyMetrics.lastFrameDeltaMs),
                        "IRQ#46 ACK_FIFO" to "SEQ#${deviceResponseState.deviceAckSeq}"
                    )
                    irqRows.forEach { (irqName, metric) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(irqName, style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = primary)
                            Text(metric, style = MonoMetricStyle.copy(fontSize = 8.5.sp), color = secondary)
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onTriggerIrqStorm,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletTilt),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("subsys_irq_storm_button")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Trigger IRQ Storm", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedButton(
                    onClick = onFlushDmaRing,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("subsys_flush_dma_button")
                ) {
                    Text("Flush DMA Ring", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
fun SubsysMemoryRegisterDumperCard(
    hubState: SubsystemHubState,
    nodes: List<WacomSubsystemNode>,
    rawMotionPacket: RawMotionPacket,
    emfSnapshot: EmfTelemetrySnapshot,
    liquidGlassEnabled: Boolean = false,
    onVerifyNvm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("subsys_reg_dump_card")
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
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "MMIO Register Bank & EEPROM NVM Verifier",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = "NVM CHK #${hubState.nvmVerifiedCount}",
                    color = secondary,
                    compact = true
                )
            }

            HorizontalDivider(color = outline.copy(alpha = 0.25f))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                nodes.take(12).chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { n ->
                            val valHex = String.format(
                                Locale.US,
                                "0x%04X",
                                ((n.irqCount.toInt() xor rawMotionPacket.pressure4096 xor (emfSnapshot.deltaUt * 10f).toInt()) and 0xFFFF)
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${n.registerHex}:${n.code.take(6)}",
                                    style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = VioletTilt
                                )
                                Text(
                                    text = valHex,
                                    style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = primary
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onVerifyNvm,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subsys_verify_nvm_button")
            ) {
                Text(
                    text = "Verify EEPROM LUT & Checksum (${nodes.size} Subsystems)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
