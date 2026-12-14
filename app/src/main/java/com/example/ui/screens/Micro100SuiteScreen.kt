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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RadioButtonUnchecked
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LatencyMetrics
import com.example.data.model.Micro100SubView
import com.example.data.model.Micro100SuiteState
import com.example.data.model.MicroTestDomain
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale

@Composable
fun Micro100SuiteScreen(
    state: Micro100SuiteState,
    currentSample: StylusTelemetrySample,
    latencyMetrics: LatencyMetrics,
    onSelectDomain: (MicroTestDomain) -> Unit,
    onSelectTest: (Int) -> Unit,
    onMotionEvent: (MotionEvent, Float, Float) -> Unit,
    onResetSuite: () -> Unit,
    onSaveReport: () -> Unit,
    onSelectSubView: (Micro100SubView) -> Unit = {},
    onRunAutoProbe: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var padWidth by remember { mutableFloatStateOf(0f) }
    var padHeight by remember { mutableFloatStateOf(0f) }

    val selectedTest = state.tests.firstOrNull { it.id == state.selectedTestId } ?: state.tests.firstOrNull()
    val detailDomain = if (state.activeDomain == MicroTestDomain.ALL) {
        selectedTest?.domain ?: MicroTestDomain.FORCE
    } else {
        state.activeDomain
    }
    val domainDetailTests = state.tests.filter { it.domain == detailDomain }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("micro_100_suite_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Header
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
                    imageVector = Icons.Filled.Apps,
                    contentDescription = "100 Micro Tests",
                    tint = primary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "100 Super-Little Micro-Tests",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "μT-001..μT-100 Hardware Matrix • 10 Domains × 10 Micro-Probes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            StatusBadge(
                text = "${state.passedCount}/100",
                color = if (state.passedCount >= 50) secondary else tertiary,
                modifier = Modifier.testTag("micro_100_pass_badge")
            )
        }

        LinearProgressIndicator(
            progress = { (state.passedCount / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        // 2. Domain Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("micro_100_domain_row"),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MicroTestDomain.entries.forEach { domain ->
                val selected = state.activeDomain == domain
                val domainPass = if (domain == MicroTestDomain.ALL) {
                    state.passedCount
                } else {
                    state.tests.count { it.domain == domain && it.passed }
                }
                val domainTotal = if (domain == MicroTestDomain.ALL) 100 else 10
                val chipShape = RoundedCornerShape(8.dp)
                Surface(
                    shape = chipShape,
                    color = if (selected) primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) primary else outline.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .height(30.dp)
                        .clip(chipShape)
                        .clickable { onSelectDomain(domain) }
                        .testTag("micro_domain_${domain.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${domain.label} $domainPass/$domainTotal",
                            style = MonoMetricStyle.copy(
                                fontSize = 9.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 2B. Sub-View Mode Switcher & Live Auto-Probe Calibration Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("micro_100_subview_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Micro100SubView.entries.forEach { view ->
                val active = state.activeSubView == view
                val viewShape = RoundedCornerShape(10.dp)
                Surface(
                    shape = viewShape,
                    color = if (active) VioletTilt.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (active) VioletTilt else outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(viewShape)
                        .clickable { onSelectSubView(view) }
                        .testTag("micro_100_subview_${view.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = view.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) VioletTilt else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onRunAutoProbe,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .testTag("micro_100_auto_probe_button")
            ) {
                Text(
                    text = "Auto-Probe (${state.autoProbeRuns})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // 3. Interactive 10x10 Micro-Probe Digitizer Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, primary.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("PRESS 4096", "${currentSample.pressureLevel4096}", secondary),
                        CockpitCellData("TILT / AZM", String.format(Locale.US, "%.0f°/%.0f°", currentSample.tiltDeg, currentSample.orientationDeg), VioletTilt),
                        CockpitCellData("ZONES", "${state.hitProbeCells.size}/100", primary),
                        CockpitCellData("RATE", String.format(Locale.US, "%.0fHz", latencyMetrics.currentSamplingHz), tertiary)
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(8.dp)
                )
                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("SMOOTHNESS", String.format(Locale.US, "%.0f%%", state.trajectorySmoothnessPct), secondary),
                        CockpitCellData("MAG ΔµT", String.format(Locale.US, "%.1fµT", state.magnetDeltaUt), tertiary),
                        CockpitCellData("PASS RATE", "${state.passedCount}%", primary),
                        CockpitCellData("PROBES", "${state.totalProbeEvents}", VioletTilt)
                    ),
                    accentColor = VioletTilt,
                    shape = RoundedCornerShape(8.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged { sz ->
                            padWidth = sz.width.toFloat()
                            padHeight = sz.height.toFloat()
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cellW = w / 10f
                        val cellH = h / 10f
                        for (r in 0 until 10) {
                            for (c in 0 until 10) {
                                val idx = r * 10 + c
                                val hit = state.hitProbeCells.contains(idx)
                                val topLeft = Offset(c * cellW, r * cellH)
                                if (hit) {
                                    drawRect(
                                        color = secondary.copy(alpha = 0.28f),
                                        topLeft = topLeft,
                                        size = Size(cellW, cellH)
                                    )
                                }
                                drawRect(
                                    color = if (hit) secondary.copy(alpha = 0.55f) else outline.copy(alpha = 0.22f),
                                    topLeft = topLeft,
                                    size = Size(cellW, cellH),
                                    style = Stroke(width = 0.9f)
                                )
                            }
                        }
                        if (currentSample.isHovering || currentSample.isContact) {
                            val activeColor = if (currentSample.isHovering) primary else secondary
                            drawCircle(
                                color = activeColor,
                                radius = (8f + currentSample.pressure * 14f).dp.toPx(),
                                center = Offset(currentSample.x, currentSample.y),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }

                    Text(
                        text = "10×10 Micro-Probe Pad (${state.totalProbeEvents} pkts) • Sweep, hover, tilt & click",
                        style = MonoMetricStyle.copy(fontSize = 8.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    )

                    RawStylusCaptureOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("micro_100_probe_pad"),
                        onMotionEvent = { ev ->
                            onMotionEvent(ev, padWidth, padHeight)
                        }
                    )
                }
            }
        }

        // 4. Conditional Micro-100 Sub-View Rendering
        when (state.activeSubView) {
            Micro100SubView.LED_MATRIX -> {
        // 10x10 LED Pass/Fail Matrix Grid (All 100 Super-Little Tests!)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("micro_100_matrix_grid")
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "10×10 Micro-Test LED Matrix (Tap Any Cell)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = "${state.passedCount}/100 LIT",
                        color = if (state.passedCount > 0) secondary else outline
                    )
                }

                for (rowIdx in 0 until 10) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (colIdx in 0 until 10) {
                            val testIdx = rowIdx * 10 + colIdx
                            val item = state.tests.getOrNull(testIdx)
                            val id1 = item?.id ?: (testIdx + 1)
                            val isSelected = id1 == state.selectedTestId
                            val matchesFilter = state.activeDomain == MicroTestDomain.ALL || item?.domain == state.activeDomain
                            val passed = item?.passed == true
                            val tileBg = when {
                                passed && matchesFilter -> secondary.copy(alpha = 0.28f)
                                passed -> secondary.copy(alpha = 0.14f)
                                matchesFilter -> MaterialTheme.colorScheme.background
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            }
                            val tileBorder = when {
                                isSelected -> primary
                                passed -> secondary
                                matchesFilter -> outline.copy(alpha = 0.55f)
                                else -> outline.copy(alpha = 0.25f)
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = tileBg,
                                border = BorderStroke(if (isSelected) 1.6.dp else 0.8.dp, tileBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(25.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onSelectTest(id1) }
                                    .testTag("micro_test_tile_$id1")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = String.format(Locale.US, "%02d", id1 % 100),
                                        style = MonoMetricStyle.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = if (passed || isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = when {
                                            isSelected -> primary
                                            passed -> secondary
                                            matchesFilter -> MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Selected Micro-Test Inspector Card
        if (selectedTest != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, if (selectedTest.passed) secondary else primary.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("micro_100_inspector_card")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                imageVector = Icons.Filled.Memory,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${selectedTest.code} • ${selectedTest.registerHex} • ${selectedTest.domain.label}",
                                style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = primary
                            )
                        }
                        StatusBadge(
                            text = if (selectedTest.passed) "PASS" else "ARMED",
                            color = if (selectedTest.passed) secondary else tertiary
                        )
                    }
                    Text(
                        text = selectedTest.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    ModeTelemetryMatrixRow(
                        cells = listOf(
                            CockpitCellData("CONDITION", selectedTest.conditionText, VioletTilt),
                            CockpitCellData("MEASURED", selectedTest.currentValueText, if (selectedTest.passed) secondary else primary)
                        ),
                        accentColor = if (selectedTest.passed) secondary else primary,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        }

        // 6. Active Domain 10-Row Register Detail List
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "${detailDomain.label} Registers (${domainDetailTests.count { it.passed }}/10 Passed)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = primary
                )
                domainDetailTests.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (item.id == state.selectedTestId) primary.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.background
                            )
                            .clickable { onSelectTest(item.id) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (item.passed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (item.passed) secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${item.code} ${item.title}",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = item.currentValueText,
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (item.passed) secondary else primary
                        )
                    }
                }
            }
        }
            }
            Micro100SubView.DOMAIN_GAUGES -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("micro_100_domain_health_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "10-Domain Hardware Coverage Gauges",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        MicroTestDomain.entries
                            .filter { it != MicroTestDomain.ALL }
                            .forEach { dom ->
                                val domTests = state.tests.filter { it.domain == dom }
                                val domPassed = domTests.count { it.passed }
                                val frac = (domPassed / 10f).coerceIn(0f, 1f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.background)
                                        .clickable {
                                            onSelectDomain(dom)
                                            onSelectSubView(Micro100SubView.LED_MATRIX)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${dom.label} (${dom.code})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "$domPassed / 10 PASS",
                                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = if (domPassed >= 7) secondary else primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = if (domPassed >= 7) secondary else primary,
                                        trackColor = outline.copy(alpha = 0.25f)
                                    )
                                }
                            }
                    }
                }
            }
            Micro100SubView.REGISTER_DIFF -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("micro_100_register_bank_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val regList = if (state.activeDomain == MicroTestDomain.ALL) {
                            state.tests.take(30)
                        } else {
                            domainDetailTests
                        }
                        Text(
                            text = "ASIC Register Telemetry Bank (${regList.size} Shown / 100 Total)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = primary
                        )
                        regList.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .clickable { onSelectTest(item.id) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.code} • ${item.registerHex} • ${item.title}",
                                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Cond: ${item.conditionText}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusBadge(
                                    text = if (item.passed) "PASS" else item.currentValueText.take(10),
                                    color = if (item.passed) secondary else tertiary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Reset & Save Report Actions (48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onResetSuite,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("micro_100_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset 100")
            }
            Button(
                onClick = onSaveReport,
                colors = ButtonDefaults.buttonColors(containerColor = secondary),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("micro_100_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save 100 Report")
            }
        }
    }
}
