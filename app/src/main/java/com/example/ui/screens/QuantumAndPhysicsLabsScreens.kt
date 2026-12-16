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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FftChannelMode
import com.example.data.model.ParallaxOpticsLabState
import com.example.data.model.PhysicsInkShader
import com.example.data.model.PhysicsVectorLabState
import com.example.data.model.QuantumFftLabState
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun SpectralOverdriveSparklineStrip(
    state: QuantumFftLabState,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, VioletTilt.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("spectral_overdrive_hud_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (compact) 3.dp else 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(
                text = "FFT DSP",
                color = VioletTilt,
                compact = true
            )
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(if (compact) 16.dp else 22.dp)
            ) {
                val bins = state.spectrumBins.ifEmpty { List(16) { 0.08f } }
                val count = bins.size.coerceAtLeast(1)
                val gap = 2.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count.toFloat()).coerceAtLeast(2f)
                bins.forEachIndexed { idx, mag ->
                    val norm = mag.coerceIn(0.06f, 1f)
                    val h = size.height * norm
                    val barColor = when {
                        idx < 5 -> primary
                        idx < 11 -> secondary
                        else -> tertiary
                    }
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.88f),
                        topLeft = Offset(idx * (barW + gap), size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
                drawLine(
                    color = outline.copy(alpha = 0.25f),
                    start = Offset(0f, size.height - 1f),
                    end = Offset(size.width, size.height - 1f),
                    strokeWidth = 1f
                )
            }
            Text(
                text = String.format(
                    Locale.US,
                    "%.1fb • %.0fdB • %.0fHz",
                    state.adcEnobBits,
                    state.snrDb,
                    state.dominantFreqHz
                ),
                style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = secondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun QuantumFftLabScreen(
    state: QuantumFftLabState,
    currentSample: StylusTelemetrySample,
    onSelectChannel: (FftChannelMode) -> Unit,
    onMotionEvent: (MotionEvent) -> Unit,
    onReset: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("quantum_fft_lab_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, VioletTilt.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                VioletTilt.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.surface,
                                primary.copy(alpha = 0.10f)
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
                            text = "Quantum DSP & FFT Analyzer",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.statusBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusBadge(
                        text = "WIN ${state.sampleWindowCount}/32",
                        color = if (state.sampleWindowCount >= 8) secondary else VioletTilt
                    )
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            label = "ADC ENOB",
                            value = String.format(Locale.US, "%.1f-bit", state.adcEnobBits),
                            color = secondary
                        ),
                        CockpitCellData(
                            label = "SNR",
                            value = String.format(Locale.US, "%.1f dB", state.snrDb),
                            color = primary
                        ),
                        CockpitCellData(
                            label = "THD",
                            value = String.format(Locale.US, "%.1f%%", state.thdPct),
                            color = tertiary
                        ),
                        CockpitCellData(
                            label = "POINCARE",
                            value = String.format(Locale.US, "%.0f%%", state.poincareTightnessPct),
                            color = VioletTilt
                        )
                    ),
                    accentColor = VioletTilt,
                    shape = RoundedCornerShape(10.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FftChannelMode.entries.forEach { channel ->
                        val active = state.channelMode == channel
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) VioletTilt.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.2.dp,
                                if (active) VioletTilt else outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectChannel(channel) }
                                .testTag("fft_channel_${channel.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = channel.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) VioletTilt else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dual DSP Visualizations: 16-Bin Hann DFT + Poincaré Δt Phase Space
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(1.2.dp, primary.copy(alpha = 0.6f)),
                modifier = Modifier
                    .weight(1.25f)
                    .height(170.dp)
                    .testTag("fft_spectrum_canvas")
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "16-BIN HANN DFT",
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = primary
                        )
                        Text(
                            text = String.format(Locale.US, "PEAK %.1fHz", state.dominantFreqHz),
                            style = MonoMetricStyle.copy(fontSize = 10.sp),
                            color = secondary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val w = size.width
                        val h = size.height
                        listOf(0.25f, 0.5f, 0.75f).forEach { yPct ->
                            drawLine(
                                color = outline.copy(alpha = 0.16f),
                                start = Offset(0f, h * yPct),
                                end = Offset(w, h * yPct),
                                strokeWidth = 1f
                            )
                        }
                        val bins = state.spectrumBins.ifEmpty { List(16) { 0f } }
                        val count = bins.size.coerceAtLeast(1)
                        val gap = 3.dp.toPx()
                        val barW = ((w - gap * (count - 1)) / count.toFloat()).coerceAtLeast(2f)
                        val peakIdx = bins.indices.maxByOrNull { bins[it] } ?: 0
                        bins.forEachIndexed { idx, mag ->
                            val clamped = mag.coerceIn(0.04f, 1f)
                            val barH = clamped * h
                            val c = if (idx == peakIdx && state.sampleWindowCount >= 4) {
                                secondary
                            } else {
                                lerp(primary, VioletTilt, idx / count.toFloat())
                            }
                            drawRoundRect(
                                color = c.copy(alpha = 0.9f),
                                topLeft = Offset(idx * (barW + gap), h - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.US, "NYQ %.0f%%", state.nyquistHeadroomPct),
                            style = MonoMetricStyle.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = state.channelMode.label,
                            style = MonoMetricStyle.copy(fontSize = 9.sp),
                            color = VioletTilt
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(1.2.dp, VioletTilt.copy(alpha = 0.6f)),
                modifier = Modifier
                    .weight(1f)
                    .height(170.dp)
                    .testTag("fft_poincare_canvas")
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "POINCARÉ Δt",
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = VioletTilt
                        )
                        Text(
                            text = "${state.poincarePoints.size} PTS",
                            style = MonoMetricStyle.copy(fontSize = 10.sp),
                            color = secondary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        // Diagonal lock identity line dt_n == dt_{n+1}
                        drawLine(
                            color = outline.copy(alpha = 0.35f),
                            start = Offset(0f, h),
                            end = Offset(w, 0f),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dash
                        )
                        // 8.33ms (120Hz) & 16.67ms (60Hz) guides
                        val norm8 = (8.33f / 35f)
                        val norm16 = (16.67f / 35f)
                        drawCircle(
                            color = secondary.copy(alpha = 0.28f),
                            radius = 12.dp.toPx(),
                            center = Offset(norm8 * w, h - norm8 * h),
                            style = Stroke(1.dp.toPx())
                        )
                        drawCircle(
                            color = primary.copy(alpha = 0.22f),
                            radius = 12.dp.toPx(),
                            center = Offset(norm16 * w, h - norm16 * h),
                            style = Stroke(1.dp.toPx())
                        )
                        state.poincarePoints.forEach { pt ->
                            val x = (pt.dtPrevMs / 35f).coerceIn(0.03f, 0.97f) * w
                            val y = h - (pt.dtNextMs / 35f).coerceIn(0.03f, 0.97f) * h
                            drawCircle(
                                color = if (pt.isOutlier) errorColor else secondary,
                                radius = if (pt.isOutlier) 4.dp.toPx() else 3.dp.toPx(),
                                center = Offset(x, y)
                            )
                        }
                    }
                    Text(
                        text = "Δt(n) vs Δt(n+1) • 0..35ms",
                        style = MonoMetricStyle.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // Interactive Harmonic Capture Pad
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(
                1.5.dp,
                if (currentSample.isContact || currentSample.isHovering) secondary else primary.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 28.dp.toPx()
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

                    val hist = state.rawSignalHistory
                    if (hist.size >= 2) {
                        val minV = hist.minOrNull() ?: 0f
                        val maxV = hist.maxOrNull() ?: 1f
                        val span = (maxV - minV).coerceAtLeast(1e-3f)
                        val path = Path()
                        hist.forEachIndexed { idx, v ->
                            val px = (idx / (hist.size - 1).coerceAtLeast(1).toFloat()) * w
                            val norm = ((v - minV) / span).coerceIn(0f, 1f)
                            val py = h * 0.85f - norm * (h * 0.65f)
                            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(
                            path = path,
                            color = secondary,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "HARMONIC CAPTURE PAD",
                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = secondary
                    )
                    Text(
                        text = "Sweep S Pen steadily or modulate force to feed live 32-pt FFT",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("fft_capture_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("fft_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset FFT")
            }
            Button(
                onClick = onSaveReport,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletTilt),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("fft_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save DSP Log")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhysicsVectorLabScreen(
    state: PhysicsVectorLabState,
    currentSample: StylusTelemetrySample,
    onSelectShader: (PhysicsInkShader) -> Unit,
    onToggleVectorOverlay: () -> Unit,
    onMotionEvent: (MotionEvent) -> Unit,
    onReset: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("physics_vector_lab_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, secondary.copy(alpha = 0.72f)),
            modifier = Modifier.fillMaxWidth()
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
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            text = "Chromatic Physics Ink",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Real-time nib Newtons, ∫P·dt impulse, torque & curvature vectors",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onToggleVectorOverlay,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("physics_vector_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.showVectorOverlay) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "Toggle Vectors",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.showVectorOverlay) "Vectors ON" else "Vectors OFF", fontSize = 11.sp)
                    }
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            label = "FORCE",
                            value = String.format(Locale.US, "%.2f N", state.currentForceNewtons),
                            color = primary
                        ),
                        CockpitCellData(
                            label = "IMPULSE",
                            value = String.format(Locale.US, "%.0f N·ms", state.totalCumulativeImpulse),
                            color = secondary
                        ),
                        CockpitCellData(
                            label = "POWER",
                            value = String.format(Locale.US, "%.1f mW", state.instantPowerMw),
                            color = tertiary
                        ),
                        CockpitCellData(
                            label = "CURVE R",
                            value = if (state.curvatureRadiusPx >= 990f) "FLAT" else String.format(Locale.US, "%.0fpx", state.curvatureRadiusPx),
                            color = VioletTilt
                        )
                    ),
                    accentColor = secondary,
                    shape = RoundedCornerShape(10.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PhysicsInkShader.entries.forEach { shader ->
                        val active = state.shader == shader
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) secondary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.2.dp, if (active) secondary else outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectShader(shader) }
                                .testTag("physics_shader_${shader.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = shader.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) secondary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.5.dp, primary.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(275.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val gridStep = 32.dp.toPx()
                    var gx = gridStep
                    while (gx < w) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += gridStep
                    }
                    var gy = gridStep
                    while (gy < h) {
                        drawLine(outline.copy(alpha = 0.14f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += gridStep
                    }

                    state.segments.forEach { seg ->
                        val baseColor = when (seg.shader) {
                            PhysicsInkShader.VELOCITY_THERMAL -> lerp(primary, tertiary, seg.heatT)
                            PhysicsInkShader.FORCE_NEWTONS -> lerp(secondary, errorColor, seg.heatT)
                            PhysicsInkShader.CURVATURE_JERK -> lerp(secondary, VioletTilt, seg.heatT)
                            PhysicsInkShader.TILT_PRISM -> lerp(primary, VioletTilt, seg.heatT)
                        }
                        val strokeW = (2.2f + seg.pressure * 11f).dp.toPx()
                        drawLine(
                            color = baseColor,
                            start = Offset(seg.startX, seg.startY),
                            end = Offset(seg.endX, seg.endY),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }

                    if (state.showVectorOverlay && state.hasActiveCursor && (state.cursorX > 0f || state.cursorY > 0f)) {
                        val cx = state.cursorX.coerceIn(0f, w)
                        val cy = state.cursorY.coerceIn(0f, h)
                        // Force halo
                        val radius = (10f + state.currentForceNewtons * 6f).dp.toPx()
                        drawCircle(
                            color = secondary.copy(alpha = 0.35f),
                            radius = radius,
                            center = Offset(cx, cy),
                            style = Stroke(2.dp.toPx())
                        )
                        // Velocity tangent vector
                        val vecLen = hypot(state.vecVx, state.vecVy)
                        if (vecLen > 0.05f) {
                            val scale = 28.dp.toPx().coerceAtMost(vecLen * 18.dp.toPx())
                            val nx = state.vecVx / vecLen
                            val ny = state.vecVy / vecLen
                            drawLine(
                                color = tertiary,
                                start = Offset(cx, cy),
                                end = Offset(cx + nx * scale, cy + ny * scale),
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        // Tilt vector
                        val azRad = Math.toRadians(state.azimuthDeg.toDouble() - 90.0)
                        val tiltLen = (state.tiltDeg / 65f).coerceIn(0.15f, 1f) * 34.dp.toPx()
                        drawLine(
                            color = VioletTilt,
                            start = Offset(cx, cy),
                            end = Offset(
                                cx + cos(azRad).toFloat() * tiltLen,
                                cy + sin(azRad).toFloat() * tiltLen
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(
                        text = String.format(Locale.US, "TORQUE %.1f mN·m", state.angularTorqueMnm),
                        color = VioletTilt,
                        compact = true
                    )
                    StatusBadge(
                        text = String.format(Locale.US, "PEAK V %.2f px/ms", state.peakVelocityPxMs),
                        color = tertiary,
                        compact = true
                    )
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("physics_ink_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("physics_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Clear Ink")
            }
            Button(
                onClick = onSaveReport,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("physics_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Physics Log")
            }
        }
    }
}

@Composable
fun ParallaxOpticsLabScreen(
    state: ParallaxOpticsLabState,
    currentSample: StylusTelemetrySample,
    onSelectGlassThickness: (Float) -> Unit,
    onMotionEvent: (MotionEvent) -> Unit,
    onReset: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val glassOptions = listOf(
        Triple(0.4f, "0.4mm Bare", "parallax_glass_0_4"),
        Triple(0.8f, "0.8mm Curved", "parallax_glass_0_8"),
        Triple(1.2f, "1.2mm Glass", "parallax_glass_1_2")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("parallax_optics_lab_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, primary.copy(alpha = 0.72f)),
            modifier = Modifier.fillMaxWidth()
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
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            text = "3D Gimbal & Snell Optics Lab",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Real-time 3D stylus posture, optical refraction offset & 24-sector lock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusBadge(
                        text = "${state.sectors24Hit.size}/24 SECTORS",
                        color = if (state.sectors24Hit.size >= 16) secondary else primary
                    )
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData(
                            label = "PARALLAX",
                            value = String.format(Locale.US, "%.1f px", state.totalParallaxPx),
                            color = tertiary
                        ),
                        CockpitCellData(
                            label = "ΔX / ΔY",
                            value = String.format(Locale.US, "%.0f / %.0f", state.parallaxOffsetXPx, state.parallaxOffsetYPx),
                            color = primary
                        ),
                        CockpitCellData(
                            label = "TILT / AZ",
                            value = String.format(Locale.US, "%.0f° / %.0f°", state.currentTiltDeg, state.currentAzimuthDeg),
                            color = VioletTilt
                        ),
                        CockpitCellData(
                            label = "STABLE",
                            value = String.format(Locale.US, "%.0f%%", state.opticsStabilityPct),
                            color = secondary
                        )
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    glassOptions.forEach { (mm, label, tag) ->
                        val active = kotlin.math.abs(state.glassThicknessMm - mm) < 0.05f
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.2.dp, if (active) primary else outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectGlassThickness(mm) }
                                .testTag(tag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive 3D Gimbal & 24-Sector Azimuth Rose Canvas
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.5.dp, VioletTilt.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(275.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = min(size.width, size.height) * 0.42f

                    // 24 Azimuth sectors (15° slices)
                    val sweep = 15f
                    for (sec in 0 until 24) {
                        val hit = sec in state.sectors24Hit
                        val startAngle = sec * sweep - 90f
                        drawArc(
                            color = if (hit) secondary.copy(alpha = 0.26f) else outline.copy(alpha = 0.09f),
                            startAngle = startAngle,
                            sweepAngle = sweep - 1.5f,
                            useCenter = true,
                            topLeft = Offset(cx - maxR, cy - maxR),
                            size = Size(maxR * 2f, maxR * 2f)
                        )
                    }

                    // Concentric Tilt rings (20°, 40°, 60°)
                    listOf(0.33f, 0.66f, 1.0f).forEach { frac ->
                        drawCircle(
                            color = outline.copy(alpha = 0.30f),
                            radius = maxR * frac,
                            center = Offset(cx, cy),
                            style = Stroke(1.dp.toPx())
                        )
                    }

                    // Optical parallax offset trail
                    state.trailOffsets.forEachIndexed { idx, (ox, oy) ->
                        val alpha = ((idx + 1).toFloat() / state.trailOffsets.size.coerceAtLeast(1)) * 0.65f
                        drawCircle(
                            color = primary.copy(alpha = alpha),
                            radius = 3.dp.toPx(),
                            center = Offset(cx + ox * 1.8f, cy + oy * 1.8f)
                        )
                    }

                    // True nib center vs optical cover-glass reticle
                    drawCircle(
                        color = secondary,
                        radius = 5.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    val pxX = cx + state.parallaxOffsetXPx * 1.8f
                    val pxY = cy + state.parallaxOffsetYPx * 1.8f
                    drawLine(
                        color = tertiary,
                        start = Offset(cx, cy),
                        end = Offset(pxX, pxY),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawCircle(
                        color = tertiary,
                        radius = 7.dp.toPx(),
                        center = Offset(pxX, pxY),
                        style = Stroke(2.dp.toPx())
                    )

                    // 3D Isometric Stylus Body Projection
                    val tiltFrac = (state.currentTiltDeg / 75f).coerceIn(0.08f, 1f)
                    val azRad = Math.toRadians(state.currentAzimuthDeg.toDouble() - 90.0)
                    val barrelLen = (28f + tiltFrac * 86f).dp.toPx()
                    val tailX = cx + cos(azRad).toFloat() * barrelLen
                    val tailY = cy + sin(azRad).toFloat() * barrelLen - (state.currentHoverMm * 2.2f).coerceIn(0f, 34f)
                    drawLine(
                        brush = Brush.linearGradient(listOf(secondary, VioletTilt), Offset(cx, cy), Offset(tailX, tailY)),
                        start = Offset(cx, cy),
                        end = Offset(tailX, tailY),
                        strokeWidth = 8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = VioletTilt,
                        radius = 6.dp.toPx(),
                        center = Offset(tailX, tailY)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(
                        text = String.format(Locale.US, "MAX %.1fpx", state.maxParallaxPx),
                        color = tertiary,
                        compact = true
                    )
                    StatusBadge(
                        text = String.format(Locale.US, "Z %.1fmm", state.currentHoverMm),
                        color = primary,
                        compact = true
                    )
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("parallax_gimbal_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("parallax_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Gimbal")
            }
            Button(
                onClick = onSaveReport,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("parallax_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Optics Log")
            }
        }
    }
}
