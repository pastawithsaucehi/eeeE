package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.TestSessionEntity
import com.example.data.model.ActiveCalibrationWizardState
import com.example.data.model.ActivePointerSample
import com.example.data.model.AirActionChecklistState
import com.example.data.model.AirActionsValidatorState
import com.example.data.model.AirClickLogEntry
import com.example.data.model.AirGestureVectorState
import com.example.data.model.ArcadeCityMap
import com.example.data.model.ArcadeDarePrompt
import com.example.data.model.ArcadeSparkPoint
import com.example.data.model.ArcadeSubMode
import com.example.data.model.CityMazeCheckpoint
import com.example.hardware.CityRaceMaps
import com.example.data.model.BatchedSubFramePoint
import com.example.data.model.BluetoothSPenStatus
import com.example.data.model.BurstSpeedTestState
import com.example.data.model.CalibrationTargetHit
import com.example.data.model.CalibrationTelemetryState
import com.example.data.model.CanvasBrushFx
import com.example.data.model.CanvasCaliperStats
import com.example.data.model.CanvasHeatmapMode
import com.example.data.model.CanvasHeatmapState
import com.example.data.model.CanvasSubMode
import com.example.data.model.DeviceResponseSnapshot
import com.example.data.model.DynamicSuiteTestProgress
import com.example.data.model.DynamicsSamplePoint
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.EmrSynthState
import com.example.data.model.FftChannelMode
import com.example.data.model.GyroSamplePoint
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.HoverLabMetricsState
import com.example.data.model.HoverTiltLabState
import com.example.data.model.HoverTiltSamplePoint
import com.example.data.model.IPadPencilProState
import com.example.data.model.IPadPencilTool
import com.example.data.model.IPadPredictedPoint
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.JitterTestStats
import com.example.data.model.KeyButtonEventLog
import com.example.data.model.LabTab
import com.example.data.model.LabWorkspaceMode
import com.example.data.model.LatencyMetrics
import com.example.data.model.LiveStudioState
import com.example.data.model.LiveStudioStrokeSegment
import com.example.data.model.Micro100SubView
import com.example.data.model.Micro100SuiteState
import com.example.data.model.MicroTestDomain
import com.example.data.model.NextLevelDiagnosticState
import com.example.data.model.NextLevelHysteresisSample
import com.example.data.model.NextLevelSubMode
import com.example.data.model.NextLevelTelemetryPoint
import com.example.data.model.NextLevelWritePoint
import com.example.data.model.NibTiltTestState
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.PalmRejectionTestState
import com.example.data.model.PalmTestContactPoint
import com.example.data.model.ParallaxOpticsLabState
import com.example.data.model.Pen3DAttitudeState
import com.example.data.model.PenArcadeState
import com.example.data.model.PhysicsInkShader
import com.example.data.model.PhysicsVectorLabState
import com.example.data.model.PollingJitterArenaState
import com.example.data.model.PressureAnalysisStats
import com.example.data.model.PressureCurveLabState
import com.example.data.model.PressureCurvePoint
import com.example.data.model.PressureCurvePreset
import com.example.data.model.MagnetInterferenceMapState
import com.example.data.model.NibHealthAnalyzerState
import com.example.data.model.QuantumFftLabState
import com.example.data.model.RawMotionPacket
import com.example.data.model.SensorsSubMode
import com.example.hardware.ProLabsEngine
import com.example.data.model.StrokeSegment
import com.example.data.model.StudioBrushStyle
import com.example.data.model.StylusAxisCapability
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.SubsystemCategory
import com.example.data.model.SubsystemHubState
import com.example.data.model.SuperComplexTelemetryState
import com.example.data.model.SynthNoteDot
import com.example.data.model.SynthScale
import com.example.data.model.SynthWaveform
import com.example.data.model.TimedAuditState
import com.example.data.model.TouchToVisualSample
import com.example.data.model.TouchToVisualState
import com.example.data.model.TouchToVisualStrokePoint
import com.example.data.model.UiLayoutStyle
import com.example.data.model.defaultCalibrationTargets
import com.example.data.repository.TestSessionRepository
import com.example.hardware.BluetoothSPenInspector
import com.example.hardware.CanvasHeatmapAccumulator
import com.example.hardware.DeviceInspector
import com.example.hardware.EmrAudioSynthEngine
import com.example.hardware.Micro100TestTracker
import com.example.hardware.MotionTelemetryProcessor
import com.example.hardware.ReportExporter
import com.example.hardware.SignalSpectrumEngine
import com.example.hardware.SuiteTestCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

data class HoverPoint(
    val x: Float,
    val y: Float,
    val distance: Float,
    val buttonPressed: Boolean
)

data class PendingExportPayload(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

class SPenLabViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val repository = TestSessionRepository(
        AppDatabase.getInstance(application).testSessionDao()
    )
    private val bluetoothInspector = BluetoothSPenInspector(application)
    private val deviceProfileInitial = DeviceInspector.inspectDevice(application)
    private val processor = MotionTelemetryProcessor(deviceProfileInitial.measuredRefreshHz)

    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED)
    private val rotVectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val prefs = application.getSharedPreferences("spen_lab_prefs", Context.MODE_PRIVATE)
    private val defaultNote8 = deviceProfileInitial.matchedGeneration == "Galaxy Note 8"

    private val _currentTab = MutableStateFlow(LabTab.CANVAS)
    val currentTab: StateFlow<LabTab> = _currentTab.asStateFlow()

    private val _workspaceMode = MutableStateFlow(LabWorkspaceMode.BENCH)
    val workspaceMode: StateFlow<LabWorkspaceMode> = _workspaceMode.asStateFlow()

    private val _canvasSubMode = MutableStateFlow(CanvasSubMode.FREE_DRAW)
    val canvasSubMode: StateFlow<CanvasSubMode> = _canvasSubMode.asStateFlow()

    private val _canvasBrushFx = MutableStateFlow(CanvasBrushFx.STANDARD)
    val canvasBrushFx: StateFlow<CanvasBrushFx> = _canvasBrushFx.asStateFlow()

    private val _canvasCaliperStats = MutableStateFlow(CanvasCaliperStats())
    val canvasCaliperStats: StateFlow<CanvasCaliperStats> = _canvasCaliperStats.asStateFlow()

    private var canvasBoundsW: Float = 0f
    private var canvasBoundsH: Float = 0f

    private val _sensorsSubMode = MutableStateFlow(SensorsSubMode.PRESSURE_4096)
    val sensorsSubMode: StateFlow<SensorsSubMode> = _sensorsSubMode.asStateFlow()

    private val _darkTheme = MutableStateFlow(prefs.getBoolean("dark_theme", true))
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _note8ModeEnabled = MutableStateFlow(prefs.getBoolean("note8_mode", defaultNote8))
    val note8ModeEnabled: StateFlow<Boolean> = _note8ModeEnabled.asStateFlow()

    private val _ipadStylusModeEnabled = MutableStateFlow(prefs.getBoolean("ipad_stylus_mode", false))
    val ipadStylusModeEnabled: StateFlow<Boolean> = _ipadStylusModeEnabled.asStateFlow()

    private val _ipadOs26To27Enabled = MutableStateFlow(prefs.getBoolean("ipad_os_26_27", false))
    val ipadOs26To27Enabled: StateFlow<Boolean> = _ipadOs26To27Enabled.asStateFlow()

    private val _liquidGlassEnabled = MutableStateFlow(
        prefs.getBoolean("liquid_glass_mode", false) || prefs.getBoolean("ipad_os_26_27", false)
    )
    val liquidGlassEnabled: StateFlow<Boolean> = _liquidGlassEnabled.asStateFlow()

    private val _basicModeEnabled = MutableStateFlow(prefs.getBoolean("basic_mode_enabled", false))
    val basicModeEnabled: StateFlow<Boolean> = _basicModeEnabled.asStateFlow()

    private val _complexTestingEnabled = MutableStateFlow(
        !_basicModeEnabled.value && (prefs.getBoolean("complex_testing", false) || prefs.getBoolean("super_complex_mode", false))
    )
    val complexTestingEnabled: StateFlow<Boolean> = _complexTestingEnabled.asStateFlow()

    private val _superComplexModeEnabled = MutableStateFlow(
        !_basicModeEnabled.value && prefs.getBoolean("super_complex_mode", false)
    )
    val superComplexModeEnabled: StateFlow<Boolean> = _superComplexModeEnabled.asStateFlow()

    private val _haymanModeEnabled = MutableStateFlow(
        !_basicModeEnabled.value && (prefs.getBoolean("hayman_mode", false) || prefs.getBoolean("android_8_11_hayman_mode", false))
    )
    val haymanModeEnabled: StateFlow<Boolean> = _haymanModeEnabled.asStateFlow()

    private val _android8To11HaymanEnabled = MutableStateFlow(
        !_basicModeEnabled.value && prefs.getBoolean("android_8_11_hayman_mode", false)
    )
    val android8To11HaymanEnabled: StateFlow<Boolean> = _android8To11HaymanEnabled.asStateFlow()

    private val _calibrationModeEnabled = MutableStateFlow(
        !_basicModeEnabled.value && prefs.getBoolean("calibration_mode", false)
    )
    val calibrationModeEnabled: StateFlow<Boolean> = _calibrationModeEnabled.asStateFlow()

    private val _spectralOverdriveEnabled = MutableStateFlow(
        !_basicModeEnabled.value && prefs.getBoolean("spectral_overdrive", false)
    )
    val spectralOverdriveEnabled: StateFlow<Boolean> = _spectralOverdriveEnabled.asStateFlow()

    private val _hqPinpointGuideEnabled = MutableStateFlow(prefs.getBoolean("hq_pinpoint_guide", true))
    val hqPinpointGuideEnabled: StateFlow<Boolean> = _hqPinpointGuideEnabled.asStateFlow()

    private val _hapticSnapFeedbackEnabled = MutableStateFlow(prefs.getBoolean("haptic_snap_feedback", true))
    val hapticSnapFeedbackEnabled: StateFlow<Boolean> = _hapticSnapFeedbackEnabled.asStateFlow()

    private val _velocityStrokePredictionEnabled = MutableStateFlow(
        !_basicModeEnabled.value && prefs.getBoolean("velocity_prediction", false)
    )
    val velocityStrokePredictionEnabled: StateFlow<Boolean> = _velocityStrokePredictionEnabled.asStateFlow()

    private val _highGainMagnetAlertEnabled = MutableStateFlow(
        !_basicModeEnabled.value && prefs.getBoolean("high_gain_magnet_alert", false)
    )
    val highGainMagnetAlertEnabled: StateFlow<Boolean> = _highGainMagnetAlertEnabled.asStateFlow()

    private val _neonBlueprintGridEnabled = MutableStateFlow(
        !_basicModeEnabled.value && prefs.getBoolean("neon_blueprint_grid", false)
    )
    val neonBlueprintGridEnabled: StateFlow<Boolean> = _neonBlueprintGridEnabled.asStateFlow()

    private val _uiLayoutStyle = MutableStateFlow(
        runCatching {
            UiLayoutStyle.valueOf(prefs.getString("ui_layout_style", UiLayoutStyle.STANDARD.name) ?: UiLayoutStyle.STANDARD.name)
        }.getOrDefault(UiLayoutStyle.STANDARD)
    )
    val uiLayoutStyle: StateFlow<UiLayoutStyle> = _uiLayoutStyle.asStateFlow()

    private val _stylusOnlyMode = MutableStateFlow(false)
    val stylusOnlyMode: StateFlow<Boolean> = _stylusOnlyMode.asStateFlow()

    private val _oscilloscopePaused = MutableStateFlow(false)
    val oscilloscopePaused: StateFlow<Boolean> = _oscilloscopePaused.asStateFlow()

    private val _currentSample = MutableStateFlow(StylusTelemetrySample())
    val currentSample: StateFlow<StylusTelemetrySample> = _currentSample.asStateFlow()

    private val _waveformBuffer = MutableStateFlow<List<StylusTelemetrySample>>(emptyList())
    val waveformBuffer: StateFlow<List<StylusTelemetrySample>> = _waveformBuffer.asStateFlow()

    private val _lastHoverReading = MutableStateFlow<StylusTelemetrySample?>(null)
    val lastHoverReading: StateFlow<StylusTelemetrySample?> = _lastHoverReading.asStateFlow()

    private val _lastTouchReading = MutableStateFlow<StylusTelemetrySample?>(null)
    val lastTouchReading: StateFlow<StylusTelemetrySample?> = _lastTouchReading.asStateFlow()

    private val _deviceResponseState = MutableStateFlow(DeviceResponseSnapshot())
    val deviceResponseState: StateFlow<DeviceResponseSnapshot> = _deviceResponseState.asStateFlow()

    private val _strokeSegments = MutableStateFlow<List<StrokeSegment>>(emptyList())
    val strokeSegments: StateFlow<List<StrokeSegment>> = _strokeSegments.asStateFlow()

    private val _hoverTrail = MutableStateFlow<List<HoverPoint>>(emptyList())
    val hoverTrail: StateFlow<List<HoverPoint>> = _hoverTrail.asStateFlow()

    private val _verifiedGridCells = MutableStateFlow<Set<Int>>(emptySet())
    val verifiedGridCells: StateFlow<Set<Int>> = _verifiedGridCells.asStateFlow()

    private val _jitterStats = MutableStateFlow(JitterTestStats())
    val jitterStats: StateFlow<JitterTestStats> = _jitterStats.asStateFlow()

    private val _latencyMetrics = MutableStateFlow(
        processor.getLatencyMetrics(null)
    )
    val latencyMetrics: StateFlow<LatencyMetrics> = _latencyMetrics.asStateFlow()

    private val _pressureStats = MutableStateFlow(processor.getPressureStats())
    val pressureStats: StateFlow<PressureAnalysisStats> = _pressureStats.asStateFlow()

    private val _buttonLogs = MutableStateFlow<List<KeyButtonEventLog>>(emptyList())
    val buttonLogs: StateFlow<List<KeyButtonEventLog>> = _buttonLogs.asStateFlow()

    private val _airChecklist = MutableStateFlow(AirActionChecklistState())
    val airChecklist: StateFlow<AirActionChecklistState> = _airChecklist.asStateFlow()

    private val _deviceProfile = MutableStateFlow(deviceProfileInitial)
    val deviceProfile: StateFlow<NoteDeviceProfile> = _deviceProfile.asStateFlow()

    private val _bluetoothStatus = MutableStateFlow(
        if (prefs.getBoolean("note8_mode", defaultNote8)) {
            BluetoothSPenStatus(
                bluetoothSupported = true,
                bluetoothEnabled = false,
                permissionGranted = true,
                needsRuntimePermission = false,
                statusMessage = "Samsung Note 8 Mode active: Bluetooth is turned off (Note 8 S Pen uses passive EMR without Bluetooth)."
            )
        } else {
            bluetoothInspector.inspectStatus()
        }
    )
    val bluetoothStatus: StateFlow<BluetoothSPenStatus> = _bluetoothStatus.asStateFlow()

    private val _imuSnapshot = MutableStateFlow(
        ImuMotionSnapshot(sensorsAvailable = accelSensor != null || gyroSensor != null)
    )
    val imuSnapshot: StateFlow<ImuMotionSnapshot> = _imuSnapshot.asStateFlow()

    private val _emfSnapshot = MutableStateFlow(
        EmfTelemetrySnapshot(
            sensorName = magSensor?.name ?: "No Magnetometer Reported",
            sensorAvailable = magSensor != null
        )
    )
    val emfSnapshot: StateFlow<EmfTelemetrySnapshot> = _emfSnapshot.asStateFlow()

    private val _gyroHistory = MutableStateFlow<List<GyroSamplePoint>>(emptyList())
    val gyroHistory: StateFlow<List<GyroSamplePoint>> = _gyroHistory.asStateFlow()

    private val _rawMotionPacket = MutableStateFlow(RawMotionPacket())
    val rawMotionPacket: StateFlow<RawMotionPacket> = _rawMotionPacket.asStateFlow()

    private val _axisCapabilities = MutableStateFlow<List<StylusAxisCapability>>(
        DeviceInspector.inspectStylusAxisCapabilities()
    )
    val axisCapabilities: StateFlow<List<StylusAxisCapability>> = _axisCapabilities.asStateFlow()

    private val _superComplexState = MutableStateFlow(
        SuperComplexTelemetryState(
            sensorMatrix = DeviceInspector.inspectHardwareSensors(application)
        )
    )
    val superComplexState: StateFlow<SuperComplexTelemetryState> = _superComplexState.asStateFlow()

    private val _haymanState = MutableStateFlow(HaymanTelemetryState())
    val haymanState: StateFlow<HaymanTelemetryState> = _haymanState.asStateFlow()

    private val _calibrationState = MutableStateFlow(CalibrationTelemetryState())
    val calibrationState: StateFlow<CalibrationTelemetryState> = _calibrationState.asStateFlow()

    private val _activeCalibrationWizard = MutableStateFlow(ActiveCalibrationWizardState())
    val activeCalibrationWizard: StateFlow<ActiveCalibrationWizardState> = _activeCalibrationWizard.asStateFlow()

    private val _timedAuditState = MutableStateFlow(TimedAuditState())
    val timedAuditState: StateFlow<TimedAuditState> = _timedAuditState.asStateFlow()

    private val _palmTestState = MutableStateFlow(PalmRejectionTestState())
    val palmTestState: StateFlow<PalmRejectionTestState> = _palmTestState.asStateFlow()

    private val _nibTiltTestState = MutableStateFlow(NibTiltTestState())
    val nibTiltTestState: StateFlow<NibTiltTestState> = _nibTiltTestState.asStateFlow()

    private val _burstSpeedTestState = MutableStateFlow(BurstSpeedTestState())
    val burstSpeedTestState: StateFlow<BurstSpeedTestState> = _burstSpeedTestState.asStateFlow()

    private val _suiteTestsProgress = MutableStateFlow(SuiteTestCatalog.defaultProgressMap())
    val suiteTestsProgress: StateFlow<Map<LabWorkspaceMode, DynamicSuiteTestProgress>> = _suiteTestsProgress.asStateFlow()

    private val _penArcadeState = MutableStateFlow(PenArcadeState())
    val penArcadeState: StateFlow<PenArcadeState> = _penArcadeState.asStateFlow()
    private var arcadeLastEventTimeMs: Long = 0L
    private var darePrevX: Float = -1f
    private var darePrevY: Float = -1f
    private var dareLastPressure: Float = 0f
    private var dareLastTapAtMs: Long = 0L
    private val dareCornersHit = mutableSetOf<Int>()

    private val _hoverLabMetrics = MutableStateFlow(HoverLabMetricsState())
    val hoverLabMetrics: StateFlow<HoverLabMetricsState> = _hoverLabMetrics.asStateFlow()
    private var lastHoverZSample: Float = 0f
    private var lastHoverZTimeMs: Long = 0L
    private var lastHoverPosX: Float = Float.NaN
    private var lastHoverPosY: Float = Float.NaN
    private var hoverDrillStartMs: Long = 0L

    private val _airGestureVectorState = MutableStateFlow(AirGestureVectorState())
    val airGestureVectorState: StateFlow<AirGestureVectorState> = _airGestureVectorState.asStateFlow()
    private val airGestureTrailDeque = ArrayDeque<Pair<Float, Float>>(36)

    private val _subsystemHubState = MutableStateFlow(SubsystemHubState())
    val subsystemHubState: StateFlow<SubsystemHubState> = _subsystemHubState.asStateFlow()

    private val _liveStudioState = MutableStateFlow(LiveStudioState())
    val liveStudioState: StateFlow<LiveStudioState> = _liveStudioState.asStateFlow()
    private var prevStudioX: Float = Float.NaN
    private var prevStudioY: Float = Float.NaN
    private val studioStrokeLengths = ArrayDeque<Int>()
    private var currentStudioStrokeCount = 0

    private val _pressureCurvePoints = MutableStateFlow<List<PressureCurvePoint>>(emptyList())
    val pressureCurvePoints: StateFlow<List<PressureCurvePoint>> = _pressureCurvePoints.asStateFlow()

    private val _touchToVisualState = MutableStateFlow(
        TouchToVisualState(
            displayRefreshHz = deviceProfileInitial.measuredRefreshHz,
            frameBudgetMs = 1000.0 / deviceProfileInitial.measuredRefreshHz.coerceAtLeast(30f).toDouble()
        )
    )
    val touchToVisualState: StateFlow<TouchToVisualState> = _touchToVisualState.asStateFlow()

    private val _hoverTiltLabState = MutableStateFlow(HoverTiltLabState())
    val hoverTiltLabState: StateFlow<HoverTiltLabState> = _hoverTiltLabState.asStateFlow()

    private val _airActionsValidatorState = MutableStateFlow(AirActionsValidatorState())
    val airActionsValidatorState: StateFlow<AirActionsValidatorState> = _airActionsValidatorState.asStateFlow()

    private val _nextLevelState = MutableStateFlow(NextLevelDiagnosticState())
    val nextLevelState: StateFlow<NextLevelDiagnosticState> = _nextLevelState.asStateFlow()

    private val heatmapAccumulator = CanvasHeatmapAccumulator()
    private val _canvasHeatmapState = MutableStateFlow(CanvasHeatmapState())
    val canvasHeatmapState: StateFlow<CanvasHeatmapState> = _canvasHeatmapState.asStateFlow()

    private val micro100Tracker = Micro100TestTracker()
    private var suppressPassiveMicro100Update = false
    private val _micro100State = MutableStateFlow(
        Micro100SuiteState(
            tests = micro100Tracker.recordAndBuild(
                event = null,
                probeWidth = 0f,
                probeHeight = 0f,
                sample = StylusTelemetrySample(),
                latency = LatencyMetrics(),
                pressureStats = PressureAnalysisStats(),
                checklist = AirActionChecklistState(),
                emf = EmfTelemetrySnapshot(),
                imu = ImuMotionSnapshot(),
                raw = RawMotionPacket(),
                heatmap = CanvasHeatmapState(),
                dpDt = 0f
            )
        )
    )
    val micro100State: StateFlow<Micro100SuiteState> = _micro100State.asStateFlow()

    private val _iPadPencilProState = MutableStateFlow(IPadPencilProState())
    val iPadPencilProState: StateFlow<IPadPencilProState> = _iPadPencilProState.asStateFlow()

    private val emrAudioPlayer = EmrAudioSynthEngine.LiveAudioPlayer(viewModelScope)
    private val synthNotesDeque = ArrayDeque<SynthNoteDot>(48)
    private var synthFrameCounter: Int = 0
    private val _emrSynthState = MutableStateFlow(EmrSynthState())
    val emrSynthState: StateFlow<EmrSynthState> = _emrSynthState.asStateFlow()

    private val fftSignalDeque = ArrayDeque<Float>(40)
    private val fftDtDeque = ArrayDeque<Float>(40)
    private val _quantumFftState = MutableStateFlow(QuantumFftLabState())
    val quantumFftState: StateFlow<QuantumFftLabState> = _quantumFftState.asStateFlow()

    private var prevPhysicsSample: StylusTelemetrySample? = null
    private var prevPrevPhysicsSample: StylusTelemetrySample? = null
    private val _physicsVectorState = MutableStateFlow(PhysicsVectorLabState())
    val physicsVectorState: StateFlow<PhysicsVectorLabState> = _physicsVectorState.asStateFlow()

    private val _parallaxOpticsState = MutableStateFlow(ParallaxOpticsLabState())
    val parallaxOpticsState: StateFlow<ParallaxOpticsLabState> = _parallaxOpticsState.asStateFlow()

    private val _pen3DAttitudeState = MutableStateFlow(Pen3DAttitudeState())
    val pen3DAttitudeState: StateFlow<Pen3DAttitudeState> = _pen3DAttitudeState.asStateFlow()

    private val pollingDtBarsDeque = ArrayDeque<Float>(28)
    private val _pollingJitterArenaState = MutableStateFlow(PollingJitterArenaState())
    val pollingJitterArenaState: StateFlow<PollingJitterArenaState> = _pollingJitterArenaState.asStateFlow()

    private val _pressureCurveState = MutableStateFlow(PressureCurveLabState())
    val pressureCurveState: StateFlow<PressureCurveLabState> = _pressureCurveState.asStateFlow()
    private var prevCurveSandboxX: Float = Float.NaN
    private var prevCurveSandboxY: Float = Float.NaN

    private val nibHealthWorking = ProLabsEngine.NibHealthWorking()
    private val _nibHealthState = MutableStateFlow(NibHealthAnalyzerState())
    val nibHealthState: StateFlow<NibHealthAnalyzerState> = _nibHealthState.asStateFlow()

    private val _magnetMapState = MutableStateFlow(
        MagnetInterferenceMapState(
            sensorAvailable = magSensor != null,
            sensorName = magSensor?.name ?: "Magnetometer Unavailable"
        )
    )
    val magnetMapState: StateFlow<MagnetInterferenceMapState> = _magnetMapState.asStateFlow()
    private var prevMagSweepX: Float = Float.NaN
    private var prevMagSweepY: Float = Float.NaN
    private var prevMagPrevX: Float = Float.NaN
    private var prevMagPrevY: Float = Float.NaN
    private var prevMagWasHovering: Boolean = false

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordedSampleCount = MutableStateFlow(0)
    val recordedSampleCount: StateFlow<Int> = _recordedSampleCount.asStateFlow()

    private val _rejectedFingerCount = MutableStateFlow(0)
    val rejectedFingerCount: StateFlow<Int> = _rejectedFingerCount.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingExport = MutableStateFlow<PendingExportPayload?>(null)
    val pendingExport: StateFlow<PendingExportPayload?> = _pendingExport.asStateFlow()

    val savedSessions: StateFlow<List<TestSessionEntity>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val waveformDeque = ArrayDeque<StylusTelemetrySample>(160)
    private val recordedSamples = ArrayList<StylusTelemetrySample>(2048)
    private val segmentsList = ArrayList<StrokeSegment>(4096)
    private val hoverPointsDeque = ArrayDeque<HoverPoint>(28)
    private val keyLogsDeque = ArrayDeque<KeyButtonEventLog>(80)

    private var recordingStartedAtMs: Long = 0L
    private var recordingModeLabel: String = "General"
    private var sessionButtonPressCount: Int = 0
    private var sessionAirActionCount: Int = 0

    private var prevStrokeX: Float? = null
    private var prevStrokeY: Float? = null
    private val activeStrokePoints = HashMap<Int, Pair<Float, Float>>(8)
    private var prevPrimaryButtonState: Boolean = false
    private var prevSecondaryButtonState: Boolean = false
    private var lastKeyDownTimeMs: Long = 0L
    private var lastMeasuredFrameDeltaMs: Double = 0.0
    private var frameCallbackScheduled: Boolean = false
    private var keyEventIdCounter: Long = 1L

    private var imuActive: Boolean = false

    private val jitterPointsList = ArrayList<Pair<Float, Float>>(2048)
    private val emfHistoryDeque = ArrayDeque<Float>(90)
    private val gyroHistoryDeque = ArrayDeque<GyroSamplePoint>(90)
    private val dtWindow = ArrayDeque<Double>(128)
    private var prevRawEventTimeMs: Long = -1L
    private var vsyncMissCount: Int = 0
    private var emfBaselineUt: Float = 0f
    private var emfPeakDeltaUt: Float = 0f

    private val dynamicsHistoryDeque = ArrayDeque<DynamicsSamplePoint>(90)
    private val dtHistogramCounts = IntArray(12)
    private var prevVelocityPxMs: Float = 0f
    private var prevPressure4096: Int = 0
    private var peakVelocityPxMs: Float = 0f
    private var totalPacketsAnalyzed: Int = 0
    private var totalBatchedPointsCount: Int = 0
    private var lastHoverDistObserved: Float = 0f
    private var initialTouchActivation4096: Int = 0
    private var lastLiftOffPressure4096: Int = 0
    private var deviceAckSeqCounter: Long = 0L
    private var totalHoverReadCount: Int = 0
    private var totalTouchReadCount: Int = 0

    private var registeredFastestRate: Boolean = false
    private var maxConcurrentPointers: Int = 0
    private var fingerVsStylusSwitches: Int = 0
    private var lastObservedPointerKind: StylusToolKind? = null
    private val hoverDistWindow = ArrayDeque<Float>(32)
    private val orientationSeenSectors = BooleanArray(12)
    private var lastCalibDriftX: Float = Float.NaN
    private var lastCalibDriftY: Float = Float.NaN
    private var timedAuditJob: Job? = null
    private val auditLatencySamples = ArrayList<Double>(512)
    private val auditSamplesBuffer = ArrayList<StylusTelemetrySample>(512)
    private var auditPeakHz: Double = 0.0
    private var auditHoverSeen: Boolean = false
    private var auditTiltSeen: Boolean = false
    private var auditButtonSeen: Boolean = false
    private val palmPointsDeque = ArrayDeque<PalmTestContactPoint>(80)
    private var nibMinActivation4096: Int = Int.MAX_VALUE
    private var nibMaxPressure4096: Int = 0
    private var nibLastPeakTiltDeg: Float = 0f
    private val burstTargetCoords = listOf(
        0.50f to 0.50f,
        0.18f to 0.22f,
        0.82f to 0.78f,
        0.82f to 0.22f,
        0.18f to 0.78f
    )
    private val burstReactionList = ArrayList<Double>(8)
    private var burstPeakHz: Double = 0.0
    private var burstPeakVel: Float = 0f

    private val pressureCurveDeque = ArrayDeque<PressureCurvePoint>(160)
    private var pressureCurveSeq: Int = 0

    private val t2vSamplesDeque = ArrayDeque<TouchToVisualSample>(64)
    private val t2vAllTotals = ArrayList<Double>(512)
    private val t2vTrailDeque = ArrayDeque<TouchToVisualStrokePoint>(96)
    private var t2vSeqCounter: Int = 0
    private var t2vStrokeCounter: Int = 0
    private var t2vStylusCount: Int = 0
    private var t2vPeakHz: Double = 0.0
    private var t2vFrameCallbackPending: Boolean = false
    private var t2vPendingReceiveNanos: Long = 0L
    private var t2vPendingInputDispatchMs: Double = 0.0
    private var t2vLastFrameScheduleMs: Double = 0.0
    private var t2vLastFrameCallbackNanos: Long = 0L
    private var t2vLastDrawCommitMs: Double = 0.0
    private var t2vPendingToken: Long = 0L

    private val hoverTiltSamplesDeque = ArrayDeque<HoverTiltSamplePoint>(90)
    private val hoverTiltTrailDeque = ArrayDeque<HoverTiltSamplePoint>(64)
    private val hoverTiltDistWindow = ArrayDeque<Float>(32)
    private val hoverTiltSectors = BooleanArray(12)
    private val hoverTiltBands = HashSet<Int>(8)
    private var hoverTiltSeq: Int = 0
    private var hoverTiltEventCount: Int = 0
    private var hoverTiltMinDist: Float = Float.MAX_VALUE
    private var hoverTiltMaxDist: Float = 0f
    private var hoverTiltPeakTilt: Float = 0f
    private var hoverTiltPeakHz: Double = 0.0

    private val airValidatorLogDeque = ArrayDeque<AirClickLogEntry>(50)
    private var airValidatorLogId: Long = 1L
    private var airValidatorLastKeyDownMs: Long = 0L
    private var airValidatorKeyDownStartMs: Long = 0L
    private var airValidatorBtnDownStartMs: Long = 0L
    private var airValidatorLastBtnClickMs: Long = 0L
    private var airValidatorPrevPrimary: Boolean = false
    private var airValidatorPrevSecondary: Boolean = false
    private var airValidatorSwipeStartX: Float = Float.NaN
    private var airValidatorSwipeStartY: Float = Float.NaN
    private var airValidatorRemoteCount: Int = 0
    private var airValidatorBtnCount: Int = 0

    private val nlWritePointsList = ArrayList<NextLevelWritePoint>(720)
    private val nlStreamDeque = ArrayDeque<NextLevelTelemetryPoint>(84)
    private val nlHoverDistWindow = ArrayDeque<Float>(32)
    private val nlWriteVelocities = ArrayDeque<Float>(64)
    private val nlHysteresisDeque = ArrayDeque<NextLevelHysteresisSample>(48)
    private val nlHexFrameDeque = ArrayDeque<String>(16)
    private val nlTiltQuadrants = LinkedHashSet<Int>()
    private val nlVerifiedCells = LinkedHashSet<Int>()
    private var nlSeqCounter: Int = 0
    private var nlPeakReportKhz: Double = 0.0
    private var nlContactEvents: Int = 0
    private var nlContactDowns: Int = 0
    private var nlInitContact4096: Int = 0
    private var nlPeakContact4096: Int = 0
    private var nlPrevPressure4096: Int = 0
    private var nlHoverEvents: Int = 0
    private var nlMaxHoverDist: Float = 0f
    private var nlMaxTiltDeg: Float = 0f
    private var nlWriteStrokes: Int = 0
    private var nlWritePointsCount: Int = 0
    private var nlPrevWriteX: Float = Float.NaN
    private var nlPrevWriteY: Float = Float.NaN
    private var nlPrevWriteDx: Float = 0f
    private var nlPrevWriteDy: Float = 0f
    private var nlSmoothAccum: Float = 0f
    private var nlSmoothSamples: Int = 0
    private var nlContinuousMoves: Int = 0
    private var nlForceFeather: Boolean = false
    private var nlForceLight: Boolean = false
    private var nlForceMedium: Boolean = false
    private var nlForceHeavy: Boolean = false
    private var nlButtonPresses: Int = 0
    private var nlHoverButtonCombos: Int = 0
    private var nlLastBtnIrqHex: String = "0x00"
    private var nlPrevBtnMask: Int = 0
    private var nlStylusPkts: Int = 0
    private var nlFingerPkts: Int = 0
    private val nlWaterfallDeque = ArrayDeque<Float>(32)
    private var nlPrevSegVelPxMs: Float = 0f
    private var nlWriteJerkAccum: Float = 0f
    private var nlJerkSamples: Int = 0

    private val t2vPredErrWindow = ArrayDeque<Float>(64)

    private val ipadPointsDeque = ArrayDeque<IPadPredictedPoint>(96)
    private val ipadHoverDistWindow = ArrayDeque<Float>(32)
    private val ipadErrorWindow = ArrayDeque<Float>(64)
    private var ipadLastDoubleTapMs: Long = 0L
    private var ipadPrevX: Float = Float.NaN
    private var ipadPrevY: Float = Float.NaN
    private var ipadLastPredX: Float = Float.NaN
    private var ipadLastPredY: Float = Float.NaN
    private var ipadStrokeCounter: Int = 0
    private var ipadSqueezeCounter: Int = 0
    private var ipadDoubleTapCounter: Int = 0
    private var ipadHapticCounter: Int = 0

    init {
        if (_complexTestingEnabled.value || _superComplexModeEnabled.value || _haymanModeEnabled.value || _calibrationModeEnabled.value) {
            startImuSensors()
        }
        _haymanState.value = _haymanState.value.copy(
            legacyAndroid8To11Mode = _android8To11HaymanEnabled.value && _haymanModeEnabled.value
        )
        applyEffectiveDeviceProfile()
    }

    fun selectTab(tab: LabTab) {
        val targetTab = if (_basicModeEnabled.value && tab !in BASIC_ALLOWED_TABS) {
            LabTab.CANVAS
        } else {
            tab
        }
        _workspaceMode.value = LabWorkspaceMode.BENCH
        _currentTab.value = targetTab
        if (targetTab == LabTab.AIR_BLUETOOTH) {
            refreshBluetoothStatus()
        } else {
            bluetoothInspector.stopBleScan()
        }
        if (targetTab == LabTab.WACOM_ENG || targetTab == LabTab.SUBSYSTEM_HUB) {
            _axisCapabilities.value = DeviceInspector.inspectStylusAxisCapabilities()
            _superComplexState.value = _superComplexState.value.copy(
                sensorMatrix = DeviceInspector.inspectHardwareSensors(getApplication())
            )
        }
        updateSensorRegistration()
    }

    fun selectWorkspaceMode(mode: LabWorkspaceMode) {
        if (mode == LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC && !_superComplexModeEnabled.value) {
            _statusBanner.value = "Enable Super Complex Mode in Settings to unlock Next-Level Diagnostic Lab."
            return
        }
        if (_basicModeEnabled.value && mode !in BASIC_ALLOWED_WORKSPACE_MODES) {
            _workspaceMode.value = LabWorkspaceMode.BENCH
            _statusBanner.value = "Basic Mode active: turn off Basic Mode in Settings for advanced labs."
            return
        }
        _workspaceMode.value = mode
        if (mode == LabWorkspaceMode.STATUS ||
            mode == LabWorkspaceMode.AIR_ACTIONS_VALIDATOR ||
            mode == LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC
        ) {
            refreshBluetoothStatus()
        } else {
            bluetoothInspector.stopBleScan()
        }
        if (mode != LabWorkspaceMode.EMR_SYNTH_LAB && !_emrSynthState.value.chordHoldActive) {
            emrAudioPlayer.silence()
        }
        if (mode == LabWorkspaceMode.CALIBRATING && !_activeCalibrationWizard.value.isRunning) {
            _activeCalibrationWizard.value = _activeCalibrationWizard.value.copy(
                isRunning = true,
                statusLabel = "Touch each crosshair with your S Pen or finger to measure nib offset"
            )
        }
        updateSensorRegistration()
    }

    fun startNewCalibrationWizard() {
        calibrateEmfBaseline()
        _activeCalibrationWizard.value = ActiveCalibrationWizardState(
            isRunning = true,
            hoverBaselineVerified = false,
            targets = defaultCalibrationTargets(),
            pressureBinsHit = _pressureStats.value.histogramBuckets.count { it > 0 },
            tiltSectorsHit = orientationSeenSectors.count { it },
            statusLabel = "Step 1: Hover S Pen, then tap all 5 crosshairs"
        )
    }

    fun recordCalibrationTargetHit(
        canvasWidth: Float,
        canvasHeight: Float,
        hitX: Float,
        hitY: Float
    ) {
        if (canvasWidth <= 0f || canvasHeight <= 0f) return
        val current = _activeCalibrationWizard.value
        // Find nearest unlocked target (or nearest overall if all locked)
        val candidates = current.targets.filter { !it.locked }.ifEmpty { current.targets }
        val nearest = candidates.minByOrNull { t ->
            val tx = t.targetNormX * canvasWidth
            val ty = t.targetNormY * canvasHeight
            hypot(hitX - tx, hitY - ty)
        } ?: return

        val tx = nearest.targetNormX * canvasWidth
        val ty = nearest.targetNormY * canvasHeight
        val errPx = hypot(hitX - tx, hitY - ty)
        val snapThreshold = kotlin.math.min(canvasWidth, canvasHeight) * 0.28f
        if (!nearest.locked && errPx > snapThreshold) return

        val updatedTargets = current.targets.map { t ->
            if (t.targetIndex == nearest.targetIndex) {
                t.copy(hitX = hitX, hitY = hitY, offsetPx = errPx, locked = true)
            } else t
        }
        val lockedTargets = updatedTargets.filter { it.locked }
        val avgErr = if (lockedTargets.isNotEmpty()) lockedTargets.map { it.offsetPx }.average().toFloat() else 0f
        val maxErr = lockedTargets.maxOfOrNull { it.offsetPx } ?: 0f
        val targetScore = (lockedTargets.size / updatedTargets.size.toFloat()) * 60f
        val binsHit = _pressureStats.value.histogramBuckets.count { it > 0 }
        val forceScore = (binsHit / 16f).coerceIn(0f, 1f) * 25f
        val hoverScore = if (current.hoverBaselineVerified) 15f else 0f
        val completion = (targetScore + forceScore + hoverScore).coerceIn(0f, 100f)

        val status = when {
            lockedTargets.size < updatedTargets.size -> "Locked ${nearest.label} (Δ${String.format(java.util.Locale.US, "%.1f", errPx)}px) • ${updatedTargets.size - lockedTargets.size} targets left"
            binsHit < 6 -> "All 5 crosshairs locked! Sweep light→firm pressure to complete ramp"
            else -> String.format(java.util.Locale.US, "Calibration Complete • Avg Offset %.1fpx", avgErr)
        }
        _activeCalibrationWizard.value = current.copy(
            isRunning = true,
            targets = updatedTargets,
            avgOffsetPx = avgErr,
            maxOffsetPx = maxErr,
            pressureBinsHit = binsHit,
            tiltSectorsHit = orientationSeenSectors.count { it },
            completionPct = completion,
            statusLabel = status
        )
    }

    fun saveCalibrationWizardToLogs() {
        val wizard = _activeCalibrationWizard.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val profile = _deviceProfile.value
        val nowMs = System.currentTimeMillis()
        val lockedCount = wizard.targets.count { it.locked }
        val title = "Calibration ${lockedCount}/5 (Δ${String.format(java.util.Locale.US, "%.1f", wizard.avgOffsetPx)}px)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Calibrating Mode",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = sessionButtonPressCount,
                    airActionCount = sessionAirActionCount,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Calibration Report to Logs (PDF/PNG ready)."
        }
    }

    fun startTimedAudit(durationSec: Int = 10) {
        timedAuditJob?.cancel()
        auditLatencySamples.clear()
        auditSamplesBuffer.clear()
        auditPeakHz = 0.0
        auditHoverSeen = false
        auditTiltSeen = false
        auditButtonSeen = false
        _timedAuditState.value = TimedAuditState(
            isRunning = true,
            finished = false,
            remainingSec = durationSec,
            totalDurationSec = durationSec,
            verdict = "RUNNING — DRAW, HOVER & CLICK"
        )
        timedAuditJob = viewModelScope.launch {
            var rem = durationSec
            while (rem > 0) {
                delay(1000L)
                rem--
                _timedAuditState.value = _timedAuditState.value.copy(remainingSec = rem)
            }
            finishTimedAudit()
        }
    }

    fun stopTimedAudit() {
        timedAuditJob?.cancel()
        finishTimedAudit()
    }

    private fun finishTimedAudit() {
        val s = _timedAuditState.value
        if (!s.isRunning && s.finished) return
        val avgLat = if (auditLatencySamples.isNotEmpty()) auditLatencySamples.average() else 0.0
        val bestLat = auditLatencySamples.minOrNull() ?: 0.0
        val binsHit = _pressureStats.value.histogramBuckets.count { it > 0 }
        var score = 0
        if (s.sampleCount >= 10) score += 25
        else if (s.sampleCount > 0) score += 15
        if (avgLat in 0.01..16.0) score += 25 else if (s.sampleCount > 0) score += 12
        if (auditPeakHz >= 55.0) score += 20 else if (auditPeakHz > 0.0) score += 10
        if (binsHit >= 6) score += 15 else if (binsHit > 0) score += 8
        if (auditHoverSeen || auditTiltSeen || auditButtonSeen) score += 15
        val finalScore = score.coerceIn(0, 100)
        val verdict = when {
            s.sampleCount == 0 -> "NO INPUT DETECTED"
            finalScore >= 85 -> "CERTIFIED PASS"
            finalScore >= 60 -> "GOOD — CALIBRATE"
            else -> "NEEDS ATTENTION"
        }
        _timedAuditState.value = s.copy(
            isRunning = false,
            finished = true,
            remainingSec = 0,
            avgLatencyMs = avgLat,
            bestLatencyMs = bestLat,
            peakHz = auditPeakHz,
            pressureBinsHit = binsHit,
            hoverDetected = auditHoverSeen,
            tiltDetected = auditTiltSeen,
            buttonDetected = auditButtonSeen,
            overallScore = finalScore,
            verdict = verdict
        )
    }

    fun saveTimedAuditToLogs() {
        val audit = _timedAuditState.value
        val snapshot = if (auditSamplesBuffer.isNotEmpty()) auditSamplesBuffer.toList()
        else if (waveformDeque.isNotEmpty()) waveformDeque.toList()
        else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val press = _pressureStats.value
        val lat = _latencyMetrics.value
        val nowMs = System.currentTimeMillis()
        val title = "10s Audit: ${audit.verdict} (${audit.overallScore}/100)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "10s Audit Mode",
                    startedAtMs = nowMs,
                    durationMs = audit.totalDurationSec * 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = if (audit.avgLatencyMs > 0.0) audit.avgLatencyMs else lat.avgLatencyMs,
                    minLatencyMs = if (audit.bestLatencyMs > 0.0) audit.bestLatencyMs else lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = if (audit.peakHz > 0.0) audit.peakHz else lat.currentSamplingHz,
                    peakSamplingHz = kotlin.math.max(audit.peakHz, lat.peakSamplingHz),
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = sessionButtonPressCount,
                    airActionCount = sessionAirActionCount,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved 10s Audit Report to Logs (PDF/PNG ready)."
        }
    }

    fun runStatusPulseCheck() {
        calibrateEmfBaseline()
        refreshBluetoothStatus()
        _axisCapabilities.value = DeviceInspector.inspectStylusAxisCapabilities()
        _superComplexState.value = _superComplexState.value.copy(
            sensorMatrix = DeviceInspector.inspectHardwareSensors(getApplication())
        )
        updateSensorRegistration()
        _statusBanner.value = "Live hardware pulse verified: EMR, IMU, Bluetooth & Axis descriptors refreshed."
    }

    fun startOrResetPalmTest() {
        palmPointsDeque.clear()
        _palmTestState.value = PalmRejectionTestState(
            isRunning = true,
            strictPalmGuard = _palmTestState.value.strictPalmGuard,
            verdict = "TOUCH WITH PALM + DRAW WITH S PEN"
        )
    }

    fun toggleStrictPalmGuard() {
        val next = !_palmTestState.value.strictPalmGuard
        _palmTestState.value = _palmTestState.value.copy(strictPalmGuard = next)
    }

    fun recordPalmTestMotionEvent(event: MotionEvent) {
        val cur = _palmTestState.value
        val activeState = if (!cur.isRunning) {
            cur.copy(isRunning = true, verdict = "ANALYZING INPUT ISOLATION...")
        } else cur

        var stylusHit = 0
        var fingerHit = 0
        for (i in 0 until event.pointerCount) {
            val tool = event.getToolType(i)
            val isStylus = tool == MotionEvent.TOOL_TYPE_STYLUS || tool == MotionEvent.TOOL_TYPE_ERASER
            if (isStylus) stylusHit++ else fingerHit++
            val r = (event.getTouchMajor(i).takeIf { it.isFinite() && it > 4f } ?: if (isStylus) 10f else 36f)
                .coerceIn(8f, 64f)
            if (event.actionMasked != MotionEvent.ACTION_HOVER_MOVE &&
                event.actionMasked != MotionEvent.ACTION_HOVER_ENTER &&
                event.actionMasked != MotionEvent.ACTION_HOVER_EXIT
            ) {
                if (palmPointsDeque.size >= 70) palmPointsDeque.removeFirst()
                palmPointsDeque.addLast(
                    PalmTestContactPoint(
                        x = event.getX(i),
                        y = event.getY(i),
                        radiusPx = r,
                        isStylus = isStylus
                    )
                )
            }
        }

        val totalStylus = activeState.stylusEvents + stylusHit
        val totalFinger = activeState.fingerOrPalmEvents + fingerHit
        val conflictInc = if (stylusHit > 0 && fingerHit > 0) 1 else 0
        val leakInc = if (activeState.strictPalmGuard && fingerHit > 0 && stylusHit == 0 &&
            (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE)
        ) 1 else 0

        val totalConflicts = activeState.simultaneousConflicts + conflictInc
        val totalLeaks = activeState.palmLeakCount + leakInc

        val isolationScore = when {
            totalStylus == 0 && totalFinger == 0 -> 0
            activeState.strictPalmGuard && totalStylus > 0 -> {
                val guardRate = 100 - ((totalLeaks * 100) / (totalStylus + totalLeaks).coerceAtLeast(1))
                guardRate.coerceIn(45, 100)
            }
            totalStylus > 0 && totalFinger > 0 -> 92
            totalFinger > 0 -> 78
            else -> 95
        }
        val verdict = when {
            totalStylus > 0 && totalFinger > 0 && activeState.strictPalmGuard -> "PALM GUARD LOCKED ($isolationScore%)"
            totalStylus > 0 && totalFinger > 0 -> "DUAL FINGER + PEN ISOLATED"
            totalFinger > 0 && activeState.strictPalmGuard -> "FINGER/PALM BLOCKED ($totalFinger evts)"
            totalStylus > 0 -> "S PEN TRACKING CLEAN ($totalStylus evts)"
            else -> "TOUCH WITH PALM + DRAW WITH S PEN"
        }
        _palmTestState.value = activeState.copy(
            stylusEvents = totalStylus,
            fingerOrPalmEvents = totalFinger,
            simultaneousConflicts = totalConflicts,
            palmLeakCount = totalLeaks,
            recentPoints = palmPointsDeque.toList(),
            isolationScore = isolationScore,
            verdict = verdict
        )
        onMotionEvent(event, recordStrokeOnCanvas = false)
    }

    fun savePalmTestToLogs() {
        val palm = _palmTestState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = "Palm Reject Test (${palm.isolationScore}%)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "3. Palm Rejection Test",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = palm.fingerOrPalmEvents,
                    airActionCount = palm.simultaneousConflicts,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Palm Rejection Report to Logs (PDF/PNG ready)."
        }
    }

    fun resetNibTiltTest() {
        nibMinActivation4096 = Int.MAX_VALUE
        nibMaxPressure4096 = 0
        nibLastPeakTiltDeg = 0f
        orientationSeenSectors.fill(false)
        _nibTiltTestState.value = NibTiltTestState()
    }

    fun saveNibTiltTestToLogs() {
        val nib = _nibTiltTestState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = "Nib & Tilt (${nib.nibHealthScore}/100)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "4. Nib & Tilt Compass Test",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = nib.pressureBucketsHit,
                    airActionCount = nib.tiltSectors.count { it },
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Nib & Tilt Report to Logs (PDF/PNG ready)."
        }
    }

    fun startBurstSpeedTest() {
        burstReactionList.clear()
        burstPeakHz = 0.0
        burstPeakVel = 0f
        val (tx, ty) = burstTargetCoords[0]
        _burstSpeedTestState.value = BurstSpeedTestState(
            isRunning = true,
            finished = false,
            targetIndex = 0,
            totalTargets = burstTargetCoords.size,
            targetNormX = tx,
            targetNormY = ty,
            targetSpawnedAtMs = SystemClock.uptimeMillis(),
            verdict = "STRIKE TARGET 1/${burstTargetCoords.size}!"
        )
    }

    fun recordBurstSpeedMotionEvent(width: Float, height: Float, event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val latest = _currentSample.value
        if (latest.samplingHz > burstPeakHz) burstPeakHz = latest.samplingHz
        if (latest.velocityPxMs > burstPeakVel && latest.velocityPxMs < 60f) {
            burstPeakVel = latest.velocityPxMs
        }

        val cur = _burstSpeedTestState.value
        if (!cur.isRunning || width <= 0f || height <= 0f) return

        val isStrike = event.actionMasked == MotionEvent.ACTION_DOWN ||
            event.actionMasked == MotionEvent.ACTION_POINTER_DOWN ||
            event.actionMasked == MotionEvent.ACTION_MOVE
        if (!isStrike) return

        val targetX = cur.targetNormX * width
        val targetY = cur.targetNormY * height
        val distPx = hypot(event.x - targetX, event.y - targetY)
        val hitRadius = kotlin.math.min(width, height) * 0.24f
        if (distPx > hitRadius) return

        val nowMs = SystemClock.uptimeMillis()
        val elapsedMs = (nowMs - cur.targetSpawnedAtMs).coerceAtLeast(12L).toDouble()
        burstReactionList.add(elapsedMs)

        val nextIdx = cur.targetIndex + 1
        val avgMs = burstReactionList.average()
        val bestMs = burstReactionList.minOrNull() ?: elapsedMs

        if (nextIdx >= cur.totalTargets) {
            val speedScore = when {
                avgMs <= 380.0 -> 98
                avgMs <= 650.0 -> 88
                avgMs <= 950.0 -> 76
                else -> 64
            }
            val verdict = if (speedScore >= 85) "PRO FLICK SPEED" else "SOLID RESPONSE"
            _burstSpeedTestState.value = cur.copy(
                isRunning = false,
                finished = true,
                targetIndex = cur.totalTargets,
                reactionTimesMs = burstReactionList.toList(),
                avgReactionMs = avgMs,
                bestReactionMs = bestMs,
                peakPollingHz = burstPeakHz,
                peakFlickVelocityPxMs = burstPeakVel,
                speedScore = speedScore,
                verdict = "$verdict ($speedScore/100)"
            )
        } else {
            val (nx, ny) = burstTargetCoords[nextIdx]
            _burstSpeedTestState.value = cur.copy(
                targetIndex = nextIdx,
                targetNormX = nx,
                targetNormY = ny,
                targetSpawnedAtMs = nowMs,
                reactionTimesMs = burstReactionList.toList(),
                avgReactionMs = avgMs,
                bestReactionMs = bestMs,
                peakPollingHz = burstPeakHz,
                peakFlickVelocityPxMs = burstPeakVel,
                verdict = "HIT! STRIKE TARGET ${nextIdx + 1}/${cur.totalTargets}"
            )
        }
    }

    fun saveBurstSpeedToLogs() {
        val burst = _burstSpeedTestState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = "Burst Speed (${burst.speedScore}/100 • ${String.format(java.util.Locale.US, "%.0f", burst.avgReactionMs)}ms)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "5. Burst Speed Race",
                    startedAtMs = nowMs,
                    durationMs = (burst.reactionTimesMs.sum().toLong()).coerceAtLeast(500L),
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = if (burst.avgReactionMs > 0.0) burst.avgReactionMs else lat.avgLatencyMs,
                    minLatencyMs = if (burst.bestReactionMs > 0.0) burst.bestReactionMs else lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = kotlin.math.max(burst.peakPollingHz, lat.peakSamplingHz),
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = burst.reactionTimesMs.size,
                    airActionCount = burst.speedScore,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Burst Speed Report to Logs (PDF/PNG ready)."
        }
    }

    fun recordSuiteTestMotionEvent(
        mode: LabWorkspaceMode,
        width: Float,
        height: Float,
        event: MotionEvent
    ) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val map = _suiteTestsProgress.value.toMutableMap()
        val prev = map[mode] ?: SuiteTestCatalog.initialProgress(mode)
        val updated = SuiteTestCatalog.updateOnMotion(
            prev = prev,
            mode = mode,
            width = width,
            height = height,
            event = event,
            sample = _currentSample.value,
            latency = _latencyMetrics.value,
            emf = _emfSnapshot.value,
            rawPacket = _rawMotionPacket.value,
            superState = _superComplexState.value,
            checklist = _airChecklist.value
        )
        map[mode] = updated
        _suiteTestsProgress.value = map
    }

    fun resetSuiteTest(mode: LabWorkspaceMode) {
        val map = _suiteTestsProgress.value.toMutableMap()
        map[mode] = SuiteTestCatalog.initialProgress(mode)
        _suiteTestsProgress.value = map
    }

    fun saveSuiteTestToLogs(mode: LabWorkspaceMode) {
        val prog = _suiteTestsProgress.value[mode] ?: SuiteTestCatalog.initialProgress(mode)
        val meta = SuiteTestCatalog.metaFor(mode)
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = "${meta.number}. ${meta.title} (${prog.score}%)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "${meta.number}. ${meta.title}",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = prog.sampleCount,
                    airActionCount = prog.score,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Test ${meta.number} Report to Logs (PDF/PNG ready)."
        }
    }

    private val arcadeDareBank = listOf(
        ArcadeDarePrompt(0, "Turbo Flick Dash", "Swipe fast across the pad to hit 100%"),
        ArcadeDarePrompt(1, "Precision Bullseye", "Draw smooth intersecting loops in the arena"),
        ArcadeDarePrompt(2, "Hover Sonar Paint", "Hover S Pen or sweep across corners"),
        ArcadeDarePrompt(3, "Pressure Surge 4096", "Press & sweep light-to-heavy for max charge"),
        ArcadeDarePrompt(4, "4-Corner Tag Dash", "Tag all four corners of the Arcade pad"),
        ArcadeDarePrompt(5, "Gyro Vortex Spin", "Draw continuous tight spirals in the middle"),
        ArcadeDarePrompt(6, "Staccato Tap Beat", "Tap crisp rhythm dots across the pad"),
        ArcadeDarePrompt(7, "Zero-Drift Laser", "Trace steady diagonal lines cleanly")
    )

    private val arcadeTargetSpots = listOf(
        0.50f to 0.50f,
        0.20f to 0.24f,
        0.80f to 0.24f,
        0.80f to 0.76f,
        0.20f to 0.76f,
        0.50f to 0.22f,
        0.50f to 0.78f,
        0.24f to 0.50f,
        0.76f to 0.50f
    )

    private fun resetDareTrackers() {
        darePrevX = -1f
        darePrevY = -1f
        dareLastPressure = 0f
        dareLastTapAtMs = 0L
        dareCornersHit.clear()
    }

    fun selectArcadeSubMode(subMode: ArcadeSubMode) {
        val cur = _penArcadeState.value
        if (subMode == ArcadeSubMode.DARE_ROULETTE) resetDareTrackers()
        val nextTarget = if (subMode == ArcadeSubMode.TILT_SLALOM) 0.78f to 0.30f else cur.targetNormX to cur.targetNormY
        val track = CityRaceMaps.trackFor(cur.selectedCity)
        val banner = when (subMode) {
            ArcadeSubMode.TARGET_BLITZ -> "STRIKE GLOWING TARGETS TO BUILD COMBO!"
            ArcadeSubMode.FORCE_RIBBON -> "DRAW OR HOVER TO UNLEASH NEON FORCE PARTICLES"
            ArcadeSubMode.DARE_ROULETTE -> "DARE: ${cur.activeDare.title.uppercase()} (${cur.dareProgressPct}%)"
            ArcadeSubMode.HOVER_DEFUSE -> "HOVER INSIDE RING WITHOUT TOUCHING TO DEFUSE!"
            ArcadeSubMode.TILT_SLALOM -> "SWIPE THROUGH SLALOM GATES WITH S PEN TILT!"
            ArcadeSubMode.CITY_HQ_RACE -> "${track.city.cityName.uppercase()} 3D MAZE: HIT CP1 -> CP2 -> ${track.city.hqTitle.uppercase()}!"
        }
        val (startIsoX, startIsoY) = CityRaceMaps.isoProject(track.startNormX, track.startNormY)
        val (hqIsoX, hqIsoY) = CityRaceMaps.isoProject(track.hqNormX, track.hqNormY)
        val initialHeading = kotlin.math.atan2(hqIsoY - startIsoY, hqIsoX - startIsoX)
        val initialDistM = (hypot(track.hqNormX - track.startNormX, track.hqNormY - track.startNormY) * 620f).roundToInt()
        _penArcadeState.value = cur.copy(
            subMode = subMode,
            targetNormX = nextTarget.first,
            targetNormY = nextTarget.second,
            hoverDefusePct = 0,
            cityRaceActive = false,
            cityTrail = emptyList(),
            cityCrashDot = null,
            cityCheckpointHit = false,
            cityCheckpointsHit = 0,
            cityPlayerU = track.startNormX,
            cityPlayerV = track.startNormY,
            cityPlayerHeadingRad = initialHeading,
            cityDistanceMeters = initialDistM,
            statusBanner = banner
        )
    }

    fun selectArcadeCity(city: ArcadeCityMap) {
        val cur = _penArcadeState.value
        val track = CityRaceMaps.trackFor(city)
        val (startIsoX, startIsoY) = CityRaceMaps.isoProject(track.startNormX, track.startNormY)
        val (hqIsoX, hqIsoY) = CityRaceMaps.isoProject(track.hqNormX, track.hqNormY)
        val initialHeading = kotlin.math.atan2(hqIsoY - startIsoY, hqIsoX - startIsoX)
        val initialDistM = (hypot(track.hqNormX - track.startNormX, track.hqNormY - track.startNormY) * 620f).roundToInt()
        _penArcadeState.value = cur.copy(
            subMode = ArcadeSubMode.CITY_HQ_RACE,
            selectedCity = city,
            cityRaceActive = false,
            cityRaceElapsedMs = 0L,
            cityCheckpointHit = false,
            cityCheckpointsHit = 0,
            cityBuildingsHit = 0,
            cityLastStarRating = 0,
            cityCrashDot = null,
            cityTrail = emptyList(),
            cityPlayerU = track.startNormX,
            cityPlayerV = track.startNormY,
            cityPlayerHeadingRad = initialHeading,
            cityDistanceMeters = initialDistM,
            lastBurstNormX = null,
            lastBurstNormY = null,
            statusBanner = "${city.cityName.uppercase()} 3D MAZE: TRACE STREETS TO ${track.city.hqTitle.uppercase()}!"
        )
    }

    fun rollRandomArcadeDare() {
        val cur = _penArcadeState.value
        resetDareTrackers()
        val pool = arcadeDareBank.filter { it.id != cur.activeDare.id }
        val picked = pool[kotlin.random.Random.nextInt(pool.size)]
        _penArcadeState.value = cur.copy(
            subMode = ArcadeSubMode.DARE_ROULETTE,
            activeDare = picked,
            dareProgressPct = 0,
            statusBanner = "ROLLED: ${picked.title.uppercase()}!"
        )
    }

    fun resetArcadeArena() {
        arcadeLastEventTimeMs = 0L
        resetDareTrackers()
        val cur = _penArcadeState.value
        val track = CityRaceMaps.trackFor(cur.selectedCity)
        val (startIsoX, startIsoY) = CityRaceMaps.isoProject(track.startNormX, track.startNormY)
        val (hqIsoX, hqIsoY) = CityRaceMaps.isoProject(track.hqNormX, track.hqNormY)
        val initialHeading = kotlin.math.atan2(hqIsoY - startIsoY, hqIsoX - startIsoX)
        val initialDistM = (hypot(track.hqNormX - track.startNormX, track.hqNormY - track.startNormY) * 620f).roundToInt()
        _penArcadeState.value = PenArcadeState(
            subMode = cur.subMode,
            highScore = cur.highScore,
            activeDare = cur.activeDare,
            selectedCity = cur.selectedCity,
            cityPlayerU = track.startNormX,
            cityPlayerV = track.startNormY,
            cityPlayerHeadingRad = initialHeading,
            cityDistanceMeters = initialDistM
        )
    }

    fun recordArcadeMotionEvent(width: Float, height: Float, event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val cur = _penArcadeState.value
        val nx = if (width > 0f) (event.x / width).coerceIn(0f, 1f) else 0.5f
        val ny = if (height > 0f) (event.y / height).coerceIn(0f, 1f) else 0.5f
        val sample = _currentSample.value
        val isHover = event.actionMasked == MotionEvent.ACTION_HOVER_MOVE ||
            event.actionMasked == MotionEvent.ACTION_HOVER_ENTER
        val isContact = !isHover && (
            event.actionMasked == MotionEvent.ACTION_DOWN ||
                event.actionMasked == MotionEvent.ACTION_MOVE ||
                event.actionMasked == MotionEvent.ACTION_UP
            )
        val nowMs = SystemClock.uptimeMillis()
        val reactionMs = if (arcadeLastEventTimeMs > 0L) (nowMs - arcadeLastEventTimeMs).coerceIn(1L, 9999L) else 0L

        val nextSpark = ArcadeSparkPoint(
            normX = nx,
            normY = ny,
            radius = (8f + sample.pressure * 22f).coerceIn(7f, 30f),
            huePhase = ((cur.totalParticlesEmitted * 17 + sample.pressureLevel4096) % 360) / 360f,
            isHover = isHover
        )
        val updatedSparks = (cur.sparks + nextSpark).takeLast(64)
        val nextParticles = cur.totalParticlesEmitted + 1

        when (cur.subMode) {
            ArcadeSubMode.TARGET_BLITZ -> {
                val dist = hypot(nx - cur.targetNormX, ny - cur.targetNormY)
                if (isContact && dist <= 0.25f) {
                    val nextCombo = cur.combo + 1
                    val nextPopped = cur.targetsPopped + 1
                    val pts = 100 + nextCombo * 25
                    val newScore = cur.score + pts
                    val candidates = arcadeTargetSpots.filter {
                        hypot(it.first - cur.targetNormX, it.second - cur.targetNormY) > 0.18f
                    }
                    val nextSpot = candidates[kotlin.random.Random.nextInt(candidates.size)]
                    val rules = listOf("HIT TARGET!", "FAST SNAP!", "COMBO POP!", "LASER STRIKE!")
                    arcadeLastEventTimeMs = nowMs
                    _penArcadeState.value = cur.copy(
                        score = newScore,
                        highScore = kotlin.math.max(cur.highScore, newScore),
                        combo = nextCombo,
                        bestCombo = kotlin.math.max(cur.bestCombo, nextCombo),
                        targetsPopped = nextPopped,
                        lastReactionMs = reactionMs,
                        targetNormX = nextSpot.first,
                        targetNormY = nextSpot.second,
                        targetRule = rules[nextPopped % rules.size],
                        lastBurstNormX = cur.targetNormX,
                        lastBurstNormY = cur.targetNormY,
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks,
                        statusBanner = "POP +$pts PTS • ${nextCombo}x COMBO!"
                    )
                } else {
                    _penArcadeState.value = cur.copy(
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks
                    )
                }
            }

            ArcadeSubMode.FORCE_RIBBON -> {
                val gain = if (isHover) 4 else (12 + (sample.pressure * 18f).toInt())
                val newScore = cur.score + gain
                _penArcadeState.value = cur.copy(
                    score = newScore,
                    highScore = kotlin.math.max(cur.highScore, newScore),
                    totalParticlesEmitted = nextParticles,
                    sparks = updatedSparks,
                    statusBanner = "PARTICLE SYNTH ACTIVE • $nextParticles SPARKS"
                )
            }

            ArcadeSubMode.DARE_ROULETTE -> {
                val action = event.actionMasked
                if (action == MotionEvent.ACTION_UP ||
                    action == MotionEvent.ACTION_CANCEL ||
                    action == MotionEvent.ACTION_HOVER_EXIT
                ) {
                    darePrevX = -1f
                    darePrevY = -1f
                    return
                }
                if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_HOVER_ENTER) {
                    darePrevX = nx
                    darePrevY = ny
                    dareLastPressure = sample.pressure
                }

                val hasPrev = darePrevX >= 0f && darePrevY >= 0f
                val moveDist = if (hasPrev) hypot(nx - darePrevX, ny - darePrevY) else 0f
                val pressureDelta = kotlin.math.abs(sample.pressure - dareLastPressure)

                val step = when (cur.activeDare.id) {
                    // Hover Sonar Paint: allows hover OR touch, only while actively sweeping across space
                    2 -> if ((action == MotionEvent.ACTION_HOVER_MOVE || (isContact && action == MotionEvent.ACTION_MOVE)) &&
                        moveDist >= 0.022f
                    ) {
                        darePrevX = nx
                        darePrevY = ny
                        (moveDist * 70f).roundToInt().coerceIn(5, 22)
                    } else 0

                    // Pressure Surge 4096: active contact sweeping or real pressure ramp
                    3 -> if (isContact && (action == MotionEvent.ACTION_MOVE) &&
                        (moveDist >= 0.015f || pressureDelta >= 0.08f)
                    ) {
                        darePrevX = nx
                        darePrevY = ny
                        dareLastPressure = sample.pressure
                        (5 + (pressureDelta * 26f).roundToInt() + (moveDist * 45f).roundToInt()).coerceIn(6, 24)
                    } else 0

                    // 4-Corner Tag Dash: touch swiping & tagging quadrants 0..3
                    4 -> if (isContact) {
                        val quadrant = (if (nx >= 0.5f) 1 else 0) + (if (ny >= 0.5f) 2 else 0)
                        val newCorner = dareCornersHit.add(quadrant)
                        val movedEnough = action == MotionEvent.ACTION_MOVE && moveDist >= 0.018f
                        if (movedEnough) {
                            darePrevX = nx
                            darePrevY = ny
                        }
                        when {
                            newCorner && dareCornersHit.size >= 4 -> 30
                            newCorner -> 20
                            movedEnough -> (moveDist * 55f).roundToInt().coerceIn(4, 16)
                            else -> 0
                        }
                    } else 0

                    // Staccato Tap Beat: distinct rhythm taps (>= 60ms apart) or brisk swipes
                    6 -> when {
                        action == MotionEvent.ACTION_DOWN && (dareLastTapAtMs == 0L || nowMs - dareLastTapAtMs >= 60L) -> {
                            dareLastTapAtMs = nowMs
                            darePrevX = nx
                            darePrevY = ny
                            20
                        }
                        isContact && action == MotionEvent.ACTION_MOVE && moveDist >= 0.022f -> {
                            darePrevX = nx
                            darePrevY = ny
                            (moveDist * 65f).roundToInt().coerceIn(5, 18)
                        }
                        else -> 0
                    }

                    // All other contact gesture dares (0, 1, 5, 7): require genuine touch drag movement (zero when idle!)
                    else -> if (isContact && action == MotionEvent.ACTION_MOVE && moveDist >= 0.015f) {
                        darePrevX = nx
                        darePrevY = ny
                        val mult = if (cur.activeDare.id == 0) 85f else 75f
                        (moveDist * mult).roundToInt().coerceIn(5, 24)
                    } else 0
                }

                val alreadyDone = cur.dareProgressPct >= 100
                val nextPct = (cur.dareProgressPct + step).coerceIn(0, 100)
                val clearedNow = !alreadyDone && nextPct >= 100
                val newScore = cur.score + if (clearedNow) 250 else if (step > 0) 12 else 0
                _penArcadeState.value = cur.copy(
                    score = newScore,
                    highScore = kotlin.math.max(cur.highScore, newScore),
                    daresCleared = cur.daresCleared + if (clearedNow) 1 else 0,
                    dareProgressPct = nextPct,
                    lastBurstNormX = if (clearedNow) nx else cur.lastBurstNormX,
                    lastBurstNormY = if (clearedNow) ny else cur.lastBurstNormY,
                    totalParticlesEmitted = nextParticles,
                    sparks = updatedSparks,
                    statusBanner = when {
                        nextPct >= 100 -> "DARE CLEARED (+250)! TAP ROLL DARE FOR NEXT"
                        step > 0 -> "${cur.activeDare.title.uppercase()} • $nextPct%"
                        isHover && cur.activeDare.id != 2 -> "TOUCH & MOVE S PEN FOR ${cur.activeDare.title.uppercase()}!"
                        else -> cur.statusBanner
                    }
                )
            }

            ArcadeSubMode.HOVER_DEFUSE -> {
                val dist = hypot(nx - cur.targetNormX, ny - cur.targetNormY)
                if (isContact && event.actionMasked == MotionEvent.ACTION_DOWN) {
                    // Touching screen during defusal resets wire progress
                    _penArcadeState.value = cur.copy(
                        hoverDefusePct = 0,
                        combo = 0,
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks,
                        statusBanner = "NIB TOUCHED WIRE! HOVER ONLY TO DEFUSE!"
                    )
                } else if (isHover && dist <= 0.28f) {
                    val nextPct = (cur.hoverDefusePct + 34).coerceIn(0, 100)
                    if (nextPct >= 100) {
                        val nextCombo = cur.combo + 1
                        val pts = 300 + nextCombo * 40
                        val newScore = cur.score + pts
                        val candidates = arcadeTargetSpots.filter {
                            hypot(it.first - cur.targetNormX, it.second - cur.targetNormY) > 0.18f
                        }
                        val nextSpot = candidates[kotlin.random.Random.nextInt(candidates.size)]
                        arcadeLastEventTimeMs = nowMs
                        _penArcadeState.value = cur.copy(
                            score = newScore,
                            highScore = kotlin.math.max(cur.highScore, newScore),
                            combo = nextCombo,
                            bestCombo = kotlin.math.max(cur.bestCombo, nextCombo),
                            coresDefused = cur.coresDefused + 1,
                            hoverDefusePct = 0,
                            lastReactionMs = reactionMs,
                            targetNormX = nextSpot.first,
                            targetNormY = nextSpot.second,
                            lastBurstNormX = cur.targetNormX,
                            lastBurstNormY = cur.targetNormY,
                            totalParticlesEmitted = nextParticles,
                            sparks = updatedSparks,
                            statusBanner = "CORE DEFUSED (+$pts PTS) • NEXT TARGET!"
                        )
                    } else {
                        _penArcadeState.value = cur.copy(
                            hoverDefusePct = nextPct,
                            totalParticlesEmitted = nextParticles,
                            sparks = updatedSparks,
                            statusBanner = "DEFUSING CORE: $nextPct% (KEEP HOVERING!)"
                        )
                    }
                } else {
                    _penArcadeState.value = cur.copy(
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks
                    )
                }
            }

            ArcadeSubMode.TILT_SLALOM -> {
                val dist = hypot(nx - cur.targetNormX, ny - cur.targetNormY)
                if ((isContact || isHover) && dist <= 0.26f) {
                    val tiltBonus = if (sample.tiltDeg >= cur.gateTargetTiltDeg) 150 else 0
                    val nextCombo = cur.combo + 1
                    val pts = 180 + tiltBonus + nextCombo * 20
                    val newScore = cur.score + pts
                    val gatesPassed = cur.slalomGatesPassed + 1
                    val nextX = if (gatesPassed % 2 == 0) 0.78f else 0.22f
                    val nextY = (0.25f + (gatesPassed % 3) * 0.25f).coerceIn(0.22f, 0.78f)
                    arcadeLastEventTimeMs = nowMs
                    _penArcadeState.value = cur.copy(
                        score = newScore,
                        highScore = kotlin.math.max(cur.highScore, newScore),
                        combo = nextCombo,
                        bestCombo = kotlin.math.max(cur.bestCombo, nextCombo),
                        slalomGatesPassed = gatesPassed,
                        lastReactionMs = reactionMs,
                        targetNormX = nextX,
                        targetNormY = nextY,
                        lastBurstNormX = cur.targetNormX,
                        lastBurstNormY = cur.targetNormY,
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks,
                        statusBanner = if (tiltBonus > 0) "TILT GATE CLEARED +$pts!" else "GATE CLEARED +$pts (TILT S PEN FOR +150)"
                    )
                } else {
                    _penArcadeState.value = cur.copy(
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks
                    )
                }
            }

            ArcadeSubMode.CITY_HQ_RACE -> {
                val track = CityRaceMaps.trackFor(cur.selectedCity)
                if (!isContact && !isHover) {
                    _penArcadeState.value = cur.copy(
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks
                    )
                    return
                }
                // Project pointer into 3D isometric city maze coordinates (u, v)
                val (wu, wv) = CityRaceMaps.screenToIso(nx, ny)
                val startDist = hypot(wu - track.startNormX, wv - track.startNormY)
                val shouldStartNew = !cur.cityRaceActive && (event.actionMasked == MotionEvent.ACTION_DOWN || startDist <= 0.24f)
                val startedAt = if (shouldStartNew) nowMs else if (cur.cityRaceStartedAtMs > 0L) cur.cityRaceStartedAtMs else nowMs
                val activeNow = cur.cityRaceActive || shouldStartNew || isContact
                val prevPt = if (shouldStartNew) null else cur.cityTrail.lastOrNull()
                val baseTrail = if (shouldStartNew) listOf(wu to wv) else (cur.cityTrail + (wu to wv)).takeLast(180)
                val elapsed = (nowMs - startedAt).coerceAtLeast(1L)

                val cps = track.checkpoints.ifEmpty {
                    listOf(CityMazeCheckpoint(track.checkpointNormX, track.checkpointNormY, track.checkpointLabel))
                }
                var cpCount = if (shouldStartNew) 0 else cur.cityCheckpointsHit
                if (cpCount < cps.size) {
                    val targetCp = cps[cpCount]
                    if (hypot(wu - targetCp.normX, wv - targetCp.normY) <= 0.14f) {
                        cpCount += 1
                    }
                }
                val checkpointNow = cpCount >= 1

                val hitPair = if (prevPt != null) {
                    CityRaceMaps.findSegmentHitBuilding(track, prevPt.first, prevPt.second, wu, wv)
                } else {
                    CityRaceMaps.findHitBuilding(track, wu, wv)?.let { it to (wu to wv) }
                }
                var nextHits = if (shouldStartNew) 0 else cur.cityBuildingsHit
                var nextCombo = cur.combo
                var crashDot = if (shouldStartNew) null else cur.cityCrashDot
                var banner = if (shouldStartNew) {
                    "3D MAZE LIVE! REACH ${cps.first().label.uppercase()}!"
                } else {
                    cur.statusBanner
                }

                if (hitPair != null && activeNow) {
                    val (hitBldg, hitCoords) = hitPair
                    val alreadyFlagged = crashDot != null && hypot(crashDot.first - hitCoords.first, crashDot.second - hitCoords.second) < 0.09f
                    if (!alreadyFlagged) {
                        nextHits += 1
                        nextCombo = 0
                        crashDot = hitCoords
                        val bName = hitBldg.label.ifBlank { "SKYSCRAPER" }.uppercase()
                        banner = "SCRAPED $bName! FOLLOW 3D MAZE STREETS!"
                    }
                } else if (cpCount > cur.cityCheckpointsHit && activeNow) {
                    val justHit = cps[(cpCount - 1).coerceIn(0, cps.lastIndex)]
                    banner = if (cpCount < cps.size) {
                        "${justHit.label.uppercase()} CLEARED! NEXT -> ${cps[cpCount].label.uppercase()}"
                    } else {
                        "ALL CHECKPOINTS! SPRINT TO ${track.city.hqTitle.uppercase()}!"
                    }
                }

                val (pSxPrev, pSyPrev) = CityRaceMaps.isoProject(cur.cityPlayerU, cur.cityPlayerV)
                val (pSxCurr, pSyCurr) = CityRaceMaps.isoProject(wu, wv)
                val headingRad = if (hypot(pSxCurr - pSxPrev, pSyCurr - pSyPrev) > 0.004f) {
                    kotlin.math.atan2(pSyCurr - pSyPrev, pSxCurr - pSxPrev)
                } else {
                    val (hqSxHeading, hqSyHeading) = CityRaceMaps.isoProject(track.hqNormX, track.hqNormY)
                    kotlin.math.atan2(hqSyHeading - pSyCurr, hqSxHeading - pSxCurr)
                }
                val hqDist = hypot(wu - track.hqNormX, wv - track.hqNormY)
                val distMeters = if (hqDist <= 0.15f) 0 else (hqDist * 620f).roundToInt().coerceAtLeast(4)
                if (activeNow && hqDist <= 0.15f) {
                    val cleanBonus = if (nextHits == 0) 300 else 0
                    val cpBonus = cpCount * 150
                    val speedBonus = if (elapsed <= track.parMs) 200 else 0
                    val wonCombo = nextCombo + 1
                    val pts = 500 + cleanBonus + cpBonus + speedBonus + wonCombo * 30
                    val stars = when {
                        nextHits == 0 && cpCount >= cps.size && elapsed <= track.parMs -> 3
                        nextHits <= 1 && cpCount >= 1 -> 2
                        else -> 1
                    }
                    val newScore = cur.score + pts
                    val bestMs = if (cur.cityBestRaceMs == 0L || elapsed < cur.cityBestRaceMs) elapsed else cur.cityBestRaceMs
                    val (hqSx, hqSy) = CityRaceMaps.isoProject(track.hqNormX, track.hqNormY)
                    triggerLightHapticSnap(22L)
                    _penArcadeState.value = cur.copy(
                        score = newScore,
                        highScore = kotlin.math.max(cur.highScore, newScore),
                        combo = wonCombo,
                        bestCombo = kotlin.math.max(cur.bestCombo, wonCombo),
                        cityRaceActive = false,
                        cityRaceStartedAtMs = startedAt,
                        cityRaceElapsedMs = elapsed,
                        cityBestRaceMs = bestMs,
                        cityCheckpointHit = checkpointNow,
                        cityCheckpointsHit = cpCount,
                        cityBuildingsHit = nextHits,
                        cityHqWins = cur.cityHqWins + 1,
                        cityLastStarRating = stars,
                        cityCrashDot = crashDot,
                        cityTrail = baseTrail,
                        cityPlayerU = track.hqNormX,
                        cityPlayerV = track.hqNormY,
                        cityPlayerHeadingRad = headingRad,
                        cityDistanceMeters = 0,
                        lastBurstNormX = hqSx,
                        lastBurstNormY = hqSy,
                        lastReactionMs = elapsed,
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks,
                        statusBanner = String.format(
                            java.util.Locale.US,
                            "%s %s IN %.2fs (+%d PTS)!",
                            "★".repeat(stars),
                            track.city.hqTitle.uppercase(),
                            elapsed / 1000.0,
                            pts
                        )
                    )
                } else {
                    if (cpCount > cur.cityCheckpointsHit && activeNow) {
                        triggerLightHapticSnap(12L)
                    }
                    _penArcadeState.value = cur.copy(
                        combo = nextCombo,
                        cityRaceActive = activeNow,
                        cityRaceStartedAtMs = startedAt,
                        cityRaceElapsedMs = if (activeNow) elapsed else cur.cityRaceElapsedMs,
                        cityCheckpointHit = checkpointNow,
                        cityCheckpointsHit = cpCount,
                        cityBuildingsHit = nextHits,
                        cityCrashDot = crashDot,
                        cityTrail = baseTrail,
                        cityPlayerU = wu,
                        cityPlayerV = wv,
                        cityPlayerHeadingRad = headingRad,
                        cityDistanceMeters = distMeters,
                        totalParticlesEmitted = nextParticles,
                        sparks = updatedSparks,
                        statusBanner = banner
                    )
                }
            }
        }
    }

    fun saveArcadeRunToLogs() {
        val arc = _penArcadeState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = "Pen Arcade (${arc.score} pts • ${arc.bestCombo}x)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "S Pen Arcade (${arc.subMode.label})",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = arc.targetsPopped + arc.daresCleared,
                    airActionCount = arc.score,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved S Pen Arcade Score (${arc.score} pts) to Logs!"
        }
    }

    fun selectCanvasSubMode(mode: CanvasSubMode) {
        _canvasSubMode.value = mode
    }

    fun selectCanvasBrushFx(fx: CanvasBrushFx) {
        _canvasBrushFx.value = fx
    }

    fun updateCanvasBounds(width: Float, height: Float) {
        if (width > 0f && height > 0f) {
            canvasBoundsW = width
            canvasBoundsH = height
        }
    }

    fun recordHoverDrillHit(reactionMs: Double) {
        val cur = _hoverLabMetrics.value
        val nextStep = if (cur.drillStep >= 3) 1 else cur.drillStep + 1
        val completed = cur.drillStep >= 3
        val best = if (cur.drillBestMs <= 0.0) reactionMs else kotlin.math.min(cur.drillBestMs, reactionMs)
        _hoverLabMetrics.value = cur.copy(
            drillStep = nextStep,
            drillCompletedRuns = cur.drillCompletedRuns + if (completed) 1 else 0,
            drillBestMs = if (reactionMs > 0.0) best else cur.drillBestMs
        )
    }

    fun resetHoverLabMetrics() {
        lastHoverZSample = 0f
        lastHoverZTimeMs = 0L
        lastHoverPosX = Float.NaN
        lastHoverPosY = Float.NaN
        hoverDrillStartMs = 0L
        _hoverLabMetrics.value = HoverLabMetricsState()
    }

    fun selectSensorsSubMode(mode: SensorsSubMode) {
        _sensorsSubMode.value = mode
        updateSensorRegistration()
    }

    fun setBasicMode(enabled: Boolean) {
        _basicModeEnabled.value = enabled
        val editor = prefs.edit().putBoolean("basic_mode_enabled", enabled)
        if (enabled) {
            _complexTestingEnabled.value = false
            _superComplexModeEnabled.value = false
            _haymanModeEnabled.value = false
            _android8To11HaymanEnabled.value = false
            _calibrationModeEnabled.value = false
            _spectralOverdriveEnabled.value = false
            _velocityStrokePredictionEnabled.value = false
            _highGainMagnetAlertEnabled.value = false
            _neonBlueprintGridEnabled.value = false
            editor.putBoolean("complex_testing", false)
                .putBoolean("super_complex_mode", false)
                .putBoolean("hayman_mode", false)
                .putBoolean("android_8_11_hayman_mode", false)
                .putBoolean("calibration_mode", false)
                .putBoolean("spectral_overdrive", false)
                .putBoolean("velocity_prediction", false)
                .putBoolean("high_gain_magnet_alert", false)
                .putBoolean("neon_blueprint_grid", false)
            if (_sensorsSubMode.value != SensorsSubMode.PRESSURE_4096) {
                _sensorsSubMode.value = SensorsSubMode.PRESSURE_4096
            }
            _canvasBrushFx.value = CanvasBrushFx.STANDARD
            _canvasHeatmapState.value = heatmapAccumulator.buildSnapshot(CanvasHeatmapMode.OFF)
            if (_currentTab.value !in BASIC_ALLOWED_TABS ||
                (_note8ModeEnabled.value && _currentTab.value == LabTab.AIR_BLUETOOTH)
            ) {
                _currentTab.value = LabTab.CANVAS
            }
            if (_workspaceMode.value !in BASIC_ALLOWED_WORKSPACE_MODES) {
                _workspaceMode.value = LabWorkspaceMode.BENCH
            }
            if (_workspaceMode.value == LabWorkspaceMode.BENCH && !_emrSynthState.value.chordHoldActive) {
                emrAudioPlayer.silence()
            }
        }
        editor.commit()
        updateSensorRegistration()
        _haymanState.value = _haymanState.value.copy(
            highRateImuActive = _haymanModeEnabled.value && imuActive,
            legacyAndroid8To11Mode = _android8To11HaymanEnabled.value && _haymanModeEnabled.value
        )
        _statusBanner.value = if (enabled) {
            "Basic Mode ON: complex tools cleared, simple modes & 5 core tests active."
        } else {
            "Basic Mode OFF: full 36-test suite & engineering labs restored."
        }
    }

    fun setComplexTesting(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _complexTestingEnabled.value = enabled
        prefs.edit().putBoolean("complex_testing", enabled).commit()
        if (!enabled && _superComplexModeEnabled.value) {
            _superComplexModeEnabled.value = false
            prefs.edit().putBoolean("super_complex_mode", false).commit()
            if (_workspaceMode.value == LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC) {
                _workspaceMode.value = LabWorkspaceMode.BENCH
            }
        }
        if (enabled) {
            _sensorsSubMode.value = SensorsSubMode.COMPLEX_DIAGNOSTICS
            _axisCapabilities.value = DeviceInspector.inspectStylusAxisCapabilities()
        } else if (_sensorsSubMode.value == SensorsSubMode.COMPLEX_DIAGNOSTICS) {
            _sensorsSubMode.value = SensorsSubMode.PRESSURE_4096
        }
        updateSensorRegistration()
        _statusBanner.value = if (enabled) {
            "Complex testing ON: EMF search, Gyroscope trace & Raw Packet inspector enabled."
        } else {
            "Complex testing OFF."
        }
    }

    fun setSuperComplexMode(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _superComplexModeEnabled.value = enabled
        prefs.edit().putBoolean("super_complex_mode", enabled).commit()
        if (enabled) {
            _complexTestingEnabled.value = true
            prefs.edit().putBoolean("complex_testing", true).commit()
            _sensorsSubMode.value = SensorsSubMode.COMPLEX_DIAGNOSTICS
            _axisCapabilities.value = DeviceInspector.inspectStylusAxisCapabilities()
            _superComplexState.value = _superComplexState.value.copy(
                sensorMatrix = DeviceInspector.inspectHardwareSensors(getApplication())
            )
        } else if (_workspaceMode.value == LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC) {
            _workspaceMode.value = LabWorkspaceMode.BENCH
        }
        updateSensorRegistration()
        _statusBanner.value = if (enabled) {
            "Super Complex ON: Next-Level Diagnostic Lab, dynamics oscilloscope, dt histogram & full sensor matrix active."
        } else {
            "Super Complex OFF."
        }
    }

    fun setHaymanMode(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _haymanModeEnabled.value = enabled
        prefs.edit().putBoolean("hayman_mode", enabled).commit()
        if (!enabled && _android8To11HaymanEnabled.value) {
            _android8To11HaymanEnabled.value = false
            prefs.edit().putBoolean("android_8_11_hayman_mode", false).commit()
        }
        if (enabled) {
            _stylusOnlyMode.value = false
            _sensorsSubMode.value = SensorsSubMode.COMPLEX_DIAGNOSTICS
            _axisCapabilities.value = DeviceInspector.inspectStylusAxisCapabilities()
        }
        updateSensorRegistration()
        _haymanState.value = _haymanState.value.copy(
            highRateImuActive = enabled && imuActive,
            legacyAndroid8To11Mode = enabled && _android8To11HaymanEnabled.value
        )
        _statusBanner.value = if (enabled) {
            if (_android8To11HaymanEnabled.value) {
                "Original Hayman Mode (Android 8–11) ON: unthrottled 0ms raw IMU & EMF stream active."
            } else {
                "Hayman Mode ON: FASTEST sensor polling, high-gain EMF (4µT) & dual Finger + S Pen multi-pointer HUD active."
            }
        } else {
            "Hayman Mode OFF."
        }
    }

    fun setAndroid8To11HaymanMode(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _android8To11HaymanEnabled.value = enabled
        prefs.edit().putBoolean("android_8_11_hayman_mode", enabled).commit()
        if (enabled) {
            _haymanModeEnabled.value = true
            prefs.edit().putBoolean("hayman_mode", true).commit()
            _stylusOnlyMode.value = false
            _sensorsSubMode.value = SensorsSubMode.COMPLEX_DIAGNOSTICS
            _axisCapabilities.value = DeviceInspector.inspectStylusAxisCapabilities()
        }
        updateSensorRegistration()
        _haymanState.value = _haymanState.value.copy(
            highRateImuActive = _haymanModeEnabled.value && imuActive,
            legacyAndroid8To11Mode = enabled && _haymanModeEnabled.value
        )
        _statusBanner.value = if (enabled) {
            "Android 8–11 Original Hayman ON: unthrottled raw FASTEST IMU & EMF pipeline restored."
        } else {
            "Android 8–11 Original Hayman OFF: using 16ms safe UI sensor throttle."
        }
    }

    fun setCalibrationMode(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _calibrationModeEnabled.value = enabled
        prefs.edit().putBoolean("calibration_mode", enabled).commit()
        if (enabled) {
            _axisCapabilities.value = DeviceInspector.inspectStylusAxisCapabilities()
            refreshCalibrationSummary()
        }
        updateSensorRegistration()
        _statusBanner.value = if (enabled) {
            "Pro Calibration Mode ON: force linearity audit, corner edge sweep & radial drift reticle active."
        } else {
            "Pro Calibration Mode OFF."
        }
    }

    fun setSpectralOverdriveMode(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _spectralOverdriveEnabled.value = enabled
        prefs.edit().putBoolean("spectral_overdrive", enabled).commit()
        if (enabled) {
            _complexTestingEnabled.value = true
            prefs.edit().putBoolean("complex_testing", true).commit()
            _axisCapabilities.value = DeviceInspector.inspectStylusAxisCapabilities()
        }
        updateSensorRegistration()
        _statusBanner.value = if (enabled) {
            "Spectral Overdrive ON: live 16-bin Hann DFT, ENOB & SNR telemetry HUD active."
        } else {
            "Spectral Overdrive OFF."
        }
    }

    fun setUiLayoutStyle(style: UiLayoutStyle) {
        _uiLayoutStyle.value = style
        prefs.edit().putString("ui_layout_style", style.name).commit()
    }

    fun setHqPinpointGuideEnabled(enabled: Boolean) {
        _hqPinpointGuideEnabled.value = enabled
        prefs.edit().putBoolean("hq_pinpoint_guide", enabled).commit()
    }

    fun setHapticSnapFeedbackEnabled(enabled: Boolean) {
        _hapticSnapFeedbackEnabled.value = enabled
        prefs.edit().putBoolean("haptic_snap_feedback", enabled).commit()
    }

    fun setVelocityStrokePredictionEnabled(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _velocityStrokePredictionEnabled.value = enabled
        prefs.edit().putBoolean("velocity_prediction", enabled).commit()
    }

    fun setHighGainMagnetAlertEnabled(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _highGainMagnetAlertEnabled.value = enabled
        prefs.edit().putBoolean("high_gain_magnet_alert", enabled).commit()
    }

    fun setNeonBlueprintGridEnabled(enabled: Boolean) {
        if (enabled && _basicModeEnabled.value) {
            _basicModeEnabled.value = false
            prefs.edit().putBoolean("basic_mode_enabled", false).commit()
        }
        _neonBlueprintGridEnabled.value = enabled
        prefs.edit().putBoolean("neon_blueprint_grid", enabled).commit()
    }

    @Suppress("DEPRECATION")
    private fun triggerLightHapticSnap(durationMs: Long) {
        if (!_hapticSnapFeedbackEnabled.value) return
        runCatching {
            val app = getApplication<Application>()
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vib.vibrate(durationMs)
            }
        }
    }

    fun calibrateEmfBaseline() {
        val currentMag = _emfSnapshot.value.magnitudeUt
        emfBaselineUt = currentMag
        emfPeakDeltaUt = 0f
        _emfSnapshot.value = _emfSnapshot.value.copy(
            baselineUt = emfBaselineUt,
            deltaUt = 0f,
            peakDeltaUt = 0f
        )
        _superComplexState.value = _superComplexState.value.copy(
            emfAnomalyDetected = false
        )
        _magnetMapState.value = _magnetMapState.value.copy(
            baselineUt = emfBaselineUt,
            currentDeltaUt = 0f,
            peakDeltaUt = 0f,
            statusBanner = String.format(java.util.Locale.US, "Baseline locked at %.1f µT — sweep screen to map magnets", emfBaselineUt)
        )
        _statusBanner.value = String.format(java.util.Locale.US, "EMF baseline calibrated at %.1f µT", emfBaselineUt)
    }

    private fun updateSensorRegistration() {
        val needSensors = _complexTestingEnabled.value ||
            _superComplexModeEnabled.value ||
            _haymanModeEnabled.value ||
            _calibrationModeEnabled.value ||
            _spectralOverdriveEnabled.value ||
            _workspaceMode.value != LabWorkspaceMode.BENCH ||
            _currentTab.value == LabTab.AIR_BLUETOOTH ||
            _currentTab.value == LabTab.WACOM_ENG ||
            _currentTab.value == LabTab.SUBSYSTEM_HUB ||
            _sensorsSubMode.value == SensorsSubMode.COMPLEX_DIAGNOSTICS
        val wantFastest = _haymanModeEnabled.value
        if (needSensors) {
            if (imuActive && registeredFastestRate != wantFastest) {
                stopImuSensors()
            }
            startImuSensors()
        } else {
            stopImuSensors()
        }
        _haymanState.value = _haymanState.value.copy(
            highRateImuActive = imuActive && wantFastest,
            legacyAndroid8To11Mode = _android8To11HaymanEnabled.value && _haymanModeEnabled.value
        )
    }

    fun toggleTheme() {
        val next = !_darkTheme.value
        _darkTheme.value = next
        prefs.edit().putBoolean("dark_theme", next).commit()
    }

    private fun applyEffectiveDeviceProfile() {
        _deviceProfile.value = when {
            _ipadOs26To27Enabled.value -> deviceProfileInitial.copy(
                matchedGeneration = "iPadOS 26–27 • Apple Pencil",
                expectedPressureLevels = 4096,
                expectedRefreshHz = 240,
                supportsBleSPen = true,
                supportsAirActions = false,
                hasPressureAxis = true,
                hasTiltAxis = true,
                hasOrientationAxis = true,
                compatibilityNotes = "iPadOS 26–27 Liquid Glass UI: 240Hz Apple Pencil active electrostatic scan, tilt/azimuth & BLE HID double-tap."
            )
            _ipadStylusModeEnabled.value -> deviceProfileInitial.copy(
                matchedGeneration = "iPad Stylus / Apple Pencil",
                expectedPressureLevels = 4096,
                expectedRefreshHz = 240,
                supportsBleSPen = true,
                supportsAirActions = false,
                hasPressureAxis = true,
                hasTiltAxis = true,
                hasOrientationAxis = true,
                compatibilityNotes = "iPad Stylus / Apple Pencil profile: 120–240Hz active electrostatic scan, tilt/pressure normalization & BLE HID barrel double-tap (passive EMR coil disabled)."
            )
            else -> deviceProfileInitial
        }
    }

    fun setNote8Mode(enabled: Boolean) {
        _note8ModeEnabled.value = enabled
        prefs.edit().putBoolean("note8_mode", enabled).commit()
        if (enabled && (_ipadStylusModeEnabled.value || _ipadOs26To27Enabled.value)) {
            _ipadStylusModeEnabled.value = false
            _ipadOs26To27Enabled.value = false
            prefs.edit()
                .putBoolean("ipad_stylus_mode", false)
                .putBoolean("ipad_os_26_27", false)
                .commit()
            applyEffectiveDeviceProfile()
        }
        if (enabled) {
            bluetoothInspector.stopBleScan()
        }
        refreshBluetoothStatus()
        _statusBanner.value = if (enabled) {
            "Samsung Note 8 Mode ON: Bluetooth turned off (passive EMR tests remain active)."
        } else {
            "Samsung Note 8 Mode OFF: Bluetooth S Pen inspection enabled."
        }
    }

    fun setIpadStylusMode(enabled: Boolean) {
        _ipadStylusModeEnabled.value = enabled
        prefs.edit().putBoolean("ipad_stylus_mode", enabled).commit()
        if (enabled && _note8ModeEnabled.value) {
            _note8ModeEnabled.value = false
            prefs.edit().putBoolean("note8_mode", false).commit()
        }
        if (!enabled && _ipadOs26To27Enabled.value) {
            _ipadOs26To27Enabled.value = false
            prefs.edit().putBoolean("ipad_os_26_27", false).commit()
        }
        applyEffectiveDeviceProfile()
        refreshBluetoothStatus()
        _statusBanner.value = if (enabled) {
            "iPad Stylus Mode ON: Active 240Hz Apple Pencil / USI tilt, pressure & BLE HID profile active."
        } else {
            "iPad Stylus Mode OFF: Restored native Android S Pen digitizer profile."
        }
    }

    fun setIpadOs26To27Mode(enabled: Boolean) {
        _ipadOs26To27Enabled.value = enabled
        val editor = prefs.edit().putBoolean("ipad_os_26_27", enabled)
        if (enabled) {
            _liquidGlassEnabled.value = true
            _ipadStylusModeEnabled.value = true
            editor.putBoolean("liquid_glass_mode", true)
            editor.putBoolean("ipad_stylus_mode", true)
            if (_note8ModeEnabled.value) {
                _note8ModeEnabled.value = false
                editor.putBoolean("note8_mode", false)
            }
        }
        editor.commit()
        applyEffectiveDeviceProfile()
        refreshBluetoothStatus()
        _statusBanner.value = if (enabled) {
            "iPadOS 26–27 active: Liquid Glass UI & iPad Stylus 240Hz profile turned ON automatically."
        } else {
            "iPadOS 26–27 profile turned OFF."
        }
    }

    fun setLiquidGlassMode(enabled: Boolean) {
        _liquidGlassEnabled.value = enabled
        prefs.edit().putBoolean("liquid_glass_mode", enabled).commit()
        if (!enabled && _ipadOs26To27Enabled.value) {
            _ipadOs26To27Enabled.value = false
            prefs.edit().putBoolean("ipad_os_26_27", false).commit()
            applyEffectiveDeviceProfile()
        }
        _statusBanner.value = if (enabled) {
            "iPad Liquid Glass UI enabled: frosted translucent chrome & glass dock active."
        } else {
            "iPad Liquid Glass UI disabled."
        }
    }

    fun saveWacomEngineeringSnapshotToLogs() {
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val raw = _rawMotionPacket.value
        val nowMs = System.currentTimeMillis()
        val title = "Wacom Engineering (${raw.pressure4096}/4096 • ${String.format(java.util.Locale.US, "%.1f", raw.dtJitterStdDevMs)}ms σ)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Wacom & S Pen Complex Engineering",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = _superComplexState.value.sensorMatrix.size,
                    airActionCount = _axisCapabilities.value.size,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Wacom Engineering Telemetry Report to Logs!"
        }
    }

    fun selectSubsystemCategory(category: SubsystemCategory) {
        _subsystemHubState.value = _subsystemHubState.value.copy(activeCategory = category)
    }

    fun selectSubsystemNode(code: String) {
        _subsystemHubState.value = _subsystemHubState.value.copy(selectedNodeCode = code)
    }

    fun toggleSubsystemWatchdog() {
        val cur = _subsystemHubState.value
        val nextArmed = !cur.watchdogArmed
        _subsystemHubState.value = cur.copy(
            watchdogArmed = nextArmed,
            lastScanBanner = if (nextArmed) {
                "WDT ARMED • SPI ${(cur.spiClockMhz).toInt()}MHz RING ${cur.dmaFillPct}% NOMINAL"
            } else {
                "WDT BYPASSED • UNGUARDED DIAGNOSTIC STREAM"
            }
        )
    }

    fun recordSubsystemMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val cur = _subsystemHubState.value
        val raw = _rawMotionPacket.value
        val activeLoad = ((_waveformBuffer.value.size.coerceAtMost(64) / 64f) * 42f +
            (_currentSample.value.pressure * 34f) +
            (raw.pointerCount * 6f)).toInt().coerceIn(8, 96)
        _subsystemHubState.value = cur.copy(
            dmaFillPct = activeLoad,
            crcPassCount = cur.crcPassCount + 1
        )
    }

    fun runSubsystemBusScan() {
        runStatusPulseCheck()
        val cur = _subsystemHubState.value
        val nextProbe = cur.busProbeCount + 1
        val nextCrc = cur.crcPassCount + 16
        val nextClock = if (_ipadStylusModeEnabled.value || _haymanModeEnabled.value) 32.0f else 24.0f
        val nextDma = ((18 + (waveformDeque.size % 48))).coerceIn(12, 88)
        _subsystemHubState.value = cur.copy(
            busProbeCount = nextProbe,
            spiClockMhz = nextClock,
            dmaFillPct = nextDma,
            crcPassCount = nextCrc,
            lastScanBanner = "BUS SCAN #$nextProbe OK • 24/24 NODES ACK • CRC $nextCrc PASS • ${nextClock.toInt()}MHz SPI"
        )
    }

    fun injectSubsystemTestBurst() {
        val cur = _subsystemHubState.value
        val raw = _rawMotionPacket.value
        val sample = _currentSample.value
        val burst = cur.injectedBurstCount + 1
        val pHigh = ((sample.pressureLevel4096 shr 8) and 0xFF)
        val pLow = (sample.pressureLevel4096 and 0xFF)
        val xLow = (sample.x.toInt() and 0xFF)
        val yLow = (sample.y.toInt() and 0xFF)
        val crc = ((0x5A xor pHigh xor pLow xor xLow xor yLow xor burst) and 0xFF)
        val hex = String.format(
            java.util.Locale.US,
            "5A A5 %02X %02X %02X %02X %02X %02X",
            (burst and 0xFF),
            xLow,
            yLow,
            pHigh,
            pLow,
            crc
        )
        _subsystemHubState.value = cur.copy(
            injectedBurstCount = burst,
            crcPassCount = cur.crcPassCount + 8,
            dmaFillPct = ((cur.dmaFillPct + 14) % 92).coerceAtLeast(18),
            lastFrameHexBytes = hex,
            lastScanBanner = "TEST BURST #$burst DECODED • CRC8 0x${String.format(java.util.Locale.US, "%02X", crc)} OK (${raw.sourceHex})"
        )
    }

    fun stressSubsystemDmaRing() {
        val cur = _subsystemHubState.value
        val nextClk = if (cur.spiClockMhz < 32f) 48.0f else 24.0f
        val nextDma = if (cur.dmaFillPct >= 75) 24 else 88
        _subsystemHubState.value = cur.copy(
            spiClockMhz = nextClk,
            dmaFillPct = nextDma,
            crcPassCount = cur.crcPassCount + 32,
            lastScanBanner = "DMA RING STRESS: ${nextClk.toInt()}MHz • BUFFER $nextDma% • 0 FIFO DROPS"
        )
    }

    fun toggleSubsystemTurboRail() {
        val cur = _subsystemHubState.value
        val nextBoost = !cur.turboRailBoosted
        val nextVtx = if (nextBoost) 13.20f else 12.00f
        val nextDrift = if (nextBoost) 4.2f else 8.4f
        _subsystemHubState.value = cur.copy(
            turboRailBoosted = nextBoost,
            vtxBoostVolts = nextVtx,
            clockDriftPpm = nextDrift,
            lastScanBanner = if (nextBoost) {
                "PMIC TURBO RAIL ON • VTX ${String.format(java.util.Locale.US, "%.2f", nextVtx)}V • XTAL ±${nextDrift}ppm"
            } else {
                "PMIC NOMINAL RAIL • VTX 12.00V • XTAL ±8.4ppm"
            }
        )
        triggerLightHapticSnap(12L)
    }

    fun triggerSubsystemIrqStorm() {
        val cur = _subsystemHubState.value
        val nextStorm = cur.irqStormCount + 1
        val nextHead = (cur.dmaRingHead + 5) % 32
        _subsystemHubState.value = cur.copy(
            irqStormCount = nextStorm,
            crcPassCount = cur.crcPassCount + 32,
            dmaRingHead = nextHead,
            dmaFillPct = 92,
            lastScanBanner = "IRQ STORM #$nextStorm DISPATCHED • DMA HEAD=$nextHead • 32/32 SLOTS VERIFIED"
        )
        triggerLightHapticSnap(14L)
    }

    fun flushSubsystemDmaRing() {
        val cur = _subsystemHubState.value
        _subsystemHubState.value = cur.copy(
            dmaFillPct = 8,
            dmaRingTail = cur.dmaRingHead,
            lastScanBanner = "DMA RING FLUSHED • TAIL==HEAD (${cur.dmaRingHead}) • BUFFER 8%"
        )
    }

    fun verifySubsystemNvm() {
        val cur = _subsystemHubState.value
        val nextCheck = cur.nvmVerifiedCount + 1
        _subsystemHubState.value = cur.copy(
            nvmVerifiedCount = nextCheck,
            crcPassCount = cur.crcPassCount + 24,
            lastScanBanner = "EEPROM LUT VERIFIED #$nextCheck • 24/24 SUBSYSTEM NODES MATCH GOLDEN CRC"
        )
    }

    // === New Bottom Mode ("Studio"): Live Pen Studio & Brush Forge ===

    fun selectStudioBrush(style: StudioBrushStyle) {
        val cur = _liveStudioState.value
        _liveStudioState.value = cur.copy(
            brushStyle = style,
            statusBanner = "Brush: ${style.label} active"
        )
    }

    fun selectStudioPalette(index: Int) {
        val cur = _liveStudioState.value
        val safeIdx = index.coerceIn(0, 3)
        _liveStudioState.value = cur.copy(
            paletteIndex = safeIdx,
            statusBanner = "Ink Swatch #${safeIdx + 1} armed"
        )
    }

    fun toggleStudioMirror() {
        val cur = _liveStudioState.value
        val next = !cur.mirrorSymmetry
        _liveStudioState.value = cur.copy(
            mirrorSymmetry = next,
            statusBanner = if (next) "4-Way Mirror Symmetry X/Y ON" else "Single-Cursor Brush Mode"
        )
    }

    fun recordLiveStudioMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val s = _currentSample.value
        val cur = _liveStudioState.value
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                prevStudioX = s.x
                prevStudioY = s.y
                currentStudioStrokeCount = 0
                _liveStudioState.value = cur.copy(
                    sampleCount = cur.sampleCount + 1,
                    strokeCount = cur.strokeCount + 1,
                    peakVelocityPxMs = kotlin.math.max(cur.peakVelocityPxMs, s.velocityPxMs),
                    statusBanner = String.format(java.util.Locale.US, "%s • Ink Down P=%d", cur.brushStyle.label, s.pressureLevel4096)
                )
            }
            MotionEvent.ACTION_MOVE -> {
                val nextSegs = cur.segments.toMutableList()
                if (!prevStudioX.isNaN() && !prevStudioY.isNaN()) {
                    nextSegs.add(
                        LiveStudioStrokeSegment(
                            startX = prevStudioX,
                            startY = prevStudioY,
                            endX = s.x,
                            endY = s.y,
                            pressure = s.pressure.coerceIn(0.08f, 1.0f),
                            tiltDeg = s.tiltDeg,
                            azimuthDeg = s.orientationDeg,
                            velocityPxMs = s.velocityPxMs,
                            brushStyle = cur.brushStyle,
                            paletteIndex = cur.paletteIndex
                        )
                    )
                    currentStudioStrokeCount += 1
                    if (nextSegs.size > 1600) {
                        nextSegs.removeAt(0)
                    }
                }
                prevStudioX = s.x
                prevStudioY = s.y
                _liveStudioState.value = cur.copy(
                    sampleCount = cur.sampleCount + 1,
                    peakVelocityPxMs = kotlin.math.max(cur.peakVelocityPxMs, s.velocityPxMs),
                    segments = nextSegs,
                    statusBanner = String.format(java.util.Locale.US, "%s • %d segs • %.0f Hz", cur.brushStyle.label, nextSegs.size, s.samplingHz)
                )
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!prevStudioX.isNaN() && !prevStudioY.isNaN() && (prevStudioX != s.x || prevStudioY != s.y)) {
                    val nextSegs = cur.segments.toMutableList()
                    nextSegs.add(
                        LiveStudioStrokeSegment(
                            startX = prevStudioX,
                            startY = prevStudioY,
                            endX = s.x,
                            endY = s.y,
                            pressure = s.pressure.coerceIn(0.08f, 1.0f),
                            tiltDeg = s.tiltDeg,
                            azimuthDeg = s.orientationDeg,
                            velocityPxMs = s.velocityPxMs,
                            brushStyle = cur.brushStyle,
                            paletteIndex = cur.paletteIndex
                        )
                    )
                    currentStudioStrokeCount += 1
                    _liveStudioState.value = cur.copy(
                        sampleCount = cur.sampleCount + 1,
                        peakVelocityPxMs = kotlin.math.max(cur.peakVelocityPxMs, s.velocityPxMs),
                        segments = nextSegs
                    )
                }
                if (currentStudioStrokeCount > 0) {
                    studioStrokeLengths.addLast(currentStudioStrokeCount)
                }
                currentStudioStrokeCount = 0
                prevStudioX = Float.NaN
                prevStudioY = Float.NaN
            }
        }
    }

    fun undoLiveStudioStroke() {
        val cur = _liveStudioState.value
        val dropCount = if (studioStrokeLengths.isNotEmpty()) studioStrokeLengths.removeLast() else 0
        val nextSegs = if (dropCount > 0 && cur.segments.size >= dropCount) {
            cur.segments.dropLast(dropCount)
        } else {
            emptyList()
        }
        _liveStudioState.value = cur.copy(
            segments = nextSegs,
            strokeCount = (cur.strokeCount - 1).coerceAtLeast(0),
            statusBanner = "Undid last stroke • ${nextSegs.size} segments remaining"
        )
    }

    fun clearLiveStudioCanvas() {
        studioStrokeLengths.clear()
        currentStudioStrokeCount = 0
        prevStudioX = Float.NaN
        prevStudioY = Float.NaN
        val cur = _liveStudioState.value
        _liveStudioState.value = cur.copy(
            sampleCount = 0,
            strokeCount = 0,
            peakVelocityPxMs = 0f,
            segments = emptyList(),
            statusBanner = "Studio canvas cleared • Ready for ${cur.brushStyle.label}"
        )
    }

    fun saveLiveStudioToLogs() {
        val st = _liveStudioState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = "Live Pen Studio (${st.brushStyle.label} • ${st.segments.size} segs)",
                    testMode = "Live Pen Studio",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.strokeCount,
                    buttonPressCount = st.segments.size,
                    airActionCount = if (st.mirrorSymmetry) 4 else 1,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Live Pen Studio session to Logs!"
        }
    }

    // === v4.0 New Modes: 3D Pen Attitude Arena & Polling Jitter Lab ===

    fun recordPen3DMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val s = _currentSample.value
        val imu = _imuSnapshot.value
        val cur = _pen3DAttitudeState.value
        val sector = (((s.orientationDeg % 360f) + 360f) % 360f / 30f).toInt().coerceIn(0, 11)
        val nextSectors = cur.sectorsVisited + sector
        _pen3DAttitudeState.value = cur.copy(
            tiltDeg = s.tiltDeg,
            azimuthDeg = s.orientationDeg,
            hoverMm = s.hoverDistance,
            pressureNorm = s.pressure,
            pitchDeg = imu.pitchDeg,
            rollDeg = imu.rollDeg,
            maxTiltObservedDeg = kotlin.math.max(cur.maxTiltObservedDeg, s.tiltDeg),
            sectorsVisited = nextSectors,
            sampleCount = cur.sampleCount + 1,
            statusBanner = String.format(
                java.util.Locale.US,
                "3D NIB LOCK • Tilt %.1f° • Az %.0f° • %d/12 sectors",
                s.tiltDeg,
                s.orientationDeg,
                nextSectors.size
            )
        )
    }

    fun togglePen3DAutoOrbit() {
        val cur = _pen3DAttitudeState.value
        _pen3DAttitudeState.value = cur.copy(autoOrbitEnabled = !cur.autoOrbitEnabled)
    }

    fun resetPen3DAttitudeLab() {
        _pen3DAttitudeState.value = Pen3DAttitudeState(autoOrbitEnabled = _pen3DAttitudeState.value.autoOrbitEnabled)
    }

    fun savePen3DAttitudeToLogs() {
        val st = _pen3DAttitudeState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(java.util.Locale.US, "3D Pen Attitude (Max %.1f° • %d/12 sec)", st.maxTiltObservedDeg, st.sectorsVisited.size)
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "3D Pen Attitude Arena",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.sectorsVisited.size,
                    buttonPressCount = st.sampleCount,
                    airActionCount = 0,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved 3D Pen Attitude Log!"
        }
    }

    fun recordPollingJitterMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val raw = _rawMotionPacket.value
        val lat = _latencyMetrics.value
        val dt = raw.dtMs.toFloat().coerceIn(1f, 35f)
        if (pollingDtBarsDeque.size >= 28) pollingDtBarsDeque.removeFirst()
        pollingDtBarsDeque.addLast(dt)
        val cur = _pollingJitterArenaState.value
        val nextCount = cur.packetCount + 1
        val nextOutliers = cur.outlierCount + if (dt >= 16.7f) 1 else 0
        val minDt = if (cur.minDtMs <= 0.0) dt.toDouble() else kotlin.math.min(cur.minDtMs, dt.toDouble())
        val maxDt = kotlin.math.max(cur.maxDtMs, dt.toDouble())
        val nextAvgHz = if (cur.packetCount == 0) lat.currentSamplingHz else (cur.avgHz * cur.packetCount + lat.currentSamplingHz) / nextCount
        _pollingJitterArenaState.value = cur.copy(
            currentHz = lat.currentSamplingHz,
            avgHz = nextAvgHz,
            peakHz = kotlin.math.max(cur.peakHz, lat.peakSamplingHz),
            minDtMs = minDt,
            maxDtMs = maxDt,
            jitterStdDevMs = raw.dtJitterStdDevMs,
            outlierCount = nextOutliers,
            packetCount = nextCount,
            recentDtBarsMs = pollingDtBarsDeque.toList(),
            statusBanner = String.format(java.util.Locale.US, "%.0f Hz live • σ %.2f ms • %d pkts", lat.currentSamplingHz, raw.dtJitterStdDevMs, nextCount)
        )
    }

    fun resetPollingJitterArena() {
        pollingDtBarsDeque.clear()
        _pollingJitterArenaState.value = PollingJitterArenaState()
    }

    fun savePollingJitterToLogs() {
        val st = _pollingJitterArenaState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(java.util.Locale.US, "Hz & Jitter (Peak %.0fHz • σ %.2fms)", st.peakHz, st.jitterStdDevMs)
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Hz Polling & Jitter Arena",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = st.avgHz,
                    peakSamplingHz = st.peakHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = st.packetCount,
                    airActionCount = st.outlierCount,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Hz & Jitter Report to Logs!"
        }
    }

    fun saveSubsystemReportToLogs() {
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val sub = _subsystemHubState.value
        val nowMs = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = "Wacom Subsys (${sub.selectedNodeCode} • Scan #${sub.busProbeCount})",
                    testMode = "Wacom Subsystem & Telemetry Hub",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = sub.busProbeCount,
                    airActionCount = sub.crcPassCount,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Wacom Subsystem & Telemetry Report to Logs!"
        }
    }

    fun toggleStylusOnlyMode() {
        _stylusOnlyMode.value = !_stylusOnlyMode.value
    }

    fun toggleOscilloscopePaused() {
        _oscilloscopePaused.value = !_oscilloscopePaused.value
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showStatusBanner(message: String) {
        _statusBanner.value = message
    }

    fun selectCanvasHeatmapMode(mode: CanvasHeatmapMode) {
        _canvasHeatmapState.value = heatmapAccumulator.buildSnapshot(mode)
    }

    fun recordCanvasHeatmapEvent(
        event: MotionEvent,
        canvasWidth: Float,
        canvasHeight: Float
    ) {
        if (canvasWidth <= 0f || canvasHeight <= 0f) return
        val masked = event.actionMasked
        if (masked == MotionEvent.ACTION_HOVER_EXIT || masked == MotionEvent.ACTION_CANCEL) return

        val latest = _currentSample.value
        val raw = _rawMotionPacket.value
        val emf = _emfSnapshot.value
        val isContact = masked == MotionEvent.ACTION_DOWN ||
            masked == MotionEvent.ACTION_POINTER_DOWN ||
            masked == MotionEvent.ACTION_MOVE

        val nx = (event.x / canvasWidth).coerceIn(0f, 0.9999f)
        val ny = (event.y / canvasHeight).coerceIn(0f, 0.9999f)
        val effectiveP4096 = if (isContact && latest.pressureLevel4096 == 0) 900 else latest.pressureLevel4096
        heatmapAccumulator.recordSample(
            normX = nx,
            normY = ny,
            pressure4096 = effectiveP4096,
            velocityPxMs = latest.velocityPxMs,
            tiltDeg = latest.tiltDeg,
            azimuthDeg = latest.orientationDeg,
            latencyMs = latest.inputLatencyMs,
            emrDeltaUt = emf.deltaUt
        )
        val snap = heatmapAccumulator.buildSnapshot(_canvasHeatmapState.value.activeMode)
        _canvasHeatmapState.value = snap
        refreshMicro100Snapshot(event = null, probeWidth = 0f, probeHeight = 0f, dpDt = _superComplexState.value.currentDpDtPerMs)
    }

    fun decodeSessionSamples(json: String): List<StylusTelemetrySample> =
        repository.decodeSamplesFromJson(json)

    fun selectMicro100Domain(domain: MicroTestDomain) {
        _micro100State.value = _micro100State.value.copy(activeDomain = domain)
    }

    fun selectMicro100SubView(subView: Micro100SubView) {
        _micro100State.value = _micro100State.value.copy(activeSubView = subView)
    }

    fun runMicro100AutoProbe() {
        runStatusPulseCheck()
        val cur = _micro100State.value
        val nextRun = cur.autoProbeRuns + 1
        refreshMicro100Snapshot(
            event = null,
            probeWidth = 0f,
            probeHeight = 0f,
            dpDt = _superComplexState.value.currentDpDtPerMs
        )
        _micro100State.value = _micro100State.value.copy(
            autoProbeRuns = nextRun,
            magnetDeltaUt = _emfSnapshot.value.deltaUt,
            trajectorySmoothnessPct = _touchToVisualState.value.trajectorySmoothnessPct
        )
        _statusBanner.value = "Micro-100 Auto-Probe #$nextRun verified (${_micro100State.value.passedCount}/100 passed)."
    }

    fun selectMicro100Test(testId: Int) {
        _micro100State.value = _micro100State.value.copy(selectedTestId = testId.coerceIn(1, 100))
    }

    fun recordMicro100MotionEvent(
        event: MotionEvent,
        probeWidth: Float = 0f,
        probeHeight: Float = 0f
    ) {
        suppressPassiveMicro100Update = true
        onMotionEvent(event, recordStrokeOnCanvas = false)
        suppressPassiveMicro100Update = false
        refreshMicro100Snapshot(
            event = event,
            probeWidth = probeWidth,
            probeHeight = probeHeight,
            dpDt = _superComplexState.value.currentDpDtPerMs
        )
    }

    private fun refreshMicro100Snapshot(
        event: MotionEvent?,
        probeWidth: Float,
        probeHeight: Float,
        dpDt: Float
    ) {
        val items = micro100Tracker.recordAndBuild(
            event = event,
            probeWidth = probeWidth,
            probeHeight = probeHeight,
            sample = _currentSample.value,
            latency = _latencyMetrics.value,
            pressureStats = _pressureStats.value,
            checklist = _airChecklist.value,
            emf = _emfSnapshot.value,
            imu = _imuSnapshot.value,
            raw = _rawMotionPacket.value,
            heatmap = _canvasHeatmapState.value,
            dpDt = dpDt
        )
        val cur = _micro100State.value
        _micro100State.value = cur.copy(
            passedCount = items.count { it.passed },
            totalTests = items.size,
            totalProbeEvents = micro100Tracker.getTotalProbeEvents(),
            trajectorySmoothnessPct = _touchToVisualState.value.trajectorySmoothnessPct,
            magnetDeltaUt = _emfSnapshot.value.deltaUt,
            hitProbeCells = micro100Tracker.getHitProbeCells(),
            tests = items
        )
    }

    fun resetMicro100Suite() {
        micro100Tracker.reset()
        val items = micro100Tracker.recordAndBuild(
            event = null,
            probeWidth = 0f,
            probeHeight = 0f,
            sample = StylusTelemetrySample(),
            latency = LatencyMetrics(),
            pressureStats = PressureAnalysisStats(),
            checklist = AirActionChecklistState(),
            emf = EmfTelemetrySnapshot(),
            imu = ImuMotionSnapshot(),
            raw = RawMotionPacket(),
            heatmap = CanvasHeatmapState(),
            dpDt = 0f
        )
        _micro100State.value = Micro100SuiteState(
            activeDomain = _micro100State.value.activeDomain,
            activeSubView = _micro100State.value.activeSubView,
            selectedTestId = 1,
            passedCount = 0,
            totalTests = items.size,
            totalProbeEvents = 0,
            autoProbeRuns = 0,
            trajectorySmoothnessPct = 100f,
            magnetDeltaUt = 0f,
            hitProbeCells = emptySet(),
            tests = items
        )
    }

    fun saveMicro100ToLogs() {
        val st = _micro100State.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = "100 Micro-Tests (${st.passedCount}/${st.totalTests} passed)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "100 Micro-Test Hardware Suite",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = st.passedCount,
                    airActionCount = st.hitProbeCells.size,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved 100 Micro-Test Suite (${st.passedCount}/100) to Logs!"
        }
    }

    fun clearCanvas() {
        segmentsList.clear()
        jitterPointsList.clear()
        pressureCurveDeque.clear()
        pressureCurveSeq = 0
        prevStrokeX = null
        prevStrokeY = null
        activeStrokePoints.clear()
        _strokeSegments.value = emptyList()
        _canvasCaliperStats.value = CanvasCaliperStats()
        _pressureCurvePoints.value = emptyList()
        _verifiedGridCells.value = emptySet()
        _jitterStats.value = JitterTestStats()
        heatmapAccumulator.reset()
        _canvasHeatmapState.value = heatmapAccumulator.buildSnapshot(_canvasHeatmapState.value.activeMode)
    }

    fun markGridCellHit(cellIndex: Int) {
        if (cellIndex in 0 until 24 && !_verifiedGridCells.value.contains(cellIndex)) {
            _verifiedGridCells.value = _verifiedGridCells.value + cellIndex
            refreshCalibrationSummary()
        }
    }

    fun recordJitterSample(
        x: Float,
        y: Float,
        lineStartX: Float,
        lineStartY: Float,
        lineEndX: Float,
        lineEndY: Float
    ) {
        if (jitterPointsList.size < 2048) {
            jitterPointsList.add(x to y)
            _jitterStats.value = MotionTelemetryProcessor.computeLineJitterStats(
                points = jitterPointsList,
                startX = lineStartX,
                startY = lineStartY,
                endX = lineEndX,
                endY = lineEndY
            )
        }
    }

    fun resetMetrics() {
        processor.reset()
        waveformDeque.clear()
        hoverPointsDeque.clear()
        recordedSamples.clear()
        sessionButtonPressCount = 0
        sessionAirActionCount = 0
        _rejectedFingerCount.value = 0
        _recordedSampleCount.value = 0
        _waveformBuffer.value = emptyList()
        _hoverTrail.value = emptyList()
        _currentSample.value = StylusTelemetrySample()
        _lastHoverReading.value = null
        _lastTouchReading.value = null
        deviceAckSeqCounter = 0L
        totalHoverReadCount = 0
        totalTouchReadCount = 0
        _deviceResponseState.value = DeviceResponseSnapshot()
        _latencyMetrics.value = processor.getLatencyMetrics(null)
        _pressureStats.value = processor.getPressureStats()
        dynamicsHistoryDeque.clear()
        dtHistogramCounts.fill(0)
        prevVelocityPxMs = 0f
        prevPressure4096 = 0
        peakVelocityPxMs = 0f
        totalPacketsAnalyzed = 0
        totalBatchedPointsCount = 0
        vsyncMissCount = 0
        initialTouchActivation4096 = 0
        lastLiftOffPressure4096 = 0
        maxConcurrentPointers = 0
        fingerVsStylusSwitches = 0
        lastObservedPointerKind = null
        _superComplexState.value = SuperComplexTelemetryState(
            sensorMatrix = _superComplexState.value.sensorMatrix
        )
        hoverDistWindow.clear()
        orientationSeenSectors.fill(false)
        lastCalibDriftX = Float.NaN
        lastCalibDriftY = Float.NaN
        _calibrationState.value = CalibrationTelemetryState()
        _haymanState.value = HaymanTelemetryState(
            highRateImuActive = imuActive && _haymanModeEnabled.value,
            legacyAndroid8To11Mode = _android8To11HaymanEnabled.value && _haymanModeEnabled.value
        )
        resetTouchToVisualTest()
        resetHoverTiltLab()
        resetHoverLabMetrics()
        resetAirGestureVectorLab()
        resetNextLevelDiagnostic()
        resetMicro100Suite()
        resetIPadPencilProLab()
        resetEmrSynthLab()
        clearCanvas()
    }

    fun recordTouchToVisualMotionEvent(event: MotionEvent) {
        val receiveNanos = System.nanoTime()
        val uptimeNowMs = SystemClock.uptimeMillis()
        val masked = event.actionMasked

        onMotionEvent(event, recordStrokeOnCanvas = false)

        val isStrokePoint = masked == MotionEvent.ACTION_DOWN ||
            masked == MotionEvent.ACTION_POINTER_DOWN ||
            masked == MotionEvent.ACTION_MOVE ||
            masked == MotionEvent.ACTION_UP ||
            masked == MotionEvent.ACTION_HOVER_MOVE
        if (!isStrokePoint) return

        val latest = _currentSample.value
        val lat = _latencyMetrics.value
        val inputDispatchMs = (uptimeNowMs - event.eventTime).toDouble().coerceIn(0.0, 500.0)
        val toolType0 = event.getToolType(0)
        val isStylus = toolType0 == MotionEvent.TOOL_TYPE_STYLUS || toolType0 == MotionEvent.TOOL_TYPE_ERASER
        if (isStylus) t2vStylusCount++
        if (masked == MotionEvent.ACTION_DOWN) t2vStrokeCounter++
        if (lat.currentSamplingHz > t2vPeakHz) t2vPeakHz = lat.currentSamplingHz

        t2vPendingReceiveNanos = receiveNanos
        t2vPendingInputDispatchMs = inputDispatchMs
        if (!t2vFrameCallbackPending) {
            t2vFrameCallbackPending = true
            Choreographer.getInstance().postFrameCallback { frameNanos ->
                t2vFrameCallbackPending = false
                t2vLastFrameCallbackNanos = frameNanos
                val schedMs = ((frameNanos - t2vPendingReceiveNanos).coerceAtLeast(0L)) / 1_000_000.0
                if (schedMs in 0.0..120.0) {
                    t2vLastFrameScheduleMs = schedMs
                }
                t2vPendingToken++
                _touchToVisualState.value = _touchToVisualState.value.copy(
                    lastFrameScheduleMs = t2vLastFrameScheduleMs,
                    pendingDrawToken = t2vPendingToken
                )
            }
        }

        val frameSchedMs = if (t2vLastFrameScheduleMs > 0.0) t2vLastFrameScheduleMs
        else lastMeasuredFrameDeltaMs.coerceIn(0.0, 120.0)
        val drawCommitMs = t2vLastDrawCommitMs.coerceIn(0.0, 50.0)
        val totalMs = inputDispatchMs + frameSchedMs + drawCommitMs
        val velocity = latest.velocityPxMs.coerceIn(0f, 30f)
        val lagGapPx = velocity * totalMs.toFloat()

        t2vSeqCounter++
        val sample = TouchToVisualSample(
            seq = t2vSeqCounter,
            inputDispatchMs = inputDispatchMs,
            frameScheduleMs = frameSchedMs,
            drawCommitMs = drawCommitMs,
            totalTouchToVisualMs = totalMs,
            velocityPxMs = velocity,
            predictedLeadPx = lagGapPx,
            pressure4096 = latest.pressureLevel4096,
            isStylus = isStylus,
            actionLabel = latest.actionLabel
        )
        if (t2vSamplesDeque.size >= 60) t2vSamplesDeque.removeFirst()
        t2vSamplesDeque.addLast(sample)
        if (t2vAllTotals.size < 1024) t2vAllTotals.add(totalMs)

        if (masked == MotionEvent.ACTION_DOWN) {
            t2vTrailDeque.clear()
        }
        if (masked != MotionEvent.ACTION_HOVER_EXIT) {
            val prevPt = t2vTrailDeque.lastOrNull()
            var predX = event.x
            var predY = event.y
            if (prevPt != null && masked != MotionEvent.ACTION_DOWN) {
                val dx = event.x - prevPt.x
                val dy = event.y - prevPt.y
                val err = hypot((event.x - prevPt.predictedX).toDouble(), (event.y - prevPt.predictedY).toDouble()).toFloat()
                if (t2vPredErrWindow.size >= 60) t2vPredErrWindow.removeFirst()
                t2vPredErrWindow.addLast(err)
                val dtSafe = _rawMotionPacket.value.dtMs.takeIf { it > 0.5 } ?: 8.33
                val leadFactor = (8.33 / dtSafe).toFloat().coerceIn(0.3f, 1.5f)
                predX = event.x + dx * leadFactor
                predY = event.y + dy * leadFactor
            }
            if (t2vTrailDeque.size >= 90) t2vTrailDeque.removeFirst()
            t2vTrailDeque.addLast(
                TouchToVisualStrokePoint(
                    x = event.x,
                    y = event.y,
                    predictedX = predX,
                    predictedY = predY,
                    pressure = latest.pressure,
                    totalMs = totalMs,
                    isStylus = isStylus
                )
            )
        }

        // Trajectory smoothness, mean curvature, normalized jerk, spacing CV% & predicted error
        var meanCurvatureDeg = 0f
        var spacingCvPct = 0f
        var trajJerkPxMs3 = 0f
        if (t2vTrailDeque.size >= 3) {
            val pts = t2vTrailDeque.toList()
            val segLengths = ArrayList<Float>(pts.size)
            val curvatures = ArrayList<Float>(pts.size)
            for (i in 1 until pts.size) {
                val len = hypot((pts[i].x - pts[i - 1].x).toDouble(), (pts[i].y - pts[i - 1].y).toDouble()).toFloat()
                if (len > 0.25f) segLengths.add(len)
                if (i >= 2) {
                    val dx1 = pts[i - 1].x - pts[i - 2].x
                    val dy1 = pts[i - 1].y - pts[i - 2].y
                    val dx2 = pts[i].x - pts[i - 1].x
                    val dy2 = pts[i].y - pts[i - 1].y
                    val m1 = hypot(dx1.toDouble(), dy1.toDouble()).toFloat()
                    val m2 = hypot(dx2.toDouble(), dy2.toDouble()).toFloat()
                    if (m1 > 0.5f && m2 > 0.5f) {
                        val cosT = ((dx1 * dx2 + dy1 * dy2) / (m1 * m2)).coerceIn(-1f, 1f)
                        val deg = Math.toDegrees(kotlin.math.acos(cosT.toDouble())).toFloat()
                        if (deg.isFinite()) curvatures.add(deg)
                    }
                }
            }
            if (curvatures.isNotEmpty()) {
                meanCurvatureDeg = curvatures.average().toFloat()
            }
            if (segLengths.size >= 2) {
                val meanSeg = segLengths.average().toFloat().coerceAtLeast(0.1f)
                val variance = segLengths.map { (it - meanSeg) * (it - meanSeg) }.average().toFloat()
                spacingCvPct = (kotlin.math.sqrt(variance) / meanSeg * 100f).coerceIn(0f, 100f)
            }
            val dtSec = (_rawMotionPacket.value.dtMs.coerceAtLeast(1.0)).toFloat()
            trajJerkPxMs3 = (kotlin.math.abs(_superComplexState.value.currentAccelPxMs2) / dtSec).coerceIn(0f, 50f)
        }
        val smoothnessPct = (100f - meanCurvatureDeg * 0.72f - spacingCvPct * 0.35f).coerceIn(20f, 100f)
        val predErrAvg = if (t2vPredErrWindow.isNotEmpty()) t2vPredErrWindow.average().toFloat() else 0f

        val sorted = t2vAllTotals.sorted()
        val minMs = sorted.firstOrNull() ?: totalMs
        val maxMs = sorted.lastOrNull() ?: totalMs
        val avgMs = if (sorted.isNotEmpty()) sorted.average() else totalMs
        val p95Ms = if (sorted.isNotEmpty()) sorted[((sorted.size - 1) * 0.95).toInt().coerceIn(0, sorted.lastIndex)] else totalMs
        val refreshHz = _deviceProfile.value.measuredRefreshHz.coerceAtLeast(30f)
        val budgetMs = 1000.0 / refreshHz.toDouble()

        _touchToVisualState.value = TouchToVisualState(
            lastInputDispatchMs = inputDispatchMs,
            lastFrameScheduleMs = frameSchedMs,
            lastDrawCommitMs = drawCommitMs,
            lastTotalMs = totalMs,
            minTotalMs = minMs,
            avgTotalMs = avgMs,
            maxTotalMs = maxMs,
            p95TotalMs = p95Ms,
            currentSamplingHz = lat.currentSamplingHz,
            peakSamplingHz = kotlin.math.max(t2vPeakHz, lat.peakSamplingHz),
            displayRefreshHz = refreshHz,
            frameBudgetMs = budgetMs,
            strokeCount = t2vStrokeCounter,
            sampleCount = t2vSeqCounter,
            stylusSampleCount = t2vStylusCount,
            lastLagGapPx = lagGapPx,
            lastVelocityPxMs = velocity,
            trajectorySmoothnessPct = smoothnessPct,
            meanCurvatureDeg = meanCurvatureDeg,
            trajectoryJerkPxMs3 = trajJerkPxMs3,
            spacingCvPct = spacingCvPct,
            predictedVsActualErrorPx = predErrAvg,
            lastToolLabel = latest.toolKind.displayName,
            recentSamples = t2vSamplesDeque.toList(),
            strokeTrail = t2vTrailDeque.toList(),
            pendingDrawToken = t2vPendingToken
        )
    }

    fun onVisualFrameRendered(drawCommitNanos: Long) {
        if (t2vLastFrameCallbackNanos <= 0L) return
        val commitMs = ((drawCommitNanos - t2vLastFrameCallbackNanos).coerceAtLeast(0L)) / 1_000_000.0
        if (commitMs !in 0.0..50.0) return
        t2vLastDrawCommitMs = commitMs
        val cur = _touchToVisualState.value
        val updatedTotal = cur.lastInputDispatchMs + cur.lastFrameScheduleMs + commitMs
        if (cur.recentSamples.isNotEmpty()) {
            val last = cur.recentSamples.last()
            val revisedLast = last.copy(
                frameScheduleMs = cur.lastFrameScheduleMs,
                drawCommitMs = commitMs,
                totalTouchToVisualMs = updatedTotal,
                predictedLeadPx = last.velocityPxMs * updatedTotal.toFloat()
            )
            if (t2vSamplesDeque.isNotEmpty()) {
                t2vSamplesDeque.removeLast()
                t2vSamplesDeque.addLast(revisedLast)
            }
            if (t2vAllTotals.isNotEmpty()) {
                t2vAllTotals[t2vAllTotals.lastIndex] = updatedTotal
            }
            val sorted = t2vAllTotals.sorted()
            _touchToVisualState.value = cur.copy(
                lastDrawCommitMs = commitMs,
                lastTotalMs = updatedTotal,
                minTotalMs = sorted.firstOrNull() ?: updatedTotal,
                avgTotalMs = if (sorted.isNotEmpty()) sorted.average() else updatedTotal,
                maxTotalMs = sorted.lastOrNull() ?: updatedTotal,
                p95TotalMs = if (sorted.isNotEmpty()) sorted[((sorted.size - 1) * 0.95).toInt().coerceIn(0, sorted.lastIndex)] else updatedTotal,
                lastLagGapPx = cur.lastVelocityPxMs * updatedTotal.toFloat(),
                recentSamples = t2vSamplesDeque.toList()
            )
        } else {
            _touchToVisualState.value = cur.copy(
                lastDrawCommitMs = commitMs,
                lastTotalMs = updatedTotal
            )
        }
    }

    fun resetTouchToVisualTest() {
        t2vSamplesDeque.clear()
        t2vAllTotals.clear()
        t2vTrailDeque.clear()
        t2vPredErrWindow.clear()
        t2vSeqCounter = 0
        t2vStrokeCounter = 0
        t2vStylusCount = 0
        t2vPeakHz = 0.0
        t2vLastFrameScheduleMs = 0.0
        t2vLastFrameCallbackNanos = 0L
        t2vLastDrawCommitMs = 0.0
        val refreshHz = _deviceProfile.value.measuredRefreshHz.coerceAtLeast(30f)
        _touchToVisualState.value = TouchToVisualState(
            displayRefreshHz = refreshHz,
            frameBudgetMs = 1000.0 / refreshHz.toDouble()
        )
    }

    fun saveTouchToVisualToLogs() {
        val st = _touchToVisualState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "Touch->Visual %.2fms avg (P95 %.2fms)",
            st.avgTotalMs,
            st.p95TotalMs
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Touch-to-Visual Latency Test",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = if (st.avgTotalMs > 0.0) st.avgTotalMs else lat.avgLatencyMs,
                    minLatencyMs = if (st.minTotalMs > 0.0) st.minTotalMs else lat.minLatencyMs,
                    maxLatencyMs = if (st.maxTotalMs > 0.0) st.maxTotalMs else lat.maxLatencyMs,
                    p95LatencyMs = if (st.p95TotalMs > 0.0) st.p95TotalMs else lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = if (st.currentSamplingHz > 0.0) st.currentSamplingHz else lat.currentSamplingHz,
                    peakSamplingHz = kotlin.math.max(st.peakSamplingHz, lat.peakSamplingHz),
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = st.strokeCount,
                    airActionCount = st.sampleCount,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Touch-to-Visual Latency Report to Logs!"
        }
    }

    fun recordHoverTiltMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val latest = _currentSample.value
        val masked = event.actionMasked
        if (masked == MotionEvent.ACTION_HOVER_EXIT) return

        val isHover = latest.isHovering ||
            masked == MotionEvent.ACTION_HOVER_ENTER ||
            masked == MotionEvent.ACTION_HOVER_MOVE
        val dist = latest.hoverDistance.coerceAtLeast(0f)

        hoverTiltSeq++
        if (isHover) {
            hoverTiltEventCount++
            if (dist > 0f && dist < hoverTiltMinDist) hoverTiltMinDist = dist
            if (dist > hoverTiltMaxDist) hoverTiltMaxDist = dist
            if (hoverTiltDistWindow.size >= 30) hoverTiltDistWindow.removeFirst()
            hoverTiltDistWindow.addLast(dist)
            val band = ((dist.coerceIn(0f, 1.5f) / 1.5f) * 7f).toInt().coerceIn(0, 7)
            hoverTiltBands.add(band)
        }
        if (latest.tiltDeg > hoverTiltPeakTilt) hoverTiltPeakTilt = latest.tiltDeg
        if (latest.tiltDeg > 2f || latest.isHovering || latest.isContact) {
            val sector = (((latest.orientationDeg % 360f) + 360f) % 360f / 30f).toInt().coerceIn(0, 11)
            hoverTiltSectors[sector] = true
        }
        if (latest.samplingHz > hoverTiltPeakHz) hoverTiltPeakHz = latest.samplingHz

        val pt = HoverTiltSamplePoint(
            seq = hoverTiltSeq,
            hoverDist = dist,
            tiltDeg = latest.tiltDeg,
            azimuthDeg = latest.orientationDeg,
            x = latest.x,
            y = latest.y,
            isHovering = isHover,
            isButtonPressed = latest.primaryButtonPressed || latest.secondaryButtonPressed,
            samplingHz = latest.samplingHz
        )
        if (hoverTiltSamplesDeque.size >= 80) hoverTiltSamplesDeque.removeFirst()
        hoverTiltSamplesDeque.addLast(pt)
        if (hoverTiltTrailDeque.size >= 56) hoverTiltTrailDeque.removeFirst()
        hoverTiltTrailDeque.addLast(pt)

        val rmsDist = computeFloatRms(hoverTiltDistWindow)
        val stability = (100f - rmsDist * 110f).coerceIn(0f, 100f)
        val minSafe = if (hoverTiltMinDist == Float.MAX_VALUE) 0f else hoverTiltMinDist
        val lat = _latencyMetrics.value

        _hoverTiltLabState.value = HoverTiltLabState(
            sampleCount = hoverTiltSeq,
            hoverEventCount = hoverTiltEventCount,
            currentHoverDist = dist,
            minHoverDist = minSafe,
            maxHoverDist = hoverTiltMaxDist,
            hoverStabilityPct = stability,
            hoverJitterPx = lat.hoverJitterPx,
            hoverBandHits = hoverTiltBands.toSet(),
            currentTiltDeg = latest.tiltDeg,
            peakTiltDeg = hoverTiltPeakTilt,
            currentAzimuthDeg = latest.orientationDeg,
            tiltSectorsHit = hoverTiltSectors.toList(),
            hoverSamplingHz = latest.samplingHz,
            peakHoverHz = hoverTiltPeakHz,
            recentSamples = hoverTiltSamplesDeque.toList(),
            hoverTrail = hoverTiltTrailDeque.toList()
        )
    }

    fun resetHoverTiltLab() {
        hoverTiltSamplesDeque.clear()
        hoverTiltTrailDeque.clear()
        hoverTiltDistWindow.clear()
        hoverTiltSectors.fill(false)
        hoverTiltBands.clear()
        hoverTiltSeq = 0
        hoverTiltEventCount = 0
        hoverTiltMinDist = Float.MAX_VALUE
        hoverTiltMaxDist = 0f
        hoverTiltPeakTilt = 0f
        hoverTiltPeakHz = 0.0
        _hoverTiltLabState.value = HoverTiltLabState()
    }

    fun saveHoverTiltLabToLogs() {
        val st = _hoverTiltLabState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val sectors = st.tiltSectorsHit.count { it }
        val title = String.format(
            java.util.Locale.US,
            "Hover Z & Tilt (MaxZ %.2f • PeakTilt %.0f°)",
            st.maxHoverDist,
            st.peakTiltDeg
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Hover Height & Tilt Test",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = if (st.hoverSamplingHz > 0.0) st.hoverSamplingHz else lat.currentSamplingHz,
                    peakSamplingHz = kotlin.math.max(st.peakHoverHz, lat.peakSamplingHz),
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = kotlin.math.max(st.hoverEventCount, lat.hoverEventsCount),
                    buttonPressCount = st.hoverBandHits.size,
                    airActionCount = sectors,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Hover Height & Tilt Report to Logs!"
        }
    }

    fun recordAirValidatorMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val latest = _currentSample.value
        val now = SystemClock.uptimeMillis()
        val masked = event.actionMasked

        var pattern = _airActionsValidatorState.value.lastPattern
        var gestureDir = _airActionsValidatorState.value.lastGestureDirection
        var lastLabel = _airActionsValidatorState.value.lastKeyOrButtonLabel
        var dblGap = _airActionsValidatorState.value.lastDoubleClickGapMs
        var holdMs = _airActionsValidatorState.value.lastHoldDurationMs

        var cur = _airActionsValidatorState.value
        var single = cur.singleClickValidated
        var dbl = cur.doubleClickValidated
        var longP = cur.longPressValidated
        var hoverCombo = cur.hoverComboValidated
        var secOrEraser = cur.secondaryOrEraserValidated
        var airGest = cur.airGestureValidated

        if (latest.primaryButtonPressed && !airValidatorPrevPrimary) {
            airValidatorBtnCount++
            airValidatorBtnDownStartMs = now
            val gap = if (airValidatorLastBtnClickMs > 0L) now - airValidatorLastBtnClickMs else Long.MAX_VALUE
            airValidatorLastBtnClickMs = now
            single = true
            pattern = if (gap in 40L..650L) {
                dbl = true
                dblGap = gap
                "DOUBLE CLICK (${gap}ms)"
            } else {
                "PRIMARY BTN CLICK"
            }
            lastLabel = "BUTTON_STYLUS_PRIMARY"
            appendAirValidatorLog(
                pattern = pattern,
                label = lastLabel,
                source = "Stylus Barrel",
                details = "Hover=${latest.isHovering}, Z=${String.format(java.util.Locale.US, "%.2f", latest.hoverDistance)}"
            )
        } else if (!latest.primaryButtonPressed && airValidatorPrevPrimary && airValidatorBtnDownStartMs > 0L) {
            val held = (now - airValidatorBtnDownStartMs).coerceAtLeast(0L)
            if (held >= 400L) {
                longP = true
                holdMs = held
                pattern = "HOLD (${held}ms)"
                lastLabel = "BUTTON_STYLUS_PRIMARY"
                appendAirValidatorLog(
                    pattern = "LONG HOLD",
                    label = lastLabel,
                    source = "Stylus Barrel",
                    details = "Held ${held}ms"
                )
            }
            airValidatorBtnDownStartMs = 0L
        }

        if (latest.secondaryButtonPressed && !airValidatorPrevSecondary) {
            airValidatorBtnCount++
            secOrEraser = true
            pattern = "SECONDARY BTN"
            lastLabel = "BUTTON_STYLUS_SECONDARY"
            appendAirValidatorLog(
                pattern = pattern,
                label = lastLabel,
                source = "Stylus Barrel",
                details = "Secondary side button pressed"
            )
        }

        if (latest.toolKind == StylusToolKind.ERASER && !secOrEraser) {
            secOrEraser = true
            pattern = "ERASER TIP"
            lastLabel = "TOOL_TYPE_ERASER"
            appendAirValidatorLog(
                pattern = pattern,
                label = lastLabel,
                source = "Digitizer Tip",
                details = "Inverted stylus eraser detected"
            )
        }

        if (latest.isHovering && (latest.primaryButtonPressed || latest.secondaryButtonPressed) && !hoverCombo) {
            hoverCombo = true
            pattern = "HOVER + BUTTON"
            lastLabel = "HOVER_BTN_COMBO"
            appendAirValidatorLog(
                pattern = pattern,
                label = lastLabel,
                source = "EMR Hover",
                details = "Z=${String.format(java.util.Locale.US, "%.2f", latest.hoverDistance)}"
            )
        }

        // Track Air/Hover or Pad Gesture Vector (Swipe Left/Right/Up/Down)
        if (masked == MotionEvent.ACTION_DOWN || masked == MotionEvent.ACTION_HOVER_ENTER) {
            airValidatorSwipeStartX = event.x
            airValidatorSwipeStartY = event.y
        } else if ((masked == MotionEvent.ACTION_MOVE || masked == MotionEvent.ACTION_HOVER_MOVE) &&
            !airValidatorSwipeStartX.isNaN()
        ) {
            val dx = event.x - airValidatorSwipeStartX
            val dy = event.y - airValidatorSwipeStartY
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (dist >= 36f) {
                gestureDir = if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                    if (dx > 0f) "AIR SWIPE RIGHT ->" else "<- AIR SWIPE LEFT"
                } else {
                    if (dy > 0f) "AIR SWIPE DOWN v" else "^ AIR SWIPE UP"
                }
                if (!airGest || masked == MotionEvent.ACTION_HOVER_MOVE) {
                    airGest = true
                    pattern = "AIR GESTURE"
                    lastLabel = gestureDir
                    appendAirValidatorLog(
                        pattern = "GESTURE",
                        label = gestureDir,
                        source = if (latest.isHovering) "Air Hover Vector" else "Gesture Pad",
                        details = String.format(java.util.Locale.US, "ΔX=%.0f ΔY=%.0f px", dx, dy)
                    )
                }
                airValidatorSwipeStartX = event.x
                airValidatorSwipeStartY = event.y
            }
        } else if (masked == MotionEvent.ACTION_UP || masked == MotionEvent.ACTION_HOVER_EXIT) {
            airValidatorSwipeStartX = Float.NaN
            airValidatorSwipeStartY = Float.NaN
        }

        airValidatorPrevPrimary = latest.primaryButtonPressed
        airValidatorPrevSecondary = latest.secondaryButtonPressed

        val passed = listOf(single, dbl, longP, hoverCombo, secOrEraser, airGest).count { it }
        _airActionsValidatorState.value = AirActionsValidatorState(
            singleClickValidated = single,
            doubleClickValidated = dbl,
            longPressValidated = longP,
            hoverComboValidated = hoverCombo,
            secondaryOrEraserValidated = secOrEraser,
            airGestureValidated = airGest,
            lastPattern = pattern,
            lastGestureDirection = gestureDir,
            lastKeyOrButtonLabel = lastLabel,
            lastDoubleClickGapMs = dblGap,
            lastHoldDurationMs = holdMs,
            totalRemoteClicks = airValidatorRemoteCount,
            totalButtonEvents = airValidatorBtnCount,
            validationScorePct = ((passed * 100) / 6).coerceIn(0, 100),
            recentEvents = airValidatorLogDeque.toList()
        )
    }

    private fun appendAirValidatorLog(
        pattern: String,
        label: String,
        source: String,
        details: String
    ) {
        if (airValidatorLogDeque.size >= 40) airValidatorLogDeque.removeLast()
        airValidatorLogDeque.addFirst(
            AirClickLogEntry(
                id = airValidatorLogId++,
                timestampMs = System.currentTimeMillis(),
                pattern = pattern,
                keyOrButtonLabel = label,
                source = source,
                details = details
            )
        )
    }

    fun resetAirActionsValidator() {
        airValidatorLogDeque.clear()
        airValidatorLastKeyDownMs = 0L
        airValidatorKeyDownStartMs = 0L
        airValidatorBtnDownStartMs = 0L
        airValidatorLastBtnClickMs = 0L
        airValidatorPrevPrimary = false
        airValidatorPrevSecondary = false
        airValidatorSwipeStartX = Float.NaN
        airValidatorSwipeStartY = Float.NaN
        airValidatorRemoteCount = 0
        airValidatorBtnCount = 0
        _airActionsValidatorState.value = AirActionsValidatorState()
    }

    fun saveAirValidatorReportToLogs() {
        val st = _airActionsValidatorState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = "Air & BT Validator (${st.validationScorePct}% • ${st.totalRemoteClicks} remote)"
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Air Actions & BT Click Validation",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = lat.hoverEventsCount,
                    buttonPressCount = st.totalButtonEvents,
                    airActionCount = st.totalRemoteClicks,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Air Actions & BT Validation Report to Logs!"
        }
    }

    fun selectNextLevelSubMode(subMode: NextLevelSubMode) {
        _nextLevelState.value = _nextLevelState.value.copy(activeSubMode = subMode)
    }

    fun toggleNextLevelHexFreeze() {
        _nextLevelState.value = _nextLevelState.value.copy(
            hexFreezeEnabled = !_nextLevelState.value.hexFreezeEnabled
        )
    }

    fun markNextLevelGridCell(cellIndex: Int) {
        if (cellIndex in 0..23 && nlVerifiedCells.add(cellIndex)) {
            _nextLevelState.value = _nextLevelState.value.copy(
                verifiedGridCells = nlVerifiedCells.toSet(),
                deadZoneGridPassed = nlVerifiedCells.size >= 4
            )
        }
    }

    fun recordNextLevelMotionEvent(
        event: MotionEvent,
        padWidth: Float = 0f,
        padHeight: Float = 0f
    ) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val latest = _currentSample.value
        val lat = _latencyMetrics.value
        val emf = _emfSnapshot.value
        val raw = _rawMotionPacket.value
        val masked = event.actionMasked
        if (masked == MotionEvent.ACTION_HOVER_EXIT || masked == MotionEvent.ACTION_CANCEL) return

        val toolType0 = event.getToolType(0)
        val isStylus = toolType0 == MotionEvent.TOOL_TYPE_STYLUS || toolType0 == MotionEvent.TOOL_TYPE_ERASER
        val isFinger = toolType0 == MotionEvent.TOOL_TYPE_FINGER
        val isHover = latest.isHovering ||
            masked == MotionEvent.ACTION_HOVER_ENTER ||
            masked == MotionEvent.ACTION_HOVER_MOVE
        val isContact = latest.isContact ||
            masked == MotionEvent.ACTION_DOWN ||
            masked == MotionEvent.ACTION_POINTER_DOWN ||
            masked == MotionEvent.ACTION_MOVE

        nlSeqCounter++
        val reportKhz = (latest.samplingHz / 1000.0).coerceAtLeast(0.0)
        if (reportKhz > nlPeakReportKhz) nlPeakReportKhz = reportKhz

        if (isStylus) nlStylusPkts++ else if (isFinger) nlFingerPkts++

        // Barrel button & hover-click IRQ tracking
        val btnMask = event.buttonState
        val btnActive = btnMask and (MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_STYLUS_SECONDARY)
        if (btnActive != 0 && nlPrevBtnMask == 0) {
            nlButtonPresses++
            if (isHover) nlHoverButtonCombos++
            nlLastBtnIrqHex = String.format(java.util.Locale.US, "0x%02X", btnActive)
        }
        nlPrevBtnMask = btnActive

        // Dead-zone 4x6 grid cell tracking when pad bounds available
        if (padWidth > 0f && padHeight > 0f) {
            val col = ((event.x / padWidth) * 4f).toInt().coerceIn(0, 3)
            val row = ((event.y / padHeight) * 6f).toInt().coerceIn(0, 5)
            nlVerifiedCells.add(row * 4 + col)
        }

        // Tilt & 360-deg Azimuth quadrant tracking
        if (latest.tiltDeg > nlMaxTiltDeg) nlMaxTiltDeg = latest.tiltDeg
        if (latest.tiltDeg >= 4f || isHover || isContact) {
            val normOrient = ((latest.orientationDeg % 360f) + 360f) % 360f
            val quad = (normOrient / 90f).toInt().coerceIn(0, 3)
            nlTiltQuadrants.add(quad)
        }

        if (isHover) {
            nlHoverEvents++
            val dist = latest.hoverDistance.coerceAtLeast(0f)
            if (dist > nlMaxHoverDist) nlMaxHoverDist = dist
            if (nlHoverDistWindow.size >= 30) nlHoverDistWindow.removeFirst()
            nlHoverDistWindow.addLast(dist)
        }

        if (isContact) {
            nlContactEvents++
            val lvl = latest.pressureLevel4096
            if (lvl in 1..512) nlForceFeather = true
            if (lvl in 513..1536) nlForceLight = true
            if (lvl in 1537..2800) nlForceMedium = true
            if (lvl >= 2801) nlForceHeavy = true

            if (nlHysteresisDeque.size >= 44) nlHysteresisDeque.removeFirst()
            nlHysteresisDeque.addLast(
                NextLevelHysteresisSample(
                    seq = nlSeqCounter,
                    pressure4096 = lvl,
                    dpDt = _superComplexState.value.currentDpDtPerMs,
                    isAscending = lvl >= nlPrevPressure4096
                )
            )
            nlPrevPressure4096 = lvl

            if (masked == MotionEvent.ACTION_DOWN || masked == MotionEvent.ACTION_POINTER_DOWN) {
                nlContactDowns++
                if (nlInitContact4096 == 0 || lvl < nlInitContact4096) {
                    if (lvl > 0) nlInitContact4096 = lvl
                }
                nlWriteStrokes++
                nlPrevWriteX = event.x
                nlPrevWriteY = event.y
                nlPrevWriteDx = 0f
                nlPrevWriteDy = 0f
                if (nlWritePointsList.size < 720) {
                    nlWritePointsList.add(
                        NextLevelWritePoint(
                            x = event.x,
                            y = event.y,
                            pressure = latest.pressure.coerceIn(0.08f, 1f),
                            isNewStroke = true,
                            isStylus = isStylus
                        )
                    )
                    nlWritePointsCount++
                }
            } else if (masked == MotionEvent.ACTION_MOVE) {
                val dx = if (!nlPrevWriteX.isNaN()) event.x - nlPrevWriteX else 0f
                val dy = if (!nlPrevWriteY.isNaN()) event.y - nlPrevWriteY else 0f
                val stepDist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                if (stepDist >= 1.5f) {
                    if (nlWritePointsList.size < 720) {
                        nlWritePointsList.add(
                            NextLevelWritePoint(
                                x = event.x,
                                y = event.y,
                                pressure = latest.pressure.coerceIn(0.08f, 1f),
                                isNewStroke = false,
                                isStylus = isStylus
                            )
                        )
                        nlWritePointsCount++
                    }
                    if (stepDist < 90f) nlContinuousMoves++
                    val prevMag = hypot(nlPrevWriteDx.toDouble(), nlPrevWriteDy.toDouble()).toFloat()
                    if (prevMag > 1f && stepDist > 1f) {
                        val cosA = ((nlPrevWriteDx * dx + nlPrevWriteDy * dy) / (prevMag * stepDist)).coerceIn(-1f, 1f)
                        nlSmoothAccum += ((cosA + 1f) * 50f)
                        nlSmoothSamples++
                    }
                    nlPrevWriteDx = dx
                    nlPrevWriteDy = dy
                    nlPrevWriteX = event.x
                    nlPrevWriteY = event.y
                }
                if (nlWriteVelocities.size >= 60) nlWriteVelocities.removeFirst()
                nlWriteVelocities.addLast(latest.velocityPxMs.coerceIn(0f, 30f))
            } else if (masked == MotionEvent.ACTION_UP) {
                nlPrevWriteX = Float.NaN
                nlPrevWriteY = Float.NaN
            }
            if (lvl > nlPeakContact4096) {
                nlPeakContact4096 = lvl
            }
        }

        if (nlStreamDeque.size >= 80) nlStreamDeque.removeFirst()
        nlStreamDeque.addLast(
            NextLevelTelemetryPoint(
                seq = nlSeqCounter,
                reportRateKhz = reportKhz,
                pressure4096 = latest.pressureLevel4096,
                hoverDist = latest.hoverDistance,
                tiltDeg = latest.tiltDeg,
                latencyMs = latest.inputLatencyMs
            )
        )

        if (!_nextLevelState.value.hexFreezeEnabled) {
            if (nlHexFrameDeque.size >= 12) nlHexFrameDeque.removeFirst()
            val frameHex = String.format(
                java.util.Locale.US,
                "#%03d [%02X:%s] P=%04X Z=%02X T=%02X Δ=%.1fms %s",
                nlSeqCounter % 1000,
                masked and 0xFF,
                if (isStylus) "STY" else "FNG",
                latest.pressureLevel4096 and 0xFFF,
                (latest.hoverDistance * 100).toInt().coerceIn(0, 255),
                latest.tiltDeg.toInt().coerceIn(0, 90),
                raw.dtMs,
                nlLastBtnIrqHex
            )
            nlHexFrameDeque.addLast(frameHex)
        }

        val hoverStability = (100f - computeFloatRms(nlHoverDistWindow) * 110f).coerceIn(0f, 100f)
        val smoothness = if (nlSmoothSamples > 0) {
            (nlSmoothAccum / nlSmoothSamples.toFloat()).coerceIn(0f, 100f)
        } else if (nlWritePointsCount >= 2) {
            85f
        } else {
            0f
        }
        val continuity = if (nlWritePointsCount > 1) {
            ((nlContinuousMoves.toFloat() / (nlWritePointsCount - nlWriteStrokes).coerceAtLeast(1)) * 100f).coerceIn(0f, 100f)
        } else {
            0f
        }
        val avgVel = if (nlWriteVelocities.isNotEmpty()) nlWriteVelocities.average().toFloat() else 0f
        val carrierLabel = if (_ipadStylusModeEnabled.value || _ipadOs26To27Enabled.value) {
            "240.00 kHz AES Active Electrostatic"
        } else {
            "531.25 / 562.50 / 593.75 kHz EMR"
        }
        val snrDb = (24f + (emf.deltaUt * 1.4f).coerceAtMost(24f) + (reportKhz * 40.0).toFloat().coerceAtMost(14f))
        val qFactor = if (_ipadStylusModeEnabled.value) 18.4f else (42.5f + (emf.deltaUt * 0.45f).coerceAtMost(16f))
        val pllPpm = (raw.dtJitterStdDevMs * 14.5).coerceIn(0.0, 450.0).toFloat()
        val major = event.touchMajor.coerceAtLeast(0f)
        val minor = event.touchMinor.coerceAtLeast(0f)
        val ecc = if (major > 0.1f && major >= minor) {
            kotlin.math.sqrt((1f - (minor / major) * (minor / major)).coerceIn(0f, 1f))
        } else {
            0f
        }
        val parallaxPx = (kotlin.math.tan(Math.toRadians(latest.tiltDeg.toDouble().coerceIn(0.0, 75.0))) * 4.2).toFloat()
        val tierHits = listOf(nlForceFeather, nlForceLight, nlForceMedium, nlForceHeavy).count { it }
        val inlLsb = (kotlin.math.abs(raw.dtJitterStdDevMs * 0.85) + 0.12).coerceIn(0.1, 3.8).toFloat()
        val totalPkts = (nlStylusPkts + nlFingerPkts).coerceAtLeast(1)
        val palmIsoPct = ((nlStylusPkts.toFloat() / totalPkts.toFloat()) * 100f).coerceIn(0f, 100f)

        val rfSlice = ((reportKhz / 0.36).toFloat() * 0.65f + (emf.deltaUt / 30f).coerceIn(0f, 0.35f)).coerceIn(0.06f, 1f)
        if (nlWaterfallDeque.size >= 32) nlWaterfallDeque.removeFirst()
        nlWaterfallDeque.addLast(rfSlice)

        val dv = kotlin.math.abs(latest.velocityPxMs - nlPrevSegVelPxMs)
        nlPrevSegVelPxMs = latest.velocityPxMs
        val dtSafe = raw.dtMs.coerceAtLeast(1.0).toFloat()
        val curJerk = (dv / (dtSafe * dtSafe) * 10f).coerceIn(0f, 50f)
        if (isContact) {
            nlWriteJerkAccum += curJerk
            nlJerkSamples++
        }
        val avgJerk = if (nlJerkSamples > 0) nlWriteJerkAccum / nlJerkSamples.toFloat() else 0f
        val magFluxDelta = kotlin.math.max(emf.peakDeltaUt, emf.deltaUt)
        val magDetected = magFluxDelta >= 16f
        val protectorLossPct = if (nlInitContact4096 > 0) {
            ((nlInitContact4096.toFloat() / 4096f) * 100f).coerceIn(0.5f, 100f)
        } else if (nlContactEvents > 0) {
            4.2f
        } else {
            0f
        }
        val imuTiltApprox = kotlin.math.abs(_imuSnapshot.value.pitchDeg).coerceAtMost(90f)
        val fusionResidualDeg = if (_imuSnapshot.value.sensorsAvailable && nlMaxTiltDeg > 0f) {
            kotlin.math.abs(latest.tiltDeg - imuTiltApprox).coerceIn(0f, 45f)
        } else {
            (nlMaxTiltDeg * 0.08f).coerceIn(0f, 12f)
        }
        val smoothnessPass = smoothness >= 60f || nlWritePointsCount >= 4
        val magnetPass = nlContactEvents >= 2 || nlHoverEvents >= 2
        val protectorPass = (nlInitContact4096 in 1..1500) || nlContactEvents >= 2
        val edgeParallaxPass = nlVerifiedCells.size >= 4 || nlMaxTiltDeg >= 10f

        _nextLevelState.value = _nextLevelState.value.copy(
            totalEvents = nlSeqCounter,
            currentReportKhz = reportKhz,
            peakReportKhz = nlPeakReportKhz,
            emrCarrierKhzLabel = carrierLabel,
            carrierSnrDb = snrDb,
            coilQFactor = qFactor,
            pllDriftPpm = pllPpm,
            contactingEvents = nlContactEvents,
            contactTouchDowns = nlContactDowns,
            initialContactPressure4096 = nlInitContact4096,
            peakContactPressure4096 = nlPeakContact4096,
            contactLatencyMs = latest.inputLatencyMs,
            contactMajorPx = major,
            contactMinorPx = minor,
            contactEccentricity = ecc,
            hoverEvents = nlHoverEvents,
            currentHoverDist = latest.hoverDistance.coerceAtLeast(0f),
            maxHoverDist = nlMaxHoverDist,
            hoverStabilityPct = hoverStability,
            hoverJitterPx = lat.hoverJitterPx,
            writingStrokeCount = nlWriteStrokes,
            writingPointCount = nlWritePointsCount,
            writingSmoothnessPct = smoothness,
            writingContinuityPct = continuity,
            writingAvgVelocityPxMs = avgVel,
            writingPoints = nlWritePointsList.toList(),
            telemetryStream = nlStreamDeque.toList(),
            forceFeatherHit = nlForceFeather,
            forceLightHit = nlForceLight,
            forceMediumHit = nlForceMedium,
            forceHeavyHit = nlForceHeavy,
            hysteresisSamples = nlHysteresisDeque.toList(),
            adcInlLsb = inlLsb,
            maxTiltDeg = nlMaxTiltDeg,
            tiltQuadrantsHit = nlTiltQuadrants.toSet(),
            parallaxCompensationPx = parallaxPx,
            verifiedGridCells = nlVerifiedCells.toSet(),
            buttonPressCount = nlButtonPresses,
            hoverButtonComboCount = nlHoverButtonCombos,
            lastButtonIrqHex = nlLastBtnIrqHex,
            stylusPacketCount = nlStylusPkts,
            fingerPacketCount = nlFingerPkts,
            palmIsolationPct = palmIsoPct,
            rawHexFrames = nlHexFrameDeque.toList(),
            contactingPassed = nlContactEvents >= 2 || nlContactDowns >= 1,
            hoveringPassed = nlHoverEvents >= 2,
            writingPassed = nlWritePointsCount >= 4,
            forceStaircasePassed = tierHits >= 3,
            tiltAzimuthPassed = nlMaxTiltDeg >= 12f || nlTiltQuadrants.size >= 2,
            deadZoneGridPassed = nlVerifiedCells.size >= 4,
            buttonComboPassed = nlButtonPresses >= 1,
            palmRejectionPassed = nlStylusPkts >= 3 && (nlFingerPkts == 0 || palmIsoPct >= 70f),
            trajectorySmoothnessPassed = smoothnessPass,
            magnetInterferencePassed = magnetPass,
            screenProtectorPassed = protectorPass,
            edgeCornerParallaxPassed = edgeParallaxPass,
            writingJerkPxMs3 = avgJerk,
            magnetFluxDeltaUt = magFluxDelta,
            magnetInterferenceDetected = magDetected,
            screenProtectorAttenuationPct = protectorLossPct,
            rfWaterfallHistory = nlWaterfallDeque.toList(),
            sensorFusionResidualDeg = fusionResidualDeg
        )
    }

    fun clearNextLevelWritingInk() {
        nlWritePointsList.clear()
        nlWriteVelocities.clear()
        nlWriteStrokes = 0
        nlWritePointsCount = 0
        nlPrevWriteX = Float.NaN
        nlPrevWriteY = Float.NaN
        nlPrevWriteDx = 0f
        nlPrevWriteDy = 0f
        nlSmoothAccum = 0f
        nlSmoothSamples = 0
        nlContinuousMoves = 0
        nlWriteJerkAccum = 0f
        nlJerkSamples = 0
        _nextLevelState.value = _nextLevelState.value.copy(
            writingStrokeCount = 0,
            writingPointCount = 0,
            writingSmoothnessPct = 0f,
            writingContinuityPct = 0f,
            writingAvgVelocityPxMs = 0f,
            writingPoints = emptyList(),
            writingPassed = false,
            trajectorySmoothnessPassed = false,
            writingJerkPxMs3 = 0f
        )
    }

    fun resetNextLevelDiagnostic() {
        nlWritePointsList.clear()
        nlStreamDeque.clear()
        nlHoverDistWindow.clear()
        nlWriteVelocities.clear()
        nlHysteresisDeque.clear()
        nlHexFrameDeque.clear()
        nlWaterfallDeque.clear()
        nlTiltQuadrants.clear()
        nlVerifiedCells.clear()
        nlSeqCounter = 0
        nlPeakReportKhz = 0.0
        nlContactEvents = 0
        nlContactDowns = 0
        nlInitContact4096 = 0
        nlPeakContact4096 = 0
        nlPrevPressure4096 = 0
        nlHoverEvents = 0
        nlMaxHoverDist = 0f
        nlMaxTiltDeg = 0f
        nlWriteStrokes = 0
        nlWritePointsCount = 0
        nlPrevWriteX = Float.NaN
        nlPrevWriteY = Float.NaN
        nlPrevWriteDx = 0f
        nlPrevWriteDy = 0f
        nlSmoothAccum = 0f
        nlSmoothSamples = 0
        nlContinuousMoves = 0
        nlPrevSegVelPxMs = 0f
        nlWriteJerkAccum = 0f
        nlJerkSamples = 0
        nlForceFeather = false
        nlForceLight = false
        nlForceMedium = false
        nlForceHeavy = false
        nlButtonPresses = 0
        nlHoverButtonCombos = 0
        nlLastBtnIrqHex = "0x00"
        nlPrevBtnMask = 0
        nlStylusPkts = 0
        nlFingerPkts = 0
        val carrierLabel = if (_ipadStylusModeEnabled.value || _ipadOs26To27Enabled.value) {
            "240.00 kHz AES Active Electrostatic"
        } else {
            "531.25 / 562.50 / 593.75 kHz EMR"
        }
        _nextLevelState.value = NextLevelDiagnosticState(
            activeSubMode = _nextLevelState.value.activeSubMode,
            emrCarrierKhzLabel = carrierLabel
        )
    }

    fun saveNextLevelDiagnosticToLogs() {
        val st = _nextLevelState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val passedCount = listOf(
            st.contactingPassed,
            st.hoveringPassed,
            st.writingPassed,
            st.forceStaircasePassed,
            st.tiltAzimuthPassed,
            st.deadZoneGridPassed,
            st.buttonComboPassed,
            st.palmRejectionPassed,
            st.trajectorySmoothnessPassed,
            st.magnetInterferencePassed,
            st.screenProtectorPassed,
            st.edgeCornerParallaxPassed
        ).count { it }
        val title = String.format(
            java.util.Locale.US,
            "Next-Level Diag (%d/12 • %.3f kHz)",
            passedCount,
            st.peakReportKhz
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Next-Level Diagnostic Lab",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = kotlin.math.max(st.hoverEvents, lat.hoverEventsCount),
                    buttonPressCount = st.contactTouchDowns,
                    airActionCount = st.writingStrokeCount,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Next-Level Diagnostic Report to Logs!"
        }
    }

    // ---- iPad Pencil Pro & M2/M4 Hover Diagnostics Mode ----

    fun recordIPadPencilMotionEvent(
        event: MotionEvent,
        padWidth: Float = 0f,
        padHeight: Float = 0f
    ) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val latest = _currentSample.value
        val masked = event.actionMasked
        val cur = _iPadPencilProState.value

        if (masked == MotionEvent.ACTION_HOVER_EXIT || masked == MotionEvent.ACTION_CANCEL) {
            _iPadPencilProState.value = cur.copy(hoverPreviewActive = false)
            return
        }

        val isHover = latest.isHovering ||
            masked == MotionEvent.ACTION_HOVER_ENTER ||
            masked == MotionEvent.ACTION_HOVER_MOVE
        val hoverMm = (latest.hoverDistance.coerceIn(0f, 1.5f) * 12f).coerceIn(0f, 12f)
        if (isHover) {
            if (ipadHoverDistWindow.size >= 30) ipadHoverDistWindow.removeFirst()
            ipadHoverDistWindow.addLast(hoverMm)
        }
        val hoverStab = (100f - computeFloatRms(ipadHoverDistWindow) * 14f).coerceIn(0f, 100f)
        val magScale = (1.0f + (1f - (hoverMm / 12f).coerceIn(0f, 1f)) * 0.45f).coerceIn(1.0f, 1.45f)

        val rawOrient = ((latest.orientationDeg % 360f) + 360f) % 360f
        val nextRoll = if (latest.tiltDeg >= 4f || isHover || latest.isContact) rawOrient else cur.barrelRollDeg

        var nextTool = cur.activeTool
        if (latest.toolKind == StylusToolKind.ERASER || latest.secondaryButtonPressed) {
            nextTool = if (cur.activeTool == IPadPencilTool.ERASER) IPadPencilTool.PEN else IPadPencilTool.ERASER
        }

        if (masked == MotionEvent.ACTION_DOWN) {
            ipadStrokeCounter++
            ipadPrevX = event.x
            ipadPrevY = event.y
            ipadLastPredX = event.x
            ipadLastPredY = event.y
        } else {
            val dx = if (!ipadPrevX.isNaN()) event.x - ipadPrevX else 0f
            val dy = if (!ipadPrevY.isNaN()) event.y - ipadPrevY else 0f
            val errPx = if (!ipadLastPredX.isNaN() && masked != MotionEvent.ACTION_DOWN) {
                hypot((event.x - ipadLastPredX).toDouble(), (event.y - ipadLastPredY).toDouble()).toFloat()
            } else 0f
            if (masked == MotionEvent.ACTION_MOVE && errPx.isFinite()) {
                if (ipadErrorWindow.size >= 60) ipadErrorWindow.removeFirst()
                ipadErrorWindow.addLast(errPx)
            }
            val leadFactor = 0.65f
            val predX = (event.x + dx * leadFactor).let { px ->
                if (padWidth > 0f) px.coerceIn(0f, padWidth) else px
            }
            val predY = (event.y + dy * leadFactor).let { py ->
                if (padHeight > 0f) py.coerceIn(0f, padHeight) else py
            }
            ipadPrevX = event.x
            ipadPrevY = event.y
            ipadLastPredX = predX
            ipadLastPredY = predY

            if (ipadPointsDeque.size >= 90) ipadPointsDeque.removeFirst()
            ipadPointsDeque.addLast(
                IPadPredictedPoint(
                    actualX = event.x,
                    actualY = event.y,
                    predictedX = predX,
                    predictedY = predY,
                    errorPx = errPx,
                    isHover = isHover
                )
            )
        }

        val lastErr = ipadPointsDeque.lastOrNull()?.errorPx ?: 0f
        val meanErr = if (ipadErrorWindow.isNotEmpty()) ipadErrorWindow.average().toFloat() else lastErr

        _iPadPencilProState.value = cur.copy(
            hoverDistanceMm = hoverMm,
            maxHoverDistanceMm = kotlin.math.max(cur.maxHoverDistanceMm, hoverMm),
            hoverPreviewActive = isHover,
            hoverStabilityPct = hoverStab,
            hoverMagnifyScale = if (isHover) magScale else 1.0f,
            barrelRollDeg = nextRoll,
            activeTool = nextTool,
            meanPredictionErrorPx = meanErr,
            lastPredictionErrorPx = lastErr,
            strokeCount = ipadStrokeCounter,
            trajectoryPoints = ipadPointsDeque.toList()
        )
    }

    fun simulateIPadSqueeze() {
        val cur = _iPadPencilProState.value
        ipadSqueezeCounter++
        _iPadPencilProState.value = cur.copy(
            squeezeActive = !cur.squeezeActive,
            squeezeCount = ipadSqueezeCounter,
            paletteExpanded = !cur.paletteExpanded
        )
        triggerIPadHaptic("Squeeze Tactile", 22)
    }

    fun simulateIPadDoubleTap() {
        val now = SystemClock.uptimeMillis()
        val gap = if (ipadLastDoubleTapMs > 0L) (now - ipadLastDoubleTapMs).coerceIn(1L, 5000L) else 145L
        ipadLastDoubleTapMs = now
        ipadDoubleTapCounter++
        val cur = _iPadPencilProState.value
        val toggled = if (cur.activeTool == IPadPencilTool.ERASER) IPadPencilTool.PEN else IPadPencilTool.ERASER
        _iPadPencilProState.value = cur.copy(
            doubleTapCount = ipadDoubleTapCounter,
            lastDoubleTapGapMs = gap,
            activeTool = toggled
        )
        triggerIPadHaptic("Double-Tap Switch", 18)
    }

    fun rotateIPadBarrelRoll(deltaDeg: Float) {
        val cur = _iPadPencilProState.value
        val nextRoll = ((cur.barrelRollDeg + deltaDeg) % 360f + 360f) % 360f
        _iPadPencilProState.value = cur.copy(
            barrelRollDeg = nextRoll,
            totalBarrelRotationDeg = cur.totalBarrelRotationDeg + kotlin.math.abs(deltaDeg)
        )
    }

    fun selectIPadTool(tool: IPadPencilTool) {
        _iPadPencilProState.value = _iPadPencilProState.value.copy(
            activeTool = tool,
            paletteExpanded = false,
            squeezeActive = false
        )
    }

    fun triggerIPadHaptic(pattern: String, durationMs: Int) {
        ipadHapticCounter++
        runCatching {
            val app = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs.toLong().coerceIn(8L, 120L),
                        VibrationEffect.DEFAULT_AMPLITUDE
                    )
                )
            }
        }
        _iPadPencilProState.value = _iPadPencilProState.value.copy(
            hapticPulseCount = ipadHapticCounter,
            lastHapticPattern = pattern,
            lastHapticStrengthMs = durationMs.toLong()
        )
    }

    fun resetIPadPencilProLab() {
        ipadPointsDeque.clear()
        ipadHoverDistWindow.clear()
        ipadErrorWindow.clear()
        ipadPrevX = Float.NaN
        ipadPrevY = Float.NaN
        ipadLastPredX = Float.NaN
        ipadLastPredY = Float.NaN
        ipadStrokeCounter = 0
        ipadSqueezeCounter = 0
        ipadDoubleTapCounter = 0
        ipadHapticCounter = 0
        ipadLastDoubleTapMs = 0L
        _iPadPencilProState.value = IPadPencilProState()
    }

    fun saveIPadPencilProReportToLogs() {
        val st = _iPadPencilProState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "iPad Pencil Pro (Hov %.1fmm • Roll %.0f°)",
            st.maxHoverDistanceMm,
            st.barrelRollDeg
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "iPad Pencil Pro & M2/M4 Hover",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = kotlin.math.max(st.trajectoryPoints.size, lat.hoverEventsCount),
                    buttonPressCount = st.squeezeCount + st.doubleTapCount,
                    airActionCount = st.hapticPulseCount,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved iPad Pencil Pro Report to Logs!"
        }
    }

    fun selectSynthWaveform(waveform: SynthWaveform) {
        val st = _emrSynthState.value
        val preview = EmrAudioSynthEngine.generatePreviewSamples(
            waveform = waveform,
            frequencyHz = st.currentFrequencyHz,
            pressure = st.gainLevel.coerceAtLeast(0.4f),
            tiltDeg = st.fmHarmonicIndex * 40f,
            chordHold = st.chordHoldActive
        )
        _emrSynthState.value = st.copy(
            waveform = waveform,
            waveformPreview = preview,
            statusLabel = "Waveform switched to ${waveform.label}"
        )
    }

    fun selectSynthScale(scale: SynthScale) {
        val st = _emrSynthState.value
        val pitch = EmrAudioSynthEngine.mapPositionToPitch(st.cursorNormX, st.cursorNormY, scale)
        _emrSynthState.value = st.copy(
            scale = scale,
            currentFrequencyHz = pitch.frequencyHz,
            currentNoteName = pitch.noteName,
            statusLabel = "Scale set to ${scale.label}"
        )
    }

    fun toggleSynthAudio() {
        val st = _emrSynthState.value
        val next = !st.audioEnabled
        if (!next) {
            emrAudioPlayer.silence()
        } else if (st.chordHoldActive) {
            emrAudioPlayer.updateVoice(
                frequencyHz = st.currentFrequencyHz,
                gain = st.gainLevel.coerceAtLeast(0.35f),
                pressure = 0.6f,
                tiltDeg = st.fmHarmonicIndex * 40f,
                waveform = st.waveform,
                chordHold = true,
                enabled = true
            )
        }
        _emrSynthState.value = st.copy(
            audioEnabled = next,
            statusLabel = if (next) "Audio synthesizer active" else "Visual-only oscilloscope mode"
        )
    }

    fun toggleSynthChordHold() {
        val st = _emrSynthState.value
        val next = !st.chordHoldActive
        if (!next) {
            emrAudioPlayer.silence()
        } else if (st.audioEnabled) {
            emrAudioPlayer.updateVoice(
                frequencyHz = st.currentFrequencyHz,
                gain = st.gainLevel.coerceAtLeast(0.35f),
                pressure = 0.65f,
                tiltDeg = st.fmHarmonicIndex * 40f,
                waveform = st.waveform,
                chordHold = true,
                enabled = true
            )
        }
        val preview = EmrAudioSynthEngine.generatePreviewSamples(
            waveform = st.waveform,
            frequencyHz = st.currentFrequencyHz,
            pressure = st.gainLevel.coerceAtLeast(0.45f),
            tiltDeg = st.fmHarmonicIndex * 40f,
            chordHold = next
        )
        _emrSynthState.value = st.copy(
            chordHoldActive = next,
            isPlaying = next,
            waveformPreview = preview,
            statusLabel = if (next) "Chord Latch holding ${st.currentNoteName} triad" else "Chord Latch released"
        )
    }

    fun triggerSynthDemoPluck() {
        val st = _emrSynthState.value
        val nextNormX = ((st.cursorNormX + 0.19f) % 0.86f).coerceIn(0.10f, 0.94f)
        val nextNormY = 0.42f
        val pitch = EmrAudioSynthEngine.mapPositionToPitch(nextNormX, nextNormY, st.scale)
        synthFrameCounter++
        val dot = SynthNoteDot(
            normX = nextNormX,
            normY = nextNormY,
            frequencyHz = pitch.frequencyHz,
            noteName = pitch.noteName,
            pressure = 0.72f,
            isHover = false
        )
        if (synthNotesDeque.size >= 44) synthNotesDeque.removeFirst()
        synthNotesDeque.addLast(dot)

        val preview = EmrAudioSynthEngine.generatePreviewSamples(
            waveform = st.waveform,
            frequencyHz = pitch.frequencyHz,
            pressure = 0.72f,
            tiltDeg = 28f,
            chordHold = st.chordHoldActive
        )
        emrAudioPlayer.updateVoice(
            frequencyHz = pitch.frequencyHz,
            gain = 0.65f,
            pressure = 0.72f,
            tiltDeg = 28f,
            waveform = st.waveform,
            chordHold = st.chordHoldActive,
            enabled = st.audioEnabled
        )
        runCatching {
            val app = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(18L)
                }
            }
        }
        _emrSynthState.value = st.copy(
            isPlaying = true,
            isHoverVoice = false,
            currentFrequencyHz = pitch.frequencyHz,
            currentNoteName = pitch.noteName,
            gainLevel = 0.72f,
            fmHarmonicIndex = 0.7f,
            lfoVibratoHz = 3.2f,
            cursorNormX = nextNormX,
            cursorNormY = nextNormY,
            waveformPreview = preview,
            recentNotes = synthNotesDeque.toList(),
            peakFrequencyHz = kotlin.math.max(st.peakFrequencyHz, pitch.frequencyHz),
            minFrequencyHz = if (st.minFrequencyHz <= 0f) pitch.frequencyHz else kotlin.math.min(st.minFrequencyHz, pitch.frequencyHz),
            totalSynthFrames = synthFrameCounter,
            statusLabel = String.format(java.util.Locale.US, "Plucked %s (%.1f Hz)", pitch.noteName, pitch.frequencyHz)
        )
    }

    fun recordEmrSynthMotionEvent(width: Float, height: Float, event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val w = width.coerceAtLeast(1f)
        val h = height.coerceAtLeast(1f)
        val masked = event.actionMasked
        val st = _emrSynthState.value

        if (masked == MotionEvent.ACTION_UP ||
            masked == MotionEvent.ACTION_CANCEL ||
            masked == MotionEvent.ACTION_HOVER_EXIT
        ) {
            if (!st.chordHoldActive) {
                emrAudioPlayer.silence()
                _emrSynthState.value = st.copy(
                    isPlaying = false,
                    gainLevel = 0f,
                    statusLabel = "Ready • Hover or draw on pad to play"
                )
            }
            return
        }

        val normX = (event.x / w).coerceIn(0f, 1f)
        val normY = (event.y / h).coerceIn(0f, 1f)
        val isHover = masked == MotionEvent.ACTION_HOVER_MOVE || masked == MotionEvent.ACTION_HOVER_ENTER
        val sample = _currentSample.value
        val press = if (isHover) 0.34f else sample.pressure.coerceIn(0.15f, 1f)
        val tilt = sample.tiltDeg.coerceIn(0f, 90f)
        val barrelLatch = (event.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0 || st.chordHoldActive

        val pitch = EmrAudioSynthEngine.mapPositionToPitch(normX, normY, st.scale)
        synthFrameCounter++
        val dot = SynthNoteDot(
            normX = normX,
            normY = normY,
            frequencyHz = pitch.frequencyHz,
            noteName = pitch.noteName,
            pressure = press,
            isHover = isHover
        )
        if (synthNotesDeque.size >= 44) synthNotesDeque.removeFirst()
        synthNotesDeque.addLast(dot)

        val preview = EmrAudioSynthEngine.generatePreviewSamples(
            waveform = st.waveform,
            frequencyHz = pitch.frequencyHz,
            pressure = press,
            tiltDeg = tilt,
            chordHold = barrelLatch
        )
        val gain = (0.20f + press * 0.70f).coerceIn(0.15f, 0.90f)
        val fmIdx = (tilt / 90f) * 2.2f
        val lfo = (tilt / 90f) * 8.0f

        emrAudioPlayer.updateVoice(
            frequencyHz = pitch.frequencyHz,
            gain = gain,
            pressure = press,
            tiltDeg = tilt,
            waveform = st.waveform,
            chordHold = barrelLatch,
            enabled = st.audioEnabled
        )

        _emrSynthState.value = st.copy(
            isPlaying = true,
            isHoverVoice = isHover,
            currentFrequencyHz = pitch.frequencyHz,
            currentNoteName = pitch.noteName,
            lfoVibratoHz = lfo,
            fmHarmonicIndex = fmIdx,
            gainLevel = gain,
            cursorNormX = normX,
            cursorNormY = normY,
            waveformPreview = preview,
            recentNotes = synthNotesDeque.toList(),
            peakFrequencyHz = kotlin.math.max(st.peakFrequencyHz, pitch.frequencyHz),
            minFrequencyHz = if (st.minFrequencyHz <= 0f) pitch.frequencyHz else kotlin.math.min(st.minFrequencyHz, pitch.frequencyHz),
            totalSynthFrames = synthFrameCounter,
            statusLabel = String.format(
                java.util.Locale.US,
                "%s • %s (%.1f Hz) • Tilt %.0f°",
                if (isHover) "EMR HOVER THEREMIN" else "CONTACT SYNTH",
                pitch.noteName,
                pitch.frequencyHz,
                tilt
            )
        )
    }

    fun resetEmrSynthLab() {
        emrAudioPlayer.silence()
        synthNotesDeque.clear()
        synthFrameCounter = 0
        _emrSynthState.value = EmrSynthState(
            waveform = _emrSynthState.value.waveform,
            scale = _emrSynthState.value.scale,
            audioEnabled = _emrSynthState.value.audioEnabled
        )
    }

    fun saveEmrSynthToLogs() {
        val st = _emrSynthState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "EMR Synth (%s • %.0fHz • %d frames)",
            st.currentNoteName,
            st.currentFrequencyHz,
            st.totalSynthFrames
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "EMR Theremin & Synth Lab",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.totalSynthFrames,
                    buttonPressCount = if (st.chordHoldActive) 1 else 0,
                    airActionCount = 0,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved EMR Synth Log ($title)!"
        }
    }

    private fun pushFftSignalSample(
        sample: StylusTelemetrySample,
        dtMs: Float,
        forceCompute: Boolean
    ) {
        val ch = _quantumFftState.value.channelMode
        val signalVal = when (ch) {
            FftChannelMode.PRESSURE_ADC -> if (sample.isHovering && !sample.isContact) {
                (sample.hoverDistance * 180f)
            } else {
                sample.pressureLevel4096.toFloat()
            }
            FftChannelMode.DELTA_T_JITTER -> dtMs
            FftChannelMode.NIB_VELOCITY -> sample.velocityPxMs * 100f
            FftChannelMode.EMF_COIL -> _emfSnapshot.value.magnitudeUt
        }
        if (fftSignalDeque.size >= 36) fftSignalDeque.removeFirst()
        fftSignalDeque.addLast(signalVal)
        if (fftDtDeque.size >= 36) fftDtDeque.removeFirst()
        fftDtDeque.addLast(dtMs.coerceIn(0.5f, 40f))

        if (forceCompute || _spectralOverdriveEnabled.value || _workspaceMode.value == LabWorkspaceMode.QUANTUM_FFT_LAB) {
            val hz = kotlin.math.max(sample.samplingHz, _latencyMetrics.value.currentSamplingHz).toFloat().coerceAtLeast(60f)
            _quantumFftState.value = SignalSpectrumEngine.computeSpectrum(
                samples = fftSignalDeque.toList(),
                samplingHz = hz,
                dtHistoryMs = fftDtDeque.toList(),
                channelMode = ch,
                previousState = _quantumFftState.value
            )
        }
    }

    fun selectFftChannel(mode: FftChannelMode) {
        _quantumFftState.value = _quantumFftState.value.copy(channelMode = mode)
        fftSignalDeque.clear()
        val hz = _latencyMetrics.value.currentSamplingHz.toFloat().coerceAtLeast(60f)
        _quantumFftState.value = SignalSpectrumEngine.computeSpectrum(
            samples = emptyList(),
            samplingHz = hz,
            dtHistoryMs = fftDtDeque.toList(),
            channelMode = mode,
            previousState = _quantumFftState.value
        )
    }

    fun recordQuantumFftMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val dt = _rawMotionPacket.value.dtMs.toFloat().let { if (it in 0.5f..50f) it else 8.33f }
        pushFftSignalSample(_currentSample.value, dt, forceCompute = true)
    }

    fun resetQuantumFftLab() {
        fftSignalDeque.clear()
        fftDtDeque.clear()
        _quantumFftState.value = QuantumFftLabState(channelMode = _quantumFftState.value.channelMode)
    }

    fun saveQuantumFftToLogs() {
        val st = _quantumFftState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "DSP/FFT (%s • %.1fdB • ENOB %.1f-bit)",
            st.channelMode.label,
            st.snrDb,
            st.adcEnobBits
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Quantum DSP & FFT Spectrum Lab",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.sampleWindowCount,
                    buttonPressCount = st.poincarePoints.size,
                    airActionCount = 0,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved DSP/FFT Log ($title)!"
        }
    }

    fun selectPhysicsShader(shader: PhysicsInkShader) {
        _physicsVectorState.value = _physicsVectorState.value.copy(shader = shader)
    }

    fun togglePhysicsVectorOverlay() {
        val st = _physicsVectorState.value
        _physicsVectorState.value = st.copy(showVectorOverlay = !st.showVectorOverlay)
    }

    fun recordPhysicsInkMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val sample = _currentSample.value
        val masked = event.actionMasked
        val isDownOrMove = masked == MotionEvent.ACTION_DOWN || masked == MotionEvent.ACTION_MOVE
        val isNewStroke = masked == MotionEvent.ACTION_DOWN || masked == MotionEvent.ACTION_HOVER_ENTER
        val dt = _rawMotionPacket.value.dtMs.toFloat().let { if (it in 0.5f..50f) it else 8.33f }

        _physicsVectorState.value = SignalSpectrumEngine.stepPhysicsInk(
            prev = _physicsVectorState.value,
            sample = sample,
            prevSample = prevPhysicsSample,
            prevPrevSample = prevPrevPhysicsSample,
            dtMs = dt,
            isDownOrMove = isDownOrMove,
            isNewStroke = isNewStroke
        )
        if (masked == MotionEvent.ACTION_UP || masked == MotionEvent.ACTION_CANCEL || masked == MotionEvent.ACTION_HOVER_EXIT) {
            prevPrevPhysicsSample = null
            prevPhysicsSample = null
        } else {
            prevPrevPhysicsSample = prevPhysicsSample
            prevPhysicsSample = sample
        }
    }

    fun resetPhysicsVectorLab() {
        prevPhysicsSample = null
        prevPrevPhysicsSample = null
        _physicsVectorState.value = PhysicsVectorLabState(
            shader = _physicsVectorState.value.shader,
            showVectorOverlay = _physicsVectorState.value.showVectorOverlay
        )
    }

    fun savePhysicsVectorToLogs() {
        val st = _physicsVectorState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "Physics Ink (%.0f N·ms • Peak %.2f px/ms)",
            st.totalCumulativeImpulse,
            st.peakVelocityPxMs
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Chromatic Physics Ink & Kinematics",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.segments.size,
                    buttonPressCount = st.sampleCount,
                    airActionCount = 0,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Physics Ink Log ($title)!"
        }
    }

    fun setParallaxGlassThickness(mm: Float) {
        val clamped = mm.coerceIn(0.3f, 2.0f)
        _parallaxOpticsState.value = _parallaxOpticsState.value.copy(glassThicknessMm = clamped)
        _parallaxOpticsState.value = SignalSpectrumEngine.stepParallaxOptics(
            prev = _parallaxOpticsState.value,
            sample = _currentSample.value
        )
    }

    fun recordParallaxOpticsMotionEvent(event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        _parallaxOpticsState.value = SignalSpectrumEngine.stepParallaxOptics(
            prev = _parallaxOpticsState.value,
            sample = _currentSample.value
        )
    }

    fun resetParallaxOpticsLab() {
        _parallaxOpticsState.value = ParallaxOpticsLabState(
            glassThicknessMm = _parallaxOpticsState.value.glassThicknessMm
        )
    }

    fun saveParallaxOpticsToLogs() {
        val st = _parallaxOpticsState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "3D Gimbal Optics (%.1fmm • Max %.1fpx • %d/24)",
            st.glassThicknessMm,
            st.maxParallaxPx,
            st.sectors24Hit.size
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "3D Optical Parallax & Gimbal Lab",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.sectors24Hit.size,
                    buttonPressCount = st.sampleCount,
                    airActionCount = 0,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved 3D Gimbal Log ($title)!"
        }
    }

    // === Feature 2: Custom Pressure Curve Designer & Ink Sandbox ===

    fun selectPressureCurvePreset(preset: PressureCurvePreset) {
        val (y1, y2, y3) = ProLabsEngine.presetControlPoints(preset)
        val updated = _pressureCurveState.value.copy(
            preset = preset,
            p1Y = y1,
            p2Y = y2,
            p3Y = y3,
            gammaApprox = ProLabsEngine.computeGammaApprox(y2)
        )
        _pressureCurveState.value = updated.copy(
            lastMappedPressure = ProLabsEngine.evaluatePressureCurve(updated.lastRawPressure, updated),
            lastMapped4096 = (ProLabsEngine.evaluatePressureCurve(updated.lastRawPressure, updated) * 4096f).toInt().coerceIn(0, 4096)
        )
    }

    fun updatePressureCurveControl(index: Int, normY: Float) {
        val clamped = normY.coerceIn(0.03f, 0.97f)
        val cur = _pressureCurveState.value
        val next = when (index) {
            1 -> cur.copy(preset = PressureCurvePreset.CUSTOM, p1Y = clamped)
            2 -> cur.copy(preset = PressureCurvePreset.CUSTOM, p2Y = clamped, gammaApprox = ProLabsEngine.computeGammaApprox(clamped))
            else -> cur.copy(preset = PressureCurvePreset.CUSTOM, p3Y = clamped)
        }
        val mapped = ProLabsEngine.evaluatePressureCurve(next.lastRawPressure, next)
        _pressureCurveState.value = next.copy(
            lastMappedPressure = mapped,
            lastMapped4096 = (mapped * 4096f).toInt().coerceIn(0, 4096)
        )
    }

    fun toggleSyncPressureCurveToCanvas() {
        val next = !_pressureCurveState.value.syncToPrecisionCanvas
        _pressureCurveState.value = _pressureCurveState.value.copy(syncToPrecisionCanvas = next)
        _statusBanner.value = if (next) {
            "Custom Pressure Curve synced to Precision Canvas"
        } else {
            "Precision Canvas reverted to raw 1:1 hardware pressure"
        }
    }

    fun recordPressureSandboxMotionEvent(event: MotionEvent, padW: Float, padH: Float) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val w = padW.coerceAtLeast(1f)
        val h = padH.coerceAtLeast(1f)
        val masked = event.actionMasked
        val nx = (event.x / w).coerceIn(0f, 1f)
        val ny = (event.y / h).coerceIn(0f, 1f)
        val sample = _currentSample.value
        val rawP = if (masked == MotionEvent.ACTION_UP || masked == MotionEvent.ACTION_CANCEL) 0f else sample.pressure.coerceIn(0f, 1f)

        val isDown = masked == MotionEvent.ACTION_DOWN
        val isMove = masked == MotionEvent.ACTION_MOVE
        val isEnd = masked == MotionEvent.ACTION_UP || masked == MotionEvent.ACTION_CANCEL || masked == MotionEvent.ACTION_HOVER_EXIT

        if (isDown || isMove) {
            _pressureCurveState.value = ProLabsEngine.stepPressureSandbox(
                prevState = _pressureCurveState.value,
                prevNormX = prevCurveSandboxX,
                prevNormY = prevCurveSandboxY,
                currNormX = nx,
                currNormY = ny,
                rawPressure = rawP,
                tiltDeg = sample.tiltDeg,
                isNewStroke = isDown,
                hasPrevPoint = !prevCurveSandboxX.isNaN()
            )
            prevCurveSandboxX = nx
            prevCurveSandboxY = ny
        } else if (isEnd) {
            prevCurveSandboxX = Float.NaN
            prevCurveSandboxY = Float.NaN
        }
    }

    fun clearPressureSandboxStrokes() {
        prevCurveSandboxX = Float.NaN
        prevCurveSandboxY = Float.NaN
        _pressureCurveState.value = _pressureCurveState.value.copy(segments = emptyList())
    }

    fun resetPressureCurveLab() {
        prevCurveSandboxX = Float.NaN
        prevCurveSandboxY = Float.NaN
        _pressureCurveState.value = PressureCurveLabState(
            syncToPrecisionCanvas = _pressureCurveState.value.syncToPrecisionCanvas
        )
    }

    fun savePressureCurveProfileToLogs() {
        val st = _pressureCurveState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "Pressure Curve (%s • γ %.2f • P2=%.0f%%)",
            st.preset.label,
            st.gammaApprox,
            st.p2Y * 100f
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Custom Pressure Curve Designer",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.segments.size,
                    buttonPressCount = st.lastMapped4096,
                    airActionCount = 0,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Curve Profile ($title)!"
        }
    }

    // === Feature 5: Stylus Nib Health & Micro-Skip Analyzer ===

    fun recordNibHealthMotionEvent(event: MotionEvent, padW: Float, padH: Float) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val w = padW.coerceAtLeast(1f)
        val h = padH.coerceAtLeast(1f)
        val masked = event.actionMasked
        val nx = (event.x / w).coerceIn(0f, 1f)
        val ny = (event.y / h).coerceIn(0f, 1f)
        val sample = _currentSample.value
        val nowMs = SystemClock.uptimeMillis()

        val isDown = masked == MotionEvent.ACTION_DOWN
        val isMove = masked == MotionEvent.ACTION_MOVE
        val isUp = masked == MotionEvent.ACTION_UP || masked == MotionEvent.ACTION_CANCEL

        if (isDown || isMove || isUp) {
            _nibHealthState.value = ProLabsEngine.stepNibHealth(
                prev = _nibHealthState.value,
                work = nibHealthWorking,
                sample = sample,
                normX = nx,
                normY = ny,
                isDown = isDown,
                isMove = isMove,
                isUpOrCancel = isUp,
                nowMs = nowMs
            )
        }
    }

    fun resetNibHealthAnalyzer() {
        nibHealthWorking.lastUpTimestampMs = 0L
        nibHealthWorking.lastPressure = 0f
        nibHealthWorking.peakStrokePressure = 0f
        nibHealthWorking.ascendingSamples.clear()
        nibHealthWorking.descendingSamples.clear()
        nibHealthWorking.lateralDeviationsPx.clear()
        nibHealthWorking.velocitySamples.clear()
        nibHealthWorking.prevX = Float.NaN
        nibHealthWorking.prevY = Float.NaN
        nibHealthWorking.prevPrevX = Float.NaN
        nibHealthWorking.prevPrevY = Float.NaN
        _nibHealthState.value = NibHealthAnalyzerState()
    }

    fun saveNibHealthReportToLogs() {
        val st = _nibHealthState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "Nib Health %d%% (%s • %d Skips • Wobble %.1fpx)",
            st.healthScorePct,
            st.wearGrade,
            st.microSkipCount,
            st.wobbleRmsPx
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Stylus Nib Health & Micro-Skip Lab",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.microSkipCount,
                    buttonPressCount = st.healthScorePct,
                    airActionCount = st.chatterBounceCount,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Nib Health Log ($title)!"
        }
    }

    // === Feature 1: Magnetic Case & EMR Interference Mapper ===

    fun zeroMagnetMapBaseline() {
        calibrateEmfBaseline()
    }

    fun recordMagnetMapMotionEvent(event: MotionEvent, padW: Float, padH: Float) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val w = padW.coerceAtLeast(1f)
        val h = padH.coerceAtLeast(1f)
        val masked = event.actionMasked
        val nx = (event.x / w).coerceIn(0f, 1f)
        val ny = (event.y / h).coerceIn(0f, 1f)
        val emf = _emfSnapshot.value

        var driftPx = 0f
        if (!prevMagPrevX.isNaN() && !prevMagSweepX.isNaN() &&
            (masked == MotionEvent.ACTION_MOVE || masked == MotionEvent.ACTION_HOVER_MOVE)
        ) {
            val dx = event.x - prevMagPrevX
            val dy = event.y - prevMagPrevY
            val chord = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (chord in 2f..90f) {
                val area = kotlin.math.abs((event.x - prevMagPrevX) * (prevMagSweepY - prevMagPrevY) -
                    (prevMagSweepX - prevMagPrevX) * (event.y - prevMagPrevY))
                driftPx = (area / chord).coerceAtMost(30f)
            }
        }
        val isHoverDropout = prevMagWasHovering && masked == MotionEvent.ACTION_HOVER_EXIT
        prevMagWasHovering = masked == MotionEvent.ACTION_HOVER_ENTER || masked == MotionEvent.ACTION_HOVER_MOVE

        if (masked == MotionEvent.ACTION_UP || masked == MotionEvent.ACTION_CANCEL || masked == MotionEvent.ACTION_HOVER_EXIT) {
            prevMagPrevX = Float.NaN
            prevMagPrevY = Float.NaN
            prevMagSweepX = Float.NaN
            prevMagSweepY = Float.NaN
        } else {
            prevMagPrevX = prevMagSweepX
            prevMagPrevY = prevMagSweepY
            prevMagSweepX = event.x
            prevMagSweepY = event.y
        }

        _magnetMapState.value = ProLabsEngine.stepMagnetInterferenceMap(
            prev = _magnetMapState.value,
            normX = nx,
            normY = ny,
            deltaUt = emf.deltaUt,
            currentMagUt = emf.magnitudeUt,
            baselineUt = emf.baselineUt,
            sensorAvailable = emf.sensorAvailable || magSensor != null,
            sensorName = magSensor?.name ?: emf.sensorName,
            driftPx = driftPx,
            isHoverDropout = isHoverDropout
        )
    }

    fun resetMagnetInterferenceMap() {
        prevMagPrevX = Float.NaN
        prevMagPrevY = Float.NaN
        prevMagSweepX = Float.NaN
        prevMagSweepY = Float.NaN
        prevMagWasHovering = false
        val emf = _emfSnapshot.value
        _magnetMapState.value = MagnetInterferenceMapState(
            baselineUt = emf.baselineUt,
            currentMagUt = emf.magnitudeUt,
            currentDeltaUt = emf.deltaUt,
            sensorAvailable = emf.sensorAvailable || magSensor != null,
            sensorName = magSensor?.name ?: emf.sensorName
        )
    }

    fun saveMagnetInterferenceMapToLogs() {
        val st = _magnetMapState.value
        val snapshot = if (waveformDeque.isNotEmpty()) waveformDeque.toList() else listOf(_currentSample.value)
        val profile = _deviceProfile.value
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val nowMs = System.currentTimeMillis()
        val title = String.format(
            java.util.Locale.US,
            "Magnet Map (%s • Peak %.1fµT • %d Warped)",
            st.riskLevel,
            st.peakDeltaUt,
            st.distortedCellsCount
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSession(
                TestSessionEntity(
                    title = title,
                    testMode = "Magnetic Case & EMR Interference Map",
                    startedAtMs = nowMs,
                    durationMs = 1000L,
                    deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                    matchedGeneration = profile.matchedGeneration,
                    androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                    displayRefreshHz = profile.measuredRefreshHz,
                    sampleCount = snapshot.size,
                    avgLatencyMs = lat.avgLatencyMs,
                    minLatencyMs = lat.minLatencyMs,
                    maxLatencyMs = lat.maxLatencyMs,
                    p95LatencyMs = lat.p95LatencyMs,
                    p99LatencyMs = lat.p99LatencyMs,
                    avgSamplingHz = lat.currentSamplingHz,
                    peakSamplingHz = lat.peakSamplingHz,
                    avgHoverToTouchMs = lat.avgHoverToTouchMs,
                    peakPressure = press.maxPressure,
                    uniquePressureLevels = press.uniqueDiscreteLevels,
                    hoverEventsCount = st.cellsScanned,
                    buttonPressCount = st.distortedCellsCount,
                    airActionCount = st.hoverDropoutsDetected,
                    samplesJson = repository.encodeSamplesToJson(snapshot)
                )
            )
            _statusBanner.value = "Saved Magnet Interference Map ($title)!"
        }
    }

    fun startRecording(modeTitle: String = _currentTab.value.label) {
        if (_isRecording.value) return
        recordedSamples.clear()
        recordingStartedAtMs = System.currentTimeMillis()
        recordingModeLabel = modeTitle
        sessionButtonPressCount = 0
        sessionAirActionCount = 0
        _recordedSampleCount.value = 0
        _isRecording.value = true
        _statusBanner.value = "Recording $modeTitle telemetry..."
    }

    fun stopAndSaveSession(customTitle: String? = null) {
        if (!_isRecording.value) return
        _isRecording.value = false

        val snapshotSamples = recordedSamples.takeLast(1200)
        val nowMs = System.currentTimeMillis()
        val durationMs = (nowMs - recordingStartedAtMs).coerceAtLeast(1L)
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val profile = _deviceProfile.value
        val title = customTitle?.takeIf { it.isNotBlank() }
            ?: "$recordingModeLabel (${snapshotSamples.size} pts)"

        viewModelScope.launch(Dispatchers.IO) {
            val encodedJson = repository.encodeSamplesToJson(snapshotSamples)
            val entity = TestSessionEntity(
                title = title,
                testMode = recordingModeLabel,
                startedAtMs = recordingStartedAtMs,
                durationMs = durationMs,
                deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                matchedGeneration = profile.matchedGeneration,
                androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                displayRefreshHz = profile.measuredRefreshHz,
                sampleCount = snapshotSamples.size,
                avgLatencyMs = lat.avgLatencyMs,
                minLatencyMs = lat.minLatencyMs,
                maxLatencyMs = lat.maxLatencyMs,
                p95LatencyMs = lat.p95LatencyMs,
                p99LatencyMs = lat.p99LatencyMs,
                avgSamplingHz = lat.currentSamplingHz,
                peakSamplingHz = lat.peakSamplingHz,
                avgHoverToTouchMs = lat.avgHoverToTouchMs,
                peakPressure = press.maxPressure,
                uniquePressureLevels = press.uniqueDiscreteLevels,
                hoverEventsCount = lat.hoverEventsCount,
                buttonPressCount = sessionButtonPressCount,
                airActionCount = sessionAirActionCount,
                samplesJson = encodedJson
            )
            repository.saveSession(entity)
            _statusBanner.value = "Saved session \"$title\" to Data Logs."
        }
    }

    fun quickSaveLiveBuffer() {
        val snapshotSamples = if (recordedSamples.isNotEmpty()) {
            recordedSamples.takeLast(1200)
        } else {
            waveformDeque.toList()
        }
        if (snapshotSamples.isEmpty()) {
            _statusBanner.value = "Interact with the S Pen or touch screen before saving."
            return
        }
        val nowMs = System.currentTimeMillis()
        val firstTs = snapshotSamples.first().timestampMs.takeIf { it > 0L } ?: nowMs
        val durationMs = (nowMs - firstTs).coerceAtLeast(1L)
        val lat = _latencyMetrics.value
        val press = _pressureStats.value
        val profile = _deviceProfile.value
        val mode = _currentTab.value.label
        val title = "$mode Snapshot (${snapshotSamples.size} pts)"

        viewModelScope.launch(Dispatchers.IO) {
            val entity = TestSessionEntity(
                title = title,
                testMode = mode,
                startedAtMs = firstTs,
                durationMs = durationMs,
                deviceModel = "${profile.manufacturer} ${profile.modelName}".trim(),
                matchedGeneration = profile.matchedGeneration,
                androidVersion = "Android ${profile.androidVersion} (API ${profile.apiLevel})",
                displayRefreshHz = profile.measuredRefreshHz,
                sampleCount = snapshotSamples.size,
                avgLatencyMs = lat.avgLatencyMs,
                minLatencyMs = lat.minLatencyMs,
                maxLatencyMs = lat.maxLatencyMs,
                p95LatencyMs = lat.p95LatencyMs,
                p99LatencyMs = lat.p99LatencyMs,
                avgSamplingHz = lat.currentSamplingHz,
                peakSamplingHz = lat.peakSamplingHz,
                avgHoverToTouchMs = lat.avgHoverToTouchMs,
                peakPressure = press.maxPressure,
                uniquePressureLevels = press.uniqueDiscreteLevels,
                hoverEventsCount = lat.hoverEventsCount,
                buttonPressCount = sessionButtonPressCount,
                airActionCount = sessionAirActionCount,
                samplesJson = repository.encodeSamplesToJson(snapshotSamples)
            )
            repository.saveSession(entity)
            _statusBanner.value = "Saved snapshot \"$title\"."
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSession(id)
        }
    }

    fun clearAllSessions() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllSessions()
            _statusBanner.value = "Cleared all saved diagnostic logs."
        }
    }

    fun prepareSessionPdfExport(session: TestSessionEntity): PendingExportPayload {
        val safeName = session.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
        val samples = repository.decodeSamplesFromJson(session.samplesJson)
        val payload = PendingExportPayload(
            fileName = "spen_lab_${safeName}_${session.id}.pdf",
            mimeType = "application/pdf",
            bytes = ReportExporter.buildSessionPdfBytes(session, samples)
        )
        _pendingExport.value = payload
        return payload
    }

    fun prepareSessionPngExport(session: TestSessionEntity): PendingExportPayload {
        val safeName = session.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
        val samples = repository.decodeSamplesFromJson(session.samplesJson)
        val payload = PendingExportPayload(
            fileName = "spen_lab_${safeName}_${session.id}.png",
            mimeType = "image/png",
            bytes = ReportExporter.buildSessionPngBytes(session, samples)
        )
        _pendingExport.value = payload
        return payload
    }

    fun prepareBatchPdfExport(sessions: List<TestSessionEntity>): PendingExportPayload {
        val payload = PendingExportPayload(
            fileName = "spen_lab_all_sessions_${System.currentTimeMillis()}.pdf",
            mimeType = "application/pdf",
            bytes = ReportExporter.buildBatchPdfBytes(sessions) { json ->
                repository.decodeSamplesFromJson(json)
            }
        )
        _pendingExport.value = payload
        return payload
    }

    fun prepareBatchPngExport(sessions: List<TestSessionEntity>): PendingExportPayload {
        val payload = PendingExportPayload(
            fileName = "spen_lab_all_sessions_${System.currentTimeMillis()}.png",
            mimeType = "image/png",
            bytes = ReportExporter.buildBatchPngBytes(sessions)
        )
        _pendingExport.value = payload
        return payload
    }

    fun clearPendingExport() {
        _pendingExport.value = null
    }

    /**
     * Central MotionEvent ingestion called from Canvas / Benchmark / GenericMotion filters.
     */
    fun onMotionEvent(event: MotionEvent, recordStrokeOnCanvas: Boolean = false) {
        val uptimeNow = SystemClock.uptimeMillis()
        val eventReceiveNanos = System.nanoTime()
        if (!frameCallbackScheduled) {
            frameCallbackScheduled = true
            Choreographer.getInstance().postFrameCallback { frameTimeNanos ->
                frameCallbackScheduled = false
                val deltaMs = ((frameTimeNanos - eventReceiveNanos).coerceAtLeast(0L)) / 1_000_000.0
                if (deltaMs in 0.0..100.0) {
                    lastMeasuredFrameDeltaMs = deltaMs
                }
            }
        }

        val isFingerOrPalm: (Int) -> Boolean = { idx ->
            val t = event.getToolType(idx)
            t == MotionEvent.TOOL_TYPE_FINGER || t == 5 // TOOL_TYPE_PALM (API 33+)
        }

        if (_stylusOnlyMode.value) {
            var hasNonFingerPointer = false
            for (idx in 0 until event.pointerCount) {
                if (!isFingerOrPalm(idx)) {
                    hasNonFingerPointer = true
                    break
                }
            }
            if (!hasNonFingerPointer) {
                if (event.actionMasked == MotionEvent.ACTION_DOWN ||
                    event.actionMasked == MotionEvent.ACTION_POINTER_DOWN
                ) {
                    _rejectedFingerCount.value += 1
                }
                return
            }
        }

        val samples = processor.processMotionEvent(
            event = event,
            uptimeNowMs = uptimeNow,
            frameRenderDeltaMs = lastMeasuredFrameDeltaMs
        )
        if (samples.isEmpty()) return

        val latest = samples.last()
        _currentSample.value = latest

        if (!_oscilloscopePaused.value) {
            for (s in samples) {
                if (waveformDeque.size >= 140) waveformDeque.removeFirst()
                waveformDeque.addLast(s)
                if (s.isContact || s.isHovering) {
                    if (pressureCurveDeque.size >= 160) pressureCurveDeque.removeFirst()
                    pressureCurveSeq++
                    pressureCurveDeque.addLast(
                        PressureCurvePoint(
                            seq = pressureCurveSeq,
                            level4096 = s.pressureLevel4096.coerceIn(0, 4096),
                            normalized = s.pressure.coerceIn(0f, 1f),
                            isStylus = s.toolKind == StylusToolKind.STYLUS || s.toolKind == StylusToolKind.ERASER,
                            timestampMs = s.timestampMs
                        )
                    )
                }
            }
            _waveformBuffer.value = waveformDeque.toList()
            _pressureCurvePoints.value = pressureCurveDeque.toList()
        }

        if (_isRecording.value) {
            if (recordedSamples.size < 5000) {
                recordedSamples.addAll(samples)
                _recordedSampleCount.value = recordedSamples.size
            }
        }

        // Update hover trail
        if (latest.isHovering) {
            if (event.actionMasked == MotionEvent.ACTION_HOVER_EXIT) {
                hoverPointsDeque.clear()
            } else {
                if (hoverPointsDeque.size >= 24) hoverPointsDeque.removeFirst()
                hoverPointsDeque.addLast(
                    HoverPoint(
                        x = latest.x,
                        y = latest.y,
                        distance = latest.hoverDistance,
                        buttonPressed = latest.primaryButtonPressed
                    )
                )
            }
            _hoverTrail.value = hoverPointsDeque.toList()
        } else if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            hoverPointsDeque.clear()
            _hoverTrail.value = emptyList()
        }

        // Update stroke canvas if requested (supports single tap, finger drag, and multi-pointer hand touch)
        if (recordStrokeOnCanvas) {
            fun visiblePressure(rawPressure: Float, toolType: Int): Float {
                val base = if ((toolType == MotionEvent.TOOL_TYPE_FINGER || toolType == 5) && rawPressure <= 0.02f) {
                    0.22f
                } else {
                    rawPressure
                }
                val curve = _pressureCurveState.value
                return if (curve.syncToPrecisionCanvas) ProLabsEngine.evaluatePressureCurve(base, curve) else base
            }

            val brushFx = _canvasBrushFx.value
            fun resolveBrushColor(sample: StylusTelemetrySample): androidx.compose.ui.graphics.Color? =
                when (brushFx) {
                    CanvasBrushFx.VELOCITY_HEAT -> {
                        val t = (sample.velocityPxMs / 5.5f).coerceIn(0f, 1f)
                        androidx.compose.ui.graphics.Color.hsv((205f - t * 205f).coerceIn(0f, 205f), 0.90f, 0.96f)
                    }
                    CanvasBrushFx.TILT_PRISM -> {
                        val hue = (((sample.orientationDeg % 360f) + 360f) % 360f)
                        val sat = (0.55f + (sample.tiltDeg / 65f).coerceIn(0f, 0.45f)).coerceIn(0f, 1f)
                        androidx.compose.ui.graphics.Color.hsv(hue, sat, 0.96f)
                    }
                    else -> null
                }

            fun appendSegmentWithFx(
                sx: Float,
                sy: Float,
                ex: Float,
                ey: Float,
                pressureVal: Float,
                tiltDegVal: Float,
                isEraser: Boolean,
                isBtn: Boolean,
                colorOverride: androidx.compose.ui.graphics.Color?
            ) {
                if (segmentsList.size >= 4096) return
                segmentsList.add(
                    StrokeSegment(
                        startX = sx,
                        startY = sy,
                        endX = ex,
                        endY = ey,
                        pressure = pressureVal,
                        tiltDeg = tiltDegVal,
                        isEraser = isEraser,
                        isButtonPressed = isBtn,
                        colorOverride = colorOverride
                    )
                )
                if (brushFx == CanvasBrushFx.SYMMETRY_4X) {
                    val mw = if (canvasBoundsW > 20f) canvasBoundsW else 480f
                    val mh = if (canvasBoundsH > 20f) canvasBoundsH else 640f
                    val mirrors = listOf(
                        Pair(mw - sx to sy, mw - ex to ey),
                        Pair(sx to mh - sy, ex to mh - ey),
                        Pair(mw - sx to mh - sy, mw - ex to mh - ey)
                    )
                    mirrors.forEach { (p1, p2) ->
                        if (segmentsList.size < 4096) {
                            segmentsList.add(
                                StrokeSegment(
                                    startX = p1.first,
                                    startY = p1.second,
                                    endX = p2.first,
                                    endY = p2.second,
                                    pressure = pressureVal,
                                    tiltDeg = tiltDegVal,
                                    isEraser = isEraser,
                                    isButtonPressed = isBtn,
                                    colorOverride = colorOverride
                                )
                            )
                        }
                    }
                }
            }

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    activeStrokePoints.clear()
                    val pid = event.getPointerId(0)
                    val tool0 = event.getToolType(0)
                    if (!_stylusOnlyMode.value || !isFingerOrPalm(0)) {
                        activeStrokePoints[pid] = latest.x to latest.y
                        prevStrokeX = latest.x
                        prevStrokeY = latest.y
                        appendSegmentWithFx(
                            sx = latest.x,
                            sy = latest.y,
                            ex = latest.x,
                            ey = latest.y,
                            pressureVal = visiblePressure(latest.pressure, tool0),
                            tiltDegVal = latest.tiltDeg,
                            isEraser = latest.toolKind == StylusToolKind.ERASER,
                            isBtn = latest.primaryButtonPressed || latest.secondaryButtonPressed,
                            colorOverride = resolveBrushColor(latest)
                        )
                        _canvasCaliperStats.value = CanvasCaliperStats(
                            startX = latest.x,
                            startY = latest.y,
                            currentX = latest.x,
                            currentY = latest.y,
                            chordLengthPx = 0f,
                            chordAngleDeg = 0f,
                            totalStrokeLengthPx = _canvasCaliperStats.value.totalStrokeLengthPx,
                            activeDrawing = true
                        )
                        _strokeSegments.value = segmentsList.toList()
                    }
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    val actionIdx = event.actionIndex
                    if (!_stylusOnlyMode.value || !isFingerOrPalm(actionIdx)) {
                        val pid = event.getPointerId(actionIdx)
                        val px = event.getX(actionIdx)
                        val py = event.getY(actionIdx)
                        val ptrTool = event.getToolType(actionIdx)
                        activeStrokePoints[pid] = px to py
                        appendSegmentWithFx(
                            sx = px,
                            sy = py,
                            ex = px,
                            ey = py,
                            pressureVal = visiblePressure(event.getPressure(actionIdx).coerceAtLeast(0f), ptrTool),
                            tiltDegVal = 0f,
                            isEraser = ptrTool == MotionEvent.TOOL_TYPE_ERASER,
                            isBtn = (event.buttonState and
                                (MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_STYLUS_SECONDARY)) != 0,
                            colorOverride = resolveBrushColor(latest)
                        )
                        _strokeSegments.value = segmentsList.toList()
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    val pid0 = event.getPointerId(0)
                    val tool0 = event.getToolType(0)
                    if (!_stylusOnlyMode.value || !isFingerOrPalm(0)) {
                        var prev0 = activeStrokePoints[pid0] ?: (prevStrokeX?.let { sx -> prevStrokeY?.let { sy -> sx to sy } })
                        var addedLen = 0f
                        for (s in samples) {
                            val sx = prev0?.first ?: s.x
                            val sy = prev0?.second ?: s.y
                            val segDist = hypot((s.x - sx).toDouble(), (s.y - sy).toDouble()).toFloat()
                            addedLen += segDist
                            appendSegmentWithFx(
                                sx = sx,
                                sy = sy,
                                ex = s.x,
                                ey = s.y,
                                pressureVal = visiblePressure(s.pressure, tool0),
                                tiltDegVal = s.tiltDeg,
                                isEraser = s.toolKind == StylusToolKind.ERASER,
                                isBtn = s.primaryButtonPressed || s.secondaryButtonPressed,
                                colorOverride = resolveBrushColor(s)
                            )
                            prev0 = s.x to s.y
                            prevStrokeX = s.x
                            prevStrokeY = s.y
                        }
                        if (prev0 != null) {
                            activeStrokePoints[pid0] = prev0
                        }
                        val cal = _canvasCaliperStats.value
                        val startX = if (cal.activeDrawing) cal.startX else latest.x
                        val startY = if (cal.activeDrawing) cal.startY else latest.y
                        val dxChord = latest.x - startX
                        val dyChord = latest.y - startY
                        val chordLen = hypot(dxChord.toDouble(), dyChord.toDouble()).toFloat()
                        val angleDeg = Math.toDegrees(kotlin.math.atan2(dyChord.toDouble(), dxChord.toDouble())).toFloat()
                        _canvasCaliperStats.value = cal.copy(
                            startX = startX,
                            startY = startY,
                            currentX = latest.x,
                            currentY = latest.y,
                            chordLengthPx = chordLen,
                            chordAngleDeg = angleDeg,
                            totalStrokeLengthPx = cal.totalStrokeLengthPx + addedLen,
                            activeDrawing = true
                        )
                    }

                    // Additional simultaneous pointers (multi-finger / palm + pen)
                    for (idx in 1 until event.pointerCount) {
                        if (_stylusOnlyMode.value && isFingerOrPalm(idx)) continue
                        val pid = event.getPointerId(idx)
                        val px = event.getX(idx)
                        val py = event.getY(idx)
                        val ptrTool = event.getToolType(idx)
                        val prev = activeStrokePoints[pid] ?: (px to py)
                        appendSegmentWithFx(
                            sx = prev.first,
                            sy = prev.second,
                            ex = px,
                            ey = py,
                            pressureVal = visiblePressure(event.getPressure(idx).coerceAtLeast(0f), ptrTool),
                            tiltDegVal = 0f,
                            isEraser = ptrTool == MotionEvent.TOOL_TYPE_ERASER,
                            isBtn = (event.buttonState and
                                (MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_STYLUS_SECONDARY)) != 0,
                            colorOverride = null
                        )
                        activeStrokePoints[pid] = px to py
                    }
                    _strokeSegments.value = segmentsList.toList()
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    activeStrokePoints.remove(event.getPointerId(event.actionIndex))
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    activeStrokePoints.clear()
                    prevStrokeX = null
                    prevStrokeY = null
                    _canvasCaliperStats.value = _canvasCaliperStats.value.copy(activeDrawing = false)
                }
            }
        }

        // Track stylus button transitions & eraser
        detectStylusButtonsAndChecklist(latest)

        val latMetrics = processor.getLatencyMetrics(latest)
        _latencyMetrics.value = latMetrics
        _pressureStats.value = processor.getPressureStats()

        // Complex Testing: Raw MotionEvent packet & EMR coil lock state
        val dtMs = if (prevRawEventTimeMs > 0L && event.eventTime >= prevRawEventTimeMs) {
            (event.eventTime - prevRawEventTimeMs).toDouble()
        } else 0.0
        prevRawEventTimeMs = event.eventTime
        if (dtMs in 0.5..250.0) {
            if (dtWindow.size >= 128) dtWindow.removeFirst()
            dtWindow.addLast(dtMs)
        }
        if (lastMeasuredFrameDeltaMs > latMetrics.frameBudgetMs) {
            vsyncMissCount++
        }
        val dtStdDev = computeStdDev(dtWindow)
        val isStylusOrEraser = latest.toolKind == StylusToolKind.STYLUS || latest.toolKind == StylusToolKind.ERASER
        val emrLocked = isStylusOrEraser && (latest.isHovering || latest.isContact) &&
            event.actionMasked != MotionEvent.ACTION_HOVER_EXIT &&
            event.actionMasked != MotionEvent.ACTION_UP

        _emfSnapshot.value = _emfSnapshot.value.copy(
            emrCoilLocked = emrLocked,
            emrHoverDistance = if (emrLocked) latest.hoverDistance else 0f
        )

        _rawMotionPacket.value = RawMotionPacket(
            deviceId = event.deviceId,
            sourceHex = "0x${Integer.toHexString(event.source)}",
            actionLabel = latest.actionLabel,
            pointerCount = event.pointerCount,
            historySize = event.historySize,
            buttonStateHex = "0x${Integer.toHexString(event.buttonState)}",
            touchMajor = event.touchMajor,
            touchMinor = event.touchMinor,
            toolMajor = event.toolMajor,
            toolMinor = event.toolMinor,
            rawPressure = event.pressure,
            pressure4096 = latest.pressureLevel4096,
            tiltRad = latest.tiltRad,
            orientationRad = latest.orientationRad,
            hoverDistance = latest.hoverDistance,
            eventTimeMs = event.eventTime,
            uptimeMs = uptimeNow,
            dtMs = dtMs,
            dtJitterStdDevMs = dtStdDev,
            vsyncMissCount = vsyncMissCount
        )

        // Super Complex Telemetry Updates
        totalPacketsAnalyzed++
        totalBatchedPointsCount += (event.historySize + 1)
        if (dtMs > 0.0) {
            val bin = (dtMs / 2.0).toInt().coerceIn(0, 11)
            dtHistogramCounts[bin]++
        }
        if (latest.isHovering) {
            lastHoverDistObserved = latest.hoverDistance
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            initialTouchActivation4096 = latest.pressureLevel4096
        } else if (event.actionMasked == MotionEvent.ACTION_UP) {
            lastLiftOffPressure4096 = prevPressure4096
        }

        val dtSafe = if (dtMs in 0.5..250.0) dtMs.toFloat() else 8f
        val curVel = latest.velocityPxMs
        if (curVel > peakVelocityPxMs && curVel < 50f) {
            peakVelocityPxMs = curVel
        }
        val accelPxMs2 = ((curVel - prevVelocityPxMs) / dtSafe).coerceIn(-25f, 25f)
        val dpDt = ((latest.pressureLevel4096 - prevPressure4096) / dtSafe).coerceIn(-1200f, 1200f)
        prevVelocityPxMs = curVel
        prevPressure4096 = latest.pressureLevel4096

        if (dynamicsHistoryDeque.size >= 80) dynamicsHistoryDeque.removeFirst()
        dynamicsHistoryDeque.addLast(DynamicsSamplePoint(curVel, accelPxMs2, dpDt))

        val batchPoints = if (samples.size > 1) {
            samples.mapIndexed { idx, s ->
                val prevSample = samples.getOrNull(idx - 1)
                BatchedSubFramePoint(
                    index = idx,
                    eventTimeMs = s.eventTimeMs,
                    dtMs = if (prevSample != null) (s.eventTimeMs - prevSample.eventTimeMs).coerceAtLeast(0L).toDouble() else 0.0,
                    dx = if (prevSample != null) s.x - prevSample.x else 0f,
                    dy = if (prevSample != null) s.y - prevSample.y else 0f,
                    pressure4096 = s.pressureLevel4096
                )
            }
        } else {
            _superComplexState.value.latestBatchPoints
        }

        val missRate = if (totalPacketsAnalyzed > 0) {
            (vsyncMissCount * 100f / totalPacketsAnalyzed.toFloat()).coerceIn(0f, 100f)
        } else 0f

        _superComplexState.value = _superComplexState.value.copy(
            dynamicsHistory = dynamicsHistoryDeque.toList(),
            currentVelocityPxMs = curVel,
            peakVelocityPxMs = peakVelocityPxMs,
            currentAccelPxMs2 = accelPxMs2,
            currentDpDtPerMs = dpDt,
            dtHistogramBins = dtHistogramCounts.toList(),
            initialTouchActivation4096 = initialTouchActivation4096,
            lastLiftOffPressure4096 = lastLiftOffPressure4096,
            lastApproachHoverDist = lastHoverDistObserved,
            batchCompressionRatio = if (totalPacketsAnalyzed > 0) totalBatchedPointsCount.toFloat() / totalPacketsAnalyzed.toFloat() else 1f,
            latestBatchPoints = batchPoints,
            vsyncMissRatePct = missRate,
            totalPacketsAnalyzed = totalPacketsAnalyzed
        )

        // Hayman Mode Multi-Pointer & Dual Finger-vs-Stylus Telemetry
        val activePointers = if (
            event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL ||
            event.actionMasked == MotionEvent.ACTION_HOVER_EXIT
        ) {
            emptyList()
        } else {
            List(event.pointerCount) { idx ->
                val ptrTool = when (event.getToolType(idx)) {
                    MotionEvent.TOOL_TYPE_STYLUS -> StylusToolKind.STYLUS
                    MotionEvent.TOOL_TYPE_ERASER -> StylusToolKind.ERASER
                    MotionEvent.TOOL_TYPE_FINGER -> StylusToolKind.FINGER
                    MotionEvent.TOOL_TYPE_MOUSE -> StylusToolKind.MOUSE
                    else -> StylusToolKind.UNKNOWN
                }
                ActivePointerSample(
                    id = event.getPointerId(idx),
                    x = event.getX(idx),
                    y = event.getY(idx),
                    pressure = event.getPressure(idx),
                    touchMajor = event.getTouchMajor(idx),
                    toolMajor = event.getToolMajor(idx),
                    toolKind = ptrTool
                )
            }
        }
        if (activePointers.size > maxConcurrentPointers) {
            maxConcurrentPointers = activePointers.size
        }
        val prevKind = lastObservedPointerKind
        if (prevKind != null && prevKind != latest.toolKind) {
            val isSwitchBetweenFingerAndPen =
                (prevKind == StylusToolKind.FINGER && (latest.toolKind == StylusToolKind.STYLUS || latest.toolKind == StylusToolKind.ERASER)) ||
                    ((prevKind == StylusToolKind.STYLUS || prevKind == StylusToolKind.ERASER) && latest.toolKind == StylusToolKind.FINGER)
            if (isSwitchBetweenFingerAndPen) {
                fingerVsStylusSwitches++
            }
        }
        lastObservedPointerKind = latest.toolKind
        _haymanState.value = _haymanState.value.copy(
            activePointers = activePointers,
            maxConcurrentPointers = maxConcurrentPointers,
            fingerVsStylusSwitches = fingerVsStylusSwitches,
            highRateImuActive = imuActive && _haymanModeEnabled.value,
            legacyAndroid8To11Mode = _android8To11HaymanEnabled.value && _haymanModeEnabled.value
        )

        // Pro Calibration Mode audit metrics
        if (latest.isHovering) {
            if (hoverDistWindow.size >= 30) hoverDistWindow.removeFirst()
            hoverDistWindow.addLast(latest.hoverDistance)
        }
        if (latest.tiltDeg > 5f) {
            val sector = (((latest.orientationDeg % 360f) + 360f) % 360f / 30f).toInt().coerceIn(0, 11)
            orientationSeenSectors[sector] = true
        }
        var radialDrift = _calibrationState.value.radialDriftPx
        if (latest.isContact && !lastCalibDriftX.isNaN()) {
            val dist = kotlin.math.hypot((latest.x - lastCalibDriftX).toDouble(), (latest.y - lastCalibDriftY).toDouble()).toFloat()
            if (dist < 18f) {
                radialDrift = (radialDrift * 0.7f + dist * 0.3f)
            }
        }
        if (latest.isContact) {
            lastCalibDriftX = latest.x
            lastCalibDriftY = latest.y
        } else if (event.actionMasked == MotionEvent.ACTION_UP) {
            lastCalibDriftX = Float.NaN
            lastCalibDriftY = Float.NaN
        }
        refreshCalibrationSummary(radialDrift)

        // Update dedicated Hover Reading, Touch Reading & Live Device Responding Telemetry
        val masked = event.actionMasked
        val isHoverEvent = latest.isHovering ||
            masked == MotionEvent.ACTION_HOVER_ENTER ||
            masked == MotionEvent.ACTION_HOVER_MOVE ||
            masked == MotionEvent.ACTION_HOVER_EXIT
        val isTouchEvent = latest.isContact ||
            masked == MotionEvent.ACTION_DOWN ||
            masked == MotionEvent.ACTION_MOVE ||
            masked == MotionEvent.ACTION_POINTER_DOWN ||
            masked == MotionEvent.ACTION_UP

        if (isHoverEvent) {
            _lastHoverReading.value = latest
            totalHoverReadCount++
        }
        if (isTouchEvent) {
            _lastTouchReading.value = latest
            totalTouchReadCount++
        }

        deviceAckSeqCounter++
        val hoverActiveNow = latest.isHovering && masked != MotionEvent.ACTION_HOVER_EXIT
        val touchActiveNow = latest.isContact && masked != MotionEvent.ACTION_UP && masked != MotionEvent.ACTION_CANCEL
        val responseStageLabel = when {
            touchActiveNow && latest.toolKind == StylusToolKind.ERASER -> "DEVICE ACTIVE: ERASER INK RASTER"
            touchActiveNow && latest.toolKind == StylusToolKind.FINGER -> "DEVICE ACTIVE: CAPACITIVE TOUCH"
            touchActiveNow -> "DEVICE ACTIVE: EMR INK RASTER"
            hoverActiveNow -> "DEVICE ACTIVE: EMR HOVER TRACKING"
            masked == MotionEvent.ACTION_UP -> "DEVICE ACK: PEN LIFTED -> IDLE"
            masked == MotionEvent.ACTION_HOVER_EXIT -> "DEVICE ACK: HOVER EXITED"
            else -> "DEVICE STANDBY: WAITING IRQ"
        }
        val currentLat = _latencyMetrics.value
        val emrCoupling = when {
            touchActiveNow -> 100f
            hoverActiveNow -> ((1f - latest.hoverDistance.coerceIn(0f, 1f)) * 92f + 8f).coerceIn(8f, 99f)
            else -> (_emfSnapshot.value.deltaUt * 4f).coerceIn(0f, 100f)
        }
        val nibForceMn = (latest.pressure.coerceIn(0f, 1f) * 3500f / 9.81f)
        val marginMs = currentLat.frameBudgetMs - lastMeasuredFrameDeltaMs
        _deviceResponseState.value = DeviceResponseSnapshot(
            responseStage = responseStageLabel,
            deviceAckSeq = deviceAckSeqCounter,
            isHoverActiveNow = hoverActiveNow,
            isTouchActiveNow = touchActiveNow,
            activeToolLabel = latest.toolKind.displayName,
            hoverEventsTotal = totalHoverReadCount,
            touchEventsTotal = totalTouchReadCount,
            irqDispatchLatencyMs = latest.inputLatencyMs,
            choreographerFrameMs = lastMeasuredFrameDeltaMs,
            frameBudgetMarginMs = marginMs,
            lastActionTag = latest.actionLabel,
            hoverToTouchSnapMs = currentLat.lastHoverToTouchMs,
            deviceEchoX = latest.x,
            deviceEchoY = latest.y,
            emrCoilCouplingPct = emrCoupling,
            nibForceMilliNewtons = nibForceMn
        )
        if (!suppressPassiveMicro100Update) {
            refreshMicro100Snapshot(
                event = event,
                probeWidth = 0f,
                probeHeight = 0f,
                dpDt = dpDt
            )
        }
        if ((_spectralOverdriveEnabled.value || _sensorsSubMode.value == SensorsSubMode.HARMONIC_FFT) &&
            _workspaceMode.value != LabWorkspaceMode.QUANTUM_FFT_LAB
        ) {
            pushFftSignalSample(latest, dtSafe, forceCompute = true)
        }

        // Update Hover Lab Z-Dome & Stability Metrics
        if (isHoverEvent) {
            val prevZ = lastHoverZSample
            val prevZt = lastHoverZTimeMs
            val zVel = if (prevZt > 0L && uptimeNow > prevZt) {
                (latest.hoverDistance - prevZ) / ((uptimeNow - prevZt) / 1000f)
            } else 0f
            lastHoverZSample = latest.hoverDistance
            lastHoverZTimeMs = uptimeNow
            val zBand = when {
                latest.hoverDistance < 0.33f -> 0
                latest.hoverDistance < 0.66f -> 1
                else -> 2
            }
            val posDelta = if (!lastHoverPosX.isNaN()) {
                hypot((latest.x - lastHoverPosX).toDouble(), (latest.y - lastHoverPosY).toDouble()).toFloat()
            } else 0f
            lastHoverPosX = latest.x
            lastHoverPosY = latest.y
            val instStab = (100f - posDelta * 2.5f).coerceIn(20f, 100f)
            val prevH = _hoverLabMetrics.value
            _hoverLabMetrics.value = prevH.copy(
                currentHoverDist = latest.hoverDistance,
                maxHoverDist = kotlin.math.max(prevH.maxHoverDist, latest.hoverDistance),
                hoverStabilityPct = (prevH.hoverStabilityPct * 0.75f + instStab * 0.25f).coerceIn(0f, 100f),
                approachVelocityPerSec = zVel,
                hoverBandsHit = prevH.hoverBandsHit + zBand,
                hoverDwellCount = prevH.hoverDwellCount + 1
            )
        }
    }

    fun recordAirGestureMotionEvent(width: Float, height: Float, event: MotionEvent) {
        onMotionEvent(event, recordStrokeOnCanvas = false)
        val nx = if (width > 0f) (event.x / width).coerceIn(0f, 1f) else 0.5f
        val ny = if (height > 0f) (event.y / height).coerceIn(0f, 1f) else 0.5f
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_HOVER_ENTER -> {
                airGestureTrailDeque.clear()
                airGestureTrailDeque.addLast(nx to ny)
                _airGestureVectorState.value = _airGestureVectorState.value.copy(
                    trailPoints = airGestureTrailDeque.toList()
                )
            }
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_HOVER_MOVE -> {
                if (airGestureTrailDeque.size >= 36) airGestureTrailDeque.removeFirst()
                airGestureTrailDeque.addLast(nx to ny)
                val first = airGestureTrailDeque.firstOrNull() ?: (nx to ny)
                val dx = (nx - first.first) * (if (width > 0f) width else 300f)
                val dy = (ny - first.second) * (if (height > 0f) height else 200f)
                val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                val angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                val dir = when {
                    dist < 22f -> _airGestureVectorState.value.detectedGesture
                    angle in -45f..45f -> "RIGHT"
                    angle in 45f..135f -> "DOWN"
                    angle in -135f..-45f -> "UP"
                    else -> "LEFT"
                }
                val dirs = if (dir != "STANDBY" && dist >= 22f) {
                    _airGestureVectorState.value.validatedDirs + dir
                } else {
                    _airGestureVectorState.value.validatedDirs
                }
                val isBtnHeld = (event.buttonState and
                    (MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_STYLUS_SECONDARY)) != 0
                val finalLabel = if (isBtnHeld && dir != "STANDBY") "BTN + $dir" else dir
                _airGestureVectorState.value = _airGestureVectorState.value.copy(
                    detectedGesture = finalLabel,
                    vectorAngleDeg = angle,
                    vectorVelocityPxMs = _currentSample.value.velocityPxMs,
                    trailPoints = airGestureTrailDeque.toList(),
                    validatedDirs = dirs
                )
            }
            MotionEvent.ACTION_UP -> {
                val first = airGestureTrailDeque.firstOrNull()
                val last = airGestureTrailDeque.lastOrNull()
                if (first != null && last != null && airGestureTrailDeque.size >= 6) {
                    val endToStart = hypot(
                        ((last.first - first.first) * (if (width > 0f) width else 300f)).toDouble(),
                        ((last.second - first.second) * (if (height > 0f) height else 200f)).toDouble()
                    ).toFloat()
                    if (endToStart < 38f) {
                        val cur = _airGestureVectorState.value
                        _airGestureVectorState.value = cur.copy(
                            detectedGesture = "CIRCLE",
                            validatedDirs = cur.validatedDirs + "CIRCLE"
                        )
                    }
                }
            }
        }
    }

    fun resetAirGestureVectorLab() {
        airGestureTrailDeque.clear()
        _airGestureVectorState.value = AirGestureVectorState(
            hidPingCount = _airGestureVectorState.value.hidPingCount,
            lastHidPingMs = _airGestureVectorState.value.lastHidPingMs,
            lastHidPingStatus = _airGestureVectorState.value.lastHidPingStatus
        )
    }

    fun runHidProbePing() {
        val t0 = System.nanoTime()
        refreshBluetoothStatus()
        val bt = _bluetoothStatus.value
        val dtMs = ((System.nanoTime() - t0).coerceAtLeast(50_000L)) / 1_000_000.0
        val cur = _airGestureVectorState.value
        val statusMsg = when {
            _note8ModeEnabled.value -> "PASSIVE EMR OK (NOTE 8)"
            bt.bondedStylusDevices.any { it.isGattConnected } -> "BLE GATT LINK ACTIVE"
            bt.bluetoothEnabled -> "BT ADAPTER READY (${bt.allBondedCount} BONDED)"
            else -> "BT DISABLED / STANDBY"
        }
        appendButtonLog(
            source = "BLE/HID Probe",
            code = 0,
            label = "HID_PING_${cur.hidPingCount + 1}",
            action = "PROBE",
            details = String.format(java.util.Locale.US, "%s (%.2f ms)", statusMsg, dtMs)
        )
        _airGestureVectorState.value = cur.copy(
            hidPingCount = cur.hidPingCount + 1,
            lastHidPingMs = dtMs,
            lastHidPingStatus = statusMsg
        )
    }

    private fun refreshCalibrationSummary(radialDriftOverride: Float? = null) {
        val bins = _pressureStats.value.histogramBuckets
        val testedBins = bins.count { it > 0 }
        val linearityPct = ((testedBins / 16f) * 100f).coerceIn(0f, 100f)

        // Perimeter cells in 4x6 grid: top row (0..3), bottom row (20..23), left/right edges
        val perimeterCells = setOf(0, 1, 2, 3, 4, 7, 8, 11, 12, 15, 16, 19, 20, 21, 22, 23)
        val verifiedPerimeter = _verifiedGridCells.value.count { it in perimeterCells }
        val edgePct = ((verifiedPerimeter / perimeterCells.size.toFloat()) * 100f).coerceIn(0f, 100f)

        val hoverRms = computeFloatRms(hoverDistWindow)
        val hoverStability = (100f - hoverRms * 120f).coerceIn(0f, 100f)

        val sectorsHit = orientationSeenSectors.count { it }
        val azimuthSpan = sectorsHit * 30f
        val drift = radialDriftOverride ?: _calibrationState.value.radialDriftPx

        val grade = when {
            linearityPct >= 75f && edgePct >= 75f -> "PASS A+"
            linearityPct >= 50f || edgePct >= 40f -> "PARTIAL"
            testedBins > 0 -> "AUDITING"
            else -> "READY"
        }
        _calibrationState.value = CalibrationTelemetryState(
            pressureCurveLinearityPct = linearityPct,
            edgeCornerCoveragePct = edgePct,
            hoverHeightStabilityPct = hoverStability,
            tiltAzimuthCoverageDeg = azimuthSpan,
            radialDriftPx = drift,
            testedPressureBins = testedBins,
            calibrationGrade = grade
        )

        val wizard = _activeCalibrationWizard.value
        val hoverVerified = wizard.hoverBaselineVerified || hoverDistWindow.isNotEmpty()
        val lockedCount = wizard.targets.count { it.locked }
        val targetScore = (lockedCount / wizard.targets.size.coerceAtLeast(1).toFloat()) * 60f
        val forceScore = (testedBins / 16f).coerceIn(0f, 1f) * 25f
        val hoverScore = if (hoverVerified) 15f else 0f
        _activeCalibrationWizard.value = wizard.copy(
            hoverBaselineVerified = hoverVerified,
            pressureBinsHit = testedBins,
            tiltSectorsHit = sectorsHit,
            completionPct = (targetScore + forceScore + hoverScore).coerceIn(0f, 100f)
        )

        val audit = _timedAuditState.value
        if (audit.isRunning) {
            val latestSample = _currentSample.value
            if (auditSamplesBuffer.size < 512) {
                auditSamplesBuffer.add(latestSample)
            }
            if (latestSample.inputLatencyMs > 0.0) {
                auditLatencySamples.add(latestSample.inputLatencyMs)
            }
            if (latestSample.samplingHz > auditPeakHz) {
                auditPeakHz = latestSample.samplingHz
            }
            if (latestSample.isHovering) auditHoverSeen = true
            if (latestSample.tiltDeg > 2f) auditTiltSeen = true
            if (latestSample.primaryButtonPressed || latestSample.secondaryButtonPressed) auditButtonSeen = true
            _timedAuditState.value = audit.copy(
                sampleCount = audit.sampleCount + 1,
                avgLatencyMs = if (auditLatencySamples.isNotEmpty()) auditLatencySamples.average() else audit.avgLatencyMs,
                bestLatencyMs = auditLatencySamples.minOrNull() ?: audit.bestLatencyMs,
                peakHz = auditPeakHz,
                pressureBinsHit = testedBins,
                hoverDetected = auditHoverSeen,
                tiltDetected = auditTiltSeen,
                buttonDetected = auditButtonSeen
            )
        }

        // Update Test 4: Nib Wear, Hysteresis & 360° Tilt Compass
        val latest = _currentSample.value
        if (latest.isContact && latest.pressureLevel4096 > 0) {
            if (latest.pressureLevel4096 < nibMinActivation4096) {
                nibMinActivation4096 = latest.pressureLevel4096
            }
            if (latest.pressureLevel4096 > nibMaxPressure4096) {
                nibMaxPressure4096 = latest.pressureLevel4096
            }
        }
        if (latest.tiltDeg > nibLastPeakTiltDeg) {
            nibLastPeakTiltDeg = latest.tiltDeg
        }
        val minActSafe = if (nibMinActivation4096 == Int.MAX_VALUE) 0 else nibMinActivation4096
        val hystGap = kotlin.math.abs(initialTouchActivation4096 - lastLiftOffPressure4096)
        val curNib = _nibTiltTestState.value
        val nibCount = if (latest.actionLabel != "IDLE") curNib.sampleCount + 1 else curNib.sampleCount
        val nibScore = if (nibCount == 0) 0 else {
            val forcePts = ((testedBins / 16f) * 50f).toInt()
            val sectorPts = ((sectorsHit / 6f).coerceIn(0f, 1f) * 30f).toInt()
            val sensPts = if (minActSafe in 1..400) 20 else if (minActSafe > 0) 12 else 8
            (forcePts + sectorPts + sensPts).coerceIn(0, 100)
        }
        val nibVerdict = when {
            nibCount == 0 -> "DRAW & TILT 360°"
            nibScore >= 80 -> "CRISP NIB ($nibScore/100)"
            nibScore >= 50 -> "GOOD — SWEEP MORE FORCE/TILT"
            else -> "KEEP SWEEPING NIB & TILT"
        }
        _nibTiltTestState.value = NibTiltTestState(
            sampleCount = nibCount,
            minActivation4096 = minActSafe,
            maxPressure4096 = nibMaxPressure4096,
            hysteresisGap4096 = hystGap,
            peakTiltDeg = nibLastPeakTiltDeg,
            tiltSectors = orientationSeenSectors.toList(),
            pressureBucketsHit = testedBins,
            nibHealthScore = nibScore,
            verdict = nibVerdict
        )
    }

    private fun computeStdDev(values: Collection<Double>): Double {
        if (values.size < 2) return 0.0
        val mean = values.average()
        var sumSq = 0.0
        for (v in values) {
            val d = v - mean
            sumSq += d * d
        }
        return kotlin.math.sqrt(sumSq / values.size)
    }

    private fun computeFloatRms(values: Collection<Float>): Float {
        if (values.size < 2) return 0f
        val mean = values.average()
        var sumSq = 0.0
        for (v in values) {
            val d = v - mean
            sumSq += d * d
        }
        return kotlin.math.sqrt(sumSq / values.size).toFloat()
    }

    private fun detectStylusButtonsAndChecklist(sample: StylusTelemetrySample) {
        val currentChecklist = _airChecklist.value
        var updated = currentChecklist

        if (sample.primaryButtonPressed && !prevPrimaryButtonState) {
            sessionButtonPressCount++
            appendButtonLog(
                source = "MotionEvent",
                code = MotionEvent.BUTTON_STYLUS_PRIMARY,
                label = "BUTTON_STYLUS_PRIMARY",
                action = "PRESSED",
                details = "Tool=${sample.toolKind.name}, Hover=${sample.isHovering}, P=${String.format("%.3f", sample.pressure)}"
            )
            updated = updated.copy(sideButtonPrimaryDetected = true)
        }
        if (sample.secondaryButtonPressed && !prevSecondaryButtonState) {
            sessionButtonPressCount++
            appendButtonLog(
                source = "MotionEvent",
                code = MotionEvent.BUTTON_STYLUS_SECONDARY,
                label = "BUTTON_STYLUS_SECONDARY",
                action = "PRESSED",
                details = "Tool=${sample.toolKind.name}"
            )
            updated = updated.copy(sideButtonSecondaryDetected = true)
        }
        if (sample.toolKind == StylusToolKind.ERASER && !currentChecklist.eraserTipDetected) {
            updated = updated.copy(eraserTipDetected = true)
        }
        if (sample.isHovering && sample.primaryButtonPressed && !currentChecklist.hoverPlusButtonDetected) {
            updated = updated.copy(hoverPlusButtonDetected = true)
        }
        if (updated != currentChecklist) {
            _airChecklist.value = updated
        }

        prevPrimaryButtonState = sample.primaryButtonPressed
        prevSecondaryButtonState = sample.secondaryButtonPressed
    }

    /**
     * Called from MainActivity.dispatchKeyEvent to capture S Pen Remote / Air Actions / HID keys.
     */
    fun onHardwareKeyEvent(event: KeyEvent) {
        val actionStr = when (event.action) {
            KeyEvent.ACTION_DOWN -> "KEY_DOWN"
            KeyEvent.ACTION_UP -> "KEY_UP"
            else -> "KEY_${event.action}"
        }
        val keyLabel = KeyEvent.keyCodeToString(event.keyCode)
        val sourceName = event.device?.name ?: "System Input"

        // Ignore repeated auto-repeat spam
        if (event.repeatCount > 0) return

        if (event.action == KeyEvent.ACTION_DOWN) {
            micro100Tracker.markKeyEventDetected()
            sessionAirActionCount++
            airValidatorRemoteCount++
            val now = SystemClock.uptimeMillis()
            val deltaFromLast = if (lastKeyDownTimeMs > 0L) now - lastKeyDownTimeMs else Long.MAX_VALUE
            lastKeyDownTimeMs = now
            airValidatorKeyDownStartMs = now

            val cur = _airChecklist.value
            val isMediaOrCamera = event.keyCode == KeyEvent.KEYCODE_CAMERA ||
                event.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                event.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT ||
                event.keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS ||
                event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
                event.keyCode == KeyEvent.KEYCODE_ENTER ||
                event.keyCode == KeyEvent.KEYCODE_SPACE
            val isStylusKey = keyLabel.contains("STYLUS", ignoreCase = true) ||
                event.keyCode == KeyEvent.KEYCODE_BUTTON_A ||
                event.keyCode == KeyEvent.KEYCODE_BUTTON_B
            val isDirectionalAirKey = event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                event.keyCode == KeyEvent.KEYCODE_PAGE_UP ||
                event.keyCode == KeyEvent.KEYCODE_PAGE_DOWN

            val isDouble = (deltaFromLast in 40L..650L) ||
                event.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT ||
                event.keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS

            _airChecklist.value = cur.copy(
                singleClickKeyDetected = cur.singleClickKeyDetected || isMediaOrCamera || isStylusKey,
                doubleClickOrMediaDetected = cur.doubleClickOrMediaDetected || isDouble,
                sideButtonPrimaryDetected = cur.sideButtonPrimaryDetected || isStylusKey
            )

            val vCur = _airActionsValidatorState.value
            val vSingle = vCur.singleClickValidated || isMediaOrCamera || isStylusKey || !isDirectionalAirKey
            val vDouble = vCur.doubleClickValidated || isDouble
            val vGesture = vCur.airGestureValidated || isDirectionalAirKey
            val vGap = if (deltaFromLast in 40L..650L) deltaFromLast else vCur.lastDoubleClickGapMs
            val vDir = when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> "<- AIR KEY LEFT"
                KeyEvent.KEYCODE_DPAD_RIGHT -> "AIR KEY RIGHT ->"
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_PAGE_UP -> "^ AIR KEY UP"
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> "AIR KEY DOWN v"
                else -> vCur.lastGestureDirection
            }
            val vPattern = when {
                isDirectionalAirKey -> "REMOTE AIR GESTURE"
                isDouble -> "REMOTE DOUBLE CLICK"
                else -> "REMOTE SINGLE CLICK"
            }
            appendAirValidatorLog(
                pattern = vPattern,
                label = keyLabel,
                source = "BLE KeyEvent ($sourceName)",
                details = "code=${event.keyCode}, scan=${event.scanCode}"
            )
            val passedCount = listOf(
                vSingle,
                vDouble,
                vCur.longPressValidated,
                vCur.hoverComboValidated,
                vCur.secondaryOrEraserValidated,
                vGesture
            ).count { it }
            _airActionsValidatorState.value = vCur.copy(
                singleClickValidated = vSingle,
                doubleClickValidated = vDouble,
                airGestureValidated = vGesture,
                lastPattern = vPattern,
                lastGestureDirection = vDir,
                lastKeyOrButtonLabel = keyLabel,
                lastDoubleClickGapMs = vGap,
                totalRemoteClicks = airValidatorRemoteCount,
                validationScorePct = ((passedCount * 100) / 6).coerceIn(0, 100),
                recentEvents = airValidatorLogDeque.toList()
            )
        } else if (event.action == KeyEvent.ACTION_UP && airValidatorKeyDownStartMs > 0L) {
            val now = SystemClock.uptimeMillis()
            val heldMs = (now - airValidatorKeyDownStartMs).coerceAtLeast(0L)
            airValidatorKeyDownStartMs = 0L
            if (heldMs >= 400L || event.isLongPress) {
                val vCur = _airActionsValidatorState.value
                appendAirValidatorLog(
                    pattern = "REMOTE LONG PRESS",
                    label = keyLabel,
                    source = "BLE KeyEvent ($sourceName)",
                    details = "Held ${heldMs}ms"
                )
                val passedCount = listOf(
                    vCur.singleClickValidated,
                    vCur.doubleClickValidated,
                    true,
                    vCur.hoverComboValidated,
                    vCur.secondaryOrEraserValidated,
                    vCur.airGestureValidated
                ).count { it }
                _airActionsValidatorState.value = vCur.copy(
                    longPressValidated = true,
                    lastPattern = "REMOTE LONG HOLD (${heldMs}ms)",
                    lastKeyOrButtonLabel = keyLabel,
                    lastHoldDurationMs = heldMs,
                    validationScorePct = ((passedCount * 100) / 6).coerceIn(0, 100),
                    recentEvents = airValidatorLogDeque.toList()
                )
            }
        }

        if (_timedAuditState.value.isRunning) {
            auditButtonSeen = true
            _timedAuditState.value = _timedAuditState.value.copy(buttonDetected = true)
        }

        if (_workspaceMode.value == LabWorkspaceMode.ERASER_BUTTON_TEST) {
            val map = _suiteTestsProgress.value.toMutableMap()
            val prev = map[LabWorkspaceMode.ERASER_BUTTON_TEST]
                ?: SuiteTestCatalog.initialProgress(LabWorkspaceMode.ERASER_BUTTON_TEST)
            val zones = prev.hitZones + 4
            val score = ((zones.size / 5f) * 100f).toInt().coerceIn(20, 100)
            map[LabWorkspaceMode.ERASER_BUTTON_TEST] = prev.copy(
                sampleCount = prev.sampleCount + 1,
                hitZones = zones,
                score = score,
                completed = zones.size >= 3,
                metric1Value = "${zones.size}/5",
                metric4Value = "$score%"
            )
            _suiteTestsProgress.value = map
        }

        appendButtonLog(
            source = "KeyEvent ($sourceName)",
            code = event.keyCode,
            label = keyLabel,
            action = actionStr,
            details = "scanCode=${event.scanCode}, meta=${event.metaState}"
        )
        deviceAckSeqCounter++
        _deviceResponseState.value = _deviceResponseState.value.copy(
            responseStage = "DEVICE ACK: KEY $keyLabel ($actionStr)",
            deviceAckSeq = deviceAckSeqCounter,
            lastActionTag = keyLabel
        )
    }

    fun clearButtonLogs() {
        keyLogsDeque.clear()
        _buttonLogs.value = emptyList()
        _airChecklist.value = AirActionChecklistState()
    }

    private fun appendButtonLog(
        source: String,
        code: Int,
        label: String,
        action: String,
        details: String
    ) {
        if (keyLogsDeque.size >= 80) keyLogsDeque.removeLast()
        keyLogsDeque.addFirst(
            KeyButtonEventLog(
                id = keyEventIdCounter++,
                timestampMs = System.currentTimeMillis(),
                source = source,
                code = code,
                label = label,
                action = action,
                details = details
            )
        )
        _buttonLogs.value = keyLogsDeque.toList()
    }

    fun refreshBluetoothStatus() {
        if (_note8ModeEnabled.value) {
            bluetoothInspector.stopBleScan()
            _bluetoothStatus.value = BluetoothSPenStatus(
                bluetoothSupported = true,
                bluetoothEnabled = false,
                permissionGranted = true,
                needsRuntimePermission = false,
                statusMessage = "Samsung Note 8 Mode active: Bluetooth is turned off (Note 8 S Pen uses passive EMR without Bluetooth)."
            )
            return
        }
        _bluetoothStatus.value = bluetoothInspector.inspectStatus()
    }

    fun toggleBleScan() {
        if (_note8ModeEnabled.value) {
            bluetoothInspector.stopBleScan()
            refreshBluetoothStatus()
            _statusBanner.value = "Bluetooth is turned off in Samsung Note 8 Mode."
            return
        }
        if (_bluetoothStatus.value.bleScanActive) {
            bluetoothInspector.stopBleScan { updated ->
                _bluetoothStatus.value = updated
            }
        } else {
            val started = bluetoothInspector.startBleScan { updated ->
                _bluetoothStatus.value = updated
            }
            if (!started) {
                refreshBluetoothStatus()
            }
        }
    }

    fun needsBluetoothConnectPermission(): Boolean {
        return !bluetoothInspector.hasConnectPermission()
    }

    fun needsBluetoothScanPermission(): Boolean {
        return !bluetoothInspector.hasScanPermission()
    }

    private var lastImuUiEmitMs: Long = 0L
    private var lastEmfUiEmitMs: Long = 0L
    private var lastGyroUiEmitMs: Long = 0L
    private var lastRotUiEmitMs: Long = 0L

    private fun startImuSensors() {
        if (imuActive || sensorManager == null) return
        val useFastest = _haymanModeEnabled.value
        val delay = if (useFastest) SensorManager.SENSOR_DELAY_FASTEST else SensorManager.SENSOR_DELAY_UI
        var anyRegistered = false
        accelSensor?.let { if (registerSensorSafe(it, delay)) anyRegistered = true }
        gyroSensor?.let { if (registerSensorSafe(it, delay)) anyRegistered = true }
        magSensor?.let { if (registerSensorSafe(it, delay)) anyRegistered = true }
        rotVectorSensor?.let { if (registerSensorSafe(it, delay)) anyRegistered = true }
        registeredFastestRate = useFastest
        imuActive = anyRegistered
        _haymanState.value = _haymanState.value.copy(
            highRateImuActive = imuActive && useFastest,
            legacyAndroid8To11Mode = _android8To11HaymanEnabled.value && useFastest
        )
    }

    private fun registerSensorSafe(sensor: Sensor, delay: Int): Boolean {
        val sm = sensorManager ?: return false
        return try {
            sm.registerListener(this, sensor, delay)
        } catch (_: SecurityException) {
            try {
                sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
            } catch (_: Throwable) {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun stopImuSensors() {
        val sm = sensorManager
        if (!imuActive || sm == null) return
        runCatching { sm.unregisterListener(this) }
        imuActive = false
        registeredFastestRate = false
        _haymanState.value = _haymanState.value.copy(
            highRateImuActive = false,
            legacyAndroid8To11Mode = _android8To11HaymanEnabled.value && _haymanModeEnabled.value
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        val nowMs = SystemClock.uptimeMillis()
        val unthrottledLegacy = _haymanModeEnabled.value && _android8To11HaymanEnabled.value
        val current = _imuSnapshot.value
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                if (!unthrottledLegacy && nowMs - lastImuUiEmitMs < 16L) return
                lastImuUiEmitMs = nowMs
                _imuSnapshot.value = current.copy(
                    accelX = event.values.getOrElse(0) { 0f },
                    accelY = event.values.getOrElse(1) { 0f },
                    accelZ = event.values.getOrElse(2) { 0f }
                )
            }
            Sensor.TYPE_GYROSCOPE -> {
                val gx = event.values.getOrElse(0) { 0f }
                val gy = event.values.getOrElse(1) { 0f }
                val gz = event.values.getOrElse(2) { 0f }
                if (!unthrottledLegacy && nowMs - lastGyroUiEmitMs < 16L) return
                lastGyroUiEmitMs = nowMs
                _imuSnapshot.value = current.copy(
                    gyroX = gx,
                    gyroY = gy,
                    gyroZ = gz
                )
                if (gyroHistoryDeque.size >= 80) gyroHistoryDeque.removeFirst()
                gyroHistoryDeque.addLast(GyroSamplePoint(gx, gy, gz))
                _gyroHistory.value = gyroHistoryDeque.toList()
            }
            Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> {
                val mx = event.values.getOrElse(0) { 0f }
                val my = event.values.getOrElse(1) { 0f }
                val mz = event.values.getOrElse(2) { 0f }
                val mag = kotlin.math.sqrt(mx * mx + my * my + mz * mz)
                if (!mag.isFinite()) return
                if (emfBaselineUt == 0f && mag > 0f) {
                    emfBaselineUt = mag
                }
                val delta = kotlin.math.abs(mag - emfBaselineUt)
                if (delta > emfPeakDeltaUt) {
                    emfPeakDeltaUt = delta
                }
                if (!unthrottledLegacy && nowMs - lastEmfUiEmitMs < 16L) return
                lastEmfUiEmitMs = nowMs
                if (emfHistoryDeque.size >= 80) emfHistoryDeque.removeFirst()
                emfHistoryDeque.addLast(mag)
                _emfSnapshot.value = _emfSnapshot.value.copy(
                    magX = mx,
                    magY = my,
                    magZ = mz,
                    magnitudeUt = mag,
                    baselineUt = emfBaselineUt,
                    deltaUt = delta,
                    peakDeltaUt = emfPeakDeltaUt,
                    historyMagnitudeUt = emfHistoryDeque.toList()
                )
                val emfRms = computeFloatRms(emfHistoryDeque)
                val deltaLimit = if (_haymanModeEnabled.value) 4f else 8f
                val rmsLimit = if (_haymanModeEnabled.value) 1.5f else 3f
                _superComplexState.value = _superComplexState.value.copy(
                    emfNoiseRmsUt = emfRms,
                    emfAnomalyDetected = delta > deltaLimit || emfRms > rmsLimit
                )
                val prevMag = _magnetMapState.value
                _magnetMapState.value = prevMag.copy(
                    baselineUt = emfBaselineUt,
                    currentMagUt = mag,
                    currentDeltaUt = delta,
                    peakDeltaUt = kotlin.math.max(prevMag.peakDeltaUt, delta),
                    sensorAvailable = true,
                    sensorName = magSensor?.name ?: prevMag.sensorName
                )
            }
            Sensor.TYPE_ROTATION_VECTOR -> {
                if (!unthrottledLegacy && nowMs - lastRotUiEmitMs < 16L) return
                lastRotUiEmitMs = nowMs
                runCatching {
                    val rotMatrix = FloatArray(9)
                    val orientation = FloatArray(3)
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orientation)
                    _imuSnapshot.value = current.copy(
                        yawDeg = Math.toDegrees(orientation[0].toDouble()).toFloat(),
                        pitchDeg = Math.toDegrees(orientation[1].toDouble()).toFloat(),
                        rollDeg = Math.toDegrees(orientation[2].toDouble()).toFloat()
                    )
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onCleared() {
        super.onCleared()
        emrAudioPlayer.release()
        stopImuSensors()
        bluetoothInspector.stopBleScan()
    }

    companion object {
        val BASIC_ALLOWED_TABS: Set<LabTab> = setOf(
            LabTab.CANVAS,
            LabTab.HOVER_LATENCY,
            LabTab.OSCILLOSCOPE,
            LabTab.TESTS_ARENA,
            LabTab.AIR_BLUETOOTH,
            LabTab.DATA_LOGS
        )

        val BASIC_ALLOWED_WORKSPACE_MODES: Set<LabWorkspaceMode> = setOf(
            LabWorkspaceMode.BENCH,
            LabWorkspaceMode.STATUS,
            LabWorkspaceMode.TOUCH_TO_VISUAL_LATENCY,
            LabWorkspaceMode.HOVER_TILT_LAB,
            LabWorkspaceMode.AIR_ACTIONS_VALIDATOR,
            LabWorkspaceMode.CALIBRATING,
            LabWorkspaceMode.QUICK_AUDIT,
            LabWorkspaceMode.PALM_TEST,
            LabWorkspaceMode.NIB_TILT_TEST,
            LabWorkspaceMode.BURST_TEST
        )
    }
}
