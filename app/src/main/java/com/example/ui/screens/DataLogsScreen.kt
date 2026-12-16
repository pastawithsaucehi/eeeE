package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TestSessionEntity
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SuperComplexTelemetryState
import com.example.data.model.UiLayoutStyle
import com.example.hardware.ReportExporter
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ComplexEngineerFooterStrip
import com.example.ui.components.DataLogsComparisonChartCard
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.SuperComplexCommandBanner
import com.example.ui.components.modePanelAccentColor
import com.example.ui.components.modePanelShape
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

private enum class LogSortOrder(val label: String) {
    NEWEST("Newest"),
    FASTEST_LATENCY("Fastest Lat"),
    PEAK_FORCE("Peak Levels"),
    HIGHEST_HZ("Peak Hz")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DataLogsScreen(
    sessions: List<TestSessionEntity>,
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
    onQuickSaveSnapshot: () -> Unit,
    onOpenSessionPdf: (TestSessionEntity) -> Unit,
    onOpenSessionPng: (TestSessionEntity) -> Unit,
    onSaveSessionPdf: (TestSessionEntity) -> Unit,
    onSaveSessionPng: (TestSessionEntity) -> Unit,
    onShareSessionPdf: (TestSessionEntity) -> Unit,
    onShareSessionPng: (TestSessionEntity) -> Unit,
    onSaveAllPdf: (List<TestSessionEntity>) -> Unit,
    onSaveAllPng: (List<TestSessionEntity>) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onClearAllSessions: () -> Unit,
    onDecodeSamples: (String) -> List<StylusTelemetrySample> = { emptyList() },
    liveWaveform: List<StylusTelemetrySample> = emptyList(),
    liveLatency: LatencyMetrics = LatencyMetrics(),
    livePressureStats: PressureAnalysisStats = PressureAnalysisStats(),
    modifier: Modifier = Modifier
) {
    var inspectedSession by remember { mutableStateOf<TestSessionEntity?>(null) }
    var previewReportSession by remember { mutableStateOf<TestSessionEntity?>(null) }
    var sortOrder by remember { mutableStateOf(LogSortOrder.NEWEST) }
    val dateFmt = remember { SimpleDateFormat("MMM dd, HH:mm:ss", Locale.US) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val compactHud = uiLayoutStyle == UiLayoutStyle.COMPACT_HUD
    val engineerSplit = uiLayoutStyle == UiLayoutStyle.ENGINEER_SPLIT
    val isAdvancedMode = complexTestingEnabled || superComplexModeEnabled || haymanModeEnabled || calibrationModeEnabled
    val panelShape = modePanelShape(complexTestingEnabled, superComplexModeEnabled, haymanModeEnabled, calibrationModeEnabled)
    val panelAccent = modePanelAccentColor(
        complexTestingEnabled = complexTestingEnabled,
        superComplexModeEnabled = superComplexModeEnabled,
        haymanModeEnabled = haymanModeEnabled,
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        error = MaterialTheme.colorScheme.error,
        outline = outline,
        calibrationModeEnabled = calibrationModeEnabled
    )

    val sortedSessions = remember(sessions, sortOrder) {
        when (sortOrder) {
            LogSortOrder.NEWEST -> sessions.sortedByDescending { it.startedAtMs }
            LogSortOrder.FASTEST_LATENCY -> sessions.sortedBy { it.avgLatencyMs }
            LogSortOrder.PEAK_FORCE -> sessions.sortedByDescending { it.uniquePressureLevels }
            LogSortOrder.HIGHEST_HZ -> sessions.sortedByDescending { it.peakSamplingHz }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("logs_lazy_list"),
        contentPadding = PaddingValues(if (compactHud) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactHud) 8.dp else 10.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(if (compactHud) 4.dp else 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Data Logs & Report Export",
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusBadge(
                            text = "${sessions.size} RUNS",
                            color = if (sessions.isNotEmpty()) secondary else primary,
                            compact = true
                        )
                        if (haymanModeEnabled) {
                            StatusBadge(
                                text = if (haymanState.legacyAndroid8To11Mode) "HAYMAN 8–11" else "HAYMAN",
                                color = MaterialTheme.colorScheme.error,
                                compact = true
                            )
                        } else if (superComplexModeEnabled) {
                            StatusBadge(text = "SUPER LOGS", color = tertiary, compact = true)
                        } else if (calibrationModeEnabled) {
                            StatusBadge(text = "CAL PRO", color = VioletTilt, compact = true)
                        } else if (complexTestingEnabled) {
                            StatusBadge(text = "COMPLEX", color = secondary, compact = true)
                        }
                    }
                }
            }
        }

        if (superComplexModeEnabled) {
            item(key = "super_banner") {
                SuperComplexCommandBanner(
                    state = superComplexState,
                    emfSnapshot = emfSnapshot,
                    imuSnapshot = imuSnapshot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("logs_super_banner")
                )
            }
        } else if (complexTestingEnabled || engineerSplit || haymanModeEnabled) {
            item(key = "complex_banner") {
                ComplexEngineerFooterStrip(
                    emfSnapshot = emfSnapshot,
                    imuSnapshot = imuSnapshot,
                    rawPacket = rawMotionPacket,
                    modifier = Modifier.testTag("logs_complex_banner")
                )
            }
        }

        // Always-Visible Live Buffer Staging Studio + Instant Waveform Preview
        item(key = "live_buffer_studio") {
            Surface(
                shape = panelShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.4.dp, primary.copy(alpha = 0.72f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("logs_live_buffer_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    primary.copy(alpha = 0.12f),
                                    MaterialTheme.colorScheme.surface,
                                    VioletTilt.copy(alpha = 0.08f)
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
                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                            Text(
                                text = "Live Telemetry Staging Buffer",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (liveWaveform.isEmpty()) "Draw or hover in Canvas/Sensors to fill buffer"
                                else "Ready to snapshot ${liveWaveform.size} live stylus frames to vault",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusBadge(
                            text = if (liveWaveform.isEmpty()) "IDLE" else "${liveWaveform.size} PTS",
                            color = if (liveWaveform.isEmpty()) outline else secondary,
                            compact = true
                        )
                    }

                    // Dual-Trace Live Staging Sparkline (Force + Latency Jitter)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            drawLine(outline.copy(alpha = 0.2f), Offset(0f, h / 2f), Offset(w, h / 2f), 1f)
                            val pts = liveWaveform.takeLast(80)
                            if (pts.size >= 2) {
                                val pPath = Path()
                                val lPath = Path()
                                pts.forEachIndexed { idx, s ->
                                    val x = (idx.toFloat() / max(1, pts.size - 1)) * w
                                    val py = h - s.pressure.coerceIn(0f, 1f) * (h - 8f) - 4f
                                    val ly = h - (s.inputLatencyMs / 25f).toFloat().coerceIn(0f, 1f) * (h - 8f) - 4f
                                    if (idx == 0) {
                                        pPath.moveTo(x, py)
                                        lPath.moveTo(x, ly)
                                    } else {
                                        pPath.lineTo(x, py)
                                        lPath.lineTo(x, ly)
                                    }
                                }
                                drawPath(pPath, secondary, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                                drawPath(lPath, primary, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                        if (liveWaveform.isEmpty()) {
                            Text(
                                text = "Awaiting S Pen Telemetry Waveform...",
                                style = MonoMetricStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }

                    ModeTelemetryMatrixRow(
                        cells = listOf(
                            CockpitCellData("AVG LAT", String.format(Locale.US, "%.1fms", liveLatency.avgLatencyMs), primary),
                            CockpitCellData("POLL HZ", String.format(Locale.US, "%.0fHz", liveLatency.currentSamplingHz), secondary),
                            CockpitCellData("PEAK P", "${(livePressureStats.maxPressure * 4096f).toInt().coerceIn(0, 4096)}/4K", VioletTilt),
                            CockpitCellData("STEPS", "${livePressureStats.uniqueDiscreteLevels}", tertiary)
                        ),
                        accentColor = primary,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        }

        if (isAdvancedMode) {
            item(key = "benchmark_matrix") {
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("RUNS", "${sessions.size}", primary),
                        CockpitCellData(
                            "BEST LAT",
                            if (sessions.isEmpty()) "—" else String.format(Locale.US, "%.1fms", sessions.minOf { it.avgLatencyMs }),
                            secondary
                        ),
                        CockpitCellData(
                            "PEAK HZ",
                            if (sessions.isEmpty()) "—" else String.format(Locale.US, "%.0fHz", sessions.maxOf { it.peakSamplingHz }),
                            tertiary
                        ),
                        CockpitCellData(
                            "PEAK LVL",
                            if (sessions.isEmpty()) "—" else "${sessions.maxOf { it.uniquePressureLevels }}",
                            panelAccent
                        )
                    ),
                    accentColor = panelAccent,
                    shape = panelShape,
                    modifier = Modifier.testTag("logs_mode_telemetry_matrix")
                )
            }

            item(key = "comparison_chart") {
                DataLogsComparisonChartCard(
                    sessions = sessions,
                    superComplexModeEnabled = superComplexModeEnabled,
                    modifier = Modifier.testTag("logs_comparison_chart")
                )
            }
        } else if (sessions.isNotEmpty()) {
            item(key = "vault_summary_chart") {
                DataLogsComparisonChartCard(
                    sessions = sessions,
                    superComplexModeEnabled = false,
                    modifier = Modifier.testTag("logs_comparison_chart")
                )
            }
        }

        item(key = "batch_actions") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onQuickSaveSnapshot,
                    shape = panelShape,
                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                    modifier = Modifier.testTag("logs_save_snapshot_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = "Save current telemetry snapshot", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Live Buffer")
                }

                if (sessions.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { onSaveAllPdf(sessions) },
                        shape = panelShape,
                        modifier = Modifier.testTag("export_all_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Save all sessions as PDF", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("All PDF")
                    }

                    OutlinedButton(
                        onClick = { onSaveAllPng(sessions) },
                        shape = panelShape,
                        modifier = Modifier.testTag("export_all_png_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = "Save all sessions as PNG", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("All PNG")
                    }

                    OutlinedButton(
                        onClick = onClearAllSessions,
                        shape = panelShape,
                        modifier = Modifier.testTag("clear_all_logs_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear all logs", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }
        }

        if (sessions.isNotEmpty()) {
            item(key = "sort_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("logs_sort_filter_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LogSortOrder.entries.forEach { order ->
                        val active = sortOrder == order
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (active) 1.4.dp else 1.dp,
                                color = if (active) primary else outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { sortOrder = order }
                                .testTag("logs_sort_${order.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = order.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        if (sessions.isEmpty()) {
            item(key = "empty_state") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isAdvancedMode) 136.dp else 172.dp),
                    shape = panelShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.3.dp,
                        color = panelAccent.copy(alpha = 0.65f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(panelAccent.copy(alpha = 0.05f))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Assessment,
                            contentDescription = null,
                            tint = panelAccent,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No Saved Diagnostic Sessions Yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Draw or hover on Canvas, Sensors, or Arcade — then tap \"Save Live Buffer\" above to generate a waveform card & PDF/PNG report.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(sortedSessions, key = { it.id }) { session ->
                val decoded = remember(session.id, session.samplesJson) { onDecodeSamples(session.samplesJson) }
                val gradeAndColor: Pair<String, Color> = remember(session.id) {
                    val score = (if (session.avgLatencyMs <= 6.0) 35 else if (session.avgLatencyMs <= 12.0) 24 else 12) +
                        (if (session.avgSamplingHz >= 180.0) 35 else if (session.avgSamplingHz >= 90.0) 24 else 12) +
                        (if (session.uniquePressureLevels >= 512) 30 else if (session.uniquePressureLevels >= 64) 20 else 10)
                    when {
                        score >= 85 -> "GRADE S" to secondary
                        score >= 65 -> "GRADE A" to primary
                        else -> "GRADE B" to tertiary
                    }
                }
                Surface(
                    onClick = { inspectedSession = session },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_card_${session.id}"),
                    shape = panelShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isAdvancedMode) 1.5.dp else 1.2.dp,
                        color = gradeAndColor.second.copy(alpha = 0.65f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (compactHud) 10.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compactHud) 6.dp else 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusBadge(
                                        text = gradeAndColor.first,
                                        color = gradeAndColor.second,
                                        compact = true
                                    )
                                }
                                Text(
                                    text = "${dateFmt.format(Date(session.startedAtMs))} • ${session.matchedGeneration}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier.testTag("delete_session_${session.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete session",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        // Inline Compact Session Force Sparkline
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val pts = decoded.takeLast(72)
                                if (pts.size >= 2) {
                                    val pPath = Path()
                                    pts.forEachIndexed { idx, s ->
                                        val x = (idx.toFloat() / max(1, pts.size - 1)) * w
                                        val py = h - s.pressure.coerceIn(0f, 1f) * (h - 6f) - 3f
                                        if (idx == 0) pPath.moveTo(x, py) else pPath.lineTo(x, py)
                                    }
                                    drawPath(pPath, gradeAndColor.second, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                                } else {
                                    drawLine(
                                        color = gradeAndColor.second.copy(alpha = 0.35f),
                                        start = Offset(0f, h / 2f),
                                        end = Offset(w, h / 2f),
                                        strokeWidth = 2f
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            StatusBadge(text = String.format(Locale.US, "%.2fms", session.avgLatencyMs), color = primary, compact = true)
                            StatusBadge(text = String.format(Locale.US, "%.0fHz", session.avgSamplingHz), color = secondary, compact = true)
                            StatusBadge(text = "${session.uniquePressureLevels} lvl", color = tertiary, compact = true)
                            StatusBadge(text = "${session.sampleCount} pts", color = VioletTilt, compact = true)
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { previewReportSession = session },
                                shape = panelShape,
                                modifier = Modifier.testTag("read_report_${session.id}")
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = "Read report inside app", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Read")
                            }
                            OutlinedButton(
                                onClick = { onOpenSessionPdf(session) },
                                shape = panelShape,
                                modifier = Modifier.testTag("open_pdf_${session.id}")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open PDF on phone", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open PDF")
                            }
                            OutlinedButton(
                                onClick = { onOpenSessionPng(session) },
                                shape = panelShape,
                                modifier = Modifier.testTag("open_png_${session.id}")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open PNG image on phone", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open PNG")
                            }
                            OutlinedButton(
                                onClick = { onSaveSessionPdf(session) },
                                shape = panelShape,
                                modifier = Modifier.testTag("save_pdf_${session.id}")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = "Save PDF", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                            OutlinedButton(
                                onClick = { onSaveSessionPng(session) },
                                shape = panelShape,
                                modifier = Modifier.testTag("save_png_${session.id}")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = "Save PNG", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PNG")
                            }
                            OutlinedButton(
                                onClick = { onShareSessionPdf(session) },
                                shape = panelShape,
                                modifier = Modifier.testTag("share_pdf_${session.id}")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share PDF", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share PDF")
                            }
                            OutlinedButton(
                                onClick = { onShareSessionPng(session) },
                                shape = panelShape,
                                modifier = Modifier.testTag("share_png_${session.id}")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share PNG", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share PNG")
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedSession?.let { s ->
        AlertDialog(
            onDismissRequest = { inspectedSession = null },
            title = { Text(s.title, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatKeyValueRow("Device", s.deviceModel)
                    StatKeyValueRow("Profile", s.matchedGeneration)
                    StatKeyValueRow("OS", s.androidVersion)
                    StatKeyValueRow("Refresh", String.format(Locale.US, "%.1f Hz", s.displayRefreshHz))
                    StatKeyValueRow("Duration", "${s.durationMs} ms")
                    StatKeyValueRow("Samples", "${s.sampleCount}")
                    StatKeyValueRow("Min / Avg / Max Lat", String.format(Locale.US, "%.2f / %.2f / %.2f ms", s.minLatencyMs, s.avgLatencyMs, s.maxLatencyMs))
                    StatKeyValueRow("P95 / P99 Latency", String.format(Locale.US, "%.2f / %.2f ms", s.p95LatencyMs, s.p99LatencyMs))
                    StatKeyValueRow("Avg / Peak Polling", String.format(Locale.US, "%.1f / %.1f Hz", s.avgSamplingHz, s.peakSamplingHz))
                    StatKeyValueRow("Avg Hover->Touch", String.format(Locale.US, "%.2f ms", s.avgHoverToTouchMs))
                    StatKeyValueRow("Peak Pressure", String.format(Locale.US, "%.4f (%d steps)", s.peakPressure, s.uniquePressureLevels))
                    StatKeyValueRow("Hover / Btn / Air", "${s.hoverEventsCount} / ${s.buttonPressCount} / ${s.airActionCount}")
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedSession = null }) {
                    Text("Close")
                }
            }
        )
    }

    previewReportSession?.let { s ->
        val decodedSamples = remember(s.id, s.samplesJson) { onDecodeSamples(s.samplesJson) }
        val reportText = remember(s.id, decodedSamples) { ReportExporter.buildReadableReportText(s, decodedSamples) }
        val previewBitmap = remember(s.id, decodedSamples) {
            runCatching {
                val pngBytes = ReportExporter.buildSessionPngBytes(s, decodedSamples)
                BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size)?.asImageBitmap()
            }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { previewReportSession = null },
            modifier = Modifier.testTag("in_app_report_reader_dialog"),
            title = { Text("Report Reader: ${s.title}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Rendered session report PNG",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = reportText,
                            style = MonoMetricStyle.copy(fontSize = 9.5.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewReportSession = null }) {
                    Text("Close")
                }
            }
        )
    }
}
