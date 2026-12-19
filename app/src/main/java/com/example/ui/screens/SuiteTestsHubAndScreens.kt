package com.example.ui.screens

import android.view.MotionEvent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveCalibrationWizardState
import com.example.data.model.BurstSpeedTestState
import com.example.data.model.DynamicSuiteTestProgress
import com.example.data.model.LabWorkspaceMode
import com.example.data.model.LatencyMetrics
import com.example.data.model.NibTiltTestState
import com.example.data.model.PalmRejectionTestState
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SuiteTestCategory
import com.example.data.model.TimedAuditState
import com.example.hardware.SuiteTestCatalog
import com.example.hardware.SuiteTestMeta
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.RealTimeTelemetryVisualizationCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import com.example.ui.viewmodel.HoverPoint
import java.util.Locale
import kotlin.math.min

private data class SuiteCardSummary(
    val score: Int,
    val completed: Boolean,
    val statusText: String
)

/**
 * Bottom-Bar Mode ("30 Tests"): 30-Test Diagnostic Suite Hub & Category Launcher.
 */
@Composable
fun TestsArenaBottomTabScreen(
    wizardState: ActiveCalibrationWizardState,
    timedAuditState: TimedAuditState,
    palmTestState: PalmRejectionTestState,
    nibTiltTestState: NibTiltTestState,
    burstSpeedTestState: BurstSpeedTestState,
    suiteTestsProgress: Map<LabWorkspaceMode, DynamicSuiteTestProgress>,
    onLaunchTestMode: (LabWorkspaceMode) -> Unit,
    basicModeEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var selectedCategory by remember { mutableStateOf(SuiteTestCategory.ALL) }

    fun summaryFor(meta: SuiteTestMeta): SuiteCardSummary = when (meta.mode) {
        LabWorkspaceMode.CALIBRATING -> {
            val pct = wizardState.completionPct.toInt().coerceIn(0, 100)
            val done = pct >= 60
            SuiteCardSummary(pct, done, if (pct > 0) "$pct%" else "READY")
        }
        LabWorkspaceMode.QUICK_AUDIT -> {
            val s = timedAuditState.overallScore
            val done = timedAuditState.finished
            SuiteCardSummary(s, done, if (done) "$s%" else if (timedAuditState.isRunning) "LIVE" else "READY")
        }
        LabWorkspaceMode.PALM_TEST -> {
            val s = palmTestState.isolationScore
            val done = s > 0
            SuiteCardSummary(s, done, if (done) "$s%" else "READY")
        }
        LabWorkspaceMode.NIB_TILT_TEST -> {
            val s = nibTiltTestState.nibHealthScore
            val done = nibTiltTestState.sampleCount > 0
            SuiteCardSummary(s, done, if (done) "$s%" else "READY")
        }
        LabWorkspaceMode.BURST_TEST -> {
            val s = burstSpeedTestState.speedScore
            val done = burstSpeedTestState.finished
            SuiteCardSummary(s, done, if (done) "$s%" else "READY")
        }
        else -> {
            val p = suiteTestsProgress[meta.mode] ?: SuiteTestCatalog.initialProgress(meta.mode)
            SuiteCardSummary(
                score = p.score,
                completed = p.completed,
                statusText = if (p.sampleCount > 0) "${p.score}%" else "READY"
            )
        }
    }

    val visibleSuiteTests = if (basicModeEnabled) {
        SuiteTestCatalog.allTests.take(5)
    } else {
        SuiteTestCatalog.allTests
    }
    val totalSuiteCount = visibleSuiteTests.size.coerceAtLeast(1)
    val allSummaries = visibleSuiteTests.map { it to summaryFor(it) }
    val doneCount = allSummaries.count { it.second.completed }
    val activeScores = allSummaries.filter { it.second.score > 0 }.map { it.second.score }
    val avgScore = if (activeScores.isEmpty()) 0 else activeScores.average().toInt()
    val nextUntested = allSummaries.firstOrNull { !it.second.completed }?.first?.mode ?: LabWorkspaceMode.CALIBRATING

    val filtered = if (basicModeEnabled || selectedCategory == SuiteTestCategory.ALL) {
        allSummaries
    } else {
        allSummaries.filter { it.first.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tests_arena_screen"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, primary.copy(alpha = 0.72f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    primary.copy(alpha = 0.14f),
                                    MaterialTheme.colorScheme.surface,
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (basicModeEnabled) "5-Test Essential Suite" else "36-Test Diagnostic Suite",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (basicModeEnabled) {
                                    "Simple S Pen checks: calibration, audit, palm, tilt & speed"
                                } else {
                                    "Hardware, digitizer, FFT/ENOB, Poincaré, 24-sector tilt & physics impulse"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusBadge(
                            text = "$doneCount / $totalSuiteCount DONE",
                            color = if (doneCount == totalSuiteCount) secondary else primary
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (doneCount / totalSuiteCount.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (doneCount == totalSuiteCount) secondary else primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeScores.isEmpty()) "TAP ANY CARD BELOW TO START"
                            else "AVG SUITE SCORE: $avgScore% • ${activeScores.size}/$totalSuiteCount SCORED",
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (activeScores.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else secondary
                        )
                        Button(
                            onClick = { onLaunchTestMode(nextUntested) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("suite_launch_next_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (doneCount >= totalSuiteCount) "Re-Run #1" else "Next Test",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        if (!basicModeEnabled) {
            // Quick Launcher to 100 Super-Little Micro-Tests Matrix
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = secondary.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onLaunchTestMode(LabWorkspaceMode.MICRO_100_SUITE) }
                        .testTag("suite_open_micro_100_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "100 Super-Little Micro-Tests Matrix",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = secondary
                            )
                            Text(
                                text = "10×10 LED Hardware Matrix (μT-001..100 across Force, Hover, Tilt, Heatmap & CRC)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open 100 Micro-Tests",
                            tint = secondary
                        )
                    }
                }
            }

            // Quick Launcher to iPad Pencil Pro & M2/M4 Hover Testing Mode
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VioletTilt.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onLaunchTestMode(LabWorkspaceMode.IPAD_PENCIL_PRO_LAB) }
                        .testTag("suite_open_ipad_pro_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "iPad Pencil Pro & M2/M4 Hover Lab",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = VioletTilt
                            )
                            Text(
                                text = "Hover Distance Preview, Squeeze/Barrel Roll/Double-Tap, Haptic & Predicted Overlay",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open iPad Pencil Pro Lab",
                            tint = VioletTilt
                        )
                    }
                }
            }

            // Quick Launchers for v3.8 Quantum DSP/FFT, Physics Ink, and 3D Gimbal Labs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchTestMode(LabWorkspaceMode.QUANTUM_FFT_LAB) }
                            .testTag("suite_open_fft_lab_button")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "DSP / FFT",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                                maxLines = 1
                            )
                            Text(
                                text = "16-bin Hann + ENOB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = secondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchTestMode(LabWorkspaceMode.PHYSICS_VECTOR_LAB) }
                            .testTag("suite_open_physics_lab_button")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "Physics Ink",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = secondary,
                                maxLines = 1
                            )
                            Text(
                                text = "Force N & Vectors",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tertiary.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, tertiary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchTestMode(LabWorkspaceMode.PARALLAX_OPTICS_LAB) }
                            .testTag("suite_open_parallax_lab_button")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "3D Gimbal",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = tertiary,
                                maxLines = 1
                            )
                            Text(
                                text = "Parallax & 24° Rose",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Quick Launchers for v3.9 Pressure Curve, Nib Health, and Magnet Interference Mapper
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchTestMode(LabWorkspaceMode.PRESSURE_CURVE_LAB) }
                            .testTag("suite_open_pressure_curve_button")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "Curve LUT",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                                maxLines = 1
                            )
                            Text(
                                text = "Bezier Ink Sandbox",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = secondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchTestMode(LabWorkspaceMode.NIB_HEALTH_LAB) }
                            .testTag("suite_open_nib_health_button")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "Nib Health",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = secondary,
                                maxLines = 1
                            )
                            Text(
                                text = "Skips, IAF & Wear",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tertiary.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, tertiary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchTestMode(LabWorkspaceMode.MAGNET_INTERFERENCE_MAPPER) }
                            .testTag("suite_open_magnet_map_button")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "Magnet Map",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = tertiary,
                                maxLines = 1
                            )
                            Text(
                                text = "6×8 Case EMR Warp",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Category Filter Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SuiteTestCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        val chipAccent = when (cat) {
                            SuiteTestCategory.ALL -> primary
                            SuiteTestCategory.PRECISION -> VioletTilt
                            SuiteTestCategory.SPEED -> secondary
                            SuiteTestCategory.HARDWARE -> tertiary
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) chipAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 1.dp,
                                color = if (selected) chipAccent else outline.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedCategory = cat }
                                .testTag("suite_filter_${cat.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) chipAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.first.mode.name }) { (meta, summary) ->
            val catColor = when (meta.category) {
                SuiteTestCategory.PRECISION -> VioletTilt
                SuiteTestCategory.SPEED -> secondary
                SuiteTestCategory.HARDWARE -> tertiary
                SuiteTestCategory.ALL -> primary
            }
            val borderCol = if (summary.completed) secondary.copy(alpha = 0.8f) else catColor.copy(alpha = 0.45f)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, borderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onLaunchTestMode(meta.mode) }
                    .testTag("suite_card_${meta.mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (summary.completed) secondary.copy(alpha = 0.18f) else catColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (summary.completed) secondary else catColor.copy(alpha = 0.6f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (summary.completed) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "${meta.number}",
                                    style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold),
                                    color = catColor
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${meta.number}. ${meta.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = meta.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    StatusBadge(
                        text = summary.statusText,
                        color = if (summary.completed) secondary else catColor
                    )

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open ${meta.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Interactive Arena Screen for Diagnostic Tests #6 through #15.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DynamicSuiteTestScreen(
    mode: LabWorkspaceMode,
    progress: DynamicSuiteTestProgress,
    currentSample: StylusTelemetrySample,
    waveformBuffer: List<StylusTelemetrySample> = emptyList(),
    hoverTrail: List<HoverPoint> = emptyList(),
    latencyMetrics: LatencyMetrics = LatencyMetrics(),
    onMotionEvent: (width: Float, height: Float, event: MotionEvent) -> Unit,
    onResetTest: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val meta = remember(mode) { SuiteTestCatalog.metaFor(mode) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val accentColor = when (meta.category) {
        SuiteTestCategory.PRECISION -> VioletTilt
        SuiteTestCategory.SPEED -> secondary
        SuiteTestCategory.HARDWARE -> tertiary
        SuiteTestCategory.ALL -> primary
    }

    var padW by remember(mode) { mutableFloatStateOf(0f) }
    var padH by remember(mode) { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("suite_test_screen_${mode.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.8f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(accentColor.copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${meta.number}. ${meta.title}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusBadge(
                        text = if (progress.completed) "PASS ${progress.score}%" else "${progress.score}%",
                        color = if (progress.completed) secondary else accentColor
                    )
                }
                Text(
                    text = meta.instructions,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = progress.verdict,
                    style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = if (progress.completed) secondary else accentColor
                )
                LinearProgressIndicator(
                    progress = { (progress.score / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (progress.completed) secondary else accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData(progress.metric1Label, progress.metric1Value, accentColor),
                CockpitCellData(progress.metric2Label, progress.metric2Value, primary),
                CockpitCellData(progress.metric3Label, progress.metric3Value, secondary),
                CockpitCellData(progress.metric4Label, progress.metric4Value, tertiary)
            ),
            accentColor = accentColor,
            shape = RoundedCornerShape(6.dp)
        )

        // Tailored Interactive Canvas Pad for Each Test (#6 through #15)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bgColor,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.78f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { sz ->
                        padW = sz.width.toFloat()
                        padH = sz.height.toFloat()
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 28.dp.toPx()
                    var gx = step
                    while (gx < w) {
                        drawLine(outline.copy(alpha = 0.13f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += step
                    }
                    var gy = step
                    while (gy < h) {
                        drawLine(outline.copy(alpha = 0.13f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += step
                    }

                    when (mode) {
                        LabWorkspaceMode.HOVER_HEIGHT_TEST -> {
                            val bands = 8
                            val bandW = (w - 36.dp.toPx()) / bands
                            for (b in 0 until bands) {
                                val bx = 18.dp.toPx() + b * bandW
                                val hit = b in progress.hitZones
                                val barH = h * (0.18f + b * 0.085f)
                                drawRoundRect(
                                    color = if (hit) tertiary.copy(alpha = 0.65f) else outline.copy(alpha = 0.18f),
                                    topLeft = Offset(bx, h - barH - 18.dp.toPx()),
                                    size = Size((bandW - 6.dp.toPx()).coerceAtLeast(4f), barH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }

                        LabWorkspaceMode.EDGE_BEZEL_TEST -> {
                            val padMargin = 10.dp.toPx()
                            val zones = listOf(
                                Offset(0.10f * w, 0.14f * h),
                                Offset(0.90f * w, 0.14f * h),
                                Offset(0.10f * w, 0.86f * h),
                                Offset(0.90f * w, 0.86f * h),
                                Offset(0.35f * w, 0.10f * h),
                                Offset(0.65f * w, 0.10f * h),
                                Offset(0.35f * w, 0.90f * h),
                                Offset(0.65f * w, 0.90f * h),
                                Offset(0.08f * w, 0.36f * h),
                                Offset(0.08f * w, 0.64f * h),
                                Offset(0.92f * w, 0.36f * h),
                                Offset(0.92f * w, 0.64f * h)
                            )
                            drawRect(
                                color = VioletTilt.copy(alpha = 0.35f),
                                topLeft = Offset(padMargin, padMargin),
                                size = Size(w - padMargin * 2, h - padMargin * 2),
                                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)))
                            )
                            zones.forEachIndexed { idx, pt ->
                                val hit = idx in progress.hitZones
                                drawCircle(
                                    color = if (hit) secondary else outline.copy(alpha = 0.3f),
                                    radius = 9.dp.toPx(),
                                    center = pt,
                                    style = if (hit) Stroke(0f) else Stroke(1.5.dp.toPx())
                                )
                                if (hit) {
                                    drawCircle(secondary.copy(alpha = 0.78f), radius = 9.dp.toPx(), center = pt)
                                }
                            }
                        }

                        LabWorkspaceMode.STAIRCASE_FORCE_TEST -> {
                            val count = 16
                            val barH = (h - 32.dp.toPx()) / count
                            for (i in 0 until count) {
                                val lit = i in progress.hitZones
                                val y = h - 16.dp.toPx() - (i + 1) * barH
                                val barW = (w * 0.80f) * ((i + 1) / count.toFloat())
                                drawRoundRect(
                                    color = if (lit) VioletTilt.copy(alpha = 0.78f) else outline.copy(alpha = 0.16f),
                                    topLeft = Offset(w * 0.10f, y),
                                    size = Size(barW, (barH - 3f).coerceAtLeast(3f)),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                            }
                        }

                        LabWorkspaceMode.CIRCLE_TRACER_TEST -> {
                            val cx = w / 2f
                            val cy = h / 2f
                            val ringR = min(w, h) * 0.34f
                            for (sec in 0 until 12) {
                                val hit = sec in progress.hitZones
                                drawArc(
                                    color = if (hit) secondary else outline.copy(alpha = 0.28f),
                                    startAngle = sec * 30f,
                                    sweepAngle = 26f,
                                    useCenter = false,
                                    topLeft = Offset(cx - ringR, cy - ringR),
                                    size = Size(ringR * 2f, ringR * 2f),
                                    style = Stroke(width = if (hit) 7.dp.toPx() else 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            drawCircle(
                                color = VioletTilt.copy(alpha = 0.35f),
                                radius = ringR * 0.5f,
                                center = Offset(cx, cy),
                                style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                            )
                        }

                        LabWorkspaceMode.ERASER_BUTTON_TEST -> {
                            val labels = 5
                            val r = 18.dp.toPx()
                            val gap = w / (labels + 1)
                            for (idx in 0 until labels) {
                                val cx = gap * (idx + 1)
                                val cy = h * 0.5f
                                val hit = idx in progress.hitZones
                                drawCircle(
                                    color = if (hit) secondary.copy(alpha = 0.28f) else outline.copy(alpha = 0.15f),
                                    radius = r,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = if (hit) secondary else tertiary.copy(alpha = 0.7f),
                                    radius = r,
                                    center = Offset(cx, cy),
                                    style = Stroke(2.dp.toPx())
                                )
                            }
                        }

                        LabWorkspaceMode.CORNER_MICRO_TAP_TEST -> {
                            val dots = listOf(
                                0.15f to 0.20f, 0.50f to 0.20f, 0.85f to 0.20f,
                                0.15f to 0.50f, 0.85f to 0.50f,
                                0.15f to 0.80f, 0.50f to 0.80f, 0.85f to 0.80f
                            )
                            dots.forEachIndexed { idx, (nx, ny) ->
                                val hit = idx in progress.hitZones
                                val pt = Offset(nx * w, ny * h)
                                drawCircle(
                                    color = if (hit) secondary.copy(alpha = 0.3f) else VioletTilt.copy(alpha = 0.18f),
                                    radius = 16.dp.toPx(),
                                    center = pt
                                )
                                drawCircle(
                                    color = if (hit) secondary else VioletTilt,
                                    radius = 16.dp.toPx(),
                                    center = pt,
                                    style = Stroke(2.dp.toPx())
                                )
                                drawCircle(if (hit) secondary else primary, radius = 3.5.dp.toPx(), center = pt)
                            }
                        }

                        LabWorkspaceMode.EMF_COIL_MAP_TEST -> {
                            val qw = w / 2f
                            val qh = h / 2f
                            for (q in 0 until 4) {
                                val qx = if (q % 2 == 1) qw else 0f
                                val qy = if (q >= 2) qh else 0f
                                val hit = q in progress.hitZones
                                drawRect(
                                    color = if (hit) secondary.copy(alpha = 0.18f) else Color.Transparent,
                                    topLeft = Offset(qx + 4f, qy + 4f),
                                    size = Size(qw - 8f, qh - 8f)
                                )
                                drawRect(
                                    color = if (hit) secondary else outline.copy(alpha = 0.35f),
                                    topLeft = Offset(qx + 4f, qy + 4f),
                                    size = Size(qw - 8f, qh - 8f),
                                    style = Stroke(1.5.dp.toPx())
                                )
                            }
                        }

                        LabWorkspaceMode.NOTE_EDGE_CORNER_GRID_TEST -> {
                            val cols = 4
                            val rows = 4
                            val cellW = w / cols
                            val cellH = h / rows
                            for (r in 0 until rows) {
                                for (c in 0 until cols) {
                                    val idx = r * cols + c
                                    val hit = idx in progress.hitZones
                                    val isBezel = c == 0 || c == 3 || r == 0 || r == 3
                                    drawRect(
                                        color = when {
                                            hit -> secondary.copy(alpha = 0.28f)
                                            isBezel -> VioletTilt.copy(alpha = 0.12f)
                                            else -> Color.Transparent
                                        },
                                        topLeft = Offset(c * cellW + 2f, r * cellH + 2f),
                                        size = Size(cellW - 4f, cellH - 4f)
                                    )
                                    drawRect(
                                        color = if (hit) secondary else if (isBezel) VioletTilt.copy(alpha = 0.55f) else outline.copy(alpha = 0.3f),
                                        topLeft = Offset(c * cellW + 2f, r * cellH + 2f),
                                        size = Size(cellW - 4f, cellH - 4f),
                                        style = Stroke(1.5.dp.toPx())
                                    )
                                }
                            }
                        }

                        LabWorkspaceMode.MAGNET_INTERFERENCE_TEST -> {
                            val cx = w * 0.5f
                            val cy = h * 0.5f
                            listOf(0.18f, 0.30f, 0.42f).forEach { mult ->
                                drawCircle(
                                    color = tertiary.copy(alpha = 0.42f),
                                    radius = min(w, h) * mult,
                                    center = Offset(cx, cy),
                                    style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                                )
                            }
                            for (q in 0 until 4) {
                                if (q in progress.hitZones) {
                                    drawRect(
                                        color = secondary.copy(alpha = 0.14f),
                                        topLeft = Offset(q * (w / 4f), 0f),
                                        size = Size(w / 4f, h)
                                    )
                                }
                            }
                        }

                        LabWorkspaceMode.SCREEN_PROTECTOR_TEST -> {
                            val layers = 3
                            for (l in 0 until layers) {
                                val topY = h * (0.20f + l * 0.24f)
                                drawRoundRect(
                                    color = primary.copy(alpha = 0.16f + l * 0.08f),
                                    topLeft = Offset(w * 0.08f, topY),
                                    size = Size(w * 0.84f, h * 0.16f),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }

                        LabWorkspaceMode.DIAGONAL_LINEARITY_TEST -> {
                            drawLine(
                                color = VioletTilt.copy(alpha = 0.55f),
                                start = Offset(0f, 0f),
                                end = Offset(w, h),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                            )
                            drawLine(
                                color = VioletTilt.copy(alpha = 0.55f),
                                start = Offset(w, 0f),
                                end = Offset(0f, h),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                            )
                        }

                        LabWorkspaceMode.CORNER_FLICK_TIMING_TEST -> {
                            val corners = listOf(
                                Offset(w * 0.12f, h * 0.18f),
                                Offset(w * 0.88f, h * 0.18f),
                                Offset(w * 0.12f, h * 0.82f),
                                Offset(w * 0.88f, h * 0.82f)
                            )
                            corners.forEachIndexed { idx, c ->
                                val hit = idx in progress.hitZones
                                drawCircle(
                                    color = if (hit) secondary else tertiary,
                                    radius = 18.dp.toPx(),
                                    center = c,
                                    style = Stroke(2.dp.toPx())
                                )
                                if (hit) {
                                    drawCircle(secondary.copy(alpha = 0.35f), radius = 18.dp.toPx(), center = c)
                                }
                            }
                        }

                        LabWorkspaceMode.AZIMUTH_24_SECTOR_TEST -> {
                            val cx = w / 2f
                            val cy = h / 2f
                            val ringR = min(w, h) * 0.36f
                            for (sec in 0 until 24) {
                                val hit = sec in progress.hitZones
                                drawArc(
                                    color = if (hit) secondary else outline.copy(alpha = 0.25f),
                                    startAngle = sec * 15f - 90f,
                                    sweepAngle = 12f,
                                    useCenter = false,
                                    topLeft = Offset(cx - ringR, cy - ringR),
                                    size = Size(ringR * 2f, ringR * 2f),
                                    style = Stroke(width = if (hit) 8.dp.toPx() else 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }

                        LabWorkspaceMode.MICRO_SPIRAL_TEST -> {
                            val cx = w / 2f
                            val cy = h / 2f
                            val maxR = min(w, h) * 0.42f
                            for (ring in 0 until 8) {
                                val frac = (ring + 1) / 8f
                                val hit = ring in progress.hitZones
                                drawCircle(
                                    color = if (hit) secondary else VioletTilt.copy(alpha = 0.35f),
                                    radius = maxR * frac,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = if (hit) 3.dp.toPx() else 1.2.dp.toPx())
                                )
                            }
                        }

                        LabWorkspaceMode.FFT_SPECTRUM_TEST -> {
                            val count = 16
                            val barW = (w * 0.84f) / count
                            for (b in 0 until count) {
                                val hit = b in progress.hitZones
                                val barH = h * (0.20f + (b / 15f) * 0.55f)
                                drawRoundRect(
                                    color = if (hit) secondary.copy(alpha = 0.85f) else outline.copy(alpha = 0.20f),
                                    topLeft = Offset(w * 0.08f + b * barW + 2f, h * 0.85f - barH),
                                    size = Size((barW - 4f).coerceAtLeast(3f), barH),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                        }

                        LabWorkspaceMode.POINCARE_JITTER_TEST -> {
                            drawLine(
                                color = VioletTilt.copy(alpha = 0.5f),
                                start = Offset(w * 0.1f, h * 0.9f),
                                end = Offset(w * 0.9f, h * 0.1f),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )
                            drawCircle(
                                color = secondary.copy(alpha = 0.32f),
                                radius = min(w, h) * 0.18f,
                                center = Offset(w * 0.5f, h * 0.5f),
                                style = Stroke(1.8.dp.toPx())
                            )
                        }

                        LabWorkspaceMode.FORCE_IMPULSE_TEST,
                        LabWorkspaceMode.EMR_HARMONIC_DRIFT_TEST -> {
                            val wavePath = Path()
                            val steps = 36
                            for (i in 0..steps) {
                                val px = (i / steps.toFloat()) * w
                                val py = h * 0.5f + kotlin.math.sin(i * 0.45f) * (h * 0.24f)
                                if (i == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
                            }
                            drawPath(
                                path = wavePath,
                                color = accentColor.copy(alpha = 0.45f),
                                style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f)))
                            )
                        }

                        else -> {
                            drawLine(accentColor.copy(alpha = 0.25f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.5f)
                            drawLine(accentColor.copy(alpha = 0.25f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1.5f)
                        }
                    }

                    // Live ink/hover trail overlay (and predicted lookahead trail for prediction/smoothness tests)
                    val trail = progress.recentTrail
                    if (trail.size >= 2) {
                        val path = Path()
                        trail.forEachIndexed { i, pt ->
                            val px = pt.normX * w
                            val py = pt.normY * h
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(path, color = accentColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

                        if (mode == LabWorkspaceMode.PREDICTION_ACCURACY_TEST || mode == LabWorkspaceMode.TRAJECTORY_SMOOTHNESS_TEST) {
                            val pPrev = trail[trail.lastIndex - 1]
                            val pLast = trail.last()
                            val predX = (pLast.normX + (pLast.normX - pPrev.normX) * 1.6f).coerceIn(0f, 1f) * w
                            val predY = (pLast.normY + (pLast.normY - pPrev.normY) * 1.6f).coerceIn(0f, 1f) * h
                            drawLine(
                                color = VioletTilt,
                                start = Offset(pLast.normX * w, pLast.normY * h),
                                end = Offset(predX, predY),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                            )
                            drawCircle(VioletTilt, radius = 6.dp.toPx(), center = Offset(predX, predY))
                        }
                    }

                    // Active live cursor crosshair
                    if (currentSample.isHovering || currentSample.isContact) {
                        val cx = currentSample.x.coerceIn(0f, w)
                        val cy = currentSample.y.coerceIn(0f, h)
                        drawCircle(
                            color = if (currentSample.isHovering) primary else secondary,
                            radius = (9f + currentSample.pressure * 10f).dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(2.dp.toPx())
                        )
                    }
                }

                Text(
                    text = if (progress.sampleCount == 0) {
                        "TEST ${meta.number} PAD — Touch or hover S Pen here"
                    } else {
                        String.format(
                            Locale.US,
                            "TEST #%d • %d pkts • %s: %s",
                            meta.number,
                            progress.sampleCount,
                            progress.metric1Label,
                            progress.metric1Value
                        )
                    },
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (progress.sampleCount == 0) MaterialTheme.colorScheme.onSurfaceVariant else accentColor,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("suite_test_pad"),
                    onMotionEvent = { ev -> onMotionEvent(padW, padH, ev) }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("suite_realtime_telemetry_card")
        ) {
            RealTimeTelemetryVisualizationCard(
                currentSample = currentSample,
                waveformBuffer = waveformBuffer,
                hoverTrail = hoverTrail,
                latencyMetrics = latencyMetrics,
                title = "Live S-Pen Telemetry Plot",
                compactMode = true
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onResetTest,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("suite_test_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset Test")
            }
            Button(
                onClick = onSaveReport,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.testTag("suite_test_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Report")
            }
        }
    }
}
