package com.example.hardware

import android.os.SystemClock
import android.view.MotionEvent
import com.example.data.model.LatencyMetrics
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure telemetry analyzer for MotionEvent streams (hover, contact, pressure, tilt, latency, polling rate).
 */
class MotionTelemetryProcessor(
    private var displayRefreshHz: Float = 60f
) {
    private val latencyWindow = ArrayDeque<Double>(512)
    private val hoverToTouchWindow = ArrayDeque<Double>(128)
    private val discretePressureLevels = HashSet<Int>(512)
    private val histogram = IntArray(16)

    private var lastEventTimeMs: Long = -1L
    private var lastX: Float = 0f
    private var lastY: Float = 0f
    private var lastHoverEventTimeMs: Long = -1L
    private var lastHoverX: Float = 0f
    private var lastHoverY: Float = 0f
    private var lastSamplingHz: Double = 0.0
    private var peakSamplingHz: Double = 0.0
    private var hoverJitterSum: Float = 0f
    private var hoverJitterCount: Int = 0
    private var hoverEventsCount: Int = 0

    private var minLatencyMs: Double = Double.MAX_VALUE
    private var maxLatencyMs: Double = 0.0
    private var totalLatencySum: Double = 0.0
    private var totalSamplesCount: Int = 0
    private var totalHistoricalEventsCount: Int = 0

    private var minNonZeroPressure: Float = Float.MAX_VALUE
    private var maxPressure: Float = 0f
    private var pressureSum: Double = 0.0
    private var pressureSamplesCount: Int = 0
    private var lightZoneHits: Int = 0
    private var mediumZoneHits: Int = 0
    private var heavyZoneHits: Int = 0

    fun setDisplayRefreshHz(refreshHz: Float) {
        if (refreshHz > 0f) {
            displayRefreshHz = refreshHz
        }
    }

    fun reset() {
        latencyWindow.clear()
        hoverToTouchWindow.clear()
        discretePressureLevels.clear()
        histogram.fill(0)
        lastEventTimeMs = -1L
        lastHoverEventTimeMs = -1L
        lastSamplingHz = 0.0
        peakSamplingHz = 0.0
        hoverJitterSum = 0f
        hoverJitterCount = 0
        hoverEventsCount = 0
        minLatencyMs = Double.MAX_VALUE
        maxLatencyMs = 0.0
        totalLatencySum = 0.0
        totalSamplesCount = 0
        totalHistoricalEventsCount = 0
        minNonZeroPressure = Float.MAX_VALUE
        maxPressure = 0f
        pressureSum = 0.0
        pressureSamplesCount = 0
        lightZoneHits = 0
        mediumZoneHits = 0
        heavyZoneHits = 0
    }

    fun processMotionEvent(
        event: MotionEvent,
        uptimeNowMs: Long = SystemClock.uptimeMillis(),
        frameRenderDeltaMs: Double = 0.0
    ): List<StylusTelemetrySample> {
        val output = ArrayList<StylusTelemetrySample>(event.historySize + 1)
        val actionMasked = event.actionMasked
        val actionLabel = actionToLabel(actionMasked)
        val toolKind = toolTypeToKind(event.getToolType(0))
        val buttonState = event.buttonState
        val primaryPressed = (buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0
        val secondaryPressed = (buttonState and MotionEvent.BUTTON_STYLUS_SECONDARY) != 0
        val isHoverAction = actionMasked == MotionEvent.ACTION_HOVER_ENTER ||
            actionMasked == MotionEvent.ACTION_HOVER_MOVE ||
            actionMasked == MotionEvent.ACTION_HOVER_EXIT
        val isContactAction = actionMasked == MotionEvent.ACTION_DOWN ||
            actionMasked == MotionEvent.ACTION_MOVE ||
            actionMasked == MotionEvent.ACTION_POINTER_DOWN

        val historySize = event.historySize
        totalHistoricalEventsCount += historySize

        for (h in 0 until historySize) {
            val hTime = event.getHistoricalEventTime(h)
            val hx = event.getHistoricalX(0, h)
            val hy = event.getHistoricalY(0, h)
            val hp = event.getHistoricalPressure(0, h)
            val hTilt = event.getHistoricalAxisValue(MotionEvent.AXIS_TILT, 0, h)
            val hOrient = event.getHistoricalAxisValue(MotionEvent.AXIS_ORIENTATION, 0, h)
            val hDist = event.getHistoricalAxisValue(MotionEvent.AXIS_DISTANCE, 0, h)
            output.add(
                recordPoint(
                    timestampMs = System.currentTimeMillis(),
                    uptimeMs = uptimeNowMs,
                    eventTimeMs = hTime,
                    frameRenderDeltaMs = frameRenderDeltaMs,
                    actionLabel = "${actionLabel}_HIST",
                    toolKind = toolKind,
                    x = hx,
                    y = hy,
                    pressure = hp,
                    tiltRad = hTilt,
                    orientationRad = hOrient,
                    hoverDistance = hDist,
                    primaryBtn = primaryPressed,
                    secondaryBtn = secondaryPressed,
                    historyBatchSize = historySize,
                    isHovering = isHoverAction,
                    isContact = isContactAction,
                    isDownTransition = false
                )
            )
        }

        output.add(
            recordPoint(
                timestampMs = System.currentTimeMillis(),
                uptimeMs = uptimeNowMs,
                eventTimeMs = event.eventTime,
                frameRenderDeltaMs = frameRenderDeltaMs,
                actionLabel = actionLabel,
                toolKind = toolKind,
                x = event.x,
                y = event.y,
                pressure = event.pressure,
                tiltRad = event.getAxisValue(MotionEvent.AXIS_TILT),
                orientationRad = event.getAxisValue(MotionEvent.AXIS_ORIENTATION),
                hoverDistance = event.getAxisValue(MotionEvent.AXIS_DISTANCE),
                primaryBtn = primaryPressed,
                secondaryBtn = secondaryPressed,
                historyBatchSize = historySize,
                isHovering = isHoverAction,
                isContact = isContactAction,
                isDownTransition = actionMasked == MotionEvent.ACTION_DOWN
            )
        )

        return output
    }

    /**
     * Direct sample ingestion helper for unit testing and deterministic simulation tests.
     */
    fun recordRawPoint(
        uptimeMs: Long,
        eventTimeMs: Long,
        actionLabel: String,
        toolKind: StylusToolKind,
        x: Float,
        y: Float,
        pressure: Float,
        tiltRad: Float = 0f,
        orientationRad: Float = 0f,
        hoverDistance: Float = 0f,
        primaryBtn: Boolean = false,
        secondaryBtn: Boolean = false,
        frameRenderDeltaMs: Double = 0.0,
        isHovering: Boolean = actionLabel.startsWith("HOVER"),
        isContact: Boolean = actionLabel == "DOWN" || actionLabel == "MOVE",
        isDownTransition: Boolean = actionLabel == "DOWN"
    ): StylusTelemetrySample {
        return recordPoint(
            timestampMs = uptimeMs,
            uptimeMs = uptimeMs,
            eventTimeMs = eventTimeMs,
            frameRenderDeltaMs = frameRenderDeltaMs,
            actionLabel = actionLabel,
            toolKind = toolKind,
            x = x,
            y = y,
            pressure = pressure,
            tiltRad = tiltRad,
            orientationRad = orientationRad,
            hoverDistance = hoverDistance,
            primaryBtn = primaryBtn,
            secondaryBtn = secondaryBtn,
            historyBatchSize = 0,
            isHovering = isHovering,
            isContact = isContact,
            isDownTransition = isDownTransition
        )
    }

    private fun recordPoint(
        timestampMs: Long,
        uptimeMs: Long,
        eventTimeMs: Long,
        frameRenderDeltaMs: Double,
        actionLabel: String,
        toolKind: StylusToolKind,
        x: Float,
        y: Float,
        pressure: Float,
        tiltRad: Float,
        orientationRad: Float,
        hoverDistance: Float,
        primaryBtn: Boolean,
        secondaryBtn: Boolean,
        historyBatchSize: Int,
        isHovering: Boolean,
        isContact: Boolean,
        isDownTransition: Boolean
    ): StylusTelemetrySample {
        val inputLatencyMs = (uptimeMs - eventTimeMs).toDouble().coerceIn(0.0, 2000.0)
        totalSamplesCount++
        totalLatencySum += inputLatencyMs
        if (inputLatencyMs < minLatencyMs) minLatencyMs = inputLatencyMs
        if (inputLatencyMs > maxLatencyMs) maxLatencyMs = inputLatencyMs
        if (latencyWindow.size >= 512) latencyWindow.removeFirst()
        latencyWindow.addLast(inputLatencyMs)

        var velocityPxMs = 0f
        if (lastEventTimeMs > 0L && eventTimeMs > lastEventTimeMs) {
            val dtMs = (eventTimeMs - lastEventTimeMs).toDouble()
            if (dtMs in 0.5..250.0) {
                val instantHz = 1000.0 / dtMs
                lastSamplingHz = if (lastSamplingHz <= 0.0) instantHz else (lastSamplingHz * 0.75 + instantHz * 0.25)
                if (lastSamplingHz > peakSamplingHz && lastSamplingHz <= 1000.0) {
                    peakSamplingHz = lastSamplingHz
                }
                val dist = hypot((x - lastX).toDouble(), (y - lastY).toDouble()).toFloat()
                velocityPxMs = (dist / dtMs.toFloat())
            }
        }
        lastEventTimeMs = eventTimeMs
        lastX = x
        lastY = y

        if (isHovering) {
            hoverEventsCount++
            if (lastHoverEventTimeMs > 0L && (eventTimeMs - lastHoverEventTimeMs) in 1..200) {
                val deltaHover = hypot((x - lastHoverX).toDouble(), (y - lastHoverY).toDouble()).toFloat()
                if (deltaHover < 50f) {
                    hoverJitterSum += deltaHover
                    hoverJitterCount++
                }
            }
            lastHoverEventTimeMs = eventTimeMs
            lastHoverX = x
            lastHoverY = y
        }

        if (isDownTransition && lastHoverEventTimeMs > 0L) {
            val hoverDelta = (eventTimeMs - lastHoverEventTimeMs).toDouble()
            if (hoverDelta in 0.0..1000.0) {
                if (hoverToTouchWindow.size >= 128) hoverToTouchWindow.removeFirst()
                hoverToTouchWindow.addLast(hoverDelta)
            }
            lastHoverEventTimeMs = -1L
        }

        val clampedPressure = pressure.coerceAtLeast(0f)
        val level4096 = (clampedPressure.coerceIn(0f, 1f) * 4096f).roundToInt().coerceIn(0, 4096)
        if (isContact || clampedPressure > 0f) {
            pressureSamplesCount++
            pressureSum += clampedPressure
            if (clampedPressure > 0f && clampedPressure < minNonZeroPressure) {
                minNonZeroPressure = clampedPressure
            }
            if (clampedPressure > maxPressure) {
                maxPressure = clampedPressure
            }
            discretePressureLevels.add(level4096)

            val bucket = ((clampedPressure.coerceIn(0f, 0.9999f)) * 16f).toInt().coerceIn(0, 15)
            histogram[bucket]++

            when {
                clampedPressure in 0.05f..0.28f -> lightZoneHits++
                clampedPressure in 0.35f..0.65f -> mediumZoneHits++
                clampedPressure >= 0.78f -> heavyZoneHits++
            }
        }

        val tiltDeg = (tiltRad * 180f / PI.toFloat())
        val orientationDeg = (orientationRad * 180f / PI.toFloat())

        return StylusTelemetrySample(
            timestampMs = timestampMs,
            uptimeMs = uptimeMs,
            eventTimeMs = eventTimeMs,
            inputLatencyMs = inputLatencyMs,
            frameRenderDeltaMs = frameRenderDeltaMs,
            samplingHz = lastSamplingHz,
            actionLabel = actionLabel,
            toolKind = toolKind,
            x = x,
            y = y,
            pressure = clampedPressure,
            pressureLevel4096 = level4096,
            tiltRad = tiltRad,
            tiltDeg = tiltDeg,
            orientationRad = orientationRad,
            orientationDeg = orientationDeg,
            hoverDistance = hoverDistance,
            velocityPxMs = velocityPxMs,
            primaryButtonPressed = primaryBtn,
            secondaryButtonPressed = secondaryBtn,
            historyBatchSize = historyBatchSize,
            isHovering = isHovering,
            isContact = isContact
        )
    }

    fun getLatencyMetrics(lastSample: StylusTelemetrySample?): LatencyMetrics {
        val sorted = latencyWindow.sorted()
        val p95 = percentile(sorted, 0.95)
        val p99 = percentile(sorted, 0.99)
        val avgLat = if (totalSamplesCount > 0) totalLatencySum / totalSamplesCount else 0.0
        val avgHoverTouch = if (hoverToTouchWindow.isNotEmpty()) hoverToTouchWindow.average() else 0.0
        val lastHoverTouch = hoverToTouchWindow.lastOrNull() ?: 0.0
        val frameBudget = if (displayRefreshHz > 0f) 1000.0 / displayRefreshHz else 16.67

        return LatencyMetrics(
            lastInputLatencyMs = lastSample?.inputLatencyMs ?: 0.0,
            minLatencyMs = if (minLatencyMs == Double.MAX_VALUE) 0.0 else minLatencyMs,
            avgLatencyMs = avgLat,
            maxLatencyMs = maxLatencyMs,
            p95LatencyMs = p95,
            p99LatencyMs = p99,
            lastHoverToTouchMs = lastHoverTouch,
            avgHoverToTouchMs = avgHoverTouch,
            currentSamplingHz = lastSamplingHz,
            peakSamplingHz = peakSamplingHz,
            displayRefreshHz = displayRefreshHz,
            frameBudgetMs = frameBudget,
            lastFrameDeltaMs = lastSample?.frameRenderDeltaMs ?: 0.0,
            hoverJitterPx = if (hoverJitterCount > 0) hoverJitterSum / hoverJitterCount else 0f,
            totalSamples = totalSamplesCount,
            totalHistoricalEvents = totalHistoricalEventsCount,
            hoverEventsCount = hoverEventsCount
        )
    }

    fun getPressureStats(): PressureAnalysisStats {
        val avgP = if (pressureSamplesCount > 0) (pressureSum / pressureSamplesCount).toFloat() else 0f
        val minP = if (minNonZeroPressure == Float.MAX_VALUE) 0f else minNonZeroPressure
        return PressureAnalysisStats(
            minNonZeroPressure = minP,
            maxPressure = maxPressure,
            avgPressure = avgP,
            uniqueDiscreteLevels = discretePressureLevels.size,
            estimatedHardwareLevels = 4096,
            lightZoneHits = lightZoneHits,
            mediumZoneHits = mediumZoneHits,
            heavyZoneHits = heavyZoneHits,
            saturationReached = maxPressure >= 0.97f,
            activationThreshold = minP,
            histogramBuckets = histogram.toList()
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val index = ((sorted.size - 1) * p).roundToInt().coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }

    private fun actionToLabel(actionMasked: Int): String = when (actionMasked) {
        MotionEvent.ACTION_DOWN -> "DOWN"
        MotionEvent.ACTION_UP -> "UP"
        MotionEvent.ACTION_MOVE -> "MOVE"
        MotionEvent.ACTION_POINTER_DOWN -> "PTR_DOWN"
        MotionEvent.ACTION_POINTER_UP -> "PTR_UP"
        MotionEvent.ACTION_CANCEL -> "CANCEL"
        MotionEvent.ACTION_HOVER_ENTER -> "HOVER_ENTER"
        MotionEvent.ACTION_HOVER_MOVE -> "HOVER_MOVE"
        MotionEvent.ACTION_HOVER_EXIT -> "HOVER_EXIT"
        MotionEvent.ACTION_BUTTON_PRESS -> "BTN_PRESS"
        MotionEvent.ACTION_BUTTON_RELEASE -> "BTN_RELEASE"
        else -> "ACTION_$actionMasked"
    }

    private fun toolTypeToKind(toolType: Int): StylusToolKind = when (toolType) {
        MotionEvent.TOOL_TYPE_STYLUS -> StylusToolKind.STYLUS
        MotionEvent.TOOL_TYPE_ERASER -> StylusToolKind.ERASER
        MotionEvent.TOOL_TYPE_FINGER -> StylusToolKind.FINGER
        MotionEvent.TOOL_TYPE_MOUSE -> StylusToolKind.MOUSE
        else -> StylusToolKind.UNKNOWN
    }

    companion object {
        fun computeLineJitterStats(
            points: List<Pair<Float, Float>>,
            startX: Float,
            startY: Float,
            endX: Float,
            endY: Float
        ): com.example.data.model.JitterTestStats {
            if (points.isEmpty()) return com.example.data.model.JitterTestStats()
            val dx = endX - startX
            val dy = endY - startY
            val lineLen = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (lineLen <= 1f) return com.example.data.model.JitterTestStats()

            var sumSq = 0.0
            var maxDev = 0f
            for ((px, py) in points) {
                val cross = kotlin.math.abs(dy * px - dx * py + endX * startY - endY * startX)
                val dist = cross / lineLen
                sumSq += dist * dist
                if (dist > maxDev) maxDev = dist
            }
            val rms = kotlin.math.sqrt(sumSq / points.size).toFloat()
            return com.example.data.model.JitterTestStats(
                rmsDeviationPx = rms,
                maxDeviationPx = maxDev,
                samplePoints = points.size
            )
        }
    }
}
