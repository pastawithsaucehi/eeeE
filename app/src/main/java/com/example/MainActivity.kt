package com.example

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LabTab
import com.example.data.model.LabWorkspaceMode
import com.example.data.model.SensorsSubMode
import com.example.data.model.UiLayoutStyle
import com.example.hardware.ReportExporter
import com.example.hardware.SuiteTestCatalog
import com.example.ui.components.GlobalBottomMethodNoticeBar
import com.example.ui.components.GlobalTopManualBar
import com.example.ui.components.StatusBadge
import com.example.ui.screens.AirActionsValidationScreen
import com.example.ui.screens.AirBluetoothScreen
import com.example.ui.screens.BurstSpeedTestModeScreen
import com.example.ui.screens.CalibratingModeScreen
import com.example.ui.screens.DataLogsScreen
import com.example.ui.screens.DynamicSuiteTestScreen
import com.example.ui.screens.EmrSynthLabScreen
import com.example.ui.screens.HoverHeightTiltTestScreen
import com.example.ui.screens.HoverLatencyScreen
import com.example.ui.screens.IPadPencilProScreen
import com.example.ui.screens.LivePenStudioScreen
import com.example.ui.screens.MagnetInterferenceMapperScreen
import com.example.ui.screens.Micro100SuiteScreen
import com.example.ui.screens.NextLevelDiagnosticScreen
import com.example.ui.screens.NibHealthAnalyzerScreen
import com.example.ui.screens.NibTiltTestModeScreen
import com.example.ui.screens.OscilloscopeScreen
import com.example.ui.screens.PalmTestModeScreen
import com.example.ui.screens.ParallaxOpticsLabScreen
import com.example.ui.screens.Pen3DAttitudeLabScreen
import com.example.ui.screens.PenArcadeScreen
import com.example.ui.screens.PhysicsVectorLabScreen
import com.example.ui.screens.PollingJitterArenaScreen
import com.example.ui.screens.PrecisionCanvasScreen
import com.example.ui.screens.PressureCurveLabScreen
import com.example.ui.screens.QuantumFftLabScreen
import com.example.ui.screens.QuickAuditModeScreen
import com.example.ui.screens.StatusModeScreen
import com.example.ui.screens.SubsystemStatusScreen
import com.example.ui.screens.TestsArenaBottomTabScreen
import com.example.ui.screens.TouchToVisualLatencyScreen
import com.example.ui.screens.WacomEngineeringScreen
import com.example.ui.theme.SPenLabTheme
import com.example.ui.theme.VioletTilt
import com.example.ui.viewmodel.SPenLabViewModel

import com.example.ui.theme.LabVisualMode

class MainActivity : ComponentActivity() {

    internal val viewModel: SPenLabViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
            val basicModeEnabled by viewModel.basicModeEnabled.collectAsStateWithLifecycle()
            val complexTestingEnabled by viewModel.complexTestingEnabled.collectAsStateWithLifecycle()
            val superComplexModeEnabled by viewModel.superComplexModeEnabled.collectAsStateWithLifecycle()
            val haymanModeEnabled by viewModel.haymanModeEnabled.collectAsStateWithLifecycle()
            val liquidGlassEnabled by viewModel.liquidGlassEnabled.collectAsStateWithLifecycle()
            val visualMode = when {
                haymanModeEnabled -> LabVisualMode.HAYMAN
                superComplexModeEnabled -> LabVisualMode.SUPER_COMPLEX
                complexTestingEnabled -> LabVisualMode.COMPLEX
                liquidGlassEnabled -> LabVisualMode.LIQUID_GLASS
                basicModeEnabled -> LabVisualMode.BASIC
                else -> LabVisualMode.STANDARD
            }
            SPenLabTheme(
                darkTheme = darkTheme,
                visualMode = visualMode,
                liquidGlassEnabled = liquidGlassEnabled
            ) {
                SPenLabApp(viewModel = viewModel)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK &&
            event.keyCode != KeyEvent.KEYCODE_HOME &&
            event.keyCode != KeyEvent.KEYCODE_APP_SWITCH
        ) {
            viewModel.onHardwareKeyEvent(event)
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.isFromSource(android.view.InputDevice.SOURCE_STYLUS) ||
            event.isFromSource(android.view.InputDevice.SOURCE_BLUETOOTH_STYLUS)
        ) {
            viewModel.onMotionEvent(event, recordStrokeOnCanvas = false)
        }
        return super.onGenericMotionEvent(event)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SPenLabApp(viewModel: SPenLabViewModel) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val workspaceMode by viewModel.workspaceMode.collectAsStateWithLifecycle()
    val canvasSubMode by viewModel.canvasSubMode.collectAsStateWithLifecycle()
    val sensorsSubMode by viewModel.sensorsSubMode.collectAsStateWithLifecycle()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val basicModeEnabled by viewModel.basicModeEnabled.collectAsStateWithLifecycle()
    val note8ModeEnabled by viewModel.note8ModeEnabled.collectAsStateWithLifecycle()
    val ipadStylusModeEnabled by viewModel.ipadStylusModeEnabled.collectAsStateWithLifecycle()
    val ipadOs26To27Enabled by viewModel.ipadOs26To27Enabled.collectAsStateWithLifecycle()
    val liquidGlassEnabled by viewModel.liquidGlassEnabled.collectAsStateWithLifecycle()
    val complexTestingEnabled by viewModel.complexTestingEnabled.collectAsStateWithLifecycle()
    val superComplexModeEnabled by viewModel.superComplexModeEnabled.collectAsStateWithLifecycle()
    val haymanModeEnabled by viewModel.haymanModeEnabled.collectAsStateWithLifecycle()
    val android8To11HaymanEnabled by viewModel.android8To11HaymanEnabled.collectAsStateWithLifecycle()
    val calibrationModeEnabled by viewModel.calibrationModeEnabled.collectAsStateWithLifecycle()
    val spectralOverdriveEnabled by viewModel.spectralOverdriveEnabled.collectAsStateWithLifecycle()
    val uiLayoutStyle by viewModel.uiLayoutStyle.collectAsStateWithLifecycle()
    val stylusOnlyMode by viewModel.stylusOnlyMode.collectAsStateWithLifecycle()
    val oscilloscopePaused by viewModel.oscilloscopePaused.collectAsStateWithLifecycle()
    val currentSample by viewModel.currentSample.collectAsStateWithLifecycle()
    val lastHoverReading by viewModel.lastHoverReading.collectAsStateWithLifecycle()
    val lastTouchReading by viewModel.lastTouchReading.collectAsStateWithLifecycle()
    val deviceResponseState by viewModel.deviceResponseState.collectAsStateWithLifecycle()
    val waveformBuffer by viewModel.waveformBuffer.collectAsStateWithLifecycle()
    val strokeSegments by viewModel.strokeSegments.collectAsStateWithLifecycle()
    val hoverTrail by viewModel.hoverTrail.collectAsStateWithLifecycle()
    val verifiedGridCells by viewModel.verifiedGridCells.collectAsStateWithLifecycle()
    val jitterStats by viewModel.jitterStats.collectAsStateWithLifecycle()
    val latencyMetrics by viewModel.latencyMetrics.collectAsStateWithLifecycle()
    val pressureStats by viewModel.pressureStats.collectAsStateWithLifecycle()
    val buttonLogs by viewModel.buttonLogs.collectAsStateWithLifecycle()
    val airChecklist by viewModel.airChecklist.collectAsStateWithLifecycle()
    val deviceProfile by viewModel.deviceProfile.collectAsStateWithLifecycle()
    val bluetoothStatus by viewModel.bluetoothStatus.collectAsStateWithLifecycle()
    val imuSnapshot by viewModel.imuSnapshot.collectAsStateWithLifecycle()
    val emfSnapshot by viewModel.emfSnapshot.collectAsStateWithLifecycle()
    val gyroHistory by viewModel.gyroHistory.collectAsStateWithLifecycle()
    val rawMotionPacket by viewModel.rawMotionPacket.collectAsStateWithLifecycle()
    val axisCapabilities by viewModel.axisCapabilities.collectAsStateWithLifecycle()
    val superComplexState by viewModel.superComplexState.collectAsStateWithLifecycle()
    val haymanState by viewModel.haymanState.collectAsStateWithLifecycle()
    val calibrationState by viewModel.calibrationState.collectAsStateWithLifecycle()
    val activeCalibrationWizard by viewModel.activeCalibrationWizard.collectAsStateWithLifecycle()
    val timedAuditState by viewModel.timedAuditState.collectAsStateWithLifecycle()
    val palmTestState by viewModel.palmTestState.collectAsStateWithLifecycle()
    val nibTiltTestState by viewModel.nibTiltTestState.collectAsStateWithLifecycle()
    val burstSpeedTestState by viewModel.burstSpeedTestState.collectAsStateWithLifecycle()
    val suiteTestsProgress by viewModel.suiteTestsProgress.collectAsStateWithLifecycle()
    val penArcadeState by viewModel.penArcadeState.collectAsStateWithLifecycle()
    val subsystemHubState by viewModel.subsystemHubState.collectAsStateWithLifecycle()
    val liveStudioState by viewModel.liveStudioState.collectAsStateWithLifecycle()
    val pressureCurvePoints by viewModel.pressureCurvePoints.collectAsStateWithLifecycle()
    val touchToVisualState by viewModel.touchToVisualState.collectAsStateWithLifecycle()
    val hoverTiltLabState by viewModel.hoverTiltLabState.collectAsStateWithLifecycle()
    val airActionsValidatorState by viewModel.airActionsValidatorState.collectAsStateWithLifecycle()
    val nextLevelState by viewModel.nextLevelState.collectAsStateWithLifecycle()
    val canvasHeatmapState by viewModel.canvasHeatmapState.collectAsStateWithLifecycle()
    val micro100State by viewModel.micro100State.collectAsStateWithLifecycle()
    val iPadPencilProState by viewModel.iPadPencilProState.collectAsStateWithLifecycle()
    val emrSynthState by viewModel.emrSynthState.collectAsStateWithLifecycle()
    val quantumFftState by viewModel.quantumFftState.collectAsStateWithLifecycle()
    val physicsVectorState by viewModel.physicsVectorState.collectAsStateWithLifecycle()
    val parallaxOpticsState by viewModel.parallaxOpticsState.collectAsStateWithLifecycle()
    val pressureCurveState by viewModel.pressureCurveState.collectAsStateWithLifecycle()
    val nibHealthState by viewModel.nibHealthState.collectAsStateWithLifecycle()
    val magnetMapState by viewModel.magnetMapState.collectAsStateWithLifecycle()
    val canvasBrushFx by viewModel.canvasBrushFx.collectAsStateWithLifecycle()
    val canvasCaliperStats by viewModel.canvasCaliperStats.collectAsStateWithLifecycle()
    val hoverLabMetrics by viewModel.hoverLabMetrics.collectAsStateWithLifecycle()
    val airGestureVectorState by viewModel.airGestureVectorState.collectAsStateWithLifecycle()
    val pen3DAttitudeState by viewModel.pen3DAttitudeState.collectAsStateWithLifecycle()
    val pollingJitterArenaState by viewModel.pollingJitterArenaState.collectAsStateWithLifecycle()
    val hqPinpointGuideEnabled by viewModel.hqPinpointGuideEnabled.collectAsStateWithLifecycle()
    val hapticSnapFeedbackEnabled by viewModel.hapticSnapFeedbackEnabled.collectAsStateWithLifecycle()
    val velocityStrokePredictionEnabled by viewModel.velocityStrokePredictionEnabled.collectAsStateWithLifecycle()
    val highGainMagnetAlertEnabled by viewModel.highGainMagnetAlertEnabled.collectAsStateWithLifecycle()
    val neonBlueprintGridEnabled by viewModel.neonBlueprintGridEnabled.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val recordedSampleCount by viewModel.recordedSampleCount.collectAsStateWithLifecycle()
    val rejectedFingerCount by viewModel.rejectedFingerCount.collectAsStateWithLifecycle()
    val savedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingExport by viewModel.pendingExport.collectAsStateWithLifecycle()

    var showSettingsDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val pdfCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val payload = pendingExport
        if (uri != null && payload != null) {
            val result = ReportExporter.writeBytesToUri(context, uri, payload.bytes)
            viewModel.showStatusBanner(
                if (result.isSuccess) "Saved ${payload.fileName}"
                else "Export failed: ${result.exceptionOrNull()?.message}"
            )
        }
        viewModel.clearPendingExport()
    }

    val pngCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val payload = pendingExport
        if (uri != null && payload != null) {
            val result = ReportExporter.writeBytesToUri(context, uri, payload.bytes)
            viewModel.showStatusBanner(
                if (result.isSuccess) "Saved ${payload.fileName}"
                else "Export failed: ${result.exceptionOrNull()?.message}"
            )
        }
        viewModel.clearPendingExport()
    }

    BackHandler(enabled = workspaceMode != LabWorkspaceMode.BENCH || currentTab != LabTab.CANVAS) {
        if (workspaceMode != LabWorkspaceMode.BENCH) {
            viewModel.selectWorkspaceMode(LabWorkspaceMode.BENCH)
        } else {
            viewModel.selectTab(LabTab.CANVAS)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val narrowPhone = maxWidth < 420.dp

        val visibleTabs = remember(basicModeEnabled, note8ModeEnabled) {
            if (basicModeEnabled) {
                LabTab.entries.filter {
                    it in SPenLabViewModel.BASIC_ALLOWED_TABS &&
                        (!note8ModeEnabled || it != LabTab.AIR_BLUETOOTH)
                }
            } else {
                LabTab.entries
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        expandedHeight = 48.dp,
                        windowInsets = TopAppBarDefaults.windowInsets,
                        title = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "S Pen Lab",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = if (narrowPhone) 16.sp else 18.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (basicModeEnabled) {
                                    StatusBadge(
                                        text = "BASIC • 5 TESTS",
                                        color = MaterialTheme.colorScheme.secondary,
                                        compact = narrowPhone,
                                        modifier = Modifier.testTag("topbar_basic_badge")
                                    )
                                } else if (note8ModeEnabled && !haymanModeEnabled) {
                                    StatusBadge(
                                        text = if (complexTestingEnabled || superComplexModeEnabled || calibrationModeEnabled) {
                                            "Note 8"
                                        } else {
                                            "Note 8 • No BT"
                                        },
                                        color = MaterialTheme.colorScheme.tertiary,
                                        compact = true
                                    )
                                } else if (liquidGlassEnabled && !haymanModeEnabled) {
                                    StatusBadge(
                                        text = if (ipadOs26To27Enabled) "LIQUID GLASS 26–27" else "LIQUID GLASS",
                                        color = MaterialTheme.colorScheme.primary,
                                        compact = narrowPhone,
                                        modifier = Modifier.testTag("topbar_liquid_glass_badge")
                                    )
                                } else if (ipadStylusModeEnabled && !haymanModeEnabled) {
                                    StatusBadge(
                                        text = "iPad Stylus",
                                        color = MaterialTheme.colorScheme.secondary,
                                        compact = narrowPhone,
                                        modifier = Modifier.testTag("topbar_ipad_stylus_badge")
                                    )
                                } else if (!complexTestingEnabled && !superComplexModeEnabled && !haymanModeEnabled && !calibrationModeEnabled) {
                                    StatusBadge(
                                        text = deviceProfile.matchedGeneration,
                                        color = MaterialTheme.colorScheme.primary,
                                        compact = narrowPhone
                                    )
                                }
                                if (calibrationModeEnabled) {
                                    StatusBadge(
                                        text = "CAL PRO",
                                        color = VioletTilt,
                                        compact = true,
                                        modifier = Modifier
                                            .clickable {
                                                viewModel.selectTab(LabTab.OSCILLOSCOPE)
                                                viewModel.selectSensorsSubMode(SensorsSubMode.COMPLEX_DIAGNOSTICS)
                                            }
                                            .testTag("topbar_calibration_badge")
                                    )
                                }
                                if (haymanModeEnabled) {
                                    StatusBadge(
                                        text = if (android8To11HaymanEnabled) "HAYMAN 8–11" else "HAYMAN",
                                        color = MaterialTheme.colorScheme.error,
                                        compact = true,
                                        modifier = Modifier
                                            .clickable {
                                                viewModel.selectTab(LabTab.OSCILLOSCOPE)
                                                viewModel.selectSensorsSubMode(SensorsSubMode.COMPLEX_DIAGNOSTICS)
                                            }
                                            .testTag("topbar_hayman_badge")
                                    )
                                }
                                if (spectralOverdriveEnabled && !basicModeEnabled) {
                                    StatusBadge(
                                        text = "FFT DSP",
                                        color = VioletTilt,
                                        compact = true,
                                        modifier = Modifier
                                            .clickable {
                                                viewModel.selectWorkspaceMode(LabWorkspaceMode.QUANTUM_FFT_LAB)
                                            }
                                            .testTag("topbar_spectral_badge")
                                    )
                                }
                                if (complexTestingEnabled || superComplexModeEnabled) {
                                    StatusBadge(
                                        text = if (superComplexModeEnabled) "SUPER" else "COMPLEX",
                                        color = if (superComplexModeEnabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                        compact = true,
                                        modifier = Modifier
                                            .clickable {
                                                viewModel.selectTab(LabTab.OSCILLOSCOPE)
                                                viewModel.selectSensorsSubMode(SensorsSubMode.COMPLEX_DIAGNOSTICS)
                                            }
                                            .testTag("topbar_complex_badge")
                                    )
                                }
                            }
                        },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (darkTheme) "Switch to light blueprint theme" else "Switch to dark lab theme"
                            )
                        }
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Open Settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (liquidGlassEnabled) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                                        VioletTilt.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    Surface(
                        shape = if (liquidGlassEnabled) {
                            RoundedCornerShape(22.dp)
                        } else {
                            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        },
                        color = if (liquidGlassEnabled) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (liquidGlassEnabled) {
                            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f))
                        },
                        tonalElevation = if (liquidGlassEnabled) 6.dp else 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .then(
                                if (liquidGlassEnabled) {
                                    Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Column(
                            modifier = if (liquidGlassEnabled) {
                                Modifier.background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                            } else {
                                Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                            }
                        ) {
                            if (!liquidGlassEnabled) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                                )
                                            )
                                        )
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                visibleTabs.forEach { tab ->
                                    val selected = workspaceMode == LabWorkspaceMode.BENCH && tab == currentTab
                                    val itemColor = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    val tabDisplayLabel = when {
                                        basicModeEnabled && tab == LabTab.TESTS_ARENA -> "5 Tests"
                                        !basicModeEnabled && narrowPhone && tab == LabTab.OSCILLOSCOPE -> "Sensor"
                                        !basicModeEnabled && narrowPhone && tab == LabTab.TESTS_ARENA -> "Tests"
                                        else -> tab.label
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(if (liquidGlassEnabled) 16.dp else 14.dp))
                                            .clickable { viewModel.selectTab(tab) }
                                            .padding(horizontal = 1.dp, vertical = 4.dp)
                                            .testTag("nav_tab_${tab.name.lowercase()}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (selected) {
                                                        MaterialTheme.colorScheme.primary.copy(
                                                            alpha = if (liquidGlassEnabled) 0.24f else 0.18f
                                                        )
                                                    } else {
                                                        androidx.compose.ui.graphics.Color.Transparent
                                                    }
                                                )
                                                .padding(
                                                    horizontal = if (basicModeEnabled) 12.dp else 4.dp,
                                                    vertical = 3.dp
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tabDisplayLabel,
                                                tint = itemColor,
                                                modifier = Modifier.size(if (basicModeEnabled) 18.dp else 15.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = tabDisplayLabel,
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (basicModeEnabled) 10.sp else 8.sp,
                                                letterSpacing = (-0.4).sp,
                                                lineHeight = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = itemColor,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (superComplexModeEnabled && !basicModeEnabled) {
                                    val selectedNext = workspaceMode == LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC
                                    val itemColor = if (selectedNext) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(if (liquidGlassEnabled) 16.dp else 14.dp))
                                            .clickable {
                                                viewModel.selectWorkspaceMode(LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC)
                                            }
                                            .padding(horizontal = 1.dp, vertical = 4.dp)
                                            .testTag("bottom_next_level_mode_tab"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (selectedNext) {
                                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                                                    } else {
                                                        androidx.compose.ui.graphics.Color.Transparent
                                                    }
                                                )
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Bolt,
                                                contentDescription = "Next-Level Lab",
                                                tint = itemColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "NextLv",
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.5.sp,
                                                letterSpacing = (-0.25).sp,
                                                lineHeight = 10.sp,
                                                fontWeight = if (selectedNext) FontWeight.Bold else FontWeight.Medium,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = itemColor,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (liquidGlassEnabled) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("ipad_liquid_glass_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                                        )
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (ipadOs26To27Enabled) {
                                    "iPadOS 26–27 Liquid Glass UI • 240Hz Apple Pencil Stage"
                                } else {
                                    "iPad Liquid Glass UI • Translucent Stage"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusBadge(
                                text = if (ipadStylusModeEnabled) "240Hz" else "GLASS",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Top-level Live Mode Switcher Bar (direct modes, not hidden in Settings)
                Surface(
                    color = if (liquidGlassEnabled) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    tonalElevation = if (liquidGlassEnabled) 3.dp else 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workspace_mode_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LabWorkspaceMode.entries
                            .filter { mode ->
                                if (basicModeEnabled) {
                                    mode in SPenLabViewModel.BASIC_ALLOWED_WORKSPACE_MODES
                                } else {
                                    mode != LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC || superComplexModeEnabled
                                }
                            }
                            .forEach { mode ->
                            val active = workspaceMode == mode
                            val accentColor = when (mode) {
                                LabWorkspaceMode.BENCH -> MaterialTheme.colorScheme.primary
                                LabWorkspaceMode.STATUS -> MaterialTheme.colorScheme.secondary
                                LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC -> MaterialTheme.colorScheme.tertiary
                                LabWorkspaceMode.MICRO_100_SUITE -> MaterialTheme.colorScheme.secondary
                                LabWorkspaceMode.IPAD_PENCIL_PRO_LAB -> VioletTilt
                                LabWorkspaceMode.EMR_SYNTH_LAB -> VioletTilt
                                LabWorkspaceMode.QUANTUM_FFT_LAB -> VioletTilt
                                LabWorkspaceMode.PHYSICS_VECTOR_LAB -> MaterialTheme.colorScheme.secondary
                                LabWorkspaceMode.PARALLAX_OPTICS_LAB -> MaterialTheme.colorScheme.primary
                                LabWorkspaceMode.PRESSURE_CURVE_LAB -> MaterialTheme.colorScheme.primary
                                LabWorkspaceMode.NIB_HEALTH_LAB -> MaterialTheme.colorScheme.secondary
                                LabWorkspaceMode.MAGNET_INTERFERENCE_MAPPER -> MaterialTheme.colorScheme.tertiary
                                LabWorkspaceMode.PEN_3D_ATTITUDE_LAB -> VioletTilt
                                LabWorkspaceMode.POLLING_JITTER_ARENA -> MaterialTheme.colorScheme.secondary
                                LabWorkspaceMode.TOUCH_TO_VISUAL_LATENCY -> MaterialTheme.colorScheme.secondary
                                LabWorkspaceMode.HOVER_TILT_LAB -> VioletTilt
                                LabWorkspaceMode.AIR_ACTIONS_VALIDATOR -> MaterialTheme.colorScheme.tertiary
                                LabWorkspaceMode.CALIBRATING,
                                LabWorkspaceMode.EDGE_BEZEL_TEST,
                                LabWorkspaceMode.NOTE_EDGE_CORNER_GRID_TEST,
                                LabWorkspaceMode.STAIRCASE_FORCE_TEST,
                                LabWorkspaceMode.FEATHER_TOUCH_TEST,
                                LabWorkspaceMode.TILT_SHADING_TEST,
                                LabWorkspaceMode.CIRCLE_TRACER_TEST,
                                LabWorkspaceMode.AZIMUTH_24_SECTOR_TEST,
                                LabWorkspaceMode.MICRO_SPIRAL_TEST,
                                LabWorkspaceMode.CORNER_MICRO_TAP_TEST -> VioletTilt
                                LabWorkspaceMode.QUICK_AUDIT,
                                LabWorkspaceMode.HOVER_HEIGHT_TEST,
                                LabWorkspaceMode.HOVER_DROPOUT_TEST,
                                LabWorkspaceMode.ERASER_BUTTON_TEST,
                                LabWorkspaceMode.BARREL_CADENCE_TEST,
                                LabWorkspaceMode.ERASER_INVERSION_TEST,
                                LabWorkspaceMode.MAGNET_INTERFERENCE_TEST,
                                LabWorkspaceMode.EMR_HARMONIC_DRIFT_TEST,
                                LabWorkspaceMode.EMF_COIL_MAP_TEST -> MaterialTheme.colorScheme.tertiary
                                LabWorkspaceMode.PALM_TEST -> MaterialTheme.colorScheme.error
                                LabWorkspaceMode.NIB_TILT_TEST,
                                LabWorkspaceMode.FAST_ZIGZAG_TEST,
                                LabWorkspaceMode.TRAJECTORY_SMOOTHNESS_TEST,
                                LabWorkspaceMode.DIAGONAL_LINEARITY_TEST,
                                LabWorkspaceMode.STROKE_CONTINUITY_TEST,
                                LabWorkspaceMode.HOVER_FLICK_SNAP_TEST,
                                LabWorkspaceMode.PREDICTION_ACCURACY_TEST,
                                LabWorkspaceMode.POINCARE_JITTER_TEST,
                                LabWorkspaceMode.BATCH_SYNC_TEST -> MaterialTheme.colorScheme.secondary
                                LabWorkspaceMode.BURST_TEST,
                                LabWorkspaceMode.SCREEN_PROTECTOR_TEST,
                                LabWorkspaceMode.SUBPIXEL_QUANT_TEST,
                                LabWorkspaceMode.THERMAL_BURN_TEST,
                                LabWorkspaceMode.FFT_SPECTRUM_TEST,
                                LabWorkspaceMode.FORCE_IMPULSE_TEST,
                                LabWorkspaceMode.CORNER_FLICK_TIMING_TEST -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) accentColor.copy(alpha = if (liquidGlassEnabled) 0.28f else 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (active) 1.4.dp else 1.dp,
                                    color = if (active) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { viewModel.selectWorkspaceMode(mode) }
                                    .testTag("mode_pill_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = workspaceModeIcon(mode),
                                        contentDescription = null,
                                        tint = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) accentColor else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                if (!basicModeEnabled) {
                    GlobalTopManualBar(
                        superComplexModeEnabled = superComplexModeEnabled,
                        liquidGlassEnabled = liquidGlassEnabled
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            visibleTabs.forEach { tab ->
                                val selected = workspaceMode == LabWorkspaceMode.BENCH && tab == currentTab
                                val tabDisplayLabel = if (basicModeEnabled && tab == LabTab.TESTS_ARENA) "5 Tests" else tab.label
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabDisplayLabel
                                        )
                                    },
                                    label = { Text(tabDisplayLabel, maxLines = 1, softWrap = false) }
                                )
                            }
                            if (superComplexModeEnabled && !basicModeEnabled) {
                                val selectedNext = workspaceMode == LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC
                                NavigationRailItem(
                                    selected = selectedNext,
                                    onClick = { viewModel.selectWorkspaceMode(LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC) },
                                    modifier = Modifier.testTag("rail_next_level_mode_tab"),
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = "Next-Level Lab"
                                        )
                                    },
                                    label = { Text("NextLv", maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (workspaceMode) {
                            LabWorkspaceMode.STATUS -> StatusModeScreen(
                                deviceProfile = deviceProfile,
                                currentSample = currentSample,
                                waveformBuffer = waveformBuffer,
                                hoverTrail = hoverTrail,
                                latencyMetrics = latencyMetrics,
                                pressureStats = pressureStats,
                                airChecklist = airChecklist,
                                bluetoothStatus = bluetoothStatus,
                                note8ModeEnabled = note8ModeEnabled,
                                ipadStylusModeEnabled = ipadStylusModeEnabled,
                                emfSnapshot = emfSnapshot,
                                imuSnapshot = imuSnapshot,
                                rawMotionPacket = rawMotionPacket,
                                deviceResponseState = deviceResponseState,
                                calibrationState = calibrationState,
                                wizardState = activeCalibrationWizard,
                                timedAuditState = timedAuditState,
                                palmTestState = palmTestState,
                                nibTiltTestState = nibTiltTestState,
                                burstSpeedTestState = burstSpeedTestState,
                                suiteTestsProgress = suiteTestsProgress,
                                onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = false) },
                                onPulseCheck = { viewModel.runStatusPulseCheck() },
                                onGoCalibrate = { viewModel.selectWorkspaceMode(LabWorkspaceMode.CALIBRATING) },
                                onGoAudit = { viewModel.selectWorkspaceMode(LabWorkspaceMode.QUICK_AUDIT) },
                                onGoPalmTest = { viewModel.selectWorkspaceMode(LabWorkspaceMode.PALM_TEST) },
                                onGoNibTiltTest = { viewModel.selectWorkspaceMode(LabWorkspaceMode.NIB_TILT_TEST) },
                                onGoBurstTest = { viewModel.selectWorkspaceMode(LabWorkspaceMode.BURST_TEST) },
                                onOpenAll15TestsTab = { viewModel.selectTab(LabTab.TESTS_ARENA) },
                                onOpenSubsystemHub = { viewModel.selectTab(LabTab.SUBSYSTEM_HUB) },
                                pressureCurveLabel = pressureCurveState.preset.label,
                                nibWearGrade = nibHealthState.wearGrade,
                                magnetRiskLevel = magnetMapState.riskLevel,
                                bestCityRaceMs = penArcadeState.cityBestRaceMs,
                                onGoCurveLab = { viewModel.selectWorkspaceMode(LabWorkspaceMode.PRESSURE_CURVE_LAB) },
                                onGoNibHealth = { viewModel.selectWorkspaceMode(LabWorkspaceMode.NIB_HEALTH_LAB) },
                                onGoMagnetMap = { viewModel.selectWorkspaceMode(LabWorkspaceMode.MAGNET_INTERFERENCE_MAPPER) },
                                onGoCityRace = {
                                    viewModel.selectWorkspaceMode(LabWorkspaceMode.BENCH)
                                    viewModel.selectTab(LabTab.PEN_ARCADE)
                                    viewModel.selectArcadeSubMode(com.example.data.model.ArcadeSubMode.CITY_HQ_RACE)
                                },
                                onGoPen3DArena = { viewModel.selectWorkspaceMode(LabWorkspaceMode.PEN_3D_ATTITUDE_LAB) },
                                onGoPollingJitter = { viewModel.selectWorkspaceMode(LabWorkspaceMode.POLLING_JITTER_ARENA) },
                                onGoLiveStudio = { viewModel.selectTab(LabTab.LIVE_STUDIO) },
                                basicModeEnabled = basicModeEnabled
                            )

                            LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC -> NextLevelDiagnosticScreen(
                                state = nextLevelState,
                                currentSample = currentSample,
                                latencyMetrics = latencyMetrics,
                                pressureStats = pressureStats,
                                emfSnapshot = emfSnapshot,
                                rawMotionPacket = rawMotionPacket,
                                bluetoothStatus = bluetoothStatus,
                                deviceProfile = deviceProfile,
                                note8ModeEnabled = note8ModeEnabled,
                                onSelectSubMode = { sub -> viewModel.selectNextLevelSubMode(sub) },
                                onMotionEvent = { ev, pw, ph -> viewModel.recordNextLevelMotionEvent(ev, pw, ph) },
                                onMarkGridCell = { idx -> viewModel.markNextLevelGridCell(idx) },
                                onToggleHexFreeze = { viewModel.toggleNextLevelHexFreeze() },
                                onRefreshBluetooth = { viewModel.refreshBluetoothStatus() },
                                onToggleBleScan = { viewModel.toggleBleScan() },
                                onClearInk = { viewModel.clearNextLevelWritingInk() },
                                onResetTest = { viewModel.resetNextLevelDiagnostic() },
                                onSaveReport = { viewModel.saveNextLevelDiagnosticToLogs() }
                            )

                            LabWorkspaceMode.MICRO_100_SUITE -> Micro100SuiteScreen(
                                state = micro100State,
                                currentSample = currentSample,
                                latencyMetrics = latencyMetrics,
                                onSelectDomain = { dom -> viewModel.selectMicro100Domain(dom) },
                                onSelectTest = { id -> viewModel.selectMicro100Test(id) },
                                onMotionEvent = { ev, pw, ph -> viewModel.recordMicro100MotionEvent(ev, pw, ph) },
                                onResetSuite = { viewModel.resetMicro100Suite() },
                                onSaveReport = { viewModel.saveMicro100ToLogs() },
                                onSelectSubView = { view -> viewModel.selectMicro100SubView(view) },
                                onRunAutoProbe = { viewModel.runMicro100AutoProbe() }
                            )

                            LabWorkspaceMode.IPAD_PENCIL_PRO_LAB -> IPadPencilProScreen(
                                state = iPadPencilProState,
                                currentSample = currentSample,
                                onMotionEvent = { ev, pw, ph -> viewModel.recordIPadPencilMotionEvent(ev, pw, ph) },
                                onSimulateSqueeze = { viewModel.simulateIPadSqueeze() },
                                onSimulateDoubleTap = { viewModel.simulateIPadDoubleTap() },
                                onRotateBarrelRoll = { delta -> viewModel.rotateIPadBarrelRoll(delta) },
                                onSelectTool = { tool -> viewModel.selectIPadTool(tool) },
                                onTriggerHaptic = { pat, ms -> viewModel.triggerIPadHaptic(pat, ms) },
                                onResetTest = { viewModel.resetIPadPencilProLab() },
                                onSaveReport = { viewModel.saveIPadPencilProReportToLogs() }
                            )

                            LabWorkspaceMode.EMR_SYNTH_LAB -> EmrSynthLabScreen(
                                state = emrSynthState,
                                currentSample = currentSample,
                                onSelectWaveform = { wf -> viewModel.selectSynthWaveform(wf) },
                                onSelectScale = { sc -> viewModel.selectSynthScale(sc) },
                                onToggleAudio = { viewModel.toggleSynthAudio() },
                                onToggleChordHold = { viewModel.toggleSynthChordHold() },
                                onTriggerDemoPluck = { viewModel.triggerSynthDemoPluck() },
                                onMotionEvent = { pw, ph, ev -> viewModel.recordEmrSynthMotionEvent(pw, ph, ev) },
                                onReset = { viewModel.resetEmrSynthLab() },
                                onSaveSession = { viewModel.saveEmrSynthToLogs() }
                            )

                            LabWorkspaceMode.QUANTUM_FFT_LAB -> QuantumFftLabScreen(
                                state = quantumFftState,
                                currentSample = currentSample,
                                onSelectChannel = { ch -> viewModel.selectFftChannel(ch) },
                                onMotionEvent = { ev -> viewModel.recordQuantumFftMotionEvent(ev) },
                                onReset = { viewModel.resetQuantumFftLab() },
                                onSaveReport = { viewModel.saveQuantumFftToLogs() }
                            )

                            LabWorkspaceMode.PHYSICS_VECTOR_LAB -> PhysicsVectorLabScreen(
                                state = physicsVectorState,
                                currentSample = currentSample,
                                onSelectShader = { sh -> viewModel.selectPhysicsShader(sh) },
                                onToggleVectorOverlay = { viewModel.togglePhysicsVectorOverlay() },
                                onMotionEvent = { ev -> viewModel.recordPhysicsInkMotionEvent(ev) },
                                onReset = { viewModel.resetPhysicsVectorLab() },
                                onSaveReport = { viewModel.savePhysicsVectorToLogs() }
                            )

                            LabWorkspaceMode.PARALLAX_OPTICS_LAB -> ParallaxOpticsLabScreen(
                                state = parallaxOpticsState,
                                currentSample = currentSample,
                                onSelectGlassThickness = { mm -> viewModel.setParallaxGlassThickness(mm) },
                                onMotionEvent = { ev -> viewModel.recordParallaxOpticsMotionEvent(ev) },
                                onReset = { viewModel.resetParallaxOpticsLab() },
                                onSaveReport = { viewModel.saveParallaxOpticsToLogs() }
                            )

                            LabWorkspaceMode.PRESSURE_CURVE_LAB -> PressureCurveLabScreen(
                                state = pressureCurveState,
                                currentSample = currentSample,
                                onSelectPreset = { preset -> viewModel.selectPressureCurvePreset(preset) },
                                onUpdateControl = { idx, ny -> viewModel.updatePressureCurveControl(idx, ny) },
                                onToggleSyncToCanvas = { viewModel.toggleSyncPressureCurveToCanvas() },
                                onMotionEvent = { ev, pw, ph -> viewModel.recordPressureSandboxMotionEvent(ev, pw, ph) },
                                onClearStrokes = { viewModel.clearPressureSandboxStrokes() },
                                onResetCurve = { viewModel.resetPressureCurveLab() },
                                onSaveProfile = { viewModel.savePressureCurveProfileToLogs() }
                            )

                            LabWorkspaceMode.NIB_HEALTH_LAB -> NibHealthAnalyzerScreen(
                                state = nibHealthState,
                                currentSample = currentSample,
                                onMotionEvent = { ev, pw, ph -> viewModel.recordNibHealthMotionEvent(ev, pw, ph) },
                                onResetAnalyzer = { viewModel.resetNibHealthAnalyzer() },
                                onSaveReport = { viewModel.saveNibHealthReportToLogs() }
                            )

                            LabWorkspaceMode.MAGNET_INTERFERENCE_MAPPER -> MagnetInterferenceMapperScreen(
                                state = magnetMapState,
                                emfSnapshot = emfSnapshot,
                                currentSample = currentSample,
                                highGainAlertEnabled = highGainMagnetAlertEnabled,
                                onZeroBaseline = { viewModel.zeroMagnetMapBaseline() },
                                onMotionEvent = { ev, pw, ph -> viewModel.recordMagnetMapMotionEvent(ev, pw, ph) },
                                onResetMap = { viewModel.resetMagnetInterferenceMap() },
                                onSaveReport = { viewModel.saveMagnetInterferenceMapToLogs() }
                            )

                            LabWorkspaceMode.PEN_3D_ATTITUDE_LAB -> Pen3DAttitudeLabScreen(
                                state = pen3DAttitudeState,
                                currentSample = currentSample,
                                onMotionEvent = { ev -> viewModel.recordPen3DMotionEvent(ev) },
                                onToggleAutoOrbit = { viewModel.togglePen3DAutoOrbit() },
                                onReset = { viewModel.resetPen3DAttitudeLab() },
                                onSaveReport = { viewModel.savePen3DAttitudeToLogs() }
                            )

                            LabWorkspaceMode.POLLING_JITTER_ARENA -> PollingJitterArenaScreen(
                                state = pollingJitterArenaState,
                                onMotionEvent = { ev -> viewModel.recordPollingJitterMotionEvent(ev) },
                                onReset = { viewModel.resetPollingJitterArena() },
                                onSaveReport = { viewModel.savePollingJitterToLogs() }
                            )

                            LabWorkspaceMode.TOUCH_TO_VISUAL_LATENCY -> TouchToVisualLatencyScreen(
                                state = touchToVisualState,
                                currentSample = currentSample,
                                onMotionEvent = { ev -> viewModel.recordTouchToVisualMotionEvent(ev) },
                                onVisualFrameRendered = { nanos -> viewModel.onVisualFrameRendered(nanos) },
                                onResetTest = { viewModel.resetTouchToVisualTest() },
                                onSaveReport = { viewModel.saveTouchToVisualToLogs() }
                            )

                            LabWorkspaceMode.HOVER_TILT_LAB -> HoverHeightTiltTestScreen(
                                state = hoverTiltLabState,
                                currentSample = currentSample,
                                onMotionEvent = { ev -> viewModel.recordHoverTiltMotionEvent(ev) },
                                onResetTest = { viewModel.resetHoverTiltLab() },
                                onSaveReport = { viewModel.saveHoverTiltLabToLogs() }
                            )

                            LabWorkspaceMode.AIR_ACTIONS_VALIDATOR -> AirActionsValidationScreen(
                                state = airActionsValidatorState,
                                currentSample = currentSample,
                                bluetoothStatus = bluetoothStatus,
                                deviceProfile = deviceProfile,
                                imuSnapshot = imuSnapshot,
                                note8ModeEnabled = note8ModeEnabled,
                                ipadStylusModeEnabled = ipadStylusModeEnabled,
                                onMotionEvent = { ev -> viewModel.recordAirValidatorMotionEvent(ev) },
                                onRefreshBluetooth = { viewModel.refreshBluetoothStatus() },
                                onToggleBleScan = { viewModel.toggleBleScan() },
                                onResetValidator = { viewModel.resetAirActionsValidator() },
                                onSaveReport = { viewModel.saveAirValidatorReportToLogs() }
                            )

                            LabWorkspaceMode.CALIBRATING -> CalibratingModeScreen(
                                wizardState = activeCalibrationWizard,
                                currentSample = currentSample,
                                calibrationState = calibrationState,
                                onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = false) },
                                onRecordTargetHit = { w, h, x, y ->
                                    viewModel.recordCalibrationTargetHit(w, h, x, y)
                                },
                                onStartResetWizard = { viewModel.startNewCalibrationWizard() },
                                onZeroEmf = { viewModel.calibrateEmfBaseline() },
                                onSaveCalibrationReport = { viewModel.saveCalibrationWizardToLogs() }
                            )

                            LabWorkspaceMode.QUICK_AUDIT -> QuickAuditModeScreen(
                                auditState = timedAuditState,
                                currentSample = currentSample,
                                waveformBuffer = waveformBuffer,
                                hoverTrail = hoverTrail,
                                latencyMetrics = latencyMetrics,
                                onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = false) },
                                onStartAudit = { viewModel.startTimedAudit(10) },
                                onStopAudit = { viewModel.stopTimedAudit() },
                                onSaveAuditReport = { viewModel.saveTimedAuditToLogs() }
                            )

                            LabWorkspaceMode.PALM_TEST -> PalmTestModeScreen(
                                palmState = palmTestState,
                                onMotionEvent = { ev -> viewModel.recordPalmTestMotionEvent(ev) },
                                onToggleStrictGuard = { viewModel.toggleStrictPalmGuard() },
                                onResetTest = { viewModel.startOrResetPalmTest() },
                                onSaveReport = { viewModel.savePalmTestToLogs() }
                            )

                            LabWorkspaceMode.NIB_TILT_TEST -> NibTiltTestModeScreen(
                                nibState = nibTiltTestState,
                                currentSample = currentSample,
                                pressureBuckets = pressureStats.histogramBuckets,
                                onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = false) },
                                onResetTest = { viewModel.resetNibTiltTest() },
                                onSaveReport = { viewModel.saveNibTiltTestToLogs() }
                            )

                            LabWorkspaceMode.BURST_TEST -> BurstSpeedTestModeScreen(
                                burstState = burstSpeedTestState,
                                currentSample = currentSample,
                                onMotionEvent = { w, h, ev -> viewModel.recordBurstSpeedMotionEvent(w, h, ev) },
                                onStartRace = { viewModel.startBurstSpeedTest() },
                                onSaveReport = { viewModel.saveBurstSpeedToLogs() }
                            )

                            LabWorkspaceMode.BENCH -> when (currentTab) {
                        LabTab.CANVAS -> PrecisionCanvasScreen(
                            currentSample = currentSample,
                            latencyMetrics = latencyMetrics,
                            pressureStats = pressureStats,
                            pressureCurvePoints = pressureCurvePoints,
                            strokeSegments = strokeSegments,
                            hoverTrail = hoverTrail,
                            canvasSubMode = canvasSubMode,
                            verifiedGridCells = verifiedGridCells,
                            jitterStats = jitterStats,
                            stylusOnlyMode = stylusOnlyMode,
                            rejectedFingerCount = rejectedFingerCount,
                            isRecording = isRecording,
                            recordedSampleCount = recordedSampleCount,
                            uiLayoutStyle = uiLayoutStyle,
                            complexTestingEnabled = complexTestingEnabled,
                            superComplexModeEnabled = superComplexModeEnabled,
                            haymanModeEnabled = haymanModeEnabled,
                            calibrationModeEnabled = calibrationModeEnabled,
                            emfSnapshot = emfSnapshot,
                            imuSnapshot = imuSnapshot,
                            rawMotionPacket = rawMotionPacket,
                            superComplexState = superComplexState,
                            haymanState = haymanState,
                            calibrationState = calibrationState,
                            heatmapState = canvasHeatmapState,
                            onSelectHeatmapMode = { hm -> viewModel.selectCanvasHeatmapMode(hm) },
                            onRecordHeatmapSample = { ev, cw, ch ->
                                viewModel.recordCanvasHeatmapEvent(ev, cw, ch)
                            },
                            onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = true) },
                            onSelectSubMode = { mode -> viewModel.selectCanvasSubMode(mode) },
                            onMarkGridCell = { cell -> viewModel.markGridCellHit(cell) },
                            onRecordJitterSample = { x, y, sx, sy, ex, ey ->
                                viewModel.recordJitterSample(x, y, sx, sy, ex, ey)
                            },
                            onToggleStylusOnly = { viewModel.toggleStylusOnlyMode() },
                            onClearCanvas = { viewModel.clearCanvas() },
                            onToggleRecording = {
                                if (isRecording) viewModel.stopAndSaveSession()
                                else viewModel.startRecording("Canvas Precision")
                            },
                            onQuickSave = { viewModel.quickSaveLiveBuffer() },
                            basicModeEnabled = basicModeEnabled,
                            spectralOverdriveEnabled = spectralOverdriveEnabled,
                            quantumFftState = quantumFftState,
                            canvasBrushFx = canvasBrushFx,
                            caliperStats = canvasCaliperStats,
                            onSelectBrushFx = { fx -> viewModel.selectCanvasBrushFx(fx) },
                            pressureCurveSynced = pressureCurveState.syncToPrecisionCanvas,
                            onOpenCurveLab = { viewModel.selectWorkspaceMode(LabWorkspaceMode.PRESSURE_CURVE_LAB) },
                            velocityPredictionEnabled = velocityStrokePredictionEnabled,
                            highGainMagnetAlertEnabled = highGainMagnetAlertEnabled,
                            neonGridEnabled = neonBlueprintGridEnabled,
                            onCanvasSizeChanged = { cw, ch -> viewModel.updateCanvasBounds(cw, ch) }
                        )

                        LabTab.HOVER_LATENCY -> HoverLatencyScreen(
                            currentSample = currentSample,
                            waveformBuffer = waveformBuffer,
                            hoverTrail = hoverTrail,
                            latencyMetrics = latencyMetrics,
                            isRecording = isRecording,
                            recordedSampleCount = recordedSampleCount,
                            uiLayoutStyle = uiLayoutStyle,
                            complexTestingEnabled = complexTestingEnabled,
                            superComplexModeEnabled = superComplexModeEnabled,
                            haymanModeEnabled = haymanModeEnabled,
                            calibrationModeEnabled = calibrationModeEnabled,
                            emfSnapshot = emfSnapshot,
                            imuSnapshot = imuSnapshot,
                            rawMotionPacket = rawMotionPacket,
                            superComplexState = superComplexState,
                            haymanState = haymanState,
                            onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = false) },
                            onResetMetrics = { viewModel.resetMetrics() },
                            onToggleRecording = {
                                if (isRecording) viewModel.stopAndSaveSession()
                                else viewModel.startRecording("Hover & Latency")
                            },
                            onOpenTouchToVisual = {
                                viewModel.selectWorkspaceMode(LabWorkspaceMode.TOUCH_TO_VISUAL_LATENCY)
                            },
                            onOpenHoverTiltLab = {
                                viewModel.selectWorkspaceMode(LabWorkspaceMode.HOVER_TILT_LAB)
                            },
                            hoverLabMetrics = hoverLabMetrics,
                            onRecordHoverDrillHit = { ms -> viewModel.recordHoverDrillHit(ms) },
                            onResetHoverMetrics = { viewModel.resetHoverLabMetrics() }
                        )

                        LabTab.OSCILLOSCOPE -> OscilloscopeScreen(
                            currentSample = currentSample,
                            waveformBuffer = waveformBuffer,
                            hoverTrail = hoverTrail,
                            latencyMetrics = latencyMetrics,
                            pressureStats = pressureStats,
                            deviceProfile = deviceProfile,
                            oscilloscopePaused = oscilloscopePaused,
                            sensorsSubMode = sensorsSubMode,
                            complexTestingEnabled = complexTestingEnabled,
                            superComplexModeEnabled = superComplexModeEnabled,
                            haymanModeEnabled = haymanModeEnabled,
                            calibrationModeEnabled = calibrationModeEnabled,
                            uiLayoutStyle = uiLayoutStyle,
                            emfSnapshot = emfSnapshot,
                            gyroHistory = gyroHistory,
                            imuSnapshot = imuSnapshot,
                            rawMotionPacket = rawMotionPacket,
                            axisCapabilities = axisCapabilities,
                            superComplexState = superComplexState,
                            haymanState = haymanState,
                            calibrationState = calibrationState,
                            onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = false) },
                            onTogglePaused = { viewModel.toggleOscilloscopePaused() },
                            onResetStats = { viewModel.resetMetrics() },
                            onSelectSensorsSubMode = { mode -> viewModel.selectSensorsSubMode(mode) },
                            onToggleSuperComplexMode = { enabled -> viewModel.setSuperComplexMode(enabled) },
                            onToggleHaymanMode = { enabled -> viewModel.setHaymanMode(enabled) },
                            onCalibrateEmf = { viewModel.calibrateEmfBaseline() },
                            onOpenSettings = { showSettingsDialog = true },
                            spectralOverdriveEnabled = spectralOverdriveEnabled && !basicModeEnabled,
                            quantumFftState = quantumFftState,
                            basicModeEnabled = basicModeEnabled,
                            onSelectFftChannel = { ch -> viewModel.selectFftChannel(ch) },
                            onFftProbeMotionEvent = { ev -> viewModel.recordQuantumFftMotionEvent(ev) },
                            onResetFft = { viewModel.resetQuantumFftLab() }
                        )

                        LabTab.TESTS_ARENA -> TestsArenaBottomTabScreen(
                            wizardState = activeCalibrationWizard,
                            timedAuditState = timedAuditState,
                            palmTestState = palmTestState,
                            nibTiltTestState = nibTiltTestState,
                            burstSpeedTestState = burstSpeedTestState,
                            suiteTestsProgress = suiteTestsProgress,
                            onLaunchTestMode = { mode -> viewModel.selectWorkspaceMode(mode) },
                            basicModeEnabled = basicModeEnabled
                        )

                        LabTab.PEN_ARCADE -> PenArcadeScreen(
                            arcadeState = penArcadeState,
                            currentSample = currentSample,
                            hqPinpointGuideEnabled = hqPinpointGuideEnabled,
                            onSelectSubMode = { subMode -> viewModel.selectArcadeSubMode(subMode) },
                            onSelectCity = { city -> viewModel.selectArcadeCity(city) },
                            onRollRandomDare = { viewModel.rollRandomArcadeDare() },
                            onMotionEvent = { w, h, ev -> viewModel.recordArcadeMotionEvent(w, h, ev) },
                            onResetArcade = { viewModel.resetArcadeArena() },
                            onSaveScore = { viewModel.saveArcadeRunToLogs() }
                        )

                        LabTab.WACOM_ENG -> WacomEngineeringScreen(
                            deviceProfile = deviceProfile,
                            currentSample = currentSample,
                            lastHoverReading = lastHoverReading,
                            lastTouchReading = lastTouchReading,
                            deviceResponseState = deviceResponseState,
                            waveformBuffer = waveformBuffer,
                            latencyMetrics = latencyMetrics,
                            pressureStats = pressureStats,
                            emfSnapshot = emfSnapshot,
                            imuSnapshot = imuSnapshot,
                            rawMotionPacket = rawMotionPacket,
                            superComplexState = superComplexState,
                            axisCapabilities = axisCapabilities,
                            rejectedFingerCount = rejectedFingerCount,
                            complexTestingEnabled = complexTestingEnabled,
                            superComplexModeEnabled = superComplexModeEnabled,
                            ipadStylusModeEnabled = ipadStylusModeEnabled,
                            ipadOs26To27Enabled = ipadOs26To27Enabled,
                            liquidGlassEnabled = liquidGlassEnabled,
                            onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = false) },
                            onToggleComplexTesting = { enabled -> viewModel.setComplexTesting(enabled) },
                            onToggleSuperComplexMode = { enabled -> viewModel.setSuperComplexMode(enabled) },
                            onProbeHardware = { viewModel.runStatusPulseCheck() },
                            onSaveEngineeringReport = { viewModel.saveWacomEngineeringSnapshotToLogs() },
                            onOpenNextLevelDiagnostic = {
                                viewModel.selectWorkspaceMode(LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC)
                            },
                            onOpenNibHealthLab = {
                                viewModel.selectWorkspaceMode(LabWorkspaceMode.NIB_HEALTH_LAB)
                            },
                            onOpenMagnetMap = {
                                viewModel.selectWorkspaceMode(LabWorkspaceMode.MAGNET_INTERFERENCE_MAPPER)
                            }
                        )

                        LabTab.SUBSYSTEM_HUB -> SubsystemStatusScreen(
                            hubState = subsystemHubState,
                            deviceProfile = deviceProfile,
                            currentSample = currentSample,
                            waveformBuffer = waveformBuffer,
                            hoverTrail = hoverTrail,
                            latencyMetrics = latencyMetrics,
                            pressureStats = pressureStats,
                            emfSnapshot = emfSnapshot,
                            imuSnapshot = imuSnapshot,
                            rawMotionPacket = rawMotionPacket,
                            deviceResponseState = deviceResponseState,
                            superComplexState = superComplexState,
                            axisCapabilities = axisCapabilities,
                            bluetoothStatus = bluetoothStatus,
                            ipadStylusModeEnabled = ipadStylusModeEnabled,
                            liquidGlassEnabled = liquidGlassEnabled,
                            superComplexModeEnabled = superComplexModeEnabled,
                            onSelectCategory = { cat -> viewModel.selectSubsystemCategory(cat) },
                            onSelectNode = { code -> viewModel.selectSubsystemNode(code) },
                            onScanBus = { viewModel.runSubsystemBusScan() },
                            onToggleWatchdog = { viewModel.toggleSubsystemWatchdog() },
                            onMotionEvent = { ev -> viewModel.recordSubsystemMotionEvent(ev) },
                            onSaveReport = { viewModel.saveSubsystemReportToLogs() },
                            onOpenNextLevelDiagnostic = {
                                viewModel.selectWorkspaceMode(LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC)
                            },
                            onOpenMagnetMap = {
                                viewModel.selectWorkspaceMode(LabWorkspaceMode.MAGNET_INTERFERENCE_MAPPER)
                            },
                            onInjectTestBurst = { viewModel.injectSubsystemTestBurst() },
                            onStressDmaRing = { viewModel.stressSubsystemDmaRing() },
                            onToggleTurboRail = { viewModel.toggleSubsystemTurboRail() },
                            onTriggerIrqStorm = { viewModel.triggerSubsystemIrqStorm() },
                            onFlushDmaRing = { viewModel.flushSubsystemDmaRing() },
                            onVerifyNvm = { viewModel.verifySubsystemNvm() }
                        )

                        LabTab.LIVE_STUDIO -> LivePenStudioScreen(
                            studioState = liveStudioState,
                            currentSample = currentSample,
                            latencyMetrics = latencyMetrics,
                            liquidGlassEnabled = liquidGlassEnabled,
                            onSelectBrush = { style -> viewModel.selectStudioBrush(style) },
                            onSelectPalette = { idx -> viewModel.selectStudioPalette(idx) },
                            onToggleMirror = { viewModel.toggleStudioMirror() },
                            onMotionEvent = { ev -> viewModel.recordLiveStudioMotionEvent(ev) },
                            onUndoStroke = { viewModel.undoLiveStudioStroke() },
                            onClearCanvas = { viewModel.clearLiveStudioCanvas() },
                            onSaveSession = { viewModel.saveLiveStudioToLogs() }
                        )

                        LabTab.AIR_BLUETOOTH -> AirBluetoothScreen(
                            currentSample = currentSample,
                            airChecklist = airChecklist,
                            buttonLogs = buttonLogs,
                            bluetoothStatus = bluetoothStatus,
                            deviceProfile = deviceProfile,
                            imuSnapshot = imuSnapshot,
                            gyroHistory = gyroHistory,
                            note8ModeEnabled = note8ModeEnabled,
                            ipadStylusModeEnabled = ipadStylusModeEnabled,
                            complexTestingEnabled = complexTestingEnabled,
                            superComplexModeEnabled = superComplexModeEnabled,
                            haymanModeEnabled = haymanModeEnabled,
                            calibrationModeEnabled = calibrationModeEnabled,
                            uiLayoutStyle = uiLayoutStyle,
                            emfSnapshot = emfSnapshot,
                            rawMotionPacket = rawMotionPacket,
                            superComplexState = superComplexState,
                            haymanState = haymanState,
                            onMotionEvent = { ev -> viewModel.onMotionEvent(ev, recordStrokeOnCanvas = false) },
                            onRefreshBluetooth = { viewModel.refreshBluetoothStatus() },
                            onToggleBleScan = { viewModel.toggleBleScan() },
                            onClearButtonLogs = { viewModel.clearButtonLogs() },
                            onOpenSettings = { showSettingsDialog = true },
                            onOpenAirValidator = {
                                viewModel.selectWorkspaceMode(LabWorkspaceMode.AIR_ACTIONS_VALIDATOR)
                            },
                            airGestureState = airGestureVectorState,
                            onAirGestureMotionEvent = { w, h, ev -> viewModel.recordAirGestureMotionEvent(w, h, ev) },
                            onResetAirGesture = { viewModel.resetAirGestureVectorLab() },
                            onRunHidPing = { viewModel.runHidProbePing() }
                        )

                        LabTab.DATA_LOGS -> DataLogsScreen(
                            sessions = savedSessions,
                            uiLayoutStyle = uiLayoutStyle,
                            complexTestingEnabled = complexTestingEnabled,
                            superComplexModeEnabled = superComplexModeEnabled,
                            haymanModeEnabled = haymanModeEnabled,
                            calibrationModeEnabled = calibrationModeEnabled,
                            emfSnapshot = emfSnapshot,
                            imuSnapshot = imuSnapshot,
                            rawMotionPacket = rawMotionPacket,
                            superComplexState = superComplexState,
                            haymanState = haymanState,
                            liveWaveform = waveformBuffer,
                            liveLatency = latencyMetrics,
                            livePressureStats = pressureStats,
                            onQuickSaveSnapshot = { viewModel.quickSaveLiveBuffer() },
                            onOpenSessionPdf = { session ->
                                val payload = viewModel.prepareSessionPdfExport(session)
                                ReportExporter.createOpenIntent(
                                    context,
                                    payload.fileName,
                                    payload.mimeType,
                                    payload.bytes
                                ).onSuccess { openIntent ->
                                    runCatching { context.startActivity(openIntent) }
                                        .onFailure {
                                            runCatching {
                                                context.startActivity(
                                                    Intent.createChooser(openIntent, "Open PDF Report")
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                )
                                            }.onFailure {
                                                viewModel.showStatusBanner("No PDF viewer app found; tap PDF to save to device.")
                                            }
                                        }
                                }.onFailure { err ->
                                    viewModel.showStatusBanner("Open PDF failed: ${err.message}")
                                }
                                viewModel.clearPendingExport()
                            },
                            onOpenSessionPng = { session ->
                                val payload = viewModel.prepareSessionPngExport(session)
                                ReportExporter.createOpenIntent(
                                    context,
                                    payload.fileName,
                                    payload.mimeType,
                                    payload.bytes
                                ).onSuccess { openIntent ->
                                    runCatching { context.startActivity(openIntent) }
                                        .onFailure {
                                            runCatching {
                                                context.startActivity(
                                                    Intent.createChooser(openIntent, "Open PNG Report")
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                )
                                            }.onFailure {
                                                viewModel.showStatusBanner("No Gallery/image viewer app found; tap PNG to save.")
                                            }
                                        }
                                }.onFailure { err ->
                                    viewModel.showStatusBanner("Open PNG failed: ${err.message}")
                                }
                                viewModel.clearPendingExport()
                            },
                            onSaveSessionPdf = { session ->
                                val payload = viewModel.prepareSessionPdfExport(session)
                                pdfCreateLauncher.launch(payload.fileName)
                            },
                            onSaveSessionPng = { session ->
                                val payload = viewModel.prepareSessionPngExport(session)
                                pngCreateLauncher.launch(payload.fileName)
                            },
                            onShareSessionPdf = { session ->
                                val payload = viewModel.prepareSessionPdfExport(session)
                                ReportExporter.createShareIntent(
                                    context,
                                    payload.fileName,
                                    payload.mimeType,
                                    payload.bytes
                                ).onSuccess { shareIntent ->
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share PDF Report")
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    )
                                }.onFailure { err ->
                                    viewModel.showStatusBanner("Share failed: ${err.message}")
                                }
                                viewModel.clearPendingExport()
                            },
                            onShareSessionPng = { session ->
                                val payload = viewModel.prepareSessionPngExport(session)
                                ReportExporter.createShareIntent(
                                    context,
                                    payload.fileName,
                                    payload.mimeType,
                                    payload.bytes
                                ).onSuccess { shareIntent ->
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share PNG Report")
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    )
                                }.onFailure { err ->
                                    viewModel.showStatusBanner("Share failed: ${err.message}")
                                }
                                viewModel.clearPendingExport()
                            },
                            onSaveAllPdf = { list ->
                                val payload = viewModel.prepareBatchPdfExport(list)
                                pdfCreateLauncher.launch(payload.fileName)
                            },
                            onSaveAllPng = { list ->
                                val payload = viewModel.prepareBatchPngExport(list)
                                pngCreateLauncher.launch(payload.fileName)
                            },
                            onDeleteSession = { id -> viewModel.deleteSession(id) },
                            onClearAllSessions = { viewModel.clearAllSessions() },
                            onDecodeSamples = { json -> viewModel.decodeSessionSamples(json) }
                        )
                        }

                            else -> DynamicSuiteTestScreen(
                                mode = workspaceMode,
                                progress = suiteTestsProgress[workspaceMode]
                                    ?: SuiteTestCatalog.initialProgress(workspaceMode),
                                currentSample = currentSample,
                                waveformBuffer = waveformBuffer,
                                hoverTrail = hoverTrail,
                                latencyMetrics = latencyMetrics,
                                onMotionEvent = { w, h, ev ->
                                    viewModel.recordSuiteTestMotionEvent(workspaceMode, w, h, ev)
                                },
                                onResetTest = { viewModel.resetSuiteTest(workspaceMode) },
                                onSaveReport = { viewModel.saveSuiteTestToLogs(workspaceMode) }
                            )
                        }
                    }
                }
                if (!basicModeEnabled) {
                    GlobalBottomMethodNoticeBar(liquidGlassEnabled = liquidGlassEnabled)
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            basicModeEnabled = basicModeEnabled,
            note8ModeEnabled = note8ModeEnabled,
            ipadStylusModeEnabled = ipadStylusModeEnabled,
            ipadOs26To27Enabled = ipadOs26To27Enabled,
            liquidGlassEnabled = liquidGlassEnabled,
            complexTestingEnabled = complexTestingEnabled,
            superComplexModeEnabled = superComplexModeEnabled,
            haymanModeEnabled = haymanModeEnabled,
            android8To11HaymanEnabled = android8To11HaymanEnabled,
            calibrationModeEnabled = calibrationModeEnabled,
            spectralOverdriveEnabled = spectralOverdriveEnabled,
            hqPinpointGuideEnabled = hqPinpointGuideEnabled,
            hapticSnapFeedbackEnabled = hapticSnapFeedbackEnabled,
            velocityStrokePredictionEnabled = velocityStrokePredictionEnabled,
            highGainMagnetAlertEnabled = highGainMagnetAlertEnabled,
            neonBlueprintGridEnabled = neonBlueprintGridEnabled,
            uiLayoutStyle = uiLayoutStyle,
            darkTheme = darkTheme,
            stylusOnlyMode = stylusOnlyMode,
            deviceSummary = "${deviceProfile.manufacturer} ${deviceProfile.modelName} • ${deviceProfile.matchedGeneration} (API ${deviceProfile.apiLevel})",
            onToggleBasicMode = { enabled -> viewModel.setBasicMode(enabled) },
            onToggleNote8Mode = { enabled -> viewModel.setNote8Mode(enabled) },
            onToggleIpadStylusMode = { enabled -> viewModel.setIpadStylusMode(enabled) },
            onToggleIpadOs26To27 = { enabled -> viewModel.setIpadOs26To27Mode(enabled) },
            onToggleLiquidGlass = { enabled -> viewModel.setLiquidGlassMode(enabled) },
            onToggleComplexTesting = { enabled -> viewModel.setComplexTesting(enabled) },
            onToggleSuperComplexMode = { enabled -> viewModel.setSuperComplexMode(enabled) },
            onToggleHaymanMode = { enabled -> viewModel.setHaymanMode(enabled) },
            onToggleAndroid8To11Hayman = { enabled -> viewModel.setAndroid8To11HaymanMode(enabled) },
            onToggleCalibrationMode = { enabled -> viewModel.setCalibrationMode(enabled) },
            onToggleSpectralOverdrive = { enabled -> viewModel.setSpectralOverdriveMode(enabled) },
            onToggleHqPinpointGuide = { enabled -> viewModel.setHqPinpointGuideEnabled(enabled) },
            onToggleHapticSnap = { enabled -> viewModel.setHapticSnapFeedbackEnabled(enabled) },
            onToggleVelocityPrediction = { enabled -> viewModel.setVelocityStrokePredictionEnabled(enabled) },
            onToggleHighGainMagnetAlert = { enabled -> viewModel.setHighGainMagnetAlertEnabled(enabled) },
            onToggleNeonBlueprintGrid = { enabled -> viewModel.setNeonBlueprintGridEnabled(enabled) },
            onSelectUiLayoutStyle = { style -> viewModel.setUiLayoutStyle(style) },
            onToggleDarkTheme = { viewModel.toggleTheme() },
            onToggleStylusOnly = { viewModel.toggleStylusOnlyMode() },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun SettingsDialog(
    basicModeEnabled: Boolean,
    note8ModeEnabled: Boolean,
    ipadStylusModeEnabled: Boolean,
    ipadOs26To27Enabled: Boolean,
    liquidGlassEnabled: Boolean,
    complexTestingEnabled: Boolean,
    superComplexModeEnabled: Boolean,
    haymanModeEnabled: Boolean,
    android8To11HaymanEnabled: Boolean,
    calibrationModeEnabled: Boolean,
    spectralOverdriveEnabled: Boolean,
    hqPinpointGuideEnabled: Boolean,
    hapticSnapFeedbackEnabled: Boolean,
    velocityStrokePredictionEnabled: Boolean,
    highGainMagnetAlertEnabled: Boolean,
    neonBlueprintGridEnabled: Boolean,
    uiLayoutStyle: UiLayoutStyle,
    darkTheme: Boolean,
    stylusOnlyMode: Boolean,
    deviceSummary: String,
    onToggleBasicMode: (Boolean) -> Unit,
    onToggleNote8Mode: (Boolean) -> Unit,
    onToggleIpadStylusMode: (Boolean) -> Unit,
    onToggleIpadOs26To27: (Boolean) -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onToggleComplexTesting: (Boolean) -> Unit,
    onToggleSuperComplexMode: (Boolean) -> Unit,
    onToggleHaymanMode: (Boolean) -> Unit,
    onToggleAndroid8To11Hayman: (Boolean) -> Unit,
    onToggleCalibrationMode: (Boolean) -> Unit,
    onToggleSpectralOverdrive: (Boolean) -> Unit,
    onToggleHqPinpointGuide: (Boolean) -> Unit,
    onToggleHapticSnap: (Boolean) -> Unit,
    onToggleVelocityPrediction: (Boolean) -> Unit,
    onToggleHighGainMagnetAlert: (Boolean) -> Unit,
    onToggleNeonBlueprintGrid: (Boolean) -> Unit,
    onSelectUiLayoutStyle: (UiLayoutStyle) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onToggleStylusOnly: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "S Pen Lab Settings",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (basicModeEnabled) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (basicModeEnabled) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Basic Mode",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Clears complex telemetry, keeps simple tabs & modes, and drops tests down to 5 core checks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = basicModeEnabled,
                            onCheckedChange = onToggleBasicMode,
                            modifier = Modifier.testTag("basic_mode_switch")
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Complex testing",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Adds EMF & EMR coil search, Gyroscope from Air Actions IMU, raw MotionEvent packet inspector & digitizer axis ranges.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = complexTestingEnabled,
                        onCheckedChange = onToggleComplexTesting,
                        modifier = Modifier.testTag("complex_testing_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Super Complex Mode",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Transforms Canvas & Sensors with a Hyper-Telemetry HUD, nib velocity & dP/dt oscilloscope, Δt histogram, sub-frame burst & full sensor matrix.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = superComplexModeEnabled,
                        onCheckedChange = onToggleSuperComplexMode,
                        modifier = Modifier.testTag("super_complex_mode_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Hayman Mode",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Enables FASTEST IMU & magnetometer polling, high-gain EMF (4µT), and dual Finger + S Pen multi-pointer tracking with live ellipses.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = haymanModeEnabled,
                        onCheckedChange = onToggleHaymanMode,
                        modifier = Modifier.testTag("hayman_mode_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Android 8 – Android 11",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Brings back the original unthrottled Hayman Mode (raw 0ms IMU & EMF stream without 16ms UI throttle) for Android 8–11 devices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = android8To11HaymanEnabled,
                        onCheckedChange = onToggleAndroid8To11Hayman,
                        modifier = Modifier.testTag("android_8_11_hayman_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Pro Calibration Mode",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Adds radial target & 4-corner accuracy overlay on Canvas plus live pressure-curve linearity, edge sweep & radial drift scoring.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = calibrationModeEnabled,
                        onCheckedChange = onToggleCalibrationMode,
                        modifier = Modifier.testTag("calibration_mode_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Spectral Overdrive DSP",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Streams a live 16-bin Hann DFT sparkline, ADC ENOB & SNR telemetry HUD across Canvas and Sensors.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = spectralOverdriveEnabled,
                        onCheckedChange = onToggleSpectralOverdrive,
                        modifier = Modifier.testTag("spectral_overdrive_switch")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "UI Layout Style",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Switch between Standard cards, Compact HUD (max canvas), or Engineer telemetry strip.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UiLayoutStyle.entries.forEach { style ->
                            FilterChip(
                                selected = uiLayoutStyle == style,
                                onClick = { onSelectUiLayoutStyle(style) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ui_style_${style.name.lowercase()}"),
                                label = {
                                    Text(
                                        text = style.label,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Samsung Note 8 Mode",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Turns off Bluetooth S Pen checks only (Note 8 S Pen has no Bluetooth). All EMR hover, latency, and 0–4096 pressure tests remain enabled.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = note8ModeEnabled,
                        onCheckedChange = onToggleNote8Mode,
                        modifier = Modifier.testTag("note8_mode_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "iPad Stylus Mode",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tunes telemetry for Apple Pencil / active capacitive stylus (240Hz scan target, tilt/pressure normalization & BLE HID barrel double-tap without EMR coil).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = ipadStylusModeEnabled,
                        onCheckedChange = onToggleIpadStylusMode,
                        modifier = Modifier.testTag("ipad_stylus_mode_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "iPadOS 26 – 27",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Automatically turns ON Liquid Glass UI, floating iPad glass dock & 240Hz Apple Pencil profile.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = ipadOs26To27Enabled,
                        onCheckedChange = onToggleIpadOs26To27,
                        modifier = Modifier.testTag("ipad_os_26_27_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "iPad Liquid Glass UI",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Frosted translucent chrome, specular glass borders, rounded crystal shapes & floating iPad dock.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = liquidGlassEnabled,
                        onCheckedChange = onToggleLiquidGlass,
                        modifier = Modifier.testTag("liquid_glass_switch")
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Dark Oscilloscope Theme", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "High-contrast OLED lab palette",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = { onToggleDarkTheme() },
                        modifier = Modifier.testTag("settings_dark_theme_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Stylus-Only Palm Rejection", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Ignore finger touches on test pads",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = stylusOnlyMode,
                        onCheckedChange = { onToggleStylusOnly() },
                        modifier = Modifier.testTag("settings_stylus_only_switch")
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Arcade HQ Pinpoint Compass", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Draws a live laser sightline & distance arrow toward Google HQ in 3D City Race",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hqPinpointGuideEnabled,
                        onCheckedChange = onToggleHqPinpointGuide,
                        modifier = Modifier.testTag("hq_pinpoint_guide_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Haptic Snap on Checkpoints", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Crisp vibration pulse when hitting calibration targets, HQ checkpoints, or DMA bursts",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hapticSnapFeedbackEnabled,
                        onCheckedChange = onToggleHapticSnap,
                        modifier = Modifier.testTag("haptic_snap_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Canvas Velocity Lookahead (+8ms)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Draws a live nib prediction vector ahead of moving strokes on Canvas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = velocityStrokePredictionEnabled,
                        onCheckedChange = onToggleVelocityPrediction,
                        modifier = Modifier.testTag("velocity_prediction_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("High-Gain Magnet Alert (4µT)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Triggers sensitive 4µT interference alerts on Canvas HUD & Magnet Map",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = highGainMagnetAlertEnabled,
                        onCheckedChange = onToggleHighGainMagnetAlert,
                        modifier = Modifier.testTag("high_gain_magnet_alert_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Canvas Neon Blueprint Grid", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Switches the Canvas background to a glowing CAD half-step blueprint mesh",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = neonBlueprintGridEnabled,
                        onCheckedChange = onToggleNeonBlueprintGrid,
                        modifier = Modifier.testTag("neon_grid_switch")
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Detected: $deviceSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "S Pen Lab v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("settings_app_version_text")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("settings_close_button")
            ) {
                Text("Done")
            }
        }
    )
}

private fun tabIcon(tab: LabTab, selected: Boolean): ImageVector = when (tab) {
    LabTab.CANVAS -> if (selected) Icons.Filled.Brush else Icons.Outlined.Brush
    LabTab.HOVER_LATENCY -> if (selected) Icons.Filled.Speed else Icons.Outlined.Speed
    LabTab.OSCILLOSCOPE -> if (selected) Icons.AutoMirrored.Filled.ShowChart else Icons.AutoMirrored.Outlined.ShowChart
    LabTab.TESTS_ARENA -> if (selected) Icons.Filled.GridView else Icons.Outlined.GridView
    LabTab.PEN_ARCADE -> if (selected) Icons.Filled.Casino else Icons.Outlined.Casino
    LabTab.WACOM_ENG -> if (selected) Icons.Filled.Memory else Icons.Outlined.Memory
    LabTab.SUBSYSTEM_HUB -> if (selected) Icons.Filled.DeveloperBoard else Icons.Outlined.DeveloperBoard
    LabTab.AIR_BLUETOOTH -> if (selected) Icons.Filled.Bluetooth else Icons.Outlined.Bluetooth
    LabTab.LIVE_STUDIO -> if (selected) Icons.Filled.ColorLens else Icons.Outlined.ColorLens
    LabTab.DATA_LOGS -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
}

private fun workspaceModeIcon(mode: LabWorkspaceMode): ImageVector = when (mode) {
    LabWorkspaceMode.BENCH -> Icons.Filled.Science
    LabWorkspaceMode.STATUS -> Icons.Filled.Radar
    LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC -> Icons.Filled.Bolt
    LabWorkspaceMode.MICRO_100_SUITE -> Icons.Filled.Apps
    LabWorkspaceMode.IPAD_PENCIL_PRO_LAB -> Icons.Filled.Draw
    LabWorkspaceMode.EMR_SYNTH_LAB -> Icons.Filled.GraphicEq
    LabWorkspaceMode.QUANTUM_FFT_LAB -> Icons.Filled.GraphicEq
    LabWorkspaceMode.PHYSICS_VECTOR_LAB -> Icons.Filled.Gesture
    LabWorkspaceMode.PARALLAX_OPTICS_LAB -> Icons.Filled.Layers
    LabWorkspaceMode.PRESSURE_CURVE_LAB -> Icons.Filled.Tune
    LabWorkspaceMode.NIB_HEALTH_LAB -> Icons.Filled.Draw
    LabWorkspaceMode.MAGNET_INTERFERENCE_MAPPER -> Icons.Filled.Radar
    LabWorkspaceMode.PEN_3D_ATTITUDE_LAB -> Icons.Filled.Explore
    LabWorkspaceMode.POLLING_JITTER_ARENA -> Icons.Filled.Speed
    LabWorkspaceMode.TOUCH_TO_VISUAL_LATENCY -> Icons.Filled.Speed
    LabWorkspaceMode.HOVER_TILT_LAB -> Icons.Filled.Layers
    LabWorkspaceMode.AIR_ACTIONS_VALIDATOR -> Icons.Filled.Bluetooth
    LabWorkspaceMode.CALIBRATING -> Icons.Filled.Tune
    LabWorkspaceMode.QUICK_AUDIT -> Icons.Filled.Bolt
    LabWorkspaceMode.PALM_TEST -> Icons.Filled.PanTool
    LabWorkspaceMode.NIB_TILT_TEST -> Icons.Filled.Draw
    LabWorkspaceMode.BURST_TEST -> Icons.Filled.Speed
    LabWorkspaceMode.HOVER_HEIGHT_TEST -> Icons.Filled.Layers
    LabWorkspaceMode.EDGE_BEZEL_TEST -> Icons.Filled.BorderOuter
    LabWorkspaceMode.FAST_ZIGZAG_TEST -> Icons.Filled.Gesture
    LabWorkspaceMode.STAIRCASE_FORCE_TEST -> Icons.Filled.Checklist
    LabWorkspaceMode.CIRCLE_TRACER_TEST -> Icons.Filled.RadioButtonChecked
    LabWorkspaceMode.ERASER_BUTTON_TEST -> Icons.Filled.TouchApp
    LabWorkspaceMode.HOVER_FLICK_SNAP_TEST -> Icons.Filled.FlashOn
    LabWorkspaceMode.CORNER_MICRO_TAP_TEST -> Icons.Filled.CheckCircle
    LabWorkspaceMode.EMF_COIL_MAP_TEST -> Icons.Filled.Radar
    LabWorkspaceMode.BATCH_SYNC_TEST -> Icons.Filled.Sync
    LabWorkspaceMode.SCREEN_PROTECTOR_TEST -> Icons.Filled.Layers
    LabWorkspaceMode.MAGNET_INTERFERENCE_TEST -> Icons.Filled.Radar
    LabWorkspaceMode.NOTE_EDGE_CORNER_GRID_TEST -> Icons.Filled.GridView
    LabWorkspaceMode.TRAJECTORY_SMOOTHNESS_TEST -> Icons.Filled.Gesture
    LabWorkspaceMode.DIAGONAL_LINEARITY_TEST -> Icons.AutoMirrored.Filled.ShowChart
    LabWorkspaceMode.STROKE_CONTINUITY_TEST -> Icons.Filled.Brush
    LabWorkspaceMode.TILT_SHADING_TEST -> Icons.Filled.Draw
    LabWorkspaceMode.BARREL_CADENCE_TEST -> Icons.Filled.TouchApp
    LabWorkspaceMode.FEATHER_TOUCH_TEST -> Icons.Filled.Tune
    LabWorkspaceMode.SUBPIXEL_QUANT_TEST -> Icons.Filled.Apps
    LabWorkspaceMode.HOVER_DROPOUT_TEST -> Icons.Filled.Layers
    LabWorkspaceMode.ERASER_INVERSION_TEST -> Icons.Filled.Brush
    LabWorkspaceMode.THERMAL_BURN_TEST -> Icons.Filled.Speed
    LabWorkspaceMode.CORNER_FLICK_TIMING_TEST -> Icons.Filled.FlashOn
    LabWorkspaceMode.PREDICTION_ACCURACY_TEST -> Icons.Filled.CheckCircle
    LabWorkspaceMode.FFT_SPECTRUM_TEST -> Icons.Filled.GraphicEq
    LabWorkspaceMode.POINCARE_JITTER_TEST -> Icons.Filled.BlurOn
    LabWorkspaceMode.AZIMUTH_24_SECTOR_TEST -> Icons.Filled.Radar
    LabWorkspaceMode.FORCE_IMPULSE_TEST -> Icons.Filled.Bolt
    LabWorkspaceMode.MICRO_SPIRAL_TEST -> Icons.Filled.RadioButtonChecked
    LabWorkspaceMode.EMR_HARMONIC_DRIFT_TEST -> Icons.AutoMirrored.Filled.ShowChart
}
