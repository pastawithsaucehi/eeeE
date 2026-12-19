package com.example.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeviceResponseSnapshot
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.SuperComplexTelemetryState
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

private enum class WacomStatusFilter(val label: String, val tag: String) {
    ALL("ALL (28)", "all"),
    RF_EMR("RF / EMR", "rf"),
    BUS_OS("BUS / OS", "bus"),
    MECH("MECH / CAL", "mech")
}

private data class WacomSubsystemStatusItem(
    val code: String,
    val stateText: String,
    val detailText: String,
    val category: WacomStatusFilter,
    val healthLevel: Int // 0=ok/active, 1=warn/elevated, 2=fault/stress
)

/**
 * 12-Subsystem Live Wacom Hardware & Protocol Status Matrix with interactive category filters.
 */
@Composable
fun WacomSubsystemsStatusCard(
    deviceProfile: NoteDeviceProfile,
    currentSample: StylusTelemetrySample,
    deviceResponseState: DeviceResponseSnapshot,
    latencyMetrics: LatencyMetrics,
    pressureStats: PressureAnalysisStats,
    emfSnapshot: EmfTelemetrySnapshot,
    superComplexState: SuperComplexTelemetryState,
    rejectedFingerCount: Int,
    stressMode: AsicStressMode,
    ipadStylusModeEnabled: Boolean,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    var activeFilter by remember { mutableStateOf(WacomStatusFilter.ALL) }

    val noiseDb = (-86f + superComplexState.emfNoiseRmsUt * 4f + (stressMode.gain - 1f) * 14f).coerceIn(-96f, -32f)
    val estTempC = (31.4f + (latencyMetrics.currentSamplingHz.toFloat() / 240f) * 6.2f + (stressMode.gain - 1f) * 4.5f)
        .coerceIn(29f, 58f)

    val allStatuses = listOf(
        WacomSubsystemStatusItem(
            code = "EMR_COIL",
            stateText = if (stressMode == AsicStressMode.CHAOS_PLL) "DEGRADED" else if (emfSnapshot.emrCoilLocked) "LOCKED" else "SCANNING",
            detailText = String.format(Locale.US, "%.1fµT", emfSnapshot.deltaUt),
            category = WacomStatusFilter.RF_EMR,
            healthLevel = if (stressMode == AsicStressMode.CHAOS_PLL) 2 else if (emfSnapshot.emrCoilLocked) 0 else 1
        ),
        WacomSubsystemStatusItem(
            code = "ASIC_CORE",
            stateText = if (ipadStylusModeEnabled) "AES-240" else "W9021-EMR",
            detailText = "${deviceProfile.expectedRefreshHz}Hz",
            category = WacomStatusFilter.BUS_OS,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "HOVER_Z",
            stateText = if (deviceResponseState.isHoverActiveNow) "IN-FIELD" else "STANDBY",
            detailText = String.format(Locale.US, "%.2fmm", currentSample.hoverDistance),
            category = WacomStatusFilter.RF_EMR,
            healthLevel = if (deviceResponseState.isHoverActiveNow) 0 else 1
        ),
        WacomSubsystemStatusItem(
            code = "NIB_ZERO",
            stateText = if (superComplexState.initialTouchActivation4096 > 180) "PRELOAD" else "ZERO-OK",
            detailText = "${superComplexState.initialTouchActivation4096}LSB",
            category = WacomStatusFilter.MECH,
            healthLevel = if (superComplexState.initialTouchActivation4096 > 240) 1 else 0
        ),
        WacomSubsystemStatusItem(
            code = "DAC_RAIL",
            stateText = if (stressMode == AsicStressMode.QUANT_8BIT) "8B-STEP" else "3.30V-12B",
            detailText = "${(currentSample.pressure * 3300f).toInt()}mV",
            category = WacomStatusFilter.MECH,
            healthLevel = if (stressMode == AsicStressMode.QUANT_8BIT) 1 else 0
        ),
        WacomSubsystemStatusItem(
            code = "ESD_SHLD",
            stateText = if (noiseDb > -52f) "RF-NOISE" else "CLEAN",
            detailText = String.format(Locale.US, "%.0fdB", noiseDb),
            category = WacomStatusFilter.RF_EMR,
            healthLevel = if (noiseDb > -52f) 2 else 0
        ),
        WacomSubsystemStatusItem(
            code = "PALM_ASIC",
            stateText = if (rejectedFingerCount > 0) "BLOCKED" else "ARMED",
            detailText = "DROP:$rejectedFingerCount",
            category = WacomStatusFilter.BUS_OS,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "VSYNC_LK",
            stateText = if (superComplexState.vsyncMissRatePct > 12f) "DRIFT" else "LOCKED",
            detailText = String.format(Locale.US, "%.1f%%", superComplexState.vsyncMissRatePct),
            category = WacomStatusFilter.BUS_OS,
            healthLevel = if (superComplexState.vsyncMissRatePct > 12f) 2 else 0
        ),
        WacomSubsystemStatusItem(
            code = "COIL_TEMP",
            stateText = if (estTempC > 46f) "WARM" else "NOMINAL",
            detailText = String.format(Locale.US, "%.1f°C", estTempC),
            category = WacomStatusFilter.RF_EMR,
            healthLevel = if (estTempC > 46f) 1 else 0
        ),
        WacomSubsystemStatusItem(
            code = "BTN_IRQ",
            stateText = if (currentSample.primaryButtonPressed || currentSample.secondaryButtonPressed) "PRESSED" else "READY",
            detailText = "ACK#${deviceResponseState.deviceAckSeq}",
            category = WacomStatusFilter.BUS_OS,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "TILT_360",
            stateText = if (currentSample.tiltDeg > 5f) "ANGLED" else "ORTHO",
            detailText = String.format(Locale.US, "%.0f°/%.0f°", currentSample.tiltDeg, currentSample.orientationDeg),
            category = WacomStatusFilter.MECH,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "ECC_CRC",
            stateText = if (stressMode == AsicStressMode.CHAOS_PLL) "PLL-ERR" else "0-ERR",
            detailText = "${pressureStats.uniqueDiscreteLevels}LV",
            category = WacomStatusFilter.MECH,
            healthLevel = if (stressMode == AsicStressMode.CHAOS_PLL) 2 else 0
        ),
        WacomSubsystemStatusItem(
            code = "CRC32_BUS",
            stateText = if (stressMode == AsicStressMode.CHAOS_PLL) "RETRY" else "VERIFIED",
            detailText = String.format(Locale.US, "%dPKT", superComplexState.totalPacketsAnalyzed),
            category = WacomStatusFilter.BUS_OS,
            healthLevel = if (stressMode == AsicStressMode.CHAOS_PLL) 2 else 0
        ),
        WacomSubsystemStatusItem(
            code = "AGC_GAIN",
            stateText = if (stressMode == AsicStressMode.HARMONIC_JAM) "SATURATE" else "AUTO-GAIN",
            detailText = String.format(Locale.US, "%.1fx", stressMode.gain),
            category = WacomStatusFilter.RF_EMR,
            healthLevel = if (stressMode == AsicStressMode.HARMONIC_JAM) 1 else 0
        ),
        WacomSubsystemStatusItem(
            code = "RF_CARRIER",
            stateText = if (currentSample.toolKind == StylusToolKind.ERASER) "562.5K" else "531.2K",
            detailText = if (ipadStylusModeEnabled) "AES-LOCK" else "EMR-LOCK",
            category = WacomStatusFilter.RF_EMR,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "HYST_GAP",
            stateText = if (pressureStats.activationThreshold > 0.05f) "DENSE" else "LOW-HYST",
            detailText = "${(pressureStats.activationThreshold * 4096f).toInt()}LSB",
            category = WacomStatusFilter.MECH,
            healthLevel = if (pressureStats.activationThreshold > 0.05f) 1 else 0
        ),
        WacomSubsystemStatusItem(
            code = "TILT_COMP",
            stateText = if (currentSample.tiltDeg > 20f) "PARALLAX+" else "ORTHO",
            detailText = String.format(Locale.US, "%.1f°", currentSample.tiltDeg),
            category = WacomStatusFilter.MECH,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "SPI_FIFO",
            stateText = if (superComplexState.batchCompressionRatio > 1.5f) "BURST" else "STREAM",
            detailText = String.format(Locale.US, "%.1fx", superComplexState.batchCompressionRatio),
            category = WacomStatusFilter.BUS_OS,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "EDGE_CAL",
            stateText = if (currentSample.x in 0.01f..12000f) "MAPPED" else "READY",
            detailText = "${deviceProfile.stylusDeviceCount}DEV",
            category = WacomStatusFilter.MECH,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "THERM_CMP",
            stateText = if (estTempC > 48f) "COMP-ON" else "DRIFT-0",
            detailText = String.format(Locale.US, "%.1f°C", estTempC),
            category = WacomStatusFilter.RF_EMR,
            healthLevel = if (estTempC > 48f) 1 else 0
        ),
        WacomSubsystemStatusItem(
            code = "Q_TANK_LOCK",
            stateText = if (stressMode == AsicStressMode.HARMONIC_JAM) "DETUNED" else "Q-LOCKED",
            detailText = String.format(Locale.US, "Q=%.1f", 42.5f + currentSample.pressure * 4.5f),
            category = WacomStatusFilter.RF_EMR,
            healthLevel = if (stressMode == AsicStressMode.HARMONIC_JAM) 2 else 0
        ),
        WacomSubsystemStatusItem(
            code = "PLL_PPM",
            stateText = if (stressMode == AsicStressMode.CHAOS_PLL) "±38PPM" else "±3.8PPM",
            detailText = "48.00MHz",
            category = WacomStatusFilter.BUS_OS,
            healthLevel = if (stressMode == AsicStressMode.CHAOS_PLL) 2 else 0
        ),
        WacomSubsystemStatusItem(
            code = "VTX_12V_BST",
            stateText = if (currentSample.isHovering || currentSample.isContact) "BOOST-HI" else "STANDBY",
            detailText = String.format(Locale.US, "%.2fV", if (currentSample.isContact) 12.04f else 11.88f),
            category = WacomStatusFilter.RF_EMR,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "MCAP_ARRAY",
            stateText = if (rejectedFingerCount > 0) "PALM-MUX" else "32x18-CX",
            detailText = "${deviceProfile.stylusDeviceCount.coerceAtLeast(1)}×576 NODE",
            category = WacomStatusFilter.MECH,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "EEPROM_NVM",
            stateText = "CRC32-OK",
            detailText = "0x9F4A",
            category = WacomStatusFilter.BUS_OS,
            healthLevel = 0
        ),
        WacomSubsystemStatusItem(
            code = "NOTCH_60HZ",
            stateText = if (noiseDb > -52f) "NOTCH-HI" else "-48dB",
            detailText = "50/60Hz",
            category = WacomStatusFilter.RF_EMR,
            healthLevel = if (noiseDb > -52f) 1 else 0
        ),
        WacomSubsystemStatusItem(
            code = "SUBPX_10UM",
            stateText = if (stressMode == AsicStressMode.QUANT_8BIT) "COARSE" else "BILIN-ON",
            detailText = "10.0µm",
            category = WacomStatusFilter.MECH,
            healthLevel = if (stressMode == AsicStressMode.QUANT_8BIT) 1 else 0
        ),
        WacomSubsystemStatusItem(
            code = "HBRIDGE_TX",
            stateText = if (emfSnapshot.emrCoilLocked) "PHASE-0" else "SCAN-SW",
            detailText = "562.5K",
            category = WacomStatusFilter.BUS_OS,
            healthLevel = 0
        )
    )

    val visibleStatuses = if (activeFilter == WacomStatusFilter.ALL) {
        allStatuses
    } else {
        allStatuses.filter { it.category == activeFilter }
    }

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.3.dp, primary.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_subsystems_status_card")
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.DashboardCustomize, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Wacom 28-Channel Hardware Statuses",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = "${visibleStatuses.size} NODES", color = primary)
            }

            // Filter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WacomStatusFilter.entries.forEach { f ->
                    val selected = activeFilter == f
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, if (selected) primary else outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { activeFilter = f }
                            .testTag("wacom_status_filter_${f.tag}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = f.label,
                                style = MonoMetricStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                color = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }

            // 3-Column Grid of Status Chips
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                visibleStatuses.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowItems.forEach { item ->
                            val badgeColor = when (item.healthLevel) {
                                2 -> tertiary
                                1 -> VioletTilt
                                else -> secondary
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = item.code,
                                        style = MonoMetricStyle.copy(fontSize = 7.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = item.stateText,
                                        style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                        color = badgeColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                    Text(
                                        text = item.detailText,
                                        style = MonoMetricStyle.copy(fontSize = 8.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive 531.25 kHz Draw-Coil vs 562.50 kHz Eraser-Coil Resonance Tank Sweep & Sonar Ping.
 */
@Composable
fun WacomResonanceSonarAndSweepCard(
    currentSample: StylusTelemetrySample,
    emfSnapshot: EmfTelemetrySnapshot,
    stressMode: AsicStressMode,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    var eraserCoilSelected by remember { mutableStateOf(currentSample.toolKind == StylusToolKind.ERASER) }
    var pingCount by remember { mutableIntStateOf(0) }

    val infiniteTransition = rememberInfiniteTransition(label = "sonar_ping")
    val sonarPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonar_ring"
    )

    val baseFreqKhz = if (eraserCoilSelected) 562.50f else 531.25f
    val pressureDetuneKhz = -currentSample.pressure * 14.8f
    val stressJitterKhz = if (stressMode == AsicStressMode.CHAOS_PLL) sin(sonarPhase * 2f * PI.toFloat()) * 6.5f else 0f
    val resonantFreqKhz = baseFreqKhz + pressureDetuneKhz + stressJitterKhz
    val varCapPf = 180f + currentSample.pressure * 42.5f + pingCount * 0.1f
    val coilInductanceUh = 498.5f / (if (eraserCoilSelected) 1.12f else 1.0f)

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_resonance_sonar_card")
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Radio, contentDescription = null, tint = secondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "EMR Tank Resonance Sweep & Sonar Ping",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = String.format(Locale.US, "%.2fkHz", resonantFreqKhz),
                    color = if (eraserCoilSelected) tertiary else secondary
                )
            }

            // Interactive Draw/Eraser Coil Switch + Ping Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (!eraserCoilSelected) secondary.copy(alpha = 0.22f) else bgColor,
                    border = BorderStroke(1.dp, if (!eraserCoilSelected) secondary else outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { eraserCoilSelected = false }
                        .testTag("wacom_coil_draw_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "DRAW 531.2k",
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = if (!eraserCoilSelected) secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (eraserCoilSelected) tertiary.copy(alpha = 0.22f) else bgColor,
                    border = BorderStroke(1.dp, if (eraserCoilSelected) tertiary else outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { eraserCoilSelected = true }
                        .testTag("wacom_coil_eraser_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "ERASER 562.5k",
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = if (eraserCoilSelected) tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = primary.copy(alpha = 0.22f),
                    border = BorderStroke(1.2.dp, primary),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(28.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { pingCount++ }
                        .testTag("wacom_sonar_ping_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "PING ($pingCount)",
                            style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = primary
                        )
                    }
                }
            }

            // Resonance Frequency Bell Curve + Sonar Ping Radar
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val cw = size.width
                    val ch = size.height

                    // Left 65%: Lorentzian resonance peak across 500..590 kHz
                    val specW = cw * 0.65f
                    val centerFrac = ((resonantFreqKhz - 500f) / 90f).coerceIn(0.1f, 0.9f)
                    val path = Path()
                    val steps = 48
                    for (i in 0..steps) {
                        val f = i / steps.toFloat()
                        val d = (f - centerFrac) / (0.08f * stressMode.gain)
                        val lorentz = 1f / (1f + d * d)
                        val px = f * specW
                        val py = ch - lorentz * (ch * 0.86f) - 4.dp.toPx()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    val curveCol = if (eraserCoilSelected) tertiary else secondary
                    drawPath(path, color = curveCol, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                    drawLine(
                        color = primary.copy(alpha = 0.6f),
                        start = Offset(centerFrac * specW, 0f),
                        end = Offset(centerFrac * specW, ch),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                    )

                    // Right 35%: Sonar Echo Concentric Ripples
                    val scx = cw * 0.83f
                    val scy = ch * 0.5f
                    val maxR = minOf(cw * 0.14f, ch * 0.45f).coerceAtLeast(16f)
                    for (ring in 0..2) {
                        val ph = (sonarPhase + ring / 3f) % 1f
                        drawCircle(
                            color = curveCol.copy(alpha = (1f - ph) * 0.85f),
                            radius = maxR * ph,
                            center = Offset(scx, scy),
                            style = Stroke(1.6.dp.toPx())
                        )
                    }
                    drawCircle(primary, radius = 3.2.dp.toPx(), center = Offset(scx, scy))
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "L=%.1fµH • C_var=%.1fpF • Δf=%.2fkHz • |B_echo|=%.1fµT",
                    coilInductanceUh,
                    varCapPf,
                    pressureDetuneKhz,
                    emfSnapshot.magnitudeUt
                ),
                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Live Cutaway S Pen Ferrite-Core, Return Spring & Display Stack Cross-Section.
 * Animates hover Z gap, tilt angle, magnetic flux lines, and ferrite slug compression.
 */
@Composable
fun WacomNibMechanicsCrossSectionCard(
    currentSample: StylusTelemetrySample,
    deviceResponseState: DeviceResponseSnapshot,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val isTouch = deviceResponseState.isTouchActiveNow
    val isHover = deviceResponseState.isHoverActiveNow
    val pressFrac = if (isTouch) currentSample.pressure.coerceIn(0.05f, 1f) else 0f
    val hoverFrac = if (isHover) currentSample.hoverDistance.coerceIn(0.08f, 1f) else if (isTouch) 0f else 0.42f

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_nib_cross_section_card")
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(16.dp))
                    Text(
                        text = "S Pen Ferrite Core & Digitizer Stack Cutaway",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = if (isTouch) "SPRING ${(pressFrac * 100).toInt()}%" else if (isHover) "EMR FLUX" else "REST",
                    color = if (isTouch) secondary else VioletTilt
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val cw = size.width
                    val ch = size.height

                    // Bottom Display & Digitizer Stack Layers
                    val glassY = ch * 0.72f
                    drawRect(primary.copy(alpha = 0.22f), Offset(0f, glassY), Size(cw, ch * 0.08f)) // Cover Glass
                    drawRect(VioletTilt.copy(alpha = 0.20f), Offset(0f, glassY + ch * 0.09f), Size(cw, ch * 0.08f)) // Capacitive ITO
                    drawRect(secondary.copy(alpha = 0.25f), Offset(0f, glassY + ch * 0.18f), Size(cw, ch * 0.09f)) // Wacom EMR Loop Grid

                    // Stylus Tip Coordinates above Glass (moves up on hover, touches on contact, tilts by tiltDeg)
                    val tipX = cw * 0.5f
                    val tipY = glassY - hoverFrac * (ch * 0.26f)
                    val tiltRad = Math.toRadians(currentSample.tiltDeg.coerceIn(0f, 55f).toDouble()).toFloat()
                    val dirX = sin(tiltRad)
                    val dirY = -cos(tiltRad)

                    // Magnetic Flux Arcs between Ferrite Coil and EMR Loop Grid
                    val fluxAlpha = if (isTouch) 0.75f else if (isHover) 0.65f else 0.25f
                    val coilCenter = Offset(tipX + dirX * 26.dp.toPx(), tipY + dirY * 26.dp.toPx())
                    listOf(22.dp.toPx(), 36.dp.toPx(), 50.dp.toPx()).forEach { r ->
                        drawCircle(
                            color = primary.copy(alpha = fluxAlpha * 0.45f),
                            radius = r,
                            center = coilCenter,
                            style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                        )
                    }

                    // Stylus Barrel Spine & Copper Coil Windings
                    val topX = tipX + dirX * (ch * 0.62f)
                    val topY = tipY + dirY * (ch * 0.62f)
                    drawLine(
                        color = outline.copy(alpha = 0.8f),
                        start = Offset(tipX, tipY),
                        end = Offset(topX, topY),
                        strokeWidth = 14.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Copper EMR coil sleeve
                    val c1X = tipX + dirX * (ch * 0.16f)
                    val c1Y = tipY + dirY * (ch * 0.16f)
                    val c2X = tipX + dirX * (ch * 0.36f)
                    val c2Y = tipY + dirY * (ch * 0.36f)
                    drawLine(
                        color = tertiary,
                        start = Offset(c1X, c1Y),
                        end = Offset(c2X, c2Y),
                        strokeWidth = 11.dp.toPx()
                    )
                    // Ferrite Core Slug (slides deeper inside coil as pressure increases!)
                    val slideOffset = pressFrac * 7.dp.toPx()
                    drawLine(
                        color = if (isTouch) secondary else primary,
                        start = Offset(tipX + dirX * (4.dp.toPx() + slideOffset), tipY + dirY * (4.dp.toPx() + slideOffset)),
                        end = Offset(tipX + dirX * (ch * 0.44f + slideOffset), tipY + dirY * (ch * 0.44f + slideOffset)),
                        strokeWidth = 4.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // POM Nib Tip Glow
                    drawCircle(
                        color = if (isTouch) secondary else primary,
                        radius = 4.dp.toPx(),
                        center = Offset(tipX, tipY)
                    )
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Ferrite Travel: %.2fmm • Spring: %.0fmN • Air Gap: %.2fmm • Tilt: %.1f°",
                    pressFrac * 0.38f,
                    currentSample.pressure * 356.8f,
                    hoverFrac * 14.0f,
                    currentSample.tiltDeg
                ),
                style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = VioletTilt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Real-Time Wacom Hardware Finite-State Machine (FSM) & Transition Chronometer.
 */
@Composable
fun WacomGestureFsmAndAnomalyLogCard(
    currentSample: StylusTelemetrySample,
    deviceResponseState: DeviceResponseSnapshot,
    latencyMetrics: LatencyMetrics,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val activeStateIdx = when {
        deviceResponseState.isTouchActiveNow && currentSample.pressureLevel4096 > 100 -> 3 // INK_STREAM
        deviceResponseState.isTouchActiveNow -> 2 // STYLUS_DOWN
        deviceResponseState.isHoverActiveNow -> 1 // HOVER_LOCK
        currentSample.actionLabel == "UP" || currentSample.actionLabel == "HOVER_EXIT" -> 4 // LIFT_DECAY
        else -> 0 // IDLE_SCAN
    }

    val states = listOf("IDLE", "HOVER", "DOWN", "INK", "DECAY")

    Surface(
        shape = RoundedCornerShape(if (liquidGlassEnabled) 18.dp else 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (liquidGlassEnabled) 0.88f else 1f),
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wacom_fsm_anomaly_card")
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Wacom Hardware FSM & Chronometer",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(text = states[activeStateIdx], color = if (activeStateIdx in 2..3) secondary else primary)
            }

            // 5-Node Hardware FSM State Pipeline
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                states.forEachIndexed { idx, label ->
                    val active = idx == activeStateIdx
                    val col = when {
                        active && idx in 2..3 -> secondary
                        active && idx == 1 -> primary
                        active && idx == 4 -> tertiary
                        active -> VioletTilt
                        else -> outline
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) col.copy(alpha = 0.24f) else MaterialTheme.colorScheme.background,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, col.copy(alpha = if (active) 0.95f else 0.4f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "S$idx",
                                style = MonoMetricStyle.copy(fontSize = 7.5.sp),
                                color = col
                            )
                            Text(
                                text = label,
                                style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                color = if (active) col else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "H->D: %.1fms • P95: %.1fms • P99: %.1fms • Total ACKs: %d",
                    deviceResponseState.hoverToTouchSnapMs,
                    latencyMetrics.p95LatencyMs,
                    latencyMetrics.p99LatencyMs,
                    deviceResponseState.deviceAckSeq
                ),
                style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
