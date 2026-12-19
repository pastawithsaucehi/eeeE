package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class LabTab(val label: String) {
    CANVAS("Canvas"),
    HOVER_LATENCY("Hover"),
    OSCILLOSCOPE("Sensors"),
    TESTS_ARENA("36 Tests"),
    PEN_ARCADE("Arcade"),
    WACOM_ENG("Wacom"),
    SUBSYSTEM_HUB("Subsys"),
    AIR_BLUETOOTH("Air/BT"),
    LIVE_STUDIO("Studio"),
    DATA_LOGS("Logs")
}

enum class CanvasSubMode(val label: String) {
    FREE_DRAW("Free Draw"),
    DEAD_ZONE_GRID("Dead-Zone Grid"),
    JITTER_LINE("Jitter Ruler"),
    PRESSURE_4096("0–4096")
}

enum class CanvasBrushFx(val label: String) {
    STANDARD("Normal Ink"),
    VELOCITY_HEAT("Vel Heat"),
    TILT_PRISM("Tilt Prism"),
    SYMMETRY_4X("4× Mirror")
}

data class CanvasCaliperStats(
    val startX: Float = 0f,
    val startY: Float = 0f,
    val currentX: Float = 0f,
    val currentY: Float = 0f,
    val chordLengthPx: Float = 0f,
    val chordAngleDeg: Float = 0f,
    val totalStrokeLengthPx: Float = 0f,
    val activeDrawing: Boolean = false
)

enum class StylusToolKind(val displayName: String) {
    STYLUS("S Pen / Stylus"),
    ERASER("Stylus Eraser"),
    FINGER("Finger Touch"),
    MOUSE("Mouse / Pointer"),
    UNKNOWN("Unknown Input")
}

data class StylusTelemetrySample(
    val timestampMs: Long = 0L,
    val uptimeMs: Long = 0L,
    val eventTimeMs: Long = 0L,
    val inputLatencyMs: Double = 0.0,
    val frameRenderDeltaMs: Double = 0.0,
    val samplingHz: Double = 0.0,
    val actionLabel: String = "IDLE",
    val toolKind: StylusToolKind = StylusToolKind.UNKNOWN,
    val x: Float = 0f,
    val y: Float = 0f,
    val pressure: Float = 0f,
    val pressureLevel4096: Int = 0,
    val tiltRad: Float = 0f,
    val tiltDeg: Float = 0f,
    val orientationRad: Float = 0f,
    val orientationDeg: Float = 0f,
    val hoverDistance: Float = 0f,
    val velocityPxMs: Float = 0f,
    val primaryButtonPressed: Boolean = false,
    val secondaryButtonPressed: Boolean = false,
    val historyBatchSize: Int = 0,
    val isHovering: Boolean = false,
    val isContact: Boolean = false
)

data class JitterTestStats(
    val rmsDeviationPx: Float = 0f,
    val maxDeviationPx: Float = 0f,
    val samplePoints: Int = 0
)

data class StrokeSegment(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val pressure: Float,
    val tiltDeg: Float,
    val isEraser: Boolean,
    val isButtonPressed: Boolean,
    val colorOverride: Color? = null
)

data class LatencyMetrics(
    val lastInputLatencyMs: Double = 0.0,
    val minLatencyMs: Double = 0.0,
    val avgLatencyMs: Double = 0.0,
    val maxLatencyMs: Double = 0.0,
    val p95LatencyMs: Double = 0.0,
    val p99LatencyMs: Double = 0.0,
    val lastHoverToTouchMs: Double = 0.0,
    val avgHoverToTouchMs: Double = 0.0,
    val currentSamplingHz: Double = 0.0,
    val peakSamplingHz: Double = 0.0,
    val displayRefreshHz: Float = 60f,
    val frameBudgetMs: Double = 16.67,
    val lastFrameDeltaMs: Double = 0.0,
    val hoverJitterPx: Float = 0f,
    val totalSamples: Int = 0,
    val totalHistoricalEvents: Int = 0,
    val hoverEventsCount: Int = 0
)

data class PressureAnalysisStats(
    val minNonZeroPressure: Float = 0f,
    val maxPressure: Float = 0f,
    val avgPressure: Float = 0f,
    val uniqueDiscreteLevels: Int = 0,
    val estimatedHardwareLevels: Int = 4096,
    val lightZoneHits: Int = 0,
    val mediumZoneHits: Int = 0,
    val heavyZoneHits: Int = 0,
    val saturationReached: Boolean = false,
    val activationThreshold: Float = 0f,
    val histogramBuckets: List<Int> = List(16) { 0 }
)

data class KeyButtonEventLog(
    val id: Long,
    val timestampMs: Long,
    val source: String,
    val code: Int,
    val label: String,
    val action: String,
    val details: String
)

data class AirActionChecklistState(
    val sideButtonPrimaryDetected: Boolean = false,
    val sideButtonSecondaryDetected: Boolean = false,
    val eraserTipDetected: Boolean = false,
    val singleClickKeyDetected: Boolean = false,
    val doubleClickOrMediaDetected: Boolean = false,
    val hoverPlusButtonDetected: Boolean = false
)

data class NoteDeviceProfile(
    val modelName: String,
    val manufacturer: String,
    val deviceCode: String,
    val androidVersion: String,
    val apiLevel: Int,
    val matchedGeneration: String,
    val isKnownNoteFamily: Boolean,
    val expectedPressureLevels: Int,
    val expectedRefreshHz: Int,
    val measuredRefreshHz: Float,
    val supportsBleSPen: Boolean,
    val supportsAirActions: Boolean,
    val stylusDeviceCount: Int,
    val stylusDeviceName: String,
    val hasPressureAxis: Boolean,
    val pressureResolution: Float,
    val hasTiltAxis: Boolean,
    val hasOrientationAxis: Boolean,
    val hasHoverDistanceAxis: Boolean,
    val compatibilityNotes: String
)

data class BondedStylusDevice(
    val name: String,
    val address: String,
    val isLikelySPen: Boolean,
    val transportType: String,
    val isGattConnected: Boolean,
    val rssiDbm: Int? = null
)

data class BluetoothSPenStatus(
    val bluetoothSupported: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val permissionGranted: Boolean = false,
    val needsRuntimePermission: Boolean = false,
    val bondedStylusDevices: List<BondedStylusDevice> = emptyList(),
    val allBondedCount: Int = 0,
    val bleScanActive: Boolean = false,
    val discoveredDevices: List<BondedStylusDevice> = emptyList(),
    val latestRssiDbm: Int? = null,
    val statusMessage: String = "Checking Bluetooth adapter..."
)

data class ImuMotionSnapshot(
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 0f,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val yawDeg: Float = 0f,
    val sensorsAvailable: Boolean = false
)

enum class UiLayoutStyle(val label: String) {
    STANDARD("Standard"),
    COMPACT_HUD("Compact HUD"),
    ENGINEER_SPLIT("Engineer")
}

enum class SensorsSubMode(val label: String) {
    PRESSURE_4096("0–4096 & Charts"),
    HARMONIC_FFT("DSP & Phase"),
    COMPLEX_DIAGNOSTICS("Complex Lab")
}

data class EmfTelemetrySnapshot(
    val magX: Float = 0f,
    val magY: Float = 0f,
    val magZ: Float = 0f,
    val magnitudeUt: Float = 0f,
    val baselineUt: Float = 0f,
    val deltaUt: Float = 0f,
    val peakDeltaUt: Float = 0f,
    val sensorName: String = "Unavailable",
    val sensorAvailable: Boolean = false,
    val emrCoilLocked: Boolean = false,
    val emrHoverDistance: Float = 0f,
    val historyMagnitudeUt: List<Float> = emptyList()
)

data class GyroSamplePoint(
    val gx: Float,
    val gy: Float,
    val gz: Float
)

data class RawMotionPacket(
    val deviceId: Int = -1,
    val sourceHex: String = "0x0000",
    val actionLabel: String = "IDLE",
    val pointerCount: Int = 0,
    val historySize: Int = 0,
    val buttonStateHex: String = "0x0000",
    val touchMajor: Float = 0f,
    val touchMinor: Float = 0f,
    val toolMajor: Float = 0f,
    val toolMinor: Float = 0f,
    val rawPressure: Float = 0f,
    val pressure4096: Int = 0,
    val tiltRad: Float = 0f,
    val orientationRad: Float = 0f,
    val hoverDistance: Float = 0f,
    val eventTimeMs: Long = 0L,
    val uptimeMs: Long = 0L,
    val dtMs: Double = 0.0,
    val dtJitterStdDevMs: Double = 0.0,
    val vsyncMissCount: Int = 0
)

data class StylusAxisCapability(
    val deviceName: String,
    val axisName: String,
    val min: Float,
    val max: Float,
    val flat: Float,
    val fuzz: Float,
    val resolution: Float
)

data class DynamicsSamplePoint(
    val velocityPxMs: Float,
    val accelPxMs2: Float,
    val pressureSlopePerMs: Float
)

data class BatchedSubFramePoint(
    val index: Int,
    val eventTimeMs: Long,
    val dtMs: Double,
    val dx: Float,
    val dy: Float,
    val pressure4096: Int
)

data class HardwareSensorInfo(
    val name: String,
    val vendor: String,
    val typeLabel: String,
    val maxRange: Float,
    val resolution: Float,
    val minDelayUs: Int,
    val powerMa: Float
)

data class SuperComplexTelemetryState(
    val dynamicsHistory: List<DynamicsSamplePoint> = emptyList(),
    val currentVelocityPxMs: Float = 0f,
    val peakVelocityPxMs: Float = 0f,
    val currentAccelPxMs2: Float = 0f,
    val currentDpDtPerMs: Float = 0f,
    val dtHistogramBins: List<Int> = List(12) { 0 }, // 0-2, 2-4, ... >=22 ms
    val emfNoiseRmsUt: Float = 0f,
    val emfAnomalyDetected: Boolean = false,
    val initialTouchActivation4096: Int = 0,
    val lastLiftOffPressure4096: Int = 0,
    val lastApproachHoverDist: Float = 0f,
    val batchCompressionRatio: Float = 1f,
    val latestBatchPoints: List<BatchedSubFramePoint> = emptyList(),
    val vsyncMissRatePct: Float = 0f,
    val totalPacketsAnalyzed: Int = 0,
    val sensorMatrix: List<HardwareSensorInfo> = emptyList()
)

data class ActivePointerSample(
    val id: Int,
    val x: Float,
    val y: Float,
    val pressure: Float,
    val touchMajor: Float,
    val toolMajor: Float,
    val toolKind: StylusToolKind
)

data class HaymanTelemetryState(
    val activePointers: List<ActivePointerSample> = emptyList(),
    val maxConcurrentPointers: Int = 0,
    val fingerVsStylusSwitches: Int = 0,
    val highRateImuActive: Boolean = false,
    val highGainEmfThresholdUt: Float = 4.0f,
    val legacyAndroid8To11Mode: Boolean = false
)

data class CalibrationTelemetryState(
    val pressureCurveLinearityPct: Float = 0f,
    val edgeCornerCoveragePct: Float = 0f,
    val hoverHeightStabilityPct: Float = 100f,
    val tiltAzimuthCoverageDeg: Float = 0f,
    val radialDriftPx: Float = 0f,
    val testedPressureBins: Int = 0,
    val calibrationGrade: String = "READY"
)

enum class LabWorkspaceMode(val label: String) {
    BENCH("Bench Labs"),
    STATUS("Status"),
    NEXT_LEVEL_DIAGNOSTIC("Next-Level Lab"),
    MICRO_100_SUITE("100 Micro"),
    QUANTUM_FFT_LAB("DSP / FFT"),
    PHYSICS_VECTOR_LAB("Physics Ink"),
    PARALLAX_OPTICS_LAB("3D Gimbal"),
    PEN_3D_ATTITUDE_LAB("3D Pen Arena"),
    POLLING_JITTER_ARENA("Hz & Jitter Lab"),
    IPAD_PENCIL_PRO_LAB("iPad Pencil Pro"),
    EMR_SYNTH_LAB("EMR Synth"),
    PRESSURE_CURVE_LAB("Pressure Curve"),
    NIB_HEALTH_LAB("Nib Health"),
    MAGNET_INTERFERENCE_MAPPER("Magnet Map"),
    TOUCH_TO_VISUAL_LATENCY("Touch->Visual ms"),
    HOVER_TILT_LAB("Hover Z & Tilt"),
    AIR_ACTIONS_VALIDATOR("Air & BT Test"),
    CALIBRATING("1. Calibrate"),
    QUICK_AUDIT("2. 10s Audit"),
    PALM_TEST("3. Palm Test"),
    NIB_TILT_TEST("4. Nib & Tilt"),
    BURST_TEST("5. Burst Speed"),
    HOVER_HEIGHT_TEST("6. Hover Z"),
    EDGE_BEZEL_TEST("7. Edge Sweep"),
    FAST_ZIGZAG_TEST("8. ZigZag Hz"),
    STAIRCASE_FORCE_TEST("9. Force Steps"),
    CIRCLE_TRACER_TEST("10. Circle RMS"),
    ERASER_BUTTON_TEST("11. Btn & Eraser"),
    HOVER_FLICK_SNAP_TEST("12. Hover->Ink"),
    CORNER_MICRO_TAP_TEST("13. Micro Tap"),
    EMF_COIL_MAP_TEST("14. EMF Coil"),
    BATCH_SYNC_TEST("15. VSync & Batch"),
    SCREEN_PROTECTOR_TEST("16. Screen Guard"),
    MAGNET_INTERFERENCE_TEST("17. Magnet Flux"),
    NOTE_EDGE_CORNER_GRID_TEST("18. Note Edge Grid"),
    TRAJECTORY_SMOOTHNESS_TEST("19. Smoothness"),
    DIAGONAL_LINEARITY_TEST("20. Diag Polarity"),
    STROKE_CONTINUITY_TEST("21. Ink Dropouts"),
    TILT_SHADING_TEST("22. Tilt Shade"),
    BARREL_CADENCE_TEST("23. Double Click"),
    FEATHER_TOUCH_TEST("24. Feather <5%"),
    SUBPIXEL_QUANT_TEST("25. Sub-Pixel"),
    HOVER_DROPOUT_TEST("26. Hover Lock"),
    ERASER_INVERSION_TEST("27. Tail Eraser"),
    THERMAL_BURN_TEST("28. 240Hz Burn"),
    CORNER_FLICK_TIMING_TEST("29. Corner Flick"),
    PREDICTION_ACCURACY_TEST("30. Pred Overlay"),
    FFT_SPECTRUM_TEST("31. ADC ENOB & THD"),
    POINCARE_JITTER_TEST("32. Poincaré Δt"),
    AZIMUTH_24_SECTOR_TEST("33. 24-Sector Rot"),
    FORCE_IMPULSE_TEST("34. Impulse ∫P·dt"),
    MICRO_SPIRAL_TEST("35. Micro-Spiral"),
    EMR_HARMONIC_DRIFT_TEST("36. EMF SNR Drift")
}

data class CalibrationTargetHit(
    val targetIndex: Int,
    val label: String,
    val targetNormX: Float,
    val targetNormY: Float,
    val hitX: Float? = null,
    val hitY: Float? = null,
    val offsetPx: Float = 0f,
    val locked: Boolean = false
)

fun defaultCalibrationTargets(): List<CalibrationTargetHit> = listOf(
    CalibrationTargetHit(0, "CENTER", 0.50f, 0.50f),
    CalibrationTargetHit(1, "TL", 0.16f, 0.20f),
    CalibrationTargetHit(2, "TR", 0.84f, 0.20f),
    CalibrationTargetHit(3, "BL", 0.16f, 0.80f),
    CalibrationTargetHit(4, "BR", 0.84f, 0.80f)
)

data class ActiveCalibrationWizardState(
    val isRunning: Boolean = false,
    val hoverBaselineVerified: Boolean = false,
    val targets: List<CalibrationTargetHit> = defaultCalibrationTargets(),
    val avgOffsetPx: Float = 0f,
    val maxOffsetPx: Float = 0f,
    val pressureBinsHit: Int = 0,
    val tiltSectorsHit: Int = 0,
    val completionPct: Float = 0f,
    val statusLabel: String = "Tap crosshairs with your S Pen to measure nib offset & calibrate"
)

data class TimedAuditState(
    val isRunning: Boolean = false,
    val finished: Boolean = false,
    val remainingSec: Int = 10,
    val totalDurationSec: Int = 10,
    val sampleCount: Int = 0,
    val bestLatencyMs: Double = 0.0,
    val avgLatencyMs: Double = 0.0,
    val peakHz: Double = 0.0,
    val pressureBinsHit: Int = 0,
    val hoverDetected: Boolean = false,
    val tiltDetected: Boolean = false,
    val buttonDetected: Boolean = false,
    val overallScore: Int = 0,
    val verdict: String = "READY TO AUDIT"
)

data class PalmTestContactPoint(
    val x: Float,
    val y: Float,
    val radiusPx: Float,
    val isStylus: Boolean
)

data class PalmRejectionTestState(
    val isRunning: Boolean = false,
    val strictPalmGuard: Boolean = true,
    val stylusEvents: Int = 0,
    val fingerOrPalmEvents: Int = 0,
    val simultaneousConflicts: Int = 0,
    val palmLeakCount: Int = 0,
    val recentPoints: List<PalmTestContactPoint> = emptyList(),
    val isolationScore: Int = 0,
    val verdict: String = "READY TO TEST"
)

data class NibTiltTestState(
    val sampleCount: Int = 0,
    val minActivation4096: Int = 0,
    val maxPressure4096: Int = 0,
    val hysteresisGap4096: Int = 0,
    val peakTiltDeg: Float = 0f,
    val tiltSectors: List<Boolean> = List(12) { false },
    val pressureBucketsHit: Int = 0,
    val nibHealthScore: Int = 0,
    val verdict: String = "DRAW & TILT 360°"
)

data class BurstSpeedTestState(
    val isRunning: Boolean = false,
    val finished: Boolean = false,
    val targetIndex: Int = 0,
    val totalTargets: Int = 5,
    val targetNormX: Float = 0.5f,
    val targetNormY: Float = 0.5f,
    val targetSpawnedAtMs: Long = 0L,
    val reactionTimesMs: List<Double> = emptyList(),
    val avgReactionMs: Double = 0.0,
    val bestReactionMs: Double = 0.0,
    val peakPollingHz: Double = 0.0,
    val peakFlickVelocityPxMs: Float = 0f,
    val speedScore: Int = 0,
    val verdict: String = "TAP START TO RACE"
)

enum class SuiteTestCategory(val label: String) {
    ALL("All 36"),
    PRECISION("Precision"),
    SPEED("Speed"),
    HARDWARE("Hardware")
}

data class SuiteTrailPoint(
    val normX: Float,
    val normY: Float,
    val intensity: Float = 0.5f,
    val isAccent: Boolean = false
)

data class DynamicSuiteTestProgress(
    val mode: LabWorkspaceMode,
    val sampleCount: Int = 0,
    val score: Int = 0,
    val completed: Boolean = false,
    val verdict: String = "READY TO TEST",
    val metric1Label: String = "SAMPLES",
    val metric1Value: String = "0",
    val metric2Label: String = "SCORE",
    val metric2Value: String = "0%",
    val metric3Label: String = "PEAK",
    val metric3Value: String = "—",
    val metric4Label: String = "STATUS",
    val metric4Value: String = "ARMED",
    val hitZones: Set<Int> = emptySet(),
    val recentTrail: List<SuiteTrailPoint> = emptyList(),
    val primaryNumeric: Float = 0f,
    val secondaryNumeric: Float = 0f
)

enum class ArcadeSubMode(val label: String) {
    TARGET_BLITZ("Target Blitz"),
    FORCE_RIBBON("Particle FX"),
    DARE_ROULETTE("Random Dare"),
    HOVER_DEFUSE("Hover Defuse"),
    TILT_SLALOM("Tilt Slalom"),
    CITY_HQ_RACE("HQ City Race")
}

enum class ArcadeCityMap(val cityName: String, val hqTitle: String, val districtTag: String) {
    TOKYO("Tokyo", "Google Tokyo HQ", "Shibuya Stream"),
    MOUNTAIN_VIEW("Mountain View", "Googleplex HQ", "Amphitheatre Pkwy"),
    NEW_YORK("New York", "Google NYC HQ", "111 8th Ave • Chelsea"),
    LONDON("London", "Google UK HQ", "King's Cross")
}

data class CityBuildingBlock(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val heightFactor: Float,
    val label: String = "",
    val isLandmark: Boolean = false
)

data class CityStreetSegment(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val isPrimaryAvenue: Boolean = false,
    val streetName: String = ""
)

data class CityParkZone(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val label: String = "",
    val isWaterway: Boolean = false
)

data class CityMazeCheckpoint(
    val normX: Float,
    val normY: Float,
    val label: String
)

data class CityRaceTrack(
    val city: ArcadeCityMap,
    val startNormX: Float,
    val startNormY: Float,
    val startLabel: String,
    val checkpointNormX: Float,
    val checkpointNormY: Float,
    val checkpointLabel: String,
    val checkpoints: List<CityMazeCheckpoint> = emptyList(),
    val hqNormX: Float,
    val hqNormY: Float,
    val parMs: Long = 7000L,
    val parksAndRivers: List<CityParkZone>,
    val streets: List<CityStreetSegment>,
    val buildings: List<CityBuildingBlock>
)

data class ArcadeSparkPoint(
    val normX: Float,
    val normY: Float,
    val radius: Float,
    val huePhase: Float,
    val isHover: Boolean
)

data class ArcadeDarePrompt(
    val id: Int,
    val title: String,
    val ruleLabel: String,
    val targetGoal: Int = 100
)

data class PenArcadeState(
    val subMode: ArcadeSubMode = ArcadeSubMode.TARGET_BLITZ,
    val score: Int = 0,
    val highScore: Int = 0,
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val targetsPopped: Int = 0,
    val daresCleared: Int = 0,
    val hoverDefusePct: Int = 0,
    val coresDefused: Int = 0,
    val slalomGatesPassed: Int = 0,
    val lastReactionMs: Long = 0L,
    val gateTargetTiltDeg: Float = 12f,
    val targetNormX: Float = 0.5f,
    val targetNormY: Float = 0.5f,
    val targetRule: String = "HIT TARGET!",
    val lastBurstNormX: Float? = null,
    val lastBurstNormY: Float? = null,
    val activeDare: ArcadeDarePrompt = ArcadeDarePrompt(
        id = 0,
        title = "Turbo Flick Dash",
        ruleLabel = "Swipe fast across the pad to hit 100%"
    ),
    val dareProgressPct: Int = 0,
    val totalParticlesEmitted: Int = 0,
    val sparks: List<ArcadeSparkPoint> = emptyList(),
    val selectedCity: ArcadeCityMap = ArcadeCityMap.TOKYO,
    val cityRaceActive: Boolean = false,
    val cityRaceStartedAtMs: Long = 0L,
    val cityRaceElapsedMs: Long = 0L,
    val cityBestRaceMs: Long = 0L,
    val cityCheckpointHit: Boolean = false,
    val cityCheckpointsHit: Int = 0,
    val cityBuildingsHit: Int = 0,
    val cityHqWins: Int = 0,
    val cityLastStarRating: Int = 0,
    val cityCrashDot: Pair<Float, Float>? = null,
    val cityTrail: List<Pair<Float, Float>> = emptyList(),
    val cityPlayerU: Float = 0.12f,
    val cityPlayerV: Float = 0.12f,
    val cityPlayerHeadingRad: Float = 0f,
    val cityDistanceMeters: Int = 480,
    val statusBanner: String = "STRIKE GLOWING TARGET OR ROLL RANDOM DARE"
)

data class DeviceResponseSnapshot(
    val responseStage: String = "STANDBY: AWAITING DIGITIZER IRQ",
    val deviceAckSeq: Long = 0L,
    val isHoverActiveNow: Boolean = false,
    val isTouchActiveNow: Boolean = false,
    val activeToolLabel: String = "IDLE",
    val hoverEventsTotal: Int = 0,
    val touchEventsTotal: Int = 0,
    val irqDispatchLatencyMs: Double = 0.0,
    val choreographerFrameMs: Double = 0.0,
    val frameBudgetMarginMs: Double = 16.67,
    val lastActionTag: String = "NONE",
    val hoverToTouchSnapMs: Double = 0.0,
    val deviceEchoX: Float = 0f,
    val deviceEchoY: Float = 0f,
    val emrCoilCouplingPct: Float = 0f,
    val nibForceMilliNewtons: Float = 0f
)

enum class SubsystemCategory(val label: String, val tag: String) {
    ALL("ALL (16)", "all"),
    RF_EMR("RF / EMR", "rf"),
    BUS_IRQ("BUS / IRQ", "bus"),
    CAL_MECH("CAL / MECH", "mech")
}

data class WacomSubsystemNode(
    val code: String,
    val title: String,
    val category: SubsystemCategory,
    val registerHex: String,
    val statusLabel: String,
    val metricValue: String,
    val signalBars: Int,
    val healthLevel: Int, // 0 = nominal/active, 1 = standby/warm, 2 = fault/alert
    val irqCount: Long,
    val busNote: String
)

data class SubsystemHubState(
    val activeCategory: SubsystemCategory = SubsystemCategory.ALL,
    val selectedNodeCode: String = "EMR_TX_COIL",
    val busProbeCount: Int = 0,
    val watchdogArmed: Boolean = true,
    val spiClockMhz: Float = 24.0f,
    val dmaFillPct: Int = 18,
    val crcPassCount: Int = 64,
    val injectedBurstCount: Int = 0,
    val irqStormCount: Int = 0,
    val turboRailBoosted: Boolean = false,
    val nvmVerifiedCount: Int = 0,
    val dmaRingHead: Int = 6,
    val dmaRingTail: Int = 0,
    val clockDriftPpm: Float = 4.2f,
    val vtxBoostVolts: Float = 12.0f,
    val lastFrameHexBytes: String = "5A A5 01 00 00 00 18 FF",
    val lastScanBanner: String = "24 WACOM SUBSYSTEMS NOMINAL • SPI 24MHz BUS READY"
)

data class PressureCurvePoint(
    val seq: Int,
    val level4096: Int,
    val normalized: Float,
    val isStylus: Boolean,
    val timestampMs: Long
)

data class TouchToVisualSample(
    val seq: Int,
    val inputDispatchMs: Double,
    val frameScheduleMs: Double,
    val drawCommitMs: Double,
    val totalTouchToVisualMs: Double,
    val velocityPxMs: Float,
    val predictedLeadPx: Float,
    val pressure4096: Int,
    val isStylus: Boolean,
    val actionLabel: String
)

data class TouchToVisualStrokePoint(
    val x: Float,
    val y: Float,
    val predictedX: Float = x,
    val predictedY: Float = y,
    val pressure: Float,
    val totalMs: Double,
    val isStylus: Boolean
)

data class TouchToVisualState(
    val lastInputDispatchMs: Double = 0.0,
    val lastFrameScheduleMs: Double = 0.0,
    val lastDrawCommitMs: Double = 0.0,
    val lastTotalMs: Double = 0.0,
    val minTotalMs: Double = 0.0,
    val avgTotalMs: Double = 0.0,
    val maxTotalMs: Double = 0.0,
    val p95TotalMs: Double = 0.0,
    val currentSamplingHz: Double = 0.0,
    val peakSamplingHz: Double = 0.0,
    val displayRefreshHz: Float = 60f,
    val frameBudgetMs: Double = 16.67,
    val strokeCount: Int = 0,
    val sampleCount: Int = 0,
    val stylusSampleCount: Int = 0,
    val lastLagGapPx: Float = 0f,
    val lastVelocityPxMs: Float = 0f,
    val trajectorySmoothnessPct: Float = 100f,
    val meanCurvatureDeg: Float = 0f,
    val trajectoryJerkPxMs3: Float = 0f,
    val spacingCvPct: Float = 0f,
    val predictedVsActualErrorPx: Float = 0f,
    val lastToolLabel: String = "IDLE",
    val recentSamples: List<TouchToVisualSample> = emptyList(),
    val strokeTrail: List<TouchToVisualStrokePoint> = emptyList(),
    val pendingDrawToken: Long = 0L
)

data class HoverTiltSamplePoint(
    val seq: Int,
    val hoverDist: Float,
    val tiltDeg: Float,
    val azimuthDeg: Float,
    val x: Float,
    val y: Float,
    val isHovering: Boolean,
    val isButtonPressed: Boolean,
    val samplingHz: Double
)

data class HoverTiltLabState(
    val sampleCount: Int = 0,
    val hoverEventCount: Int = 0,
    val currentHoverDist: Float = 0f,
    val minHoverDist: Float = 0f,
    val maxHoverDist: Float = 0f,
    val hoverStabilityPct: Float = 100f,
    val hoverJitterPx: Float = 0f,
    val hoverBandHits: Set<Int> = emptySet(),
    val currentTiltDeg: Float = 0f,
    val peakTiltDeg: Float = 0f,
    val currentAzimuthDeg: Float = 0f,
    val tiltSectorsHit: List<Boolean> = List(12) { false },
    val hoverSamplingHz: Double = 0.0,
    val peakHoverHz: Double = 0.0,
    val recentSamples: List<HoverTiltSamplePoint> = emptyList(),
    val hoverTrail: List<HoverTiltSamplePoint> = emptyList()
)

data class AirClickLogEntry(
    val id: Long,
    val timestampMs: Long,
    val pattern: String,
    val keyOrButtonLabel: String,
    val source: String,
    val details: String
)

data class AirActionsValidatorState(
    val singleClickValidated: Boolean = false,
    val doubleClickValidated: Boolean = false,
    val longPressValidated: Boolean = false,
    val hoverComboValidated: Boolean = false,
    val secondaryOrEraserValidated: Boolean = false,
    val airGestureValidated: Boolean = false,
    val lastPattern: String = "STANDBY",
    val lastGestureDirection: String = "NONE",
    val lastKeyOrButtonLabel: String = "Awaiting Input",
    val lastDoubleClickGapMs: Long = 0L,
    val lastHoldDurationMs: Long = 0L,
    val totalRemoteClicks: Int = 0,
    val totalButtonEvents: Int = 0,
    val validationScorePct: Int = 0,
    val recentEvents: List<AirClickLogEntry> = emptyList()
)

enum class NextLevelSubMode(val label: String) {
    ALL_IN_ONE("All 12 Tests"),
    CONTACTING("Contacting"),
    HOVERING("Hovering"),
    WRITING("Writing"),
    FORCE_4096("4096 Staircase"),
    TILT_POLAR("Tilt 360°"),
    DEAD_ZONE("Edge/Dead-Zone"),
    BUTTON_IRQ("Button IRQ"),
    PALM_ISO("Palm Isolation"),
    SMOOTHNESS("Smoothness"),
    MAGNET_FLUX("Magnet Flux"),
    PROTECTOR("Screen Guard")
}

data class NextLevelWritePoint(
    val x: Float,
    val y: Float,
    val pressure: Float,
    val isNewStroke: Boolean,
    val isStylus: Boolean
)

data class NextLevelTelemetryPoint(
    val seq: Int,
    val reportRateKhz: Double,
    val pressure4096: Int,
    val hoverDist: Float,
    val tiltDeg: Float,
    val latencyMs: Double
)

data class NextLevelHysteresisSample(
    val seq: Int,
    val pressure4096: Int,
    val dpDt: Float,
    val isAscending: Boolean
)

data class NextLevelDiagnosticState(
    val activeSubMode: NextLevelSubMode = NextLevelSubMode.ALL_IN_ONE,
    val totalEvents: Int = 0,
    val currentReportKhz: Double = 0.0,
    val peakReportKhz: Double = 0.0,
    val emrCarrierKhzLabel: String = "531.25 / 562.50 / 593.75 kHz EMR",
    val carrierSnrDb: Float = 0f,
    val coilQFactor: Float = 42.5f,
    val pllDriftPpm: Float = 0f,
    val contactingEvents: Int = 0,
    val contactTouchDowns: Int = 0,
    val initialContactPressure4096: Int = 0,
    val peakContactPressure4096: Int = 0,
    val contactLatencyMs: Double = 0.0,
    val contactMajorPx: Float = 0f,
    val contactMinorPx: Float = 0f,
    val contactEccentricity: Float = 0f,
    val hoverEvents: Int = 0,
    val currentHoverDist: Float = 0f,
    val maxHoverDist: Float = 0f,
    val hoverStabilityPct: Float = 100f,
    val hoverJitterPx: Float = 0f,
    val writingStrokeCount: Int = 0,
    val writingPointCount: Int = 0,
    val writingSmoothnessPct: Float = 0f,
    val writingContinuityPct: Float = 0f,
    val writingAvgVelocityPxMs: Float = 0f,
    val writingPoints: List<NextLevelWritePoint> = emptyList(),
    val telemetryStream: List<NextLevelTelemetryPoint> = emptyList(),
    // Test 4: 0-4096 Force Staircase & Hysteresis
    val forceFeatherHit: Boolean = false,
    val forceLightHit: Boolean = false,
    val forceMediumHit: Boolean = false,
    val forceHeavyHit: Boolean = false,
    val hysteresisSamples: List<NextLevelHysteresisSample> = emptyList(),
    val adcInlLsb: Float = 0f,
    // Test 5: 360° Tilt & Azimuth Polar Quadrants
    val maxTiltDeg: Float = 0f,
    val tiltQuadrantsHit: Set<Int> = emptySet(),
    val parallaxCompensationPx: Float = 0f,
    // Test 6: 24-cell Edge & Dead-Zone Matrix
    val verifiedGridCells: Set<Int> = emptySet(),
    // Test 7: Barrel Button IRQ & Hover-Click Combo
    val buttonPressCount: Int = 0,
    val hoverButtonComboCount: Int = 0,
    val lastButtonIrqHex: String = "0x00",
    // Test 8: Palm Isolation & Finger vs Stylus Switch
    val stylusPacketCount: Int = 0,
    val fingerPacketCount: Int = 0,
    val palmIsolationPct: Float = 100f,
    val hexFreezeEnabled: Boolean = false,
    val rawHexFrames: List<String> = emptyList(),
    // Pass Flags (12 Tests)
    val contactingPassed: Boolean = false,
    val hoveringPassed: Boolean = false,
    val writingPassed: Boolean = false,
    val forceStaircasePassed: Boolean = false,
    val tiltAzimuthPassed: Boolean = false,
    val deadZoneGridPassed: Boolean = false,
    val buttonComboPassed: Boolean = false,
    val palmRejectionPassed: Boolean = false,
    val trajectorySmoothnessPassed: Boolean = false,
    val magnetInterferencePassed: Boolean = false,
    val screenProtectorPassed: Boolean = false,
    val edgeCornerParallaxPassed: Boolean = false,
    // Deep Telemetry Metrics (More complex than Wacom)
    val writingJerkPxMs3: Float = 0f,
    val magnetFluxDeltaUt: Float = 0f,
    val magnetInterferenceDetected: Boolean = false,
    val screenProtectorAttenuationPct: Float = 0f,
    val rfWaterfallHistory: List<Float> = emptyList(),
    val sensorFusionResidualDeg: Float = 0f
)

enum class CanvasHeatmapMode(val label: String, val unit: String) {
    OFF("Map Off", ""),
    PRESSURE_DISTRIBUTION("Force Map", "4096"),
    VELOCITY_FIELD("Vel Field", "px/ms"),
    TILT_GRADIENT("Tilt Field", "deg"),
    LATENCY_DWELL("Lag/Dwell", "ms"),
    EMR_COIL_FLUX("EMR Flux", "µT")
}

data class CanvasHeatmapCell(
    val index: Int,
    val col: Int,
    val row: Int,
    val sampleCount: Int,
    val meanPressure4096: Int,
    val minPressure4096: Int,
    val maxPressure4096: Int,
    val meanVelocityPxMs: Float,
    val maxVelocityPxMs: Float,
    val meanTiltDeg: Float,
    val lastAzimuthDeg: Float,
    val meanLatencyMs: Double,
    val meanEmrDeltaUt: Float,
    val isUniformBand: Boolean = false,
    val isHotOutlier: Boolean = false
)

data class CanvasHeatmapState(
    val activeMode: CanvasHeatmapMode = CanvasHeatmapMode.OFF,
    val cols: Int = 12,
    val rows: Int = 16,
    val activeCellsCount: Int = 0,
    val totalSamples: Int = 0,
    val meanPressure4096: Int = 0,
    val stdDevPressure4096: Float = 0f,
    val coefficientOfVariation: Float = 0f,
    val uniformityIndexPct: Float = 0f,
    val uniformCellsCount: Int = 0,
    val shannonEntropyBits: Float = 0f,
    val peakCellPressure4096: Int = 0,
    val minCellPressure4096: Int = 0,
    val meanVelocityPxMs: Float = 0f,
    val peakVelocityPxMs: Float = 0f,
    val meanTiltDeg: Float = 0f,
    val maxTiltDeg: Float = 0f,
    val meanLatencyMs: Double = 0.0,
    val maxLatencyMs: Double = 0.0,
    val peakEmrDeltaUt: Float = 0f,
    val cells: List<CanvasHeatmapCell> = emptyList()
)

enum class MicroTestDomain(val code: String, val label: String) {
    ALL("ALL", "All 100"),
    FORCE("D01", "D01 Force"),
    HOVER("D02", "D02 Hover"),
    TILT("D03", "D03 Tilt"),
    KINEMATICS("D04", "D04 Vel"),
    SPATIAL_GRID("D05", "D05 Grid"),
    TIMING_HZ("D06", "D06 Hz"),
    BUTTONS_HID("D07", "D07 Btn"),
    HEATMAP("D08", "D08 Heat"),
    EMR_IMU("D09", "D09 EMR"),
    INTEGRITY("D10", "D10 CRC")
}

data class MicroTestItem(
    val id: Int,
    val code: String,
    val registerHex: String,
    val domain: MicroTestDomain,
    val title: String,
    val conditionText: String,
    val currentValueText: String,
    val passed: Boolean = false
)

enum class Micro100SubView(val label: String) {
    LED_MATRIX("10×10 Matrix"),
    DOMAIN_GAUGES("Domain Health"),
    REGISTER_DIFF("Register Bank")
}

data class Micro100SuiteState(
    val activeDomain: MicroTestDomain = MicroTestDomain.ALL,
    val activeSubView: Micro100SubView = Micro100SubView.LED_MATRIX,
    val selectedTestId: Int = 1,
    val passedCount: Int = 0,
    val totalTests: Int = 100,
    val totalProbeEvents: Int = 0,
    val autoProbeRuns: Int = 0,
    val trajectorySmoothnessPct: Float = 100f,
    val magnetDeltaUt: Float = 0f,
    val hitProbeCells: Set<Int> = emptySet(),
    val tests: List<MicroTestItem> = emptyList()
)

enum class IPadPencilTool(val label: String) {
    PEN("Fine Pen"),
    MARKER("Chisel Marker"),
    ERASER("Pixel Eraser"),
    HIGHLIGHTER("Soft Brush")
}

data class IPadPredictedPoint(
    val actualX: Float,
    val actualY: Float,
    val predictedX: Float,
    val predictedY: Float,
    val errorPx: Float,
    val isHover: Boolean
)

data class IPadPencilProState(
    val hoverDistanceMm: Float = 0f,
    val maxHoverDistanceMm: Float = 0f,
    val hoverPreviewActive: Boolean = false,
    val hoverStabilityPct: Float = 100f,
    val hoverMagnifyScale: Float = 1.0f,
    val barrelRollDeg: Float = 0f,
    val totalBarrelRotationDeg: Float = 0f,
    val squeezeActive: Boolean = false,
    val squeezeCount: Int = 0,
    val paletteExpanded: Boolean = false,
    val doubleTapCount: Int = 0,
    val lastDoubleTapGapMs: Long = 0L,
    val activeTool: IPadPencilTool = IPadPencilTool.PEN,
    val hapticPulseCount: Int = 0,
    val lastHapticPattern: String = "IDLE",
    val lastHapticStrengthMs: Long = 0L,
    val predictedLeadMs: Double = 8.33,
    val meanPredictionErrorPx: Float = 0f,
    val lastPredictionErrorPx: Float = 0f,
    val strokeCount: Int = 0,
    val trajectoryPoints: List<IPadPredictedPoint> = emptyList()
)

enum class SynthWaveform(val label: String) {
    SINE_THEREMIN("Theremin Sine"),
    HARMONIC_BRASS("Harmonic Brass"),
    TILT_FM_BELL("Tilt FM Bell"),
    CYBER_SAW("Cyber Saw")
}

enum class SynthScale(val label: String) {
    PENTATONIC("Pentatonic"),
    CYBER_DORIAN("Cyber Dorian"),
    CHROMATIC("Chromatic"),
    CONTINUOUS("Fretless Glide")
}

data class SynthNoteDot(
    val normX: Float,
    val normY: Float,
    val frequencyHz: Float,
    val noteName: String,
    val pressure: Float,
    val isHover: Boolean
)

data class EmrSynthState(
    val waveform: SynthWaveform = SynthWaveform.SINE_THEREMIN,
    val scale: SynthScale = SynthScale.PENTATONIC,
    val audioEnabled: Boolean = true,
    val chordHoldActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isHoverVoice: Boolean = false,
    val currentFrequencyHz: Float = 440f,
    val currentNoteName: String = "A4",
    val lfoVibratoHz: Float = 0f,
    val fmHarmonicIndex: Float = 0f,
    val gainLevel: Float = 0f,
    val cursorNormX: Float = 0.5f,
    val cursorNormY: Float = 0.5f,
    val waveformPreview: List<Float> = List(72) { 0f },
    val recentNotes: List<SynthNoteDot> = emptyList(),
    val peakFrequencyHz: Float = 0f,
    val minFrequencyHz: Float = 0f,
    val totalSynthFrames: Int = 0,
    val statusLabel: String = "Hover or draw on the Sonic Pad to play S Pen EMR notes"
)

enum class FftChannelMode(val label: String) {
    PRESSURE_ADC("Pressure 4096"),
    DELTA_T_JITTER("Sampling Δt"),
    NIB_VELOCITY("Velocity"),
    EMF_COIL("EMR Flux")
}

data class PoincarePoint(
    val dtPrevMs: Float,
    val dtNextMs: Float,
    val isOutlier: Boolean
)

data class QuantumFftLabState(
    val channelMode: FftChannelMode = FftChannelMode.PRESSURE_ADC,
    val spectrumBins: List<Float> = List(16) { 0f },
    val dominantFreqHz: Float = 0f,
    val snrDb: Float = 0f,
    val thdPct: Float = 0f,
    val adcEnobBits: Float = 12.0f,
    val nyquistHeadroomPct: Float = 100f,
    val poincarePoints: List<PoincarePoint> = emptyList(),
    val poincareTightnessPct: Float = 100f,
    val sampleWindowCount: Int = 0,
    val rawSignalHistory: List<Float> = emptyList(),
    val statusBanner: String = "Draw or hover continuously on the Harmonic Pad to compute live 16-bin DFT, SNR & ENOB"
)

enum class PhysicsInkShader(val label: String) {
    VELOCITY_THERMAL("Velocity"),
    FORCE_NEWTONS("Force N"),
    CURVATURE_JERK("Curvature"),
    TILT_PRISM("Tilt Prism")
}

data class PhysicsStrokeSegment(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val pressure: Float,
    val heatT: Float,
    val tiltDeg: Float,
    val shader: PhysicsInkShader
)

data class PhysicsVectorLabState(
    val shader: PhysicsInkShader = PhysicsInkShader.VELOCITY_THERMAL,
    val showVectorOverlay: Boolean = true,
    val currentForceNewtons: Float = 0f,
    val currentImpulseNms: Float = 0f,
    val totalCumulativeImpulse: Float = 0f,
    val instantPowerMw: Float = 0f,
    val angularTorqueMnm: Float = 0f,
    val curvatureRadiusPx: Float = 0f,
    val peakVelocityPxMs: Float = 0f,
    val vecVx: Float = 0f,
    val vecVy: Float = 0f,
    val tiltDeg: Float = 0f,
    val azimuthDeg: Float = 0f,
    val cursorX: Float = 0f,
    val cursorY: Float = 0f,
    val hasActiveCursor: Boolean = false,
    val segments: List<PhysicsStrokeSegment> = emptyList(),
    val sampleCount: Int = 0
)

data class ParallaxOpticsLabState(
    val glassThicknessMm: Float = 0.8f,
    val currentTiltDeg: Float = 0f,
    val currentAzimuthDeg: Float = 0f,
    val currentHoverMm: Float = 0f,
    val parallaxOffsetXPx: Float = 0f,
    val parallaxOffsetYPx: Float = 0f,
    val totalParallaxPx: Float = 0f,
    val maxParallaxPx: Float = 0f,
    val sectors24Hit: Set<Int> = emptySet(),
    val opticsStabilityPct: Float = 100f,
    val sampleCount: Int = 0,
    val trailOffsets: List<Pair<Float, Float>> = emptyList()
)

data class HoverLabMetricsState(
    val currentHoverDist: Float = 0f,
    val maxHoverDist: Float = 0f,
    val hoverStabilityPct: Float = 100f,
    val approachVelocityPerSec: Float = 0f,
    val hoverBandsHit: Set<Int> = emptySet(),
    val hoverDwellCount: Int = 0,
    val drillStep: Int = 1,
    val drillCompletedRuns: Int = 0,
    val drillBestMs: Double = 0.0
)

data class AirGestureVectorState(
    val detectedGesture: String = "STANDBY",
    val vectorAngleDeg: Float = 0f,
    val vectorVelocityPxMs: Float = 0f,
    val trailPoints: List<Pair<Float, Float>> = emptyList(),
    val validatedDirs: Set<String> = emptySet(),
    val hidPingCount: Int = 0,
    val lastHidPingMs: Double = 0.0,
    val lastHidPingStatus: String = "READY"
)

enum class PressureCurvePreset(val label: String) {
    LINEAR("Linear 1:1"),
    SOFT_TOUCH("Soft Touch"),
    FIRM_PRO("Firm Pro"),
    CALLIGRAPHY_S("S-Curve"),
    CUSTOM("Custom")
}

data class CurveSandboxSegment(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val rawPressure: Float,
    val mappedPressure: Float,
    val tiltDeg: Float
)

data class PressureCurveLabState(
    val preset: PressureCurvePreset = PressureCurvePreset.LINEAR,
    val p1Y: Float = 0.25f,
    val p2Y: Float = 0.50f,
    val p3Y: Float = 0.75f,
    val deadZoneLow: Float = 0.02f,
    val saturationHigh: Float = 0.98f,
    val syncToPrecisionCanvas: Boolean = false,
    val lastRawPressure: Float = 0f,
    val lastMappedPressure: Float = 0f,
    val lastRaw4096: Int = 0,
    val lastMapped4096: Int = 0,
    val gammaApprox: Float = 1.0f,
    val sampleCount: Int = 0,
    val segments: List<CurveSandboxSegment> = emptyList()
)

data class NibSkipMarker(
    val normX: Float,
    val normY: Float,
    val kind: String
)

data class NibHysteresisPoint(
    val seq: Int,
    val pressure4096: Int,
    val isAscending: Boolean
)

data class NibHealthTrailPoint(
    val normX: Float,
    val normY: Float,
    val pressure: Float,
    val isNewStroke: Boolean,
    val isAnomaly: Boolean
)

data class NibHealthAnalyzerState(
    val sampleCount: Int = 0,
    val strokeCount: Int = 0,
    val initialActivation4096: Int = 0,
    val estimatedIafGrams: Float = 0f,
    val microSkipCount: Int = 0,
    val chatterBounceCount: Int = 0,
    val hysteresisGap4096: Int = 0,
    val hysteresisLagPct: Float = 0f,
    val wobbleRmsPx: Float = 0f,
    val frictionStickSlipPct: Float = 0f,
    val healthScorePct: Int = 100,
    val wearGrade: String = "MINT",
    val statusVerdict: String = "Draw slow straight & tapered lines to analyze nib wear & micro-skips",
    val hysteresisLoop: List<NibHysteresisPoint> = emptyList(),
    val skipMarkers: List<NibSkipMarker> = emptyList(),
    val trail: List<NibHealthTrailPoint> = emptyList()
)

data class MagnetMapCell(
    val index: Int,
    val col: Int,
    val row: Int,
    val sampleCount: Int = 0,
    val maxDeltaUt: Float = 0f,
    val avgDeltaUt: Float = 0f,
    val maxDriftPx: Float = 0f,
    val hoverDropouts: Int = 0,
    val isDistorted: Boolean = false
)

data class MagnetAnomalyDot(
    val normX: Float,
    val normY: Float,
    val deltaUt: Float,
    val driftPx: Float
)

data class MagnetInterferenceMapState(
    val cols: Int = 6,
    val rows: Int = 8,
    val baselineUt: Float = 0f,
    val currentMagUt: Float = 0f,
    val currentDeltaUt: Float = 0f,
    val peakDeltaUt: Float = 0f,
    val sensorAvailable: Boolean = false,
    val sensorName: String = "Unavailable",
    val riskLevel: String = "CLEAR",
    val cellsScanned: Int = 0,
    val distortedCellsCount: Int = 0,
    val totalSamples: Int = 0,
    val peakCoordinateDriftPx: Float = 0f,
    val hoverDropoutsDetected: Int = 0,
    val cells: List<MagnetMapCell> = List(48) { idx ->
        MagnetMapCell(index = idx, col = idx % 6, row = idx / 6)
    },
    val anomalyDots: List<MagnetAnomalyDot> = emptyList(),
    val statusBanner: String = "Zero Earth baseline, then sweep pen across the 6×8 grid to map magnetic case warp"
)

data class Pen3DAttitudeState(
    val tiltDeg: Float = 18f,
    val azimuthDeg: Float = 45f,
    val hoverMm: Float = 6.0f,
    val pressureNorm: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val maxTiltObservedDeg: Float = 0f,
    val sectorsVisited: Set<Int> = emptySet(),
    val sampleCount: Int = 0,
    val autoOrbitEnabled: Boolean = true,
    val statusBanner: String = "Tilt & rotate your S Pen to inspect live 3D nib geometry"
)

data class PollingJitterArenaState(
    val currentHz: Double = 0.0,
    val avgHz: Double = 0.0,
    val peakHz: Double = 0.0,
    val minDtMs: Double = 0.0,
    val maxDtMs: Double = 0.0,
    val jitterStdDevMs: Double = 0.0,
    val outlierCount: Int = 0,
    val packetCount: Int = 0,
    val recentDtBarsMs: List<Float> = List(28) { 8.3f },
    val statusBanner: String = "Swirl S Pen fast across the arena to measure live polling Hz & frame jitter"
)

enum class WacomFilterMode(val label: String, val lagMs: Float, val attenuationDb: Float) {
    RAW("Raw", 0.0f, 0.0f),
    KALMAN("Kalman", 1.2f, -18.5f),
    FIR_LP("FIR-LP", 2.4f, -26.0f),
    SAVGOL("SavGol", 1.6f, -22.2f)
}

enum class StudioBrushStyle(val label: String) {
    GLOW_NEON("Glow Neon"),
    CHISEL_NIB("Calligraphy"),
    FORCE_SPECTRUM("Force Heat"),
    VECTOR_NODES("Vector Nodes")
}

data class LiveStudioStrokeSegment(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val pressure: Float,
    val tiltDeg: Float,
    val azimuthDeg: Float,
    val velocityPxMs: Float,
    val brushStyle: StudioBrushStyle,
    val paletteIndex: Int
)

data class LiveStudioState(
    val brushStyle: StudioBrushStyle = StudioBrushStyle.GLOW_NEON,
    val paletteIndex: Int = 0,
    val mirrorSymmetry: Boolean = false,
    val sampleCount: Int = 0,
    val strokeCount: Int = 0,
    val peakVelocityPxMs: Float = 0f,
    val segments: List<LiveStudioStrokeSegment> = emptyList(),
    val statusBanner: String = "Draw with Glow, Calligraphy, Force Heat, or Vector Nodes brushes"
)
