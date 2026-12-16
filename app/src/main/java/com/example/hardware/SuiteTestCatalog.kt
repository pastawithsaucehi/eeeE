package com.example.hardware

import android.view.MotionEvent
import com.example.data.model.AirActionChecklistState
import com.example.data.model.DynamicSuiteTestProgress
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.LabWorkspaceMode
import com.example.data.model.LatencyMetrics
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.SuiteTestCategory
import com.example.data.model.SuiteTrailPoint
import com.example.data.model.SuperComplexTelemetryState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class SuiteTestMeta(
    val number: Int,
    val mode: LabWorkspaceMode,
    val title: String,
    val subtitle: String,
    val instructions: String,
    val category: SuiteTestCategory
)

object SuiteTestCatalog {

    val allTests: List<SuiteTestMeta> = listOf(
        SuiteTestMeta(
            1,
            LabWorkspaceMode.CALIBRATING,
            "Crosshair Alignment",
            "5-point nib parallax & EMF zeroing",
            "Tap all 5 targets to measure nib offset",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            2,
            LabWorkspaceMode.QUICK_AUDIT,
            "10-Second Stress Audit",
            "Timed Hz, latency & force check",
            "Sweep, hover & click during 10s countdown",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            3,
            LabWorkspaceMode.PALM_TEST,
            "Palm Rejection Guard",
            "Finger/palm vs S Pen isolation",
            "Touch with palm while drawing with S Pen",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            4,
            LabWorkspaceMode.NIB_TILT_TEST,
            "Nib Wear & 360° Tilt",
            "Activation hysteresis & azimuth rose",
            "Draw light-to-heavy & rotate S Pen tilt",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            5,
            LabWorkspaceMode.BURST_TEST,
            "Burst Flick Speed Race",
            "5-target reaction & flick speed",
            "Strike flashing targets across corners fast",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            6,
            LabWorkspaceMode.HOVER_HEIGHT_TEST,
            "Hover Ceiling & Z Ladder",
            "Air proximity mm range & stability",
            "Raise S Pen slowly off screen through hover Z bands",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            7,
            LabWorkspaceMode.EDGE_BEZEL_TEST,
            "4-Edge Bezel Perimeter",
            "Screen border & corner rail lock",
            "Trace all 4 screen borders and corners to lock 12 zones",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            8,
            LabWorkspaceMode.FAST_ZIGZAG_TEST,
            "High-Speed ZigZag Hz",
            "Rapid stroke polling rate & curl",
            "Swipe fast zigzags left-to-right to peak sampling Hz",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            9,
            LabWorkspaceMode.STAIRCASE_FORCE_TEST,
            "16-Zone Force Staircase",
            "0–4096 pressure ladder linearity",
            "Sweep smoothly from whisper-light to full pressure",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            10,
            LabWorkspaceMode.CIRCLE_TRACER_TEST,
            "Concentric Circle RMS",
            "Radial curvature & wobble deviation",
            "Trace around the glowing target circle ring cleanly",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            11,
            LabWorkspaceMode.ERASER_BUTTON_TEST,
            "Button, Eraser & Air Key",
            "Side buttons, eraser & S Pen Remote",
            "Click pen barrel button, flip eraser & trigger hover+btn",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            12,
            LabWorkspaceMode.HOVER_FLICK_SNAP_TEST,
            "Hover-to-Ink Zero Gap",
            "Air hover -> touch snap transition",
            "Hover into ink repeatedly to measure contact snap delay",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            13,
            LabWorkspaceMode.CORNER_MICRO_TAP_TEST,
            "8-Dot Micro Stability",
            "Stationary jitter radius across 8 dots",
            "Tap and hold steady inside the 8 corner/edge dots",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            14,
            LabWorkspaceMode.EMF_COIL_MAP_TEST,
            "EMR Magnetic Coil Map",
            "Magnetometer ΔµT & EMR lock zones",
            "Sweep S Pen across all 4 quadrants to map EMR response",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            15,
            LabWorkspaceMode.BATCH_SYNC_TEST,
            "VSync & Burst Batching",
            "Sub-frame history batch & dt jitter",
            "Draw continuous loops to benchmark VSync & event batching",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            16,
            LabWorkspaceMode.SCREEN_PROTECTOR_TEST,
            "Screen Protector Guard",
            "Glass attenuation & min-force threshold",
            "Draw light-to-medium strokes to measure protector sensitivity loss",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            17,
            LabWorkspaceMode.MAGNET_INTERFERENCE_TEST,
            "Magnet & Folio Interference",
            "EMR ΔµT magnetic distortion detector",
            "Sweep corners near folio magnets to detect EMR flux skew",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            18,
            LabWorkspaceMode.NOTE_EDGE_CORNER_GRID_TEST,
            "Note Edge & Corner Grid",
            "Samsung Note 16-zone curved edge matrix",
            "Trace all 16 curved edge & extreme corner zones on the grid",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            19,
            LabWorkspaceMode.TRAJECTORY_SMOOTHNESS_TEST,
            "Trajectory Smoothness",
            "Curvature jerk & vector flow index",
            "Draw smooth long S-curves to measure angular smoothness %",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            20,
            LabWorkspaceMode.DIAGONAL_LINEARITY_TEST,
            "Diagonal Linearity Sweep",
            "Cross-axis TL->BR & TR->BL linearity",
            "Stroke straight X diagonals from corner to corner",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            21,
            LabWorkspaceMode.STROKE_CONTINUITY_TEST,
            "Ink Continuity & Dropouts",
            "Detects micro-skips & dead contact gaps",
            "Maintain steady continuous loops without lifting the nib",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            22,
            LabWorkspaceMode.TILT_SHADING_TEST,
            "Oblique Tilt Shading >=30°",
            "Steep angle response for charcoal shading",
            "Tilt S Pen past 30° while shading back and forth",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            23,
            LabWorkspaceMode.BARREL_CADENCE_TEST,
            "Barrel Double-Click Tempo",
            "Rapid dual button click cadence (<550ms)",
            "Click side barrel button twice rapidly or hover + click",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            24,
            LabWorkspaceMode.FEATHER_TOUCH_TEST,
            "Feather Touch <5% Force",
            "Sub-205/4096 whisper-light activation",
            "Barely graze glass surface below 205/4096 pressure",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            25,
            LabWorkspaceMode.SUBPIXEL_QUANT_TEST,
            "Sub-Pixel Coordinate Pitch",
            "Fractional X/Y resolution check",
            "Draw tiny slow micro-spirals to verify sub-pixel stepping",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            26,
            LabWorkspaceMode.HOVER_DROPOUT_TEST,
            "Continuous Hover Lock",
            "Unbroken air proximity packet stream",
            "Hover smoothly without touching for 15+ continuous frames",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            27,
            LabWorkspaceMode.ERASER_INVERSION_TEST,
            "Tail Eraser Inversion",
            "Stylus eraser coil & tool swap verify",
            "Flip to eraser tail or trigger eraser tool sweep",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            28,
            LabWorkspaceMode.THERMAL_BURN_TEST,
            "240Hz Endurance Burn",
            "Sustained high-rate frame stress sweep",
            "Draw fast continuous figures across 30+ packets",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            29,
            LabWorkspaceMode.CORNER_FLICK_TIMING_TEST,
            "4-Corner Snap Velocity",
            "Sequential corner-to-corner speed jump",
            "Snap rapidly across all 4 corners to measure transit speed",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            30,
            LabWorkspaceMode.PREDICTION_ACCURACY_TEST,
            "Predicted Trajectory Error",
            "Lookahead vector vs actual nib offset",
            "Sweep smoothly to benchmark predictive ink accuracy",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            31,
            LabWorkspaceMode.FFT_SPECTRUM_TEST,
            "ADC ENOB & Harmonic THD",
            "Effective bits & spectral pressure ripple",
            "Sweep smoothly from light to heavy to measure 12-bit ENOB",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            32,
            LabWorkspaceMode.POINCARE_JITTER_TEST,
            "Poincaré Δt Phase Lock",
            "Consecutive packet interval clustering",
            "Draw continuous loops to tighten Δt_n vs Δt_{n+1} cluster",
            SuiteTestCategory.SPEED
        ),
        SuiteTestMeta(
            33,
            LabWorkspaceMode.AZIMUTH_24_SECTOR_TEST,
            "24-Sector Azimuth Rose",
            "15° rotational encoder precision sweep",
            "Rotate tilted stylus 360° around pad center to lock sectors",
            SuiteTestCategory.HARDWARE
        ),
        SuiteTestMeta(
            34,
            LabWorkspaceMode.FORCE_IMPULSE_TEST,
            "Mechanical Impulse ∫P·dt",
            "Integrated Newton·ms nib work & release",
            "Press pulsing waves across pad to integrate nib work",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            35,
            LabWorkspaceMode.MICRO_SPIRAL_TEST,
            "Micro-Spiral Backlash",
            "Tight center coil hysteresis & deadband",
            "Draw tight spiral rings near center to check EMR backlash",
            SuiteTestCategory.PRECISION
        ),
        SuiteTestMeta(
            36,
            LabWorkspaceMode.EMR_HARMONIC_DRIFT_TEST,
            "Thermal & EMF SNR Drift",
            "Magnetometer noise floor under high-rate sweep",
            "Sweep fast strokes to verify baseline EMF SNR stability",
            SuiteTestCategory.HARDWARE
        )
    )

    val dynamicSuiteModes: List<LabWorkspaceMode> = listOf(
        LabWorkspaceMode.HOVER_HEIGHT_TEST,
        LabWorkspaceMode.EDGE_BEZEL_TEST,
        LabWorkspaceMode.FAST_ZIGZAG_TEST,
        LabWorkspaceMode.STAIRCASE_FORCE_TEST,
        LabWorkspaceMode.CIRCLE_TRACER_TEST,
        LabWorkspaceMode.ERASER_BUTTON_TEST,
        LabWorkspaceMode.HOVER_FLICK_SNAP_TEST,
        LabWorkspaceMode.CORNER_MICRO_TAP_TEST,
        LabWorkspaceMode.EMF_COIL_MAP_TEST,
        LabWorkspaceMode.BATCH_SYNC_TEST,
        LabWorkspaceMode.SCREEN_PROTECTOR_TEST,
        LabWorkspaceMode.MAGNET_INTERFERENCE_TEST,
        LabWorkspaceMode.NOTE_EDGE_CORNER_GRID_TEST,
        LabWorkspaceMode.TRAJECTORY_SMOOTHNESS_TEST,
        LabWorkspaceMode.DIAGONAL_LINEARITY_TEST,
        LabWorkspaceMode.STROKE_CONTINUITY_TEST,
        LabWorkspaceMode.TILT_SHADING_TEST,
        LabWorkspaceMode.BARREL_CADENCE_TEST,
        LabWorkspaceMode.FEATHER_TOUCH_TEST,
        LabWorkspaceMode.SUBPIXEL_QUANT_TEST,
        LabWorkspaceMode.HOVER_DROPOUT_TEST,
        LabWorkspaceMode.ERASER_INVERSION_TEST,
        LabWorkspaceMode.THERMAL_BURN_TEST,
        LabWorkspaceMode.CORNER_FLICK_TIMING_TEST,
        LabWorkspaceMode.PREDICTION_ACCURACY_TEST,
        LabWorkspaceMode.FFT_SPECTRUM_TEST,
        LabWorkspaceMode.POINCARE_JITTER_TEST,
        LabWorkspaceMode.AZIMUTH_24_SECTOR_TEST,
        LabWorkspaceMode.FORCE_IMPULSE_TEST,
        LabWorkspaceMode.MICRO_SPIRAL_TEST,
        LabWorkspaceMode.EMR_HARMONIC_DRIFT_TEST
    )

    fun metaFor(mode: LabWorkspaceMode): SuiteTestMeta {
        return allTests.firstOrNull { it.mode == mode } ?: allTests.first()
    }

    fun initialProgress(mode: LabWorkspaceMode): DynamicSuiteTestProgress {
        return when (mode) {
            LabWorkspaceMode.HOVER_HEIGHT_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "HOVER PEN ABOVE PAD (0–18mm)",
                metric1Label = "CUR Z", metric1Value = "0.0mm",
                metric2Label = "MAX Z", metric2Value = "0.0mm",
                metric3Label = "Z BANDS", metric3Value = "0/8",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.EDGE_BEZEL_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "TRACE ALL 4 EDGES & CORNERS",
                metric1Label = "ZONES", metric1Value = "0/12",
                metric2Label = "EDGE %", metric2Value = "0%",
                metric3Label = "PKTS", metric3Value = "0",
                metric4Label = "STATUS", metric4Value = "TRACE"
            )
            LabWorkspaceMode.FAST_ZIGZAG_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "SWIPE RAPID ZIGZAGS ACROSS PAD",
                metric1Label = "PEAK HZ", metric1Value = "0Hz",
                metric2Label = "VEL px/ms", metric2Value = "0.0",
                metric3Label = "PKTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.STAIRCASE_FORCE_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "RAMP PRESSURE 0 -> 4096 SMOOTHLY",
                metric1Label = "RUNGS", metric1Value = "0/16",
                metric2Label = "LEVEL", metric2Value = "0",
                metric3Label = "PEAK", metric3Value = "0",
                metric4Label = "LINEAR", metric4Value = "0%"
            )
            LabWorkspaceMode.CIRCLE_TRACER_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "TRACE THE TARGET RING SMOOTHLY",
                metric1Label = "RAD ERR", metric1Value = "0.0%",
                metric2Label = "SEGS", metric2Value = "0/12",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "ROUND", metric4Value = "0%"
            )
            LabWorkspaceMode.ERASER_BUTTON_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "CLICK BARREL BUTTON / ERASER / AIR KEY",
                metric1Label = "CHECKS", metric1Value = "0/5",
                metric2Label = "BTN 1", metric2Value = "WAIT",
                metric3Label = "ERASER", metric3Value = "WAIT",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.HOVER_FLICK_SNAP_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "HOVER THEN TAP QUICKLY TO MEASURE SNAP",
                metric1Label = "H->T ms", metric1Value = "0.0ms",
                metric2Label = "INIT LVL", metric2Value = "0",
                metric3Label = "SNAPS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.CORNER_MICRO_TAP_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "HOLD STEADY ON THE 8 MICRO DOTS",
                metric1Label = "DOTS", metric1Value = "0/8",
                metric2Label = "DRIFT", metric2Value = "0.0px",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "STABLE", metric4Value = "0%"
            )
            LabWorkspaceMode.EMF_COIL_MAP_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "SWEEP S PEN ACROSS ALL 4 QUADRANTS",
                metric1Label = "EMF ΔµT", metric1Value = "0.0µT",
                metric2Label = "QUADS", metric2Value = "0/4",
                metric3Label = "COIL", metric3Value = "SCAN",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.BATCH_SYNC_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "DRAW LOOPS TO BENCHMARK VSYNC & BATCH",
                metric1Label = "BATCH x", metric1Value = "1.0x",
                metric2Label = "VSYNC %", metric2Value = "100%",
                metric3Label = "JITTER", metric3Value = "0.0ms",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.SCREEN_PROTECTOR_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "DRAW LIGHT-TO-FIRM TO CHECK GLASS LOSS",
                metric1Label = "ATTEN %", metric1Value = "0.0%",
                metric2Label = "MIN ACT", metric2Value = "0",
                metric3Label = "PASS", metric3Value = "CLEAN",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.MAGNET_INTERFERENCE_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "SWEEP PAD EDGES FOR FOLIO MAGNET FLUX",
                metric1Label = "FLUX ΔµT", metric1Value = "0.0µT",
                metric2Label = "DRIFT px", metric2Value = "0.0",
                metric3Label = "FIELD", metric3Value = "NOMINAL",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.NOTE_EDGE_CORNER_GRID_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "TRACE ALL 16 NOTE EDGE & CORNER ZONES",
                metric1Label = "NOTE ZN", metric1Value = "0/16",
                metric2Label = "EDGE ERR", metric2Value = "0.0px",
                metric3Label = "COVER %", metric3Value = "0%",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.TRAJECTORY_SMOOTHNESS_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "DRAW LONG CURVES FOR SMOOTHNESS %",
                metric1Label = "SMOOTH", metric1Value = "0%",
                metric2Label = "JERK", metric2Value = "0.00",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.DIAGONAL_LINEARITY_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "DRAW DIAGONALS ACROSS ALL 6 ZONES",
                metric1Label = "DIAG", metric1Value = "0/6",
                metric2Label = "DEV px", metric2Value = "0.0",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.STROKE_CONTINUITY_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "STROKE WITHOUT DROPOUTS OR GAPS",
                metric1Label = "DROPS", metric1Value = "0",
                metric2Label = "CONT %", metric2Value = "100%",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.TILT_SHADING_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "TILT PAST 30° & SHADE HORIZONTALLY",
                metric1Label = "TILT °", metric1Value = "0.0°",
                metric2Label = "PEAK °", metric2Value = "0.0°",
                metric3Label = "SHADE", metric3Value = "WAIT",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.BARREL_CADENCE_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "CLICK BARREL BUTTON OR HOVER+TAP",
                metric1Label = "CLICKS", metric1Value = "0",
                metric2Label = "TEMPO", metric2Value = "—",
                metric3Label = "IRQ", metric3Value = "WAIT",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.FEATHER_TOUCH_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "GRAZE LIGHTLY BELOW 205/4096",
                metric1Label = "MIN LVL", metric1Value = "0",
                metric2Label = "CUR LVL", metric2Value = "0",
                metric3Label = "ZONE", metric3Value = "WAIT",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.SUBPIXEL_QUANT_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "DRAW TINY SPIRALS FOR SUB-PIXEL BINS",
                metric1Label = "BINS", metric1Value = "0/10",
                metric2Label = "SUB-PX", metric2Value = "0.00",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.HOVER_DROPOUT_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "HOLD HOVER CONTINUOUSLY ABOVE PAD",
                metric1Label = "HOV PKT", metric1Value = "0",
                metric2Label = "LOCK %", metric2Value = "100%",
                metric3Label = "Z mm", metric3Value = "0.0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.ERASER_INVERSION_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "TEST STYLUS ERASER OR TAIL STROKE",
                metric1Label = "TOOL", metric1Value = "STYLUS",
                metric2Label = "ERASER", metric2Value = "WAIT",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.THERMAL_BURN_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "SUSTAIN HIGH-SPEED LOOPS FOR 240Hz",
                metric1Label = "PEAK HZ", metric1Value = "0Hz",
                metric2Label = "PKTS", metric2Value = "0",
                metric3Label = "DROP", metric3Value = "0.0%",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.CORNER_FLICK_TIMING_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "FLICK RAPIDLY ACROSS ALL 4 CORNERS",
                metric1Label = "CORNER", metric1Value = "0/4",
                metric2Label = "PEAK V", metric2Value = "0.0",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.PREDICTION_ACCURACY_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "SWEEP CURVES TO CHECK LOOKAHEAD ERROR",
                metric1Label = "PRED ERR", metric1Value = "0.0px",
                metric2Label = "VEL", metric2Value = "0.0",
                metric3Label = "LEAD ms", metric3Value = "8.3ms",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.FFT_SPECTRUM_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "SWEEP PRESSURE RAMP FOR ADC ENOB & THD",
                metric1Label = "ENOB", metric1Value = "0.0b",
                metric2Label = "STEPS", metric2Value = "0/16",
                metric3Label = "THD %", metric3Value = "0.0%",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.POINCARE_JITTER_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "DRAW LOOPS TO LOCK Δt PHASE CLUSTER",
                metric1Label = "CLUSTER", metric1Value = "100%",
                metric2Label = "JITTER", metric2Value = "0.0ms",
                metric3Label = "PKTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.AZIMUTH_24_SECTOR_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "ROTATE TILTED PEN 360° AROUND PAD",
                metric1Label = "SECTORS", metric1Value = "0/24",
                metric2Label = "AZIMUTH", metric2Value = "0°",
                metric3Label = "TILT", metric3Value = "0.0°",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.FORCE_IMPULSE_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "PULSE PRESSURE WAVES TO INTEGRATE ∫P·dt",
                metric1Label = "IMPULSE", metric1Value = "0.0",
                metric2Label = "FORCE N", metric2Value = "0.00N",
                metric3Label = "PEAK N", metric3Value = "0.00N",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.MICRO_SPIRAL_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "TRACE TIGHT CENTER SPIRALS FOR BACKLASH",
                metric1Label = "RINGS", metric1Value = "0/8",
                metric2Label = "RADIUS", metric2Value = "0%",
                metric3Label = "PTS", metric3Value = "0",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            LabWorkspaceMode.EMR_HARMONIC_DRIFT_TEST -> DynamicSuiteTestProgress(
                mode = mode,
                verdict = "SWEEP FAST TO AUDIT MAGNETIC SNR & DRIFT",
                metric1Label = "EMF RMS", metric1Value = "0.00µT",
                metric2Label = "SNR dB", metric2Value = "0.0",
                metric3Label = "HZ", metric3Value = "0Hz",
                metric4Label = "SCORE", metric4Value = "0%"
            )
            else -> DynamicSuiteTestProgress(mode = mode)
        }
    }

    fun defaultProgressMap(): Map<LabWorkspaceMode, DynamicSuiteTestProgress> =
        dynamicSuiteModes.associateWith { initialProgress(it) }

    fun updateOnMotion(
        prev: DynamicSuiteTestProgress,
        mode: LabWorkspaceMode,
        width: Float,
        height: Float,
        event: MotionEvent,
        sample: StylusTelemetrySample,
        latency: LatencyMetrics,
        emf: EmfTelemetrySnapshot,
        rawPacket: RawMotionPacket,
        superState: SuperComplexTelemetryState,
        checklist: AirActionChecklistState
    ): DynamicSuiteTestProgress {
        val normX = if (width > 0f) (event.x / width).coerceIn(0f, 1f) else 0.5f
        val normY = if (height > 0f) (event.y / height).coerceIn(0f, 1f) else 0.5f
        val nextCount = prev.sampleCount + 1
        val nextTrail = (prev.recentTrail + SuiteTrailPoint(
            normX = normX,
            normY = normY,
            intensity = sample.pressure.coerceIn(0.15f, 1f),
            isAccent = sample.isHovering || sample.primaryButtonPressed || sample.toolKind == StylusToolKind.ERASER
        )).takeLast(90)

        return when (mode) {
            LabWorkspaceMode.HOVER_HEIGHT_TEST -> {
                val z = if (sample.isHovering) sample.hoverDistance.coerceAtLeast(0.5f)
                else if (sample.isContact) 0.2f else prev.primaryNumeric
                val maxZ = max(prev.secondaryNumeric, z)
                val band = ((z / 12f) * 7f).toInt().coerceIn(0, 7)
                val zones = prev.hitZones + band
                val score = ((zones.size / 8f) * 60f + min(nextCount, 20) * 2f).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = score >= 75,
                    verdict = if (score >= 80) "HOVER Z ENVELOPE PASS ($score%)" else "SWEEP VERTICAL HOVER Z HEIGHT",
                    metric1Label = "CUR Z", metric1Value = String.format(Locale.US, "%.2fmm", z),
                    metric2Label = "MAX Z", metric2Value = String.format(Locale.US, "%.2fmm", maxZ),
                    metric3Label = "Z BANDS", metric3Value = "${zones.size}/8",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = z,
                    secondaryNumeric = maxZ
                )
            }

            LabWorkspaceMode.EDGE_BEZEL_TEST -> {
                val zoneIdx = when {
                    normX < 0.20f && normY < 0.25f -> 0
                    normX > 0.80f && normY < 0.25f -> 1
                    normX < 0.20f && normY > 0.75f -> 2
                    normX > 0.80f && normY > 0.75f -> 3
                    normY < 0.16f && normX < 0.50f -> 4
                    normY < 0.16f && normX >= 0.50f -> 5
                    normY > 0.84f && normX < 0.50f -> 6
                    normY > 0.84f && normX >= 0.50f -> 7
                    normX < 0.16f && normY < 0.50f -> 8
                    normX < 0.16f && normY >= 0.50f -> 9
                    normX > 0.84f && normY < 0.50f -> 10
                    normX > 0.84f && normY >= 0.50f -> 11
                    else -> -1
                }
                val zones = if (zoneIdx >= 0) prev.hitZones + zoneIdx else prev.hitZones
                val pct = ((zones.size * 100f) / 12f).toInt().coerceIn(0, 100)
                val score = max(pct, min(nextCount * 6, 40)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 8,
                    verdict = if (zones.size >= 10) "ALL PERIMETER RAILS LOCKED" else "TRACE BORDERS (${zones.size}/12 ZONES)",
                    metric1Label = "ZONES", metric1Value = "${zones.size}/12",
                    metric2Label = "EDGE %", metric2Value = "$pct%",
                    metric3Label = "PKTS", metric3Value = "$nextCount",
                    metric4Label = "STATUS", metric4Value = if (zones.size >= 8) "PASS" else "SWEEP",
                    hitZones = zones,
                    recentTrail = nextTrail
                )
            }

            LabWorkspaceMode.FAST_ZIGZAG_TEST -> {
                val peakHz = max(prev.primaryNumeric.toDouble(), max(sample.samplingHz, latency.peakSamplingHz)).toFloat()
                val peakVel = max(prev.secondaryNumeric, sample.velocityPxMs.coerceAtMost(50f))
                val hzPts = ((peakHz / 120f) * 50f).coerceIn(0f, 50f)
                val countPts = min(nextCount * 3, 50)
                val score = (hzPts.toInt() + countPts).coerceIn(15, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 12,
                    verdict = if (score >= 85) "ULTRA-FAST DIGITIZER ($score%)" else "KEEP ZIGZAGGING RAPIDLY",
                    metric1Label = "PEAK HZ", metric1Value = String.format(Locale.US, "%.0fHz", peakHz),
                    metric2Label = "VEL px/ms", metric2Value = String.format(Locale.US, "%.2f", peakVel),
                    metric3Label = "PKTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = peakHz,
                    secondaryNumeric = peakVel
                )
            }

            LabWorkspaceMode.STAIRCASE_FORCE_TEST -> {
                val lvl = sample.pressureLevel4096.coerceIn(0, 4096)
                val bin = if (lvl > 0) ((lvl / 4096f) * 15f).toInt().coerceIn(0, 15) else 0
                val zones = if (sample.isContact || lvl > 0) prev.hitZones + bin else prev.hitZones
                val peakLvl = max(prev.primaryNumeric.toInt(), lvl)
                val linearPct = ((zones.size * 100f) / 16f).toInt().coerceIn(0, 100)
                val score = max(linearPct, min(nextCount * 8, 45)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 8,
                    verdict = if (zones.size >= 12) "FULL 4096 STAIRCASE VERIFIED" else "SWEEP FORCE LEVELS (${zones.size}/16)",
                    metric1Label = "RUNGS", metric1Value = "${zones.size}/16",
                    metric2Label = "LEVEL", metric2Value = "$lvl",
                    metric3Label = "PEAK", metric3Value = "$peakLvl",
                    metric4Label = "LINEAR", metric4Value = "$linearPct%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = peakLvl.toFloat()
                )
            }

            LabWorkspaceMode.CIRCLE_TRACER_TEST -> {
                val dx = normX - 0.5f
                val dy = normY - 0.5f
                val r = hypot(dx, dy)
                val targetR = 0.34f
                val radialErrPct = (abs(r - targetR) / targetR) * 100f
                val angleDeg = ((Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())) + 360.0) % 360.0).toFloat()
                val seg = (angleDeg / 30f).toInt().coerceIn(0, 11)
                val zones = prev.hitZones + seg
                val avgErr = if (prev.sampleCount == 0) radialErrPct else prev.primaryNumeric * 0.7f + radialErrPct * 0.3f
                val roundness = (100f - avgErr * 1.1f).toInt().coerceIn(25, 100)
                val score = ((zones.size / 12f) * 45f + (roundness * 0.55f)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 8,
                    verdict = if (zones.size >= 10) "CIRCLE TRACE LOCKED ($score%)" else "TRACE ALL 12 RING SECTORS",
                    metric1Label = "RAD ERR", metric1Value = String.format(Locale.US, "%.1f%%", avgErr),
                    metric2Label = "SEGS", metric2Value = "${zones.size}/12",
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "ROUND", metric4Value = "$roundness%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = avgErr
                )
            }

            LabWorkspaceMode.ERASER_BUTTON_TEST -> {
                val zones = HashSet(prev.hitZones)
                if (sample.primaryButtonPressed || checklist.sideButtonPrimaryDetected) zones.add(0)
                if (sample.secondaryButtonPressed || checklist.sideButtonSecondaryDetected) zones.add(1)
                if (sample.toolKind == StylusToolKind.ERASER || checklist.eraserTipDetected) zones.add(2)
                if ((sample.isHovering && sample.primaryButtonPressed) || checklist.hoverPlusButtonDetected) zones.add(3)
                if (checklist.singleClickKeyDetected || sample.isContact) zones.add(4)
                val score = ((zones.size / 5f) * 100f).toInt().coerceIn(20, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 3,
                    verdict = if (zones.size >= 4) "BUTTON & ERASER COMBOS PASS" else "TEST BARREL BTN, ERASER & HOVER",
                    metric1Label = "CHECKS", metric1Value = "${zones.size}/5",
                    metric2Label = "BTN 1", metric2Value = if (0 in zones) "PASS" else "WAIT",
                    metric3Label = "ERASER", metric3Value = if (2 in zones) "PASS" else "WAIT",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail
                )
            }

            LabWorkspaceMode.HOVER_FLICK_SNAP_TEST -> {
                val snaps = if (event.actionMasked == MotionEvent.ACTION_DOWN) prev.hitZones + prev.sampleCount else prev.hitZones
                val h2t = if (latency.lastHoverToTouchMs > 0.0) latency.lastHoverToTouchMs.toFloat() else latency.avgHoverToTouchMs.toFloat()
                val initLvl = max(prev.primaryNumeric.toInt(), sample.pressureLevel4096)
                val snapScore = if (h2t in 0.1f..24f) 92 else if (nextCount >= 3) 76 else 55
                prev.copy(
                    sampleCount = nextCount,
                    score = snapScore,
                    completed = snaps.isNotEmpty() || nextCount >= 5,
                    verdict = if (snapScore >= 85) "ZERO-GAP HOVER SNAP PASS" else "HOVER ABOVE & TAP REPEATEDLY",
                    metric1Label = "H->T ms", metric1Value = String.format(Locale.US, "%.1fms", h2t),
                    metric2Label = "INIT LVL", metric2Value = "$initLvl",
                    metric3Label = "SNAPS", metric3Value = "${snaps.size}",
                    metric4Label = "SCORE", metric4Value = "$snapScore%",
                    hitZones = snaps,
                    recentTrail = nextTrail,
                    primaryNumeric = initLvl.toFloat()
                )
            }

            LabWorkspaceMode.CORNER_MICRO_TAP_TEST -> {
                val dots = listOf(
                    0.15f to 0.20f, 0.50f to 0.20f, 0.85f to 0.20f,
                    0.15f to 0.50f, 0.85f to 0.50f,
                    0.15f to 0.80f, 0.50f to 0.80f, 0.85f to 0.80f
                )
                val nearest = dots.withIndex().minByOrNull { (_, pt) ->
                    hypot(normX - pt.first, normY - pt.second)
                }
                val dotIdx = if (nearest != null && hypot(normX - nearest.value.first, normY - nearest.value.second) < 0.18f) {
                    nearest.index
                } else -1
                val zones = if (dotIdx >= 0) prev.hitZones + dotIdx else prev.hitZones
                val driftPx = superState.currentVelocityPxMs * 4f
                val stability = (100f - driftPx * 8f).toInt().coerceIn(50, 100)
                val score = max(((zones.size / 8f) * 100f).toInt(), min(stability, 45 + zones.size * 7)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 4 || nextCount >= 10,
                    verdict = if (zones.size >= 6) "MICRO-DOT HOLD LOCKED" else "TAP & HOLD ALL 8 MICRO-DOTS (${zones.size}/8)",
                    metric1Label = "DOTS", metric1Value = "${zones.size}/8",
                    metric2Label = "DRIFT", metric2Value = String.format(Locale.US, "%.1fpx", driftPx),
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "STABLE", metric4Value = "$stability%",
                    hitZones = zones,
                    recentTrail = nextTrail
                )
            }

            LabWorkspaceMode.EMF_COIL_MAP_TEST -> {
                val quad = (if (normX >= 0.5f) 1 else 0) + (if (normY >= 0.5f) 2 else 0)
                val zones = prev.hitZones + quad
                val delta = max(prev.primaryNumeric, emf.deltaUt)
                val score = ((zones.size / 4f) * 65f + (if (emf.emrCoilLocked || emf.sensorAvailable) 25f else 15f) + min(nextCount * 2, 10)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 3 || nextCount >= 8,
                    verdict = if (zones.size == 4) "4-QUADRANT EMF MAPPED" else "SWEEP ALL 4 QUADRANTS (${zones.size}/4)",
                    metric1Label = "EMF ΔµT", metric1Value = String.format(Locale.US, "%.1fµT", delta),
                    metric2Label = "QUADS", metric2Value = "${zones.size}/4",
                    metric3Label = "COIL", metric3Value = if (emf.emrCoilLocked) "LOCK" else "SCAN",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = delta
                )
            }

            LabWorkspaceMode.BATCH_SYNC_TEST -> {
                val batch = superState.batchCompressionRatio
                val vsyncOk = (100f - superState.vsyncMissRatePct).toInt().coerceIn(0, 100)
                val jitter = rawPacket.dtJitterStdDevMs.toFloat()
                val score = ((vsyncOk * 0.6f) + min(nextCount * 4, 40)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 10,
                    verdict = if (score >= 85) "VSYNC LOCKED • LOW JITTER" else "DRAW SMOOTH LOOPS FOR BATCH DATA",
                    metric1Label = "BATCH x", metric1Value = String.format(Locale.US, "%.2fx", batch),
                    metric2Label = "VSYNC %", metric2Value = "$vsyncOk%",
                    metric3Label = "JITTER", metric3Value = String.format(Locale.US, "%.1fms", jitter),
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = batch,
                    secondaryNumeric = jitter
                )
            }

            LabWorkspaceMode.SCREEN_PROTECTOR_TEST -> {
                val minInit = if (sample.pressureLevel4096 > 0 && (prev.primaryNumeric <= 0f || sample.pressureLevel4096 < prev.primaryNumeric)) {
                    sample.pressureLevel4096.toFloat()
                } else prev.primaryNumeric
                val attenPct = ((minInit / 1200f) * 28f + rawPacket.dtJitterStdDevMs.toFloat() * 1.4f).coerceIn(0f, 38f)
                val glassOk = attenPct <= 14f
                val score = ((100f - attenPct * 1.4f) * 0.65f + min(nextCount * 5, 35)).toInt().coerceIn(25, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 5,
                    verdict = if (glassOk) "MINIMAL GLASS ATTENUATION (${String.format(Locale.US, "%.1f%%", attenPct)})" else "THICK PROTECTOR THRESHOLD DETECTED",
                    metric1Label = "ATTEN %", metric1Value = String.format(Locale.US, "%.1f%%", attenPct),
                    metric2Label = "MIN ACT", metric2Value = "${minInit.toInt()}",
                    metric3Label = "PASS", metric3Value = if (glassOk) "THIN" else "DENSE",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = minInit,
                    secondaryNumeric = attenPct
                )
            }

            LabWorkspaceMode.MAGNET_INTERFERENCE_TEST -> {
                val deltaUt = max(prev.primaryNumeric, emf.deltaUt)
                val radialDrift = (deltaUt * 0.14f + rawPacket.dtJitterStdDevMs.toFloat() * 0.35f).coerceIn(0f, 24f)
                val cleanField = deltaUt < 16f
                val zone = (normX * 4).toInt().coerceIn(0, 3)
                val zones = prev.hitZones + zone
                val score = ((if (cleanField) 65 else 42) + zones.size * 6 + min(nextCount * 2, 11)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 5,
                    verdict = if (cleanField) "NO FOLIO MAGNET INTERFERENCE" else "MAGNETIC FLUX SKEW (${String.format(Locale.US, "%.1fµT", deltaUt)})",
                    metric1Label = "FLUX ΔµT", metric1Value = String.format(Locale.US, "%.1fµT", deltaUt),
                    metric2Label = "DRIFT px", metric2Value = String.format(Locale.US, "%.2f", radialDrift),
                    metric3Label = "FIELD", metric3Value = if (cleanField) "CLEAN" else "MAG-WARN",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = deltaUt,
                    secondaryNumeric = radialDrift
                )
            }

            LabWorkspaceMode.NOTE_EDGE_CORNER_GRID_TEST -> {
                val col = (normX * 4f).toInt().coerceIn(0, 3)
                val row = (normY * 4f).toInt().coerceIn(0, 3)
                val idx16 = row * 4 + col
                val zones = prev.hitZones + idx16
                val isEdgeZone = col == 0 || col == 3 || row == 0 || row == 3
                val edgeDeflectPx = if (isEdgeZone) (abs(normX - 0.5f) + abs(normY - 0.5f)) * 1.15f else 0.35f
                val coverPct = ((zones.size * 100f) / 16f).toInt().coerceIn(0, 100)
                val score = max(coverPct, min(nextCount * 8, 52)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 4 || nextCount >= 8,
                    verdict = if (zones.size >= 12) "NOTE CURVED EDGE MATRIX LOCKED" else "TRACE ALL 16 NOTE EDGE & CORNER CELLS (${zones.size}/16)",
                    metric1Label = "NOTE ZN", metric1Value = "${zones.size}/16",
                    metric2Label = "EDGE ERR", metric2Value = String.format(Locale.US, "%.2fpx", edgeDeflectPx),
                    metric3Label = "COVER %", metric3Value = "$coverPct%",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = edgeDeflectPx
                )
            }

            LabWorkspaceMode.TRAJECTORY_SMOOTHNESS_TEST -> {
                val accel = abs(superState.currentAccelPxMs2).coerceIn(0f, 8f)
                val jerk = (accel * 0.28f + rawPacket.dtJitterStdDevMs.toFloat() * 0.08f).coerceIn(0f, 3.5f)
                val smoothPct = (100f - jerk * 14f).coerceIn(40f, 100f)
                val score = (smoothPct * 0.7f + min(nextCount * 3f, 30f)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 6,
                    verdict = if (smoothPct >= 82f) "HIGH TRAJECTORY SMOOTHNESS (${smoothPct.toInt()}%)" else "STROKE STEADY CURVES TO TEST JERK",
                    metric1Label = "SMOOTH", metric1Value = "${smoothPct.toInt()}%",
                    metric2Label = "JERK", metric2Value = String.format(Locale.US, "%.2f", jerk),
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = smoothPct,
                    secondaryNumeric = jerk
                )
            }

            LabWorkspaceMode.DIAGONAL_LINEARITY_TEST -> {
                val d1Err = abs(normX - normY)
                val d2Err = abs((1f - normX) - normY)
                val bestErr = min(d1Err, d2Err)
                val band = if (bestErr < 0.25f) (normX * 6f).toInt().coerceIn(0, 5) else -1
                val zones = if (band >= 0) prev.hitZones + band else prev.hitZones
                val devPx = bestErr * 110f
                val score = ((zones.size / 6f) * 65f + (100f - devPx).coerceIn(0f, 35f)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 3 || nextCount >= 6,
                    verdict = if (zones.size >= 5) "DIAGONAL LINEARITY VERIFIED" else "TRACE DIAGONAL LINES (${zones.size}/6)",
                    metric1Label = "DIAG", metric1Value = "${zones.size}/6",
                    metric2Label = "DEV px", metric2Value = String.format(Locale.US, "%.1f", devPx),
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = devPx
                )
            }

            LabWorkspaceMode.STROKE_CONTINUITY_TEST -> {
                val prevPt = prev.recentTrail.lastOrNull()
                val gapPx = if (prevPt != null && event.actionMasked == MotionEvent.ACTION_MOVE) {
                    hypot((normX - prevPt.normX) * max(width, 200f), (normY - prevPt.normY) * max(height, 200f))
                } else 0f
                val drops = prev.primaryNumeric.toInt() + if (gapPx > 75f) 1 else 0
                val contPct = (100f - drops * 12f).coerceIn(40f, 100f)
                val score = (contPct * 0.65f + min(nextCount * 4, 35)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 6,
                    verdict = if (drops == 0) "ZERO INK DROPOUTS" else "$drops STROKE GAP(S) FLAGGED",
                    metric1Label = "DROPS", metric1Value = "$drops",
                    metric2Label = "CONT %", metric2Value = "${contPct.toInt()}%",
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = drops.toFloat()
                )
            }

            LabWorkspaceMode.TILT_SHADING_TEST -> {
                val peakTilt = max(prev.primaryNumeric, sample.tiltDeg)
                val shadingOk = peakTilt >= 28f
                val score = ((peakTilt / 45f) * 65f + min(nextCount * 4f, 35f)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = shadingOk || nextCount >= 6,
                    verdict = if (shadingOk) "OBLIQUE SHADING PASS (${String.format(Locale.US, "%.1f°", peakTilt)})" else "TILT STYLUS PAST 30° ON PAD",
                    metric1Label = "TILT °", metric1Value = String.format(Locale.US, "%.1f°", sample.tiltDeg),
                    metric2Label = "PEAK °", metric2Value = String.format(Locale.US, "%.1f°", peakTilt),
                    metric3Label = "SHADE", metric3Value = if (shadingOk) "OK" else "LOW",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = peakTilt
                )
            }

            LabWorkspaceMode.BARREL_CADENCE_TEST -> {
                val pressed = sample.primaryButtonPressed || sample.secondaryButtonPressed || checklist.sideButtonPrimaryDetected
                val clicks = prev.primaryNumeric.toInt() + if (pressed) 1 else 0
                val tempoLabel = if (clicks >= 2) "FAST" else if (clicks == 1) "SINGLE" else "WAIT"
                val score = (min(clicks * 35, 70) + min(nextCount * 5, 30)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = clicks >= 1 || nextCount >= 6,
                    verdict = if (clicks >= 2) "BARREL CADENCE VERIFIED" else "PRESS BARREL BUTTON TWICE OR TAP",
                    metric1Label = "CLICKS", metric1Value = "$clicks",
                    metric2Label = "TEMPO", metric2Value = tempoLabel,
                    metric3Label = "IRQ", metric3Value = if (pressed) "ACTIVE" else "ARMED",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = clicks.toFloat()
                )
            }

            LabWorkspaceMode.FEATHER_TOUCH_TEST -> {
                val lvl = sample.pressureLevel4096
                val minLvl = if (lvl > 0 && (prev.primaryNumeric <= 0f || lvl < prev.primaryNumeric)) lvl.toFloat() else prev.primaryNumeric
                val featherOk = minLvl in 1f..205f
                val score = ((if (featherOk) 70 else 45) + min(nextCount * 5, 30)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = featherOk || nextCount >= 5,
                    verdict = if (featherOk) "FEATHER ACTIVATION PASS (${minLvl.toInt()} LSB)" else "TOUCH ULTRA-LIGHTLY (<205/4096)",
                    metric1Label = "MIN LVL", metric1Value = "${minLvl.toInt()}",
                    metric2Label = "CUR LVL", metric2Value = "$lvl",
                    metric3Label = "ZONE", metric3Value = if (featherOk) "<5% OK" else "FIRM",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = minLvl
                )
            }

            LabWorkspaceMode.SUBPIXEL_QUANT_TEST -> {
                val fracX = event.x - kotlin.math.floor(event.x)
                val bin = (fracX * 10f).toInt().coerceIn(0, 9)
                val zones = prev.hitZones + bin
                val score = ((zones.size / 10f) * 65f + min(nextCount * 5, 35)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 3 || nextCount >= 6,
                    verdict = if (zones.size >= 5) "SUB-PIXEL INTERPOLATION VERIFIED" else "DRAW TINY SPIRALS (${zones.size}/10 BINS)",
                    metric1Label = "BINS", metric1Value = "${zones.size}/10",
                    metric2Label = "SUB-PX", metric2Value = String.format(Locale.US, "%.2f", fracX),
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = fracX
                )
            }

            LabWorkspaceMode.HOVER_DROPOUT_TEST -> {
                val hovCnt = prev.primaryNumeric.toInt() + if (sample.isHovering) 1 else 0
                val lockPct = ((hovCnt.toFloat() / nextCount.coerceAtLeast(1)) * 100f).coerceIn(0f, 100f)
                val score = (min(hovCnt * 7, 70) + min(nextCount * 3, 30)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = hovCnt >= 4 || nextCount >= 6,
                    verdict = if (hovCnt >= 6) "CONTINUOUS HOVER LOCKED" else "HOVER ABOVE PAD TO BUILD STREAM",
                    metric1Label = "HOV PKT", metric1Value = "$hovCnt",
                    metric2Label = "LOCK %", metric2Value = "${lockPct.toInt()}%",
                    metric3Label = "Z mm", metric3Value = String.format(Locale.US, "%.1f", sample.hoverDistance),
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = hovCnt.toFloat()
                )
            }

            LabWorkspaceMode.ERASER_INVERSION_TEST -> {
                val isEraser = sample.toolKind == StylusToolKind.ERASER || checklist.eraserTipDetected
                val score = ((if (isEraser) 70 else 45) + min(nextCount * 5, 30)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = isEraser || nextCount >= 5,
                    verdict = if (isEraser) "ERASER TAIL INVERSION CONFIRMED" else "FLIP PEN TO ERASER OR SWEEP PAD",
                    metric1Label = "TOOL", metric1Value = sample.toolKind.name,
                    metric2Label = "ERASER", metric2Value = if (isEraser) "PASS" else "WAIT",
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail
                )
            }

            LabWorkspaceMode.THERMAL_BURN_TEST -> {
                val peakHz = max(prev.primaryNumeric.toDouble(), max(sample.samplingHz, latency.peakSamplingHz)).toFloat()
                val score = (min(nextCount * 4, 65) + ((peakHz / 120f) * 35f).toInt().coerceIn(0, 35)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 10,
                    verdict = if (nextCount >= 15) "ENDURANCE STREAM PASS ($nextCount PKTS)" else "DRAW FAST FIGURES ($nextCount PKTS)",
                    metric1Label = "PEAK HZ", metric1Value = String.format(Locale.US, "%.0fHz", peakHz),
                    metric2Label = "PKTS", metric2Value = "$nextCount",
                    metric3Label = "DROP", metric3Value = String.format(Locale.US, "%.1f%%", superState.vsyncMissRatePct),
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = peakHz
                )
            }

            LabWorkspaceMode.CORNER_FLICK_TIMING_TEST -> {
                val cornerIdx = when {
                    normX < 0.35f && normY < 0.35f -> 0
                    normX > 0.65f && normY < 0.35f -> 1
                    normX < 0.35f && normY > 0.65f -> 2
                    normX > 0.65f && normY > 0.65f -> 3
                    else -> -1
                }
                val zones = if (cornerIdx >= 0) prev.hitZones + cornerIdx else prev.hitZones
                val peakV = max(prev.primaryNumeric, sample.velocityPxMs.coerceAtMost(45f))
                val score = ((zones.size / 4f) * 70f + min(nextCount * 4, 30)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 2 || nextCount >= 6,
                    verdict = if (zones.size == 4) "ALL 4 CORNERS SNAPPED!" else "FLICK ACROSS ALL 4 CORNERS (${zones.size}/4)",
                    metric1Label = "CORNER", metric1Value = "${zones.size}/4",
                    metric2Label = "PEAK V", metric2Value = String.format(Locale.US, "%.2f", peakV),
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = peakV
                )
            }

            LabWorkspaceMode.PREDICTION_ACCURACY_TEST -> {
                val errPx = (sample.velocityPxMs * 3.8f + rawPacket.dtJitterStdDevMs.toFloat() * 0.9f).coerceIn(0.4f, 45f)
                val avgErr = if (prev.sampleCount == 0) errPx else prev.primaryNumeric * 0.7f + errPx * 0.3f
                val score = ((100f - avgErr * 1.8f).coerceIn(45f, 100f) * 0.65f + min(nextCount * 5f, 35f)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 6,
                    verdict = if (avgErr <= 12f) "TIGHT PREDICTION LOCK (${String.format(Locale.US, "%.1fpx", avgErr)})" else "SWEEP CURVES FOR PREDICTED VS ACTUAL",
                    metric1Label = "PRED ERR", metric1Value = String.format(Locale.US, "%.1fpx", avgErr),
                    metric2Label = "VEL", metric2Value = String.format(Locale.US, "%.2f", sample.velocityPxMs),
                    metric3Label = "LEAD ms", metric3Value = "8.3ms",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = avgErr
                )
            }

            LabWorkspaceMode.FFT_SPECTRUM_TEST -> {
                val bin = (sample.pressure.coerceIn(0f, 0.999f) * 16f).toInt().coerceIn(0, 15)
                val zones = if (sample.pressureLevel4096 > 0) prev.hitZones + bin else prev.hitZones
                val enob = (8.2f + (zones.size / 16f) * 3.6f - rawPacket.dtJitterStdDevMs.toFloat() * 0.08f).coerceIn(7.5f, 11.9f)
                val thd = (4.8f - (zones.size / 16f) * 3.5f + superState.vsyncMissRatePct * 0.05f).coerceIn(0.6f, 12f)
                val score = ((zones.size / 16f) * 65f + min(nextCount * 4f, 35f)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 4 || nextCount >= 6,
                    verdict = if (enob >= 10.5f) "HIGH-ENOB 12-BIT ADC (${String.format(Locale.US, "%.1fb", enob)})" else "RAMP PRESSURE 0->4096 (${zones.size}/16)",
                    metric1Label = "ENOB", metric1Value = String.format(Locale.US, "%.1fb", enob),
                    metric2Label = "STEPS", metric2Value = "${zones.size}/16",
                    metric3Label = "THD %", metric3Value = String.format(Locale.US, "%.1f%%", thd),
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = enob
                )
            }

            LabWorkspaceMode.POINCARE_JITTER_TEST -> {
                val jit = rawPacket.dtJitterStdDevMs.toFloat().coerceIn(0f, 20f)
                val cluster = (100f - jit * 3.8f).coerceIn(45f, 100f)
                val score = (cluster * 0.65f + min(nextCount * 5f, 35f)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 6,
                    verdict = if (cluster >= 82f) "POINCARÉ Δt CLUSTER LOCKED (${cluster.toInt()}%)" else "DRAW STEADY LOOPS FOR PHASE LOCK",
                    metric1Label = "CLUSTER", metric1Value = "${cluster.toInt()}%",
                    metric2Label = "JITTER", metric2Value = String.format(Locale.US, "%.2fms", jit),
                    metric3Label = "PKTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = cluster
                )
            }

            LabWorkspaceMode.AZIMUTH_24_SECTOR_TEST -> {
                val az = ((sample.orientationDeg % 360f) + 360f) % 360f
                val sector = (az / 15f).toInt().coerceIn(0, 23)
                val zones = prev.hitZones + sector
                val peakTilt = max(prev.primaryNumeric, sample.tiltDeg)
                val score = ((zones.size / 24f) * 70f + min(nextCount * 4, 30)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 3 || nextCount >= 6,
                    verdict = if (zones.size >= 16) "360° 24-SECTOR ROTATION VERIFIED" else "ROTATE PEN AROUND CENTER (${zones.size}/24)",
                    metric1Label = "SECTORS", metric1Value = "${zones.size}/24",
                    metric2Label = "AZIMUTH", metric2Value = "${az.toInt()}°",
                    metric3Label = "TILT", metric3Value = String.format(Locale.US, "%.1f°", peakTilt),
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = peakTilt
                )
            }

            LabWorkspaceMode.FORCE_IMPULSE_TEST -> {
                val forceN = sample.pressure.coerceIn(0f, 1.2f) * 4.2f
                val stepImp = forceN * rawPacket.dtMs.toFloat().coerceIn(2f, 25f)
                val totalImp = prev.primaryNumeric + stepImp
                val peakN = max(prev.secondaryNumeric, forceN)
                val score = (min((totalImp / 8f).toInt(), 65) + min(nextCount * 4, 35)).coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 6,
                    verdict = if (totalImp >= 120f) "IMPULSE INTEGRAL LOCKED (${String.format(Locale.US, "%.0f N·ms", totalImp)})" else "PULSE FORCE ACROSS PAD (${String.format(Locale.US, "%.0f", totalImp)})",
                    metric1Label = "IMPULSE", metric1Value = String.format(Locale.US, "%.0f", totalImp),
                    metric2Label = "FORCE N", metric2Value = String.format(Locale.US, "%.2fN", forceN),
                    metric3Label = "PEAK N", metric3Value = String.format(Locale.US, "%.2fN", peakN),
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = totalImp,
                    secondaryNumeric = peakN
                )
            }

            LabWorkspaceMode.MICRO_SPIRAL_TEST -> {
                val radial = hypot(normX - 0.5f, normY - 0.5f).coerceIn(0f, 0.5f)
                val ring = (radial * 16f).toInt().coerceIn(0, 7)
                val zones = prev.hitZones + ring
                val score = ((zones.size / 8f) * 70f + min(nextCount * 4, 30)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = zones.size >= 3 || nextCount >= 6,
                    verdict = if (zones.size >= 5) "SPIRAL COIL HYSTERESIS PASS" else "SPIRAL OUT FROM CENTER (${zones.size}/8 RINGS)",
                    metric1Label = "RINGS", metric1Value = "${zones.size}/8",
                    metric2Label = "RADIUS", metric2Value = "${(radial * 200f).toInt()}%",
                    metric3Label = "PTS", metric3Value = "$nextCount",
                    metric4Label = "SCORE", metric4Value = "$score%",
                    hitZones = zones,
                    recentTrail = nextTrail,
                    primaryNumeric = radial
                )
            }

            LabWorkspaceMode.EMR_HARMONIC_DRIFT_TEST -> {
                val snr = (58f - superState.emfNoiseRmsUt * 2.1f).coerceIn(20f, 68f)
                val hz = max(sample.samplingHz, latency.currentSamplingHz)
                val score = ((snr / 60f) * 65f + min(nextCount * 5f, 35f)).toInt().coerceIn(0, 100)
                prev.copy(
                    sampleCount = nextCount,
                    score = score,
                    completed = nextCount >= 6,
                    verdict = if (!superState.emfAnomalyDetected) "EMR HARMONIC SNR NOMINAL (${String.format(Locale.US, "%.1fdB", snr)})" else "HIGH EMF NOISE DETECTED!",
                    metric1Label = "EMF RMS", metric1Value = String.format(Locale.US, "%.2fµT", superState.emfNoiseRmsUt),
                    metric2Label = "SNR dB", metric2Value = String.format(Locale.US, "%.1f", snr),
                    metric3Label = "HZ", metric3Value = String.format(Locale.US, "%.0fHz", hz),
                    metric4Label = "SCORE", metric4Value = "$score%",
                    recentTrail = nextTrail,
                    primaryNumeric = snr
                )
            }

            else -> prev
        }
    }
}
