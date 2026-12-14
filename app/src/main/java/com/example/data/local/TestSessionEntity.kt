package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "test_sessions")
data class TestSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val testMode: String,
    val startedAtMs: Long,
    val durationMs: Long,
    val deviceModel: String,
    val matchedGeneration: String,
    val androidVersion: String,
    val displayRefreshHz: Float,
    val sampleCount: Int,
    val avgLatencyMs: Double,
    val minLatencyMs: Double,
    val maxLatencyMs: Double,
    val p95LatencyMs: Double,
    val p99LatencyMs: Double,
    val avgSamplingHz: Double,
    val peakSamplingHz: Double,
    val avgHoverToTouchMs: Double,
    val peakPressure: Float,
    val uniquePressureLevels: Int,
    val hoverEventsCount: Int,
    val buttonPressCount: Int,
    val airActionCount: Int,
    val samplesJson: String
)
