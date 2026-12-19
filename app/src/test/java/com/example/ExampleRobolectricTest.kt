package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LabWorkspaceMode
import com.example.data.model.SubsystemCategory
import com.example.data.model.UiLayoutStyle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetLabStateBeforeTest() {
        runCatching {
            val field = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            (field.get(null) as? MutableMap<*, *>)?.clear()
        }
        composeRule.runOnUiThread {
            val vm = composeRule.activity.viewModel
            vm.selectWorkspaceMode(LabWorkspaceMode.BENCH)
            vm.setBasicMode(false)
            vm.setAndroid8To11HaymanMode(false)
            vm.setHaymanMode(false)
            vm.setSuperComplexMode(false)
            vm.setComplexTesting(false)
            vm.setCalibrationMode(false)
            vm.setNote8Mode(false)
            vm.setIpadOs26To27Mode(false)
            vm.setLiquidGlassMode(false)
            vm.setIpadStylusMode(false)
            vm.setUiLayoutStyle(UiLayoutStyle.STANDARD)
            vm.setHqPinpointGuideEnabled(true)
            vm.setHapticSnapFeedbackEnabled(true)
            vm.setVelocityStrokePredictionEnabled(false)
            vm.setHighGainMagnetAlertEnabled(false)
            vm.setNeonBlueprintGridEnabled(false)
            vm.clearStatusBanner()
            composeRule.activity.application
                .getSharedPreferences("spen_lab_prefs", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
        composeRule.waitForIdle()
    }

    @After
    fun clearPrefsAfterTest() {
        runCatching {
            val field = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            (field.get(null) as? MutableMap<*, *>)?.clear()
        }
        composeRule.activity.application
            .getSharedPreferences("spen_lab_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun appNameMatchesSPenLab() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("S Pen Lab", appName)
        assertEquals("4.1", BuildConfig.VERSION_NAME)
        assertEquals(41, BuildConfig.VERSION_CODE)
    }

    @Test
    fun navigationAndCanvasSubTestsWork() {
        composeRule.onNodeWithText("Precision S Pen Digitizer Canvas").assertIsDisplayed()

        // Switch Canvas sub-modes (Dead-Zone Grid & Jitter Ruler)
        composeRule.onNodeWithTag("canvas_submode_dead_zone_grid").performClick()
        composeRule.onNodeWithText("4×6 Edge & Dead-Zone Grid Test").assertIsDisplayed()

        composeRule.onNodeWithTag("canvas_submode_jitter_line").performClick()
        composeRule.onNodeWithText("Diagonal EMR Jitter Ruler Test").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_hover_latency").performClick()
        composeRule.onNodeWithText("Hover & Touch Delay Lab").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_oscilloscope").performClick()
        composeRule.onNodeWithText("0–4096 Pressure Oscilloscope").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.onNodeWithText("Bluetooth, Air Actions & Buttons").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_data_logs").performClick()
        composeRule.onNodeWithText("Data Logs & Report Export").assertIsDisplayed()
    }

    @Test
    fun penArcadeBottomModeSupportsTargetBlitzParticlesAndRandomDares() {
        composeRule.onNodeWithTag("nav_tab_pen_arcade").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pen_arcade_screen").assertIsDisplayed()
        composeRule.onNodeWithText("S Pen Reflex Arcade").assertIsDisplayed()

        // 1. Target Blitz: strike initial center target (0.50, 0.50)
        composeRule.onNodeWithTag("arcade_play_pad").performScrollTo().performTouchInput {
            down(center)
            up()
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Target Blitz must pop center target and increment score",
            composeRule.activity.viewModel.penArcadeState.value.targetsPopped >= 1 &&
                composeRule.activity.viewModel.penArcadeState.value.score > 0
        )

        // 2. Particle FX mode: swipe generates neon sparks
        composeRule.onNodeWithTag("arcade_submode_force_ribbon").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arcade_play_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 30f, centerY),
                end = Offset(centerX + 30f, centerY + 20f),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Particle FX mode must emit particles",
            composeRule.activity.viewModel.penArcadeState.value.totalParticlesEmitted > 1
        )

        // 3. Random Dare Roulette: stationary hover must NOT auto-complete (stays 0%); real swipe charges progress!
        composeRule.onNodeWithTag("arcade_roll_dare_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        val vmArcade = composeRule.activity.viewModel
        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            repeat(6) { idx ->
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 180f + (idx % 2) * 0.5f
                        y = 110f
                        setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, 0.5f)
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    now, now + idx * 12L,
                    android.view.MotionEvent.ACTION_HOVER_MOVE,
                    1, props, coords, 0, 0, 1f, 1f, 0, 0,
                    android.view.InputDevice.SOURCE_STYLUS, 0
                )
                vmArcade.recordArcadeMotionEvent(400f, 210f, ev)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(
            "Stationary hover must NOT advance Random Dare progress",
            0,
            vmArcade.penArcadeState.value.dareProgressPct
        )

        composeRule.onNodeWithTag("arcade_play_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 45f, centerY - 25f),
                end = Offset(centerX + 45f, centerY + 25f),
                durationMillis = 90
            )
        }
        composeRule.waitForIdle()
        val darePctAfterSwipe = vmArcade.penArcadeState.value.dareProgressPct
        org.junit.Assert.assertTrue(
            "Random Dare mode must advance dare progress on real swipe (was $darePctAfterSwipe)",
            darePctAfterSwipe in 1..99
        )
    }

    @Test
    fun note8ModeInSettingsTurnsOffBluetoothOnly() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Samsung Note 8 Mode").performScrollTo().assertIsDisplayed()

        // Enable Note 8 Mode
        composeRule.onNodeWithTag("note8_mode_switch").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // Verify Air & BT screen disables Bluetooth while keeping EMR side button tests
        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("EMR Side Button Primary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("BT OFF (NOTE 8)").performScrollTo().assertIsDisplayed()

        // Verify 0-4096 pressure oscilloscope remains completely active
        composeRule.onNodeWithTag("nav_tab_oscilloscope").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("0–4096 Pressure Oscilloscope").assertIsDisplayed()
    }

    @Test
    fun ipadStylusModeInSettingsUpdatesProfileAndChecklist() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("iPad Stylus Mode").performScrollTo().assertIsDisplayed()

        // Enable iPad Stylus Mode
        composeRule.onNodeWithTag("ipad_stylus_mode_switch").performScrollTo().assertIsOff().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ipad_stylus_mode_switch").assertIsOn()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // Verify TopAppBar badge and updated deviceProfile
        composeRule.onNodeWithTag("topbar_ipad_stylus_badge").assertIsDisplayed()
        assertEquals(
            "iPad Stylus / Apple Pencil",
            composeRule.activity.viewModel.deviceProfile.value.matchedGeneration
        )
        assertEquals(
            240,
            composeRule.activity.viewModel.deviceProfile.value.expectedRefreshHz
        )

        // Verify Air & BT screen adapts checklist for iPad / Apple Pencil HID
        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("iPad / Apple Pencil HID").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Active Stylus Barrel / Double-Tap").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ipadOs26To27AutomaticallyEnablesLiquidGlassAndIpadUi() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("iPadOS 26 – 27").performScrollTo().assertIsDisplayed()

        // Enable iPadOS 26 - 27 -> automatically activates Liquid Glass UI + iPad Stylus 240Hz
        composeRule.onNodeWithTag("ipad_os_26_27_switch").performScrollTo().assertIsOff().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ipad_os_26_27_switch").assertIsOn()
        composeRule.onNodeWithTag("liquid_glass_switch").performScrollTo().assertIsOn()
        composeRule.onNodeWithTag("ipad_stylus_mode_switch").performScrollTo().assertIsOn()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // Verify Liquid Glass badge, frosted stage banner, and iPadOS 26-27 profile
        composeRule.onNodeWithTag("topbar_liquid_glass_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("ipad_liquid_glass_banner").assertIsDisplayed()
        assertEquals(
            "iPadOS 26–27 • Apple Pencil",
            composeRule.activity.viewModel.deviceProfile.value.matchedGeneration
        )
        assertEquals(240, composeRule.activity.viewModel.deviceProfile.value.expectedRefreshHz)
        org.junit.Assert.assertTrue(composeRule.activity.viewModel.liquidGlassEnabled.value)
    }

    @Test
    fun wacomEngineeringBottomModeShowsComplexAndSuperComplexTelemetry() {
        composeRule.onNodeWithTag("nav_tab_wacom_eng").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wacom_engineering_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Wacom & S Pen Engineering").assertIsDisplayed()

        // Verify Live Screen-Responsive Computer renders and responds live to touch mirror input
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_live_computer_card"))
        composeRule.onNodeWithTag("wacom_live_computer_card").assertIsDisplayed()
        composeRule.onNodeWithText("Live Screen-Responsive Computer").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_computer_touch_mirror").performTouchInput {
            swipe(
                start = Offset(centerX - 35f, centerY - 12f),
                end = Offset(centerX + 35f, centerY + 18f),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Touching computer mirror must update live waveform buffer",
            composeRule.activity.viewModel.waveformBuffer.value.isNotEmpty()
        )
        composeRule.onNodeWithTag("wacom_computer_terminal").assertIsDisplayed()

        // Touch the Phase + dP/dt probe pad to generate live packet geometry & physics dynamics
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_eng_probe_pad"))
        composeRule.onNodeWithTag("wacom_eng_probe_pad").performTouchInput {
            swipe(
                start = Offset(centerX - 30f, centerY - 10f),
                end = Offset(centerX + 35f, centerY + 20f),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()

        // Toggle Complex and Super Complex modes right inside the Wacom Engineering mode
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_toggle_complex_pill"))
        composeRule.onNodeWithTag("wacom_toggle_complex_pill").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(composeRule.activity.viewModel.complexTestingEnabled.value)

        composeRule.onNodeWithTag("wacom_toggle_super_pill").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(composeRule.activity.viewModel.superComplexModeEnabled.value)

        // Verify Physics, EMF Coil & Timing Budget card reflects SUPER ACTIVE
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_eng_physics_card"))
        composeRule.onNodeWithTag("wacom_eng_physics_card").assertIsDisplayed()
        composeRule.onNodeWithText("SUPER ACTIVE").assertIsDisplayed()

        // Verify additional complex engineering modules render cleanly
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_fft_linearity_card"))
        composeRule.onNodeWithTag("wacom_fft_linearity_card").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_register_dump_card"))
        composeRule.onNodeWithTag("wacom_register_dump_card").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_capacitive_grid_card"))
        composeRule.onNodeWithTag("wacom_capacitive_grid_card").assertIsDisplayed()

        // Verify Hyper-Complex ASIC Modules & Fault-Stress Injector
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_smith_lissajous_card"))
        composeRule.onNodeWithTag("wacom_smith_lissajous_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_stress_chaos").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_kalman_matrix_card"))
        composeRule.onNodeWithTag("wacom_kalman_matrix_card").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_hex_stream_card"))
        composeRule.onNodeWithTag("wacom_hex_stream_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_hex_freeze_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FROZEN").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_entropy_polar_card"))
        composeRule.onNodeWithTag("wacom_entropy_polar_card").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_laplacian_quaternion_card"))
        composeRule.onNodeWithTag("wacom_laplacian_quaternion_card").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_pll_dither_card"))
        composeRule.onNodeWithTag("wacom_pll_dither_card").assertIsDisplayed()

        // Verify 28-Channel Wacom Status Matrix + RF/EMR Filter
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_subsystems_status_card"))
        composeRule.onNodeWithTag("wacom_subsystems_status_card").assertIsDisplayed()
        composeRule.onNodeWithText("Wacom 28-Channel Hardware Statuses").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_status_filter_rf").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("10 NODES").assertIsDisplayed()

        // Verify Resonance Sonar Sweep (Eraser 562.5k + Ping button)
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_resonance_sonar_card"))
        composeRule.onNodeWithTag("wacom_resonance_sonar_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_coil_eraser_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("wacom_sonar_ping_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("PING (1)").assertIsDisplayed()

        // Verify Cutaway Cross-Section & Hardware FSM Visualizer
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_nib_cross_section_card"))
        composeRule.onNodeWithTag("wacom_nib_cross_section_card").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_fsm_anomaly_card"))
        composeRule.onNodeWithTag("wacom_fsm_anomaly_card").assertIsDisplayed()

        // Verify Hover, Touch & Live Device Responding card
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_hover_touch_device_card"))
        composeRule.onNodeWithTag("wacom_hover_touch_device_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_hover_reading_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_touch_reading_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_device_response_panel").assertIsDisplayed()

        // Inject real S Pen HOVER_MOVE MotionEvent and verify hover reading + device response update
        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val coords = arrayOf(
                android.view.MotionEvent.PointerCoords().apply {
                    x = 180f
                    y = 220f
                    pressure = 0f
                    setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, 0.45f)
                    setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.35f)
                }
            )
            val hoverEv = android.view.MotionEvent.obtain(
                now, now, android.view.MotionEvent.ACTION_HOVER_MOVE,
                1, props, coords, 0, 0, 1f, 1f, 0, 0,
                android.view.InputDevice.SOURCE_STYLUS, 0
            )
            composeRule.activity.viewModel.onMotionEvent(hoverEv, recordStrokeOnCanvas = false)
            hoverEv.recycle()
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Hover reading must capture stylus hover distance",
            composeRule.activity.viewModel.lastHoverReading.value?.isHovering == true
        )
        org.junit.Assert.assertTrue(
            "Device response must acknowledge hover packet",
            composeRule.activity.viewModel.deviceResponseState.value.hoverEventsTotal >= 1 &&
                composeRule.activity.viewModel.deviceResponseState.value.isHoverActiveNow
        )

        // Touch the Hover/Touch probe overlay and verify touch reading + device echo increment
        val ackBeforeTouch = composeRule.activity.viewModel.deviceResponseState.value.deviceAckSeq
        composeRule.onNodeWithTag("wacom_hover_touch_overlay").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 25f, centerY),
                end = Offset(centerX + 25f, centerY + 12f),
                durationMillis = 70
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Touch reading and device ACK sequence must update after contact swipe",
            composeRule.activity.viewModel.lastTouchReading.value != null &&
                composeRule.activity.viewModel.deviceResponseState.value.deviceAckSeq > ackBeforeTouch
        )

        // Verify the 3 bottom Wacom modules (Die Floorplan, BIST Bench & Differential Eye-Diagram)
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_die_floorplan_card"))
        composeRule.onNodeWithTag("wacom_die_floorplan_card").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_bist_bench_card"))
        composeRule.onNodeWithTag("wacom_bist_bench_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_run_bist_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("BIST #1").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_eye_diagram_card"))
        composeRule.onNodeWithTag("wacom_eye_diagram_card").assertIsDisplayed()

        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_crosstalk_harmonic_card"))
        composeRule.onNodeWithTag("wacom_crosstalk_harmonic_card").assertIsDisplayed()
    }

    @Test
    fun subsystemHubBottomModeShowsRealtimeTelemetryAndWacomSubsystems() {
        composeRule.onNodeWithTag("nav_tab_subsystem_hub").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("subsystem_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Wacom Subsystems & Telemetry").assertIsDisplayed()
        composeRule.onNodeWithTag("realtime_telemetry_viz_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("subsys_probe_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 35f, centerY - 15f),
                end = Offset(centerX + 35f, centerY + 20f),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Swiping on Subsystem Hub probe pad must populate telemetry waveform",
            composeRule.activity.viewModel.waveformBuffer.value.isNotEmpty()
        )

        composeRule.onNodeWithTag("subsys_scan_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Bus scan must increment busProbeCount",
            composeRule.activity.viewModel.subsystemHubState.value.busProbeCount >= 1
        )

        composeRule.onNodeWithTag("subsys_node_emr_tx_coil").performScrollTo()
        composeRule.onNodeWithTag("subsys_filter_rf").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(SubsystemCategory.RF_EMR, composeRule.activity.viewModel.subsystemHubState.value.activeCategory)

        composeRule.onNodeWithTag("subsys_node_emr_tx_coil").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subsys_inspector_card").performScrollTo().assertIsDisplayed()

        // Also check embedded real-time telemetry plot in Hover & Touch Delay Lab
        composeRule.onNodeWithTag("nav_tab_hover_latency").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hover_realtime_telemetry_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun complexTestingAndUiStyleSwitchWork() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        // Enable Complex testing and select Engineer layout style
        composeRule.onNodeWithTag("complex_testing_switch").performScrollTo().assertIsOff().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("complex_testing_switch").assertIsOn()
        composeRule.onNodeWithTag("ui_style_engineer_split").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // TopBar COMPLEX badge & Engineer footer strip on Canvas should appear
        composeRule.onNodeWithTag("topbar_complex_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_engineer_telemetry_strip").assertIsDisplayed()

        // Jump to Complex Lab via TopBar badge and check all deep testing cards
        composeRule.onNodeWithTag("topbar_complex_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("EMF & EMR Coil Search").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Gyroscope & Air Actions IMU").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Raw MotionEvent Packet").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Digitizer MotionRange Axes").performScrollTo().assertIsDisplayed()

        // Switch UI Layout Style to Compact HUD and verify Canvas stays clean
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ui_style_compact_hud").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_canvas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Precision S Pen Digitizer Canvas").assertIsDisplayed()
    }

    @Test
    fun superComplexModeDisplaysDeepDiagnostics() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("super_complex_mode_switch").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("topbar_complex_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_super_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("topbar_complex_badge").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Nib Velocity & dP/dt Dynamics").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sampling Δt & Contact Transitions").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sub-Frame Batched Burst Inspector").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Full Hardware Sensor Matrix").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun haymanModeAndSuperComplexVisuallyDistinguishLab() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("super_complex_mode_switch").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithTag("hayman_mode_switch").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // Both distinct badges appear on TopBar and Canvas HUD
        composeRule.onNodeWithTag("topbar_hayman_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("topbar_complex_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_hayman_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_engineer_telemetry_strip").assertIsDisplayed()

        // Jump to Complex Lab and confirm Hyper-Telemetry banner and Hayman Dual-Input card appear at top
        composeRule.onNodeWithTag("topbar_hayman_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("super_complex_command_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hayman_dual_input_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun haymanModePersistedOnRelaunchAndPermissionDoNotCrash() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        org.junit.Assert.assertTrue(
            "HIGH_SAMPLING_RATE_SENSORS must be declared for SENSOR_DELAY_FASTEST on API 31+",
            permissions.contains(android.Manifest.permission.HIGH_SAMPLING_RATE_SENSORS)
        )

        // Enable Hayman Mode via Settings so preference is persisted
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hayman_mode_switch").performScrollTo().assertIsOff().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("topbar_hayman_badge").assertIsDisplayed()

        // Recreate MainActivity (simulating cold relaunch after swiping from recents with hayman_mode=true)
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("topbar_hayman_badge").assertIsDisplayed()

        // Reset Hayman state on the recreated activity before @After runs
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.viewModel.setAndroid8To11HaymanMode(false)
            activity.viewModel.setHaymanMode(false)
            activity.application
                .getSharedPreferences("spen_lab_prefs", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun android8To11SettingRestoresOriginalHaymanMode() {
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Android 8 – Android 11").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("android_8_11_hayman_switch").performScrollTo().assertIsOff().performClick()
        composeRule.waitForIdle()

        // Enabling Android 8 - Android 11 restores Original Hayman Mode and turns on Hayman Mode automatically
        composeRule.onNodeWithTag("android_8_11_hayman_switch").assertIsOn()
        composeRule.onNodeWithTag("hayman_mode_switch").performScrollTo().assertIsOn()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // Verify TopBar & Canvas badges reflect HAYMAN 8–11 and Hayman card displays Original profile
        composeRule.onNodeWithTag("topbar_hayman_badge").assertIsDisplayed()
        composeRule.onNodeWithText("HAYMAN 8–11").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_hayman_badge").assertIsDisplayed()

        composeRule.onNodeWithTag("topbar_hayman_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hayman_dual_input_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Hayman Original (Android 8–11)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Android 8–11 Original (0ms raw stream)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun superComplexAndComplexModeTransformAllFiveTabs() {
        // 1. Enable Complex testing first and check all 5 tabs show Complex instrumentation
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("complex_testing_switch").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // Canvas
        composeRule.onNodeWithTag("canvas_complex_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_side_instrument_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_engineer_telemetry_strip").assertIsDisplayed()

        // Hover & Touch Delay Lab
        composeRule.onNodeWithTag("nav_tab_hover_latency").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hover_complex_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hover_latency_waveform_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hover_complex_telemetry_card").performScrollTo().assertIsDisplayed()

        // Sensors (0-4096 landing view)
        composeRule.onNodeWithTag("nav_tab_oscilloscope").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sensors_submode_pressure_4096").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sensors_complex_strip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensors_pressure_emf_card").performScrollTo().assertIsDisplayed()

        // Air & BT
        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("air_bt_complex_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_bt_horizon_matrix").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_bt_gyro_card").performScrollTo().assertIsDisplayed()

        // Data Logs
        composeRule.onNodeWithTag("nav_tab_data_logs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("logs_lazy_list").performScrollToNode(hasTestTag("logs_complex_banner"))
        composeRule.onNodeWithTag("logs_complex_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("logs_lazy_list").performScrollToNode(hasTestTag("logs_comparison_chart"))
        composeRule.onNodeWithTag("logs_comparison_chart").assertIsDisplayed()

        // 2. Upgrade to Super Complex Mode and verify all 5 tabs transform with Hyper-Telemetry UI
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("super_complex_mode_switch").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // Canvas
        composeRule.onNodeWithTag("nav_tab_canvas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_super_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_side_instrument_rail").assertIsDisplayed()

        // Hover & Touch Delay Lab
        composeRule.onNodeWithTag("nav_tab_hover_latency").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hover_super_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hover_latency_waveform_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hover_super_dt_histogram").performScrollTo().assertIsDisplayed()

        // Sensors (0-4096 landing view)
        composeRule.onNodeWithTag("nav_tab_oscilloscope").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sensors_submode_pressure_4096").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sensors_super_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensors_super_strip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensors_pressure_dynamics_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensors_pressure_dt_histogram").performScrollTo().assertIsDisplayed()

        // Air & BT
        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("air_bt_super_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_bt_horizon_matrix").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_bt_super_card").performScrollTo().assertIsDisplayed()

        // Data Logs
        composeRule.onNodeWithTag("nav_tab_data_logs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("logs_lazy_list").performScrollToNode(hasTestTag("logs_super_banner"))
        composeRule.onNodeWithTag("logs_super_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("logs_lazy_list").performScrollToNode(hasTestTag("logs_mode_telemetry_matrix"))
        composeRule.onNodeWithTag("logs_mode_telemetry_matrix").assertIsDisplayed()
        composeRule.onNodeWithTag("logs_lazy_list").performScrollToNode(hasTestTag("logs_comparison_chart"))
        composeRule.onNodeWithTag("logs_comparison_chart").assertIsDisplayed()
    }

    @Test
    fun allInputsAllowsFingerTouchStrokesAndCockpitMatrixDisplays() {
        // Default mode is All Inputs (stylusOnlyMode = false)
        org.junit.Assert.assertFalse(composeRule.activity.viewModel.stylusOnlyMode.value)

        composeRule.onNodeWithTag("precision_canvas_surface").performTouchInput {
            swipe(
                start = Offset(centerX - 60f, centerY),
                end = Offset(centerX + 60f, centerY + 40f),
                durationMillis = 120
            )
        }
        composeRule.waitForIdle()

        org.junit.Assert.assertTrue(
            "Finger swipe on All Inputs must record strokes on Canvas",
            composeRule.activity.viewModel.strokeSegments.value.isNotEmpty()
        )

        // Enable Super Complex Mode and check above-the-fold telemetry matrices
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("super_complex_mode_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("canvas_mode_telemetry_matrix").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("air_bt_mode_telemetry_matrix").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_bt_horizon_matrix").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun calibrationModeAndPdfPngExportsWork() {
        // 1. Enable Pro Calibration Mode in Settings
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calibration_mode_switch").performScrollTo().assertIsOff().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calibration_mode_switch").assertIsOn()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // TopBar and Canvas badges & telemetry matrix appear
        composeRule.onNodeWithTag("topbar_calibration_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_calibration_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_mode_telemetry_matrix").assertIsDisplayed()

        // Perform a stroke on Canvas so live buffer is populated
        composeRule.onNodeWithTag("precision_canvas_surface").performTouchInput {
            swipe(
                start = Offset(centerX - 50f, centerY - 20f),
                end = Offset(centerX + 50f, centerY + 30f),
                durationMillis = 100
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Canvas swipe must populate waveformBuffer",
            composeRule.activity.viewModel.waveformBuffer.value.isNotEmpty()
        )

        // Jump to Sensors via CAL PRO badge and check CalibrationAuditCard
        composeRule.onNodeWithTag("topbar_calibration_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calibration_audit_card").performScrollTo().assertIsDisplayed()

        // 2. Open Data Logs, save live buffer, and verify PDF/PNG controls & binary formats
        composeRule.onNodeWithTag("nav_tab_data_logs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("logs_lazy_list").performScrollToNode(androidx.compose.ui.test.hasText("No Saved Diagnostic Sessions Yet"))
        composeRule.onNodeWithTag("logs_save_snapshot_button").performClick()
        composeRule.waitForIdle()
        val deadline = System.currentTimeMillis() + 3000L
        while (composeRule.activity.viewModel.savedSessions.value.isEmpty() && System.currentTimeMillis() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(30)
            composeRule.waitForIdle()
        }
        if (composeRule.activity.viewModel.savedSessions.value.isEmpty()) {
            val vm = composeRule.activity.viewModel
            throw AssertionError(
                "savedSessions still empty! tab=${vm.currentTab.value}, " +
                    "waveformSize=${vm.waveformBuffer.value.size}, " +
                    "statusBanner=${vm.statusBanner.value}"
            )
        }

        val sessions = composeRule.activity.viewModel.savedSessions.value
        val firstSession = sessions.first()

        composeRule.onNodeWithTag("logs_lazy_list").performScrollToNode(hasTestTag("export_all_pdf_button"))
        composeRule.onNodeWithTag("export_all_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("export_all_png_button").assertIsDisplayed()

        composeRule.onNodeWithTag("logs_lazy_list").performScrollToNode(hasTestTag("open_pdf_${firstSession.id}"))
        composeRule.onNodeWithTag("open_pdf_${firstSession.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("open_png_${firstSession.id}").assertIsDisplayed()

        // Verify PDF & PNG payloads and ACTION_VIEW intents for phone viewers
        val vm = composeRule.activity.viewModel
        val pdfPayload = vm.prepareSessionPdfExport(firstSession)
        org.junit.Assert.assertEquals("application/pdf", pdfPayload.mimeType)
        org.junit.Assert.assertTrue(pdfPayload.fileName.endsWith(".pdf"))
        org.junit.Assert.assertEquals("%PDF-", pdfPayload.bytes.decodeToString(0, 5))

        val pngPayload = vm.prepareSessionPngExport(firstSession)
        org.junit.Assert.assertEquals("image/png", pngPayload.mimeType)
        org.junit.Assert.assertTrue(pngPayload.fileName.endsWith(".png"))
        org.junit.Assert.assertEquals(0x89.toByte(), pngPayload.bytes[0])
        org.junit.Assert.assertEquals(0x50.toByte(), pngPayload.bytes[1])
        org.junit.Assert.assertEquals(0x4E.toByte(), pngPayload.bytes[2])
        org.junit.Assert.assertEquals(0x47.toByte(), pngPayload.bytes[3])

        val batchPdf = vm.prepareBatchPdfExport(sessions)
        org.junit.Assert.assertEquals("%PDF-", batchPdf.bytes.decodeToString(0, 5))
        val batchPng = vm.prepareBatchPngExport(sessions)
        org.junit.Assert.assertEquals(0x89.toByte(), batchPng.bytes[0])

        val openPdfIntent = com.example.hardware.ReportExporter.createOpenIntent(
            composeRule.activity,
            pdfPayload.fileName,
            pdfPayload.mimeType,
            pdfPayload.bytes
        ).getOrThrow()
        org.junit.Assert.assertEquals(android.content.Intent.ACTION_VIEW, openPdfIntent.action)
        org.junit.Assert.assertEquals("application/pdf", openPdfIntent.type)

        val openPngIntent = com.example.hardware.ReportExporter.createOpenIntent(
            composeRule.activity,
            pngPayload.fileName,
            pngPayload.mimeType,
            pngPayload.bytes
        ).getOrThrow()
        org.junit.Assert.assertEquals(android.content.Intent.ACTION_VIEW, openPngIntent.action)
        org.junit.Assert.assertEquals("image/png", openPngIntent.type)
    }

    @Test
    fun workspaceModesStatusCalibratingAndAuditWorkWithoutSettings() {
        // Direct mode pills are visible at top of main screen without opening Settings (Status + 5 Tests)
        composeRule.onNodeWithTag("workspace_mode_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("mode_pill_bench").assertIsDisplayed()
        composeRule.onNodeWithTag("mode_pill_status").assertIsDisplayed()
        composeRule.onNodeWithTag("mode_pill_calibrating").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mode_pill_quick_audit").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mode_pill_palm_test").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mode_pill_nib_tilt_test").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mode_pill_burst_test").performScrollTo().assertIsDisplayed()

        // Status Mode with live radar, pulse check, and 30-test launchpad
        composeRule.onNodeWithTag("mode_pill_status").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithText("S Pen & System Status").assertIsDisplayed()
        composeRule.onNodeWithText("36-Test Diagnostic Suite").assertIsDisplayed()
        composeRule.onNodeWithTag("status_pulse_check_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_probe_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 30f, centerY),
                end = Offset(centerX + 30f, centerY),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_wacom_subsystem_strip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("status_realtime_telemetry_card").performScrollTo().assertIsDisplayed()

        // Test 1: Calibrating Mode via Status action button
        composeRule.onNodeWithTag("status_go_calibrate_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calibrating_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithText("S Pen Calibration Mode").assertIsDisplayed()

        composeRule.onNodeWithTag("calibrate_target_pad").performScrollTo().performTouchInput {
            down(center)
            up()
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "CENTER calibration target must lock when tapped",
            composeRule.activity.viewModel.activeCalibrationWizard.value.targets.first().locked
        )

        // Test 2: 10s Audit Mode
        composeRule.onNodeWithTag("mode_pill_quick_audit").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_audit_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("audit_start_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_touch_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 40f, centerY - 10f),
                end = Offset(centerX + 40f, centerY + 20f),
                durationMillis = 100
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_stop_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val audit = composeRule.activity.viewModel.timedAuditState.value
        org.junit.Assert.assertTrue("Audit must record samples", audit.sampleCount > 0)
        org.junit.Assert.assertTrue("Audit must finish and score", audit.finished && audit.overallScore > 0)

        // Test 3: Palm Rejection Test Mode
        composeRule.onNodeWithTag("mode_pill_palm_test").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("palm_test_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("palm_test_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 30f, centerY),
                end = Offset(centerX + 30f, centerY),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Palm Test must record contact events",
            composeRule.activity.viewModel.palmTestState.value.fingerOrPalmEvents > 0
        )

        // Test 4: Nib Wear & 360° Tilt Compass Test Mode
        composeRule.onNodeWithTag("mode_pill_nib_tilt_test").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nib_tilt_test_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nib_tilt_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 25f, centerY - 15f),
                end = Offset(centerX + 25f, centerY + 15f),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Nib & Tilt Test must score samples",
            composeRule.activity.viewModel.nibTiltTestState.value.sampleCount > 0
        )

        // Test 5: Burst Speed & Flick Race Test Mode
        composeRule.onNodeWithTag("mode_pill_burst_test").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("burst_speed_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("burst_start_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        // Strike first target at center (0.50, 0.50)
        composeRule.onNodeWithTag("burst_test_pad").performScrollTo().performTouchInput {
            down(center)
            up()
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Burst Speed Test must record hit target reaction time",
            composeRule.activity.viewModel.burstSpeedTestState.value.targetIndex >= 1
        )

        // Bottom-Bar Mode: 30 Tests Arena
        composeRule.onNodeWithTag("nav_tab_tests_arena").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tests_arena_screen").assertIsDisplayed()
        composeRule.onNodeWithText("36-Test Diagnostic Suite").assertIsDisplayed()
        composeRule.onNodeWithTag("tests_arena_screen")
            .performScrollToNode(hasTestTag("suite_card_edge_bezel_test"))
        composeRule.onNodeWithTag("suite_card_edge_bezel_test").performClick()
        composeRule.waitForIdle()

        // Test 7: Edge Sweep Interactive Pad
        composeRule.onNodeWithTag("suite_test_screen_edge_bezel_test").assertIsDisplayed()
        composeRule.onNodeWithTag("suite_test_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(10f, 10f),
                end = Offset(width - 10f, 10f),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
        val edgeProg = composeRule.activity.viewModel.suiteTestsProgress.value[LabWorkspaceMode.EDGE_BEZEL_TEST]
        org.junit.Assert.assertTrue("Edge Bezel test must record samples", (edgeProg?.sampleCount ?: 0) > 0)

        // Test 15: VSync & Burst Batching top mode pill
        composeRule.onNodeWithTag("mode_pill_batch_sync_test").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suite_test_screen_batch_sync_test").assertIsDisplayed()
        composeRule.onNodeWithTag("suite_test_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(centerX - 30f, centerY - 20f),
                end = Offset(centerX + 30f, centerY + 20f),
                durationMillis = 90
            )
        }
        composeRule.waitForIdle()
        val batchProg = composeRule.activity.viewModel.suiteTestsProgress.value[LabWorkspaceMode.BATCH_SYNC_TEST]
        org.junit.Assert.assertTrue("Batch Sync test must record samples", (batchProg?.sampleCount ?: 0) > 0)

        // Return to Bench Labs cleanly (resumes active Tests Arena tab, then switch to Canvas tab)
        composeRule.onNodeWithTag("mode_pill_bench").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tests_arena_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_canvas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Precision S Pen Digitizer Canvas").assertIsDisplayed()
    }

    @Test
    fun pressure4096InteractiveCanvasPlotsLiveCurve() {
        composeRule.onNodeWithTag("canvas_submode_pressure_4096").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pressure_4096_live_curve_card").assertIsDisplayed()

        val vm = composeRule.activity.viewModel
        val now = android.os.SystemClock.uptimeMillis()
        val props = arrayOf(
            android.view.MotionEvent.PointerProperties().apply {
                id = 0
                toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
            }
        )
        val pressures = floatArrayOf(0.15f, 0.45f, 0.85f)
        val actions = intArrayOf(
            android.view.MotionEvent.ACTION_DOWN,
            android.view.MotionEvent.ACTION_MOVE,
            android.view.MotionEvent.ACTION_MOVE
        )
        composeRule.runOnUiThread {
            for (i in pressures.indices) {
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 80f + i * 60f
                        y = 120f + i * 25f
                        pressure = pressures[i]
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    now,
                    now + i * 10L,
                    actions[i],
                    1,
                    props,
                    coords,
                    0,
                    0,
                    1f,
                    1f,
                    0,
                    0,
                    android.view.InputDevice.SOURCE_STYLUS,
                    0
                )
                vm.onMotionEvent(ev, recordStrokeOnCanvas = true)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "0-4096 live curve must plot stroke points",
            vm.pressureCurvePoints.value.size >= 3
        )
        org.junit.Assert.assertTrue(
            "0-4096 curve must capture levels > 2000",
            vm.pressureCurvePoints.value.any { it.level4096 > 2000 }
        )

        composeRule.onNodeWithTag("nav_tab_oscilloscope").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pressure_4096_oscilloscope_pad").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pressure_4096_oscilloscope_pad").performTouchInput {
            swipe(
                start = Offset(centerX - 40f, centerY),
                end = Offset(centerX + 40f, centerY + 10f),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
    }

    @Test
    fun touchToVisualLatencyScreenMeasuresStylusStrokesMs() {
        composeRule.onNodeWithTag("mode_pill_touch_to_visual_latency").performScrollTo().assertExists()
        composeRule.onNodeWithTag("nav_tab_hover_latency").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hover_open_t2v_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("touch_to_visual_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("t2v_pipeline_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("t2v_smoothness_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("t2v_stroke_pad").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("t2v_latency_chart").performScrollTo().assertIsDisplayed()

        val vm = composeRule.activity.viewModel
        val base = android.os.SystemClock.uptimeMillis()
        val props = arrayOf(
            android.view.MotionEvent.PointerProperties().apply {
                id = 0
                toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
            }
        )
        composeRule.runOnUiThread {
            for (step in 0..2) {
                val action = if (step == 0) android.view.MotionEvent.ACTION_DOWN else android.view.MotionEvent.ACTION_MOVE
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 40f + step * 50f
                        y = 80f + step * 20f
                        pressure = 0.6f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    base,
                    base + step * 8L,
                    action,
                    1,
                    props,
                    coords,
                    0,
                    0,
                    1f,
                    1f,
                    0,
                    0,
                    android.view.InputDevice.SOURCE_STYLUS,
                    0
                )
                vm.recordTouchToVisualMotionEvent(ev)
                ev.recycle()
            }
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper(32, java.util.concurrent.TimeUnit.MILLISECONDS)
        composeRule.waitForIdle()

        val state = vm.touchToVisualState.value
        org.junit.Assert.assertTrue("Touch-to-Visual must record samples", state.sampleCount >= 3)
        org.junit.Assert.assertTrue("Touch-to-Visual must track stylus samples", state.stylusSampleCount >= 3)
        org.junit.Assert.assertTrue("Touch-to-Visual total latency must be >= 0 ms", state.lastTotalMs >= 0.0)

        composeRule.onNodeWithTag("t2v_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, vm.touchToVisualState.value.sampleCount)
    }

    @Test
    fun hoverHeightAndTiltAngleScreenMeasuresStylusHover() {
        composeRule.onNodeWithTag("mode_pill_hover_tilt_lab").performScrollTo().assertExists()
        composeRule.onNodeWithTag("nav_tab_hover_latency").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hover_open_tilt_lab_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hover_height_tilt_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hover_tilt_metrics_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hover_tilt_pad").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hover_tilt_chart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hover_tilt_rose_card").performScrollTo().assertIsDisplayed()

        val vm = composeRule.activity.viewModel
        val base = android.os.SystemClock.uptimeMillis()
        val props = arrayOf(
            android.view.MotionEvent.PointerProperties().apply {
                id = 0
                toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
            }
        )
        val distances = floatArrayOf(0.25f, 0.85f)
        composeRule.runOnUiThread {
            for (i in distances.indices) {
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 110f + i * 30f
                        y = 95f + i * 15f
                        setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, distances[i])
                        setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.55f)
                        setAxisValue(android.view.MotionEvent.AXIS_ORIENTATION, 0.8f)
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    base,
                    base + i * 10L,
                    android.view.MotionEvent.ACTION_HOVER_MOVE,
                    1,
                    props,
                    coords,
                    0,
                    0,
                    1f,
                    1f,
                    0,
                    0,
                    android.view.InputDevice.SOURCE_STYLUS,
                    0
                )
                vm.recordHoverTiltMotionEvent(ev)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()

        val hoverState = vm.hoverTiltLabState.value
        org.junit.Assert.assertTrue("Must record hover events", hoverState.hoverEventCount >= 2)
        org.junit.Assert.assertTrue("Max hover Z must reach >= 0.8f", hoverState.maxHoverDist >= 0.8f)
        org.junit.Assert.assertTrue("Peak tilt must exceed 20 deg", hoverState.peakTiltDeg > 20f)
        org.junit.Assert.assertTrue("Multiple Z bands must be covered", hoverState.hoverBandHits.size >= 2)

        composeRule.onNodeWithTag("hover_tilt_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, vm.hoverTiltLabState.value.hoverEventCount)
    }

    @Test
    fun airActionsAndBluetoothValidatorTestsClicksAndGestures() {
        composeRule.onNodeWithTag("mode_pill_air_actions_validator").performScrollTo().assertExists()
        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("air_bt_open_validator_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("air_actions_validation_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("air_validator_status_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_validator_pad").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_validator_checklist").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_validator_bt_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_validator_log_card").performScrollTo().assertIsDisplayed()

        val vm = composeRule.activity.viewModel
        composeRule.runOnUiThread {
            // Single click via BLE remote camera key
            vm.onHardwareKeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_CAMERA)
            )
            vm.onHardwareKeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_CAMERA)
            )
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper(120, java.util.concurrent.TimeUnit.MILLISECONDS)
        composeRule.runOnUiThread {
            // Double click within 40..650ms window + Long press (>400ms hold)
            vm.onHardwareKeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_CAMERA)
            )
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper(450, java.util.concurrent.TimeUnit.MILLISECONDS)
        composeRule.runOnUiThread {
            vm.onHardwareKeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_CAMERA)
            )
            // Directional Air Action key
            vm.onHardwareKeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
            )
            // Hover + Primary Barrel button combo
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val coords = arrayOf(
                android.view.MotionEvent.PointerCoords().apply {
                    x = 120f
                    y = 140f
                    setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, 0.5f)
                }
            )
            val ev = android.view.MotionEvent.obtain(
                now,
                now,
                android.view.MotionEvent.ACTION_HOVER_MOVE,
                1,
                props,
                coords,
                0,
                android.view.MotionEvent.BUTTON_STYLUS_PRIMARY,
                1f,
                1f,
                0,
                0,
                android.view.InputDevice.SOURCE_STYLUS,
                0
            )
            vm.recordAirValidatorMotionEvent(ev)
            ev.recycle()
        }
        composeRule.waitForIdle()

        val airState = vm.airActionsValidatorState.value
        org.junit.Assert.assertTrue("Single click must validate", airState.singleClickValidated)
        org.junit.Assert.assertTrue("Double click must validate", airState.doubleClickValidated)
        org.junit.Assert.assertTrue("Long press must validate", airState.longPressValidated)
        org.junit.Assert.assertTrue("Hover + barrel combo must validate", airState.hoverComboValidated)
        org.junit.Assert.assertTrue("Directional air gesture must validate", airState.airGestureValidated)
        org.junit.Assert.assertTrue("Score must be >= 66%", airState.validationScorePct >= 66)

        composeRule.onNodeWithTag("air_validator_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, vm.airActionsValidatorState.value.validationScorePct)
    }

    @Test
    fun nextLevelDiagnosticModeSuperComplexOnlyAndGlobalManualWork() {
        val exactBottomText =
            "If you want another method, You can go to *#0*#, If you have no sim or Dial app. type (+30012012732+ in calculator and type *#0*#. Then go to S-PEN and choose the methods also if you want to exit, press the power button or bixby button or vol button and if you hear a loud TRRIK! Its normal just the camera ois getting in place or the amplifier"

        // 1. Top manual & bottom *#0*# notice show on Canvas, Status, Wacom & Subsys modes
        composeRule.onNodeWithTag("global_top_manual_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("global_bottom_method_notice").assertIsDisplayed()
        composeRule.onNodeWithText(exactBottomText).assertExists()

        // Expand top manual on Canvas
        composeRule.onNodeWithTag("global_top_manual_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_top_manual_card").assertIsDisplayed()
        composeRule.onNodeWithTag("global_top_manual_toggle").performClick()
        composeRule.waitForIdle()

        // 2. Next-Level Diagnostic Mode MUST NOT appear when Super Complex Mode is OFF
        composeRule.onNodeWithTag("mode_pill_next_level_diagnostic").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_next_level_mode_tab").assertDoesNotExist()

        val vm = composeRule.activity.viewModel
        composeRule.runOnUiThread {
            vm.selectWorkspaceMode(LabWorkspaceMode.NEXT_LEVEL_DIAGNOSTIC)
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(
            "Next-Level mode must stay blocked while Super Complex Mode is OFF",
            LabWorkspaceMode.BENCH,
            vm.workspaceMode.value
        )

        // Check Status Mode also shows global manual & bottom method notice
        composeRule.onNodeWithTag("mode_pill_status").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_top_manual_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("global_bottom_method_notice").assertIsDisplayed()

        // Return to Bench -> Wacom & Subsys still show manual & bottom notice and NO Next-Level button yet
        composeRule.onNodeWithTag("mode_pill_bench").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_wacom_eng").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_top_manual_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("global_bottom_method_notice").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_open_next_level_button").assertDoesNotExist()

        // 3. Enable Super Complex Mode via Settings -> Next-Level mode appears in top pills, bottom bar, Wacom & Subsys!
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("super_complex_mode_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mode_pill_next_level_diagnostic").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_next_level_mode_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_open_next_level_button").assertIsDisplayed()

        // Verify Subsys tab also shows launcher button
        composeRule.onNodeWithTag("nav_tab_subsystem_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_top_manual_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("global_bottom_method_notice").assertIsDisplayed()
        composeRule.onNodeWithTag("subsys_open_next_level_button").performScrollTo().assertIsDisplayed()

        // 4. Open Next-Level Diagnostic Lab from bottom dock button
        composeRule.onNodeWithTag("bottom_next_level_mode_tab").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("next_level_diagnostic_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_hero_console").assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_jump_khz").assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_manual_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_arena_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_pad").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_measurements_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_khz_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_bt_signal_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_breakdown_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_waveform_chart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_force_hysteresis_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_tilt_polar_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_deadzone_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_asic_hex_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_histogram_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_rf_waterfall_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_smoothness_fusion_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_protector_magnet_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_register_bank_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_bottom_method_card").performScrollTo().assertIsDisplayed()

        // Verify Hex Freeze toggle and 24-cell dead-zone grid tap
        composeRule.onNodeWithTag("next_level_hex_freeze_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FROZEN").assertIsDisplayed()
        composeRule.onNodeWithTag("next_level_hex_freeze_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("next_level_grid_cell_0").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 5. Simulate hovering + button IRQ + contacting + 4096 sweep + tilt + writing across pad bounds
        val base = android.os.SystemClock.uptimeMillis()
        val props = arrayOf(
            android.view.MotionEvent.PointerProperties().apply {
                id = 0
                toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
            }
        )
        composeRule.runOnUiThread {
            // Hover Z + Barrel Button IRQ combo events
            for (h in 0..1) {
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 40f + h * 150f
                        y = 40f + h * 80f
                        setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, 0.45f + h * 0.25f)
                        setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.45f)
                        orientation = if (h == 0) 0.4f else 2.2f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    base,
                    base + h * 8L,
                    android.view.MotionEvent.ACTION_HOVER_MOVE,
                    1,
                    props,
                    coords,
                    0,
                    if (h == 1) android.view.MotionEvent.BUTTON_STYLUS_PRIMARY else 0,
                    1f,
                    1f,
                    0,
                    0,
                    android.view.InputDevice.SOURCE_STYLUS,
                    0
                )
                vm.recordNextLevelMotionEvent(ev, padWidth = 300f, padHeight = 220f)
                ev.recycle()
            }
            // Contacting + 4-tier Force Staircase (Feather -> Light -> Medium -> Heavy) + Writing strokes
            val pressures = floatArrayOf(0.05f, 0.25f, 0.50f, 0.85f, 0.40f)
            val xs = floatArrayOf(30f, 110f, 190f, 270f, 285f)
            val ys = floatArrayOf(30f, 75f, 130f, 185f, 200f)
            for (step in pressures.indices) {
                val action = if (step == 0) android.view.MotionEvent.ACTION_DOWN else android.view.MotionEvent.ACTION_MOVE
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = xs[step]
                        y = ys[step]
                        pressure = pressures[step]
                        touchMajor = 10f
                        touchMinor = 6f
                        setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.48f)
                        orientation = step * 1.1f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    base + 20L,
                    base + 20L + step * 8L,
                    action,
                    1,
                    props,
                    coords,
                    0,
                    0,
                    1f,
                    1f,
                    0,
                    0,
                    android.view.InputDevice.SOURCE_STYLUS,
                    0
                )
                vm.recordNextLevelMotionEvent(ev, padWidth = 300f, padHeight = 220f)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()

        val nlState = vm.nextLevelState.value
        org.junit.Assert.assertTrue("Hovering test must pass", nlState.hoveringPassed)
        org.junit.Assert.assertTrue("Contacting test must pass", nlState.contactingPassed)
        org.junit.Assert.assertTrue("Writing test must pass", nlState.writingPassed)
        org.junit.Assert.assertTrue("4096 Force staircase test must pass", nlState.forceStaircasePassed)
        org.junit.Assert.assertTrue("360° Polar tilt test must pass", nlState.tiltAzimuthPassed)
        org.junit.Assert.assertTrue("Dead-zone 24-cell grid test must pass", nlState.deadZoneGridPassed)
        org.junit.Assert.assertTrue("Barrel button IRQ test must pass", nlState.buttonComboPassed)
        org.junit.Assert.assertTrue("Palm isolation test must pass", nlState.palmRejectionPassed)
        org.junit.Assert.assertTrue("Peak pressure must exceed 1000", nlState.peakContactPressure4096 > 1000)
        org.junit.Assert.assertTrue("Hysteresis samples must be recorded", nlState.hysteresisSamples.isNotEmpty())
        org.junit.Assert.assertTrue("Raw hex frames must be populated", nlState.rawHexFrames.isNotEmpty())
        org.junit.Assert.assertTrue("Trajectory smoothness test 9 must pass", nlState.trajectorySmoothnessPassed)
        org.junit.Assert.assertTrue("Magnet flux test 10 must pass", nlState.magnetInterferencePassed)
        org.junit.Assert.assertTrue("Screen protector test 11 must pass", nlState.screenProtectorPassed)
        org.junit.Assert.assertTrue("Edge/parallax test 12 must pass", nlState.edgeCornerParallaxPassed)
        org.junit.Assert.assertTrue("RF waterfall history must populate", nlState.rfWaterfallHistory.isNotEmpty())

        // 6. Disabling Super Complex Mode hides Next-Level mode & exits back to Bench cleanly
        composeRule.runOnUiThread {
            vm.setSuperComplexMode(false)
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(LabWorkspaceMode.BENCH, vm.workspaceMode.value)
        composeRule.onNodeWithTag("mode_pill_next_level_diagnostic").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_next_level_mode_tab").assertDoesNotExist()
    }

    @Test
    fun canvasHeatmapModesTrackForceUniformityAndOtherHeatmaps() {
        val vm = composeRule.activity.viewModel

        // Heatmap HUD is hidden while OFF
        composeRule.onNodeWithTag("canvas_heatmap_mode_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_heatmap_hud_overlay").assertDoesNotExist()

        // 1. Switch to Visual Pressure Distribution & Uniformity Heatmap Overlay
        composeRule.onNodeWithTag("canvas_heatmap_pressure_distribution").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_heatmap_hud_overlay").assertIsDisplayed()

        // Feed uniform 0.50f (~2048/4096) stylus events across multiple spatial cells on canvas
        val base = android.os.SystemClock.uptimeMillis()
        val props = arrayOf(
            android.view.MotionEvent.PointerProperties().apply {
                id = 0
                toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
            }
        )
        composeRule.runOnUiThread {
            for (step in 0..5) {
                val action = if (step == 0) android.view.MotionEvent.ACTION_DOWN else android.view.MotionEvent.ACTION_MOVE
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 25f + step * 35f
                        y = 30f + step * 25f
                        pressure = 0.50f
                        setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.35f)
                        orientation = 1.2f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    base,
                    base + step * 8L,
                    action,
                    1,
                    props,
                    coords,
                    0,
                    0,
                    1f,
                    1f,
                    0,
                    0,
                    android.view.InputDevice.SOURCE_STYLUS,
                    0
                )
                vm.onMotionEvent(ev, recordStrokeOnCanvas = true)
                vm.recordCanvasHeatmapEvent(ev, canvasWidth = 260f, canvasHeight = 200f)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()

        val heat = vm.canvasHeatmapState.value
        org.junit.Assert.assertTrue("Multiple spatial cells must activate", heat.activeCellsCount >= 3)
        org.junit.Assert.assertTrue("Uniform force application should score >= 80% uniformity", heat.uniformityIndexPct >= 80f)
        org.junit.Assert.assertTrue("Shannon entropy must be positive", heat.shannonEntropyBits > 0f)

        // 2. Cycle through Velocity Field, Tilt Field, Lag/Dwell, and EMR Flux heatmaps
        composeRule.onNodeWithTag("canvas_heatmap_velocity_field").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(com.example.data.model.CanvasHeatmapMode.VELOCITY_FIELD, vm.canvasHeatmapState.value.activeMode)

        composeRule.onNodeWithTag("canvas_heatmap_tilt_gradient").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(com.example.data.model.CanvasHeatmapMode.TILT_GRADIENT, vm.canvasHeatmapState.value.activeMode)

        composeRule.onNodeWithTag("canvas_heatmap_latency_dwell").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(com.example.data.model.CanvasHeatmapMode.LATENCY_DWELL, vm.canvasHeatmapState.value.activeMode)

        composeRule.onNodeWithTag("canvas_heatmap_emr_coil_flux").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(com.example.data.model.CanvasHeatmapMode.EMR_COIL_FLUX, vm.canvasHeatmapState.value.activeMode)

        // 3. Clear canvas resets heatmap cells
        composeRule.onNodeWithTag("clear_canvas_button").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, vm.canvasHeatmapState.value.activeCellsCount)

        composeRule.onNodeWithTag("canvas_heatmap_off").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("canvas_heatmap_hud_overlay").assertDoesNotExist()
    }

    @Test
    fun micro100SuperLittleTestsSuiteWorksEndToEnd() {
        val vm = composeRule.activity.viewModel

        // Launch 100 Super-Little Tests via 15 Tests Hub card
        composeRule.onNodeWithTag("nav_tab_tests_arena").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suite_open_micro_100_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("micro_100_suite_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("micro_100_matrix_grid").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("micro_100_inspector_card").performScrollTo().assertIsDisplayed()

        org.junit.Assert.assertEquals(100, vm.micro100State.value.tests.size)

        // Tap tile #45 inside 10x10 matrix and verify inspector selection updates
        composeRule.onNodeWithTag("micro_test_tile_45").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(45, vm.micro100State.value.selectedTestId)

        // Filter domain to D01 Force (scroll outer vertical column up to domain row first, then horizontal scroll inside row)
        composeRule.onNodeWithTag("micro_100_domain_row").performScrollTo()
        composeRule.onNodeWithTag("micro_domain_force").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(com.example.data.model.MicroTestDomain.FORCE, vm.micro100State.value.activeDomain)

        // Simulate rich hover + tilt + 4-tier force + barrel button IRQ sweep on probe pad
        val base = android.os.SystemClock.uptimeMillis()
        val props = arrayOf(
            android.view.MotionEvent.PointerProperties().apply {
                id = 0
                toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
            }
        )
        composeRule.runOnUiThread {
            for (h in 0..1) {
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 15f + h * 150f
                        y = 15f + h * 60f
                        setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, if (h == 0) 0.15f else 0.72f)
                        setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.55f)
                        orientation = 1.0f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    base,
                    base + h * 8L,
                    android.view.MotionEvent.ACTION_HOVER_MOVE,
                    1,
                    props,
                    coords,
                    0,
                    android.view.MotionEvent.BUTTON_STYLUS_PRIMARY,
                    1f,
                    1f,
                    0,
                    0,
                    android.view.InputDevice.SOURCE_STYLUS,
                    0
                )
                vm.recordMicro100MotionEvent(ev, probeWidth = 300f, probeHeight = 144f)
                ev.recycle()
            }

            val pressures = floatArrayOf(0.05f, 0.30f, 0.65f, 0.90f, 0.10f)
            for (i in pressures.indices) {
                val action = if (i == 0) android.view.MotionEvent.ACTION_DOWN else android.view.MotionEvent.ACTION_MOVE
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 20f + i * 62f
                        y = 15f + i * 28f
                        pressure = pressures[i]
                        touchMajor = 10f
                        touchMinor = 6f
                        setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.6f)
                        orientation = i * 1.1f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    base + 20L,
                    base + 20L + i * 8L,
                    action,
                    1,
                    props,
                    coords,
                    0,
                    0,
                    1f,
                    1f,
                    0,
                    0,
                    android.view.InputDevice.SOURCE_STYLUS,
                    0
                )
                vm.recordMicro100MotionEvent(ev, probeWidth = 300f, probeHeight = 144f)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()

        val mState = vm.micro100State.value
        org.junit.Assert.assertTrue("Multiple micro-tests must pass after stylus sweep", mState.passedCount >= 18)
        org.junit.Assert.assertTrue("Probe cells must activate", mState.hitProbeCells.size >= 4)

        // Reset 100 clears pass count back to 0
        composeRule.onNodeWithTag("micro_100_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, vm.micro100State.value.passedCount)

        // Verify Sub-Views (Domain Health & Register Bank) and Auto-Probe button
        composeRule.onNodeWithTag("micro_100_subview_row").performScrollTo()
        composeRule.onNodeWithTag("micro_100_subview_domain_gauges").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("micro_100_domain_health_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("micro_100_subview_row").performScrollTo()
        composeRule.onNodeWithTag("micro_100_subview_register_diff").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("micro_100_register_bank_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("micro_100_subview_row").performScrollTo()
        composeRule.onNodeWithTag("micro_100_auto_probe_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(1, vm.micro100State.value.autoProbeRuns)
    }

    @Test
    fun full30TestsScreenProtectorMagnetEdgeGridAndPredictionWork() {
        val vm = composeRule.activity.viewModel

        composeRule.onNodeWithTag("nav_tab_tests_arena").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tests_arena_screen").assertIsDisplayed()
        composeRule.onNodeWithText("36-Test Diagnostic Suite").assertIsDisplayed()
        composeRule.onNodeWithTag("tests_arena_screen")
            .performScrollToNode(hasTestTag("suite_open_ipad_pro_button"))
        composeRule.onNodeWithTag("suite_open_ipad_pro_button").assertIsDisplayed()

        // Test #16: Screen Protector Attenuation
        composeRule.onNodeWithTag("tests_arena_screen")
            .performScrollToNode(hasTestTag("suite_card_screen_protector_test"))
        composeRule.onNodeWithTag("suite_card_screen_protector_test").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suite_test_screen_screen_protector_test").assertIsDisplayed()
        composeRule.onNodeWithTag("suite_test_pad").performScrollTo().performTouchInput {
            swipe(start = Offset(40f, 40f), end = Offset(200f, 120f), durationMillis = 70)
        }
        composeRule.waitForIdle()
        val guardProg = vm.suiteTestsProgress.value[LabWorkspaceMode.SCREEN_PROTECTOR_TEST]
        org.junit.Assert.assertTrue("Screen protector test must record samples", (guardProg?.sampleCount ?: 0) > 0)

        // Test #17: Magnet Interference Flux
        composeRule.onNodeWithTag("mode_pill_magnet_interference_test").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suite_test_screen_magnet_interference_test").assertIsDisplayed()

        // Test #18: Samsung Note 16-Zone Edge & Corner Accuracy Grid
        composeRule.onNodeWithTag("mode_pill_note_edge_corner_grid_test").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suite_test_screen_note_edge_corner_grid_test").assertIsDisplayed()
        composeRule.onNodeWithTag("suite_test_pad").performScrollTo().performTouchInput {
            swipe(start = Offset(10f, 10f), end = Offset(width - 10f, height - 10f), durationMillis = 80)
        }
        composeRule.waitForIdle()
        val noteEdgeProg = vm.suiteTestsProgress.value[LabWorkspaceMode.NOTE_EDGE_CORNER_GRID_TEST]
        org.junit.Assert.assertTrue("Note edge grid must activate zones", (noteEdgeProg?.hitZones?.size ?: 0) >= 2)

        // Test #30: Prediction Accuracy Overlay
        composeRule.onNodeWithTag("mode_pill_prediction_accuracy_test").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suite_test_screen_prediction_accuracy_test").assertIsDisplayed()
    }

    @Test
    fun ipadPencilProModeAndDataLogsInAppReaderAndReportExportWork() {
        val vm = composeRule.activity.viewModel

        // 1. Open iPad Pencil Pro & M2/M4 Hover Mode
        composeRule.onNodeWithTag("mode_pill_ipad_pencil_pro_lab").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ipad_pencil_pro_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("ipad_hover_preview_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ipad_squeeze_barrel_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ipad_haptic_trigger_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ipad_prediction_pad").performScrollTo().assertIsDisplayed()

        // Trigger Barrel Roll, Squeeze, Double-Tap & Haptic Pulse
        composeRule.onNodeWithTag("ipad_sim_barrel_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("ipad_sim_squeeze_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("ipad_sim_double_tap_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("ipad_haptic_detent_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val ipadSt = vm.iPadPencilProState.value
        org.junit.Assert.assertTrue("Barrel roll angle must advance", ipadSt.barrelRollDeg > 0f)
        org.junit.Assert.assertEquals(1, ipadSt.squeezeCount)
        org.junit.Assert.assertEquals(1, ipadSt.doubleTapCount)
        org.junit.Assert.assertTrue("Haptic triggers must count >= 3", ipadSt.hapticPulseCount >= 3)

        // Reset & save report to database
        composeRule.onNodeWithTag("ipad_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, vm.iPadPencilProState.value.squeezeCount)

        composeRule.onNodeWithTag("ipad_sim_squeeze_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("ipad_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 2. Verify ReportExporter PDF round-trip read without "Failed to read file"
        val pdfBytes = "%PDF-1.4\n%test\n".toByteArray()
        val openRes = com.example.hardware.ReportExporter.createOpenIntent(
            composeRule.activity,
            "spen_test_read.pdf",
            "application/pdf",
            pdfBytes
        )
        org.junit.Assert.assertTrue(
            "createOpenIntent must succeed: ${openRes.exceptionOrNull()?.stackTraceToString()}",
            openRes.isSuccess
        )
        val uri = openRes.getOrThrow().data!!
        val readBack = com.example.hardware.ReportExporter.readBytesFromUri(composeRule.activity, uri)
        org.junit.Assert.assertTrue("readBytesFromUri must read exported file cleanly", readBack.isSuccess)
        org.junit.Assert.assertEquals(pdfBytes.size, readBack.getOrThrow().size)

        // 3. Open Data Logs and verify Read in-app report reader opens cleanly
        composeRule.onNodeWithTag("mode_pill_bench").performScrollTo().performClick()
        composeRule.onNodeWithTag("nav_tab_data_logs").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 3000L) { vm.savedSessions.value.isNotEmpty() }
        val firstSessionId = vm.savedSessions.value.first().id
        composeRule.onNodeWithTag("logs_lazy_list")
            .performScrollToNode(hasTestTag("read_report_$firstSessionId"))
        composeRule.onNodeWithTag("read_report_$firstSessionId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_app_report_reader_dialog").assertIsDisplayed()
    }

    @Test
    fun emrSynthLabSynthesizesNotesWaveformsAndSavesLog() {
        val vm = composeRule.activity.viewModel

        composeRule.onNodeWithTag("mode_pill_emr_synth_lab").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("emr_synth_lab_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("synth_sonic_pad").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("synth_oscilloscope_card").performScrollTo().assertIsDisplayed()

        // Switch waveform and scale
        composeRule.onNodeWithTag("synth_waveform_row").performScrollTo()
        composeRule.onNodeWithTag("synth_waveform_tilt_fm_bell").performScrollTo().performClick()
        composeRule.onNodeWithTag("synth_scale_row").performScrollTo()
        composeRule.onNodeWithTag("synth_scale_cyber_dorian").performScrollTo().performClick()
        composeRule.onNodeWithTag("synth_chord_hold_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()

        org.junit.Assert.assertEquals(
            com.example.data.model.SynthWaveform.TILT_FM_BELL,
            vm.emrSynthState.value.waveform
        )
        org.junit.Assert.assertEquals(
            com.example.data.model.SynthScale.CYBER_DORIAN,
            vm.emrSynthState.value.scale
        )
        org.junit.Assert.assertTrue(vm.emrSynthState.value.chordHoldActive)

        // Pulse demo note and dispatch real stylus hover + touch events
        composeRule.onNodeWithTag("synth_test_pluck_button").performScrollTo().performClick()
        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val hoverCoords = arrayOf(
                android.view.MotionEvent.PointerCoords().apply {
                    x = 240f
                    y = 90f
                    pressure = 0f
                    setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.55f)
                }
            )
            val hoverEv = android.view.MotionEvent.obtain(
                now, now + 5L, android.view.MotionEvent.ACTION_HOVER_MOVE,
                1, props, hoverCoords, 0, 0, 1f, 1f, 0, 0, android.view.InputDevice.SOURCE_STYLUS, 0
            )
            vm.recordEmrSynthMotionEvent(360f, 200f, hoverEv)
            hoverEv.recycle()
        }
        composeRule.waitForIdle()

        val st = vm.emrSynthState.value
        org.junit.Assert.assertTrue("Synth frames must advance", st.totalSynthFrames >= 2)
        org.junit.Assert.assertTrue("Hover must set isHoverVoice", st.isHoverVoice)
        org.junit.Assert.assertTrue("Frequency must be in musical range", st.currentFrequencyHz in 120f..1200f)

        composeRule.onNodeWithTag("synth_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 3000L) { vm.savedSessions.value.isNotEmpty() }

        composeRule.onNodeWithTag("synth_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, vm.emrSynthState.value.totalSynthFrames)
    }

    @Test
    fun basicModeClearsComplexModesSimplifiesTabsAndDropsTo5Tests() {
        val vm = composeRule.activity.viewModel

        // Start with complex modes enabled and inside a complex mode
        composeRule.runOnUiThread {
            vm.setSuperComplexMode(true)
            vm.setHaymanMode(true)
            vm.setCalibrationMode(true)
            vm.setSpectralOverdriveMode(true)
            vm.selectWorkspaceMode(LabWorkspaceMode.EMR_SYNTH_LAB)
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(vm.superComplexModeEnabled.value)
        org.junit.Assert.assertTrue(vm.spectralOverdriveEnabled.value)
        org.junit.Assert.assertEquals(LabWorkspaceMode.EMR_SYNTH_LAB, vm.workspaceMode.value)

        // Enable Basic Mode in Settings
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("basic_mode_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        // All complex flags cleared and returned to simple Bench Canvas
        org.junit.Assert.assertTrue(vm.basicModeEnabled.value)
        org.junit.Assert.assertFalse(vm.complexTestingEnabled.value)
        org.junit.Assert.assertFalse(vm.superComplexModeEnabled.value)
        org.junit.Assert.assertFalse(vm.haymanModeEnabled.value)
        org.junit.Assert.assertFalse(vm.calibrationModeEnabled.value)
        org.junit.Assert.assertFalse(vm.spectralOverdriveEnabled.value)
        org.junit.Assert.assertEquals(LabWorkspaceMode.BENCH, vm.workspaceMode.value)

        // Top badge visible; manual bar, bottom notice, spectral badge, and heatmap selector cleared
        composeRule.onNodeWithTag("topbar_basic_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("topbar_spectral_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("spectral_overdrive_hud_strip").assertDoesNotExist()
        composeRule.onNodeWithTag("global_top_manual_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("global_bottom_method_notice").assertDoesNotExist()
        composeRule.onNodeWithTag("canvas_heatmap_mode_bar").assertDoesNotExist()

        // Complex tabs & workspace pills cleared; simple modes kept
        composeRule.onNodeWithTag("nav_tab_pen_arcade").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_tab_wacom_eng").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_tab_subsystem_hub").assertDoesNotExist()
        composeRule.onNodeWithTag("mode_pill_emr_synth_lab").assertDoesNotExist()
        composeRule.onNodeWithTag("mode_pill_quantum_fft_lab").assertDoesNotExist()
        composeRule.onNodeWithTag("mode_pill_physics_vector_lab").assertDoesNotExist()
        composeRule.onNodeWithTag("mode_pill_parallax_optics_lab").assertDoesNotExist()
        composeRule.onNodeWithTag("mode_pill_micro_100_suite").assertDoesNotExist()
        composeRule.onNodeWithTag("mode_pill_ipad_pencil_pro_lab").assertDoesNotExist()
        composeRule.onNodeWithTag("mode_pill_screen_protector_test").assertDoesNotExist()

        composeRule.onNodeWithTag("mode_pill_status").assertExists()
        composeRule.onNodeWithTag("mode_pill_calibrating").performScrollTo().assertExists()
        composeRule.onNodeWithTag("mode_pill_burst_test").performScrollTo().assertExists()

        // Status screen shows 5-test suite and hides subsystem strip
        composeRule.onNodeWithTag("mode_pill_status").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("5-Test Essential Suite").assertIsDisplayed()
        composeRule.onNodeWithText("0 / 5 TESTED").assertIsDisplayed()
        composeRule.onNodeWithTag("status_wacom_subsystem_strip").assertDoesNotExist()

        // Tests tab shows only 5 core tests and hides 100 Micro / iPad Pro / FFT / 36 launchers
        composeRule.onNodeWithTag("nav_tab_tests_arena").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("5-Test Essential Suite").assertIsDisplayed()
        composeRule.onNodeWithText("0 / 5 DONE").assertIsDisplayed()
        composeRule.onNodeWithTag("suite_card_calibrating").assertIsDisplayed()
        composeRule.onNodeWithTag("tests_arena_screen")
            .performScrollToNode(hasTestTag("suite_card_burst_test"))
        composeRule.onNodeWithTag("suite_card_burst_test").assertIsDisplayed()
        composeRule.onNodeWithTag("suite_card_screen_protector_test").assertDoesNotExist()
        composeRule.onNodeWithTag("suite_card_fft_spectrum_test").assertDoesNotExist()
        composeRule.onNodeWithTag("suite_open_micro_100_button").assertDoesNotExist()
        composeRule.onNodeWithTag("suite_open_ipad_pro_button").assertDoesNotExist()
        composeRule.onNodeWithTag("suite_open_fft_lab_button").assertDoesNotExist()

        // Turning Basic Mode OFF restores full 36-test suite and engineering tabs
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("basic_mode_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        org.junit.Assert.assertFalse(vm.basicModeEnabled.value)
        composeRule.onNodeWithTag("tests_arena_screen")
            .performScrollToNode(androidx.compose.ui.test.hasText("36-Test Diagnostic Suite"))
        composeRule.onNodeWithText("36-Test Diagnostic Suite").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_wacom_eng").assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h740dp-xxhdpi")
    fun note8ComplexModeLayoutFitsWithoutClippingOrCanvasCollapse() {
        val vm = composeRule.activity.viewModel

        // Reproduce Note 8 + Complex Mode + live S Pen HOVER sample on 360dp Galaxy Note 8 viewport
        composeRule.runOnUiThread {
            vm.setNote8Mode(true)
            vm.setComplexTesting(true)
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val coords = arrayOf(
                android.view.MotionEvent.PointerCoords().apply {
                    x = 180f
                    y = 260f
                    pressure = 0f
                    setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, 0.35f)
                }
            )
            val hoverEv = android.view.MotionEvent.obtain(
                now, now, android.view.MotionEvent.ACTION_HOVER_MOVE,
                1, props, coords, 0, 0, 1f, 1f, 0, 0,
                android.view.InputDevice.SOURCE_STYLUS, 0
            )
            vm.onMotionEvent(hoverEv, recordStrokeOnCanvas = false)
            hoverEv.recycle()
        }
        composeRule.waitForIdle()

        val rootBounds = composeRule.onRoot()
            .fetchSemanticsNode()
            .boundsInRoot

        // TopBar badges must fit cleanly on Note 8 360dp
        composeRule.onNodeWithTag("topbar_complex_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Note 8").assertIsDisplayed()

        // Canvas HUD must NOT bloat vertically or crush the digitizer canvas
        composeRule.onNodeWithTag("canvas_complex_badge").assertIsDisplayed()
        val matrixBounds = composeRule.onNodeWithTag("canvas_mode_telemetry_matrix")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val canvasBounds = composeRule.onNodeWithTag("precision_canvas_surface")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        org.junit.Assert.assertTrue(
            "Precision digitizer canvas must stay large on Note 8 Complex Mode (height=${canvasBounds.height})",
            canvasBounds.height >= 200f
        )
        org.junit.Assert.assertTrue(
            "Digitizer canvas must sit below HUD telemetry matrix",
            canvasBounds.top >= matrixBounds.bottom - 1f
        )

        // Side rail, bottom action buttons, and engineer telemetry strip must all be visible inside bounds
        composeRule.onNodeWithTag("canvas_side_instrument_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_engineer_telemetry_strip").assertIsDisplayed()

        val clearBounds = composeRule.onNodeWithTag("clear_canvas_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val saveBounds = composeRule.onNodeWithTag("quick_save_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val recBounds = composeRule.onNodeWithTag("record_toggle_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        org.junit.Assert.assertTrue(
            "Clear, Save, and Rec buttons must fit side-by-side within 360dp width",
            clearBounds.right <= saveBounds.left + 2f &&
                saveBounds.right <= recBounds.left + 2f &&
                recBounds.right <= rootBounds.right + 2f
        )

        // All bottom nav tabs remain visible without overflow
        composeRule.onNodeWithTag("nav_tab_oscilloscope").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_tests_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_air_bluetooth").assertIsDisplayed()

        // Also check other Complex tabs render cleanly on 360dp Note 8
        composeRule.onNodeWithTag("nav_tab_hover_latency").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hover_latency_pad").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_oscilloscope").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emf_waveform_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensors_submode_pressure_4096").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pressure_4096_oscilloscope").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("button_validation_pad").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun quantumFftPhysicsInkAndParallaxOpticsLabsWork() {
        val vm = composeRule.activity.viewModel

        // 1. Quantum DSP & FFT Lab
        composeRule.onNodeWithTag("mode_pill_quantum_fft_lab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quantum_fft_lab_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("fft_spectrum_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("fft_poincare_canvas").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("fft_channel_nib_velocity").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(
            com.example.data.model.FftChannelMode.NIB_VELOCITY,
            vm.quantumFftState.value.channelMode
        )

        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            for (step in 0..8) {
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 40f + step * 28f
                        y = 80f + (step % 3) * 24f
                        pressure = 0.2f + (step % 4) * 0.2f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    now,
                    now + step * 8L,
                    if (step == 0) android.view.MotionEvent.ACTION_DOWN else android.view.MotionEvent.ACTION_MOVE,
                    1, props, coords, 0, 0, 1f, 1f, 0, 0,
                    android.view.InputDevice.SOURCE_STYLUS, 0
                )
                vm.recordQuantumFftMotionEvent(ev)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue("FFT window must populate samples", vm.quantumFftState.value.sampleWindowCount >= 8)
        org.junit.Assert.assertTrue("SNR must be computed", vm.quantumFftState.value.snrDb > 0f)
        org.junit.Assert.assertTrue("Poincaré points must populate", vm.quantumFftState.value.poincarePoints.isNotEmpty())

        composeRule.onNodeWithTag("fft_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, vm.quantumFftState.value.sampleWindowCount)

        // 2. Chromatic Physics Ink Lab
        composeRule.onNodeWithTag("mode_pill_physics_vector_lab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("physics_vector_lab_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("physics_shader_force_newtons").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(
            com.example.data.model.PhysicsInkShader.FORCE_NEWTONS,
            vm.physicsVectorState.value.shader
        )

        composeRule.onNodeWithTag("physics_ink_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(30f, 50f),
                end = Offset(width - 30f, height - 40f),
                durationMillis = 90
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue("Physics Ink must accumulate impulse", vm.physicsVectorState.value.totalCumulativeImpulse > 0f)
        org.junit.Assert.assertTrue("Physics Ink must generate colored segments", vm.physicsVectorState.value.segments.isNotEmpty())

        composeRule.onNodeWithTag("physics_vector_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertFalse(vm.physicsVectorState.value.showVectorOverlay)

        // 3. 3D Gimbal & Snell Optics Lab
        composeRule.onNodeWithTag("mode_pill_parallax_optics_lab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("parallax_optics_lab_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("parallax_glass_1_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(1.2f, vm.parallaxOpticsState.value.glassThicknessMm, 0.05f)

        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            listOf(0.2f, 1.4f, 2.8f, 4.2f).forEachIndexed { idx, orientRad ->
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 160f
                        y = 140f
                        pressure = 0.5f
                        setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.72f)
                        setAxisValue(android.view.MotionEvent.AXIS_ORIENTATION, orientRad)
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    now, now + idx * 10L, android.view.MotionEvent.ACTION_MOVE,
                    1, props, coords, 0, 0, 1f, 1f, 0, 0,
                    android.view.InputDevice.SOURCE_STYLUS, 0
                )
                vm.recordParallaxOpticsMotionEvent(ev)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue("3D Gimbal must measure non-zero optical parallax", vm.parallaxOpticsState.value.maxParallaxPx > 1f)
        org.junit.Assert.assertTrue("24-sector rose must lock multiple sectors", vm.parallaxOpticsState.value.sectors24Hit.size >= 3)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
    fun spectralOverdriveAnd36TestsSuiteWork() {
        val vm = composeRule.activity.viewModel

        // Enable Spectral Overdrive in Settings
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spectral_overdrive_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        org.junit.Assert.assertTrue(vm.spectralOverdriveEnabled.value)
        composeRule.onNodeWithTag("topbar_spectral_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("spectral_overdrive_hud_strip").assertIsDisplayed()

        // Verify Sensors tab also renders Spectral Overdrive strip
        composeRule.onNodeWithTag("nav_tab_oscilloscope").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spectral_overdrive_hud_strip").performScrollTo().assertIsDisplayed()

        // Navigate to 36-Test Diagnostic Suite and run Tests #31 & #36
        composeRule.onNodeWithTag("nav_tab_tests_arena").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("36-Test Diagnostic Suite").assertIsDisplayed()

        composeRule.onNodeWithTag("tests_arena_screen")
            .performScrollToNode(hasTestTag("suite_card_fft_spectrum_test"))
        composeRule.onNodeWithTag("suite_card_fft_spectrum_test").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suite_test_screen_fft_spectrum_test").assertIsDisplayed()
        composeRule.onNodeWithTag("suite_test_pad").performScrollTo().performTouchInput {
            swipe(start = Offset(20f, 60f), end = Offset(width - 20f, 60f), durationMillis = 80)
        }
        composeRule.waitForIdle()
        val fftProg = vm.suiteTestsProgress.value[LabWorkspaceMode.FFT_SPECTRUM_TEST]
        org.junit.Assert.assertTrue("Test #31 FFT Spectrum must record samples", (fftProg?.sampleCount ?: 0) > 0)

        composeRule.onNodeWithTag("mode_pill_emr_harmonic_drift_test").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suite_test_screen_emr_harmonic_drift_test").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
    fun fiveCoreModesEnhancedFeaturesWork() {
        val vm = composeRule.activity.viewModel

        // 1. Canvas: switch to 4x Mirror FX, swipe digitizer, verify 4x mirrored stroke segments & caliper
        composeRule.onNodeWithTag("canvas_brush_fx_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_brush_fx_symmetry_4x").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(
            com.example.data.model.CanvasBrushFx.SYMMETRY_4X,
            vm.canvasBrushFx.value
        )

        composeRule.onNodeWithTag("precision_canvas_surface").performTouchInput {
            swipe(
                start = Offset(centerX - 40f, centerY - 25f),
                end = Offset(centerX + 40f, centerY + 25f),
                durationMillis = 90
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "4x Mirror brush must emit multiple mirrored segments",
            vm.strokeSegments.value.size >= 4
        )
        org.junit.Assert.assertTrue(
            "Vernier caliper must measure positive stroke path length",
            vm.canvasCaliperStats.value.totalStrokeLengthPx > 0f
        )
        composeRule.onNodeWithTag("canvas_caliper_badge").assertIsDisplayed()

        // 2. Hover: navigate to Hover & Touch Delay Lab, verify quick strip & Z-dome card
        composeRule.onNodeWithTag("nav_tab_hover_latency").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hover_z_quick_strip").assertIsDisplayed()
        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val coords = arrayOf(
                android.view.MotionEvent.PointerCoords().apply {
                    x = 190f
                    y = 190f
                    pressure = 0f
                    setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, 0.22f)
                    setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.30f)
                }
            )
            val hoverEv = android.view.MotionEvent.obtain(
                now, now, android.view.MotionEvent.ACTION_HOVER_MOVE,
                1, props, coords, 0, 0, 1f, 1f, 0, 0,
                android.view.InputDevice.SOURCE_STYLUS, 0
            )
            vm.onMotionEvent(hoverEv, recordStrokeOnCanvas = false)
            hoverEv.recycle()
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Hover lab metrics must record hover dwell sample",
            vm.hoverLabMetrics.value.hoverDwellCount > 0
        )
        composeRule.onNodeWithTag("hover_z_dome_card").performScrollTo().assertIsDisplayed()

        // 3. Sensors: verify DSP quick-peek strip above fold then switch to DSP & Phase (HARMONIC_FFT)
        composeRule.onNodeWithTag("nav_tab_oscilloscope").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sensors_dsp_quick_strip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensors_submode_harmonic_fft").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sensors_fft_probe_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(20f, 30f),
                end = Offset(width - 20f, height - 30f),
                durationMillis = 90
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Sensors DSP & Phase pad must populate FFT window",
            vm.quantumFftState.value.sampleWindowCount > 0
        )
        composeRule.onNodeWithTag("sensors_fft_spectrum_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensors_poincare_card").performScrollTo().assertIsDisplayed()

        // 4. Arcade: test Hover Defuse & Tilt Slalom modes
        composeRule.onNodeWithTag("nav_tab_pen_arcade").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arcade_submode_hover_defuse").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            repeat(5) { idx ->
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 200f
                        y = 140f
                        pressure = 0f
                        setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, 0.25f)
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    now, now + idx * 15L, android.view.MotionEvent.ACTION_HOVER_MOVE,
                    1, props, coords, 0, 0, 1f, 1f, 0, 0,
                    android.view.InputDevice.SOURCE_STYLUS, 0
                )
                vm.recordArcadeMotionEvent(400f, 280f, ev)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Hover Defuse must advance defuse progress or defuse core",
            vm.penArcadeState.value.hoverDefusePct > 0 || vm.penArcadeState.value.coresDefused > 0
        )

        composeRule.onNodeWithTag("arcade_submode_tilt_slalom").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val targetX = vm.penArcadeState.value.targetNormX * 400f
            val targetY = vm.penArcadeState.value.targetNormY * 280f
            val coords = arrayOf(
                android.view.MotionEvent.PointerCoords().apply {
                    x = targetX
                    y = targetY
                    pressure = 0.5f
                    setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.45f)
                }
            )
            val ev = android.view.MotionEvent.obtain(
                now, now, android.view.MotionEvent.ACTION_DOWN,
                1, props, coords, 0, 0, 1f, 1f, 0, 0,
                android.view.InputDevice.SOURCE_STYLUS, 0
            )
            vm.recordArcadeMotionEvent(400f, 280f, ev)
            ev.recycle()
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Tilt Slalom must pass gate when struck with tilt",
            vm.penArcadeState.value.slalomGatesPassed >= 1
        )

        // 5. Air/BT: swipe Air Gesture Trainer pad and click HID ping button
        composeRule.onNodeWithTag("nav_tab_air_bluetooth").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("air_bt_gesture_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("air_bt_gesture_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(40f, height / 2f),
                end = Offset(width - 40f, height / 2f),
                durationMillis = 100
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Air Gesture Trainer must recognize directional swipe",
            vm.airGestureVectorState.value.validatedDirs.isNotEmpty()
        )
        composeRule.onNodeWithTag("air_bt_hid_ping_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "HID ping probe must increment hidPingCount",
            vm.airGestureVectorState.value.hidPingCount >= 1
        )

        // 6. Data Logs: verify Live Telemetry Staging Buffer & Save Live Buffer studio
        composeRule.onNodeWithTag("nav_tab_data_logs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("logs_live_buffer_card").assertIsDisplayed()
        composeRule.onNodeWithTag("logs_save_snapshot_button").assertIsDisplayed()
    }

    @Test
    fun v39PressureCurveNibHealthAndMagnetMapWork() {
        val vm = composeRule.activity.viewModel

        // 1. Custom Pressure Curve Designer & Ink Sandbox (via 36 Tests quick launcher)
        composeRule.onNodeWithTag("nav_tab_tests_arena").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tests_arena_screen")
            .performScrollToNode(hasTestTag("suite_open_pressure_curve_button"))
        composeRule.onNodeWithTag("suite_open_pressure_curve_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pressure_curve_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("pressure_curve_preset_soft_touch").performScrollTo().performClick()
        composeRule.waitForIdle()
        val softState = vm.pressureCurveState.value
        org.junit.Assert.assertEquals(
            com.example.data.model.PressureCurvePreset.SOFT_TOUCH,
            softState.preset
        )
        org.junit.Assert.assertTrue(
            "Soft Touch curve must boost mid-range pressure (> 0.65)",
            com.example.hardware.ProLabsEngine.evaluatePressureCurve(0.5f, softState) > 0.65f
        )

        composeRule.onNodeWithTag("pressure_curve_sandbox_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(40f, height * 0.4f),
                end = Offset(width - 40f, height * 0.6f),
                durationMillis = 120
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Pressure sandbox must record calligraphy segments",
            vm.pressureCurveState.value.segments.isNotEmpty()
        )
        composeRule.onNodeWithTag("pressure_curve_sync_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(vm.pressureCurveState.value.syncToPrecisionCanvas)
        composeRule.onNodeWithTag("pressure_curve_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 2. Stylus Nib Health & Micro-Skip Analyzer
        composeRule.onNodeWithTag("mode_pill_nib_health_lab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nib_health_screen").assertIsDisplayed()

        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            // Down with moderate pressure -> Move with high pressure -> abrupt drop skip -> Move recovery -> Up
            val pressures = listOf(0.08f, 0.35f, 0.55f, 0.005f, 0.40f, 0.20f)
            pressures.forEachIndexed { idx, p ->
                val action = when (idx) {
                    0 -> android.view.MotionEvent.ACTION_DOWN
                    pressures.lastIndex -> android.view.MotionEvent.ACTION_UP
                    else -> android.view.MotionEvent.ACTION_MOVE
                }
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = 40f + idx * 35f
                        y = 120f + (idx % 2) * 8f
                        pressure = p
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    now, now + idx * 14L, action,
                    1, props, coords, 0, 0, 1f, 1f, 0, 0,
                    android.view.InputDevice.SOURCE_STYLUS, 0
                )
                vm.recordNibHealthMotionEvent(ev, 400f, 230f)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()
        val nibState = vm.nibHealthState.value
        org.junit.Assert.assertTrue("Nib Health must capture strokes", nibState.strokeCount >= 1)
        org.junit.Assert.assertTrue("Nib Health must detect mid-stroke pressure drop skip", nibState.microSkipCount >= 1)
        org.junit.Assert.assertTrue("Hysteresis loop must populate", nibState.hysteresisLoop.isNotEmpty())
        composeRule.onNodeWithTag("nib_health_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 3. Magnetic Case & EMR Interference Mapper
        composeRule.onNodeWithTag("mode_pill_magnet_interference_mapper").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("magnet_map_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("magnet_map_zero_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("magnet_map_grid_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(30f, 40f),
                end = Offset(width - 30f, height - 40f),
                durationMillis = 150
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Magnet Map must scan multiple grid cells",
            vm.magnetMapState.value.cellsScanned >= 2
        )
        composeRule.onNodeWithTag("magnet_map_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun arcadeCityHqRaceTokyoAndGlobalMapsWork() {
        val vm = composeRule.activity.viewModel

        composeRule.onNodeWithTag("nav_tab_pen_arcade").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pen_arcade_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("arcade_submode_city_hq_race").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Default map is Tokyo -> Shibuya Stream Google Tokyo HQ
        org.junit.Assert.assertEquals(
            com.example.data.model.ArcadeCityMap.TOKYO,
            vm.penArcadeState.value.selectedCity
        )
        composeRule.onNodeWithTag("arcade_city_tokyo").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("arcade_city_mountain_view").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("arcade_city_new_york").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("arcade_city_london").performScrollTo().assertIsDisplayed()

        // Race in Tokyo 3D Isometric Maze: Start -> CP1 (0.62,0.38) -> CP2 (0.88,0.12) -> scrape Roppongi Hills (0.50,0.65) -> Google Tokyo HQ (0.88,0.88)
        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val worldWaypoints = listOf(
                Triple(0.12f, 0.12f, android.view.MotionEvent.ACTION_DOWN), // Shibuya Stn Start
                Triple(0.38f, 0.38f, android.view.MotionEvent.ACTION_MOVE), // Cat Street corridor
                Triple(0.62f, 0.38f, android.view.MotionEvent.ACTION_MOVE), // CP1 Omotesando
                Triple(0.88f, 0.12f, android.view.MotionEvent.ACTION_MOVE), // CP2 Tower Gate
                Triple(0.50f, 0.65f, android.view.MotionEvent.ACTION_MOVE), // Scrapes Roppongi Hills building wall
                Triple(0.88f, 0.88f, android.view.MotionEvent.ACTION_UP)    // Google Tokyo HQ
            )
            worldWaypoints.forEachIndexed { idx, (wu, wv, action) ->
                val (sx, sy) = com.example.hardware.CityRaceMaps.isoProject(wu, wv)
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = sx * 400f
                        y = sy * 310f
                        pressure = 0.55f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    now, now + (idx + 1) * 45L, action,
                    1, props, coords, 0, 0, 1f, 1f, 0, 0,
                    android.view.InputDevice.SOURCE_STYLUS, 0
                )
                vm.recordArcadeMotionEvent(400f, 310f, ev)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()
        val tokyoAfter = vm.penArcadeState.value
        org.junit.Assert.assertTrue("Must hit Tokyo maze checkpoints", tokyoAfter.cityCheckpointsHit >= 2)
        org.junit.Assert.assertTrue("Must detect 3D building collision in Tokyo", tokyoAfter.cityBuildingsHit >= 1)
        org.junit.Assert.assertTrue("Must count win on reaching Google Tokyo HQ", tokyoAfter.cityHqWins >= 1)
        org.junit.Assert.assertTrue("Must award star rating on HQ finish", tokyoAfter.cityLastStarRating >= 1)
        org.junit.Assert.assertTrue("Score must increase >= 500 on HQ finish", tokyoAfter.score >= 500)
        org.junit.Assert.assertTrue("Best race time must be recorded", tokyoAfter.cityBestRaceMs > 0L)

        // Switch city to Mountain View & confirm clean reset/map switch
        composeRule.onNodeWithTag("arcade_city_mountain_view").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(
            com.example.data.model.ArcadeCityMap.MOUNTAIN_VIEW,
            vm.penArcadeState.value.selectedCity
        )
        org.junit.Assert.assertEquals(0, vm.penArcadeState.value.cityBuildingsHit)
        org.junit.Assert.assertEquals(0, vm.penArcadeState.value.cityCheckpointsHit)
    }

    @Test
    fun upgradedCanvasStatusWacomAndSubsystemShortcutsWork() {
        val vm = composeRule.activity.viewModel

        // 1. Canvas Curve LUT shortcut chip launches Pressure Curve Lab
        composeRule.onNodeWithTag("canvas_open_curve_lut_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pressure_curve_screen").assertIsDisplayed()

        // 2. Status Mode displays v3.9 Quick-Launch deck & launches 3D HQ Race
        composeRule.onNodeWithTag("mode_pill_status").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_v39_quick_launch_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("status_go_city_race_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(
            com.example.data.model.ArcadeSubMode.CITY_HQ_RACE,
            vm.penArcadeState.value.subMode
        )

        // 3. Wacom mode displays live carrier pulse strip and Nib Health / Magnet Map shortcuts
        composeRule.onNodeWithTag("nav_tab_wacom_eng").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wacom_carrier_pulse_strip").assertExists()
        composeRule.onNodeWithTag("wacom_open_nib_health_button").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_open_magnet_map_button").assertExists()

        // 4. Subsystem Hub displays animated SPI DMA pulse strip & Magnet Map launcher
        composeRule.onNodeWithTag("nav_tab_subsystem_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subsys_spi_dma_strip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("subsys_open_magnet_map_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cityHqRaceShowsPlayerPositionDistanceAndPinpointHud() {
        val vm = composeRule.activity.viewModel

        composeRule.onNodeWithTag("nav_tab_pen_arcade").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arcade_submode_city_hq_race").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("arcade_hq_pinpoint_hud").performScrollTo().assertIsDisplayed()
        val initialDist = vm.penArcadeState.value.cityDistanceMeters

        // Move 3D Player Cyber-Pod partway along the Tokyo maze toward Google Tokyo HQ (0.88, 0.88)
        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val waypoints = listOf(
                Triple(0.12f, 0.12f, android.view.MotionEvent.ACTION_DOWN),
                Triple(0.62f, 0.38f, android.view.MotionEvent.ACTION_MOVE)
            )
            waypoints.forEachIndexed { idx, (wu, wv, action) ->
                val (sx, sy) = com.example.hardware.CityRaceMaps.isoProject(wu, wv)
                val coords = arrayOf(
                    android.view.MotionEvent.PointerCoords().apply {
                        x = sx * 400f
                        y = sy * 425f
                        pressure = 0.6f
                    }
                )
                val ev = android.view.MotionEvent.obtain(
                    now, now + idx * 40L, action,
                    1, props, coords, 0, 0, 1f, 1f, 0, 0,
                    android.view.InputDevice.SOURCE_STYLUS, 0
                )
                vm.recordArcadeMotionEvent(400f, 425f, ev)
                ev.recycle()
            }
        }
        composeRule.waitForIdle()

        val midState = vm.penArcadeState.value
        org.junit.Assert.assertTrue("Player U must advance > 0.45f", midState.cityPlayerU > 0.45f)
        org.junit.Assert.assertTrue("Player V must advance > 0.25f", midState.cityPlayerV > 0.25f)
        org.junit.Assert.assertTrue(
            "Distance to Google HQ must decrease from initial ($initialDist -> ${midState.cityDistanceMeters})",
            midState.cityDistanceMeters < initialDist
        )

        // Toggle Pinpoint Compass Guide off via Settings flow & verify HQ PINPOINT arrow switches to plain GOOGLE HQ telemetry
        composeRule.runOnUiThread {
            vm.setHqPinpointGuideEnabled(false)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("HQ PINPOINT", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("arcade_hq_pinpoint_hud").assertExists()

        composeRule.runOnUiThread {
            vm.setHqPinpointGuideEnabled(true)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("HQ PINPOINT", substring = true).assertExists()
    }

    @Test
    fun magnetMapAndPressureCurveClearGuidesAndSteppersWork() {
        val vm = composeRule.activity.viewModel

        // 1. Magnet Interference Mapper plain-English guide & color legend
        composeRule.onNodeWithTag("mode_pill_magnet_interference_mapper").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("magnet_map_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("magnet_map_guide_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("magnet_map_legend_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("magnet_map_grid_pad").performScrollTo().assertIsDisplayed()

        // 2. Pressure Curve Lab explain banner, before/after nib preview, and P2 + stepper
        composeRule.onNodeWithTag("mode_pill_pressure_curve_lab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pressure_curve_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pressure_curve_explain_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pressure_curve_preview_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pressure_curve_nib_preview").performScrollTo().assertIsDisplayed()

        val initialP2 = vm.pressureCurveState.value.p2Y
        composeRule.onNodeWithTag("pressure_curve_p2_plus").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Pressure curve P2 + stepper must increase p2Y (${initialP2} -> ${vm.pressureCurveState.value.p2Y})",
            vm.pressureCurveState.value.p2Y > initialP2
        )
    }

    @Test
    fun pen3DArenaPollingJitterWacomSweepAndSubsysDecoderWork() {
        val vm = composeRule.activity.viewModel

        // 1. 3D Pen Attitude & Hover Arena via Status quick-launch card
        composeRule.onNodeWithTag("mode_pill_status").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_go_3d_pen_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pen_3d_attitude_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pen_3d_orbit_switch").performScrollTo().assertIsOn().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertFalse(vm.pen3DAttitudeState.value.autoOrbitEnabled)

        composeRule.runOnUiThread {
            val now = android.os.SystemClock.uptimeMillis()
            val props = arrayOf(
                android.view.MotionEvent.PointerProperties().apply {
                    id = 0
                    toolType = android.view.MotionEvent.TOOL_TYPE_STYLUS
                }
            )
            val coords = arrayOf(
                android.view.MotionEvent.PointerCoords().apply {
                    x = 180f
                    y = 140f
                    setAxisValue(android.view.MotionEvent.AXIS_TILT, 0.65f)
                    setAxisValue(android.view.MotionEvent.AXIS_DISTANCE, 0.4f)
                    orientation = 1.2f
                }
            )
            val ev = android.view.MotionEvent.obtain(
                now, now, android.view.MotionEvent.ACTION_HOVER_MOVE,
                1, props, coords, 0, 0, 1f, 1f, 0, 0,
                android.view.InputDevice.SOURCE_STYLUS, 0
            )
            vm.recordPen3DMotionEvent(ev)
            ev.recycle()
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue("3D Pen Arena must record tilt", vm.pen3DAttitudeState.value.sampleCount >= 1)

        // 2. Hz & Jitter Lab via mode pill
        composeRule.onNodeWithTag("mode_pill_polling_jitter_arena").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("polling_jitter_arena_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("polling_jitter_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(40f, centerY),
                end = Offset(width - 40f, centerY),
                durationMillis = 80
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Hz & Jitter Lab must record packet cadence",
            vm.pollingJitterArenaState.value.packetCount > 0
        )

        // 3. Wacom Harmonic RLC Sweep & ASIC Register card (inside LazyColumn)
        composeRule.onNodeWithTag("mode_pill_bench").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_wacom_eng").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_harmonic_sweep_card"))
        composeRule.onNodeWithTag("wacom_harmonic_sweep_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_band_560").performClick()
        composeRule.waitForIdle()

        // 4. Subsys Frame Decoder, Inject Burst & Stress DMA Ring
        composeRule.onNodeWithTag("nav_tab_subsystem_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subsys_frame_decoder_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("subsys_decoded_hex_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("subsys_inject_burst_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(1, vm.subsystemHubState.value.injectedBurstCount)

        composeRule.onNodeWithTag("subsys_stress_dma_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(vm.subsystemHubState.value.spiClockMhz >= 24.0f)
    }

    @Test
    fun fiveNewSettingsPersistAndDriveCanvasAndArcade() {
        val vm = composeRule.activity.viewModel

        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        // Verify all 5 new Settings toggles exist & toggle them
        composeRule.onNodeWithTag("hq_pinpoint_guide_switch").performScrollTo().assertIsOn().performClick()
        composeRule.onNodeWithTag("haptic_snap_switch").performScrollTo().assertIsOn().performClick()
        composeRule.onNodeWithTag("velocity_prediction_switch").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithTag("high_gain_magnet_alert_switch").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithTag("neon_grid_switch").performScrollTo().assertIsOff().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()

        org.junit.Assert.assertFalse(vm.hqPinpointGuideEnabled.value)
        org.junit.Assert.assertFalse(vm.hapticSnapFeedbackEnabled.value)
        org.junit.Assert.assertTrue(vm.velocityStrokePredictionEnabled.value)
        org.junit.Assert.assertTrue(vm.highGainMagnetAlertEnabled.value)
        org.junit.Assert.assertTrue(vm.neonBlueprintGridEnabled.value)

        // Canvas displays the live PRED +8ms & NEON GRID HUD badges
        composeRule.onNodeWithTag("canvas_prediction_badge").assertExists()
        composeRule.onNodeWithTag("canvas_neon_grid_badge").assertExists()
    }

    @Test
    fun wacomDeep28StatusesCoilArrayAndDspFilterWork() {
        composeRule.onNodeWithTag("nav_tab_wacom_eng").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wacom_engineering_screen").assertIsDisplayed()

        // 1. 28-Channel Hardware Status Matrix
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_subsystems_status_card"))
        composeRule.onNodeWithTag("wacom_subsystems_status_card").assertIsDisplayed()
        composeRule.onNodeWithText("Wacom 28-Channel Hardware Statuses", substring = true).assertExists()
        composeRule.onNodeWithText("ALL (28)", substring = true).assertExists()

        // 2. 12x8 Inductive Coil Phase Field Array + Trim Coil / Sweep Phase buttons
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_coil_phase_field_card"))
        composeRule.onNodeWithTag("wacom_coil_phase_field_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_trim_coil_button").performClick()
        composeRule.onNodeWithTag("wacom_sweep_phase_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("φ=45°", substring = true).assertExists()

        // 3. Hardware DSP Filter Stage (Raw -> FIR-LP)
        composeRule.onNodeWithTag("wacom_engineering_screen")
            .performScrollToNode(hasTestTag("wacom_filter_timing_card"))
        composeRule.onNodeWithTag("wacom_filter_timing_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wacom_filter_fir_lp").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FIR-LP Output", substring = true).assertExists()
    }

    @Test
    fun subsys24NodesPowerRailsIrqStormDmaFlushAndNvmWork() {
        val vm = composeRule.activity.viewModel

        // Launch Subsystem Hub via Status "Subsys 24" quick-launch tile
        composeRule.onNodeWithTag("mode_pill_status").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_go_subsys_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subsystem_hub_screen").assertIsDisplayed()

        // Verify 24 Subsystem Nodes reported on screen & bus scan banner
        composeRule.onNodeWithText("24 Subsystems", substring = true).assertExists()

        // 1. PMIC Power Rails & 48MHz Clock Tree -> Boost 12V Rail
        org.junit.Assert.assertFalse(vm.subsystemHubState.value.turboRailBoosted)
        composeRule.onNodeWithTag("subsys_power_clock_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("subsys_turbo_rail_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(vm.subsystemHubState.value.turboRailBoosted)
        org.junit.Assert.assertEquals(13.20f, vm.subsystemHubState.value.vtxBoostVolts, 0.01f)

        // 2. 32-Slot DMA Ring & IRQ Vector Table -> Trigger IRQ Storm + Flush DMA Ring
        composeRule.onNodeWithTag("subsys_irq_dma_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("subsys_irq_storm_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(1, vm.subsystemHubState.value.irqStormCount)
        org.junit.Assert.assertEquals(92, vm.subsystemHubState.value.dmaFillPct)

        composeRule.onNodeWithTag("subsys_flush_dma_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(8, vm.subsystemHubState.value.dmaFillPct)

        // 3. MMIO Register Bank & EEPROM NVM Verifier -> Verify NVM
        composeRule.onNodeWithTag("subsys_reg_dump_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("subsys_verify_nvm_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(1, vm.subsystemHubState.value.nvmVerifiedCount)
    }

    @Test
    fun liveStudioBottomModeBrushesSwatchesMirrorAndSaveWork() {
        val vm = composeRule.activity.viewModel

        // Click new "Studio" bottom navigation tab
        composeRule.onNodeWithTag("nav_tab_live_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_studio_screen").assertIsDisplayed()

        // Switch brush to Calligraphy & pick Swatch #2 & toggle Mirror X/Y
        composeRule.onNodeWithTag("studio_brush_chisel_nib").performScrollTo().performClick()
        composeRule.onNodeWithTag("studio_swatch_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("studio_mirror_switch").performScrollTo().performClick()
        composeRule.waitForIdle()

        org.junit.Assert.assertEquals(com.example.data.model.StudioBrushStyle.CHISEL_NIB, vm.liveStudioState.value.brushStyle)
        org.junit.Assert.assertEquals(2, vm.liveStudioState.value.paletteIndex)
        org.junit.Assert.assertTrue(vm.liveStudioState.value.mirrorSymmetry)

        // Draw a stroke on the Live Studio pad
        composeRule.onNodeWithTag("live_studio_pad").performScrollTo().performTouchInput {
            swipe(
                start = Offset(40f, 60f),
                end = Offset(width - 40f, height - 60f),
                durationMillis = 120
            )
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(
            "Studio must record drawn segments",
            vm.liveStudioState.value.segments.isNotEmpty()
        )
        org.junit.Assert.assertTrue(vm.liveStudioState.value.strokeCount >= 1)

        // Save Studio session & test Clear button
        composeRule.onNodeWithTag("studio_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("studio_clear_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(vm.liveStudioState.value.segments.isEmpty())
    }
}
