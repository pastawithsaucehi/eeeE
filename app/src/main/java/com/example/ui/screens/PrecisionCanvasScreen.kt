package com.example.ui.screens

import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalibrationTelemetryState
import com.example.data.model.CanvasBrushFx
import com.example.data.model.CanvasCaliperStats
import com.example.data.model.CanvasHeatmapMode
import com.example.data.model.CanvasHeatmapState
import com.example.data.model.CanvasSubMode
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.JitterTestStats
import com.example.data.model.LatencyMetrics
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.PressureCurvePoint
import com.example.data.model.QuantumFftLabState
import com.example.data.model.RawMotionPacket
import com.example.data.model.StrokeSegment
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.SuperComplexTelemetryState
import com.example.data.model.UiLayoutStyle
import androidx.compose.foundation.layout.fillMaxHeight
import com.example.ui.components.CanvasHeatmapComplexHudOverlay
import com.example.ui.components.CanvasHeatmapOverlayBar
import com.example.ui.components.CanvasSideInstrumentRail
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ComplexEngineerFooterStrip
import com.example.ui.components.HaymanPointerMatrixBar
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.Pressure4096LiveCurveCard
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.components.SuperComplexCanvasTelemetryStrip
import com.example.ui.components.drawCanvasSpatialHeatmap
import com.example.ui.components.modePanelAccentColor
import com.example.ui.components.modePanelShape
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import com.example.ui.viewmodel.HoverPoint
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PrecisionCanvasScreen(
    currentSample: StylusTelemetrySample,
    latencyMetrics: LatencyMetrics,
    pressureStats: PressureAnalysisStats,
    pressureCurvePoints: List<PressureCurvePoint>,
    strokeSegments: List<StrokeSegment>,
    hoverTrail: List<HoverPoint>,
    canvasSubMode: CanvasSubMode,
    verifiedGridCells: Set<Int>,
    jitterStats: JitterTestStats,
    stylusOnlyMode: Boolean,
    rejectedFingerCount: Int,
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
    calibrationState: CalibrationTelemetryState,
    heatmapState: CanvasHeatmapState = CanvasHeatmapState(),
    onSelectHeatmapMode: (CanvasHeatmapMode) -> Unit = {},
    onRecordHeatmapSample: (MotionEvent, Float, Float) -> Unit = { _, _, _ -> },
    onMotionEvent: (MotionEvent) -> Unit,
    onSelectSubMode: (CanvasSubMode) -> Unit,
    onMarkGridCell: (Int) -> Unit,
    onRecordJitterSample: (Float, Float, Float, Float, Float, Float) -> Unit,
    onToggleStylusOnly: () -> Unit,
    onClearCanvas: () -> Unit,
    onToggleRecording: () -> Unit,
    onQuickSave: () -> Unit,
    basicModeEnabled: Boolean = false,
    spectralOverdriveEnabled: Boolean = false,
    quantumFftState: QuantumFftLabState = QuantumFftLabState(),
    canvasBrushFx: CanvasBrushFx = CanvasBrushFx.STANDARD,
    caliperStats: CanvasCaliperStats = CanvasCaliperStats(),
    onSelectBrushFx: (CanvasBrushFx) -> Unit = {},
    pressureCurveSynced: Boolean = false,
    onOpenCurveLab: () -> Unit = {},
    velocityPredictionEnabled: Boolean = false,
    highGainMagnetAlertEnabled: Boolean = false,
    neonGridEnabled: Boolean = false,
    onCanvasSizeChanged: (Float, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val diagonalGuideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val jitterTargetColor = MaterialTheme.colorScheme.tertiary
    val normalStrokeColor = MaterialTheme.colorScheme.secondary
    val buttonStrokeColor = MaterialTheme.colorScheme.primary
    val eraserStrokeColor = MaterialTheme.colorScheme.error
    val hoverColor = MaterialTheme.colorScheme.primary
    val tiltRingColor = VioletTilt

    var canvasW by remember { mutableFloatStateOf(0f) }
    var canvasH by remember { mutableFloatStateOf(0f) }

    val compactHud = uiLayoutStyle == UiLayoutStyle.COMPACT_HUD
    val engineerSplit = uiLayoutStyle == UiLayoutStyle.ENGINEER_SPLIT
    val isAdvancedMode = complexTestingEnabled || superComplexModeEnabled || haymanModeEnabled || calibrationModeEnabled
    val denseMode = compactHud || engineerSplit || isAdvancedMode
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val ultraCompactViewport = maxHeight < 400.dp
        val narrowWidth = maxWidth < 410.dp
        val useDenseSpacing = denseMode || ultraCompactViewport

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (compactHud || narrowWidth) 8.dp else 10.dp,
                    vertical = when {
                        ultraCompactViewport -> 1.dp
                        useDenseSpacing -> 3.dp
                        else -> 8.dp
                    }
                ),
            verticalArrangement = Arrangement.spacedBy(
                when {
                    ultraCompactViewport -> 1.dp
                    useDenseSpacing -> 4.dp
                    else -> 8.dp
                }
            )
        ) {
            // Test Mode Switcher (Free Draw | Dead-Zone Grid | Jitter Ruler | 0-4096)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (narrowWidth) 4.dp else 5.dp)
            ) {
                CanvasSubMode.entries.forEach { mode ->
                    val selected = canvasSubMode == mode
                    val chipShape = if (isAdvancedMode) RoundedCornerShape(4.dp) else RoundedCornerShape(8.dp)
                    val chipLabel = if (narrowWidth) {
                        when (mode) {
                            CanvasSubMode.FREE_DRAW -> "Free Draw"
                            CanvasSubMode.DEAD_ZONE_GRID -> "Dead-Zone"
                            CanvasSubMode.JITTER_LINE -> "Jitter"
                            CanvasSubMode.PRESSURE_4096 -> "0–4096"
                        }
                    } else {
                        mode.label
                    }
                    Surface(
                        shape = chipShape,
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) panelAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(if (ultraCompactViewport) 20.dp else 30.dp)
                            .clip(chipShape)
                            .clickable { onSelectSubMode(mode) }
                            .testTag("canvas_submode_${mode.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (narrowWidth) 2.dp else 4.dp)
                        ) {
                            Text(
                                text = chipLabel,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (narrowWidth || ultraCompactViewport) 9.sp else 10.sp,
                                    letterSpacing = (-0.2).sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (!basicModeEnabled) {
                CanvasHeatmapOverlayBar(
                    activeMode = heatmapState.activeMode,
                    uniformityPct = heatmapState.uniformityIndexPct,
                    ultraCompact = ultraCompactViewport,
                    onSelectMode = onSelectHeatmapMode
                )

                if (!ultraCompactViewport) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("canvas_brush_fx_bar"),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CanvasBrushFx.entries.forEach { fx ->
                            val selected = canvasBrushFx == fx
                            val chipAccent = when (fx) {
                                CanvasBrushFx.STANDARD -> MaterialTheme.colorScheme.secondary
                                CanvasBrushFx.VELOCITY_HEAT -> MaterialTheme.colorScheme.tertiary
                                CanvasBrushFx.TILT_PRISM -> VioletTilt
                                CanvasBrushFx.SYMMETRY_4X -> MaterialTheme.colorScheme.primary
                            }
                            val fxShape = RoundedCornerShape(6.dp)
                            Surface(
                                shape = fxShape,
                                color = if (selected) chipAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.3.dp else 0.9.dp,
                                    color = if (selected) chipAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .height(if (denseMode || narrowWidth) 22.dp else 26.dp)
                                    .clip(fxShape)
                                    .clickable { onSelectBrushFx(fx) }
                                    .testTag("canvas_brush_fx_${fx.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Brush,
                                        contentDescription = fx.label,
                                        tint = if (selected) chipAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = fx.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = if (selected) chipAccent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        if (caliperStats.totalStrokeLengthPx > 0f) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .height(if (denseMode || narrowWidth) 22.dp else 26.dp)
                                    .testTag("canvas_caliper_badge")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 7.dp)
                                ) {
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Chord %.0fpx %.0f° • Path %.0fpx",
                                            caliperStats.chordLengthPx,
                                            caliperStats.chordAngleDeg,
                                            caliperStats.totalStrokeLengthPx
                                        ),
                                        style = MonoMetricStyle.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (spectralOverdriveEnabled && !basicModeEnabled && !ultraCompactViewport) {
                SpectralOverdriveSparklineStrip(
                    state = quantumFftState,
                    compact = true
                )
            }

        // Live HUD / Technical Cockpit Matrix
        Surface(
            shape = panelShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isAdvancedMode) 1.5.dp else 1.dp,
                color = if (isAdvancedMode) panelAccent.copy(alpha = 0.78f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 8.dp,
                        vertical = when {
                            ultraCompactViewport -> 1.dp
                            useDenseSpacing -> 4.dp
                            else -> 10.dp
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(
                    when {
                        ultraCompactViewport -> 1.dp
                        useDenseSpacing -> 3.dp
                        else -> 8.dp
                    }
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val useCompactHudBadges = useDenseSpacing || narrowWidth
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            text = if (currentSample.toolKind == StylusToolKind.STYLUS && useCompactHudBadges) {
                                "S Pen"
                            } else {
                                currentSample.toolKind.displayName
                            },
                            color = when (currentSample.toolKind) {
                                StylusToolKind.STYLUS -> MaterialTheme.colorScheme.primary
                                StylusToolKind.ERASER -> MaterialTheme.colorScheme.error
                                StylusToolKind.FINGER -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            compact = useCompactHudBadges
                        )
                        if (currentSample.isHovering) {
                            StatusBadge(text = "HOVER", color = MaterialTheme.colorScheme.primary, compact = useCompactHudBadges)
                        } else if (currentSample.isContact) {
                            StatusBadge(text = "CONTACT", color = MaterialTheme.colorScheme.secondary, compact = useCompactHudBadges)
                        }
                        if (currentSample.primaryButtonPressed) {
                            StatusBadge(text = "BTN 1", color = MaterialTheme.colorScheme.tertiary, compact = useCompactHudBadges)
                        }
                        if (haymanModeEnabled) {
                            StatusBadge(
                                text = if (haymanState.legacyAndroid8To11Mode) {
                                    "HAYMAN 8–11 P:${haymanState.activePointers.size}"
                                } else {
                                    "HAYMAN P:${haymanState.activePointers.size}"
                                },
                                color = MaterialTheme.colorScheme.error,
                                compact = useCompactHudBadges,
                                modifier = Modifier.testTag("canvas_hayman_badge")
                            )
                        } else if (superComplexModeEnabled) {
                            StatusBadge(
                                text = "SUPER",
                                color = MaterialTheme.colorScheme.tertiary,
                                compact = useCompactHudBadges,
                                modifier = Modifier.testTag("canvas_super_badge")
                            )
                        } else if (complexTestingEnabled) {
                            StatusBadge(
                                text = "COMPLEX",
                                color = MaterialTheme.colorScheme.secondary,
                                compact = useCompactHudBadges,
                                modifier = Modifier.testTag("canvas_complex_badge")
                            )
                        }
                        if (calibrationModeEnabled) {
                            StatusBadge(
                                text = "CAL PRO",
                                color = VioletTilt,
                                compact = useCompactHudBadges,
                                modifier = Modifier.testTag("canvas_calibration_badge")
                            )
                        }
                        if (!basicModeEnabled) {
                            val lutAccent = if (pressureCurveSynced) MaterialTheme.colorScheme.secondary else VioletTilt
                            StatusBadge(
                                text = if (pressureCurveSynced) "CURVE LUT ✓" else "CURVE LUT",
                                color = lutAccent,
                                compact = useCompactHudBadges,
                                modifier = Modifier
                                    .clickable { onOpenCurveLab() }
                                    .testTag("canvas_open_curve_lut_chip")
                            )
                            if (velocityPredictionEnabled) {
                                StatusBadge(
                                    text = "PRED +8ms",
                                    color = MaterialTheme.colorScheme.secondary,
                                    compact = useCompactHudBadges,
                                    modifier = Modifier.testTag("canvas_prediction_badge")
                                )
                            }
                            if (neonGridEnabled) {
                                StatusBadge(
                                    text = "NEON GRID",
                                    color = MaterialTheme.colorScheme.primary,
                                    compact = useCompactHudBadges,
                                    modifier = Modifier.testTag("canvas_neon_grid_badge")
                                )
                            }
                            if (highGainMagnetAlertEnabled && kotlin.math.abs(emfSnapshot.deltaUt) >= 4f) {
                                StatusBadge(
                                    text = String.format(Locale.US, "MAG %.1fµT!", emfSnapshot.deltaUt),
                                    color = MaterialTheme.colorScheme.error,
                                    compact = useCompactHudBadges,
                                    modifier = Modifier.testTag("canvas_high_gain_mag_badge")
                                )
                            }
                        }
                    }

                    Text(
                        text = String.format(
                            Locale.US,
                            "%.1f ms • %.0f Hz",
                            latencyMetrics.lastInputLatencyMs,
                            latencyMetrics.currentSamplingHz
                        ),
                        style = MonoMetricStyle.copy(
                            fontSize = if (useCompactHudBadges) 11.sp else 12.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }

                when (canvasSubMode) {
                    CanvasSubMode.DEAD_ZONE_GRID -> {
                        val pct = (verifiedGridCells.size * 100f / 24f).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Grid: ${verifiedGridCells.size}/24",
                                style = MonoMetricStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                softWrap = false
                            )
                            LinearProgressIndicator(
                                progress = { (verifiedGridCells.size / 24f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                            Text(
                                text = "$pct%",
                                style = MonoMetricStyle.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    CanvasSubMode.JITTER_LINE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "RMS Jitter: %.2f px", jitterStats.rmsDeviationPx),
                                style = MonoMetricStyle.copy(fontSize = if (narrowWidth) 11.5.sp else 13.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "Max: %.2f px (%d pts)", jitterStats.maxDeviationPx, jitterStats.samplePoints),
                                style = MonoMetricStyle.copy(fontSize = if (narrowWidth) 11.sp else 12.sp),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    CanvasSubMode.FREE_DRAW -> {
                        if (isAdvancedMode) {
                            if (!ultraCompactViewport) {
                                LinearProgressIndicator(
                                    progress = { currentSample.pressure.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${currentSample.pressureLevel4096}/4096",
                                    style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(86.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { currentSample.pressure.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                                Text(
                                    text = String.format(Locale.US, "Tilt %.0f°", currentSample.tiltDeg),
                                    style = MonoMetricStyle.copy(fontSize = 12.sp),
                                    color = VioletTilt,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    CanvasSubMode.PRESSURE_4096 -> {
                        val peak4096 = (pressureStats.maxPressure.coerceIn(0f, 1f) * 4096f).roundToInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${currentSample.pressureLevel4096}/4096",
                                style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                softWrap = false
                            )
                            LinearProgressIndicator(
                                progress = { (currentSample.pressureLevel4096 / 4096f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (currentSample.pressureLevel4096 >= 2801) VioletTilt else MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                            Text(
                                text = "Peak:$peak4096 (${pressureStats.uniqueDiscreteLevels}st)",
                                style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (isAdvancedMode && !compactHud) {
                    val cells = when {
                        haymanModeEnabled -> listOf(
                            CockpitCellData("PTRS", "${haymanState.activePointers.size}/${haymanState.maxConcurrentPointers}", MaterialTheme.colorScheme.error),
                            CockpitCellData("F↔S SW", "${haymanState.fingerVsStylusSwitches}", MaterialTheme.colorScheme.tertiary),
                            CockpitCellData("EMF |B|", String.format(Locale.US, "%.1fµT", emfSnapshot.magnitudeUt), MaterialTheme.colorScheme.primary),
                            CockpitCellData("PKT Δt", String.format(Locale.US, "%.1fms", rawMotionPacket.dtMs), MaterialTheme.colorScheme.secondary)
                        )
                        superComplexModeEnabled -> listOf(
                            CockpitCellData("VEL px/ms", String.format(Locale.US, "%.2f", superComplexState.currentVelocityPxMs), MaterialTheme.colorScheme.primary),
                            CockpitCellData("dP / dt", String.format(Locale.US, "%+.0f", superComplexState.currentDpDtPerMs), MaterialTheme.colorScheme.secondary),
                            CockpitCellData("EMF RMS", String.format(Locale.US, "%.2fµT", superComplexState.emfNoiseRmsUt), VioletTilt),
                            CockpitCellData("VSYNC MISS", String.format(Locale.US, "%.1f%%", superComplexState.vsyncMissRatePct), MaterialTheme.colorScheme.tertiary)
                        )
                        calibrationModeEnabled -> listOf(
                            CockpitCellData("CURVE", String.format(Locale.US, "%.0f%%", calibrationState.pressureCurveLinearityPct), MaterialTheme.colorScheme.secondary),
                            CockpitCellData("EDGE", String.format(Locale.US, "%.0f%%", calibrationState.edgeCornerCoveragePct), MaterialTheme.colorScheme.primary),
                            CockpitCellData("DRIFT", String.format(Locale.US, "%.2fpx", calibrationState.radialDriftPx), MaterialTheme.colorScheme.tertiary),
                            CockpitCellData("GRADE", calibrationState.calibrationGrade, VioletTilt)
                        )
                        else -> listOf(
                            CockpitCellData("EMF |B|", String.format(Locale.US, "%.1fµT", emfSnapshot.magnitudeUt), MaterialTheme.colorScheme.primary),
                            CockpitCellData("EMR COIL", if (emfSnapshot.emrCoilLocked) "LOCK" else "SCAN", MaterialTheme.colorScheme.secondary),
                            CockpitCellData("GYRO Z", String.format(Locale.US, "%+.2f", imuSnapshot.gyroZ), VioletTilt),
                            CockpitCellData("PKT Δt", String.format(Locale.US, "%.1fms", rawMotionPacket.dtMs), MaterialTheme.colorScheme.tertiary)
                        )
                    }
                    ModeTelemetryMatrixRow(
                        cells = cells,
                        accentColor = panelAccent,
                        shape = RoundedCornerShape(3.dp),
                        compact = ultraCompactViewport,
                        modifier = Modifier.testTag("canvas_mode_telemetry_matrix")
                    )
                }
            }
        }

        // Interactive Precision Digitizer Surface (+ Side Instrument Rail in Complex/Super/Hayman modes)
        val showSideRail = isAdvancedMode || engineerSplit
        Row(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (ultraCompactViewport) Modifier else Modifier.heightIn(min = 160.dp)
                )
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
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
                        haymanModeEnabled -> MaterialTheme.colorScheme.error
                        superComplexModeEnabled -> MaterialTheme.colorScheme.tertiary
                        complexTestingEnabled -> MaterialTheme.colorScheme.secondary
                        currentSample.isHovering -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline
                    }
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { sz ->
                            canvasW = sz.width.toFloat()
                            canvasH = sz.height.toFloat()
                            onCanvasSizeChanged(sz.width.toFloat(), sz.height.toFloat())
                        }
                ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 36.dp.toPx()

                    if (canvasSubMode == CanvasSubMode.DEAD_ZONE_GRID) {
                        val cols = 4
                        val rows = 6
                        val cellW = w / cols
                        val cellH = h / rows
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val idx = r * cols + c
                                val verified = verifiedGridCells.contains(idx)
                                drawRect(
                                    color = if (verified) normalStrokeColor.copy(alpha = 0.28f)
                                    else gridColor.copy(alpha = 0.08f),
                                    topLeft = Offset(c * cellW, r * cellH),
                                    size = Size(cellW, cellH)
                                )
                                drawRect(
                                    color = if (verified) normalStrokeColor else gridColor,
                                    topLeft = Offset(c * cellW, r * cellH),
                                    size = Size(cellW, cellH),
                                    style = Stroke(width = if (verified) 2.dp.toPx() else 1.dp.toPx())
                                )
                            }
                        }
                    } else if (neonGridEnabled && !basicModeEnabled) {
                        // Neon Blueprint CAD Grid (glowing major + crisp half-step minor mesh)
                        val subStep = step * 0.5f
                        var sx = subStep
                        while (sx < w) {
                            drawLine(hoverColor.copy(alpha = 0.10f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 0.8f)
                            sx += subStep
                        }
                        var sy = subStep
                        while (sy < h) {
                            drawLine(hoverColor.copy(alpha = 0.10f), Offset(0f, sy), Offset(w, sy), strokeWidth = 0.8f)
                            sy += subStep
                        }
                        var gx = step
                        while (gx < w) {
                            drawLine(hoverColor.copy(alpha = 0.34f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.6f)
                            gx += step
                        }
                        var gy = step
                        while (gy < h) {
                            drawLine(hoverColor.copy(alpha = 0.34f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1.6f)
                            gy += step
                        }
                    } else {
                        // Precision millimeter-style grid
                        var gx = step
                        while (gx < w) {
                            drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                            gx += step
                        }
                        var gy = step
                        while (gy < h) {
                            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                            gy += step
                        }
                    }

                    if (canvasSubMode == CanvasSubMode.JITTER_LINE) {
                        val sx = w * 0.08f
                        val sy = h * 0.08f
                        val ex = w * 0.92f
                        val ey = h * 0.92f
                        drawLine(
                            color = jitterTargetColor,
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = 3.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
                        )
                        drawCircle(jitterTargetColor, radius = 8.dp.toPx(), center = Offset(sx, sy))
                        drawCircle(jitterTargetColor, radius = 8.dp.toPx(), center = Offset(ex, ey))
                    } else if (canvasSubMode == CanvasSubMode.PRESSURE_4096) {
                        // 3-Zone pressure staircase background bands (Light | Medium | Heavy)
                        val thirdW = w / 3f
                        drawRect(
                            color = hoverColor.copy(alpha = 0.05f),
                            topLeft = Offset(0f, 0f),
                            size = Size(thirdW, h)
                        )
                        drawRect(
                            color = normalStrokeColor.copy(alpha = 0.06f),
                            topLeft = Offset(thirdW, 0f),
                            size = Size(thirdW, h)
                        )
                        drawRect(
                            color = tiltRingColor.copy(alpha = 0.08f),
                            topLeft = Offset(thirdW * 2f, 0f),
                            size = Size(thirdW, h)
                        )
                        drawLine(
                            color = normalStrokeColor.copy(alpha = 0.35f),
                            start = Offset(thirdW, 0f),
                            end = Offset(thirdW, h),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                        drawLine(
                            color = tiltRingColor.copy(alpha = 0.40f),
                            start = Offset(thirdW * 2f, 0f),
                            end = Offset(thirdW * 2f, h),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                        // Ideal 0 -> 4096 ramp line
                        drawLine(
                            color = hoverColor.copy(alpha = 0.30f),
                            start = Offset(w * 0.06f, h * 0.85f),
                            end = Offset(w * 0.94f, h * 0.15f),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    } else if (canvasSubMode == CanvasSubMode.FREE_DRAW) {
                        // Diagonal jitter test guide lines
                        drawLine(
                            color = diagonalGuideColor,
                            start = Offset(0f, 0f),
                            end = Offset(w, h),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                        drawLine(
                            color = diagonalGuideColor,
                            start = Offset(w, 0f),
                            end = Offset(0f, h),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    }

                    // Engineering calibration corner brackets & edge ruler ticks in Complex/Super/Hayman modes
                    if (isAdvancedMode && w > 40f && h > 40f) {
                        val bLen = 18.dp.toPx()
                        val bStroke = 2.dp.toPx()
                        val bColor = panelAccent.copy(alpha = 0.85f)
                        // Top-left
                        drawLine(bColor, Offset(4f, 4f), Offset(4f + bLen, 4f), bStroke)
                        drawLine(bColor, Offset(4f, 4f), Offset(4f, 4f + bLen), bStroke)
                        // Top-right
                        drawLine(bColor, Offset(w - 4f, 4f), Offset(w - 4f - bLen, 4f), bStroke)
                        drawLine(bColor, Offset(w - 4f, 4f), Offset(w - 4f, 4f + bLen), bStroke)
                        // Bottom-left
                        drawLine(bColor, Offset(4f, h - 4f), Offset(4f + bLen, h - 4f), bStroke)
                        drawLine(bColor, Offset(4f, h - 4f), Offset(4f, h - 4f - bLen), bStroke)
                        // Bottom-right
                        drawLine(bColor, Offset(w - 4f, h - 4f), Offset(w - 4f - bLen, h - 4f), bStroke)
                        drawLine(bColor, Offset(w - 4f, h - 4f), Offset(w - 4f, h - 4f - bLen), bStroke)

                        val tickStep = 18.dp.toPx()
                        var tx = tickStep
                        while (tx < w) {
                            drawLine(bColor.copy(alpha = 0.45f), Offset(tx, 0f), Offset(tx, 6.dp.toPx()), 1f)
                            tx += tickStep
                        }
                        var ty = tickStep
                        while (ty < h) {
                            drawLine(bColor.copy(alpha = 0.45f), Offset(0f, ty), Offset(6.dp.toPx(), ty), 1f)
                            ty += tickStep
                        }
                    }

                    // Pro Calibration Mode: Concentric accuracy target & 4-corner tolerance rings
                    if (calibrationModeEnabled && w > 60f && h > 60f) {
                        val center = Offset(w / 2f, h / 2f)
                        val maxR = minOf(w, h) * 0.36f
                        listOf(0.33f, 0.66f, 1.0f).forEach { frac ->
                            drawCircle(
                                color = tiltRingColor.copy(alpha = 0.36f),
                                radius = maxR * frac,
                                center = center,
                                style = Stroke(
                                    width = 1.4.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                )
                            )
                        }
                        val cornerR = 14.dp.toPx()
                        listOf(
                            Offset(cornerR + 8f, cornerR + 8f),
                            Offset(w - cornerR - 8f, cornerR + 8f),
                            Offset(cornerR + 8f, h - cornerR - 8f),
                            Offset(w - cornerR - 8f, h - cornerR - 8f)
                        ).forEach { c ->
                            drawCircle(
                                color = tiltRingColor.copy(alpha = 0.55f),
                                radius = cornerR,
                                center = c,
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    }

                    // 4x Mirror Symmetry Kaleidoscope Axes
                    if (!basicModeEnabled && canvasBrushFx == CanvasBrushFx.SYMMETRY_4X) {
                        drawLine(
                            color = hoverColor.copy(alpha = 0.42f),
                            start = Offset(w / 2f, 0f),
                            end = Offset(w / 2f, h),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                        drawLine(
                            color = tiltRingColor.copy(alpha = 0.42f),
                            start = Offset(0f, h / 2f),
                            end = Offset(w, h / 2f),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    }

                    // Spatial Heatmap Overlay (Pressure Uniformity / Velocity / Tilt / Latency / EMR)
                    drawCanvasSpatialHeatmap(
                        heatmapState = heatmapState,
                        uniformContourColor = normalStrokeColor,
                        hotSpikeColor = eraserStrokeColor,
                        gridTickColor = panelAccent
                    )

                    // Pressure-, tilt- & FX-reactive ink strokes
                    for (seg in strokeSegments) {
                        val baseWidth = (1.5f + seg.pressure.coerceIn(0f, 1.2f) * 16f).dp.toPx()
                        val strokeColor = seg.colorOverride ?: when {
                            seg.isEraser -> eraserStrokeColor
                            canvasSubMode == CanvasSubMode.PRESSURE_4096 -> when {
                                seg.pressure >= 0.68f -> tiltRingColor
                                seg.pressure >= 0.25f -> normalStrokeColor
                                else -> hoverColor
                            }
                            seg.isButtonPressed -> buttonStrokeColor
                            else -> normalStrokeColor
                        }
                        drawLine(
                            color = strokeColor,
                            start = Offset(seg.startX, seg.startY),
                            end = Offset(seg.endX, seg.endY),
                            strokeWidth = baseWidth,
                            cap = StrokeCap.Round
                        )
                    }

                    // Live Vernier Chord Caliper Line
                    if (!basicModeEnabled && caliperStats.activeDrawing && caliperStats.chordLengthPx > 6f) {
                        drawLine(
                            color = hoverColor.copy(alpha = 0.65f),
                            start = Offset(caliperStats.startX, caliperStats.startY),
                            end = Offset(caliperStats.currentX, caliperStats.currentY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )
                        drawCircle(
                            color = hoverColor,
                            radius = 4.dp.toPx(),
                            center = Offset(caliperStats.startX, caliperStats.startY)
                        )
                    }

                    // Hover trail
                    hoverTrail.forEachIndexed { idx, hp ->
                        val alpha = ((idx + 1).toFloat() / hoverTrail.size.coerceAtLeast(1)) * 0.55f
                        drawCircle(
                            color = hoverColor.copy(alpha = alpha),
                            radius = (2.5f + idx * 0.2f).dp.toPx(),
                            center = Offset(hp.x, hp.y)
                        )
                    }

                    // Active hover or contact reticle
                    if (currentSample.isHovering || currentSample.isContact) {
                        val cx = currentSample.x
                        val cy = currentSample.y
                        val activeColor = if (currentSample.isHovering) hoverColor else normalStrokeColor

                        drawLine(
                            color = activeColor.copy(alpha = 0.35f),
                            start = Offset(0f, cy),
                            end = Offset(w, cy),
                            strokeWidth = 1.2f
                        )
                        drawLine(
                            color = activeColor.copy(alpha = 0.35f),
                            start = Offset(cx, 0f),
                            end = Offset(cx, h),
                            strokeWidth = 1.2f
                        )

                        val reticleRadius = if (currentSample.isHovering) {
                            (18f + currentSample.hoverDistance * 4f).coerceIn(14f, 34f).dp.toPx()
                        } else {
                            (10f + currentSample.pressure * 22f).dp.toPx()
                        }
                        drawCircle(
                            color = activeColor,
                            radius = reticleRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        if (currentSample.tiltDeg > 2f) {
                            drawCircle(
                                color = tiltRingColor.copy(alpha = 0.65f),
                                radius = reticleRadius + 6.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                )
                            )
                            val azRad = Math.toRadians((currentSample.orientationDeg - 90f).toDouble())
                            val needleLen = (14f + (currentSample.tiltDeg / 60f).coerceIn(0f, 1f) * 28f).dp.toPx()
                            val nx = cx + kotlin.math.cos(azRad).toFloat() * needleLen
                            val ny = cy + kotlin.math.sin(azRad).toFloat() * needleLen
                            drawLine(
                                color = tiltRingColor,
                                start = Offset(cx, cy),
                                end = Offset(nx, ny),
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = tiltRingColor, radius = 3.5.dp.toPx(), center = Offset(nx, ny))
                        }

                        // Velocity +8ms Lookahead Stroke Prediction Vector
                        if (velocityPredictionEnabled && !basicModeEnabled && currentSample.isContact) {
                            val lastSeg = strokeSegments.lastOrNull()
                            val vx = if (lastSeg != null) lastSeg.endX - lastSeg.startX else kotlin.math.cos(currentSample.orientationRad.toDouble()).toFloat()
                            val vy = if (lastSeg != null) lastSeg.endY - lastSeg.startY else kotlin.math.sin(currentSample.orientationRad.toDouble()).toFloat()
                            val mag = kotlin.math.hypot(vx.toDouble(), vy.toDouble()).toFloat()
                            if (mag > 0.001f) {
                                val lookaheadLen = (currentSample.velocityPxMs * 8f)
                                    .coerceIn(14.dp.toPx(), 64.dp.toPx())
                                val px = (cx + (vx / mag) * lookaheadLen).coerceIn(0f, w)
                                val py = (cy + (vy / mag) * lookaheadLen).coerceIn(0f, h)
                                drawLine(
                                    color = normalStrokeColor.copy(alpha = 0.85f),
                                    start = Offset(cx, cy),
                                    end = Offset(px, py),
                                    strokeWidth = 2.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f)),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = normalStrokeColor.copy(alpha = 0.85f),
                                    radius = 5.5.dp.toPx(),
                                    center = Offset(px, py),
                                    style = Stroke(width = 1.8.dp.toPx())
                                )
                            }
                        }

                        // Corner Live Force & Tilt Azimuth Mini-Gauge
                        if (!basicModeEnabled && !ultraCompactViewport && w > 120f && h > 120f) {
                            val gaugeR = 17.dp.toPx()
                            val gx = w - gaugeR - 10.dp.toPx()
                            val gy = gaugeR + 10.dp.toPx()
                            drawCircle(
                                color = gridColor.copy(alpha = 0.45f),
                                radius = gaugeR,
                                center = Offset(gx, gy),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            drawArc(
                                color = normalStrokeColor,
                                startAngle = -90f,
                                sweepAngle = (currentSample.pressure.coerceIn(0f, 1f) * 360f),
                                useCenter = false,
                                topLeft = Offset(gx - gaugeR, gy - gaugeR),
                                size = Size(gaugeR * 2f, gaugeR * 2f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val tRad = Math.toRadians((currentSample.orientationDeg - 90f).toDouble())
                            val tLen = gaugeR * 0.72f
                            drawLine(
                                color = tiltRingColor,
                                start = Offset(gx, gy),
                                end = Offset(
                                    gx + kotlin.math.cos(tRad).toFloat() * tLen,
                                    gy + kotlin.math.sin(tRad).toFloat() * tLen
                                ),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Hayman Mode multi-pointer crosshairs & contact ellipses
                    if (haymanModeEnabled && haymanState.activePointers.isNotEmpty()) {
                        haymanState.activePointers.forEach { ptr ->
                            val ptrColor = if (ptr.toolKind == StylusToolKind.FINGER) {
                                jitterTargetColor
                            } else {
                                hoverColor
                            }
                            val majorRaw = ptr.touchMajor.coerceAtLeast(ptr.toolMajor)
                            val ellipseR = if (majorRaw.isFinite()) (majorRaw / 2f).coerceIn(10f, 44f) else 16f
                            drawCircle(
                                color = ptrColor.copy(alpha = 0.85f),
                                radius = ellipseR,
                                center = Offset(ptr.x, ptr.y),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawCircle(
                                color = ptrColor,
                                radius = 4.dp.toPx(),
                                center = Offset(ptr.x, ptr.y)
                            )
                        }
                    }
                }

                // Coordinate overlay tag or contextual prompt
                val hasCanvasActivity = currentSample.isHovering ||
                    currentSample.isContact ||
                    strokeSegments.isNotEmpty() ||
                    hoverTrail.isNotEmpty() ||
                    verifiedGridCells.isNotEmpty() ||
                    jitterStats.samplePoints > 0

                if (currentSample.actionLabel != "IDLE" && hasCanvasActivity) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = if (superComplexModeEnabled || haymanModeEnabled) {
                                String.format(
                                    Locale.US,
                                    "X:%.1f Y:%.1f Lvl:%d v:%.2f dP:%+.0f",
                                    currentSample.x,
                                    currentSample.y,
                                    currentSample.pressureLevel4096,
                                    superComplexState.currentVelocityPxMs,
                                    superComplexState.currentDpDtPerMs
                                )
                            } else {
                                String.format(
                                    Locale.US,
                                    "X:%.1f  Y:%.1f  Lvl:%d  D:%.2f",
                                    currentSample.x,
                                    currentSample.y,
                                    currentSample.pressureLevel4096,
                                    currentSample.hoverDistance
                                )
                            },
                            style = MonoMetricStyle.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(if (denseMode) 8.dp else 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when (canvasSubMode) {
                                CanvasSubMode.FREE_DRAW -> "Precision S Pen Digitizer Canvas"
                                CanvasSubMode.DEAD_ZONE_GRID -> "4×6 Edge & Dead-Zone Grid Test"
                                CanvasSubMode.JITTER_LINE -> "Diagonal EMR Jitter Ruler Test"
                                CanvasSubMode.PRESSURE_4096 -> "0–4096 Pressure Sensitivity Canvas"
                            },
                            style = if (denseMode) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (!compactHud) {
                            Text(
                                text = when (canvasSubMode) {
                                    CanvasSubMode.FREE_DRAW -> "Hover S Pen above screen or draw to test 4096 pressure levels, tilt & hover tracking."
                                    CanvasSubMode.DEAD_ZONE_GRID -> "Sweep S Pen across every cell—especially corners & edges—to verify full digitizer coverage."
                                    CanvasSubMode.JITTER_LINE -> "Draw slowly along the dashed amber diagonal using a ruler to measure EMR wobble (RMS px)."
                                    CanvasSubMode.PRESSURE_4096 -> "Sweep across Light -> Med -> Heavy zones to plot live 0–4096 pressure curves below."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!basicModeEnabled && heatmapState.activeMode != CanvasHeatmapMode.OFF) {
                    CanvasHeatmapComplexHudOverlay(
                        heatmapState = heatmapState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(6.dp)
                    )
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("precision_canvas_surface"),
                    onMotionEvent = { event ->
                        onMotionEvent(event)
                        if (canvasW > 0f && canvasH > 0f) {
                            onRecordHeatmapSample(event, canvasW, canvasH)
                            when (canvasSubMode) {
                                CanvasSubMode.DEAD_ZONE_GRID -> {
                                    if (event.actionMasked == MotionEvent.ACTION_DOWN ||
                                        event.actionMasked == MotionEvent.ACTION_POINTER_DOWN ||
                                        event.actionMasked == MotionEvent.ACTION_MOVE ||
                                        event.actionMasked == MotionEvent.ACTION_HOVER_MOVE
                                    ) {
                                        for (i in 0 until event.pointerCount) {
                                            val col = ((event.getX(i) / canvasW) * 4f).toInt().coerceIn(0, 3)
                                            val row = ((event.getY(i) / canvasH) * 6f).toInt().coerceIn(0, 5)
                                            onMarkGridCell(row * 4 + col)
                                        }
                                    }
                                }

                                CanvasSubMode.JITTER_LINE -> {
                                    if (event.actionMasked == MotionEvent.ACTION_DOWN ||
                                        event.actionMasked == MotionEvent.ACTION_POINTER_DOWN ||
                                        event.actionMasked == MotionEvent.ACTION_MOVE
                                    ) {
                                        onRecordJitterSample(
                                            event.x,
                                            event.y,
                                            canvasW * 0.08f,
                                            canvasH * 0.08f,
                                            canvasW * 0.92f,
                                            canvasH * 0.92f
                                        )
                                    }
                                }

                                CanvasSubMode.FREE_DRAW,
                                CanvasSubMode.PRESSURE_4096 -> Unit
                            }
                        }
                    }
                )
            }
        }

            if (showSideRail) {
                CanvasSideInstrumentRail(
                    sample = currentSample,
                    emfSnapshot = emfSnapshot,
                    superComplexState = superComplexState,
                    superComplexModeEnabled = superComplexModeEnabled,
                    haymanModeEnabled = haymanModeEnabled,
                    modifier = Modifier.testTag("canvas_side_instrument_rail")
                )
            }
        }

        if (canvasSubMode == CanvasSubMode.PRESSURE_4096) {
            Pressure4096LiveCurveCard(
                curvePoints = pressureCurvePoints,
                currentLevel4096 = currentSample.pressureLevel4096,
                pressureStats = pressureStats,
                chartHeight = if (ultraCompactViewport) 82.dp else 112.dp
            )
        }

        if (haymanModeEnabled) {
            HaymanPointerMatrixBar(
                haymanState = haymanState,
                modifier = Modifier.testTag("canvas_hayman_pointer_matrix")
            )
        }

        // Action & Palm Rejection Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (ultraCompactViewport) {
                val palmShape = if (isAdvancedMode) RoundedCornerShape(4.dp) else RoundedCornerShape(8.dp)
                Surface(
                    shape = palmShape,
                    color = if (stylusOnlyMode) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (stylusOnlyMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .height(20.dp)
                        .clip(palmShape)
                        .clickable { onToggleStylusOnly() }
                        .testTag("stylus_only_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PanTool,
                            contentDescription = "Toggle palm rejection",
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (stylusOnlyMode) "Stylus Only ($rejectedFingerCount rej)" else "All Input",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                val compactBtnShape = RoundedCornerShape(8.dp)
                Surface(
                    shape = compactBtnShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(20.dp)
                        .clip(compactBtnShape)
                        .clickable { onClearCanvas() }
                        .testTag("clear_canvas_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear canvas",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Surface(
                    shape = compactBtnShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(20.dp)
                        .clip(compactBtnShape)
                        .clickable { onQuickSave() }
                        .testTag("quick_save_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = "Save snapshot",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                val recBg = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                val recFg = if (isRecording) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                Surface(
                    shape = compactBtnShape,
                    color = recBg,
                    modifier = Modifier
                        .height(20.dp)
                        .clip(compactBtnShape)
                        .clickable { onToggleRecording() }
                        .testTag("record_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                            contentDescription = if (isRecording) "Stop recording" else "Record session",
                            tint = recFg,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isRecording) "Stop ($recordedSampleCount)" else "Rec",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = recFg
                        )
                    }
                }
            } else {
                FilterChip(
                    selected = stylusOnlyMode,
                    onClick = onToggleStylusOnly,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("stylus_only_chip"),
                    label = {
                        Text(
                            text = if (stylusOnlyMode) {
                                if (narrowWidth) "Stylus ($rejectedFingerCount)" else "Stylus Only ($rejectedFingerCount rej)"
                            } else {
                                "All Input"
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.PanTool,
                            contentDescription = "Toggle palm rejection",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )

                Spacer(modifier = Modifier.weight(1f))

                OutlinedButton(
                    onClick = onClearCanvas,
                    contentPadding = PaddingValues(horizontal = if (narrowWidth) 10.dp else 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                        .testTag("clear_canvas_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear canvas",
                        modifier = Modifier.size(16.dp)
                    )
                }

                OutlinedButton(
                    onClick = onQuickSave,
                    contentPadding = PaddingValues(horizontal = if (narrowWidth) 10.dp else 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                        .testTag("quick_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = "Save snapshot",
                        modifier = Modifier.size(16.dp)
                    )
                }

                Button(
                    onClick = onToggleRecording,
                    contentPadding = PaddingValues(horizontal = if (narrowWidth) 12.dp else 16.dp, vertical = 0.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                        .testTag("record_toggle_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                        contentDescription = if (isRecording) "Stop recording" else "Record session",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRecording) "Stop ($recordedSampleCount)" else "Rec",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (superComplexModeEnabled) {
            SuperComplexCanvasTelemetryStrip(
                state = superComplexState,
                emfSnapshot = emfSnapshot,
                rawPacket = rawMotionPacket,
                compact = ultraCompactViewport,
                modifier = Modifier.testTag("canvas_engineer_telemetry_strip")
            )
        } else if (engineerSplit || complexTestingEnabled || haymanModeEnabled) {
            ComplexEngineerFooterStrip(
                emfSnapshot = emfSnapshot,
                imuSnapshot = imuSnapshot,
                rawPacket = rawMotionPacket,
                compact = ultraCompactViewport,
                modifier = Modifier.testTag("canvas_engineer_telemetry_strip")
            )
        }
        }
    }
}
