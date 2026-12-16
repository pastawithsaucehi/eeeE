package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AirActionChecklistState
import com.example.data.model.AirGestureVectorState
import com.example.data.model.BluetoothSPenStatus
import com.example.data.model.EmfTelemetrySnapshot
import com.example.data.model.GyroSamplePoint
import com.example.data.model.HaymanTelemetryState
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.KeyButtonEventLog
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.RawMotionPacket
import com.example.data.model.StylusTelemetrySample
import com.example.data.model.StylusToolKind
import com.example.data.model.SuperComplexTelemetryState
import com.example.data.model.UiLayoutStyle
import com.example.ui.components.AirBtHorizonAndSignalMatrix
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ComplexEngineerFooterStrip
import com.example.ui.components.GyroMultiAxisOscilloscope
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.components.SuperComplexCommandBanner
import com.example.ui.components.modePanelAccentColor
import com.example.ui.components.modePanelShape
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AirBluetoothScreen(
    currentSample: StylusTelemetrySample,
    airChecklist: AirActionChecklistState,
    buttonLogs: List<KeyButtonEventLog>,
    bluetoothStatus: BluetoothSPenStatus,
    deviceProfile: NoteDeviceProfile,
    imuSnapshot: ImuMotionSnapshot,
    gyroHistory: List<GyroSamplePoint>,
    note8ModeEnabled: Boolean,
    ipadStylusModeEnabled: Boolean = false,
    complexTestingEnabled: Boolean,
    superComplexModeEnabled: Boolean,
    haymanModeEnabled: Boolean,
    calibrationModeEnabled: Boolean,
    uiLayoutStyle: UiLayoutStyle,
    emfSnapshot: EmfTelemetrySnapshot,
    rawMotionPacket: RawMotionPacket,
    superComplexState: SuperComplexTelemetryState,
    haymanState: HaymanTelemetryState,
    onMotionEvent: (MotionEvent) -> Unit,
    onRefreshBluetooth: () -> Unit,
    onToggleBleScan: () -> Unit,
    onClearButtonLogs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAirValidator: () -> Unit = {},
    airGestureState: AirGestureVectorState = AirGestureVectorState(),
    onAirGestureMotionEvent: (Float, Float, MotionEvent) -> Unit = { _, _, _ -> },
    onResetAirGesture: () -> Unit = {},
    onRunHidPing: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshBluetooth()
    }

    val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    val compactHud = uiLayoutStyle == UiLayoutStyle.COMPACT_HUD
    val engineerSplit = uiLayoutStyle == UiLayoutStyle.ENGINEER_SPLIT
    val isAdvancedMode = complexTestingEnabled || superComplexModeEnabled || haymanModeEnabled || calibrationModeEnabled
    val panelShape = modePanelShape(complexTestingEnabled, superComplexModeEnabled, haymanModeEnabled, calibrationModeEnabled)
    val panelAccent = modePanelAccentColor(
        complexTestingEnabled = complexTestingEnabled,
        superComplexModeEnabled = superComplexModeEnabled,
        haymanModeEnabled = haymanModeEnabled,
        primary = MaterialTheme.colorScheme.primary,
        secondary = MaterialTheme.colorScheme.secondary,
        tertiary = MaterialTheme.colorScheme.tertiary,
        error = MaterialTheme.colorScheme.error,
        outline = MaterialTheme.colorScheme.outline,
        calibrationModeEnabled = calibrationModeEnabled
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (compactHud) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactHud) 8.dp else 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bluetooth, Air Actions & Buttons",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            )
            if (haymanModeEnabled) {
                StatusBadge(
                    text = if (haymanState.legacyAndroid8To11Mode) "HAYMAN 8–11" else "HAYMAN",
                    color = MaterialTheme.colorScheme.error,
                    compact = isAdvancedMode
                )
            } else if (superComplexModeEnabled) {
                StatusBadge(text = "SUPER", color = MaterialTheme.colorScheme.tertiary, compact = isAdvancedMode)
            } else if (calibrationModeEnabled) {
                StatusBadge(text = "CAL PRO", color = com.example.ui.theme.VioletTilt, compact = isAdvancedMode)
            } else if (complexTestingEnabled) {
                StatusBadge(text = "COMPLEX", color = MaterialTheme.colorScheme.secondary, compact = isAdvancedMode)
            }
        }
        if (!compactHud && !isAdvancedMode) {
            Text(
                text = "Validate S Pen side button, eraser tip, remote BLE Air Actions key dispatch, and paired HID status.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedButton(
            onClick = onOpenAirValidator,
            shape = panelShape,
            border = BorderStroke(1.2.dp, panelAccent.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("air_bt_open_validator_button")
        ) {
            Icon(Icons.Filled.BluetoothSearching, contentDescription = "Open Air Actions and button validator", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open Air Actions & BT Click Validator")
        }

        if (superComplexModeEnabled) {
            SuperComplexCommandBanner(
                state = superComplexState,
                emfSnapshot = emfSnapshot,
                imuSnapshot = imuSnapshot,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("air_bt_super_banner")
            )
        } else if (complexTestingEnabled || engineerSplit || haymanModeEnabled) {
            ComplexEngineerFooterStrip(
                emfSnapshot = emfSnapshot,
                imuSnapshot = imuSnapshot,
                rawPacket = rawMotionPacket,
                modifier = Modifier.testTag("air_bt_complex_banner")
            )
        }

        if (isAdvancedMode) {
            ModeTelemetryMatrixRow(
                cells = listOf(
                    CockpitCellData("BTN MASK", rawMotionPacket.buttonStateHex, MaterialTheme.colorScheme.primary),
                    CockpitCellData("SRC HEX", rawMotionPacket.sourceHex, MaterialTheme.colorScheme.secondary),
                    CockpitCellData(
                        "EMR COIL",
                        if (emfSnapshot.emrCoilLocked) "LOCK" else "SCAN",
                        if (emfSnapshot.emrCoilLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                    ),
                    CockpitCellData(
                        "YAW/PITCH",
                        String.format(Locale.US, "%.0f°/%.0f°", imuSnapshot.yawDeg, imuSnapshot.pitchDeg),
                        panelAccent
                    )
                ),
                accentColor = panelAccent,
                shape = panelShape,
                modifier = Modifier.testTag("air_bt_mode_telemetry_matrix")
            )

            AirBtHorizonAndSignalMatrix(
                imu = imuSnapshot,
                rawPacket = rawMotionPacket,
                emfSnapshot = emfSnapshot,
                superComplexState = superComplexState,
                sample = currentSample,
                superComplexModeEnabled = superComplexModeEnabled,
                modifier = Modifier.testTag("air_bt_horizon_matrix")
            )
        }

        // Interactive Air Gesture Direction Vector Pad + Combo Trainer RIGHT ABOVE THE FOLD
        var gPadW by remember { mutableFloatStateOf(0f) }
        var gPadH by remember { mutableFloatStateOf(0f) }
        val primaryCol = MaterialTheme.colorScheme.primary
        val secondaryCol = MaterialTheme.colorScheme.secondary
        Surface(
            shape = panelShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.4.dp, VioletTilt.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("air_bt_gesture_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            text = "Air Gesture Direction Trainer",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Vector: ${airGestureState.detectedGesture} (${String.format(Locale.US, "%.0f°", airGestureState.vectorAngleDeg)})",
                            style = MonoMetricStyle.copy(fontSize = 11.sp),
                            color = VioletTilt
                        )
                    }
                    StatusBadge(
                        text = "${airGestureState.validatedDirs.size}/5 DIRS",
                        color = if (airGestureState.validatedDirs.size >= 4) secondaryCol else primaryCol,
                        compact = true
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(MaterialTheme.colorScheme.background, panelShape)
                        .onSizeChanged { sz ->
                            gPadW = sz.width.toFloat()
                            gPadH = sz.height.toFloat()
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawLine(
                            color = primaryCol.copy(alpha = 0.16f),
                            start = Offset(0f, h / 2f),
                            end = Offset(w, h / 2f),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = primaryCol.copy(alpha = 0.16f),
                            start = Offset(w / 2f, 0f),
                            end = Offset(w / 2f, h),
                            strokeWidth = 1f
                        )
                        val pts = airGestureState.trailPoints
                        if (pts.size >= 2) {
                            val p = Path()
                            pts.forEachIndexed { idx, (nx, ny) ->
                                val px = nx * w
                                val py = ny * h
                                if (idx == 0) p.moveTo(px, py) else p.lineTo(px, py)
                            }
                            drawPath(
                                path = p,
                                color = VioletTilt,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val last = pts.last()
                            drawCircle(
                                color = secondaryCol,
                                radius = 5.dp.toPx(),
                                center = Offset(last.first * w, last.second * h)
                            )
                        }
                    }
                    if (airGestureState.trailPoints.isEmpty()) {
                        Text(
                            text = "Swipe Up, Down, Left, Right, or Circle (Hold Button for Combo)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 12.dp)
                        )
                    }
                    RawStylusCaptureOverlay(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("air_bt_gesture_pad"),
                        onMotionEvent = { ev -> onAirGestureMotionEvent(gPadW, gPadH, ev) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("UP", "DOWN", "LEFT", "RIGHT", "CIRCLE").forEach { dir ->
                        val hit = airGestureState.validatedDirs.contains(dir)
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            color = if (hit) secondaryCol.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, if (hit) secondaryCol else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = dir,
                                    style = MonoMetricStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = if (hit) secondaryCol else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live HID & MotionEvent Bitmask Decoder + One-Tap BT Probe Ping RIGHT BELOW GESTURE TRAINER
        Surface(
            shape = panelShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("air_bt_hid_decoder_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HID Packet & Bitmask Decoder",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    StatusBadge(
                        text = "MASK ${rawMotionPacket.buttonStateHex}",
                        color = MaterialTheme.colorScheme.primary,
                        compact = true
                    )
                }

                val flags = listOf(
                    "BTN_PRI" to currentSample.primaryButtonPressed,
                    "BTN_SEC" to currentSample.secondaryButtonPressed,
                    "ERASER" to (currentSample.toolKind == StylusToolKind.ERASER),
                    "HOVER" to currentSample.isHovering,
                    "CONTACT" to currentSample.isContact,
                    "BLE_LINK" to bluetoothStatus.bluetoothEnabled
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    flags.forEach { (label, active) ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                        ) {
                            Text(
                                text = if (active) "$label:1" else "$label:0",
                                style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = if (active) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onRunHidPing,
                        shape = panelShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("air_bt_hid_ping_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Run HID probe ping",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Run BT/HID Ping", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onResetAirGesture,
                        shape = panelShape,
                        modifier = Modifier.testTag("air_bt_gesture_reset_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset gesture pad", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset Pad", maxLines = 1)
                    }
                }

                if (airGestureState.hidPingCount > 0) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Ping #%d: %s (%.2f ms)",
                            airGestureState.hidPingCount,
                            airGestureState.lastHidPingStatus,
                            airGestureState.lastHidPingMs
                        ),
                        style = MonoMetricStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Interactive Hover + Side Button Validation Pad
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    when {
                        compactHud -> 82.dp
                        isAdvancedMode -> 86.dp
                        else -> 98.dp
                    }
                ),
            shape = panelShape,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                width = when {
                    currentSample.primaryButtonPressed || currentSample.secondaryButtonPressed -> 2.dp
                    isAdvancedMode -> 1.6.dp
                    else -> 1.dp
                },
                color = when {
                    currentSample.primaryButtonPressed || currentSample.secondaryButtonPressed -> MaterialTheme.colorScheme.tertiary
                    isAdvancedMode -> panelAccent.copy(alpha = 0.85f)
                    else -> MaterialTheme.colorScheme.outline
                }
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (currentSample.primaryButtonPressed) "PRIMARY SIDE BUTTON HELD"
                        else if (currentSample.secondaryButtonPressed) "SECONDARY BUTTON HELD"
                        else "Hover or Tap Here While Pressing S Pen Side Button",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (currentSample.primaryButtonPressed || currentSample.secondaryButtonPressed)
                            MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                    if (!compactHud) {
                        Text(
                            text = if (isAdvancedMode) {
                                "BtnMask: ${rawMotionPacket.buttonStateHex} • Src: ${rawMotionPacket.sourceHex} • EMR ${if (emfSnapshot.emrCoilLocked) "LOCK" else "IDLE"}"
                            } else {
                                "Also click S Pen remotely (Note 9–20) to capture Air Action KeyEvents"
                            },
                            style = if (isAdvancedMode) MonoMetricStyle.copy(fontSize = 11.sp) else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("button_validation_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        // Validation Checklist Card
        Surface(
            shape = panelShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isAdvancedMode) 1.5.dp else 1.dp,
                color = if (isAdvancedMode) panelAccent.copy(alpha = 0.72f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compactHud) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactHud) 6.dp else 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Input & Air Action Checklist",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    StatusBadge(
                        text = if (note8ModeEnabled) "EMR Only (Note 8 Mode)"
                        else if (ipadStylusModeEnabled) "iPad / Apple Pencil HID"
                        else if (deviceProfile.supportsAirActions) "Air Actions Capable"
                        else if (deviceProfile.supportsBleSPen) "BLE Click (Note 9)"
                        else "EMR Only (Note 8)",
                        color = if (ipadStylusModeEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        compact = true
                    )
                }

                ChecklistRow(
                    if (ipadStylusModeEnabled) "Active Stylus Barrel / Double-Tap" else "EMR Side Button Primary",
                    airChecklist.sideButtonPrimaryDetected
                )
                ChecklistRow(
                    if (ipadStylusModeEnabled) "Hover + Active Squeeze / Tilt" else "Hover + Side Button Combo",
                    airChecklist.hoverPlusButtonDetected
                )
                ChecklistRow(
                    if (ipadStylusModeEnabled) "Apple Pencil / USI Secondary Button" else "Secondary Button / Barrel",
                    airChecklist.sideButtonSecondaryDetected
                )
                ChecklistRow(
                    if (ipadStylusModeEnabled) "Double-Tap Eraser Switch (TOOL_TYPE_ERASER)" else "Stylus Eraser Tip (TOOL_TYPE_ERASER)",
                    airChecklist.eraserTipDetected
                )
                if (!note8ModeEnabled) {
                    ChecklistRow(
                        if (ipadStylusModeEnabled) "BLE HID Stylus Shortcut Key" else "Remote Single-Click KeyEvent",
                        airChecklist.singleClickKeyDetected
                    )
                    ChecklistRow(
                        if (ipadStylusModeEnabled) "BLE HID Double-Tap / Media Key" else "Remote Double-Click / Media KeyEvent",
                        airChecklist.doubleClickOrMediaDetected
                    )
                }
            }
        }

        // Super Complex HID & Signal Integrity Card
        if (superComplexModeEnabled) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("air_bt_super_card"),
                shape = panelShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, panelAccent.copy(alpha = 0.78f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.07f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Super Complex HID & Air-Motion Diagnostics",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                        StatusBadge(text = "${superComplexState.sensorMatrix.size} SENSORS", color = MaterialTheme.colorScheme.tertiary, compact = true)
                    }
                    StatKeyValueRow("Button / Source Hex", "${rawMotionPacket.buttonStateHex} • ${rawMotionPacket.sourceHex}")
                    StatKeyValueRow("EMR Coil Lock / Hover Z", "${if (emfSnapshot.emrCoilLocked) "LOCKED" else "SCANNING"} • ${String.format(Locale.US, "%.3f", emfSnapshot.emrHoverDistance)}")
                    StatKeyValueRow("Orientation (Y / P / R)", String.format(Locale.US, "%.1f° / %.1f° / %.1f°", imuSnapshot.yawDeg, imuSnapshot.pitchDeg, imuSnapshot.rollDeg))
                    StatKeyValueRow("EMF |B| / RMS σ", String.format(Locale.US, "%.1f µT • σ=%.2f µT", emfSnapshot.magnitudeUt, superComplexState.emfNoiseRmsUt))
                    StatKeyValueRow("VSync Miss / Batch", String.format(Locale.US, "%.1f%% • %.2fx", superComplexState.vsyncMissRatePct, superComplexState.batchCompressionRatio))
                }
            }
        }

        // Bluetooth & BLE S Pen Inspector Card
        Surface(
            shape = panelShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isAdvancedMode) 1.5.dp else 1.dp,
                color = if (isAdvancedMode) panelAccent.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (note8ModeEnabled) Icons.Filled.BluetoothDisabled else Icons.Filled.Bluetooth,
                            contentDescription = "Bluetooth S Pen status",
                            tint = if (note8ModeEnabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Bluetooth & BLE S Pen Link",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusBadge(
                        text = when {
                            note8ModeEnabled -> "BT OFF (NOTE 8)"
                            ipadStylusModeEnabled && bluetoothStatus.bluetoothEnabled -> "IPAD HID BT"
                            ipadStylusModeEnabled -> "IPAD PROFILE"
                            !bluetoothStatus.bluetoothSupported -> "NO BT"
                            !bluetoothStatus.permissionGranted -> "PERM NEEDED"
                            bluetoothStatus.bluetoothEnabled -> "BT ON"
                            else -> "BT OFF"
                        },
                        color = if (note8ModeEnabled) MaterialTheme.colorScheme.tertiary
                        else if (ipadStylusModeEnabled || (bluetoothStatus.bluetoothEnabled && bluetoothStatus.permissionGranted))
                            MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                        compact = true
                    )
                }

                Text(
                    text = bluetoothStatus.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (note8ModeEnabled) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note8_open_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "Open Settings", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Change Note 8 Mode in Settings")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (bluetoothStatus.needsRuntimePermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.BLUETOOTH_CONNECT,
                                            Manifest.permission.BLUETOOTH_SCAN
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("grant_bluetooth_button")
                            ) {
                                Text("Grant BT Permission")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRefreshBluetooth,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("refresh_bluetooth_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh Bluetooth", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Refresh BT")
                            }

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bluetoothStatus.bluetoothEnabled) {
                                Button(
                                    onClick = {
                                        if (!bluetoothStatus.permissionGranted) {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.BLUETOOTH_CONNECT,
                                                    Manifest.permission.BLUETOOTH_SCAN
                                                )
                                            )
                                        } else {
                                            onToggleBleScan()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ble_scan_button")
                                ) {
                                    Icon(Icons.Filled.BluetoothSearching, contentDescription = "Toggle BLE scan", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (bluetoothStatus.bleScanActive) "Stop Scan" else "Scan BLE")
                                }
                            }
                        }
                    }
                }

                if (bluetoothStatus.bondedStylusDevices.isNotEmpty()) {
                    Text(
                        text = "Bonded Devices (${bluetoothStatus.allBondedCount}):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    bluetoothStatus.bondedStylusDevices.take(6).forEach { dev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dev.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (dev.isLikelySPen) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                                Text(
                                    text = "${dev.address} • ${dev.transportType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (dev.isGattConnected) {
                                StatusBadge(text = "GATT LINK", color = MaterialTheme.colorScheme.secondary)
                            } else if (dev.isLikelySPen) {
                                StatusBadge(text = "S PEN", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                if (bluetoothStatus.discoveredDevices.isNotEmpty()) {
                    Text(
                        text = "Nearby BLE Advertisements:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    bluetoothStatus.discoveredDevices.take(5).forEach { dev ->
                        Text(
                            text = "• ${dev.name} [${dev.address}]",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Device 6-Axis IMU Monitor (Context for Air Actions stability)
        if (complexTestingEnabled || superComplexModeEnabled || haymanModeEnabled) {
            GyroMultiAxisOscilloscope(
                gyroHistory = gyroHistory,
                imu = imuSnapshot,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("air_bt_gyro_card")
            )
        } else if (imuSnapshot.sensorsAvailable) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Host Device 6-Axis IMU Telemetry", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = String.format(
                            Locale.US,
                            "Accel: X=%.2f  Y=%.2f  Z=%.2f m/s²",
                            imuSnapshot.accelX,
                            imuSnapshot.accelY,
                            imuSnapshot.accelZ
                        ),
                        style = MonoMetricStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Gyro:  X=%.2f  Y=%.2f  Z=%.2f rad/s",
                            imuSnapshot.gyroX,
                            imuSnapshot.gyroY,
                            imuSnapshot.gyroZ
                        ),
                        style = MonoMetricStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // KeyEvent & Button Event Log Stream
        Surface(
            shape = panelShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isAdvancedMode) 1.5.dp else 1.dp,
                color = if (isAdvancedMode) panelAccent.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Button & KeyEvent Stream (${buttonLogs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    OutlinedButton(
                        onClick = onClearButtonLogs,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("clear_button_logs")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear event stream", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", maxLines = 1)
                    }
                }

                if (buttonLogs.isEmpty()) {
                    Text(
                        text = "No button or Air Action KeyEvents captured yet. Press S Pen side button or remote click.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    buttonLogs.take(16).forEach { log ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${log.label} • ${log.action}",
                                        style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = timeFmt.format(Date(log.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${log.source} | ${log.details}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(label: String, detected: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (detected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (detected) "$label detected" else "$label pending",
                tint = if (detected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (detected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = if (detected) "PASS" else "WAIT",
            style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = if (detected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
