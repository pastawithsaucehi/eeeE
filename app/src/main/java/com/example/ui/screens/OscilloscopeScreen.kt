package com.example.ui.screens

import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.GyroSamplePoint
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.SensorsSubMode
import com.example.data.model.StylusAxisCapability
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SuperComplexTelemetryState
import com.example.data.model.UiLayoutStyle
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.model.CalibrationTelemetryState
import com.example.ui.components.AxisCapabilitiesCard
import com.example.ui.components.BatchedSubFrameBurstCard
import com.example.ui.components.CalibrationAuditCard
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ComplexEngineerFooterStrip
import com.example.ui.components.EmfWaveformCanvas
import com.example.ui.components.GyroMultiAxisOscilloscope
import com.example.ui.components.HardwareSensorMatrixCard
import com.example.ui.components.HaymanDualInputCard
import com.example.ui.components.MetricReadoutCard
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.MultiChannelOscilloscope
import com.example.ui.components.Pressure4096Oscilloscope
import com.example.ui.components.PressureHistogramChart
import com.example.ui.components.RawMotionPacketCard
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.RealTimeTelemetryVisualizationCard
import com.example.ui.components.SamplingDtHistogramCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StylusDynamicsOscilloscopeCard
import com.example.ui.components.SuperComplexCanvasTelemetryStrip
import com.example.ui.components.SuperComplexCommandBanner
import com.example.ui.components.TiltAzimuthCompass
import com.example.ui.components.modePanelAccentColor
import com.example.ui.components.modePanelShape
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import com.example.ui.viewmodel.HoverPoint
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OscilloscopeScreen(
    currentSample: StylusTelemetrySample,
    waveformBuffer: List<StylusTelemetrySample>,
    hoverTrail: List<HoverPoint> = emptyList(),
    latencyMetrics: LatencyMetrics = LatencyMetrics(),
    pressureStats: PressureAnalysisStats,
    deviceProfile: NoteDeviceProfile,
    oscilloscopePaused: Boolean,
    sensorsSubMode: SensorsSubMode,
    complexTestingEnabled: Boolean,
    superComplexModeEnabled: Boolean,
    haymanModeEnabled: Boolean,
    calibrationModeEnabled: Boolean,
    uiLayoutStyle: UiLayoutStyle,
    emfSnapshot: EmfTelemetrySnapshot,
    gyroHistory: List<GyroSamplePoint>,
    imuSnapshot: ImuMotionSnapshot,
    rawMotionPacket: RawMotionPacket,
    axisCapabilities: List<StylusAxisCapability>,
    superComplexState: SuperComplexTelemetryState,
    haymanState: HaymanTelemetryState,
    calibrationState: CalibrationTelemetryState,
    onMotionEvent: (MotionEvent) -> Unit,
    onTogglePaused: () -> Unit,
    onResetStats: () -> Unit,
    onSelectSensorsSubMode: (SensorsSubMode) -> Unit,
    onToggleSuperComplexMode: (Boolean) -> Unit,
    onToggleHaymanMode: (Boolean) -> Unit,
    onCalibrateEmf: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPressure by remember { mutableStateOf(true) }
    var showLatency by remember { mutableStateOf(true) }
    var showTilt by remember { mutableStateOf(true) }
    var showHoverDist by remember { mutableStateOf(false) }

    val compactHud = uiLayoutStyle == UiLayoutStyle.COMPACT_HUD
    val engineerSplit = uiLayoutStyle == UiLayoutStyle.ENGINEER_SPLIT
    val isAdvancedMode = complexTestingEnabled || superComplexModeEnabled || haymanModeEnabled || calibrationModeEnabled
    val panelShape = modePanelShape(complexTestingEnabled, superComplexModeEnabled, haymanModeEnabled, calibrationModeEnabled)
    val panelAccent = modePanelAccentColor(
        complexTestingEnabled = complexTestingEnabled,
        superComplexModeEnabled = superComplexModeEnabled,
        haymanModeEnabled = haymanModeEnabled,
        primary = MaterialTheme.colorScheme.primary,
        secondary = MaterialTheme.colorScheme.secondary,
        tertiary = MaterialTheme.colorScheme.tertiary,
        error = MaterialTheme.colorScheme.error,
        outline = MaterialTheme.colorScheme.outline,
        calibrationModeEnabled = calibrationModeEnabled
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (compactHud || isAdvancedMode) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactHud || isAdvancedMode) 8.dp else 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Real-Time Sensor Oscilloscope",
                    style = if (isAdvancedMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall
                )
                if (!compactHud && !isAdvancedMode) {
                    Text(
                        text = if (sensorsSubMode == SensorsSubMode.COMPLEX_DIAGNOSTICS) {
                            "Complex testing: 3-axis EMF & EMR coil search, Air Actions Gyroscope IMU & raw packet dump."
                        } else {
                            "Live pressure curve, tilt, latency & 4,096-level quantization analysis."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (haymanModeEnabled) {
                StatusBadge(
                    text = if (haymanState.legacyAndroid8To11Mode) "HAYMAN 8–11" else "HAYMAN",
                    color = MaterialTheme.colorScheme.error
                )
            } else if (superComplexModeEnabled) {
                StatusBadge(text = "SUPER LAB", color = MaterialTheme.colorScheme.tertiary)
            } else if (calibrationModeEnabled) {
                StatusBadge(text = "CAL PRO", color = VioletTilt)
            } else if (complexTestingEnabled) {
                StatusBadge(text = "COMPLEX LAB", color = MaterialTheme.colorScheme.secondary)
            }
        }

        // Sub-mode switcher: 0–4096 & Charts | Complex Lab
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SensorsSubMode.entries.forEach { mode ->
                FilterChip(
                    selected = sensorsSubMode == mode,
                    onClick = { onSelectSensorsSubMode(mode) },
                    shape = if (isAdvancedMode) RoundedCornerShape(4.dp) else RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sensors_submode_${mode.name.lowercase()}"),
                    label = {
                        Text(
                            text = mode.label,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        if (sensorsSubMode == SensorsSubMode.PRESSURE_4096) {
            if (superComplexModeEnabled) {
                SuperComplexCommandBanner(
                    state = superComplexState,
                    emfSnapshot = emfSnapshot,
                    imuSnapshot = imuSnapshot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sensors_super_banner")
                )
                SuperComplexCanvasTelemetryStrip(
                    state = superComplexState,
                    emfSnapshot = emfSnapshot,
                    rawPacket = rawMotionPacket,
                    modifier = Modifier.testTag("sensors_super_strip")
                )
            } else if (complexTestingEnabled || haymanModeEnabled || engineerSplit) {
                ComplexEngineerFooterStrip(
                    emfSnapshot = emfSnapshot,
                    imuSnapshot = imuSnapshot,
                    rawPacket = rawMotionPacket,
                    modifier = Modifier.testTag("sensors_complex_strip")
                )
            }
            if (haymanModeEnabled) {
                HaymanDualInputCard(
                    haymanState = haymanState,
                    emfSnapshot = emfSnapshot,
                    rawPacket = rawMotionPacket,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sensors_hayman_card")
                )
            }
            if (calibrationModeEnabled) {
                CalibrationAuditCard(
                    calibrationState = calibrationState,
                    buckets = pressureStats.histogramBuckets,
                    modifier = Modifier.testTag("calibration_audit_card")
                )
            }
        }

        if (sensorsSubMode == SensorsSubMode.COMPLEX_DIAGNOSTICS) {
            if (!complexTestingEnabled && !haymanModeEnabled && !calibrationModeEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Complex Testing is Off", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Turn on Complex testing, Super Complex Mode, or Hayman Mode in Settings to inspect live 3-axis EMF & EMR coil search, Gyroscope from Air Actions, raw MotionEvent packets, and digitizer axis ranges.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enable_complex_from_sensors_button")
                        ) {
                            Text("Open Settings")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            superComplexModeEnabled && haymanModeEnabled -> "Hayman × Super Lab"
                            superComplexModeEnabled -> "Super Complex Lab"
                            haymanModeEnabled -> "Hayman Overclock Lab"
                            else -> "Complex Instrumentation"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (haymanModeEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = superComplexModeEnabled,
                        onClick = { onToggleSuperComplexMode(!superComplexModeEnabled) },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.testTag("super_complex_inline_chip"),
                        label = {
                            Text(if (superComplexModeEnabled) "Super: ON" else "+ Super")
                        }
                    )
                    FilterChip(
                        selected = haymanModeEnabled,
                        onClick = { onToggleHaymanMode(!haymanModeEnabled) },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.testTag("hayman_inline_chip"),
                        label = {
                            Text(if (haymanModeEnabled) "Hayman: ON" else "+ Hayman")
                        }
                    )
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("EMF |B|", String.format(Locale.US, "%.1fµT", emfSnapshot.magnitudeUt), MaterialTheme.colorScheme.primary),
                        CockpitCellData("GYRO Z", String.format(Locale.US, "%+.2f", imuSnapshot.gyroZ), VioletTilt),
                        CockpitCellData("PKT Δt", String.format(Locale.US, "%.1fms", rawMotionPacket.dtMs), MaterialTheme.colorScheme.secondary),
                        CockpitCellData("AXES", "${axisCapabilities.size}", panelAccent)
                    ),
                    accentColor = panelAccent,
                    shape = RoundedCornerShape(3.dp)
                )

                if (superComplexModeEnabled) {
                    SuperComplexCommandBanner(
                        state = superComplexState,
                        emfSnapshot = emfSnapshot,
                        imuSnapshot = imuSnapshot,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_complex_command_banner")
                    )
                }

                if (calibrationModeEnabled) {
                    CalibrationAuditCard(
                        calibrationState = calibrationState,
                        buckets = pressureStats.histogramBuckets,
                        modifier = Modifier.testTag("calibration_audit_card")
                    )
                }

                if (haymanModeEnabled) {
                    HaymanDualInputCard(
                        haymanState = haymanState,
                        emfSnapshot = emfSnapshot,
                        rawPacket = rawMotionPacket,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hayman_dual_input_card")
                    )
                }

                // Direct EMR / Packet Probe Pad inside Complex Lab
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    shape = panelShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (superComplexModeEnabled || haymanModeEnabled) 1.5.dp else 1.2.dp,
                        color = panelAccent.copy(alpha = 0.78f)
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "EMR Coil & Raw Packet Probe Pad",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (haymanModeEnabled) {
                                    "Touch with Finger + S Pen simultaneously to test dual-input FASTEST telemetry"
                                } else {
                                    "Hover or drag S Pen here to lock EMR coil and stream MotionEvent packets"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RawStylusCaptureOverlay(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("complex_sweep_pad"),
                            onMotionEvent = onMotionEvent
                        )
                    }
                }

                if (superComplexModeEnabled) {
                    StylusDynamicsOscilloscopeCard(
                        state = superComplexState,
                        emfSnapshot = emfSnapshot,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_dynamics_card")
                    )

                    SamplingDtHistogramCard(
                        state = superComplexState,
                        displayRefreshHz = deviceProfile.measuredRefreshHz,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_dt_histogram_card")
                    )

                    BatchedSubFrameBurstCard(
                        points = superComplexState.latestBatchPoints,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_batch_burst_card")
                    )

                    HardwareSensorMatrixCard(
                        sensors = superComplexState.sensorMatrix,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_sensor_matrix_card")
                    )
                }

                EmfWaveformCanvas(
                    snapshot = emfSnapshot,
                    onCalibrateBaseline = onCalibrateEmf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emf_waveform_card")
                )

                GyroMultiAxisOscilloscope(
                    gyroHistory = gyroHistory,
                    imu = imuSnapshot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gyro_oscilloscope_card")
                )

                RawMotionPacketCard(
                    packet = rawMotionPacket,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("raw_packet_card")
                )

                AxisCapabilitiesCard(
                    axes = axisCapabilities,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("axis_capabilities_card")
                )
            }
            return@Column
        }

        // Dedicated 0-4096 Continuous Pressure Graph Line Canvas (+ Side Telemetry Tower in Advanced Modes)
        if (isAdvancedMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactHud) 168.dp else 182.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Pressure4096Oscilloscope(
                    samples = waveformBuffer,
                    currentLevel4096 = currentSample.pressureLevel4096,
                    peakLevel4096 = (pressureStats.maxPressure.coerceIn(0f, 1f) * 4096f).roundToInt(),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("pressure_4096_oscilloscope"),
                    onMotionEvent = onMotionEvent
                )

                Surface(
                    modifier = Modifier
                        .width(96.dp)
                        .fillMaxHeight(),
                    shape = panelShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, panelAccent.copy(alpha = 0.72f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        SensorTowerCell("FORCE", "${currentSample.pressureLevel4096}", MaterialTheme.colorScheme.secondary)
                        SensorTowerCell("EMF |B|", String.format(Locale.US, "%.1fµT", emfSnapshot.magnitudeUt), MaterialTheme.colorScheme.primary)
                        SensorTowerCell("dP/dt", String.format(Locale.US, "%+.0f", superComplexState.currentDpDtPerMs), MaterialTheme.colorScheme.tertiary)
                        SensorTowerCell(
                            if (haymanModeEnabled) "PTRS" else "VEL",
                            if (haymanModeEnabled) "${haymanState.activePointers.size} live"
                            else String.format(Locale.US, "%.2f", superComplexState.currentVelocityPxMs),
                            panelAccent
                        )
                    }
                }
            }
        } else {
            Pressure4096Oscilloscope(
                samples = waveformBuffer,
                currentLevel4096 = currentSample.pressureLevel4096,
                peakLevel4096 = (pressureStats.maxPressure.coerceIn(0f, 1f) * 4096f).roundToInt(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactHud) 176.dp else 196.dp)
                    .testTag("pressure_4096_oscilloscope"),
                onMotionEvent = onMotionEvent
            )
        }

        // Direct Sensor Test Strip right beneath oscilloscope for one-hand sweeping
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isAdvancedMode) 76.dp else 92.dp),
            shape = panelShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(
                width = if (isAdvancedMode) 1.5.dp else 1.dp,
                color = if (isAdvancedMode) panelAccent.copy(alpha = 0.75f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Pressure & Tilt Sweep Strip",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isAdvancedMode) "Touch Finger or S Pen to stream 4096 force, dP/dt & EMF coils"
                        else "Vary nib force from feather-light to max while tilting S Pen",
                        style = if (isAdvancedMode) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("oscilloscope_sweep_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("osc_realtime_telemetry_card")
        ) {
            RealTimeTelemetryVisualizationCard(
                currentSample = currentSample,
                waveformBuffer = waveformBuffer,
                hoverTrail = hoverTrail,
                latencyMetrics = latencyMetrics,
                title = "Real-Time Pressure, Hover XY & Latency Stream",
                compactMode = true
            )
        }

        if (superComplexModeEnabled) {
            StylusDynamicsOscilloscopeCard(
                state = superComplexState,
                emfSnapshot = emfSnapshot,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sensors_pressure_dynamics_card")
            )
            SamplingDtHistogramCard(
                state = superComplexState,
                displayRefreshHz = deviceProfile.measuredRefreshHz,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sensors_pressure_dt_histogram")
            )
        } else if (complexTestingEnabled || haymanModeEnabled) {
            EmfWaveformCanvas(
                snapshot = emfSnapshot,
                onCalibrateBaseline = onCalibrateEmf,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sensors_pressure_emf_card")
            )
        }

        // Tilt & Azimuth Compass Dial
        TiltAzimuthCompass(
            tiltDeg = currentSample.tiltDeg,
            orientationDeg = currentSample.orientationDeg,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tilt_azimuth_compass")
        )

        // Channel Toggle Chips for Multi-Channel Overlay
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = showPressure,
                onClick = { showPressure = !showPressure },
                modifier = Modifier.testTag("channel_pressure_chip"),
                label = { Text("Pressure") }
            )
            FilterChip(
                selected = showLatency,
                onClick = { showLatency = !showLatency },
                modifier = Modifier.testTag("channel_latency_chip"),
                label = { Text("Latency") }
            )
            FilterChip(
                selected = showTilt,
                onClick = { showTilt = !showTilt },
                modifier = Modifier.testTag("channel_tilt_chip"),
                label = { Text("Tilt") }
            )
            FilterChip(
                selected = showHoverDist,
                onClick = { showHoverDist = !showHoverDist },
                modifier = Modifier.testTag("channel_hover_chip"),
                label = { Text("Hover Dist") }
            )
        }

        // Multi-Channel Overlay Oscilloscope Canvas
        MultiChannelOscilloscope(
            samples = waveformBuffer,
            showPressure = showPressure,
            showLatency = showLatency,
            showTilt = showTilt,
            showHoverDist = showHoverDist,
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .testTag("oscilloscope_canvas")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onTogglePaused,
                modifier = Modifier
                    .weight(1f)
                    .testTag("oscilloscope_pause_button")
            ) {
                Icon(
                    imageVector = if (oscilloscopePaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = "Pause or resume oscilloscope",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (oscilloscopePaused) "Resume Trace" else "Freeze Trace")
            }

            OutlinedButton(
                onClick = onResetStats,
                modifier = Modifier
                    .weight(1f)
                    .testTag("oscilloscope_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Reset sensor analysis",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Reset Data")
            }
        }

        // Live Sensor Readouts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricReadoutCard(
                label = "PRESSURE",
                value = String.format(Locale.US, "%.4f", currentSample.pressure),
                unit = "raw",
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            MetricReadoutCard(
                label = "TILT / AZIMUTH",
                value = String.format(Locale.US, "%.1f°", currentSample.tiltDeg),
                unit = String.format(Locale.US, "%.0f°", currentSample.orientationDeg),
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        // 4096-Level Pressure Histogram
        PressureHistogramChart(
            buckets = pressureStats.histogramBuckets,
            uniqueLevels = pressureStats.uniqueDiscreteLevels,
            maxPressure = pressureStats.maxPressure,
            modifier = Modifier.fillMaxWidth()
        )

        // Pressure Zone Calibration Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Nib Sensitivity Calibration", style = MaterialTheme.typography.titleSmall)
                    StatusBadge(
                        text = if (pressureStats.saturationReached) "100% SATURATION OK" else "SWEEP TO MAX",
                        color = if (pressureStats.saturationReached) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                    )
                }
                StatKeyValueRow(
                    "Activation Threshold (Min > 0)",
                    String.format(Locale.US, "%.4f", pressureStats.activationThreshold)
                )
                StatKeyValueRow(
                    "Average Contact Pressure",
                    String.format(Locale.US, "%.4f", pressureStats.avgPressure)
                )
                StatKeyValueRow(
                    "Zone Hits (Light / Med / Heavy)",
                    "${pressureStats.lightZoneHits} / ${pressureStats.mediumZoneHits} / ${pressureStats.heavyZoneHits}"
                )
                StatKeyValueRow(
                    "Velocity (Current)",
                    String.format(Locale.US, "%.2f px/ms", currentSample.velocityPxMs)
                )
            }
        }

        // Galaxy Note 8 - Note 20 Compatibility & Axis Profile
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Digitizer & Note 8–20 Parity", style = MaterialTheme.typography.titleSmall)
                    StatusBadge(
                        text = deviceProfile.matchedGeneration,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                StatKeyValueRow("Model / Board", "${deviceProfile.manufacturer} ${deviceProfile.modelName}")
                StatKeyValueRow("OS / API", "Android ${deviceProfile.androidVersion} (API ${deviceProfile.apiLevel})")
                StatKeyValueRow("Stylus InputDevices", "${deviceProfile.stylusDeviceCount} (${deviceProfile.stylusDeviceName.take(24)})")
                StatKeyValueRow("Display Refresh Rate", String.format(Locale.US, "%.1f Hz (Target %d Hz)", deviceProfile.measuredRefreshHz, deviceProfile.expectedRefreshHz))
                StatKeyValueRow("Pressure Axis / Res", if (deviceProfile.hasPressureAxis) "Supported (${deviceProfile.pressureResolution})" else "Simulated / Touch")
                StatKeyValueRow("Tilt / Orient / Hover Axes", "${yesNo(deviceProfile.hasTiltAxis)} / ${yesNo(deviceProfile.hasOrientationAxis)} / ${yesNo(deviceProfile.hasHoverDistanceAxis)}")
                StatKeyValueRow("BLE S Pen / Air Actions", "${yesNo(deviceProfile.supportsBleSPen)} / ${yesNo(deviceProfile.supportsAirActions)}")

                Text(
                    text = deviceProfile.compatibilityNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SensorTowerCell(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
            color = color,
            maxLines = 1
        )
    }
}

private fun yesNo(flag: Boolean): String = if (flag) "YES" else "NO"
