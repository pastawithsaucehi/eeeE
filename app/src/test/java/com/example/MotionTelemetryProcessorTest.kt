package com.example

import com.example.data.local.TestSessionDao
import com.example.data.local.TestSessionEntity
import com.example.data.model.StylusToolKind
import com.example.data.repository.TestSessionRepository
import com.example.hardware.MotionTelemetryProcessor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MotionTelemetryProcessorTest {

    @Test
    fun computesLatencyPollingHoverToTouchAndPressureLevels() {
        val processor = MotionTelemetryProcessor(displayRefreshHz = 120f)

        // Hover at 1000ms (latency 4ms)
        processor.recordRawPoint(
            uptimeMs = 1004L,
            eventTimeMs = 1000L,
            actionLabel = "HOVER_MOVE",
            toolKind = StylusToolKind.STYLUS,
            x = 120f,
            y = 200f,
            pressure = 0f,
            hoverDistance = 0.65f,
            isHovering = true,
            isContact = false
        )

        // Touch down at 1008ms (hover-to-touch = 8ms, latency = 5ms)
        processor.recordRawPoint(
            uptimeMs = 1013L,
            eventTimeMs = 1008L,
            actionLabel = "DOWN",
            toolKind = StylusToolKind.STYLUS,
            x = 121f,
            y = 201f,
            pressure = 0.15f,
            tiltRad = 0.35f,
            isHovering = false,
            isContact = true,
            isDownTransition = true
        )

        // Move at 1012ms (delta 4ms => ~250 Hz, heavy pressure 0.99f)
        val last = processor.recordRawPoint(
            uptimeMs = 1018L,
            eventTimeMs = 1012L,
            actionLabel = "MOVE",
            toolKind = StylusToolKind.STYLUS,
            x = 140f,
            y = 210f,
            pressure = 0.99f,
            tiltRad = 0.50f,
            isHovering = false,
            isContact = true
        )

        val lat = processor.getLatencyMetrics(last)
        val press = processor.getPressureStats()

        assertEquals(3, lat.totalSamples)
        assertEquals(8.0, lat.lastHoverToTouchMs, 0.01)
        assertEquals(4.0, lat.minLatencyMs, 0.01)
        assertEquals(6.0, lat.maxLatencyMs, 0.01)
        assertTrue(lat.currentSamplingHz > 100.0)
        assertEquals(2, press.uniqueDiscreteLevels)
        assertTrue(press.saturationReached)
        assertEquals(1, press.lightZoneHits)
        assertEquals(1, press.heavyZoneHits)
    }

    @Test
    fun csvAndJsonExportContainSessionMetricsAndSamples() {
        val fakeDao = object : TestSessionDao {
            override fun getAllSessions(): Flow<List<TestSessionEntity>> = flowOf(emptyList())
            override suspend fun insertSession(session: TestSessionEntity): Long = 1L
            override suspend fun deleteSessionById(id: Long) = Unit
            override suspend fun deleteAllSessions() = Unit
        }
        val repo = TestSessionRepository(fakeDao)
        val processor = MotionTelemetryProcessor(60f)
        val s1 = processor.recordRawPoint(
            uptimeMs = 2005L,
            eventTimeMs = 2000L,
            actionLabel = "DOWN",
            toolKind = StylusToolKind.STYLUS,
            x = 50f,
            y = 75f,
            pressure = 0.42f,
            isHovering = false,
            isContact = true,
            isDownTransition = true
        )

        val encoded = repo.encodeSamplesToJson(listOf(s1))
        val session = TestSessionEntity(
            id = 7L,
            title = "Note 20 Ultra Sweep",
            testMode = "Canvas Precision",
            startedAtMs = 1700000000000L,
            durationMs = 1200L,
            deviceModel = "samsung SM-N986U",
            matchedGeneration = "Galaxy Note 20 Ultra",
            androidVersion = "Android 13 (API 33)",
            displayRefreshHz = 120f,
            sampleCount = 1,
            avgLatencyMs = 5.0,
            minLatencyMs = 5.0,
            maxLatencyMs = 5.0,
            p95LatencyMs = 5.0,
            p99LatencyMs = 5.0,
            avgSamplingHz = 240.0,
            peakSamplingHz = 240.0,
            avgHoverToTouchMs = 8.0,
            peakPressure = 0.42f,
            uniquePressureLevels = 1,
            hoverEventsCount = 0,
            buttonPressCount = 0,
            airActionCount = 0,
            samplesJson = encoded
        )

        val csv = repo.buildCsvReport(session)
        val json = repo.buildJsonReport(session)

        assertTrue(csv.contains("Note 20 Ultra Sweep"))
        assertTrue(csv.contains("timestamp_ms,uptime_ms,event_time_ms"))
        assertTrue(csv.contains("0.4200"))
        assertTrue(json.contains("\"reportFormat\": \"spen_lab_diagnostic_v1\""))
        assertTrue(json.contains("\"matchedGeneration\": \"Galaxy Note 20 Ultra\""))
    }

    @Test
    fun mapsPressureTo0To4096ScaleAndComputesLineJitterRms() {
        val processor = MotionTelemetryProcessor(60f)
        val half = processor.recordRawPoint(
            uptimeMs = 1005L,
            eventTimeMs = 1000L,
            actionLabel = "MOVE",
            toolKind = StylusToolKind.STYLUS,
            x = 10f,
            y = 10f,
            pressure = 0.5f,
            isHovering = false,
            isContact = true
        )
        val full = processor.recordRawPoint(
            uptimeMs = 1015L,
            eventTimeMs = 1010L,
            actionLabel = "MOVE",
            toolKind = StylusToolKind.STYLUS,
            x = 20f,
            y = 20f,
            pressure = 1.0f,
            isHovering = false,
            isContact = true
        )

        assertEquals(2048, half.pressureLevel4096)
        assertEquals(4096, full.pressureLevel4096)

        // Line along y = 0 from (0,0) to (100,0); points at y = +3 and y = -3 => RMS = 3.0, Max = 3.0
        val jitter = MotionTelemetryProcessor.computeLineJitterStats(
            points = listOf(20f to 3f, 50f to -3f, 80f to 3f),
            startX = 0f,
            startY = 0f,
            endX = 100f,
            endY = 0f
        )
        assertEquals(3, jitter.samplePoints)
        assertEquals(3.0f, jitter.rmsDeviationPx, 0.01f)
        assertEquals(3.0f, jitter.maxDeviationPx, 0.01f)
    }
}
