package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TestSessionEntity
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.RawMotionPacket
import com.example.data.model.SuperComplexTelemetryState
import com.example.data.model.UiLayoutStyle
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Description
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import android.graphics.BitmapFactory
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
    onDecodeSamples: (String) -> List<com.example.data.model.StylusTelemetrySample> = { emptyList() },
    modifier: Modifier = Modifier
) {
    var inspectedSession by remember { mutableStateOf<TestSessionEntity?>(null) }
    var previewReportSession by remember { mutableStateOf<TestSessionEntity?>(null) }
    val dateFmt = remember { SimpleDateFormat("MMM dd, HH:mm:ss", Locale.US) }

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("logs_lazy_list"),
        contentPadding = PaddingValues(if (compactHud) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactHud) 6.dp else 10.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(if (compactHud) 4.dp else 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Data Logs & Report Export",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (calibrationModeEnabled) {
                            StatusBadge(text = "CAL PRO", color = VioletTilt)
                        }
                        if (haymanModeEnabled) {
                            StatusBadge(
                                text = if (haymanState.legacyAndroid8To11Mode) "HAYMAN 8–11" else "HAYMAN",
                                color = MaterialTheme.colorScheme.error
                            )
                        } else if (superComplexModeEnabled) {
                            StatusBadge(text = "SUPER LOGS", color = MaterialTheme.colorScheme.tertiary)
                        } else if (complexTestingEnabled) {
                            StatusBadge(text = "COMPLEX", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                if (!compactHud && !isAdvancedMode) {
                    Text(
                        text = "Saved diagnostic sessions stored locally. Open, save, or share phone-ready PDF & PNG visual reports.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

        if (isAdvancedMode) {
            item(key = "benchmark_matrix") {
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("RUNS", "${sessions.size}", MaterialTheme.colorScheme.primary),
                        CockpitCellData(
                            "BEST LAT",
                            if (sessions.isEmpty()) "—" else String.format(Locale.US, "%.1fms", sessions.minOf { it.avgLatencyMs }),
                            MaterialTheme.colorScheme.secondary
                        ),
                        CockpitCellData(
                            "PEAK HZ",
                            if (sessions.isEmpty()) "—" else String.format(Locale.US, "%.0fHz", sessions.maxOf { it.peakSamplingHz }),
                            MaterialTheme.colorScheme.tertiary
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
        }

        item(key = "batch_actions") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickSaveSnapshot,
                    shape = panelShape,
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

        if (sessions.isEmpty()) {
            item(key = "empty_state") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (isAdvancedMode) 128.dp else 160.dp),
                    shape = panelShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isAdvancedMode) 1.5.dp else 1.dp,
                        color = if (isAdvancedMode) panelAccent.copy(alpha = 0.78f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isAdvancedMode) panelAccent.copy(alpha = 0.05f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (superComplexModeEnabled) "Super Complex Log Vault Empty" else "No Saved Diagnostic Sessions Yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Record a test on Canvas or Hover & Delay, or tap \"Save Live Buffer\" after drawing with your S Pen.",
                            style = if (isAdvancedMode) MonoMetricStyle.copy(fontSize = 11.sp) else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                Surface(
                    onClick = { inspectedSession = session },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_card_${session.id}"),
                    shape = panelShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isAdvancedMode) 1.5.dp else 1.dp,
                        color = if (isAdvancedMode) panelAccent.copy(alpha = 0.78f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (compactHud) 10.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compactHud) 4.dp else 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${dateFmt.format(Date(session.startedAtMs))} • ${session.matchedGeneration}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge(
                                text = String.format(Locale.US, "Avg %.2fms", session.avgLatencyMs),
                                color = MaterialTheme.colorScheme.primary
                            )
                            StatusBadge(
                                text = String.format(Locale.US, "%.0f Hz", session.avgSamplingHz),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            StatusBadge(
                                text = "${session.uniquePressureLevels} lvl",
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            if (superComplexModeEnabled || engineerSplit) {
                                StatusBadge(
                                    text = String.format(Locale.US, "P99 %.1fms", session.p99LatencyMs),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (isAdvancedMode) {
                            Surface(
                                shape = panelShape,
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, panelAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "AVG %.2fms | P95 %.2fms | P99 %.1fms | %.0fHz | %d LVL",
                                        session.avgLatencyMs,
                                        session.p95LatencyMs,
                                        session.p99LatencyMs,
                                        session.avgSamplingHz,
                                        session.uniquePressureLevels
                                    ),
                                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = panelAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Samples: %d • P95: %.2fms • Peak P: %.3f • Hover: %d • Btns: %d",
                                    session.sampleCount,
                                    session.p95LatencyMs,
                                    session.peakPressure,
                                    session.hoverEventsCount,
                                    session.buttonPressCount + session.airActionCount
                                ),
                                style = MonoMetricStyle.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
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
