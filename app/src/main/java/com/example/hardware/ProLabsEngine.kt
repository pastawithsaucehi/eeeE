package com.example.hardware

import com.example.data.model.CurveSandboxSegment
import com.example.data.model.MagnetAnomalyDot
import com.example.data.model.MagnetInterferenceMapState
import com.example.data.model.MagnetMapCell
import com.example.data.model.NibHealthAnalyzerState
import com.example.data.model.NibHealthTrailPoint
import com.example.data.model.NibHysteresisPoint
import com.example.data.model.NibSkipMarker
import com.example.data.model.PressureCurveLabState
import com.example.data.model.PressureCurvePreset
import com.example.data.model.StylusTelemetrySample
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object ProLabsEngine {

    fun presetControlPoints(preset: PressureCurvePreset): Triple<Float, Float, Float> = when (preset) {
        PressureCurvePreset.LINEAR -> Triple(0.25f, 0.50f, 0.75f)
        PressureCurvePreset.SOFT_TOUCH -> Triple(0.45f, 0.72f, 0.89f)
        PressureCurvePreset.FIRM_PRO -> Triple(0.11f, 0.30f, 0.58f)
        PressureCurvePreset.CALLIGRAPHY_S -> Triple(0.14f, 0.52f, 0.88f)
        PressureCurvePreset.CUSTOM -> Triple(0.25f, 0.50f, 0.75f)
    }

    fun computeGammaApprox(p2Y: Float): Float {
        val clamped = p2Y.coerceIn(0.05f, 0.95f)
        return (ln(clamped.toDouble()) / ln(0.5)).toFloat().coerceIn(0.2f, 3.8f)
    }

    /**
     * Smooth monotonic-safe Catmull-Rom / cubic Hermite evaluation across:
     * (deadZoneLow, 0), (0.25, p1Y), (0.50, p2Y), (0.75, p3Y), (saturationHigh, 1).
     */
    fun evaluatePressureCurve(rawPressure: Float, state: PressureCurveLabState): Float {
        val r = rawPressure.coerceIn(0f, 1.2f)
        if (r <= 0f) return 0f
        val x0 = state.deadZoneLow.coerceIn(0f, 0.18f)
        val x4 = state.saturationHigh.coerceIn(0.82f, 1f)
        if (r <= x0) return 0f
        if (r >= x4) return 1f

        val xs = floatArrayOf(x0, 0.25f, 0.50f, 0.75f, x4)
        val ys = floatArrayOf(
            0f,
            state.p1Y.coerceIn(0.02f, 0.98f),
            state.p2Y.coerceIn(0.02f, 0.98f),
            state.p3Y.coerceIn(0.02f, 0.98f),
            1f
        )

        var seg = 0
        for (i in 0 until 4) {
            if (r >= xs[i] && r <= xs[i + 1]) {
                seg = i
                break
            }
        }
        val span = (xs[seg + 1] - xs[seg]).coerceAtLeast(0.001f)
        val t = ((r - xs[seg]) / span).coerceIn(0f, 1f)

        // Tangents for smooth C1 continuity without overshoot
        fun slopeAt(i: Int): Float {
            return when (i) {
                0 -> (ys[1] - ys[0]) / (xs[1] - xs[0]).coerceAtLeast(0.001f)
                4 -> (ys[4] - ys[3]) / (xs[4] - xs[3]).coerceAtLeast(0.001f)
                else -> 0.5f * (
                    (ys[i + 1] - ys[i]) / (xs[i + 1] - xs[i]).coerceAtLeast(0.001f) +
                        (ys[i] - ys[i - 1]) / (xs[i] - xs[i - 1]).coerceAtLeast(0.001f)
                    )
            }.coerceAtLeast(0f)
        }

        val m0 = slopeAt(seg) * span
        val m1 = slopeAt(seg + 1) * span
        val t2 = t * t
        val t3 = t2 * t
        val h00 = 2f * t3 - 3f * t2 + 1f
        val h10 = t3 - 2f * t2 + t
        val h01 = -2f * t3 + 3f * t2
        val h11 = t3 - t2

        val y = h00 * ys[seg] + h10 * m0 + h01 * ys[seg + 1] + h11 * m1
        return y.coerceIn(0f, 1f)
    }

    fun stepPressureSandbox(
        prevState: PressureCurveLabState,
        prevNormX: Float,
        prevNormY: Float,
        currNormX: Float,
        currNormY: Float,
        rawPressure: Float,
        tiltDeg: Float,
        isNewStroke: Boolean,
        hasPrevPoint: Boolean
    ): PressureCurveLabState {
        val mapped = evaluatePressureCurve(rawPressure, prevState)
        val updatedSegments = if (!isNewStroke && hasPrevPoint) {
            val next = prevState.segments + CurveSandboxSegment(
                startX = prevNormX.coerceIn(0f, 1f),
                startY = prevNormY.coerceIn(0f, 1f),
                endX = currNormX.coerceIn(0f, 1f),
                endY = currNormY.coerceIn(0f, 1f),
                rawPressure = rawPressure.coerceIn(0f, 1f),
                mappedPressure = mapped,
                tiltDeg = tiltDeg
            )
            if (next.size > 480) next.takeLast(480) else next
        } else {
            prevState.segments
        }

        return prevState.copy(
            lastRawPressure = rawPressure.coerceIn(0f, 1f),
            lastMappedPressure = mapped,
            lastRaw4096 = (rawPressure.coerceIn(0f, 1f) * 4096f).toInt().coerceIn(0, 4096),
            lastMapped4096 = (mapped * 4096f).toInt().coerceIn(0, 4096),
            gammaApprox = computeGammaApprox(prevState.p2Y),
            sampleCount = prevState.sampleCount + 1,
            segments = updatedSegments
        )
    }

    data class NibHealthWorking(
        var lastUpTimestampMs: Long = 0L,
        var lastPressure: Float = 0f,
        var peakStrokePressure: Float = 0f,
        var ascendingSamples: MutableList<Int> = mutableListOf(),
        var descendingSamples: MutableList<Int> = mutableListOf(),
        var lateralDeviationsPx: MutableList<Float> = mutableListOf(),
        var velocitySamples: MutableList<Float> = mutableListOf(),
        var prevX: Float = Float.NaN,
        var prevY: Float = Float.NaN,
        var prevPrevX: Float = Float.NaN,
        var prevPrevY: Float = Float.NaN
    )

    fun stepNibHealth(
        prev: NibHealthAnalyzerState,
        work: NibHealthWorking,
        sample: StylusTelemetrySample,
        normX: Float,
        normY: Float,
        isDown: Boolean,
        isMove: Boolean,
        isUpOrCancel: Boolean,
        nowMs: Long
    ): NibHealthAnalyzerState {
        val rawP = sample.pressure.coerceIn(0f, 1f)
        val p4096 = (rawP * 4096f).toInt().coerceIn(0, 4096)

        var strokeCount = prev.strokeCount
        var iaf4096 = prev.initialActivation4096
        var microSkips = prev.microSkipCount
        var chatterBounces = prev.chatterBounceCount
        val markers = prev.skipMarkers.toMutableList()
        val loop = prev.hysteresisLoop.toMutableList()
        var isAnomaly = false

        if (isDown) {
            strokeCount += 1
            work.peakStrokePressure = p4096.toFloat()
            if (p4096 > 0) {
                iaf4096 = if (iaf4096 == 0) p4096 else ((iaf4096 * 0.65f) + (p4096 * 0.35f)).toInt()
            }
            if (work.lastUpTimestampMs > 0L && (nowMs - work.lastUpTimestampMs) in 1L..34L) {
                chatterBounces += 1
                isAnomaly = true
                markers.add(NibSkipMarker(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f), "CHATTER"))
            }
            if (p4096 > 240) {
                markers.add(NibSkipMarker(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f), "HEAVY_IAF"))
            }
            work.prevPrevX = Float.NaN
            work.prevPrevY = Float.NaN
            work.prevX = sample.x
            work.prevY = sample.y
        }

        if (isMove) {
            if (p4096 > work.peakStrokePressure) {
                work.peakStrokePressure = p4096.toFloat()
            }
            // Detect mid-stroke pressure dropout or giant coordinate jump without lift
            val jumpPx = if (!work.prevX.isNaN()) {
                hypot((sample.x - work.prevX).toDouble(), (sample.y - work.prevY).toDouble()).toFloat()
            } else 0f

            val pressureDropSkip = work.lastPressure > 0.14f && rawP < 0.015f
            val spatialJumpSkip = jumpPx > 46f && sample.velocityPxMs < 1.2f
            if (pressureDropSkip || spatialJumpSkip) {
                microSkips += 1
                isAnomaly = true
                markers.add(NibSkipMarker(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f), "SKIP"))
            }

            // Hysteresis ascending vs descending bucket tracking
            val isAscending = rawP >= work.lastPressure - 0.004f
            if (isAscending) {
                work.ascendingSamples.add(p4096)
                if (work.ascendingSamples.size > 160) work.ascendingSamples.removeAt(0)
            } else {
                work.descendingSamples.add(p4096)
                if (work.descendingSamples.size > 160) work.descendingSamples.removeAt(0)
            }
            loop.add(NibHysteresisPoint(seq = prev.sampleCount + 1, pressure4096 = p4096, isAscending = isAscending))
            if (loop.size > 120) loop.removeAt(0)

            // Perpendicular wobble relative to local chord (prevPrev -> curr)
            if (!work.prevPrevX.isNaN() && !work.prevX.isNaN()) {
                val dx = sample.x - work.prevPrevX
                val dy = sample.y - work.prevPrevY
                val chordLen = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                if (chordLen in 2f..80f) {
                    val area = abs((sample.x - work.prevPrevX) * (work.prevY - work.prevPrevY) -
                        (work.prevX - work.prevPrevX) * (sample.y - work.prevPrevY))
                    val perpDist = (area / chordLen).coerceAtMost(14f)
                    work.lateralDeviationsPx.add(perpDist)
                    if (work.lateralDeviationsPx.size > 140) work.lateralDeviationsPx.removeAt(0)
                }
            }
            if (sample.velocityPxMs > 0.01f) {
                work.velocitySamples.add(sample.velocityPxMs)
                if (work.velocitySamples.size > 80) work.velocitySamples.removeAt(0)
            }

            work.prevPrevX = work.prevX
            work.prevPrevY = work.prevY
            work.prevX = sample.x
            work.prevY = sample.y
        }

        if (isUpOrCancel) {
            work.lastUpTimestampMs = nowMs
            work.prevX = Float.NaN
            work.prevY = Float.NaN
            work.prevPrevX = Float.NaN
            work.prevPrevY = Float.NaN
        }

        work.lastPressure = rawP

        val avgAsc = if (work.ascendingSamples.isNotEmpty()) work.ascendingSamples.average().toFloat() else p4096.toFloat()
        val avgDesc = if (work.descendingSamples.isNotEmpty()) work.descendingSamples.average().toFloat() else avgAsc
        val hystGap = abs(avgAsc - avgDesc).toInt().coerceIn(0, 4096)
        val hystPct = (hystGap / 40.96f).coerceIn(0f, 100f)

        val wobbleRms = if (work.lateralDeviationsPx.isNotEmpty()) {
            val meanSq = work.lateralDeviationsPx.map { it * it }.average()
            sqrt(meanSq).toFloat()
        } else 0f

        val stickSlipPct = if (work.velocitySamples.size >= 4) {
            val meanV = work.velocitySamples.average().toFloat().coerceAtLeast(0.05f)
            val stdV = sqrt(work.velocitySamples.map { (it - meanV) * (it - meanV) }.average()).toFloat()
            ((stdV / meanV) * 28f).coerceIn(0f, 100f)
        } else 0f

        val estimatedGrams = (iaf4096 / 22f).coerceIn(0f, 180f)

        // Score penalties
        val skipPenalty = microSkips * 7
        val chatterPenalty = chatterBounces * 6
        val iafPenalty = ((iaf4096 - 180).coerceAtLeast(0) / 35)
        val wobblePenalty = ((wobbleRms - 1.2f).coerceAtLeast(0f) * 8f).toInt()
        val hystPenalty = ((hystPct - 18f).coerceAtLeast(0f) * 0.5f).toInt()

        val score = (100 - skipPenalty - chatterPenalty - iafPenalty - wobblePenalty - hystPenalty).coerceIn(5, 100)
        val grade = when {
            score >= 88 -> "MINT"
            score >= 70 -> "GOOD"
            score >= 48 -> "WORN"
            else -> "REPLACE NIB"
        }
        val verdict = when (grade) {
            "MINT" -> "Nib polymer & coil spring nominal (${String.format(java.util.Locale.US, "%.1f", wobbleRms)} px wobble)"
            "GOOD" -> "Minor wear detected; pressure linearity and contact remain solid"
            "WORN" -> "Elevated wobble or micro-skips ($microSkips) — inspect nib tip flatness"
            else -> "Critical nib degradation ($microSkips skips, $chatterBounces bounces) — swap nib"
        }

        val nextTrail = if (isDown || isMove) {
            (prev.trail + NibHealthTrailPoint(
                normX = normX.coerceIn(0f, 1f),
                normY = normY.coerceIn(0f, 1f),
                pressure = rawP,
                isNewStroke = isDown,
                isAnomaly = isAnomaly
            )).let { if (it.size > 380) it.takeLast(380) else it }
        } else prev.trail

        return prev.copy(
            sampleCount = prev.sampleCount + 1,
            strokeCount = strokeCount,
            initialActivation4096 = iaf4096,
            estimatedIafGrams = estimatedGrams,
            microSkipCount = microSkips,
            chatterBounceCount = chatterBounces,
            hysteresisGap4096 = hystGap,
            hysteresisLagPct = hystPct,
            wobbleRmsPx = wobbleRms,
            frictionStickSlipPct = stickSlipPct,
            healthScorePct = score,
            wearGrade = grade,
            statusVerdict = verdict,
            hysteresisLoop = loop,
            skipMarkers = if (markers.size > 32) markers.takeLast(32) else markers,
            trail = nextTrail
        )
    }

    fun stepMagnetInterferenceMap(
        prev: MagnetInterferenceMapState,
        normX: Float,
        normY: Float,
        deltaUt: Float,
        currentMagUt: Float,
        baselineUt: Float,
        sensorAvailable: Boolean,
        sensorName: String,
        driftPx: Float,
        isHoverDropout: Boolean
    ): MagnetInterferenceMapState {
        val cols = prev.cols.coerceAtLeast(1)
        val rows = prev.rows.coerceAtLeast(1)
        val col = (normX.coerceIn(0f, 0.9999f) * cols).toInt().coerceIn(0, cols - 1)
        val row = (normY.coerceIn(0f, 0.9999f) * rows).toInt().coerceIn(0, rows - 1)
        val idx = row * cols + col

        val baseCells = if (prev.cells.size == cols * rows) {
            prev.cells
        } else {
            List(cols * rows) { i -> MagnetMapCell(index = i, col = i % cols, row = i / cols) }
        }

        val mutableCells = baseCells.toMutableList()
        val oldCell = mutableCells[idx]
        val newCount = oldCell.sampleCount + 1
        val newAvgDelta = ((oldCell.avgDeltaUt * oldCell.sampleCount) + deltaUt) / newCount.toFloat()
        val newMaxDelta = max(oldCell.maxDeltaUt, deltaUt)
        val newMaxDrift = max(oldCell.maxDriftPx, driftPx)
        val newDropouts = oldCell.hoverDropouts + if (isHoverDropout) 1 else 0
        val distorted = newMaxDelta >= 15f || newMaxDrift >= 8.5f || newDropouts > 0

        mutableCells[idx] = oldCell.copy(
            sampleCount = newCount,
            maxDeltaUt = newMaxDelta,
            avgDeltaUt = newAvgDelta,
            maxDriftPx = newMaxDrift,
            hoverDropouts = newDropouts,
            isDistorted = distorted
        )

        val peakDelta = max(prev.peakDeltaUt, deltaUt)
        val peakDrift = max(prev.peakCoordinateDriftPx, driftPx)
        val totalDropouts = prev.hoverDropoutsDetected + if (isHoverDropout) 1 else 0
        val distortedCells = mutableCells.count { it.isDistorted }
        val scannedCells = mutableCells.count { it.sampleCount > 0 }

        val risk = when {
            peakDelta >= 40f || distortedCells >= 6 || peakDrift >= 14f -> "SEVERE"
            peakDelta >= 15f || distortedCells >= 2 || peakDrift >= 7f -> "MAGNET WARP"
            peakDelta >= 5f || distortedCells >= 1 -> "MILD"
            else -> "CLEAR"
        }

        val dots = if (deltaUt >= 10f || driftPx >= 6f || isHoverDropout) {
            (prev.anomalyDots + MagnetAnomalyDot(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f), deltaUt, driftPx))
                .let { if (it.size > 60) it.takeLast(60) else it }
        } else {
            prev.anomalyDots
        }

        val banner = when (risk) {
            "SEVERE" -> "Strong magnetic case interference (${String.format(java.util.Locale.US, "%.1f", peakDelta)} µT) warping EMR!"
            "MAGNET WARP" -> "Localized magnet warp detected across $distortedCells cells (max ${String.format(java.util.Locale.US, "%.1f", peakDrift)} px drift)"
            "MILD" -> "Mild flux shift (${String.format(java.util.Locale.US, "%.1f", peakDelta)} µT) — keep scanning edges"
            else -> "Clean EMR field ($scannedCells/${cols * rows} zones scanned, ${String.format(java.util.Locale.US, "%.1f", currentMagUt)} µT)"
        }

        return prev.copy(
            baselineUt = baselineUt,
            currentMagUt = currentMagUt,
            currentDeltaUt = deltaUt,
            peakDeltaUt = peakDelta,
            sensorAvailable = sensorAvailable,
            sensorName = sensorName,
            riskLevel = risk,
            cellsScanned = scannedCells,
            distortedCellsCount = distortedCells,
            totalSamples = prev.totalSamples + 1,
            peakCoordinateDriftPx = peakDrift,
            hoverDropoutsDetected = totalDropouts,
            cells = mutableCells,
            anomalyDots = dots,
            statusBanner = banner
        )
    }
}
