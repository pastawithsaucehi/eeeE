package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sensors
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.model.BluetoothSPenStatus
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.NextLevelDiagnosticState
import com.example.data.model.NextLevelSubMode
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.NextLevelAsicHexAndCovarianceCard
import com.example.ui.components.NextLevelDeadZoneAndIrqCard
import com.example.ui.components.NextLevelDtHistogramCard
import com.example.ui.components.NextLevelForceHysteresisCard
import com.example.ui.components.NextLevelProtectorMagnetCard
import com.example.ui.components.NextLevelRegisterBankCard
import com.example.ui.components.NextLevelRfWaterfallCard
import com.example.ui.components.NextLevelSmoothnessFusionCard
import com.example.ui.components.NextLevelTiltPolarCard
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.max
import kotlin.math.sin

/**
 * Super Complex-only Next-Level Diagnostic Lab:
 * 8-Test Hyper-Complex Hardware & RF Engineering Suite unifying S Pen measurements,
 * BT Signal / RSSI, kHz carrier spectrum, Contacting, Hovering, Writing, 4096 Force Hysteresis,
 * 360° Polar Tilt, 24-Cell Dead-Zone Matrix, Barrel Button IRQ, Palm Isolation, and ASIC Hex Dump.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NextLevelDiagnosticScreen(
    state: NextLevelDiagnosticState,
    currentSample: StylusTelemetrySample,
    latencyMetrics: LatencyMetrics,
    pressureStats: PressureAnalysisStats,
    emfSnapshot: EmfTelemetrySnapshot,
    rawMotionPacket: RawMotionPacket,
    bluetoothStatus: BluetoothSPenStatus,
    deviceProfile: NoteDeviceProfile,
    note8ModeEnabled: Boolean,
    onSelectSubMode: (NextLevelSubMode) -> Unit,
    onMotionEvent: (MotionEvent, Float, Float) -> Unit,
    onMarkGridCell: (Int) -> Unit = {},
    onToggleHexFreeze: () -> Unit = {},
    onRefreshBluetooth: () -> Unit,
    onToggleBleScan: () -> Unit,
    onClearInk: () -> Unit,
    onResetTest: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline

    var padWidth by remember { mutableFloatStateOf(0f) }
    var padHeight by remember { mutableFloatStateOf(0f) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshBluetooth()
    }

    val testsPassed = listOf(
        state.contactingPassed,
        state.hoveringPassed,
        state.writingPassed,
        state.forceStaircasePassed,
        state.tiltAzimuthPassed,
        state.deadZoneGridPassed,
        state.buttonComboPassed,
        state.palmRejectionPassed,
        state.trajectorySmoothnessPassed,
        state.magnetInterferencePassed,
        state.screenProtectorPassed,
        state.edgeCornerParallaxPassed
    ).count { it }
    val rssiVal = bluetoothStatus.latestRssiDbm
    val btSignalBars = when {
        note8ModeEnabled || !bluetoothStatus.bluetoothEnabled -> 0
        rssiVal != null && rssiVal >= -60 -> 4
        rssiVal != null && rssiVal >= -75 -> 3
        rssiVal != null && rssiVal >= -90 -> 2
        bluetoothStatus.bondedStylusDevices.any { it.isGattConnected } -> 4
        bluetoothStatus.bondedStylusDevices.any { it.isLikelySPen } -> 3
        else -> 1
    }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val sectionOffsets = remember { mutableStateMapOf<String, Int>() }
    var manualExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(12.dp)
            .testTag("next_level_diagnostic_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Next-Level Cyber Command Console Header + 12-Test Progress Radar Gauge
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, primary.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("next_level_hero_console")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.surface,
                                VioletTilt.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Circular 12-Test Progress Gauge
                    Box(
                        modifier = Modifier.size(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 5.dp.toPx()
                            drawArc(
                                color = outline.copy(alpha = 0.25f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW)
                            )
                            drawArc(
                                color = if (testsPassed == 12) secondary else VioletTilt,
                                startAngle = -90f,
                                sweepAngle = (testsPassed / 12f) * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$testsPassed/12",
                            style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                            color = if (testsPassed == 12) secondary else primary
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Next-Level Diagnostic Lab",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.3f kHz • %d/4096 • EMF Δ%.1f µT • BT %s",
                                state.currentReportKhz,
                                currentSample.pressureLevel4096,
                                emfSnapshot.deltaUt,
                                rssiVal?.let { "${it}dBm" } ?: "${btSignalBars}/4"
                            ),
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = VioletTilt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Quick-Jump Module Deck
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "arena" to "Pad & 12-Suite",
                        "metrics" to "Live Stats",
                        "khz" to "kHz RF",
                        "bt" to "BT RSSI",
                        "wave" to "4-Ch Scope",
                        "asic" to "ASIC Hex"
                    ).forEach { (key, label) ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    sectionOffsets[key]?.let { targetY ->
                                        coroutineScope.launch { scrollState.animateScrollTo(targetY) }
                                    }
                                }
                                .testTag("next_level_jump_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Compact Collapsible Field Manual Card (keeps Arena immediately visible at the top)
        Surface(
            onClick = { manualExpanded = !manualExpanded },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, primary.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("next_level_manual_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Next-Level Manual",
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "12-Test Field Guide (4 Phases)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = primary
                        )
                    }
                    Icon(
                        imageVector = if (manualExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (manualExpanded) "Collapse guide" else "Expand guide",
                        tint = primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (manualExpanded) {
                    Text(
                        text = "1–3. Contacting, Hovering & Writing: Hold nib 2–14mm above pad, touch gently, then write curves to verify force, Z-lock & smoothness.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "4–6. 4096 Force, 360° Tilt & Dead-Zone: Sweep Feather→Heavy force, tilt across all 4 quadrants, and trace edges/corners across the 24-cell grid.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "7–8. Button IRQ, Palm Iso, kHz & BT RSSI: Press barrel button while hovering, test stylus vs finger isolation, and inspect ASIC Hex & BLE RSSI.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "9–12. Smoothness, Magnet Flux, Screen Guard & Note Parallax: Draw flowing loops, check folio ΔµT flux, test glass attenuation, and sweep corners.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // 3. Sub-Mode Selector + Interactive 3-in-1 Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, secondary.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sectionOffsets["arena"] = it.positionInParent().y.toInt() }
                .testTag("next_level_arena_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Interactive Contact / Hover / Write Pad",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${state.totalEvents} ev",
                        style = MonoMetricStyle,
                        color = secondary
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NextLevelSubMode.entries.forEach { sub ->
                        FilterChip(
                            selected = state.activeSubMode == sub,
                            onClick = { onSelectSubMode(sub) },
                            modifier = Modifier.testTag("next_level_submode_${sub.name.lowercase()}"),
                            label = {
                                Text(
                                    text = sub.label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged { sz ->
                            padWidth = sz.width.toFloat()
                            padHeight = sz.height.toFloat()
                        }
                        .testTag("next_level_pad")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Dead-zone 4x6 grid cells overlay when active
                        val cols = 4
                        val rows = 6
                        val cw = size.width / cols
                        val ch = size.height / rows
                        val showCells = state.activeSubMode == NextLevelSubMode.DEAD_ZONE ||
                            state.activeSubMode == NextLevelSubMode.ALL_IN_ONE
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val idx = r * cols + c
                                val verified = state.verifiedGridCells.contains(idx)
                                if (showCells && verified) {
                                    drawRect(
                                        color = secondary.copy(alpha = 0.14f),
                                        topLeft = Offset(c * cw, r * ch),
                                        size = Size(cw, ch)
                                    )
                                }
                                drawRect(
                                    color = outline.copy(alpha = if (verified) 0.28f else 0.12f),
                                    topLeft = Offset(c * cw, r * ch),
                                    size = Size(cw, ch),
                                    style = Stroke(width = 1f)
                                )
                            }
                        }

                        // Writing guide rule lines
                        val ruleDash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        drawLine(
                            color = primary.copy(alpha = 0.25f),
                            start = Offset(16f, size.height * 0.35f),
                            end = Offset(size.width - 16f, size.height * 0.35f),
                            strokeWidth = 1.2f,
                            pathEffect = ruleDash
                        )
                        drawLine(
                            color = primary.copy(alpha = 0.25f),
                            start = Offset(16f, size.height * 0.68f),
                            end = Offset(size.width - 16f, size.height * 0.68f),
                            strokeWidth = 1.2f,
                            pathEffect = ruleDash
                        )

                        // Draw writing ink strokes
                        val pts = state.writingPoints
                        for (i in 1 until pts.size) {
                            val a = pts[i - 1]
                            val b = pts[i]
                            if (!b.isNewStroke) {
                                val width = (2f + b.pressure * 7.5f).coerceIn(2f, 10f)
                                drawLine(
                                    color = if (b.isStylus) secondary else tertiary,
                                    start = Offset(a.x.coerceIn(0f, size.width), a.y.coerceIn(0f, size.height)),
                                    end = Offset(b.x.coerceIn(0f, size.width), b.y.coerceIn(0f, size.height)),
                                    strokeWidth = width,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Concentric sonar targeting reticle & corner calibration brackets
                        val center = Offset(size.width / 2f, size.height / 2f)
                        listOf(0.18f, 0.34f).forEach { frac ->
                            drawCircle(
                                color = primary.copy(alpha = 0.16f),
                                radius = size.minDimension * frac,
                                center = center,
                                style = Stroke(width = 1.2f, pathEffect = ruleDash)
                            )
                        }
                        val br = 16.dp.toPx()
                        drawLine(secondary.copy(alpha = 0.75f), Offset(6f, 6f), Offset(6f + br, 6f), 2.dp.toPx())
                        drawLine(secondary.copy(alpha = 0.75f), Offset(6f, 6f), Offset(6f, 6f + br), 2.dp.toPx())
                        drawLine(secondary.copy(alpha = 0.75f), Offset(size.width - 6f, size.height - 6f), Offset(size.width - 6f - br, size.height - 6f), 2.dp.toPx())
                        drawLine(secondary.copy(alpha = 0.75f), Offset(size.width - 6f, size.height - 6f), Offset(size.width - 6f, size.height - 6f - br), 2.dp.toPx())

                        // Hover or live contact reticle + Tilt Azimuth Vector Needle
                        if (currentSample.isHovering || currentSample.isContact) {
                            val cx = currentSample.x.coerceIn(0f, size.width)
                            val cy = currentSample.y.coerceIn(0f, size.height)
                            val r = if (currentSample.isHovering) {
                                (16f + currentSample.hoverDistance.coerceIn(0f, 1.5f) * 24f)
                            } else {
                                (10f + currentSample.pressure * 22f)
                            }
                            drawCircle(
                                color = if (currentSample.isHovering) primary else tertiary,
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.4f)
                            )
                            if (currentSample.tiltDeg > 2f) {
                                val rad = Math.toRadians((currentSample.orientationDeg - 90f).toDouble())
                                val vLen = (18f + currentSample.tiltDeg * 0.55f).dp.toPx()
                                drawLine(
                                    color = VioletTilt,
                                    start = Offset(cx, cy),
                                    end = Offset(
                                        cx + kotlin.math.cos(rad).toFloat() * vLen,
                                        cy + kotlin.math.sin(rad).toFloat() * vLen
                                    ),
                                    strokeWidth = 2.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            drawCircle(
                                color = if (currentSample.isHovering) primary else secondary,
                                radius = 4f,
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    RawStylusCaptureOverlay(
                        onMotionEvent = { ev -> onMotionEvent(ev, padWidth, padHeight) },
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge(
                            text = String.format(Locale.US, "%.3f kHz", state.currentReportKhz),
                            color = primary
                        )
                        StatusBadge(
                            text = "${currentSample.pressureLevel4096}/4096",
                            color = secondary
                        )
                        StatusBadge(
                            text = String.format(Locale.US, "Z %.2f", currentSample.hoverDistance),
                            color = VioletTilt
                        )
                    }
                }

                // 12-Test Status Checklist Grid (3 rows x 4 chips)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        TestPassMiniChip("Contact", state.contactingPassed, Modifier.weight(1f))
                        TestPassMiniChip("Hover", state.hoveringPassed, Modifier.weight(1f))
                        TestPassMiniChip("Write", state.writingPassed, Modifier.weight(1f))
                        TestPassMiniChip("4K Tier", state.forceStaircasePassed, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        TestPassMiniChip("Tilt 360", state.tiltAzimuthPassed, Modifier.weight(1f))
                        TestPassMiniChip("DeadZone", state.deadZoneGridPassed, Modifier.weight(1f))
                        TestPassMiniChip("Btn IRQ", state.buttonComboPassed, Modifier.weight(1f))
                        TestPassMiniChip("Palm Iso", state.palmRejectionPassed, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        TestPassMiniChip("Smooth", state.trajectorySmoothnessPassed, Modifier.weight(1f))
                        TestPassMiniChip("Mag Flux", state.magnetInterferencePassed, Modifier.weight(1f))
                        TestPassMiniChip("Scrn Grd", state.screenProtectorPassed, Modifier.weight(1f))
                        TestPassMiniChip("Edge/Plx", state.edgeCornerParallaxPassed, Modifier.weight(1f))
                    }
                }
            }
        }

        // 4. S Pen Measurements Cockpit
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sectionOffsets["metrics"] = it.positionInParent().y.toInt() }
                .testTag("next_level_measurements_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "S Pen Live Measurements",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            label = "FORCE",
                            value = "${currentSample.pressureLevel4096}/4096",
                            color = secondary
                        ),
                        CockpitCellData(
                            label = "TILT / AZM",
                            value = String.format(Locale.US, "%.0f° / %.0f°", currentSample.tiltDeg, currentSample.orientationDeg),
                            color = VioletTilt
                        ),
                        CockpitCellData(
                            label = "LATENCY",
                            value = String.format(Locale.US, "%.2f ms", latencyMetrics.lastInputLatencyMs),
                            color = primary
                        ),
                        CockpitCellData(
                            label = "Δt JITTER",
                            value = String.format(Locale.US, "%.2f ms", rawMotionPacket.dtJitterStdDevMs),
                            color = tertiary
                        )
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(10.dp)
                )
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            label = "COORD X/Y",
                            value = String.format(Locale.US, "%.0f, %.0f", currentSample.x, currentSample.y),
                            color = primary
                        ),
                        CockpitCellData(
                            label = "FOOTPRINT",
                            value = String.format(Locale.US, "%.1fx%.1f", state.contactMajorPx, state.contactMinorPx),
                            color = tertiary
                        ),
                        CockpitCellData(
                            label = "LEVELS",
                            value = "${pressureStats.uniqueDiscreteLevels} / ${pressureStats.estimatedHardwareLevels}",
                            color = secondary
                        )
                    ),
                    accentColor = secondary,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        // 5. kHz of the S Pen & Carrier Spectrum Analyzer
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, primary.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sectionOffsets["khz"] = it.positionInParent().y.toInt() }
                .testTag("next_level_khz_card")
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
                        Icon(
                            imageVector = Icons.Filled.Sensors,
                            contentDescription = "S Pen kHz Carrier",
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "S Pen kHz & Carrier Spectrum",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    StatusBadge(
                        text = String.format(Locale.US, "PEAK %.3f kHz", state.peakReportKhz),
                        color = secondary
                    )
                }

                Text(
                    text = "Band: ${state.emrCarrierKhzLabel} • EMF Δ ${String.format(Locale.US, "%.1f µT", emfSnapshot.deltaUt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Custom Canvas Carrier + Report Rate Spectrum Visualizer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bars = 28
                        val barW = size.width / (bars * 1.35f)
                        val gap = (size.width - bars * barW) / max(1, bars - 1)
                        val activeNorm = (state.currentReportKhz / 0.36).toFloat().coerceIn(0.08f, 1f)
                        val emfBoost = (emfSnapshot.deltaUt / 25f).coerceIn(0f, 0.35f)
                        for (i in 0 until bars) {
                            val harmonic = kotlin.math.abs(sin((i * 0.48 + state.totalEvents * 0.15))).toFloat()
                            val centerPeak = 1f - kotlin.math.abs(i - bars / 2f) / (bars / 2f)
                            val hNorm = (0.12f + harmonic * 0.45f * activeNorm + centerPeak * 0.4f * activeNorm + emfBoost)
                                .coerceIn(0.06f, 0.95f)
                            val x = i * (barW + gap)
                            val barH = hNorm * (size.height - 14f)
                            drawRect(
                                color = if (i in (bars / 2 - 2)..(bars / 2 + 2)) secondary else primary.copy(alpha = 0.78f),
                                topLeft = Offset(x, size.height - 6f - barH),
                                size = Size(barW, barH)
                            )
                        }
                    }
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            label = "SCAN kHz",
                            value = String.format(Locale.US, "%.3f kHz", state.currentReportKhz),
                            color = primary
                        ),
                        CockpitCellData(
                            label = "SCAN Hz",
                            value = String.format(Locale.US, "%.0f Hz", latencyMetrics.currentSamplingHz),
                            color = secondary
                        ),
                        CockpitCellData(
                            label = "EMR LOCK",
                            value = if (emfSnapshot.emrCoilLocked) "LOCKED" else "STANDBY",
                            color = if (emfSnapshot.emrCoilLocked) secondary else tertiary
                        )
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        // 6. Bluetooth Signal & S Pen Link Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, tertiary.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sectionOffsets["bt"] = it.positionInParent().y.toInt() }
                .testTag("next_level_bt_signal_card")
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
                        Icon(
                            imageVector = if (bluetoothStatus.bluetoothEnabled) Icons.Filled.BluetoothConnected else Icons.Filled.Bluetooth,
                            contentDescription = "Bluetooth Signal",
                            tint = tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "BT Signal & S Pen Link",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    StatusBadge(
                        text = when {
                            note8ModeEnabled -> "NOTE 8 EMR"
                            rssiVal != null -> "$rssiVal dBm"
                            bluetoothStatus.bluetoothEnabled -> "BT ACTIVE"
                            else -> "BT OFF"
                        },
                        color = if (rssiVal != null || bluetoothStatus.bluetoothEnabled) secondary else errorColor
                    )
                }

                Text(
                    text = bluetoothStatus.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Signal Bar Meter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "RSSI:",
                        style = MonoMetricStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    for (b in 1..4) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height((6 + b * 4).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (b <= btSignalBars) secondary else outline.copy(alpha = 0.35f)
                                )
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = rssiVal?.let { "$it dBm (BLE Beacon)" }
                            ?: "Bonded: ${bluetoothStatus.allBondedCount} • BLE Scan: ${bluetoothStatus.discoveredDevices.size}",
                        style = MonoMetricStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (bluetoothStatus.needsRuntimePermission) {
                                val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
                                } else {
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                                }
                                permissionLauncher.launch(perms)
                            } else {
                                onRefreshBluetooth()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("next_level_bt_refresh_button")
                    ) {
                        Text(if (bluetoothStatus.needsRuntimePermission) "Grant BT" else "Refresh BT")
                    }

                    Button(
                        onClick = onToggleBleScan,
                        enabled = !note8ModeEnabled && bluetoothStatus.bluetoothEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("next_level_bt_scan_button")
                    ) {
                        Text(if (bluetoothStatus.bleScanActive) "Stop BLE" else "Scan BLE RSSI")
                    }
                }
            }
        }

        // 7. Contacting, Hovering & Writing Breakdown Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("next_level_breakdown_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Contacting • Hovering • Writing Analysis",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            label = "CONTACT DOWN",
                            value = "${state.contactTouchDowns} (${state.initialContactPressure4096} init)",
                            color = secondary
                        ),
                        CockpitCellData(
                            label = "PEAK PRESS",
                            value = "${state.peakContactPressure4096}/4096",
                            color = tertiary
                        ),
                        CockpitCellData(
                            label = "HOVER Z MAX",
                            value = String.format(Locale.US, "%.2f (%d ev)", state.maxHoverDist, state.hoverEvents),
                            color = VioletTilt
                        )
                    ),
                    accentColor = secondary,
                    shape = RoundedCornerShape(10.dp)
                )
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            label = "HOVER STAB",
                            value = String.format(Locale.US, "%.0f%% • %.1fpx", state.hoverStabilityPct, state.hoverJitterPx),
                            color = primary
                        ),
                        CockpitCellData(
                            label = "WRITE SMOOTH",
                            value = String.format(Locale.US, "%.0f%% (%d pts)", state.writingSmoothnessPct, state.writingPointCount),
                            color = secondary
                        ),
                        CockpitCellData(
                            label = "CONTINUITY",
                            value = String.format(Locale.US, "%.0f%% • %.1f px/ms", state.writingContinuityPct, state.writingAvgVelocityPxMs),
                            color = tertiary
                        )
                    ),
                    accentColor = VioletTilt,
                    shape = RoundedCornerShape(10.dp)
                )

                Text(
                    text = "Writing Smoothness Score",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { (state.writingSmoothnessPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = secondary,
                    trackColor = outline.copy(alpha = 0.28f)
                )
            }
        }

        // 8. 4-Channel Multi-Trace Oscilloscope
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sectionOffsets["wave"] = it.positionInParent().y.toInt() }
                .testTag("next_level_waveform_chart")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Live 4-Channel Stream (Force • Z • kHz • Tilt)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = deviceProfile.matchedGeneration,
                        style = MonoMetricStyle.copy(fontSize = 10.sp),
                        color = primary
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pts = state.telemetryStream
                        if (pts.size >= 2) {
                            val pPath = Path()
                            val zPath = Path()
                            val kPath = Path()
                            val tPath = Path()
                            pts.forEachIndexed { idx, s ->
                                val x = (idx.toFloat() / max(1, pts.size - 1)) * size.width
                                val py = size.height - (s.pressure4096 / 4096f).coerceIn(0f, 1f) * (size.height - 12f) - 6f
                                val zy = size.height - (s.hoverDist / 1.5f).coerceIn(0f, 1f) * (size.height - 12f) - 6f
                                val ky = size.height - (s.reportRateKhz / 0.36).toFloat().coerceIn(0f, 1f) * (size.height - 12f) - 6f
                                val ty = size.height - (s.tiltDeg / 90f).coerceIn(0f, 1f) * (size.height - 12f) - 6f
                                if (idx == 0) {
                                    pPath.moveTo(x, py)
                                    zPath.moveTo(x, zy)
                                    kPath.moveTo(x, ky)
                                    tPath.moveTo(x, ty)
                                } else {
                                    pPath.lineTo(x, py)
                                    zPath.lineTo(x, zy)
                                    kPath.lineTo(x, ky)
                                    tPath.lineTo(x, ty)
                                }
                            }
                            drawPath(pPath, secondary, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(zPath, primary, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(kPath, tertiary, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(tPath, VioletTilt, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
            }
        }

        // 8B. Hyper-Complex Engineering Suite Modules (4096 Hysteresis, Tilt Polar, 24-Cell DeadZone, ASIC Hex, Frame dt Histogram)
        NextLevelForceHysteresisCard(
            state = state,
            currentSample = currentSample
        )

        NextLevelTiltPolarCard(
            state = state,
            currentSample = currentSample
        )

        NextLevelDeadZoneAndIrqCard(
            state = state,
            onMarkGridCell = onMarkGridCell
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sectionOffsets["asic"] = it.positionInParent().y.toInt() }
        ) {
            NextLevelAsicHexAndCovarianceCard(
                state = state,
                currentSample = currentSample,
                emfSnapshot = emfSnapshot,
                rawMotionPacket = rawMotionPacket,
                onToggleHexFreeze = onToggleHexFreeze
            )
        }

        NextLevelDtHistogramCard(
            state = state,
            latencyMetrics = latencyMetrics
        )

        // 8C. Next-Level RF Waterfall, Trajectory Smoothness/Fusion, Screen Guard/Magnet & Kernel Register Bank
        NextLevelRfWaterfallCard(state = state)

        NextLevelSmoothnessFusionCard(
            state = state,
            currentSample = currentSample
        )

        NextLevelProtectorMagnetCard(
            state = state,
            emfSnapshot = emfSnapshot
        )

        NextLevelRegisterBankCard(
            state = state,
            currentSample = currentSample,
            rawMotionPacket = rawMotionPacket,
            bluetoothStatus = bluetoothStatus,
            deviceProfile = deviceProfile
        )

        // 9. Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onClearInk,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("next_level_clear_ink_button")
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear Ink", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onResetTest,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("next_level_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onSaveReport,
                colors = ButtonDefaults.buttonColors(containerColor = secondary),
                modifier = Modifier
                    .weight(1.2f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("next_level_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Report", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // 10. Full Hardware Dialer / Calculator *#0*# Method Reference Card at Bottom
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, tertiary.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("next_level_bottom_method_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Dialpad,
                        contentDescription = "Alternative Hardware Method",
                        tint = tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Alternative System Hardware S-PEN Test Method",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = tertiary
                    )
                }
                Text(
                    text = stringResource(R.string.hw_test_dial_method_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TestPassMiniChip(
    label: String,
    passed: Boolean,
    modifier: Modifier = Modifier
) {
    val color = if (passed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (passed) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (passed) "$label passed" else "$label pending",
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
