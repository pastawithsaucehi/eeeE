package com.example.data.repository

import com.example.data.local.TestSessionDao
import com.example.data.local.TestSessionEntity
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TestSessionRepository(private val dao: TestSessionDao) {

    val allSessions: Flow<List<TestSessionEntity>> = dao.getAllSessions()

    suspend fun saveSession(session: TestSessionEntity): Long = dao.insertSession(session)

    suspend fun deleteSession(id: Long) = dao.deleteSessionById(id)

    suspend fun clearAllSessions() = dao.deleteAllSessions()

    fun encodeSamplesToJson(samples: List<StylusTelemetrySample>): String {
        val array = JSONArray()
        for (sample in samples) {
            val obj = JSONObject().apply {
                put("timestampMs", sample.timestampMs)
                put("uptimeMs", sample.uptimeMs)
                put("eventTimeMs", sample.eventTimeMs)
                put("inputLatencyMs", round3(sample.inputLatencyMs))
                put("frameRenderDeltaMs", round3(sample.frameRenderDeltaMs))
                put("samplingHz", round2(sample.samplingHz))
                put("action", sample.actionLabel)
                put("toolType", sample.toolKind.name)
                put("x", round2(sample.x.toDouble()))
                put("y", round2(sample.y.toDouble()))
                put("pressure", round4(sample.pressure.toDouble()))
                put("tiltDeg", round2(sample.tiltDeg.toDouble()))
                put("orientationDeg", round2(sample.orientationDeg.toDouble()))
                put("hoverDistance", round3(sample.hoverDistance.toDouble()))
                put("velocityPxMs", round3(sample.velocityPxMs.toDouble()))
                put("primaryBtn", sample.primaryButtonPressed)
                put("secondaryBtn", sample.secondaryButtonPressed)
                put("historyBatch", sample.historyBatchSize)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeSamplesFromJson(json: String): List<StylusTelemetrySample> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            val result = ArrayList<StylusTelemetrySample>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val toolStr = obj.optString("toolType", StylusToolKind.UNKNOWN.name)
                val tool = runCatching { StylusToolKind.valueOf(toolStr) }.getOrDefault(StylusToolKind.UNKNOWN)
                result.add(
                    StylusTelemetrySample(
                        timestampMs = obj.optLong("timestampMs"),
                        uptimeMs = obj.optLong("uptimeMs"),
                        eventTimeMs = obj.optLong("eventTimeMs"),
                        inputLatencyMs = obj.optDouble("inputLatencyMs"),
                        frameRenderDeltaMs = obj.optDouble("frameRenderDeltaMs"),
                        samplingHz = obj.optDouble("samplingHz"),
                        actionLabel = obj.optString("action", "UNKNOWN"),
                        toolKind = tool,
                        x = obj.optDouble("x", 0.0).toFloat(),
                        y = obj.optDouble("y", 0.0).toFloat(),
                        pressure = obj.optDouble("pressure", 0.0).toFloat(),
                        tiltDeg = obj.optDouble("tiltDeg", 0.0).toFloat(),
                        orientationDeg = obj.optDouble("orientationDeg", 0.0).toFloat(),
                        hoverDistance = obj.optDouble("hoverDistance", 0.0).toFloat(),
                        velocityPxMs = obj.optDouble("velocityPxMs", 0.0).toFloat(),
                        primaryButtonPressed = obj.optBoolean("primaryBtn", false),
                        secondaryButtonPressed = obj.optBoolean("secondaryBtn", false),
                        historyBatchSize = obj.optInt("historyBatch", 0),
                        isHovering = obj.optString("action").startsWith("HOVER"),
                        isContact = obj.optDouble("pressure", 0.0) > 0.0
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun buildCsvReport(session: TestSessionEntity): String {
        val sb = StringBuilder()
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US)
        sb.appendLine("# S Pen Lab Diagnostic Report")
        sb.appendLine("# Session Title,${escapeCsv(session.title)}")
        sb.appendLine("# Test Mode,${escapeCsv(session.testMode)}")
        sb.appendLine("# Started At,${escapeCsv(isoFormat.format(Date(session.startedAtMs)))}")
        sb.appendLine("# Duration (ms),${session.durationMs}")
        sb.appendLine("# Device Model,${escapeCsv(session.deviceModel)}")
        sb.appendLine("# Matched Note Profile,${escapeCsv(session.matchedGeneration)}")
        sb.appendLine("# Android Version,${escapeCsv(session.androidVersion)}")
        sb.appendLine("# Display Refresh (Hz),${String.format(Locale.US, "%.2f", session.displayRefreshHz)}")
        sb.appendLine("# Sample Count,${session.sampleCount}")
        sb.appendLine("# Avg Input Latency (ms),${String.format(Locale.US, "%.3f", session.avgLatencyMs)}")
        sb.appendLine("# Min Latency (ms),${String.format(Locale.US, "%.3f", session.minLatencyMs)}")
        sb.appendLine("# Max Latency (ms),${String.format(Locale.US, "%.3f", session.maxLatencyMs)}")
        sb.appendLine("# P95 Latency (ms),${String.format(Locale.US, "%.3f", session.p95LatencyMs)}")
        sb.appendLine("# P99 Latency (ms),${String.format(Locale.US, "%.3f", session.p99LatencyMs)}")
        sb.appendLine("# Avg Sampling Rate (Hz),${String.format(Locale.US, "%.2f", session.avgSamplingHz)}")
        sb.appendLine("# Peak Sampling Rate (Hz),${String.format(Locale.US, "%.2f", session.peakSamplingHz)}")
        sb.appendLine("# Avg Hover-to-Touch Delay (ms),${String.format(Locale.US, "%.3f", session.avgHoverToTouchMs)}")
        sb.appendLine("# Peak Pressure,${String.format(Locale.US, "%.4f", session.peakPressure)}")
        sb.appendLine("# Unique Pressure Levels,${session.uniquePressureLevels}")
        sb.appendLine("# Hover Events,${session.hoverEventsCount}")
        sb.appendLine("# Button Presses,${session.buttonPressCount}")
        sb.appendLine("# Air Actions / Keys,${session.airActionCount}")
        sb.appendLine("timestamp_ms,uptime_ms,event_time_ms,input_latency_ms,frame_render_delta_ms,sampling_hz,action,tool_type,x,y,pressure,tilt_deg,orientation_deg,hover_distance,velocity_px_ms,primary_btn,secondary_btn,history_batch")

        val samples = decodeSamplesFromJson(session.samplesJson)
        for (s in samples) {
            sb.append(s.timestampMs).append(',')
            sb.append(s.uptimeMs).append(',')
            sb.append(s.eventTimeMs).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.inputLatencyMs)).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.frameRenderDeltaMs)).append(',')
            sb.append(String.format(Locale.US, "%.2f", s.samplingHz)).append(',')
            sb.append(escapeCsv(s.actionLabel)).append(',')
            sb.append(escapeCsv(s.toolKind.name)).append(',')
            sb.append(String.format(Locale.US, "%.2f", s.x)).append(',')
            sb.append(String.format(Locale.US, "%.2f", s.y)).append(',')
            sb.append(String.format(Locale.US, "%.4f", s.pressure)).append(',')
            sb.append(String.format(Locale.US, "%.2f", s.tiltDeg)).append(',')
            sb.append(String.format(Locale.US, "%.2f", s.orientationDeg)).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.hoverDistance)).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.velocityPxMs)).append(',')
            sb.append(s.primaryButtonPressed).append(',')
            sb.append(s.secondaryButtonPressed).append(',')
            sb.appendLine(s.historyBatchSize)
        }
        return sb.toString()
    }

    fun buildJsonReport(session: TestSessionEntity): String {
        val root = JSONObject().apply {
            put("reportFormat", "spen_lab_diagnostic_v1")
            put("session", sessionToJsonObject(session, includeSamples = true))
        }
        return root.toString(2)
    }

    fun buildCombinedCsvReport(sessions: List<TestSessionEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("session_id,title,test_mode,started_at_ms,duration_ms,device_model,matched_generation,android_version,display_refresh_hz,sample_count,avg_latency_ms,min_latency_ms,max_latency_ms,p95_latency_ms,p99_latency_ms,avg_sampling_hz,peak_sampling_hz,avg_hover_to_touch_ms,peak_pressure,unique_pressure_levels,hover_events,button_presses,air_actions")
        for (s in sessions) {
            sb.append(s.id).append(',')
            sb.append(escapeCsv(s.title)).append(',')
            sb.append(escapeCsv(s.testMode)).append(',')
            sb.append(s.startedAtMs).append(',')
            sb.append(s.durationMs).append(',')
            sb.append(escapeCsv(s.deviceModel)).append(',')
            sb.append(escapeCsv(s.matchedGeneration)).append(',')
            sb.append(escapeCsv(s.androidVersion)).append(',')
            sb.append(String.format(Locale.US, "%.2f", s.displayRefreshHz)).append(',')
            sb.append(s.sampleCount).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.avgLatencyMs)).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.minLatencyMs)).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.maxLatencyMs)).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.p95LatencyMs)).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.p99LatencyMs)).append(',')
            sb.append(String.format(Locale.US, "%.2f", s.avgSamplingHz)).append(',')
            sb.append(String.format(Locale.US, "%.2f", s.peakSamplingHz)).append(',')
            sb.append(String.format(Locale.US, "%.3f", s.avgHoverToTouchMs)).append(',')
            sb.append(String.format(Locale.US, "%.4f", s.peakPressure)).append(',')
            sb.append(s.uniquePressureLevels).append(',')
            sb.append(s.hoverEventsCount).append(',')
            sb.append(s.buttonPressCount).append(',')
            sb.appendLine(s.airActionCount)
        }
        return sb.toString()
    }

    fun buildCombinedJsonReport(sessions: List<TestSessionEntity>): String {
        val array = JSONArray()
        for (s in sessions) {
            array.put(sessionToJsonObject(s, includeSamples = true))
        }
        val root = JSONObject().apply {
            put("reportFormat", "spen_lab_batch_v1")
            put("exportedAtMs", System.currentTimeMillis())
            put("sessionCount", sessions.size)
            put("sessions", array)
        }
        return root.toString(2)
    }

    private fun sessionToJsonObject(session: TestSessionEntity, includeSamples: Boolean): JSONObject {
        return JSONObject().apply {
            put("id", session.id)
            put("title", session.title)
            put("testMode", session.testMode)
            put("startedAtMs", session.startedAtMs)
            put("durationMs", session.durationMs)
            put("device", JSONObject().apply {
                put("model", session.deviceModel)
                put("matchedGeneration", session.matchedGeneration)
                put("androidVersion", session.androidVersion)
                put("displayRefreshHz", round2(session.displayRefreshHz.toDouble()))
            })
            put("metrics", JSONObject().apply {
                put("sampleCount", session.sampleCount)
                put("avgLatencyMs", round3(session.avgLatencyMs))
                put("minLatencyMs", round3(session.minLatencyMs))
                put("maxLatencyMs", round3(session.maxLatencyMs))
                put("p95LatencyMs", round3(session.p95LatencyMs))
                put("p99LatencyMs", round3(session.p99LatencyMs))
                put("avgSamplingHz", round2(session.avgSamplingHz))
                put("peakSamplingHz", round2(session.peakSamplingHz))
                put("avgHoverToTouchMs", round3(session.avgHoverToTouchMs))
                put("peakPressure", round4(session.peakPressure.toDouble()))
                put("uniquePressureLevels", session.uniquePressureLevels)
                put("hoverEventsCount", session.hoverEventsCount)
                put("buttonPressCount", session.buttonPressCount)
                put("airActionCount", session.airActionCount)
            })
            if (includeSamples) {
                val arr = runCatching { JSONArray(session.samplesJson) }.getOrElse { JSONArray() }
                put("samples", arr)
            }
        }
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun round2(v: Double): Double = kotlin.math.round(v * 100.0) / 100.0
    private fun round3(v: Double): Double = kotlin.math.round(v * 1000.0) / 1000.0
    private fun round4(v: Double): Double = kotlin.math.round(v * 10000.0) / 10000.0
}
