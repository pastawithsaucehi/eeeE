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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import com.example.data.model.EmrSynthState
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.SynthScale
import com.example.data.model.SynthWaveform
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmrSynthLabScreen(
    state: EmrSynthState,
    currentSample: StylusTelemetrySample,
    onSelectWaveform: (SynthWaveform) -> Unit,
    onSelectScale: (SynthScale) -> Unit,
    onToggleAudio: () -> Unit,
    onToggleChordHold: () -> Unit,
    onTriggerDemoPluck: () -> Unit,
    onMotionEvent: (width: Float, height: Float, event: MotionEvent) -> Unit,
    onReset: () -> Unit,
    onSaveSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val bgColor = MaterialTheme.colorScheme.background

    val phaseShift by rememberInfiniteTransition(label = "synth_phase").animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lissajous_phase"
    )

    var padWidth by remember { mutableFloatStateOf(0f) }
    var padHeight by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("emr_synth_lab_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Sonic Lab Hero Header
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, VioletTilt.copy(alpha = 0.85f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                VioletTilt.copy(alpha = 0.18f),
                                MaterialTheme.colorScheme.surface,
                                primary.copy(alpha = 0.14f)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "EMR Synth Lab",
                            tint = VioletTilt,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "S Pen EMR Theremin & Sonic Synth",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.statusLabel,
                                style = MonoMetricStyle.copy(fontSize = 10.sp),
                                color = if (state.isPlaying) secondary else primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusBadge(
                        text = String.format(Locale.US, "%s • %.0fHz", state.currentNoteName, state.currentFrequencyHz),
                        color = if (state.isPlaying) secondary else VioletTilt
                    )
                }

                // Controls: Audio Output & Barrel Chord Hold
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onToggleAudio,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, if (state.audioEnabled) secondary else outline),
                        modifier = Modifier.testTag("synth_audio_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.audioEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = "Toggle audio output",
                            tint = if (state.audioEnabled) secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (state.audioEnabled) "Audio ON" else "Visual Only",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    OutlinedButton(
                        onClick = onToggleChordHold,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, if (state.chordHoldActive) tertiary else outline),
                        modifier = Modifier.testTag("synth_chord_hold_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = "Chord hold",
                            tint = if (state.chordHoldActive) tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (state.chordHoldActive) "Chord Latch: ON" else "Chord Latch: OFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                // Waveform Engine Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("synth_waveform_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SynthWaveform.entries.forEach { wf ->
                        val active = state.waveform == wf
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) VioletTilt.copy(alpha = 0.22f) else bgColor,
                            border = BorderStroke(1.dp, if (active) VioletTilt else outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectWaveform(wf) }
                                .testTag("synth_waveform_${wf.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = wf.label,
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
                }

                // Musical Scale Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("synth_scale_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SynthScale.entries.forEach { sc ->
                        val active = state.scale == sc
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) primary.copy(alpha = 0.22f) else bgColor,
                            border = BorderStroke(1.dp, if (active) primary else outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectScale(sc) }
                                .testTag("synth_scale_${sc.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sc.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. 4-Cell Live Synth Telemetry Matrix
        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("NOTE / HZ", "${state.currentNoteName} ${state.currentFrequencyHz.toInt()}", secondary),
                CockpitCellData("GAIN / PRESS", "${(state.gainLevel * 100f).toInt()}%", primary),
                CockpitCellData("FM / TILT", String.format(Locale.US, "%.2f", state.fmHarmonicIndex), VioletTilt),
                CockpitCellData("FRAMES", "${state.totalSynthFrames}", tertiary)
            ),
            accentColor = VioletTilt,
            shape = RoundedCornerShape(9.dp)
        )

        // 3. Interactive Sonic Fretboard & Hover Theremin Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bgColor,
            border = BorderStroke(1.5.dp, primary.copy(alpha = 0.78f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { sz ->
                        padWidth = sz.width.toFloat()
                        padHeight = sz.height.toFloat()
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Musical Octave & Fret Lines
                    val fretCount = 12
                    for (i in 1 until fretCount) {
                        val x = w * (i.toFloat() / fretCount)
                        val isOctave = i % 4 == 0
                        drawLine(
                            color = if (isOctave) VioletTilt.copy(alpha = 0.38f) else outline.copy(alpha = 0.16f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = if (isOctave) 2f else 1f
                        )
                    }
                    listOf(0.25f, 0.5f, 0.75f).forEach { yf ->
                        drawLine(
                            color = outline.copy(alpha = 0.14f),
                            start = Offset(0f, h * yf),
                            end = Offset(w, h * yf),
                            strokeWidth = 1f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                    }

                    // Recent Note History Ribbon
                    val notes = state.recentNotes
                    if (notes.size >= 2) {
                        val ribbon = Path()
                        notes.forEachIndexed { idx, pt ->
                            val px = pt.normX * w
                            val py = pt.normY * h
                            if (idx == 0) ribbon.moveTo(px, py) else ribbon.lineTo(px, py)
                        }
                        drawPath(
                            path = ribbon,
                            color = VioletTilt.copy(alpha = 0.7f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    notes.forEachIndexed { idx, pt ->
                        val frac = (idx + 1).toFloat() / notes.size.coerceAtLeast(1)
                        val dotCol = if (pt.isHover) primary else secondary
                        drawCircle(
                            color = dotCol.copy(alpha = (0.22f + frac * 0.55f).coerceIn(0.15f, 0.8f)),
                            radius = (4f + pt.pressure * 12f).dp.toPx(),
                            center = Offset(pt.normX * w, pt.normY * h)
                        )
                    }

                    // Active Stylus Sonic Halo
                    val cx = state.cursorNormX.coerceIn(0f, 1f) * w
                    val cy = state.cursorNormY.coerceIn(0f, 1f) * h
                    val haloColor = if (state.isHoverVoice) primary else secondary
                    drawCircle(
                        color = haloColor.copy(alpha = if (state.isPlaying) 0.25f else 0.10f),
                        radius = (18f + state.gainLevel * 28f).dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = haloColor,
                        radius = (9f + state.gainLevel * 10f).dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                Text(
                    text = "X/Hover = Pitch (${state.scale.label}) • Pressure = Harmonics • Tilt = FM • Barrel = Chord",
                    style = MonoMetricStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("synth_sonic_pad"),
                    onMotionEvent = { ev -> onMotionEvent(padWidth, padHeight, ev) }
                )
            }
        }

        // 4. Dual Oscilloscope + Lissajous Phase Harmonic Visualizer
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, secondary.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("synth_oscilloscope_card")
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
                        text = "Live PCM Waveform & Lissajous Phase Scope",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = state.waveform.label,
                        color = VioletTilt
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left 65%: Live Synthesized Waveform
                    Box(
                        modifier = Modifier
                            .weight(0.65f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val midY = h / 2f
                            drawLine(outline.copy(alpha = 0.25f), Offset(0f, midY), Offset(w, midY), 1f)

                            val samples = state.waveformPreview
                            if (samples.size >= 2) {
                                val wavePath = Path()
                                samples.forEachIndexed { idx, amp ->
                                    val x = w * (idx.toFloat() / (samples.size - 1))
                                    val y = midY - amp.coerceIn(-1f, 1f) * (h * 0.42f)
                                    if (idx == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                                }
                                drawPath(
                                    path = wavePath,
                                    color = if (state.isHoverVoice) primary else secondary,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    // Right 35%: Harmonic Lissajous Loop
                    Box(
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val cx = w / 2f
                            val cy = h / 2f
                            val rx = w * 0.38f
                            val ry = h * 0.38f
                            val ratioY = if (state.chordHoldActive) 3f else (2f + state.fmHarmonicIndex.coerceIn(0f, 2f))
                            val lissajous = Path()
                            val steps = 96
                            for (i in 0..steps) {
                                val t = (i.toFloat() / steps) * (2f * PI.toFloat())
                                val lx = cx + rx * sin(2f * t + phaseShift) * (0.45f + state.gainLevel * 0.55f)
                                val ly = cy + ry * cos(ratioY * t) * (0.45f + currentSample.pressure.coerceAtLeast(0.25f) * 0.55f)
                                if (i == 0) lissajous.moveTo(lx, ly) else lissajous.lineTo(lx, ly)
                            }
                            drawPath(
                                path = lissajous,
                                color = Color(0xFFA78BFA),
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        // 5. Actions Row
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onTriggerDemoPluck,
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletTilt),
                modifier = Modifier.testTag("synth_test_pluck_button")
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Pulse Synth Note")
            }
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.testTag("synth_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
            OutlinedButton(
                onClick = onSaveSession,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.testTag("synth_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Log")
            }
        }
    }
}
