package com.example.hardware

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.SynthScale
import com.example.data.model.SynthWaveform
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Real-time software synthesizer driven by S Pen coordinates, hover, pressure, tilt & barrel button.
 * Generates 16-bit 44.1kHz PCM waves via Android AudioTrack (no microphone or audio permission needed)
 * and renders normalized preview waveform buffers for the live oscilloscope/Lissajous visualizer.
 */
object EmrAudioSynthEngine {

    private const val SAMPLE_RATE = 44100
    private const val BUFFER_SAMPLES = 735 // ~16.6ms frame chunk for low-latency stylus modulation

    private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val PENTATONIC_OFFSETS = intArrayOf(0, 2, 4, 7, 9)
    private val DORIAN_OFFSETS = intArrayOf(0, 2, 3, 5, 7, 9, 10)

    data class PitchResult(
        val frequencyHz: Float,
        val noteName: String,
        val normalizedPitch: Float
    )

    fun mapPositionToPitch(normX: Float, normY: Float, scale: SynthScale): PitchResult {
        val clampedX = normX.coerceIn(0f, 1f)
        val clampedY = normY.coerceIn(0f, 1f)
        // Combine horizontal pitch sweep with slight vertical octave tilt (C3=48 to C6=84 MIDI)
        val pitchBlend = (clampedX * 0.78f + (1f - clampedY) * 0.22f).coerceIn(0f, 1f)
        val rawMidi = 48f + pitchBlend * 36f // 3 octaves: C3..C6

        val quantizedMidi: Float = when (scale) {
            SynthScale.CONTINUOUS -> rawMidi
            SynthScale.CHROMATIC -> rawMidi.roundToInt().toFloat()
            SynthScale.PENTATONIC -> quantizeToScale(rawMidi, PENTATONIC_OFFSETS)
            SynthScale.CYBER_DORIAN -> quantizeToScale(rawMidi, DORIAN_OFFSETS)
        }

        val freqHz = (440.0 * 2.0.pow((quantizedMidi - 69.0) / 12.0)).toFloat().coerceIn(120f, 1200f)
        val midiInt = quantizedMidi.roundToInt().coerceIn(24, 108)
        val octave = (midiInt / 12) - 1
        val noteName = "${NOTE_NAMES[midiInt % 12]}$octave"
        return PitchResult(
            frequencyHz = freqHz,
            noteName = noteName,
            normalizedPitch = pitchBlend
        )
    }

    private fun quantizeToScale(rawMidi: Float, scaleIntervals: IntArray): Float {
        val base = rawMidi.roundToInt()
        val octaveBase = floor(base / 12.0).toInt() * 12
        var best = octaveBase
        var bestDist = 999f
        for (octShift in -1..1) {
            val oct = octaveBase + octShift * 12
            for (interval in scaleIntervals) {
                val candidate = oct + interval
                val dist = kotlin.math.abs(rawMidi - candidate)
                if (dist < bestDist) {
                    bestDist = dist
                    best = candidate
                }
            }
        }
        return best.toFloat()
    }

    fun generatePreviewSamples(
        waveform: SynthWaveform,
        frequencyHz: Float,
        pressure: Float,
        tiltDeg: Float,
        chordHold: Boolean,
        count: Int = 72
    ): List<Float> {
        val amp = (0.28f + pressure.coerceIn(0f, 1f) * 0.72f).coerceIn(0.20f, 1.0f)
        val fmIndex = (tiltDeg / 90f).coerceIn(0f, 1f) * 2.2f
        val cycles = (frequencyHz / 220f).coerceIn(1.0f, 4.5f)
        return List(count) { i ->
            val t = i.toFloat() / (count - 1).coerceAtLeast(1)
            val phase = 2f * PI.toFloat() * cycles * t
            val base = when (waveform) {
                SynthWaveform.SINE_THEREMIN -> sin(phase)
                SynthWaveform.HARMONIC_BRASS -> (
                    sin(phase) +
                        0.45f * pressure * sin(2f * phase) +
                        0.28f * pressure * sin(3f * phase)
                    ) / (1f + 0.73f * pressure)
                SynthWaveform.TILT_FM_BELL -> sin(phase + fmIndex * sin(2f * phase))
                SynthWaveform.CYBER_SAW -> {
                    val saw = ((cycles * t) % 1f) * 2f - 1f
                    (saw * 0.65f + sin(phase) * 0.35f)
                }
            }
            val withChord = if (chordHold) {
                (base * 0.65f + sin(phase * 1.5f) * 0.25f + sin(phase * 2f) * 0.15f)
            } else {
                base
            }
            (withChord * amp).coerceIn(-1f, 1f)
        }
    }

    class LiveAudioPlayer(private val scope: CoroutineScope) {
        @Volatile
        private var targetFreqHz: Float = 440f

        @Volatile
        private var targetGain: Float = 0f

        @Volatile
        private var targetTiltIndex: Float = 0f

        @Volatile
        private var targetPressure: Float = 0.5f

        @Volatile
        private var activeWaveform: SynthWaveform = SynthWaveform.SINE_THEREMIN

        @Volatile
        private var chordEnabled: Boolean = false

        @Volatile
        private var audioEnabled: Boolean = true

        @Volatile
        private var lastVoiceUpdateMs: Long = 0L

        private var playbackJob: Job? = null

        fun updateVoice(
            frequencyHz: Float,
            gain: Float,
            pressure: Float,
            tiltDeg: Float,
            waveform: SynthWaveform,
            chordHold: Boolean,
            enabled: Boolean
        ) {
            targetFreqHz = frequencyHz.coerceIn(110f, 1320f)
            targetGain = gain.coerceIn(0f, 0.9f)
            targetPressure = pressure.coerceIn(0f, 1f)
            targetTiltIndex = (tiltDeg / 90f).coerceIn(0f, 1f) * 2.4f
            activeWaveform = waveform
            chordEnabled = chordHold
            audioEnabled = enabled
            lastVoiceUpdateMs = System.currentTimeMillis()
            if (enabled && gain > 0.01f && playbackJob?.isActive != true) {
                startLoopIfNeeded()
            }
        }

        fun silence() {
            targetGain = 0f
        }

        fun release() {
            targetGain = 0f
            playbackJob?.cancel()
            playbackJob = null
        }

        private fun startLoopIfNeeded() {
            if (playbackJob?.isActive == true) return
            playbackJob = scope.launch(Dispatchers.Default) {
                var track: AudioTrack? = null
                try {
                    val minBuf = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(BUFFER_SAMPLES * 4)

                    track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(minBuf)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()

                    track.play()
                    val pcm = ShortArray(BUFFER_SAMPLES)
                    var phase = 0.0
                    var phaseFifth = 0.0
                    var smoothGain = 0f
                    var smoothFreq = targetFreqHz

                    while (isActive) {
                        val now = System.currentTimeMillis()
                        val voiceTimedOut = (now - lastVoiceUpdateMs) > 220L && !chordEnabled
                        val desiredGain = if (audioEnabled && !voiceTimedOut) targetGain else 0f

                        if (desiredGain <= 0.002f && smoothGain <= 0.002f) {
                            delay(24)
                            continue
                        }

                        val wf = activeWaveform
                        val fmIdx = targetTiltIndex
                        val press = targetPressure
                        val chord = chordEnabled
                        val goalFreq = targetFreqHz

                        for (i in 0 until BUFFER_SAMPLES) {
                            smoothGain += (desiredGain - smoothGain) * 0.025f
                            smoothFreq += (goalFreq - smoothFreq) * 0.03f
                            val step = 2.0 * PI * smoothFreq / SAMPLE_RATE
                            phase = (phase + step) % (2.0 * PI)
                            phaseFifth = (phaseFifth + step * 1.5) % (2.0 * PI)

                            val rawSample = when (wf) {
                                SynthWaveform.SINE_THEREMIN -> sin(phase)
                                SynthWaveform.HARMONIC_BRASS -> (
                                    sin(phase) +
                                        0.42 * press * sin(2.0 * phase) +
                                        0.25 * press * sin(3.0 * phase)
                                    ) / (1.0 + 0.67 * press)
                                SynthWaveform.TILT_FM_BELL -> sin(phase + fmIdx * sin(2.0 * phase))
                                SynthWaveform.CYBER_SAW -> {
                                    val saw = (phase / PI) - 1.0
                                    saw * 0.6 + sin(phase) * 0.4
                                }
                            }
                            val mixed = if (chord) {
                                rawSample * 0.68 + sin(phaseFifth) * 0.22 + sin(2.0 * phase) * 0.10
                            } else {
                                rawSample
                            }
                            val scaled = (mixed * smoothGain * 14000.0).toInt().coerceIn(-32767, 32767)
                            pcm[i] = scaled.toShort()
                        }

                        val written = track.write(pcm, 0, pcm.size)
                        if (written < 0) {
                            delay(30)
                        }
                    }
                } catch (_: Throwable) {
                    // Headless JVM / Robolectric or restricted audio environments fall back silently to visual synth
                } finally {
                    runCatching {
                        track?.pause()
                        track?.flush()
                        track?.release()
                    }
                }
            }
        }
    }
}
