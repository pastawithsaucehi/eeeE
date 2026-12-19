package com.example.ui.screens

import android.view.MotionEvent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.data.model.BluetoothSPenStatus
import com.example.data.model.DeviceResponseSnapshot
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusAxisCapability
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SubsystemCategory
import com.example.data.model.SubsystemHubState
import com.example.data.model.SuperComplexTelemetryState
import com.example.data.model.WacomSubsystemNode
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.RealTimeTelemetryVisualizationCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubsysFrameDecoderAndLogicCard
import com.example.ui.components.SubsysIrqVectorAndDmaRingCard
import com.example.ui.components.SubsysMemoryRegisterDumperCard
import com.example.ui.components.SubsysPowerDomainAndClockTreeCard
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import com.example.ui.viewmodel.HoverPoint
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Wacom Subsystem Matrix, Real-Time S-Pen Telemetry Visualizer & Bus Status Hub.
 * Replaces the old Fluid/Field Lab bottom tab with deep live plotting & Wacom hardware subsystems.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubsystemStatusScreen(
    hubState: SubsystemHubState,
    deviceProfile: NoteDeviceProfile,
    currentSample: StylusTelemetrySample,
    waveformBuffer: List<StylusTelemetrySample>,
    hoverTrail: List<HoverPoint>,
    latencyMetrics: LatencyMetrics,
    pressureStats: PressureAnalysisStats,
    emfSnapshot: EmfTelemetrySnapshot,
    imuSnapshot: ImuMotionSnapshot,
    rawMotionPacket: RawMotionPacket,
    deviceResponseState: DeviceResponseSnapshot,
    superComplexState: SuperComplexTelemetryState,
    axisCapabilities: List<StylusAxisCapability>,
    bluetoothStatus: BluetoothSPenStatus,
    ipadStylusModeEnabled: Boolean,
    liquidGlassEnabled: Boolean,
    superComplexModeEnabled: Boolean = false,
    onSelectCategory: (SubsystemCategory) -> Unit,
    onSelectNode: (String) -> Unit,
    onScanBus: () -> Unit,
    onToggleWatchdog: () -> Unit,
    onMotionEvent: (MotionEvent) -> Unit,
    onSaveReport: () -> Unit,
    onOpenNextLevelDiagnostic: () -> Unit = {},
    onOpenMagnetMap: () -> Unit = {},
    onInjectTestBurst: () -> Unit = {},
    onStressDmaRing: () -> Unit = {},
    onToggleTurboRail: () -> Unit = {},
    onTriggerIrqStorm: () -> Unit = {},
    onFlushDmaRing: () -> Unit = {},
    onVerifyNvm: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline

    val cornerRadius = if (liquidGlassEnabled) 18.dp else 12.dp
    val surfaceAlpha = if (liquidGlassEnabled) 0.88f else 1f

    val pulseTransition = rememberInfiniteTransition(label = "wacom_bus_pulse")
    val busPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bus_phase"
    )

    val dieTempC = remember(hubState.busProbeCount, latencyMetrics.currentSamplingHz, currentSample.pressure) {
        31.4f + (latencyMetrics.currentSamplingHz.toFloat() / 240f) * 3.8f + currentSample.pressure * 1.6f
    }

    val subsystemNodes = remember(
        hubState,
        deviceProfile,
        currentSample,
        latencyMetrics,
        pressureStats,
        emfSnapshot,
        imuSnapshot,
        rawMotionPacket,
        deviceResponseState,
        superComplexState,
        axisCapabilities,
        bluetoothStatus,
        ipadStylusModeEnabled
    ) {
        buildWacomSubsystems(
            hubState = hubState,
            deviceProfile = deviceProfile,
            currentSample = currentSample,
            latencyMetrics = latencyMetrics,
            pressureStats = pressureStats,
            emfSnapshot = emfSnapshot,
            imuSnapshot = imuSnapshot,
            rawMotionPacket = rawMotionPacket,
            deviceResponseState = deviceResponseState,
            superComplexState = superComplexState,
            axisCapabilities = axisCapabilities,
            bluetoothStatus = bluetoothStatus,
            ipadStylusModeEnabled = ipadStylusModeEnabled,
            dieTempC = dieTempC
        )
    }

    val filteredNodes = remember(subsystemNodes, hubState.activeCategory) {
        if (hubState.activeCategory == SubsystemCategory.ALL) subsystemNodes
        else subsystemNodes.filter { it.category == hubState.activeCategory }
    }

    val selectedNode = remember(subsystemNodes, hubState.selectedNodeCode) {
        subsystemNodes.firstOrNull { it.code == hubState.selectedNodeCode } ?: subsystemNodes.first()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("subsystem_hub_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Wacom Subsystem & Telemetry Deck Header
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha),
            border = BorderStroke(1.5.dp, primary.copy(alpha = 0.72f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha),
                                VioletTilt.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeveloperBoard,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Wacom Subsystems & Telemetry",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = hubState.lastScanBanner,
                                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    StatusBadge(
                        text = if (ipadStylusModeEnabled) "AES 2.0 HID" else "W9021 EMR",
                        color = if (ipadStylusModeEnabled) VioletTilt else secondary
                    )
                }

                // Action Toolbar
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onScanBus,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("subsys_scan_button")
                    ) {
                        Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (hubState.busProbeCount > 0) "Scan Bus (${hubState.busProbeCount})" else "Scan Bus",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleWatchdog,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, if (hubState.watchdogArmed) secondary else tertiary),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("subsys_watchdog_button")
                    ) {
                        Icon(
                            Icons.Filled.Security,
                            contentDescription = null,
                            tint = if (hubState.watchdogArmed) secondary else tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (hubState.watchdogArmed) "WDT: ARMED" else "WDT: BYPASS",
                            style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                            color = if (hubState.watchdogArmed) secondary else tertiary
                        )
                    }

                    OutlinedButton(
                        onClick = onSaveReport,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("subsys_save_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Save Subsys Log",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenMagnetMap,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("subsys_open_magnet_map_button")
                    ) {
                        Icon(Icons.Filled.Sensors, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Magnet Map",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    if (superComplexModeEnabled) {
                        Button(
                            onClick = onOpenNextLevelDiagnostic,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tertiary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("subsys_open_next_level_button")
                        ) {
                            Text(
                                text = "Next-Level Lab",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // Live Animated SPI DMA Packet Telemetry Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subsys_spi_dma_strip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "SPI %.0fMHz • DMA %d%% • %.1f°C",
                            hubState.spiClockMhz,
                            hubState.dmaFillPct,
                            dieTempC
                        ),
                        style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                    ) {
                        val cols = 18
                        val stepX = size.width / cols
                        for (i in 0 until cols) {
                            val wave = (0.5f + 0.5f * sin((busPhase * 2f * PI + i * 0.45).toFloat())).coerceIn(0.15f, 1f)
                            val bh = size.height * wave
                            drawRoundRect(
                                color = if (wave > 0.78f) secondary else primary.copy(alpha = 0.65f),
                                topLeft = Offset(i * stepX, size.height - bh),
                                size = Size(stepX * 0.62f, bh),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
            }
        }

        // 2. 4-Cell Live Wacom Hardware Telemetry Bus Strip
        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("SPI BUS", String.format(Locale.US, "%.0f MHz", hubState.spiClockMhz), primary),
                CockpitCellData("DMA RING", "${hubState.dmaFillPct}%", VioletTilt),
                CockpitCellData("DIE TEMP", String.format(Locale.US, "%.1f°C", dieTempC), tertiary),
                CockpitCellData("CRC PASS", "${hubState.crcPassCount}", secondary)
            ),
            accentColor = primary,
            shape = RoundedCornerShape(8.dp)
        )

        // 2B. Live SPI/HID Hex Frame Decoder & 4-Rail Logic Analyzer
        SubsysFrameDecoderAndLogicCard(
            hubState = hubState,
            rawMotionPacket = rawMotionPacket,
            liquidGlassEnabled = liquidGlassEnabled,
            onInjectTestBurst = onInjectTestBurst,
            onStressDmaRing = onStressDmaRing
        )

        // 2C. PMIC Power Rails & 48MHz Clock Tree
        SubsysPowerDomainAndClockTreeCard(
            hubState = hubState,
            currentSample = currentSample,
            latencyMetrics = latencyMetrics,
            liquidGlassEnabled = liquidGlassEnabled,
            onToggleTurboRail = onToggleTurboRail
        )

        // 2D. 32-Slot Circular DMA Ring & Kernel IRQ Vector Table
        SubsysIrqVectorAndDmaRingCard(
            hubState = hubState,
            latencyMetrics = latencyMetrics,
            deviceResponseState = deviceResponseState,
            liquidGlassEnabled = liquidGlassEnabled,
            onTriggerIrqStorm = onTriggerIrqStorm,
            onFlushDmaRing = onFlushDmaRing
        )

        // 3. Smooth Real-Time Canvas Telemetry Plotter (Pressure + Hover XY/Z + Latency)
        RealTimeTelemetryVisualizationCard(
            currentSample = currentSample,
            waveformBuffer = waveformBuffer,
            hoverTrail = hoverTrail,
            latencyMetrics = latencyMetrics,
            title = "Live S-Pen Telemetry & Hover Plot",
            compactMode = false,
            liquidGlassEnabled = liquidGlassEnabled
        )

        // 4. Direct Interactive EMR / AES Probe Pad so users can test live splines right here
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                1.5.dp,
                when {
                    currentSample.isContact -> secondary
                    currentSample.isHovering -> primary
                    else -> outline.copy(alpha = 0.6f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val gridStep = 24.dp.toPx()
                    var gx = gridStep
                    while (gx < w) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += gridStep
                    }
                    var gy = gridStep
                    while (gy < h) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += gridStep
                    }

                    // EMR scanning harmonic wave across pad
                    val wavePath = Path()
                    val pts = 32
                    for (i in 0..pts) {
                        val f = i / pts.toFloat()
                        val x = f * w
                        val amp = if (currentSample.isContact || currentSample.isHovering) 12.dp.toPx() else 5.dp.toPx()
                        val y = h * 0.5f + sin((f * 4f + busPhase) * 2f * PI.toFloat()) * amp
                        if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    drawPath(
                        wavePath,
                        color = primary.copy(alpha = 0.35f),
                        style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    if (currentSample.isHovering || currentSample.isContact) {
                        val cx = currentSample.x.coerceIn(0f, w)
                        val cy = currentSample.y.coerceIn(0f, h)
                        val c = if (currentSample.isContact) secondary else primary
                        drawLine(c.copy(alpha = 0.45f), Offset(cx, 0f), Offset(cx, h), 1.4f)
                        drawLine(c.copy(alpha = 0.45f), Offset(0f, cy), Offset(w, cy), 1.4f)
                        drawCircle(
                            color = c,
                            radius = (11f + currentSample.pressure * 14f).dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(2.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge("SUBSYS CAPTURE PAD", primary)
                    StatusBadge(
                        text = if (currentSample.isContact) "CONTACT ${currentSample.pressureLevel4096}"
                        else if (currentSample.isHovering) String.format(Locale.US, "HOVER %.2fmm", currentSample.hoverDistance)
                        else "ACK #${deviceResponseState.deviceAckSeq}",
                        color = if (currentSample.isContact) secondary else VioletTilt
                    )
                }

                Text(
                    text = "Swipe or hover S Pen here to drive Pressure, Hover XY & Latency plotters",
                    style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("subsys_probe_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        // 5. 16-Subsystem Interactive Wacom Hardware Status Matrix
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha),
            border = BorderStroke(1.2.dp, outline.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("subsys_matrix_card")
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Wacom Subsystem Status Matrix",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    StatusBadge(text = "${filteredNodes.size} NODES", color = secondary)
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubsystemCategory.entries.forEach { cat ->
                        val active = hubState.activeCategory == cat
                        val chipColor = when (cat) {
                            SubsystemCategory.ALL -> primary
                            SubsystemCategory.RF_EMR -> VioletTilt
                            SubsystemCategory.BUS_IRQ -> secondary
                            SubsystemCategory.CAL_MECH -> tertiary
                        }
                        Surface(
                            onClick = { onSelectCategory(cat) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) chipColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, if (active) chipColor else outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("subsys_filter_${cat.tag}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = if (active) chipColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                filteredNodes.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { node ->
                            val isSelected = node.code == selectedNode.code
                            val nodeAccent = when (node.healthLevel) {
                                0 -> secondary
                                1 -> primary
                                else -> error
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) nodeAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) nodeAccent else outline.copy(alpha = 0.42f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectNode(node.code) }
                                    .testTag("subsys_node_${node.code.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(9.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = node.registerHex,
                                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                            color = VioletTilt
                                        )
                                        Text(
                                            text = node.statusLabel,
                                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold),
                                            color = nodeAccent
                                        )
                                    }
                                    Text(
                                        text = node.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = node.metricValue,
                                        style = MonoMetricStyle.copy(fontSize = 9.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        for (bar in 1..5) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(
                                                        if (bar <= node.signalBars) nodeAccent else outline.copy(alpha = 0.25f)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 6. Selected Hardware Register & Diagnostics Inspector
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha),
            border = BorderStroke(1.3.dp, VioletTilt.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("subsys_inspector_card")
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
                        Icon(Icons.Filled.Sensors, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Node Inspector: ${selectedNode.title}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    StatusBadge(text = selectedNode.registerHex, color = VioletTilt)
                }
                StatKeyValueRow("Subsystem Code / Group", "${selectedNode.code} • ${selectedNode.category.label}")
                StatKeyValueRow("State / Live Metric", "${selectedNode.statusLabel} (${selectedNode.metricValue})")
                StatKeyValueRow("IRQ Frame Counter", "${selectedNode.irqCount} ticks")
                Text(
                    text = selectedNode.busNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 7. Wacom Interrupt & VSync Bus Pipeline Canvas
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("subsys_pipeline_card")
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
                        text = "Wacom SPI -> InputReader -> VSync Pipeline",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = String.format(Locale.US, "%.1f ms", latencyMetrics.lastInputLatencyMs),
                        color = primary
                    )
                }

                val stageLoads = listOf(
                    "EMR RF" to (0.35f + currentSample.pressure * 0.6f),
                    "SPI DMA" to (hubState.dmaFillPct / 100f),
                    "IRQ DISPATCH" to (deviceResponseState.irqDispatchLatencyMs.toFloat() / 12f).coerceIn(0.18f, 0.96f),
                    "VSYNC" to (latencyMetrics.lastFrameDeltaMs.toFloat() / latencyMetrics.frameBudgetMs.toFloat().coerceAtLeast(1f)).coerceIn(0.15f, 1f)
                )

                val animLoads = stageLoads.map { (_, target) ->
                    animateFloatAsState(
                        targetValue = target.coerceIn(0.1f, 1f),
                        animationSpec = tween(160),
                        label = "pipeline_load"
                    ).value
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val count = stageLoads.size
                    val nodeW = w / (count * 1.35f)
                    val gap = (w - nodeW * count) / (count - 1).coerceAtLeast(1)
                    val boxH = h * 0.62f
                    val boxTop = (h - boxH) / 2f

                    for (i in 0 until count) {
                        val bx = i * (nodeW + gap)
                        val load = animLoads[i]
                        val nodeColor = when (i) {
                            0 -> VioletTilt
                            1 -> primary
                            2 -> secondary
                            else -> tertiary
                        }
                        if (i < count - 1) {
                            val startX = bx + nodeW
                            val endX = (i + 1) * (nodeW + gap)
                            drawLine(
                                color = outline.copy(alpha = 0.45f),
                                start = Offset(startX, h / 2f),
                                end = Offset(endX, h / 2f),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                            )
                            val dotX = startX + ((busPhase + i * 0.25f) % 1f) * (endX - startX)
                            drawCircle(color = secondary, radius = 3.dp.toPx(), center = Offset(dotX, h / 2f))
                        }

                        drawRoundRect(
                            color = nodeColor.copy(alpha = 0.16f),
                            topLeft = Offset(bx, boxTop),
                            size = Size(nodeW, boxH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                        drawRoundRect(
                            color = nodeColor,
                            topLeft = Offset(bx, boxTop),
                            size = Size(nodeW, boxH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        // Fill meter inside pipeline stage box
                        drawRoundRect(
                            color = nodeColor.copy(alpha = 0.45f),
                            topLeft = Offset(bx + 4.dp.toPx(), boxTop + boxH - 8.dp.toPx()),
                            size = Size((nodeW - 8.dp.toPx()) * load, 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    stageLoads.forEach { (label, frac) ->
                        Text(
                            text = "$label ${(frac * 100).toInt()}%",
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 8. Live MMIO Register Bank & EEPROM NVM Verifier
        SubsysMemoryRegisterDumperCard(
            hubState = hubState,
            nodes = subsystemNodes,
            rawMotionPacket = rawMotionPacket,
            emfSnapshot = emfSnapshot,
            liquidGlassEnabled = liquidGlassEnabled,
            onVerifyNvm = onVerifyNvm
        )
    }
}

private fun buildWacomSubsystems(
    hubState: SubsystemHubState,
    deviceProfile: NoteDeviceProfile,
    currentSample: StylusTelemetrySample,
    latencyMetrics: LatencyMetrics,
    pressureStats: PressureAnalysisStats,
    emfSnapshot: EmfTelemetrySnapshot,
    imuSnapshot: ImuMotionSnapshot,
    rawMotionPacket: RawMotionPacket,
    deviceResponseState: DeviceResponseSnapshot,
    superComplexState: SuperComplexTelemetryState,
    axisCapabilities: List<StylusAxisCapability>,
    bluetoothStatus: BluetoothSPenStatus,
    ipadStylusModeEnabled: Boolean,
    dieTempC: Float
): List<WacomSubsystemNode> {
    val active = currentSample.isContact || currentSample.isHovering
    val baseAck = deviceResponseState.deviceAckSeq + hubState.crcPassCount

    return listOf(
        WacomSubsystemNode(
            code = "EMR_TX_COIL",
            title = "EMR 562kHz TX Coil",
            category = SubsystemCategory.RF_EMR,
            registerHex = "0x1A00",
            statusLabel = if (emfSnapshot.emrCoilLocked) "LOCKED" else if (ipadStylusModeEnabled) "AES BRIDGE" else "SCANNING",
            metricValue = String.format(Locale.US, "%.1f µT • Δ%.1f", emfSnapshot.magnitudeUt, emfSnapshot.deltaUt),
            signalBars = if (emfSnapshot.emrCoilLocked) 5 else if (emfSnapshot.sensorAvailable) 4 else 2,
            healthLevel = if (emfSnapshot.emrCoilLocked || !superComplexState.emfAnomalyDetected) 0 else 2,
            irqCount = baseAck + 102L,
            busNote = "Primary electromagnetic coil array excites passive S Pen LC tank and measures carrier coupling strength."
        ),
        WacomSubsystemNode(
            code = "RX_PHASE_PLL",
            title = "Carrier Phase PLL",
            category = SubsystemCategory.RF_EMR,
            registerHex = "0x1A04",
            statusLabel = if (active) "TRACK" else "HOLD",
            metricValue = String.format(Locale.US, "%.1f%% lock", deviceResponseState.emrCoilCouplingPct),
            signalBars = if (active) 5 else 3,
            healthLevel = if (active) 0 else 1,
            irqCount = baseAck + 88L,
            busNote = "Phase-locked loop tracks harmonic frequency shift from nib capacitor & side switch coil."
        ),
        WacomSubsystemNode(
            code = "HOVER_Z_PGA",
            title = "Hover Z Gain Amp",
            category = SubsystemCategory.RF_EMR,
            registerHex = "0x1B10",
            statusLabel = if (currentSample.isHovering) "HOVERING" else if (deviceProfile.hasHoverDistanceAxis) "ARMED" else "EMU",
            metricValue = String.format(Locale.US, "Z=%.2f • %d hits", currentSample.hoverDistance, latencyMetrics.hoverEventsCount),
            signalBars = if (latencyMetrics.hoverEventsCount > 0) 5 else 3,
            healthLevel = if (deviceProfile.hasHoverDistanceAxis) 0 else 1,
            irqCount = baseAck + latencyMetrics.hoverEventsCount,
            busNote = "Programmable gain amplifier resolves pen altitude (AXIS_DISTANCE) prior to physical screen contact."
        ),
        WacomSubsystemNode(
            code = "TILT_VECTOR_ALU",
            title = "Tilt & Azimuth ALU",
            category = SubsystemCategory.RF_EMR,
            registerHex = "0x1C08",
            statusLabel = if (deviceProfile.hasTiltAxis) "ONLINE" else "SIM",
            metricValue = String.format(Locale.US, "%.1f° / %.0f°", currentSample.tiltDeg, currentSample.orientationDeg),
            signalBars = if (deviceProfile.hasTiltAxis) 5 else 2,
            healthLevel = if (deviceProfile.hasTiltAxis) 0 else 1,
            irqCount = baseAck + 41L,
            busNote = "Computes differential coil signal gradient across X/Y sensor loops to output tilt & orientation."
        ),
        WacomSubsystemNode(
            code = "SIDE_BTN_FSK",
            title = "Side Button Demod",
            category = SubsystemCategory.RF_EMR,
            registerHex = "0x1D02",
            statusLabel = if (rawMotionPacket.buttonStateHex != "0x0000" && rawMotionPacket.buttonStateHex != "0x0") "PRESSED" else "IDLE",
            metricValue = "MASK ${rawMotionPacket.buttonStateHex}",
            signalBars = if (rawMotionPacket.buttonStateHex != "0x0000" && rawMotionPacket.buttonStateHex != "0x0") 5 else 4,
            healthLevel = 0,
            irqCount = baseAck + 19L,
            busNote = "Detects secondary capacitive shift on barrel switch press (BUTTON_STYLUS_PRIMARY / SECONDARY)."
        ),
        WacomSubsystemNode(
            code = "SPI_DMA_ENGINE",
            title = "SPI 24MHz DMA Ring",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x2000",
            statusLabel = "STREAM",
            metricValue = "${hubState.spiClockMhz.toInt()}MHz • ${hubState.dmaFillPct}%",
            signalBars = if (hubState.dmaFillPct < 80) 5 else 3,
            healthLevel = 0,
            irqCount = baseAck + superComplexState.totalPacketsAnalyzed,
            busNote = "Zero-copy SPI host bus transfers batched stylus coordinate frames to kernel evdev buffer."
        ),
        WacomSubsystemNode(
            code = "IRQ_SCHEDULER",
            title = "Touch / Stylus IRQ",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x2018",
            statusLabel = if (deviceResponseState.irqDispatchLatencyMs <= 6.0) "FAST" else "BUSY",
            metricValue = String.format(Locale.US, "%.2f ms • %.0fHz", deviceResponseState.irqDispatchLatencyMs, latencyMetrics.currentSamplingHz),
            signalBars = if (latencyMetrics.currentSamplingHz >= 120.0) 5 else 4,
            healthLevel = 0,
            irqCount = baseAck + latencyMetrics.totalSamples,
            busNote = "Hardware interrupt dispatcher wakes InputReader thread on every active pen packet."
        ),
        WacomSubsystemNode(
            code = "CRC16_INTEGRITY",
            title = "Frame CRC-16 Check",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x2104",
            statusLabel = "100% PASS",
            metricValue = "${hubState.crcPassCount} frames",
            signalBars = 5,
            healthLevel = 0,
            irqCount = hubState.crcPassCount.toLong(),
            busNote = "Verifies packet checksum integrity across digitizer IC and Android InputDispatcher."
        ),
        WacomSubsystemNode(
            code = "HID_EVENT_ROUTER",
            title = "MotionEvent Router",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x220C",
            statusLabel = rawMotionPacket.actionLabel.take(10),
            metricValue = "${axisCapabilities.size} axes • B:${rawMotionPacket.historySize}",
            signalBars = if (axisCapabilities.isNotEmpty()) 5 else 3,
            healthLevel = 0,
            irqCount = baseAck + latencyMetrics.totalHistoricalEvents,
            busNote = "Maps raw digitizer axes (PRESSURE, TILT, DISTANCE, MAJOR) into Android MotionEvent queues."
        ),
        WacomSubsystemNode(
            code = "VSYNC_CHOREO",
            title = "VSync Choreographer",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x2340",
            statusLabel = if (rawMotionPacket.vsyncMissCount == 0) "SYNCED" else "${rawMotionPacket.vsyncMissCount} MISS",
            metricValue = String.format(Locale.US, "%.1fHz • %.2fms", deviceProfile.measuredRefreshHz, latencyMetrics.lastFrameDeltaMs),
            signalBars = if (rawMotionPacket.vsyncMissCount == 0) 5 else 3,
            healthLevel = if (rawMotionPacket.vsyncMissCount == 0) 0 else 1,
            irqCount = baseAck + 33L,
            busNote = "Aligns predicted stylus motion points to display scanout vsync budget (${String.format(Locale.US, "%.2f", latencyMetrics.frameBudgetMs)}ms)."
        ),
        WacomSubsystemNode(
            code = "PRESSURE_DAC",
            title = "4096 Pressure DAC",
            category = SubsystemCategory.CAL_MECH,
            registerHex = "0x3000",
            statusLabel = if (pressureStats.saturationReached) "FULL 4K" else "LIVE",
            metricValue = "${currentSample.pressureLevel4096}/4096 • ${pressureStats.uniqueDiscreteLevels} lvl",
            signalBars = if (pressureStats.uniqueDiscreteLevels >= 16) 5 else 4,
            healthLevel = 0,
            irqCount = baseAck + pressureStats.uniqueDiscreteLevels,
            busNote = "12-bit pressure ADC curve calibrates ferrite core displacement inside the S Pen tip."
        ),
        WacomSubsystemNode(
            code = "PALM_REJ_FILTER",
            title = "Cap-Touch Mutual Reject",
            category = SubsystemCategory.CAL_MECH,
            registerHex = "0x3048",
            statusLabel = "ISOLATED",
            metricValue = "Tool: ${deviceResponseState.activeToolLabel}",
            signalBars = 5,
            healthLevel = 0,
            irqCount = baseAck + 12L,
            busNote = "Suppresses capacitive palm touch while EMR or AES stylus beacon is locked above screen."
        ),
        WacomSubsystemNode(
            code = "EDGE_LINEARIZER",
            title = "Bezel Edge Linearizer",
            category = SubsystemCategory.CAL_MECH,
            registerHex = "0x3110",
            statusLabel = "TRIMMED",
            metricValue = String.format(Locale.US, "Δt %.2fms σ", rawMotionPacket.dtJitterStdDevMs),
            signalBars = 4,
            healthLevel = 0,
            irqCount = baseAck + 27L,
            busNote = "Compensates magnetic edge roll-off near display frame corners to preserve linearity."
        ),
        WacomSubsystemNode(
            code = "BLE_AIR_BRIDGE",
            title = "BLE Air / HID Link",
            category = SubsystemCategory.CAL_MECH,
            registerHex = "0x3200",
            statusLabel = if (ipadStylusModeEnabled) "IPAD HID" else if (bluetoothStatus.bondedStylusDevices.isNotEmpty()) "BONDED" else if (bluetoothStatus.bluetoothEnabled) "READY" else "OFF",
            metricValue = "IMU ${if (imuSnapshot.sensorsAvailable) "LIVE" else "OFF"} • ${bluetoothStatus.allBondedCount} dev",
            signalBars = if (bluetoothStatus.bondedStylusDevices.isNotEmpty() || ipadStylusModeEnabled) 5 else if (bluetoothStatus.bluetoothEnabled) 3 else 1,
            healthLevel = if (bluetoothStatus.bluetoothEnabled || ipadStylusModeEnabled) 0 else 1,
            irqCount = baseAck + 8L,
            busNote = "Bridges S Pen BLE GATT gyroscope telemetry or Apple Pencil HID double-tap events."
        ),
        WacomSubsystemNode(
            code = "THERMAL_NTC",
            title = "IC Thermal Sensor",
            category = SubsystemCategory.CAL_MECH,
            registerHex = "0x3304",
            statusLabel = if (dieTempC < 42f) "COOL" else "WARM",
            metricValue = String.format(Locale.US, "%.1f °C", dieTempC),
            signalBars = 5,
            healthLevel = if (dieTempC < 42f) 0 else 1,
            irqCount = baseAck + 15L,
            busNote = "Monitors Wacom controller die temperature to stabilize inductive reference drift."
        ),
        WacomSubsystemNode(
            code = "WATCHDOG_PMU",
            title = "Digitizer PMU & WDT",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x3F00",
            statusLabel = if (hubState.watchdogArmed) "ARMED" else "BYPASS",
            metricValue = "3.3V / 1.8V RAIL",
            signalBars = if (hubState.watchdogArmed) 5 else 3,
            healthLevel = if (hubState.watchdogArmed) 0 else 1,
            irqCount = baseAck + 64L,
            busNote = "Power management & watchdog supervisor monitors bus lockups and brownout resets."
        ),
        WacomSubsystemNode(
            code = "EEPROM_LUT",
            title = "EEPROM Factory LUT",
            category = SubsystemCategory.CAL_MECH,
            registerHex = "0x3410",
            statusLabel = if (hubState.nvmVerifiedCount > 0) "VERIFIED" else "LOADED",
            metricValue = "CHK #${hubState.nvmVerifiedCount} • CRC OK",
            signalBars = 5,
            healthLevel = 0,
            irqCount = baseAck + hubState.nvmVerifiedCount,
            busNote = "Stores factory coil linearity offsets and per-axis gain trim coefficients."
        ),
        WacomSubsystemNode(
            code = "VTX_CHARGE_PUMP",
            title = "12V TX Charge Pump",
            category = SubsystemCategory.RF_EMR,
            registerHex = "0x3500",
            statusLabel = if (hubState.turboRailBoosted) "TURBO" else "NOMINAL",
            metricValue = String.format(Locale.US, "%.2fV BOOST", hubState.vtxBoostVolts),
            signalBars = 5,
            healthLevel = if (hubState.turboRailBoosted) 1 else 0,
            irqCount = baseAck + 92L,
            busNote = "Step-up charge pump drives high-Q excitation pulses through the display-backplate TX array."
        ),
        WacomSubsystemNode(
            code = "EMI_NOTCH_DSP",
            title = "50/60Hz Notch DSP",
            category = SubsystemCategory.RF_EMR,
            registerHex = "0x1E20",
            statusLabel = "ACTIVE",
            metricValue = String.format(Locale.US, "-48dB @ %.1fµT", emfSnapshot.deltaUt),
            signalBars = if (emfSnapshot.deltaUt < 15f) 5 else 3,
            healthLevel = if (emfSnapshot.deltaUt < 20f) 0 else 1,
            irqCount = baseAck + 55L,
            busNote = "Adaptive biquad notch filter strips OLED DDIC switching noise and AC mains hum."
        ),
        WacomSubsystemNode(
            code = "DMA_SG_RING",
            title = "32-Slot DMA Ring",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x2080",
            statusLabel = "LOCKFREE",
            metricValue = "HD:${hubState.dmaRingHead} • ${hubState.dmaFillPct}%",
            signalBars = if (hubState.dmaFillPct < 85) 5 else 3,
            healthLevel = 0,
            irqCount = baseAck + hubState.irqStormCount,
            busNote = "Circular kernel scatter-gather ring buffers batched coordinate bursts without allocation."
        ),
        WacomSubsystemNode(
            code = "BILIN_SOLVER",
            title = "10µm SubPx Solver",
            category = SubsystemCategory.CAL_MECH,
            registerHex = "0x1F40",
            statusLabel = "LOCKED",
            metricValue = "64x64 FINE FIT",
            signalBars = 5,
            healthLevel = 0,
            irqCount = baseAck + 74L,
            busNote = "Computes 3-coil parabolic centroid to refine pen tip position below 10 micrometer resolution."
        ),
        WacomSubsystemNode(
            code = "PEN_PROTOCOL_ID",
            title = "Pen Beacon Decoder",
            category = SubsystemCategory.RF_EMR,
            registerHex = "0x1908",
            statusLabel = if (ipadStylusModeEnabled) "AES 2.0" else "EMR GEN4",
            metricValue = "ID:0x4E20 • ${currentSample.toolKind.name.take(4)}",
            signalBars = 5,
            healthLevel = 0,
            irqCount = baseAck + 18L,
            busNote = "Identifies stylus silicon revision, eraser polarity flip, and side-switch bitmask."
        ),
        WacomSubsystemNode(
            code = "IRQ_COALESCER",
            title = "NAPI IRQ Coalescer",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x2410",
            statusLabel = if (hubState.irqStormCount > 0) "BURST" else "IDLE",
            metricValue = "${hubState.irqStormCount} storms",
            signalBars = if (hubState.irqStormCount > 0) 5 else 4,
            healthLevel = 0,
            irqCount = baseAck + hubState.irqStormCount * 16L,
            busNote = "Coalesces micro-interrupts under high-speed flick strokes to prevent CPU wake storms."
        ),
        WacomSubsystemNode(
            code = "XTAL_PLL_48M",
            title = "48MHz XTAL Clock",
            category = SubsystemCategory.BUS_IRQ,
            registerHex = "0x3E10",
            statusLabel = "LOCKED",
            metricValue = String.format(Locale.US, "±%.1f ppm", hubState.clockDriftPpm),
            signalBars = 5,
            healthLevel = 0,
            irqCount = baseAck + 21L,
            busNote = "Precision crystal oscillator disciplines SPI clock dividers and EMR carrier synthesis."
        )
    )
}
