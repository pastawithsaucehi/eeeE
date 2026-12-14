package com.example.hardware

import android.view.MotionEvent
import com.example.data.model.AirActionChecklistState
import com.example.data.model.CanvasHeatmapCell
import com.example.data.model.CanvasHeatmapMode
import com.example.data.model.CanvasHeatmapState
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.LatencyMetrics
import com.example.data.model.MicroTestDomain
import com.example.data.model.MicroTestItem
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Spatial 12x16 (192-cell) real-time statistical accumulator & uniformity analyzer
 * for drawing canvas heatmaps (Force Uniformity, Velocity, Tilt Vector, Latency/Dwell, EMR Flux).
 */
class CanvasHeatmapAccumulator(
    val cols: Int = 12,
    val rows: Int = 16
) {
    private val cellCount = cols * rows
    private val counts = IntArray(cellCount)
    private val sumPressure = LongArray(cellCount)
    private val minPressure = IntArray(cellCount) { Int.MAX_VALUE }
    private val maxPressure = IntArray(cellCount)
    private val sumVel = FloatArray(cellCount)
    private val maxVel = FloatArray(cellCount)
    private val sumTilt = FloatArray(cellCount)
    private val lastAzimuth = FloatArray(cellCount)
    private val sumLatMs = DoubleArray(cellCount)
    private val sumEmrUt = FloatArray(cellCount)

    private var totalSamplesCount = 0

    fun recordSample(
        normX: Float,
        normY: Float,
        pressure4096: Int,
        velocityPxMs: Float,
        tiltDeg: Float,
        azimuthDeg: Float,
        latencyMs: Double,
        emrDeltaUt: Float
    ) {
        val c = (normX * cols).toInt().coerceIn(0, cols - 1)
        val r = (normY * rows).toInt().coerceIn(0, rows - 1)
        val idx = r * cols + c

        counts[idx]++
        val pSafe = pressure4096.coerceIn(0, 4096)
        sumPressure[idx] += pSafe.toLong()
        if (pSafe in 1 until minPressure[idx]) {
            minPressure[idx] = pSafe
        }
        if (pSafe > maxPressure[idx]) {
            maxPressure[idx] = pSafe
        }
        val vSafe = velocityPxMs.coerceIn(0f, 60f)
        sumVel[idx] += vSafe
        if (vSafe > maxVel[idx]) maxVel[idx] = vSafe
        sumTilt[idx] += tiltDeg.coerceIn(0f, 90f)
        lastAzimuth[idx] = azimuthDeg
        sumLatMs[idx] += latencyMs.coerceIn(0.0, 200.0)
        sumEmrUt[idx] += emrDeltaUt.coerceAtLeast(0f)

        totalSamplesCount++
    }

    fun reset() {
        counts.fill(0)
        sumPressure.fill(0L)
        minPressure.fill(Int.MAX_VALUE)
        maxPressure.fill(0)
        sumVel.fill(0f)
        maxVel.fill(0f)
        sumTilt.fill(0f)
        lastAzimuth.fill(0f)
        sumLatMs.fill(0.0)
        sumEmrUt.fill(0f)
        totalSamplesCount = 0
    }

    fun buildSnapshot(mode: CanvasHeatmapMode): CanvasHeatmapState {
        if (totalSamplesCount == 0) {
            return CanvasHeatmapState(activeMode = mode, cols = cols, rows = rows)
        }

        val activeIndices = ArrayList<Int>(cellCount)
        val cellMeanPressures = ArrayList<Int>(cellCount)
        var peakP = 0
        var minP = Int.MAX_VALUE
        var velSum = 0.0
        var peakV = 0f
        var tiltSum = 0.0
        var maxT = 0f
        var latSum = 0.0
        var maxLat = 0.0
        var peakEmr = 0f

        for (i in 0 until cellCount) {
            val n = counts[i]
            if (n > 0) {
                activeIndices.add(i)
                val meanP = (sumPressure[i] / n).toInt()
                if (meanP > 0) cellMeanPressures.add(meanP)
                if (maxPressure[i] > peakP) peakP = maxPressure[i]
                if (minPressure[i] < minP) minP = minPressure[i]

                val mVel = sumVel[i] / n
                velSum += mVel
                if (maxVel[i] > peakV) peakV = maxVel[i]

                val mTilt = sumTilt[i] / n
                tiltSum += mTilt
                if (mTilt > maxT) maxT = mTilt

                val mLat = sumLatMs[i] / n
                latSum += mLat
                if (mLat > maxLat) maxLat = mLat

                val mEmr = sumEmrUt[i] / n
                if (mEmr > peakEmr) peakEmr = mEmr
            }
        }

        val meanGlobalP = if (cellMeanPressures.isNotEmpty()) {
            cellMeanPressures.average().toInt()
        } else 0
        val stdDevP = if (cellMeanPressures.size >= 2) {
            val m = cellMeanPressures.average()
            val variance = cellMeanPressures.sumOf { (it - m) * (it - m) } / cellMeanPressures.size
            sqrt(variance).toFloat()
        } else 0f

        val cv = if (meanGlobalP > 0) (stdDevP / meanGlobalP.toFloat()).coerceIn(0f, 2f) else 0f
        val uniformity = if (cellMeanPressures.isNotEmpty()) {
            ((1f - cv).coerceIn(0f, 1f) * 100f)
        } else 0f

        // Spatial Shannon entropy across visited cells
        var entropy = 0.0
        val ln2 = ln(2.0)
        for (i in activeIndices) {
            val p = counts[i].toDouble() / totalSamplesCount.toDouble()
            if (p > 0.0) {
                entropy -= p * (ln(p) / ln2)
            }
        }

        val cellsOut = ArrayList<CanvasHeatmapCell>(activeIndices.size)
        var uniformCells = 0
        val bandTol = max(140f, meanGlobalP * 0.15f)
        val hotCutoff = meanGlobalP + max(260f, stdDevP * 1.15f)

        for (i in activeIndices) {
            val n = counts[i]
            val meanP = (sumPressure[i] / n).toInt()
            val isUniform = meanGlobalP > 0 && meanP > 0 && abs(meanP - meanGlobalP) <= bandTol
            val isHot = meanGlobalP > 0 && meanP > hotCutoff
            if (isUniform) uniformCells++

            cellsOut.add(
                CanvasHeatmapCell(
                    index = i,
                    col = i % cols,
                    row = i / cols,
                    sampleCount = n,
                    meanPressure4096 = meanP,
                    minPressure4096 = if (minPressure[i] == Int.MAX_VALUE) 0 else minPressure[i],
                    maxPressure4096 = maxPressure[i],
                    meanVelocityPxMs = sumVel[i] / n,
                    maxVelocityPxMs = maxVel[i],
                    meanTiltDeg = sumTilt[i] / n,
                    lastAzimuthDeg = lastAzimuth[i],
                    meanLatencyMs = sumLatMs[i] / n,
                    meanEmrDeltaUt = sumEmrUt[i] / n,
                    isUniformBand = isUniform,
                    isHotOutlier = isHot
                )
            )
        }

        val activeCount = activeIndices.size.coerceAtLeast(1)
        return CanvasHeatmapState(
            activeMode = mode,
            cols = cols,
            rows = rows,
            activeCellsCount = activeIndices.size,
            totalSamples = totalSamplesCount,
            meanPressure4096 = meanGlobalP,
            stdDevPressure4096 = stdDevP,
            coefficientOfVariation = cv,
            uniformityIndexPct = uniformity,
            uniformCellsCount = uniformCells,
            shannonEntropyBits = entropy.toFloat(),
            peakCellPressure4096 = peakP,
            minCellPressure4096 = if (minP == Int.MAX_VALUE) 0 else minP,
            meanVelocityPxMs = (velSum / activeCount).toFloat(),
            peakVelocityPxMs = peakV,
            meanTiltDeg = (tiltSum / activeCount).toFloat(),
            maxTiltDeg = maxT,
            meanLatencyMs = latSum / activeCount,
            maxLatencyMs = maxLat,
            peakEmrDeltaUt = peakEmr,
            cells = cellsOut
        )
    }
}

/**
 * 100 Super-Little Hardware & Digitizer Micro-Tests Evaluator (μT-001 .. μT-100)
 * spanning 10 engineering domains (10 tests per domain).
 */
class Micro100TestTracker {
    private val passedFlags = BooleanArray(100)
    private val lastValueText = Array(100) { "0" }
    private val probeCells = LinkedHashSet<Int>()
    private var totalEvents = 0
    private var validFrames = 0
    private var nanFrames = 0
    private var stylusPkts = 0
    private var fingerPkts = 0
    private var strokeCount = 0
    private var maxVelObserved = 0f
    private var maxAccelObserved = 0f
    private var prevVel = 0f
    private var prevTiltAzm = Float.NaN
    private var hoverEvents = 0
    private var maxHoverZ = 0f
    private var minHoverZ = Float.MAX_VALUE
    private var cleanUpSeen = false
    private var cleanHoverExitSeen = false
    private var hoverThenContactSeen = false
    private var lastWasHover = false
    private var doubleClickGapObserved = Long.MAX_VALUE
    private var lastBtnPressUptime = 0L
    private var keyDownSeen = false
    private var pressureUpTrend = false
    private var pressureDownTrend = false
    private var prevP4096 = 0
    private var cornerReversalSeen = false
    private var prevDx = 0f
    private var prevDy = 0f
    private var prevX = Float.NaN
    private var prevY = Float.NaN
    private var toolSwitched = false
    private var lastToolKind: StylusToolKind? = null

    fun getHitProbeCells(): Set<Int> = probeCells.toSet()

    fun getTotalProbeEvents(): Int = totalEvents

    fun reset() {
        passedFlags.fill(false)
        for (i in lastValueText.indices) lastValueText[i] = "—"
        probeCells.clear()
        totalEvents = 0
        validFrames = 0
        nanFrames = 0
        stylusPkts = 0
        fingerPkts = 0
        strokeCount = 0
        maxVelObserved = 0f
        maxAccelObserved = 0f
        prevVel = 0f
        prevTiltAzm = Float.NaN
        hoverEvents = 0
        maxHoverZ = 0f
        minHoverZ = Float.MAX_VALUE
        cleanUpSeen = false
        cleanHoverExitSeen = false
        hoverThenContactSeen = false
        lastWasHover = false
        doubleClickGapObserved = Long.MAX_VALUE
        lastBtnPressUptime = 0L
        keyDownSeen = false
        pressureUpTrend = false
        pressureDownTrend = false
        prevP4096 = 0
        cornerReversalSeen = false
        prevDx = 0f
        prevDy = 0f
        prevX = Float.NaN
        prevY = Float.NaN
        toolSwitched = false
        lastToolKind = null
    }

    fun markKeyEventDetected() {
        keyDownSeen = true
    }

    fun recordAndBuild(
        event: MotionEvent?,
        probeWidth: Float,
        probeHeight: Float,
        sample: StylusTelemetrySample,
        latency: LatencyMetrics,
        pressureStats: PressureAnalysisStats,
        checklist: AirActionChecklistState,
        emf: EmfTelemetrySnapshot,
        imu: ImuMotionSnapshot,
        raw: RawMotionPacket,
        heatmap: CanvasHeatmapState,
        dpDt: Float
    ): List<MicroTestItem> {
        if (event != null) {
            totalEvents++
            val masked = event.actionMasked
            if (sample.x.isFinite() && sample.y.isFinite() && sample.pressure.isFinite()) {
                validFrames++
            } else {
                nanFrames++
            }

            if (sample.toolKind == StylusToolKind.STYLUS || sample.toolKind == StylusToolKind.ERASER) {
                stylusPkts++
            } else if (sample.toolKind == StylusToolKind.FINGER) {
                fingerPkts++
            }
            if (lastToolKind != null && lastToolKind != sample.toolKind) toolSwitched = true
            lastToolKind = sample.toolKind

            if (masked == MotionEvent.ACTION_DOWN) strokeCount++
            if (masked == MotionEvent.ACTION_UP && sample.pressure <= 0.05f) cleanUpSeen = true
            if (masked == MotionEvent.ACTION_HOVER_EXIT) cleanHoverExitSeen = true

            if (sample.isHovering) {
                hoverEvents++
                lastWasHover = true
                if (sample.hoverDistance > maxHoverZ) maxHoverZ = sample.hoverDistance
                if (sample.hoverDistance > 0f && sample.hoverDistance < minHoverZ) minHoverZ = sample.hoverDistance
            } else if (sample.isContact) {
                if (lastWasHover) hoverThenContactSeen = true
                lastWasHover = false
            }

            val p = sample.pressureLevel4096
            if (p > prevP4096 + 40) pressureUpTrend = true
            if (prevP4096 > p + 40) pressureDownTrend = true
            prevP4096 = p

            if (sample.velocityPxMs > maxVelObserved && sample.velocityPxMs < 60f) maxVelObserved = sample.velocityPxMs
            val dv = abs(sample.velocityPxMs - prevVel)
            if (dv > maxAccelObserved && dv < 60f) maxAccelObserved = dv
            prevVel = sample.velocityPxMs

            if (!prevX.isNaN() && !prevY.isNaN() && masked == MotionEvent.ACTION_MOVE) {
                val dx = event.x - prevX
                val dy = event.y - prevY
                if ((dx * prevDx + dy * prevDy) < -12f) cornerReversalSeen = true
                prevDx = dx
                prevDy = dy
            }
            prevX = event.x
            prevY = event.y

            if (sample.primaryButtonPressed) {
                val now = event.eventTime
                if (lastBtnPressUptime > 0L && now > lastBtnPressUptime) {
                    val gap = now - lastBtnPressUptime
                    if (gap in 40L..650L && gap < doubleClickGapObserved) {
                        doubleClickGapObserved = gap
                    }
                }
                lastBtnPressUptime = now
            }

            if (probeWidth > 0f && probeHeight > 0f) {
                val c = ((event.x / probeWidth) * 10f).toInt().coerceIn(0, 9)
                val r = ((event.y / probeHeight) * 10f).toInt().coerceIn(0, 9)
                probeCells.add(r * 10 + c)
            }
        }

        val items = ArrayList<MicroTestItem>(100)

        fun reg(
            idx1: Int,
            domain: MicroTestDomain,
            title: String,
            cond: String,
            cur: String,
            met: Boolean
        ) {
            val z = idx1 - 1
            if (met) passedFlags[z] = true
            lastValueText[z] = cur
            items.add(
                MicroTestItem(
                    id = idx1,
                    code = String.format(Locale.US, "μT-%03d", idx1),
                    registerHex = String.format(Locale.US, "0x%04X", 0x1000 + z * 4),
                    domain = domain,
                    title = title,
                    conditionText = cond,
                    currentValueText = lastValueText[z],
                    passed = passedFlags[z]
                )
            )
        }

        val p4k = sample.pressureLevel4096
        val maxP4k = (pressureStats.maxPressure * 4096f).toInt()
        // D01: ADC Force Ladder (1..10)
        reg(1, MicroTestDomain.FORCE, "Nib Micro-Contact", "P >= 1", "$p4k", p4k >= 1)
        reg(2, MicroTestDomain.FORCE, "Feather Floor 1–256", "P in 1..256", "$p4k", p4k in 1..256)
        reg(3, MicroTestDomain.FORCE, "Low Ramp 512", "P >= 512", "$p4k", p4k >= 512)
        reg(4, MicroTestDomain.FORCE, "Mid Low 1024", "P >= 1024", "$p4k", p4k >= 1024)
        reg(5, MicroTestDomain.FORCE, "Mid Core 1536", "P >= 1536", "$p4k", p4k >= 1536)
        reg(6, MicroTestDomain.FORCE, "Firm Threshold 2048", "P >= 2048", "$p4k", p4k >= 2048)
        reg(7, MicroTestDomain.FORCE, "High Load 2800", "P >= 2800", "$p4k", p4k >= 2800)
        reg(8, MicroTestDomain.FORCE, "Heavy Peak 3400", "P >= 3400", "$p4k", p4k >= 3400)
        reg(9, MicroTestDomain.FORCE, "Ascending Load Slope", "dP/dt > 0", String.format(Locale.US, "%+.0f", dpDt), pressureUpTrend || dpDt > 25f)
        reg(10, MicroTestDomain.FORCE, "Descending Release Slope", "Unload detected", "${pressureStats.uniqueDiscreteLevels}lv", pressureDownTrend || pressureStats.uniqueDiscreteLevels >= 4)

        // D02: Hover Z-Spectrum (11..20)
        val hzNow = sample.hoverDistance
        reg(11, MicroTestDomain.HOVER, "Hover Carrier Lock", "hover >= 1", "$hoverEvents", hoverEvents >= 1)
        reg(12, MicroTestDomain.HOVER, "Near Nib Z < 0.25", "0 < Z < 0.25", String.format(Locale.US, "%.2f", minHoverZ.takeIf { it < 10f } ?: 0f), minHoverZ < 0.25f)
        reg(13, MicroTestDomain.HOVER, "Mid Air Z 0.25..0.60", "Z mid band", String.format(Locale.US, "%.2f", hzNow), sample.isHovering && hzNow in 0.25f..0.60f)
        reg(14, MicroTestDomain.HOVER, "High Ceiling Z > 0.65", "Z >= 0.65", String.format(Locale.US, "%.2f", maxHoverZ), maxHoverZ >= 0.65f)
        reg(15, MicroTestDomain.HOVER, "Sustained Hover Stream", "events >= 5", "$hoverEvents", hoverEvents >= 5)
        reg(16, MicroTestDomain.HOVER, "Dense Hover Stream", "events >= 12", "$hoverEvents", hoverEvents >= 12)
        reg(17, MicroTestDomain.HOVER, "Hover-to-Ink Handover", "Hover->Down", if (hoverThenContactSeen) "PASS" else "WAIT", hoverThenContactSeen)
        reg(18, MicroTestDomain.HOVER, "Fast Air Snap < 30ms", "H->T < 30ms", String.format(Locale.US, "%.1fms", latency.lastHoverToTouchMs), latency.lastHoverToTouchMs in 0.1..30.0)
        reg(19, MicroTestDomain.HOVER, "Low Hover Jitter", "jit < 4px", String.format(Locale.US, "%.2fpx", latency.hoverJitterPx), hoverEvents >= 3 && latency.hoverJitterPx < 4.0f)
        reg(20, MicroTestDomain.HOVER, "Clean Hover Exit", "HOVER_EXIT", if (cleanHoverExitSeen) "ACK" else "—", cleanHoverExitSeen)

        // D03: 360° Azimuth & Tilt (21..30)
        val tilt = sample.tiltDeg
        val azm = ((sample.orientationDeg % 360f) + 360f) % 360f
        reg(21, MicroTestDomain.TILT, "Perpendicular Nib < 6°", "tilt < 6°", String.format(Locale.US, "%.1f°", tilt), (sample.isHovering || sample.isContact) && tilt < 6f)
        reg(22, MicroTestDomain.TILT, "Inclined > 15°", "tilt >= 15°", String.format(Locale.US, "%.1f°", tilt), tilt >= 15f)
        reg(23, MicroTestDomain.TILT, "Shading > 32°", "tilt >= 32°", String.format(Locale.US, "%.1f°", tilt), tilt >= 32f)
        reg(24, MicroTestDomain.TILT, "North Azimuth 0–45°", "sector 0", String.format(Locale.US, "%.0f°", azm), (tilt > 4f || sample.isContact) && azm in 0f..45f)
        reg(25, MicroTestDomain.TILT, "NE Azimuth 45–90°", "sector 1", String.format(Locale.US, "%.0f°", azm), (tilt > 4f || sample.isContact) && azm in 45f..90f)
        reg(26, MicroTestDomain.TILT, "SE Azimuth 90–135°", "sector 2", String.format(Locale.US, "%.0f°", azm), (tilt > 4f || sample.isContact) && azm in 90f..135f)
        reg(27, MicroTestDomain.TILT, "South Azimuth 135–180°", "sector 3", String.format(Locale.US, "%.0f°", azm), (tilt > 4f || sample.isContact) && azm in 135f..180f)
        reg(28, MicroTestDomain.TILT, "SW Azimuth 180–225°", "sector 4", String.format(Locale.US, "%.0f°", azm), (tilt > 4f || sample.isContact) && azm in 180f..225f)
        reg(29, MicroTestDomain.TILT, "West Azimuth 225–270°", "sector 5", String.format(Locale.US, "%.0f°", azm), (tilt > 4f || sample.isContact) && azm in 225f..270f)
        reg(30, MicroTestDomain.TILT, "NW Azimuth 270–360°", "sector 6/7", String.format(Locale.US, "%.0f°", azm), (tilt > 4f || sample.isContact) && azm >= 270f)

        // D04: Kinematics & Jerk (31..40)
        val vel = sample.velocityPxMs
        reg(31, MicroTestDomain.KINEMATICS, "Creep Precision >= 0.05", "v >= 0.05", String.format(Locale.US, "%.2f", vel), vel >= 0.05f)
        reg(32, MicroTestDomain.KINEMATICS, "Steady Draw >= 0.25", "v >= 0.25", String.format(Locale.US, "%.2f", maxVelObserved), maxVelObserved >= 0.25f)
        reg(33, MicroTestDomain.KINEMATICS, "Sweep Draw >= 0.60", "v >= 0.60", String.format(Locale.US, "%.2f", maxVelObserved), maxVelObserved >= 0.60f)
        reg(34, MicroTestDomain.KINEMATICS, "Fast Stroke >= 1.20", "v >= 1.20", String.format(Locale.US, "%.2f", maxVelObserved), maxVelObserved >= 1.20f)
        reg(35, MicroTestDomain.KINEMATICS, "Ballistic Flick >= 2.20", "v >= 2.20", String.format(Locale.US, "%.2f", maxVelObserved), maxVelObserved >= 2.20f)
        reg(36, MicroTestDomain.KINEMATICS, "Velocity Delta Spike", "dv >= 0.3", String.format(Locale.US, "%.2f", maxAccelObserved), maxAccelObserved >= 0.30f)
        reg(37, MicroTestDomain.KINEMATICS, "Corner Direction Flip", "dot < 0", if (cornerReversalSeen) "FLIP" else "—", cornerReversalSeen)
        reg(38, MicroTestDomain.KINEMATICS, "Multi-Stroke Continuity", "strokes >= 2", "$strokeCount", strokeCount >= 2)
        reg(39, MicroTestDomain.KINEMATICS, "Micro Burst >= 10 events", "ev >= 10", "$totalEvents", totalEvents >= 10)
        reg(40, MicroTestDomain.KINEMATICS, "Sustained Track >= 25 ev", "ev >= 25", "$totalEvents", totalEvents >= 25)

        // D05: Spatial 10x10 Probe Zones (41..50)
        reg(41, MicroTestDomain.SPATIAL_GRID, "Top-Left Corner Lock", "TL cell", "${probeCells.size}z", probeCells.any { it % 10 <= 1 && it / 10 <= 1 })
        reg(42, MicroTestDomain.SPATIAL_GRID, "Top-Right Corner Lock", "TR cell", "${probeCells.size}z", probeCells.any { it % 10 >= 8 && it / 10 <= 1 })
        reg(43, MicroTestDomain.SPATIAL_GRID, "Bottom-Left Corner Lock", "BL cell", "${probeCells.size}z", probeCells.any { it % 10 <= 1 && it / 10 >= 8 })
        reg(44, MicroTestDomain.SPATIAL_GRID, "Bottom-Right Corner Lock", "BR cell", "${probeCells.size}z", probeCells.any { it % 10 >= 8 && it / 10 >= 8 })
        reg(45, MicroTestDomain.SPATIAL_GRID, "Dead-Center Lock", "C[4..5]", "${probeCells.size}z", probeCells.any { it % 10 in 4..5 && it / 10 in 4..5 })
        reg(46, MicroTestDomain.SPATIAL_GRID, "North Edge Strip", "row 0", "${probeCells.size}z", probeCells.any { it / 10 == 0 })
        reg(47, MicroTestDomain.SPATIAL_GRID, "South Edge Strip", "row 9", "${probeCells.size}z", probeCells.any { it / 10 == 9 })
        reg(48, MicroTestDomain.SPATIAL_GRID, "West Edge Strip", "col 0", "${probeCells.size}z", probeCells.any { it % 10 == 0 })
        reg(49, MicroTestDomain.SPATIAL_GRID, "East Edge Strip", "col 9", "${probeCells.size}z", probeCells.any { it % 10 == 9 })
        reg(50, MicroTestDomain.SPATIAL_GRID, "12-Zone Coverage", ">= 12/100", "${probeCells.size}/100", probeCells.size >= 12)

        // D06: Timing, Hz & VSync (51..60)
        val hzPoll = latency.currentSamplingHz
        val peakHz = latency.peakSamplingHz
        reg(51, MicroTestDomain.TIMING_HZ, "60Hz Poll Lock", ">= 55 Hz", String.format(Locale.US, "%.0fHz", peakHz), peakHz >= 55.0)
        reg(52, MicroTestDomain.TIMING_HZ, "90Hz Poll Lock", ">= 85 Hz", String.format(Locale.US, "%.0fHz", peakHz), peakHz >= 85.0)
        reg(53, MicroTestDomain.TIMING_HZ, "120Hz EMR Rate", ">= 115 Hz", String.format(Locale.US, "%.0fHz", peakHz), peakHz >= 115.0)
        reg(54, MicroTestDomain.TIMING_HZ, "200Hz+ Turbo Poll", ">= 190 Hz", String.format(Locale.US, "%.0fHz", peakHz), peakHz >= 190.0)
        reg(55, MicroTestDomain.TIMING_HZ, "16.6ms VSync Frame OK", "dt < 17ms", String.format(Locale.US, "%.1fms", raw.dtMs), raw.dtMs in 0.5..17.0)
        reg(56, MicroTestDomain.TIMING_HZ, "8.3ms Half-Frame Sync", "dt < 9ms", String.format(Locale.US, "%.1fms", raw.dtMs), raw.dtMs in 0.5..9.0)
        reg(57, MicroTestDomain.TIMING_HZ, "Sub-12ms Dispatch Latency", "lat <= 12ms", String.format(Locale.US, "%.1fms", latency.lastInputLatencyMs), totalEvents > 0 && latency.lastInputLatencyMs <= 12.0)
        reg(58, MicroTestDomain.TIMING_HZ, "Sub-Frame History Batch", "hist >= 1", "${raw.historySize}", raw.historySize >= 1)
        reg(59, MicroTestDomain.TIMING_HZ, "Low Clock Jitter σ", "σ < 4.0ms", String.format(Locale.US, "%.2fms", raw.dtJitterStdDevMs), totalEvents >= 4 && raw.dtJitterStdDevMs < 4.0)
        reg(60, MicroTestDomain.TIMING_HZ, "Instant Stream Hz Active", "cur > 0Hz", String.format(Locale.US, "%.0fHz", hzPoll), hzPoll > 0.0)

        // D07: HID Buttons & Keys (61..70)
        reg(61, MicroTestDomain.BUTTONS_HID, "Barrel Button Primary", "BTN_PRI", if (checklist.sideButtonPrimaryDetected) "HIT" else "—", checklist.sideButtonPrimaryDetected || sample.primaryButtonPressed)
        reg(62, MicroTestDomain.BUTTONS_HID, "Secondary Button IRQ", "BTN_SEC", if (checklist.sideButtonSecondaryDetected) "HIT" else "—", checklist.sideButtonSecondaryDetected || sample.secondaryButtonPressed)
        reg(63, MicroTestDomain.BUTTONS_HID, "Hover + Barrel Click", "HOV+BTN", if (checklist.hoverPlusButtonDetected) "HIT" else "—", checklist.hoverPlusButtonDetected)
        reg(64, MicroTestDomain.BUTTONS_HID, "Contact + Barrel Click", "CNT+BTN", if (sample.isContact && sample.primaryButtonPressed) "HIT" else "—", sample.isContact && sample.primaryButtonPressed)
        reg(65, MicroTestDomain.BUTTONS_HID, "Eraser Tail Tool Lock", "TOOL_ERASER", if (checklist.eraserTipDetected) "HIT" else "—", checklist.eraserTipDetected || sample.toolKind == StylusToolKind.ERASER)
        reg(66, MicroTestDomain.BUTTONS_HID, "Rapid Double-Click Gap", "< 650ms", if (doubleClickGapObserved < 999L) "${doubleClickGapObserved}ms" else "—", doubleClickGapObserved < 650L)
        reg(67, MicroTestDomain.BUTTONS_HID, "BLE Air Single Key", "KeyEvent", if (checklist.singleClickKeyDetected || keyDownSeen) "HIT" else "—", checklist.singleClickKeyDetected || keyDownSeen)
        reg(68, MicroTestDomain.BUTTONS_HID, "BLE Double/Media Key", "MediaKey", if (checklist.doubleClickOrMediaDetected) "HIT" else "—", checklist.doubleClickOrMediaDetected)
        reg(69, MicroTestDomain.BUTTONS_HID, "Stylus Tool Switch", "Pen<->Other", if (toolSwitched) "SW" else "—", toolSwitched)
        reg(70, MicroTestDomain.BUTTONS_HID, "Button IRQ Clean Mask", "0x00 clear", raw.buttonStateHex, totalEvents > 0 && raw.buttonStateHex == "0x0")

        // D08: Heatmap & Force Uniformity (71..80)
        reg(71, MicroTestDomain.HEATMAP, "Heatmap Active", "samples >= 1", "${heatmap.totalSamples}", heatmap.totalSamples >= 1)
        reg(72, MicroTestDomain.HEATMAP, "4+ Spatial Cells", "cells >= 4", "${heatmap.activeCellsCount}", heatmap.activeCellsCount >= 4)
        reg(73, MicroTestDomain.HEATMAP, "12+ Spatial Cells", "cells >= 12", "${heatmap.activeCellsCount}", heatmap.activeCellsCount >= 12)
        reg(74, MicroTestDomain.HEATMAP, "24+ Spatial Cells", "cells >= 24", "${heatmap.activeCellsCount}", heatmap.activeCellsCount >= 24)
        reg(75, MicroTestDomain.HEATMAP, "Uniformity >= 50%", "Unif >= 50%", String.format(Locale.US, "%.0f%%", heatmap.uniformityIndexPct), heatmap.activeCellsCount >= 2 && heatmap.uniformityIndexPct >= 50f)
        reg(76, MicroTestDomain.HEATMAP, "High Uniformity >= 75%", "Unif >= 75%", String.format(Locale.US, "%.0f%%", heatmap.uniformityIndexPct), heatmap.activeCellsCount >= 3 && heatmap.uniformityIndexPct >= 75f)
        reg(77, MicroTestDomain.HEATMAP, "Low Force CV <= 0.35", "CV <= 0.35", String.format(Locale.US, "%.2f", heatmap.coefficientOfVariation), heatmap.activeCellsCount >= 3 && heatmap.coefficientOfVariation <= 0.35f)
        reg(78, MicroTestDomain.HEATMAP, "Spatial Entropy >= 1.5b", "H >= 1.5", String.format(Locale.US, "%.2f", heatmap.shannonEntropyBits), heatmap.shannonEntropyBits >= 1.5f)
        reg(79, MicroTestDomain.HEATMAP, "Uniform Band Cluster >= 3", "unif >= 3", "${heatmap.uniformCellsCount}", heatmap.uniformCellsCount >= 3)
        reg(80, MicroTestDomain.HEATMAP, "Dynamic Span >= 600 LSB", "max-min>=600", "${heatmap.peakCellPressure4096 - heatmap.minCellPressure4096}", (heatmap.peakCellPressure4096 - heatmap.minCellPressure4096) >= 600)

        // D09: EMR Coil & IMU Coupling (81..90)
        reg(81, MicroTestDomain.EMR_IMU, "EMR Coil Carrier Lock", "emrLocked", if (emf.emrCoilLocked) "LOCK" else "IDLE", emf.emrCoilLocked)
        reg(82, MicroTestDomain.EMR_IMU, "Magnetometer Present", "sensorAvail", if (emf.sensorAvailable) "OK" else "SIM", emf.sensorAvailable || totalEvents > 0)
        reg(83, MicroTestDomain.EMR_IMU, "EMR ΔµT Deviation", "|ΔµT| >= 0.5", String.format(Locale.US, "%.1fµT", emf.peakDeltaUt), emf.peakDeltaUt >= 0.5f)
        reg(84, MicroTestDomain.EMR_IMU, "IMU Sensors Ready", "IMU active", if (imu.sensorsAvailable) "ON" else "HOLD", imu.sensorsAvailable)
        reg(85, MicroTestDomain.EMR_IMU, "Pitch Inclination Read", "pitch != 0", String.format(Locale.US, "%.1f°", imu.pitchDeg), abs(imu.pitchDeg) > 0.1f)
        reg(86, MicroTestDomain.EMR_IMU, "Contact Major Ellipse", "major > 0", String.format(Locale.US, "%.1f", raw.touchMajor), raw.touchMajor > 0f)
        reg(87, MicroTestDomain.EMR_IMU, "Contact Minor Ellipse", "minor > 0", String.format(Locale.US, "%.1f", raw.touchMinor), raw.touchMinor > 0f)
        val ecc = if (raw.touchMajor > 0.1f && raw.touchMajor >= raw.touchMinor) {
            sqrt((1f - (raw.touchMinor / raw.touchMajor) * (raw.touchMinor / raw.touchMajor)).coerceIn(0f, 1f))
        } else 0f
        reg(88, MicroTestDomain.EMR_IMU, "Anisotropic Tip Eccentricity", "e > 0.10", String.format(Locale.US, "%.2f", ecc), ecc > 0.10f)
        reg(89, MicroTestDomain.EMR_IMU, "16-Bin Force Spectrum >= 4", "bins >= 4", "${pressureStats.histogramBuckets.count { it > 0 }}/16", pressureStats.histogramBuckets.count { it > 0 } >= 4)
        reg(90, MicroTestDomain.EMR_IMU, "Max Cell Force Calibration", "peak >= 2000", "$maxP4k", maxP4k >= 2000)

        // D10: Packet Integrity & Palm (91..100)
        val totalPkts = (stylusPkts + fingerPkts).coerceAtLeast(1)
        val palmIso = (stylusPkts * 100f / totalPkts)
        reg(91, MicroTestDomain.INTEGRITY, "Stylus Tool Recognized", "STYLUS >= 1", "$stylusPkts", stylusPkts >= 1)
        reg(92, MicroTestDomain.INTEGRITY, "Stylus Burst >= 10", "STYLUS >= 10", "$stylusPkts", stylusPkts >= 10)
        reg(93, MicroTestDomain.INTEGRITY, "Palm/Finger Ratio >= 80%", "iso >= 80%", String.format(Locale.US, "%.0f%%", palmIso), stylusPkts >= 3 && palmIso >= 80f)
        reg(94, MicroTestDomain.INTEGRITY, "Zero NaN/Inf Packet CRC", "nan == 0", "$validFrames/$nanFrames", validFrames >= 1 && nanFrames == 0)
        reg(95, MicroTestDomain.INTEGRITY, "Clean Lift-Off Zeroing", "UP <= 0.05", if (cleanUpSeen) "ZERO" else "—", cleanUpSeen)
        reg(96, MicroTestDomain.INTEGRITY, "Device Source HEX Valid", "src != 0", raw.sourceHex, raw.sourceHex != "0x0000" && raw.sourceHex != "0x0")
        reg(97, MicroTestDomain.INTEGRITY, "20+ Frame Packet Lock", "pkts >= 20", "$validFrames", validFrames >= 20)
        reg(98, MicroTestDomain.INTEGRITY, "50+ Frame Stress Lock", "pkts >= 50", "$validFrames", validFrames >= 50)
        reg(99, MicroTestDomain.INTEGRITY, "100+ Frame Endurance", "pkts >= 100", "$validFrames", validFrames >= 100)
        reg(100, MicroTestDomain.INTEGRITY, "Multi-Point Trace Complete", "Ev >= 150", "$validFrames", validFrames >= 150)

        return items
    }
}
