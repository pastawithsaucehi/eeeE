package com.example.ui.screens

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
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveCalibrationWizardState
import com.example.data.model.AirActionChecklistState
import com.example.data.model.BluetoothSPenStatus
import com.example.data.model.BurstSpeedTestState
import com.example.data.model.CalibrationTelemetryState
import com.example.data.model.DeviceResponseSnapshot
import com.example.data.model.DynamicSuiteTestProgress
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LabWorkspaceMode
import com.example.data.model.LatencyMetrics
import com.example.data.model.NibTiltTestState
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.PalmRejectionTestState
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.TimedAuditState
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.RealTimeTelemetryVisualizationCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import com.example.ui.viewmodel.HoverPoint
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Live S Pen Hardware Radar & 15-Test Command Center (top-level Status workspace mode).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusModeScreen(
    deviceProfile: NoteDeviceProfile,
    currentSample: StylusTelemetrySample,
    waveformBuffer: List<StylusTelemetrySample>,
    hoverTrail: List<HoverPoint> = emptyList(),
    latencyMetrics: LatencyMetrics,
    pressureStats: PressureAnalysisStats,
    airChecklist: AirActionChecklistState,
    bluetoothStatus: BluetoothSPenStatus,
    note8ModeEnabled: Boolean,
    ipadStylusModeEnabled: Boolean = false,
    emfSnapshot: EmfTelemetrySnapshot,
    imuSnapshot: ImuMotionSnapshot,
    rawMotionPacket: RawMotionPacket = RawMotionPacket(),
    deviceResponseState: DeviceResponseSnapshot = DeviceResponseSnapshot(),
    calibrationState: CalibrationTelemetryState,
    wizardState: ActiveCalibrationWizardState,
    timedAuditState: TimedAuditState,
    palmTestState: PalmRejectionTestState,
    nibTiltTestState: NibTiltTestState,
    burstSpeedTestState: BurstSpeedTestState,
    suiteTestsProgress: Map<LabWorkspaceMode, DynamicSuiteTestProgress>,
    onMotionEvent: (MotionEvent) -> Unit,
    onPulseCheck: () -> Unit,
    onGoCalibrate: () -> Unit,
    onGoAudit: () -> Unit,
    onGoPalmTest: () -> Unit,
    onGoNibTiltTest: () -> Unit,
    onGoBurstTest: () -> Unit,
    onOpenAll15TestsTab: () -> Unit,
    onOpenSubsystemHub: () -> Unit = {},
    pressureCurveLabel: String = "Linear 1:1",
    nibWearGrade: String = "MINT",
    magnetRiskLevel: String = "CLEAR",
    bestCityRaceMs: Long = 0L,
    onGoCurveLab: () -> Unit = {},
    onGoNibHealth: () -> Unit = {},
    onGoMagnetMap: () -> Unit = {},
    onGoCityRace: () -> Unit = {},
    onGoPen3DArena: () -> Unit = {},
    onGoPollingJitter: () -> Unit = {},
    onGoLiveStudio: () -> Unit = {},
    basicModeEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline

    val infiniteTransition = rememberInfiniteTransition(label = "status_radar")
    val radarSweepDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep"
    )

    val stylusSeen = currentSample.actionLabel != "IDLE" || latencyMetrics.totalSamples > 0
    val healthScore = remember(
        deviceProfile,
        latencyMetrics.totalSamples,
        pressureStats.uniqueDiscreteLevels,
        emfSnapshot.sensorAvailable,
        imuSnapshot.sensorsAvailable,
        note8ModeEnabled,
        ipadStylusModeEnabled,
        bluetoothStatus.bluetoothEnabled,
        wizardState.completionPct,
        timedAuditState.overallScore,
        palmTestState.isolationScore,
        nibTiltTestState.nibHealthScore,
        burstSpeedTestState.speedScore,
        suiteTestsProgress
    ) {
        var score = 40
        if (deviceProfile.hasPressureAxis) score += 15
        if (deviceProfile.hasTiltAxis && deviceProfile.hasHoverDistanceAxis) score += 10
        if (latencyMetrics.totalSamples > 0) score += 12
        if (pressureStats.histogramBuckets.count { it > 0 } >= 4) score += 8
        if (emfSnapshot.sensorAvailable || imuSnapshot.sensorsAvailable) score += 5
        if (note8ModeEnabled || ipadStylusModeEnabled || bluetoothStatus.bluetoothEnabled) score += 5
        val testsDone = listOf(
            wizardState.completionPct >= 60f,
            timedAuditState.finished,
            palmTestState.isolationScore > 0,
            nibTiltTestState.sampleCount > 0,
            burstSpeedTestState.finished
        ).count { it } + suiteTestsProgress.values.count { it.completed }
        score += (testsDone / 3)
        score.coerceIn(0, 100)
    }

    val healthColor = when {
        currentSample.isContact && currentSample.toolKind == StylusToolKind.STYLUS -> secondary
        currentSample.isHovering -> primary
        healthScore >= 85 -> secondary
        healthScore >= 60 -> primary
        else -> tertiary
    }

    val statusWord = when {
        currentSample.isContact && currentSample.toolKind == StylusToolKind.STYLUS -> "INK ACTIVE • ${currentSample.pressureLevel4096}"
        currentSample.isHovering -> String.format(Locale.US, "EMR HOVER • %.1fmm", currentSample.hoverDistance)
        emfSnapshot.emrCoilLocked -> "EMR COIL LOCKED"
        stylusSeen -> "DIGITIZER ARMED"
        else -> "RADAR SCANNING"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("status_mode_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live EMR Radar & Dual Telemetry Dial Hero
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, healthColor.copy(alpha = 0.78f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                healthColor.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.surface,
                                VioletTilt.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Animated EMR Radar & Tilt-Pressure Dial
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = size.minDimension / 2f - 4.dp.toPx()

                            // Outer Health Ring
                            drawArc(
                                color = outline.copy(alpha = 0.22f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = healthColor,
                                startAngle = -90f,
                                sweepAngle = (healthScore / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Concentric EMR Sonar rings
                            val innerR = maxR - 10.dp.toPx()
                            drawCircle(primary.copy(alpha = 0.20f), radius = innerR, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
                            drawCircle(primary.copy(alpha = 0.16f), radius = innerR * 0.58f, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))

                            // Crosshairs
                            drawLine(outline.copy(alpha = 0.25f), Offset(cx - innerR, cy), Offset(cx + innerR, cy), 1f)
                            drawLine(outline.copy(alpha = 0.25f), Offset(cx, cy - innerR), Offset(cx, cy + innerR), 1f)

                            // Live Radar Sweep Wedge + Arm
                            drawArc(
                                color = healthColor.copy(alpha = 0.20f),
                                startAngle = radarSweepDeg - 42f,
                                sweepAngle = 42f,
                                useCenter = true,
                                topLeft = Offset(cx - innerR, cy - innerR),
                                size = Size(innerR * 2f, innerR * 2f)
                            )
                            val rad = Math.toRadians(radarSweepDeg.toDouble())
                            drawLine(
                                color = healthColor.copy(alpha = 0.8f),
                                start = Offset(cx, cy),
                                end = Offset(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat()),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )

                            // Live Stylus Tilt Azimuth Vector if tilted/active
                            if (currentSample.tiltDeg > 1f || currentSample.isContact || currentSample.isHovering) {
                                val tRad = Math.toRadians(currentSample.orientationDeg.toDouble() - 90.0)
                                val mag = (currentSample.tiltDeg.coerceIn(10f, 90f) / 90f) * innerR
                                val tx = cx + (cos(tRad) * mag).toFloat()
                                val ty = cy + (sin(tRad) * mag).toFloat()
                                drawLine(VioletTilt, Offset(cx, cy), Offset(tx, ty), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                drawCircle(VioletTilt, radius = 3.5.dp.toPx(), center = Offset(tx, ty))
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$healthScore%",
                                style = MonoMetricStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold),
                                color = healthColor
                            )
                            Text(
                                text = "HEALTH",
                                style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "S Pen & System Status",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = primary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onPulseCheck() }
                                    .testTag("status_pulse_check_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Filled.Radar, contentDescription = "Pulse hardware", tint = primary, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "PULSE",
                                        style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                        color = primary
                                    )
                                }
                            }
                        }

                        StatusBadge(text = statusWord, color = healthColor)

                        Text(
                            text = "${deviceProfile.manufacturer} ${deviceProfile.modelName} • ${deviceProfile.matchedGeneration}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Quick 3-Chip live metrics
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniPillMetric("${deviceProfile.measuredRefreshHz.toInt()}Hz", primary)
                            MiniPillMetric(String.format(Locale.US, "%.1fms", latencyMetrics.avgLatencyMs), secondary)
                            MiniPillMetric("${pressureStats.uniqueDiscreteLevels} lvl", VioletTilt)
                        }
                    }
                }
            }
        }

        // 2. Interactive 15-Test Readiness Launchpad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (basicModeEnabled) "5-Test Essential Suite" else "36-Test Diagnostic Suite",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    val baseCompleted = listOf(
                        wizardState.completionPct >= 60f,
                        timedAuditState.finished,
                        palmTestState.isolationScore > 0,
                        nibTiltTestState.sampleCount > 0,
                        burstSpeedTestState.finished
                    ).count { it }
                    val completedCount = if (basicModeEnabled) {
                        baseCompleted
                    } else {
                        baseCompleted + suiteTestsProgress.values.count { it.completed }
                    }
                    val totalTests = if (basicModeEnabled) 5 else 36
                    StatusBadge(
                        text = "$completedCount / $totalTests TESTED",
                        color = if (completedCount == totalTests) secondary else primary
                    )
                }

                // First row keeps the primary existing launcher buttons clearly accessible
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onGoCalibrate,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletTilt),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_go_calibrate_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("1. Calibrate", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onGoAudit,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_go_audit_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("2. 10s Audit", maxLines = 1)
                    }
                }

                // Remaining quick launchpad tiles + View All Tests launcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TestLauncherTile(
                        title = "3. Palm",
                        badge = if (palmTestState.isolationScore > 0) "${palmTestState.isolationScore}%" else "GO",
                        icon = Icons.Filled.PanTool,
                        accent = tertiary,
                        onClick = onGoPalmTest,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_go_palm_button")
                    )
                    TestLauncherTile(
                        title = "4. Nib/Tilt",
                        badge = if (nibTiltTestState.sampleCount > 0) "${nibTiltTestState.nibHealthScore}pt" else "GO",
                        icon = Icons.Filled.Draw,
                        accent = secondary,
                        onClick = onGoNibTiltTest,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_go_nib_button")
                    )
                    TestLauncherTile(
                        title = "5. Burst",
                        badge = if (burstSpeedTestState.finished) "${burstSpeedTestState.speedScore}pt" else "GO",
                        icon = Icons.Filled.Speed,
                        accent = primary,
                        onClick = onGoBurstTest,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_go_burst_button")
                    )
                }

                OutlinedButton(
                    onClick = onOpenAll15TestsTab,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_view_all_15_button")
                ) {
                    Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (basicModeEnabled) "Open All 5 Core Tests" else "Open All 36 Tests Hub (6–36 Included)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (!basicModeEnabled) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, primary.copy(alpha = 0.50f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_v39_quick_launch_card")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pro Labs & 3D Arcade Shortcuts",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        StatusBadge(text = "v3.9 SUITE", color = VioletTilt, compact = true)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TestLauncherTile(
                            title = "Curve LUT",
                            badge = pressureCurveLabel,
                            icon = Icons.Filled.Tune,
                            accent = VioletTilt,
                            onClick = onGoCurveLab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_go_curve_lab_button")
                        )
                        TestLauncherTile(
                            title = "Nib Health",
                            badge = nibWearGrade,
                            icon = Icons.Filled.Draw,
                            accent = secondary,
                            onClick = onGoNibHealth,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_go_nib_health_button")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TestLauncherTile(
                            title = "Magnet Map",
                            badge = magnetRiskLevel,
                            icon = Icons.Filled.Radar,
                            accent = tertiary,
                            onClick = onGoMagnetMap,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_go_magnet_map_button")
                        )
                        TestLauncherTile(
                            title = "3D HQ Race",
                            badge = if (bestCityRaceMs > 0L) String.format(Locale.US, "%.1fs", bestCityRaceMs / 1000.0) else "TOKYO",
                            icon = Icons.Filled.Speed,
                            accent = primary,
                            onClick = onGoCityRace,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_go_city_race_button")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TestLauncherTile(
                            title = "3D Pen",
                            badge = "POSE",
                            icon = Icons.Filled.Draw,
                            accent = VioletTilt,
                            onClick = onGoPen3DArena,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_go_3d_pen_button")
                        )
                        TestLauncherTile(
                            title = "Hz & Jitter",
                            badge = "CADENCE",
                            icon = Icons.Filled.Speed,
                            accent = secondary,
                            onClick = onGoPollingJitter,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_go_polling_jitter_button")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TestLauncherTile(
                            title = "Live Studio",
                            badge = "4 BRUSHES",
                            icon = Icons.Filled.Draw,
                            accent = primary,
                            onClick = onGoLiveStudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_go_studio_button")
                        )
                        TestLauncherTile(
                            title = "Subsys 24",
                            badge = "24 NODES",
                            icon = Icons.Filled.Bolt,
                            accent = tertiary,
                            onClick = onOpenSubsystemHub,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_go_subsys_button")
                        )
                    }
                }
            }
        }

        // 3. Live Dual-Trace Oscilloscope & Interactive Probe Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                1.5.dp,
                if (currentSample.isHovering || currentSample.isContact) secondary else primary.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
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

                    // Streaming Pressure Sparkline (Emerald)
                    val pts = waveformBuffer.takeLast(64)
                    if (pts.size >= 2) {
                        val pPath = Path()
                        pts.forEachIndexed { idx, s ->
                            val px = (idx / (pts.size - 1).toFloat()) * w
                            val py = h - (s.pressure.coerceIn(0f, 1f) * (h * 0.72f)) - h * 0.10f
                            if (idx == 0) pPath.moveTo(px, py) else pPath.lineTo(px, py)
                        }
                        drawPath(pPath, color = secondary.copy(alpha = 0.85f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    }

                    // Streaming EMF Sparkline (Violet)
                    val emfPts = emfSnapshot.historyMagnitudeUt.takeLast(48)
                    if (emfPts.size >= 2) {
                        val minE = emfPts.minOrNull() ?: 0f
                        val maxE = (emfPts.maxOrNull() ?: 1f).coerceAtLeast(minE + 2f)
                        val ePath = Path()
                        emfPts.forEachIndexed { idx, v ->
                            val ex = (idx / (emfPts.size - 1).toFloat()) * w
                            val norm = ((v - minE) / (maxE - minE)).coerceIn(0f, 1f)
                            val ey = h - (norm * h * 0.45f) - h * 0.08f
                            if (idx == 0) ePath.moveTo(ex, ey) else ePath.lineTo(ex, ey)
                        }
                        drawPath(
                            ePath,
                            color = VioletTilt.copy(alpha = 0.75f),
                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                        )
                    }

                    // Live Stylus/Touch Crosshair on Pad
                    if (currentSample.isHovering || currentSample.isContact) {
                        val cx = currentSample.x.coerceIn(0f, w)
                        val cy = currentSample.y.coerceIn(0f, h)
                        val dotColor = if (currentSample.isHovering) primary else secondary
                        drawLine(dotColor.copy(alpha = 0.45f), Offset(cx, 0f), Offset(cx, h), 1.5f)
                        drawLine(dotColor.copy(alpha = 0.45f), Offset(0f, cy), Offset(w, cy), 1.5f)
                        drawCircle(dotColor, radius = (10f + currentSample.pressure * 14f).dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                    }
                }

                // Top corner legend inside probe pad
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge("LIVE PROBE + SPARKLINE", primary)
                    if (emfSnapshot.sensorAvailable) {
                        StatusBadge(String.format(Locale.US, "EMF %.1fµT", emfSnapshot.magnitudeUt), VioletTilt)
                    }
                }

                Text(
                    text = if (currentSample.actionLabel == "IDLE") {
                        "Touch or hover S Pen here to stream Force & EMF waveforms"
                    } else {
                        String.format(
                            Locale.US,
                            "%s • X:%.0f Y:%.0f • %d/4096 • %.0fHz",
                            currentSample.toolKind.displayName,
                            currentSample.x,
                            currentSample.y,
                            currentSample.pressureLevel4096,
                            latencyMetrics.currentSamplingHz
                        )
                    },
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (currentSample.actionLabel == "IDLE") MaterialTheme.colorScheme.onSurfaceVariant else secondary,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("status_probe_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        if (!basicModeEnabled) {
            // 3b. Wacom Digitizer & Subsystem Command Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_wacom_subsystem_strip")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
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
                            Icon(Icons.Filled.DeveloperBoard, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                            Column {
                                Text(
                                    text = if (ipadStylusModeEnabled) "Wacom/AES Subsystem Bridge" else "Wacom W9021 EMR Subsystem",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "ACK #%d • Z=%.2f • Δt %.1fms • %s",
                                        deviceResponseState.deviceAckSeq,
                                        currentSample.hoverDistance,
                                        rawMotionPacket.dtMs,
                                        deviceResponseState.responseStage.take(28)
                                    ),
                                    style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenSubsystemHub,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("status_open_subsys_button")
                        ) {
                            Text(
                                text = "Open Subsys",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        // 3c. Smooth Real-Time Canvas Telemetry Plotter
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("status_realtime_telemetry_card")
        ) {
            RealTimeTelemetryVisualizationCard(
                currentSample = currentSample,
                waveformBuffer = waveformBuffer,
                hoverTrail = hoverTrail,
                latencyMetrics = latencyMetrics,
                title = "Live Testing Session Telemetry",
                compactMode = true
            )
        }

        // 4. Signal-Strength Hardware Pulse Matrix
        Text(
            text = "Hardware Subsystem Signal Bars",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )

        val signalItems = listOf(
            SignalBarItem(
                name = "EMR Digitizer",
                value = if (emfSnapshot.emrCoilLocked) "LOCKED" else if (stylusSeen) "${latencyMetrics.totalSamples} pkts" else "READY",
                bars = if (emfSnapshot.emrCoilLocked) 5 else if (stylusSeen) 4 else if (deviceProfile.stylusDeviceCount > 0) 3 else 1,
                accent = secondary
            ),
            SignalBarItem(
                name = "Force 4096",
                value = "${pressureStats.uniqueDiscreteLevels} lvl",
                bars = when {
                    pressureStats.uniqueDiscreteLevels >= 16 -> 5
                    pressureStats.uniqueDiscreteLevels >= 4 -> 4
                    deviceProfile.hasPressureAxis -> 3
                    else -> 1
                },
                accent = primary
            ),
            SignalBarItem(
                name = "Hover Z & Tilt",
                value = if (currentSample.isHovering) String.format(Locale.US, "%.2fmm", currentSample.hoverDistance) else "${calibrationState.tiltAzimuthCoverageDeg.toInt()}° span",
                bars = when {
                    latencyMetrics.hoverEventsCount > 0 && calibrationState.tiltAzimuthCoverageDeg >= 60f -> 5
                    latencyMetrics.hoverEventsCount > 0 -> 4
                    deviceProfile.hasHoverDistanceAxis -> 3
                    else -> 1
                },
                accent = VioletTilt
            ),
            SignalBarItem(
                name = "Bluetooth / Air",
                value = when {
                    note8ModeEnabled -> "NOTE 8"
                    ipadStylusModeEnabled -> "IPAD HID"
                    bluetoothStatus.bondedStylusDevices.isNotEmpty() -> "BONDED"
                    bluetoothStatus.bluetoothEnabled -> "BT ON"
                    else -> "BT OFF"
                },
                bars = when {
                    bluetoothStatus.bondedStylusDevices.isNotEmpty() -> 5
                    note8ModeEnabled || ipadStylusModeEnabled || bluetoothStatus.bluetoothEnabled -> 4
                    else -> 1
                },
                accent = if (ipadStylusModeEnabled) secondary else tertiary
            ),
            SignalBarItem(
                name = "EMF Coil Mag",
                value = if (emfSnapshot.sensorAvailable) String.format(Locale.US, "%.1fµT", emfSnapshot.magnitudeUt) else "NO MAG",
                bars = if (emfSnapshot.emrCoilLocked) 5 else if (emfSnapshot.sensorAvailable) 4 else 1,
                accent = primary
            ),
            SignalBarItem(
                name = "IMU / Button",
                value = if (airChecklist.sideButtonPrimaryDetected) "BTN HIT" else if (imuSnapshot.sensorsAvailable) "IMU LIVE" else "WAIT",
                bars = if (airChecklist.sideButtonPrimaryDetected) 5 else if (imuSnapshot.sensorsAvailable) 4 else 1,
                accent = if (airChecklist.sideButtonPrimaryDetected) secondary else error
            )
        )

        val visibleSignalItems = if (basicModeEnabled) signalItems.take(4) else signalItems
        visibleSignalItems.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { item ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, item.accent.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.value,
                                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                    color = item.accent,
                                    maxLines = 1
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                for (idx in 1..5) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                if (idx <= item.bars) item.accent else outline.copy(alpha = 0.25f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPillMetric(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun TestLauncherTile(
    title: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                Text(
                    text = badge,
                    style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                    color = accent,
                    maxLines = 1
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class SignalBarItem(
    val name: String,
    val value: String,
    val bars: Int,
    val accent: Color
)
