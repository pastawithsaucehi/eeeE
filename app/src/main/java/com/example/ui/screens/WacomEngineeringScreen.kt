package com.example.ui.screens

import android.view.MotionEvent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusAxisCapability
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SuperComplexTelemetryState
import com.example.ui.components.AsicStressMode
import com.example.ui.components.CapacitiveEmrMatrixHeatmapCard
import com.example.ui.components.CockpitCellData
import com.example.ui.components.DigitizerLinearityAndFftCard
import com.example.ui.components.EmrLaplacianAndQuaternionCard
import com.example.ui.components.KalmanCovarianceAndDifferentialCard
import com.example.ui.components.KernelRegisterAndPipelineCard
import com.example.ui.components.KernelSpiHexStreamAndBitfieldCard
import com.example.ui.components.LiveDigitizerComputerCard
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.PllPhaseNoiseAndSubpixelDitherCard
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.SPenHoverTouchDeviceResponseCard
import com.example.ui.components.ShannonEntropyAndAllanVarianceCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.WacomAsicSmithAndLissajousCard
import com.example.ui.components.WacomCoilPhaseFieldMapCard
import com.example.ui.components.WacomCrosstalkAndHarmonicCard
import com.example.ui.components.WacomDieThermalFloorplanCard
import com.example.ui.components.WacomDualTraceTimingAndFilterCard
import com.example.ui.components.WacomFirmwareSelfTestBenchCard
import com.example.ui.components.WacomGestureFsmAndAnomalyLogCard
import com.example.ui.components.WacomHarmonicSweepAndRegisterCard
import com.example.ui.components.WacomNibMechanicsCrossSectionCard
import com.example.ui.components.WacomRawWaveletEyeDiagramCard
import com.example.ui.components.WacomResonanceSonarAndSweepCard
import com.example.ui.components.WacomSubsystemsStatusCard
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin

/**
 * Bottom-Bar Mode ("Wacom"): Deep Complex & Super-Complex Engineering Telemetry
 * for Wacom EMR, S Pen, Active Apple Pencil/USI & Touch Digitizer Measurements.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WacomEngineeringScreen(
    deviceProfile: NoteDeviceProfile,
    currentSample: StylusTelemetrySample,
    lastHoverReading: StylusTelemetrySample?,
    lastTouchReading: StylusTelemetrySample?,
    deviceResponseState: DeviceResponseSnapshot,
    waveformBuffer: List<StylusTelemetrySample>,
    latencyMetrics: LatencyMetrics,
    pressureStats: PressureAnalysisStats,
    emfSnapshot: EmfTelemetrySnapshot,
    imuSnapshot: ImuMotionSnapshot,
    rawMotionPacket: RawMotionPacket,
    superComplexState: SuperComplexTelemetryState,
    axisCapabilities: List<StylusAxisCapability>,
    rejectedFingerCount: Int,
    complexTestingEnabled: Boolean,
    superComplexModeEnabled: Boolean,
    ipadStylusModeEnabled: Boolean,
    ipadOs26To27Enabled: Boolean,
    liquidGlassEnabled: Boolean,
    onMotionEvent: (MotionEvent) -> Unit,
    onToggleComplexTesting: (Boolean) -> Unit,
    onToggleSuperComplexMode: (Boolean) -> Unit,
    onProbeHardware: () -> Unit,
    onSaveEngineeringReport: () -> Unit,
    onOpenNextLevelDiagnostic: () -> Unit = {},
    onOpenNibHealthLab: () -> Unit = {},
    onOpenMagnetMap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val engAccent = when {
        superComplexModeEnabled -> tertiary
        complexTestingEnabled -> secondary
        liquidGlassEnabled -> primary
        else -> VioletTilt
    }

    val signalUt = max(emfSnapshot.deltaUt, 0.25f)
    val noiseUt = max(superComplexState.emfNoiseRmsUt, 0.08f)
    val coilSnrDb = (20.0 * log10((signalUt / noiseUt).toDouble())).coerceIn(0.0, 68.0)
    val dacMillivolts = (currentSample.pressure.coerceIn(0f, 1f) * 3300f).toInt()
    val touchArea = (rawMotionPacket.touchMajor * rawMotionPacket.touchMinor).coerceAtLeast(0f)
    val toolArea = (rawMotionPacket.toolMajor * rawMotionPacket.toolMinor).coerceAtLeast(0f)
    val footprintRatio = if (touchArea > 0.1f) toolArea / touchArea else 1.0f
    var stressMode by remember { mutableStateOf(AsicStressMode.NOMINAL) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wacom_engineering_screen"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Engineering Command Banner & Complex / Super Complex Controls
        item {
            Surface(
                shape = RoundedCornerShape(if (liquidGlassEnabled) 20.dp else 12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.86f else 1f),
                border = BorderStroke(1.5.dp, engAccent.copy(alpha = 0.85f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    engAccent.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    VioletTilt.copy(alpha = 0.12f)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wacom & S Pen Engineering",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${deviceProfile.matchedGeneration} • ${deviceProfile.stylusDeviceName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusBadge(
                            text = when {
                                superComplexModeEnabled -> "SUPER ENG"
                                complexTestingEnabled -> "COMPLEX ENG"
                                else -> "ENG LAB"
                            },
                            color = engAccent
                        )
                    }

                    // Complex / Super Complex Direct Mode Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EngToggleChip(
                            label = if (complexTestingEnabled) "Complex: ON" else "Enable Complex",
                            active = complexTestingEnabled,
                            accent = secondary,
                            onClick = { onToggleComplexTesting(!complexTestingEnabled) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wacom_toggle_complex_pill")
                        )
                        EngToggleChip(
                            label = if (superComplexModeEnabled) "Super Complex: ON" else "Enable Super",
                            active = superComplexModeEnabled,
                            accent = tertiary,
                            onClick = { onToggleSuperComplexMode(!superComplexModeEnabled) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wacom_toggle_super_pill")
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = onProbeHardware,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = engAccent),
                            modifier = Modifier.testTag("wacom_eng_probe_button")
                        ) {
                            Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Probe Silicon")
                        }
                        OutlinedButton(
                            onClick = onSaveEngineeringReport,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("wacom_eng_save_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save Eng Report")
                        }
                        OutlinedButton(
                            onClick = onOpenNibHealthLab,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("wacom_open_nib_health_button")
                        ) {
                            Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nib Health")
                        }
                        OutlinedButton(
                            onClick = onOpenMagnetMap,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("wacom_open_magnet_map_button")
                        ) {
                            Icon(Icons.Filled.Memory, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Magnet Map")
                        }
                        if (superComplexModeEnabled) {
                            Button(
                                onClick = onOpenNextLevelDiagnostic,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = tertiary),
                                modifier = Modifier.testTag("wacom_open_next_level_button")
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Next-Level Lab")
                            }
                        }
                    }

                    // Live EMR Carrier & 12-Bit ADC Pulse Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wacom_carrier_pulse_strip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "EMR %s • ΔB %.1fµT • AR %.2f",
                                if (emfSnapshot.emrCoilLocked) "LOCK" else "SCAN",
                                emfSnapshot.deltaUt,
                                footprintRatio
                            ),
                            style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = engAccent
                        )
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                        ) {
                            val barCount = 16
                            val barW = (size.width / barCount) * 0.65f
                            val stepX = size.width / barCount
                            val pts = waveformBuffer.takeLast(barCount)
                            for (i in 0 until barCount) {
                                val sampleP = pts.getOrNull(i)?.pressure ?: ((i % 4) * 0.12f)
                                val barH = (size.height * (0.22f + sampleP.coerceIn(0f, 1f) * 0.78f))
                                drawRect(
                                    color = if (sampleP > 0.65f) tertiary else engAccent.copy(alpha = 0.75f),
                                    topLeft = Offset(i * stepX, size.height - barH),
                                    size = Size(barW, barH)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Wacom Controller 4-Cell Engineering Matrix
        item {
            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData(
                        label = "CONTROLLER",
                        value = if (ipadStylusModeEnabled) "240Hz AES" else "531kHz EMR",
                        color = primary
                    ),
                    CockpitCellData(
                        label = "COIL SNR",
                        value = String.format(Locale.US, "%.1f dB", coilSnrDb),
                        color = secondary
                    ),
                    CockpitCellData(
                        label = "12B DAC mV",
                        value = "${currentSample.pressureLevel4096}/${dacMillivolts}",
                        color = VioletTilt
                    ),
                    CockpitCellData(
                        label = "JITTER σ",
                        value = String.format(Locale.US, "%.2fms", rawMotionPacket.dtJitterStdDevMs),
                        color = tertiary
                    )
                ),
                accentColor = engAccent,
                shape = RoundedCornerShape(if (liquidGlassEnabled) 12.dp else 6.dp)
            )
        }

        // 2A. Interactive RLC Harmonic Sweep & 8-Register Silicon Control Card
        item {
            WacomHarmonicSweepAndRegisterCard(
                currentSample = currentSample,
                emfSnapshot = emfSnapshot,
                rawMotionPacket = rawMotionPacket,
                stressMode = stressMode,
                onSelectStressMode = { mode -> stressMode = mode },
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 2A2. 12x8 Inductive Loop Coil Array & Harmonic Flux Visualizer
        item {
            WacomCoilPhaseFieldMapCard(
                currentSample = currentSample,
                emfSnapshot = emfSnapshot,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 2A3. 4-Stage Hardware DSP Filter & Raw-vs-Filtered Envelope Plotter
        item {
            WacomDualTraceTimingAndFilterCard(
                waveformBuffer = waveformBuffer,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 2B. Live Screen-Responsive Workstation Computer
        item {
            LiveDigitizerComputerCard(
                deviceProfile = deviceProfile,
                currentSample = currentSample,
                waveformBuffer = waveformBuffer,
                latencyMetrics = latencyMetrics,
                rawMotionPacket = rawMotionPacket,
                emfSnapshot = emfSnapshot,
                superComplexState = superComplexState,
                rejectedFingerCount = rejectedFingerCount,
                complexTestingEnabled = complexTestingEnabled,
                superComplexModeEnabled = superComplexModeEnabled,
                ipadStylusModeEnabled = ipadStylusModeEnabled,
                ipadOs26To27Enabled = ipadOs26To27Enabled,
                liquidGlassEnabled = liquidGlassEnabled,
                onMotionEvent = onMotionEvent
            )
        }

        // 2C. Dedicated S Pen Hover, S Pen Touching & Live Device Responding Telemetry
        item {
            SPenHoverTouchDeviceResponseCard(
                deviceProfile = deviceProfile,
                currentSample = currentSample,
                lastHoverReading = lastHoverReading,
                lastTouchReading = lastTouchReading,
                deviceResponseState = deviceResponseState,
                waveformBuffer = waveformBuffer,
                rawMotionPacket = rawMotionPacket,
                superComplexState = superComplexState,
                liquidGlassEnabled = liquidGlassEnabled,
                onMotionEvent = onMotionEvent
            )
        }

        // 2D. Wacom 12-Subsystem Hardware Statuses Board
        item {
            WacomSubsystemsStatusCard(
                deviceProfile = deviceProfile,
                currentSample = currentSample,
                deviceResponseState = deviceResponseState,
                latencyMetrics = latencyMetrics,
                pressureStats = pressureStats,
                emfSnapshot = emfSnapshot,
                superComplexState = superComplexState,
                rejectedFingerCount = rejectedFingerCount,
                stressMode = stressMode,
                ipadStylusModeEnabled = ipadStylusModeEnabled,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 3. Interactive Sub-Pixel, Tilt Phase & Waveform Probe Pad
        item {
            Surface(
                shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, engAccent.copy(alpha = 0.8f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val step = 24.dp.toPx()
                        var x = step
                        while (x < w) {
                            drawLine(outline.copy(alpha = 0.14f), Offset(x, 0f), Offset(x, h), 1f)
                            x += step
                        }
                        var y = step
                        while (y < h) {
                            drawLine(outline.copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), 1f)
                            y += step
                        }

                        // Left Polar Tilt/EMR Phase Dial
                        val dialCx = w * 0.24f
                        val dialCy = h * 0.48f
                        val dialR = (minOf(w * 0.20f, h * 0.36f)).coerceAtLeast(30f)
                        drawCircle(primary.copy(alpha = 0.22f), radius = dialR, center = Offset(dialCx, dialCy), style = Stroke(1.2.dp.toPx()))
                        drawCircle(primary.copy(alpha = 0.16f), radius = dialR * 0.55f, center = Offset(dialCx, dialCy), style = Stroke(1.dp.toPx()))
                        drawLine(outline.copy(alpha = 0.3f), Offset(dialCx - dialR, dialCy), Offset(dialCx + dialR, dialCy), 1f)
                        drawLine(outline.copy(alpha = 0.3f), Offset(dialCx, dialCy - dialR), Offset(dialCx, dialCy + dialR), 1f)

                        if (currentSample.tiltDeg > 0.5f || currentSample.isContact || currentSample.isHovering) {
                            val azRad = Math.toRadians(currentSample.orientationDeg.toDouble() - 90.0)
                            val mag = (currentSample.tiltDeg.coerceIn(8f, 90f) / 90f) * dialR
                            val tx = dialCx + (cos(azRad) * mag).toFloat()
                            val ty = dialCy + (sin(azRad) * mag).toFloat()
                            drawLine(VioletTilt, Offset(dialCx, dialCy), Offset(tx, ty), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(secondary, radius = 4.dp.toPx(), center = Offset(tx, ty))
                        }

                        // Right Streaming dP/dt & EMF Oscilloscope Trace
                        val scopeLeft = w * 0.48f
                        val scopeW = w * 0.48f
                        val scopeTop = h * 0.16f
                        val scopeH = h * 0.64f
                        drawRect(
                            color = engAccent.copy(alpha = 0.25f),
                            topLeft = Offset(scopeLeft, scopeTop),
                            size = Size(scopeW, scopeH),
                            style = Stroke(1.dp.toPx())
                        )

                        val dyn = superComplexState.dynamicsHistory.takeLast(48)
                        if (dyn.size >= 2) {
                            val path = Path()
                            dyn.forEachIndexed { idx, pt ->
                                val px = scopeLeft + (idx / (dyn.size - 1).toFloat()) * scopeW
                                val norm = ((pt.pressureSlopePerMs + 40f) / 80f).coerceIn(0f, 1f)
                                val py = scopeTop + scopeH - norm * scopeH
                                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            drawPath(path, color = secondary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                        }

                        val emfPts = emfSnapshot.historyMagnitudeUt.takeLast(48)
                        if (emfPts.size >= 2) {
                            val minE = emfPts.minOrNull() ?: 0f
                            val maxE = (emfPts.maxOrNull() ?: 1f).coerceAtLeast(minE + 2f)
                            val ePath = Path()
                            emfPts.forEachIndexed { idx, v ->
                                val px = scopeLeft + (idx / (emfPts.size - 1).toFloat()) * scopeW
                                val norm = ((v - minE) / (maxE - minE)).coerceIn(0f, 1f)
                                val py = scopeTop + scopeH - norm * scopeH
                                if (idx == 0) ePath.moveTo(px, py) else ePath.lineTo(px, py)
                            }
                            drawPath(ePath, color = VioletTilt, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                        }

                        // Live Stylus Coordinate & Elliptical Footprint Indicator
                        if (currentSample.isHovering || currentSample.isContact) {
                            val cx = currentSample.x.coerceIn(0f, w)
                            val cy = currentSample.y.coerceIn(0f, h)
                            drawCircle(
                                color = if (currentSample.isHovering) primary else secondary,
                                radius = (10f + currentSample.pressure * 12f).dp.toPx(),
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
                        StatusBadge("PHASE + dP/dt PROBE", engAccent)
                        StatusBadge(
                            if (emfSnapshot.emrCoilLocked) "COIL LOCK" else "SCANNING",
                            if (emfSnapshot.emrCoilLocked) secondary else tertiary
                        )
                    }

                    Text(
                        text = if (currentSample.actionLabel == "IDLE") {
                            "Touch or hover here to stream Wacom EMR phase, ellipse & kernel packet vectors"
                        } else {
                            String.format(
                                Locale.US,
                                "X:%.2f Y:%.2f • Z:%.2fmm • Tilt:%.1f° • Azim:%.0f° • Ratio:%.2fx",
                                currentSample.x,
                                currentSample.y,
                                currentSample.hoverDistance,
                                currentSample.tiltDeg,
                                currentSample.orientationDeg,
                                footprintRatio
                            )
                        },
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = if (currentSample.actionLabel == "IDLE") MaterialTheme.colorScheme.onSurfaceVariant else secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )

                    RawStylusCaptureOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("wacom_eng_probe_pad"),
                        onMotionEvent = onMotionEvent
                    )
                }
            }
        }

        // 4. Deep Wacom & Touch Digitizer Geometry Card
        item {
            EngSectionCard(
                title = "Wacom & Touch Kernel Packet Engineering",
                badge = rawMotionPacket.actionLabel,
                accent = primary,
                liquidGlass = liquidGlassEnabled
            ) {
                EngKvRow("Device ID / Source Hex", "${rawMotionPacket.deviceId} • ${rawMotionPacket.sourceHex}")
                EngKvRow("Tool / Button Mask Hex", "${currentSample.toolKind.displayName} • ${rawMotionPacket.buttonStateHex}")
                EngKvRow(
                    "Raw Pressure / 12-Bit / mV",
                    String.format(Locale.US, "%.4f • %d/4096 • %d mV", rawMotionPacket.rawPressure, rawMotionPacket.pressure4096, dacMillivolts)
                )
                EngKvRow(
                    "Touch Ellipse (Maj × Min)",
                    String.format(Locale.US, "%.2f × %.2f px (%.1f px²)", rawMotionPacket.touchMajor, rawMotionPacket.touchMinor, touchArea)
                )
                EngKvRow(
                    "Tool / Nib Ellipse (Maj × Min)",
                    String.format(Locale.US, "%.2f × %.2f px (%.1f px²)", rawMotionPacket.toolMajor, rawMotionPacket.toolMinor, toolArea)
                )
                EngKvRow(
                    "Sub-Frame Batch / Ratio",
                    String.format(Locale.US, "hist=%d • %.2fx • total=%d", rawMotionPacket.historySize, superComplexState.batchCompressionRatio, latencyMetrics.totalHistoricalEvents)
                )
            }
        }

        // 5. Super Complex Physics, EMF Field & Frame Budget Card
        item {
            EngSectionCard(
                title = "Physics, EMF Coil & Timing Budget",
                badge = if (superComplexModeEnabled) "SUPER ACTIVE" else if (complexTestingEnabled) "COMPLEX" else "STANDARD",
                accent = engAccent,
                liquidGlass = liquidGlassEnabled,
                modifier = Modifier.testTag("wacom_eng_physics_card")
            ) {
                EngKvRow(
                    "Nib Velocity / Accel",
                    String.format(Locale.US, "%.3f px/ms (peak %.2f) • %.2f px/ms²", superComplexState.currentVelocityPxMs, superComplexState.peakVelocityPxMs, superComplexState.currentAccelPxMs2)
                )
                EngKvRow(
                    "dP/dt Force Slope",
                    String.format(Locale.US, "%.2f levels/ms • Init %d • Lift %d", superComplexState.currentDpDtPerMs, superComplexState.initialTouchActivation4096, superComplexState.lastLiftOffPressure4096)
                )
                EngKvRow(
                    "Latency Avg / P95 / P99",
                    String.format(Locale.US, "%.2f / %.2f / %.2f ms", latencyMetrics.avgLatencyMs, latencyMetrics.p95LatencyMs, latencyMetrics.p99LatencyMs)
                )
                EngKvRow(
                    "VSync Budget / Miss Rate",
                    String.format(Locale.US, "%.2f / %.2f ms • miss %.1f%%", latencyMetrics.lastFrameDeltaMs, latencyMetrics.frameBudgetMs, superComplexState.vsyncMissRatePct)
                )
                EngKvRow(
                    "EMF Field (X, Y, Z µT)",
                    String.format(Locale.US, "%.1f, %.1f, %.1f (|B|=%.1f µT)", emfSnapshot.magX, emfSnapshot.magY, emfSnapshot.magZ, emfSnapshot.magnitudeUt)
                )
                EngKvRow(
                    "EMF ΔµT / RMS σ / SNR",
                    String.format(Locale.US, "Δ=%.2f µT (peak %.1f) • σ=%.2f • %.1f dB", emfSnapshot.deltaUt, emfSnapshot.peakDeltaUt, superComplexState.emfNoiseRmsUt, coilSnrDb)
                )
                EngKvRow(
                    "IMU Gyro (X, Y, Z rad/s)",
                    String.format(Locale.US, "%.3f, %.3f, %.3f • %s", imuSnapshot.gyroX, imuSnapshot.gyroY, imuSnapshot.gyroZ, if (imuSnapshot.sensorsAvailable) "ONLINE" else "NO IMU")
                )
                EngKvRow(
                    "Unique 4096 Levels Hit",
                    "${pressureStats.uniqueDiscreteLevels} / ${deviceProfile.expectedPressureLevels} (min=${String.format(Locale.US, "%.3f", pressureStats.minNonZeroPressure)})"
                )
            }
        }

        // 5B. Complex Stuff: ADC Linearity & 16-Band Harmonic FFT Spectrum Analyzer
        item {
            DigitizerLinearityAndFftCard(
                currentSample = currentSample,
                pressureStats = pressureStats,
                waveformBuffer = waveformBuffer,
                superComplexState = superComplexState,
                emfSnapshot = emfSnapshot,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5C. Complex Stuff: SPI / I2C / EMR 32-Bit Kernel Register Bank & Pipeline Waterfall
        item {
            KernelRegisterAndPipelineCard(
                currentSample = currentSample,
                latencyMetrics = latencyMetrics,
                rawMotionPacket = rawMotionPacket,
                emfSnapshot = emfSnapshot,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5D. Complex Stuff: Live 10x6 Mutual-Capacitance & EMR Coil Node Matrix Heatmap
        item {
            CapacitiveEmrMatrixHeatmapCard(
                currentSample = currentSample,
                rawMotionPacket = rawMotionPacket,
                emfSnapshot = emfSnapshot,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5E. Hyper-Complex ASIC #1: 531kHz RLC Tank Smith Chart & Phase-Space Lissajous Attractor
        item {
            WacomAsicSmithAndLissajousCard(
                currentSample = currentSample,
                emfSnapshot = emfSnapshot,
                imuSnapshot = imuSnapshot,
                superComplexState = superComplexState,
                stressMode = stressMode,
                onSelectStressMode = { stressMode = it },
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5F. Hyper-Complex ASIC #2: 6x6 Extended Kalman Filter Covariance Matrix & Jacobian
        item {
            KalmanCovarianceAndDifferentialCard(
                currentSample = currentSample,
                rawMotionPacket = rawMotionPacket,
                superComplexState = superComplexState,
                emfSnapshot = emfSnapshot,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5G. Hyper-Complex ASIC #3: Live SPI/HID Bus Hex Sniffer & 16-Bit IRQ Flag Strip
        item {
            KernelSpiHexStreamAndBitfieldCard(
                currentSample = currentSample,
                rawMotionPacket = rawMotionPacket,
                latencyMetrics = latencyMetrics,
                emfSnapshot = emfSnapshot,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5H. Hyper-Complex ASIC #4: Shannon Entropy H(X), Log-Log Allan Deviation & Polar Tensor
        item {
            ShannonEntropyAndAllanVarianceCard(
                currentSample = currentSample,
                pressureStats = pressureStats,
                superComplexState = superComplexState,
                rawMotionPacket = rawMotionPacket,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5I. Ultra-Complex ASIC #5: Euler-Rodrigues SO(3) Quaternion & EMR Laplacian
        item {
            EmrLaplacianAndQuaternionCard(
                currentSample = currentSample,
                imuSnapshot = imuSnapshot,
                emfSnapshot = emfSnapshot,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5J. Ultra-Complex ASIC #6: 531.25kHz PLL Phase-Noise L(f) & 10um Bilinear Kernel
        item {
            PllPhaseNoiseAndSubpixelDitherCard(
                currentSample = currentSample,
                latencyMetrics = latencyMetrics,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5K. Interactive EMR Tank Resonance Sweep & Sonar Ping
        item {
            WacomResonanceSonarAndSweepCard(
                currentSample = currentSample,
                emfSnapshot = emfSnapshot,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5L. Live S Pen Ferrite Core, Spring & Display Stack Cutaway Cross-Section
        item {
            WacomNibMechanicsCrossSectionCard(
                currentSample = currentSample,
                deviceResponseState = deviceResponseState,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 5M. Real-Time Wacom Hardware FSM State-Machine & Chronometer
        item {
            WacomGestureFsmAndAnomalyLogCard(
                currentSample = currentSample,
                deviceResponseState = deviceResponseState,
                latencyMetrics = latencyMetrics,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 6. Kernel Digitizer MotionRange Axis Descriptors
        item {
            EngSectionCard(
                title = "Digitizer InputDevice.MotionRange Axes",
                badge = "${axisCapabilities.size} AXES",
                accent = VioletTilt,
                liquidGlass = liquidGlassEnabled
            ) {
                if (axisCapabilities.isEmpty()) {
                    Text(
                        text = "No dedicated Android InputDevice.SOURCE_STYLUS axis descriptor reported by kernel yet; touch telemetry runs via MotionEvent fallback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    axisCapabilities.forEach { axis ->
                        EngKvRow(
                            "${axis.axisName} (${axis.deviceName})",
                            String.format(Locale.US, "[%.2f..%.2f] res=%.4f fuzz=%.3f", axis.min, axis.max, axis.resolution, axis.fuzz)
                        )
                    }
                }
            }
        }

        // 7. Full Silicon Hardware Sensor Bus Matrix
        item {
            EngSectionCard(
                title = "Hardware Sensor Silicon Bus Matrix",
                badge = "${superComplexState.sensorMatrix.size} CHIPS",
                accent = secondary,
                liquidGlass = liquidGlassEnabled
            ) {
                if (superComplexState.sensorMatrix.isEmpty()) {
                    Text(
                        text = "Tap Probe Silicon above to enumerate magnetometer, IMU & barometer hardware chips.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(superComplexState.sensorMatrix.take(18)) { sensor ->
            Surface(
                shape = RoundedCornerShape(if (liquidGlassEnabled) 14.dp else 8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.85f else 1f),
                border = BorderStroke(1.dp, outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${sensor.typeLabel} • ${sensor.name}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${sensor.vendor} • res=${sensor.resolution} • max=${sensor.maxRange}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusBadge(
                        text = String.format(Locale.US, "%dµs • %.1fmA", sensor.minDelayUs, sensor.powerMa),
                        color = primary
                    )
                }
            }
        }

        // 8. Bottom Wacom Silicon Die Thermal Floorplan & Power Rails
        item {
            WacomDieThermalFloorplanCard(
                currentSample = currentSample,
                deviceResponseState = deviceResponseState,
                latencyMetrics = latencyMetrics,
                emfSnapshot = emfSnapshot,
                stressMode = stressMode,
                ipadStylusModeEnabled = ipadStylusModeEnabled,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 9. Bottom Wacom Interactive ASIC Built-In Self-Test (BIST)
        item {
            WacomFirmwareSelfTestBenchCard(
                currentSample = currentSample,
                deviceResponseState = deviceResponseState,
                emfSnapshot = emfSnapshot,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 10. Bottom Wacom Differential EMR Eye-Diagram & BER Analyzer
        item {
            WacomRawWaveletEyeDiagramCard(
                rawMotionPacket = rawMotionPacket,
                superComplexState = superComplexState,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }

        // 11. Bottom Wacom OLED/Touch Crosstalk & Harmonic Notch Analyzer
        item {
            WacomCrosstalkAndHarmonicCard(
                currentSample = currentSample,
                emfSnapshot = emfSnapshot,
                superComplexState = superComplexState,
                rejectedFingerCount = rejectedFingerCount,
                stressMode = stressMode,
                liquidGlassEnabled = liquidGlassEnabled
            )
        }
    }
}

@Composable
private fun EngToggleChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(if (active) 1.4.dp else 1.dp, if (active) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (active) Icons.Filled.Bolt else Icons.Filled.Science,
                contentDescription = null,
                tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EngSectionCard(
    title: String,
    badge: String,
    accent: Color,
    liquidGlass: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(if (liquidGlass) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlass) 0.88f else 1f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.62f)),
        modifier = modifier.fillMaxWidth()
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
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = badge, color = accent)
            }
            HorizontalDivider(color = accent.copy(alpha = 0.25f))
            content()
        }
    }
}

@Composable
private fun EngKvRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MonoMetricStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
