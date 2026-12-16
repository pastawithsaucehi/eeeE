package com.example.hardware

import com.example.data.model.FftChannelMode
import com.example.data.model.ParallaxOpticsLabState
import com.example.data.model.PhysicsInkShader
import com.example.data.model.PhysicsStrokeSegment
import com.example.data.model.PhysicsVectorLabState
import com.example.data.model.PoincarePoint
import com.example.data.model.QuantumFftLabState
import com.example.data.model.StylusTelemetrySample
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure-Kotlin real-time DSP Spectrum (32-point Hann-windowed DFT), Poincaré Δt phase-space analyzer,
 * and Optical Parallax + Physics Ink vector kinematics engines.
 */
object SignalSpectrumEngine {

    fun computeSpectrum(
        samples: List<Float>,
        samplingHz: Float,
        dtHistoryMs: List<Float>,
        channelMode: FftChannelMode,
        previousState: QuantumFftLabState
    ): QuantumFftLabState {
        val window = samples.takeLast(32)
        val n = window.size
        val safeFs = samplingHz.coerceIn(60f, 480f)

        val bins: List<Float>
        val dominantHz: Float
        val snrDb: Float
        val thdPct: Float
        val adcEnob: Float

        if (n < 4) {
            bins = List(16) { 0f }
            dominantHz = 0f
            snrDb = 0f
            thdPct = 0f
            adcEnob = 12.0f
        } else {
            val mean = window.average().toFloat()
            val centered = FloatArray(n) { i ->
                val hann = 0.5f * (1f - cos((2.0 * PI * i) / (n - 1).coerceAtLeast(1)).toFloat())
                (window[i] - mean) * hann
            }

            val mags = FloatArray(16) { k ->
                val freqBin = k + 1 // k=1..16 (skip DC)
                if (freqBin >= n) {
                    0f
                } else {
                    var re = 0.0
                    var im = 0.0
                    for (t in 0 until n) {
                        val angle = 2.0 * PI * freqBin * t / n.toDouble()
                        re += centered[t] * cos(angle)
                        im -= centered[t] * sin(angle)
                    }
                    sqrt(re * re + im * im).toFloat() / n.toFloat()
                }
            }

            val peakMag = mags.maxOrNull()?.coerceAtLeast(1e-4f) ?: 1e-4f
            bins = mags.map { (it / peakMag).coerceIn(0.03f, 1f) }

            var peakIdx = 0
            for (i in 1 until mags.size) {
                if (mags[i] > mags[peakIdx]) peakIdx = i
            }
            dominantHz = ((peakIdx + 1).toFloat() / n.toFloat()) * safeFs

            val signalPow = mags[peakIdx] * mags[peakIdx]
            var noisePow = 0f
            var harmonicPow = 0f
            for (i in mags.indices) {
                if (i != peakIdx) {
                    val p = mags[i] * mags[i]
                    noisePow += p
                    if (i == (peakIdx * 2 + 1) || i == (peakIdx * 3 + 2)) {
                        harmonicPow += p
                    }
                }
            }
            val rawSnr = if (noisePow > 1e-8f) {
                (10.0 * log10((signalPow / noisePow).coerceAtLeast(1.0f).toDouble())).toFloat()
            } else {
                68.0f
            }
            snrDb = rawSnr.coerceIn(18f, 74f)
            thdPct = if (signalPow > 1e-8f) {
                (sqrt(harmonicPow / signalPow) * 100f).coerceIn(0.2f, 28f)
            } else {
                0.5f
            }
            adcEnob = ((snrDb - 1.76f) / 6.02f + 1.4f).coerceIn(7.2f, 12.0f)
        }

        // Poincaré phase plot (dt_{n-1} vs dt_n)
        val dtSlice = dtHistoryMs.takeLast(32)
        val medianDt = if (dtSlice.isEmpty()) 8.33f else {
            val sorted = dtSlice.sorted()
            sorted[sorted.size / 2].coerceAtLeast(1f)
        }
        val poincare = if (dtSlice.size >= 2) {
            (1 until dtSlice.size).map { idx ->
                val prev = dtSlice[idx - 1].coerceIn(0.5f, 35f)
                val curr = dtSlice[idx].coerceIn(0.5f, 35f)
                val isOutlier = abs(curr - medianDt) > max(4.5f, medianDt * 0.48f)
                PoincarePoint(dtPrevMs = prev, dtNextMs = curr, isOutlier = isOutlier)
            }
        } else {
            previousState.poincarePoints
        }
        val tightness = if (poincare.isEmpty()) {
            100f
        } else {
            val inliers = poincare.count { !it.isOutlier }
            ((inliers.toFloat() / poincare.size.toFloat()) * 100f).coerceIn(0f, 100f)
        }
        val nyquistRatio = ((1f - (dominantHz / (safeFs * 0.5f)).coerceIn(0f, 0.9f)) * 100f).coerceIn(10f, 100f)

        val banner = if (n < 4) {
            "Sweep S Pen across Harmonic Pad to lock 32-pt Hann DFT (${channelMode.label})"
        } else {
            String.format(
                Locale.US,
                "%s • Peak %.1fHz • SNR %.1fdB • ENOB %.1f-bit • THD %.1f%%",
                channelMode.label,
                dominantHz,
                snrDb,
                adcEnob,
                thdPct
            )
        }

        return previousState.copy(
            channelMode = channelMode,
            spectrumBins = bins,
            dominantFreqHz = dominantHz,
            snrDb = snrDb,
            thdPct = thdPct,
            adcEnobBits = adcEnob,
            nyquistHeadroomPct = nyquistRatio,
            poincarePoints = poincare,
            poincareTightnessPct = tightness,
            sampleWindowCount = n,
            rawSignalHistory = window,
            statusBanner = banner
        )
    }

    fun stepPhysicsInk(
        prev: PhysicsVectorLabState,
        sample: StylusTelemetrySample,
        prevSample: StylusTelemetrySample?,
        prevPrevSample: StylusTelemetrySample?,
        dtMs: Float,
        isDownOrMove: Boolean,
        isNewStroke: Boolean
    ): PhysicsVectorLabState {
        val dtSec = (dtMs / 1000f).coerceIn(0.001f, 0.08f)
        val effPressure = if (sample.isContact && sample.toolKind == com.example.data.model.StylusToolKind.FINGER && sample.pressure <= 0.02f) {
            0.22f
        } else {
            sample.pressure.coerceIn(0f, 1.2f)
        }
        // Nominal EMR nib force calibration: 0..4096 maps up to ~4.2 Newtons
        val forceN = (effPressure * 4.2f)
        val velPxMs = sample.velocityPxMs.coerceIn(0f, 45f)
        val impulse = forceN * dtMs // N*ms
        val powerMw = forceN * velPxMs * 1.5f
        val leverMm = 9.5f * sin(Math.toRadians(sample.tiltDeg.toDouble())).toFloat()
        val torqueMnm = forceN * abs(leverMm)

        // Osculating radius of curvature from 3 consecutive points
        val curvatureRadius = if (prevSample != null && prevPrevSample != null && !isNewStroke) {
            val ax = prevPrevSample.x
            val ay = prevPrevSample.y
            val bx = prevSample.x
            val by = prevSample.y
            val cx = sample.x
            val cy = sample.y
            val ab = hypot(bx - ax, by - ay)
            val bc = hypot(cx - bx, cy - by)
            val ac = hypot(cx - ax, cy - ay)
            val cross = abs((bx - ax) * (cy - ay) - (by - ay) * (cx - ax))
            if (cross > 0.8f) {
                ((ab * bc * ac) / (2f * cross)).coerceIn(8f, 999f)
            } else {
                999f
            }
        } else {
            999f
        }

        val dx = if (prevSample != null && !isNewStroke) sample.x - prevSample.x else 0f
        val dy = if (prevSample != null && !isNewStroke) sample.y - prevSample.y else 0f
        val vx = dx / dtMs.coerceAtLeast(1f)
        val vy = dy / dtMs.coerceAtLeast(1f)

        val heatT = when (prev.shader) {
            PhysicsInkShader.VELOCITY_THERMAL -> (velPxMs / 6.5f).coerceIn(0f, 1f)
            PhysicsInkShader.FORCE_NEWTONS -> (forceN / 4.2f).coerceIn(0f, 1f)
            PhysicsInkShader.CURVATURE_JERK -> (1f - (curvatureRadius / 280f).coerceIn(0f, 1f))
            PhysicsInkShader.TILT_PRISM -> (sample.tiltDeg / 65f).coerceIn(0f, 1f)
        }

        val nextSegments = if (isDownOrMove && prevSample != null && !isNewStroke && hypot(dx, dy) > 0.5f) {
            val seg = PhysicsStrokeSegment(
                startX = prevSample.x,
                startY = prevSample.y,
                endX = sample.x,
                endY = sample.y,
                pressure = sample.pressure.coerceIn(0.08f, 1f),
                heatT = heatT,
                tiltDeg = sample.tiltDeg,
                shader = prev.shader
            )
            (prev.segments + seg).takeLast(420)
        } else {
            prev.segments
        }

        return prev.copy(
            currentForceNewtons = forceN,
            currentImpulseNms = impulse,
            totalCumulativeImpulse = prev.totalCumulativeImpulse + (if (isDownOrMove) impulse else 0f),
            instantPowerMw = powerMw,
            angularTorqueMnm = torqueMnm,
            curvatureRadiusPx = curvatureRadius,
            peakVelocityPxMs = max(prev.peakVelocityPxMs, velPxMs),
            vecVx = vx,
            vecVy = vy,
            tiltDeg = sample.tiltDeg,
            azimuthDeg = sample.orientationDeg,
            cursorX = sample.x,
            cursorY = sample.y,
            hasActiveCursor = sample.isContact || sample.isHovering,
            segments = nextSegments,
            sampleCount = prev.sampleCount + 1
        )
    }

    fun stepParallaxOptics(
        prev: ParallaxOpticsLabState,
        sample: StylusTelemetrySample
    ): ParallaxOpticsLabState {
        // Effective optical path = glassThicknessMm * n_eff + hover Z component (mm)
        val nGlass = 1.52f
        val effectiveThicknessMm = prev.glassThicknessMm + sample.hoverDistance.coerceIn(0f, 20f) * 0.25f
        val tiltRad = Math.toRadians(sample.tiltDeg.coerceIn(0f, 80f).toDouble())
        val refractedSin = (sin(tiltRad) / nGlass).coerceIn(-0.99, 0.99)
        val refractedTan = (refractedSin / sqrt(max(1e-4, 1.0 - refractedSin * refractedSin))).toFloat()
        // ~16 px/mm density scaling
        val pxPerMm = 16.0f
        val totalParallaxPx = (effectiveThicknessMm * refractedTan * pxPerMm).coerceIn(0f, 68f)
        val azRad = Math.toRadians(sample.orientationDeg.toDouble() - 90.0)
        val offX = (cos(azRad) * totalParallaxPx).toFloat()
        val offY = (sin(azRad) * totalParallaxPx).toFloat()

        val normAz = ((sample.orientationDeg % 360f) + 360f) % 360f
        val sector = (normAz / 15f).toInt().coerceIn(0, 23)
        val nextSectors = if (sample.tiltDeg >= 4f || sample.isContact || sample.isHovering) {
            prev.sectors24Hit + sector
        } else {
            prev.sectors24Hit
        }
        val nextTrail = (prev.trailOffsets + (offX to offY)).takeLast(48)
        val deltaJump = prev.trailOffsets.lastOrNull()?.let { (lx, ly) ->
            hypot(offX - lx, offY - ly)
        } ?: 0f
        val stability = (100f - deltaJump * 1.4f).coerceIn(35f, 100f)

        return prev.copy(
            currentTiltDeg = sample.tiltDeg,
            currentAzimuthDeg = normAz,
            currentHoverMm = sample.hoverDistance,
            parallaxOffsetXPx = offX,
            parallaxOffsetYPx = offY,
            totalParallaxPx = totalParallaxPx,
            maxParallaxPx = max(prev.maxParallaxPx, totalParallaxPx),
            sectors24Hit = nextSectors,
            opticsStabilityPct = prev.opticsStabilityPct * 0.7f + stability * 0.3f,
            sampleCount = prev.sampleCount + 1,
            trailOffsets = nextTrail
        )
    }
}
