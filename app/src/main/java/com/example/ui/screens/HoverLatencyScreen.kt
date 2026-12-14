package com.example.ui.screens

import android.view.MotionEvent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.SuperComplexTelemetryState
import com.example.data.model.UiLayoutStyle
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ComplexEngineerFooterStrip
import com.example.ui.components.LatencyWaveformCanvasCard
import com.example.ui.components.MetricReadoutCard
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.RealTimeTelemetryVisualizationCard
import com.example.ui.components.SamplingDtHistogramCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SuperComplexCommandBanner
import com.example.ui.components.modePanelAccentColor
import com.example.ui.components.modePanelShape
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.viewmodel.HoverPoint
import java.util.Locale
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun HoverLatencyScreen(
    currentSample: StylusTelemetrySample,
    waveformBuffer: List<StylusTelemetrySample>,
    hoverTrail: List<HoverPoint> = emptyList(),
    latencyMetrics: LatencyMetrics,
    isRecording: Boolean,
    recordedSampleCount: Int,
    uiLayoutStyle: UiLayoutStyle,
    complexTestingEnabled: Boolean,
    superComplexModeEnabled: Boolean,
    haymanModeEnabled: Boolean,
    calibrationModeEnabled: Boolean,
    emfSnapshot: EmfTelemetrySnapshot,
    imuSnapshot: ImuMotionSnapshot,
    rawMotionPacket: RawMotionPacket,
    superComplexState: SuperComplexTelemetryState,
    haymanState: HaymanTelemetryState,
    onMotionEvent: (MotionEvent) -> Unit,
    onResetMetrics: () -> Unit,
    onToggleRecording: () -> Unit,
    onOpenTouchToVisual: () -> Unit = {},
    onOpenHoverTiltLab: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var padWidth by remember { mutableFloatStateOf(0f) }
    var padHeight by remember { mutableFloatStateOf(0f) }
    var targetRelX by remember { mutableFloatStateOf(0.5f) }
    var targetRelY by remember { mutableFloatStateOf(0.5f) }
    var targetHits by remember { mutableIntStateOf(0) }
    var lastTapAccuracyPx by remember { mutableStateOf<Float?>(null) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outline

    val compactHud = uiLayoutStyle == UiLayoutStyle.COMPACT_HUD
    val engineerSplit = uiLayoutStyle == UiLayoutStyle.ENGINEER_SPLIT
    val isAdvancedMode = complexTestingEnabled || superComplexModeEnabled || haymanModeEnabled || calibrationModeEnabled
    val panelShape = modePanelShape(complexTestingEnabled, superComplexModeEnabled, haymanModeEnabled, calibrationModeEnabled)
    val panelAccent = modePanelAccentColor(
        complexTestingEnabled = complexTestingEnabled,
        superComplexModeEnabled = superComplexModeEnabled,
        haymanModeEnabled = haymanModeEnabled,
        primary = primaryColor,
        secondary = secondaryColor,
        tertiary = tertiaryColor,
        error = errorColor,
        outline = outlineColor,
        calibrationModeEnabled = calibrationModeEnabled
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (compactHud || isAdvancedMode) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactHud || isAdvancedMode) 8.dp else 12.dp)
    ) {
        // Header + Mode Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hover & Touch Delay Lab",
                    style = if (isAdvancedMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall
                )
                if (!compactHud && !isAdvancedMode) {
                    Text(
                        text = "Hover above the pad, then tap the target ring to measure transition delay & input latency.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (haymanModeEnabled) {
                StatusBadge(
                    text = if (haymanState.legacyAndroid8To11Mode) "HAYMAN 8–11" else "HAYMAN",
                    color = errorColor
                )
            } else if (superComplexModeEnabled) {
                StatusBadge(text = "SUPER COCKPIT", color = tertiaryColor)
            } else if (calibrationModeEnabled) {
                StatusBadge(text = "CAL PRO", color = com.example.ui.theme.VioletTilt)
            } else if (complexTestingEnabled) {
                StatusBadge(text = "COMPLEX BENCH", color = secondaryColor)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenTouchToVisual,
                shape = if (isAdvancedMode) RoundedCornerShape(4.dp) else RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hover_open_t2v_button")
            ) {
                Icon(Icons.Filled.Speed, contentDescription = "Open touch-to-visual latency test", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Touch->Visual ms", maxLines = 1)
            }
            OutlinedButton(
                onClick = onOpenHoverTiltLab,
                shape = if (isAdvancedMode) RoundedCornerShape(4.dp) else RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, secondaryColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hover_open_tilt_lab_button")
            ) {
                Icon(Icons.Filled.Layers, contentDescription = "Open hover height and tilt test", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Hover Z & Tilt", maxLines = 1)
            }
        }

        if (superComplexModeEnabled) {
            SuperComplexCommandBanner(
                state = superComplexState,
                emfSnapshot = emfSnapshot,
                imuSnapshot = imuSnapshot,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hover_super_banner")
            )
        } else if (complexTestingEnabled || engineerSplit || haymanModeEnabled) {
            ComplexEngineerFooterStrip(
                emfSnapshot = emfSnapshot,
                imuSnapshot = imuSnapshot,
                rawPacket = rawMotionPacket,
                modifier = Modifier.testTag("hover_complex_banner")
            )
        }

        val radarPad: @Composable (Modifier) -> Unit = { padModifier ->
            Surface(
                modifier = padModifier,
                shape = panelShape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(
                    width = when {
                        haymanModeEnabled -> 2.dp
                        superComplexModeEnabled -> 1.8.dp
                        complexTestingEnabled -> 1.5.dp
                        currentSample.isHovering -> 1.5.dp
                        else -> 1.dp
                    },
                    color = when {
                        haymanModeEnabled -> errorColor
                        superComplexModeEnabled -> tertiaryColor
                        complexTestingEnabled && emfSnapshot.emrCoilLocked -> secondaryColor
                        complexTestingEnabled -> secondaryColor.copy(alpha = 0.78f)
                        currentSample.isHovering -> primaryColor
                        else -> outlineColor
                    }
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size ->
                            padWidth = size.width.toFloat()
                            padHeight = size.height.toFloat()
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val tx = w * targetRelX
                        val ty = h * targetRelY

                        drawLine(outlineColor.copy(alpha = 0.25f), Offset(0f, h / 2f), Offset(w, h / 2f), 1f)
                        drawLine(outlineColor.copy(alpha = 0.25f), Offset(w / 2f, 0f), Offset(w / 2f, h), 1f)

                        if (isAdvancedMode) {
                            listOf(42.dp.toPx(), 72.dp.toPx(), 106.dp.toPx()).forEach { r ->
                                drawCircle(
                                    color = panelAccent.copy(alpha = 0.22f),
                                    radius = r,
                                    center = Offset(tx, ty),
                                    style = Stroke(
                                        width = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                    )
                                )
                            }
                            val bLen = 14.dp.toPx()
                            drawLine(panelAccent, Offset(4f, 4f), Offset(4f + bLen, 4f), 2.dp.toPx())
                            drawLine(panelAccent, Offset(4f, 4f), Offset(4f, 4f + bLen), 2.dp.toPx())
                            drawLine(panelAccent, Offset(w - 4f, h - 4f), Offset(w - 4f - bLen, h - 4f), 2.dp.toPx())
                            drawLine(panelAccent, Offset(w - 4f, h - 4f), Offset(w - 4f, h - 4f - bLen), 2.dp.toPx())
                        }

                        drawCircle(
                            color = secondaryColor.copy(alpha = 0.22f),
                            radius = 30.dp.toPx(),
                            center = Offset(tx, ty)
                        )
                        drawCircle(
                            color = secondaryColor,
                            radius = 20.dp.toPx(),
                            center = Offset(tx, ty),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = secondaryColor,
                            radius = 4.dp.toPx(),
                            center = Offset(tx, ty)
                        )

                        if (currentSample.isHovering || currentSample.isContact) {
                            val px = currentSample.x
                            val py = currentSample.y
                            drawLine(
                                color = primaryColor.copy(alpha = 0.45f),
                                start = Offset(px, py),
                                end = Offset(tx, ty),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )
                            drawCircle(
                                color = primaryColor,
                                radius = 14.dp.toPx(),
                                center = Offset(px, py),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }

                        if (haymanModeEnabled && haymanState.activePointers.isNotEmpty()) {
                            haymanState.activePointers.forEach { ptr ->
                                val c = if (ptr.toolKind == StylusToolKind.FINGER) tertiaryColor else primaryColor
                                drawCircle(
                                    color = c,
                                    radius = 18.dp.toPx(),
                                    center = Offset(ptr.x, ptr.y),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StatusBadge(
                            text = if (currentSample.isHovering) "HOVER" else if (currentSample.isContact) "CONTACT" else "READY",
                            color = if (currentSample.isHovering) primaryColor else if (currentSample.isContact) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusBadge(text = "Hits:$targetHits", color = tertiaryColor)
                    }

                    lastTapAccuracyPx?.let { errPx ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = String.format(Locale.US, "Offset %.1f px", errPx),
                                style = MonoMetricStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    RawStylusCaptureOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("hover_latency_pad"),
                        onMotionEvent = { event ->
                            onMotionEvent(event)
                            if ((event.actionMasked == MotionEvent.ACTION_DOWN ||
                                    event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) &&
                                padWidth > 0f && padHeight > 0f
                            ) {
                                val idx = if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) event.actionIndex else 0
                                val tx = padWidth * targetRelX
                                val ty = padHeight * targetRelY
                                val dist = hypot((event.getX(idx) - tx).toDouble(), (event.getY(idx) - ty).toDouble()).toFloat()
                                lastTapAccuracyPx = dist
                                if (dist <= padWidth * 0.28f) {
                                    targetHits += 1
                                    targetRelX = 0.18f + Random.nextFloat() * 0.64f
                                    targetRelY = 0.22f + Random.nextFloat() * 0.56f
                                }
                            }
                        }
                    )
                }
            }
        }

        if (isAdvancedMode) {
            // SPLIT BENCH ABOVE THE FOLD: Left Radar Pad + Right Live Side Telemetry Stack
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                radarPad(
                    Modifier
                        .weight(1.35f)
                        .height(210.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactTelemetryTile(
                        label = "INPUT LAT",
                        value = String.format(Locale.US, "%.2f ms", latencyMetrics.lastInputLatencyMs),
                        accent = primaryColor,
                        shape = panelShape
                    )
                    CompactTelemetryTile(
                        label = "POLL RATE",
                        value = String.format(Locale.US, "%.0f Hz", latencyMetrics.currentSamplingHz),
                        accent = secondaryColor,
                        shape = panelShape
                    )
                    CompactTelemetryTile(
                        label = "HOVER->TOUCH",
                        value = String.format(Locale.US, "%.1f ms", latencyMetrics.lastHoverToTouchMs),
                        accent = tertiaryColor,
                        shape = panelShape
                    )
                    CompactTelemetryTile(
                        label = if (haymanModeEnabled) "ACTIVE PTRS" else "EMR / JITTER",
                        value = if (haymanModeEnabled) "${haymanState.activePointers.size} (${haymanState.maxConcurrentPointers} max)"
                        else String.format(Locale.US, "%s • %.1fµT", if (emfSnapshot.emrCoilLocked) "LOCK" else "IDLE", emfSnapshot.magnitudeUt),
                        accent = panelAccent,
                        shape = panelShape
                    )
                }
            }

            // Elevated live Latency & VSync Waveform right above the fold
            LatencyWaveformCanvasCard(
                samples = waveformBuffer,
                latencyMetrics = latencyMetrics,
                superComplexState = superComplexState,
                superComplexModeEnabled = superComplexModeEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hover_latency_waveform_card")
            )
        } else {
            radarPad(
                Modifier
                    .fillMaxWidth()
                    .height(if (compactHud) 320.dp else 260.dp)
            )
        }

        // Control buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    targetHits = 0
                    lastTapAccuracyPx = null
                    onResetMetrics()
                },
                shape = if (isAdvancedMode) RoundedCornerShape(4.dp) else RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("reset_latency_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset latency metrics", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Stats")
            }
            Button(
                onClick = onToggleRecording,
                shape = if (isAdvancedMode) RoundedCornerShape(4.dp) else RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("latency_record_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) errorColor else primaryColor
                )
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                    contentDescription = "Record latency session",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isRecording) "Stop ($recordedSampleCount)" else "Record Test")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hover_realtime_telemetry_card")
        ) {
            RealTimeTelemetryVisualizationCard(
                currentSample = currentSample,
                waveformBuffer = waveformBuffer,
                hoverTrail = hoverTrail,
                latencyMetrics = latencyMetrics,
                title = "Live S-Pen Pressure, Hover XY & Latency",
                compactMode = true
            )
        }

        if (!isAdvancedMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricReadoutCard(
                    label = "INPUT LATENCY",
                    value = String.format(Locale.US, "%.2f", latencyMetrics.lastInputLatencyMs),
                    unit = "ms",
                    accentColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )
                MetricReadoutCard(
                    label = "POLLING RATE",
                    value = String.format(Locale.US, "%.0f", latencyMetrics.currentSamplingHz),
                    unit = "Hz",
                    accentColor = secondaryColor,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricReadoutCard(
                    label = "HOVER->TOUCH",
                    value = String.format(Locale.US, "%.1f", latencyMetrics.lastHoverToTouchMs),
                    unit = "ms",
                    accentColor = tertiaryColor,
                    modifier = Modifier.weight(1f)
                )
                MetricReadoutCard(
                    label = "VSYNC FRAME",
                    value = String.format(Locale.US, "%.2f", latencyMetrics.lastFrameDeltaMs),
                    unit = "ms",
                    accentColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("VSYNC", String.format(Locale.US, "%.2fms", latencyMetrics.lastFrameDeltaMs), primaryColor),
                    CockpitCellData("PEAK HZ", String.format(Locale.US, "%.0fHz", latencyMetrics.peakSamplingHz), secondaryColor),
                    CockpitCellData("P95", String.format(Locale.US, "%.1fms", latencyMetrics.p95LatencyMs), tertiaryColor),
                    CockpitCellData("SAMPLES", "${latencyMetrics.totalSamples}", panelAccent)
                ),
                accentColor = panelAccent,
                shape = RoundedCornerShape(3.dp)
            )
        }

        if (superComplexModeEnabled) {
            SamplingDtHistogramCard(
                state = superComplexState,
                displayRefreshHz = latencyMetrics.displayRefreshHz,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hover_super_dt_histogram")
            )
        } else if (complexTestingEnabled || haymanModeEnabled) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hover_complex_telemetry_card"),
                shape = panelShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, panelAccent.copy(alpha = 0.72f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(panelAccent.copy(alpha = 0.06f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COMPLEX PACKET & EMR TIMING",
                            style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                            color = panelAccent
                        )
                        StatusBadge(
                            text = if (haymanModeEnabled) "HAYMAN P:${haymanState.activePointers.size}" else "COMPLEX",
                            color = panelAccent
                        )
                    }
                    StatKeyValueRow("Packet Δt / Jitter σ", String.format(Locale.US, "%.2f ms  •  σ=%.2f ms", rawMotionPacket.dtMs, rawMotionPacket.dtJitterStdDevMs))
                    StatKeyValueRow("EMF |B| / Δ Flux", String.format(Locale.US, "%.1f µT (Δ%.2f µT)", emfSnapshot.magnitudeUt, emfSnapshot.deltaUt))
                    StatKeyValueRow("Touch Major / Tool Major", String.format(Locale.US, "%.1f / %.1f px", rawMotionPacket.touchMajor, rawMotionPacket.toolMajor))
                    StatKeyValueRow("VSync Budget Misses", "${rawMotionPacket.vsyncMissCount}")
                }
            }
        }

        // Detailed Latency Percentile Breakdown
        Surface(
            shape = panelShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isAdvancedMode) 1.2.dp else 1.dp,
                color = if (isAdvancedMode) panelAccent.copy(alpha = 0.45f) else outlineColor.copy(alpha = 0.7f)
            )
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
                    Text("Latency Distribution & Hover Precision", style = MaterialTheme.typography.titleSmall)
                    StatusBadge(
                        text = String.format(Locale.US, "%.0fHz Display", latencyMetrics.displayRefreshHz),
                        color = secondaryColor
                    )
                }

                StatKeyValueRow("Min / Avg / Max Latency", String.format(Locale.US, "%.2f / %.2f / %.2f ms", latencyMetrics.minLatencyMs, latencyMetrics.avgLatencyMs, latencyMetrics.maxLatencyMs))
                StatKeyValueRow("P95 / P99 Tail Latency", String.format(Locale.US, "%.2f / %.2f ms", latencyMetrics.p95LatencyMs, latencyMetrics.p99LatencyMs))
                StatKeyValueRow("Peak Digitizer Polling", String.format(Locale.US, "%.1f Hz", latencyMetrics.peakSamplingHz))
                StatKeyValueRow("Avg Hover-to-Touch Delay", String.format(Locale.US, "%.2f ms", latencyMetrics.avgHoverToTouchMs))
                StatKeyValueRow("Hover Jitter (Avg Delta)", String.format(Locale.US, "%.2f px", latencyMetrics.hoverJitterPx))
                StatKeyValueRow("Hover Distance (AXIS_DISTANCE)", String.format(Locale.US, "%.3f", currentSample.hoverDistance))
                StatKeyValueRow("Display Frame Budget", String.format(Locale.US, "%.2f ms", latencyMetrics.frameBudgetMs))
                StatKeyValueRow("Captured Samples (Batched)", "${latencyMetrics.totalSamples} (${latencyMetrics.totalHistoricalEvents} hist)")
            }
        }
    }
}

@Composable
private fun CompactTelemetryTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    shape: androidx.compose.ui.graphics.Shape
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun StatKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoMetricStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
