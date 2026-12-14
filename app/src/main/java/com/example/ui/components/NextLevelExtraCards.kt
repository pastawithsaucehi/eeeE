package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BluetoothSPenStatus
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.NextLevelDiagnosticState
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.max

/**
 * Deeper Module #1 for Next-Level Lab:
 * 32-Slice RF Carrier Waterfall & Coil Q-Factor Integrity Matrix.
 */
@Composable
fun NextLevelRfWaterfallCard(
    state: NextLevelDiagnosticState,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_rf_waterfall_card")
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
                Text(
                    text = "EMR RF Waterfall & Coil Q-Tank Telemetry",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusBadge(
                    text = String.format(Locale.US, "SNR %.1fdB", state.carrierSnrDb),
                    color = secondary
                )
            }

            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("COIL Q", String.format(Locale.US, "%.1f", state.coilQFactor), primary),
                    CockpitCellData("PLL PPM", String.format(Locale.US, "%.0f", state.pllDriftPpm), tertiary),
                    CockpitCellData("PEAK kHz", String.format(Locale.US, "%.3f", state.peakReportKhz), secondary),
                    CockpitCellData("SLICES", "${state.rfWaterfallHistory.size}/32", VioletTilt)
                ),
                accentColor = primary,
                shape = RoundedCornerShape(8.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val slices = state.rfWaterfallHistory.ifEmpty { List(24) { 0.12f } }
                    val w = size.width
                    val h = size.height
                    val cols = 32
                    val cw = w / cols
                    val pad = 1.5f
                    slices.takeLast(cols).forEachIndexed { c, intensity ->
                        val mag = intensity.coerceIn(0.05f, 1f)
                        for (r in 0 until 6) {
                            val thresh = (5 - r) / 6f
                            val lit = mag >= thresh
                            val cellColor = when {
                                !lit -> outline.copy(alpha = 0.12f)
                                r <= 1 -> tertiary
                                r <= 3 -> primary
                                else -> secondary
                            }
                            drawRect(
                                color = cellColor,
                                topLeft = Offset(c * cw + pad, r * (h / 6f) + pad),
                                size = Size((cw - pad * 2f).coerceAtLeast(1f), (h / 6f - pad * 2f).coerceAtLeast(1f))
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Deeper Module #2 for Next-Level Lab:
 * Trajectory Smoothness, Normalized Jerk, Sensor Fusion Residual & Tilt Parallax Engine.
 */
@Composable
fun NextLevelSmoothnessFusionCard(
    state: NextLevelDiagnosticState,
    currentSample: StylusTelemetrySample,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_smoothness_fusion_card")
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
                Text(
                    text = "Trajectory Smoothness & Fusion Kinematics",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusBadge(
                    text = if (state.trajectorySmoothnessPassed) "SMOOTH PASS" else "MONITOR",
                    color = if (state.trajectorySmoothnessPassed) secondary else VioletTilt
                )
            }

            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("SMOOTH", String.format(Locale.US, "%.0f%%", state.writingSmoothnessPct), secondary),
                    CockpitCellData("JERK", String.format(Locale.US, "%.2f", state.writingJerkPxMs3), tertiary),
                    CockpitCellData("FUSION ERR", String.format(Locale.US, "%.2f°", state.sensorFusionResidualDeg), VioletTilt),
                    CockpitCellData("PARALLAX", String.format(Locale.US, "%.1fpx", state.parallaxCompensationPx), primary)
                ),
                accentColor = VioletTilt,
                shape = RoundedCornerShape(8.dp)
            )

            Text(
                text = String.format(
                    Locale.US,
                    "Azimuth=%.0f° • Tilt=%.1f° • AvgVel=%.2f px/ms • Continuity=%.0f%%",
                    currentSample.orientationDeg,
                    currentSample.tiltDeg,
                    state.writingAvgVelocityPxMs,
                    state.writingContinuityPct
                ),
                style = MonoMetricStyle.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Deeper Module #3 for Next-Level Lab:
 * Screen Protector Glass Attenuation & Magnet/Folio Interference Flux Analyzer.
 */
@Composable
fun NextLevelProtectorMagnetCard(
    state: NextLevelDiagnosticState,
    emfSnapshot: EmfTelemetrySnapshot,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, tertiary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_protector_magnet_card")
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
                Text(
                    text = "Screen Guard Attenuation & Magnet Interferometer",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusBadge(
                    text = if (state.magnetInterferenceDetected) "MAG SKEW" else "CLEAN FLUX",
                    color = if (state.magnetInterferenceDetected) tertiary else secondary
                )
            }

            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("GLASS LOSS", String.format(Locale.US, "%.1f%%", state.screenProtectorAttenuationPct), primary),
                    CockpitCellData("MAG ΔµT", String.format(Locale.US, "%.1fµT", state.magnetFluxDeltaUt), tertiary),
                    CockpitCellData("BASE |B|", String.format(Locale.US, "%.1fµT", max(emfSnapshot.baselineUt, emfSnapshot.magnitudeUt)), VioletTilt),
                    CockpitCellData("GUARD", if (state.screenProtectorPassed) "PASS" else "SCAN", secondary)
                ),
                accentColor = tertiary,
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}

/**
 * Deeper Module #4 for Next-Level Lab:
 * Extended 12-Test ASIC Kernel Register & Telemetry Readout Bank.
 */
@Composable
fun NextLevelRegisterBankCard(
    state: NextLevelDiagnosticState,
    currentSample: StylusTelemetrySample,
    rawMotionPacket: RawMotionPacket,
    bluetoothStatus: BluetoothSPenStatus,
    deviceProfile: NoteDeviceProfile,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline

    val registers = listOf(
        Triple("0x0010 EMR_CARR", state.emrCarrierKhzLabel.take(18), if (state.totalEvents > 0) secondary else primary),
        Triple("0x0014 ADC_4096", "${currentSample.pressureLevel4096} LSB (${state.initialContactPressure4096} init)", secondary),
        Triple("0x0018 HOV_Z_MM", String.format(Locale.US, "cur=%.2f max=%.2f", state.currentHoverDist, state.maxHoverDist), primary),
        Triple("0x001C TILT_PAR", String.format(Locale.US, "tilt=%.1f° plx=%.1fpx", state.maxTiltDeg, state.parallaxCompensationPx), VioletTilt),
        Triple("0x0020 EDGE_CELL", "${state.verifiedGridCells.size}/24 verified", secondary),
        Triple("0x0024 BTN_IRQ", "${state.lastButtonIrqHex} (cnt=${state.buttonPressCount}, hov=${state.hoverButtonComboCount})", primary),
        Triple("0x0028 BLE_RSSI", bluetoothStatus.latestRssiDbm?.let { "$it dBm" } ?: "Bonded:${bluetoothStatus.allBondedCount}", primary),
        Triple("0x002C BUS_SRC", "${rawMotionPacket.sourceHex} dev=${deviceProfile.stylusDeviceCount}", secondary)
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, outline.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("next_level_register_bank_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ASIC Hardware Kernel Register Bank (0x0010–0x002C)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusBadge(text = "8 REGISTERS", color = primary)
            }

            registers.forEach { (addr, value, col) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = addr,
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = value,
                        style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = col,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
