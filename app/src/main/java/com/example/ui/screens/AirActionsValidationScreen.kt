package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AirActionsValidatorState
import com.example.data.model.BluetoothSPenStatus
import com.example.data.model.ImuMotionSnapshot
import com.example.data.model.NoteDeviceProfile
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dedicated Air Actions & Bluetooth Button Click Validation Screen
 * for testing remote S Pen clicks, double-clicks, long holds, hover combos, and air gestures.
 */
@Composable
fun AirActionsValidationScreen(
    state: AirActionsValidatorState,
    currentSample: StylusTelemetrySample,
    bluetoothStatus: BluetoothSPenStatus,
    deviceProfile: NoteDeviceProfile,
    imuSnapshot: ImuMotionSnapshot,
    note8ModeEnabled: Boolean,
    ipadStylusModeEnabled: Boolean = false,
    onMotionEvent: (MotionEvent) -> Unit,
    onRefreshBluetooth: () -> Unit,
    onToggleBleScan: () -> Unit,
    onResetValidator: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshBluetooth()
    }
    val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    val scoreColor = when {
        state.validationScorePct >= 66 -> secondary
        state.validationScorePct > 0 -> primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("air_actions_validation_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Air Actions & BT Click Validator",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Test remote Bluetooth S Pen clicks, double-clicks, long holds, hover combos & directional Air gestures.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(
                text = "${state.validationScorePct}% PASS",
                color = scoreColor
            )
        }

        // 2. Hero Validation Status & Timing Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, scoreColor.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("air_validator_status_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                primary.copy(alpha = 0.08f),
                                MaterialTheme.colorScheme.surface,
                                VioletTilt.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LAST CAPTURED SIGNAL",
                            style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = state.lastPattern,
                            style = MonoMetricStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold),
                            color = scoreColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.lastKeyOrButtonLabel} • Dir: ${state.lastGestureDirection}",
                            style = MonoMetricStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusBadge(
                        text = when {
                            note8ModeEnabled -> "NOTE 8 EMR"
                            ipadStylusModeEnabled -> "IPAD HID"
                            deviceProfile.supportsAirActions -> "BLE AIR"
                            else -> "KEY + BTN"
                        },
                        color = VioletTilt
                    )
                }

                LinearProgressIndicator(
                    progress = { (state.validationScorePct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = scoreColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("REMOTE CLKS", "${state.totalRemoteClicks}", primary),
                        CockpitCellData("BARREL EVTS", "${state.totalButtonEvents}", secondary),
                        CockpitCellData("DBL GAP", "${state.lastDoubleClickGapMs}ms", tertiary),
                        CockpitCellData("HOLD TIME", "${state.lastHoldDurationMs}ms", VioletTilt)
                    ),
                    accentColor = primary,
                    shape = RoundedCornerShape(6.dp)
                )
            }
        }

        // 3. Interactive Remote Hover, Barrel Click & Air Gesture Capture Pad
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                width = if (currentSample.primaryButtonPressed || currentSample.secondaryButtonPressed) 2.dp else 1.5.dp,
                color = if (currentSample.primaryButtonPressed || currentSample.secondaryButtonPressed) tertiary else primary.copy(alpha = 0.72f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val ringR = minOf(size.width, size.height) * 0.34f

                    drawCircle(
                        color = primary.copy(alpha = 0.25f),
                        radius = ringR,
                        center = Offset(cx, cy),
                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    )
                    drawLine(outline.copy(alpha = 0.22f), Offset(cx - ringR, cy), Offset(cx + ringR, cy), 1f)
                    drawLine(outline.copy(alpha = 0.22f), Offset(cx, cy - ringR), Offset(cx, cy + ringR), 1f)

                    if (currentSample.primaryButtonPressed || currentSample.secondaryButtonPressed) {
                        drawCircle(
                            color = tertiary.copy(alpha = 0.28f),
                            radius = ringR * 0.75f,
                            center = Offset(cx, cy)
                        )
                    }

                    if (currentSample.isHovering || currentSample.isContact) {
                        val px = currentSample.x.coerceIn(0f, size.width)
                        val py = currentSample.y.coerceIn(0f, size.height)
                        drawCircle(
                            color = if (currentSample.isHovering) primary else secondary,
                            radius = 12.dp.toPx(),
                            center = Offset(px, py),
                            style = Stroke(2.dp.toPx())
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = when {
                            currentSample.primaryButtonPressed -> "PRIMARY BARREL BUTTON ACTIVE"
                            currentSample.secondaryButtonPressed -> "SECONDARY BARREL BUTTON ACTIVE"
                            state.lastGestureDirection != "NONE" -> state.lastGestureDirection
                            else -> "Click S Pen Remotely or Swipe / Hold Barrel Here"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (currentSample.primaryButtonPressed || currentSample.secondaryButtonPressed) tertiary else primary
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Host IMU: Yaw %+.0f° • Pitch %+.0f° • Roll %+.0f°",
                            imuSnapshot.yawDeg,
                            imuSnapshot.pitchDeg,
                            imuSnapshot.rollDeg
                        ),
                        style = MonoMetricStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("air_validator_pad"),
                    onMotionEvent = onMotionEvent
                )
            }
        }

        // 4. 6-Point Air Actions & Click Validation Checklist
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, primary.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("air_validator_checklist")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "Remote Click & Air Action Validation Suite",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                ValidatorCheckItem(
                    label = if (ipadStylusModeEnabled) "1. Single Tap / HID Trigger" else "1. Remote Single Click / Barrel Click",
                    passed = state.singleClickValidated
                )
                ValidatorCheckItem(
                    label = "2. Double Click (<= 650ms / Media Next)",
                    passed = state.doubleClickValidated
                )
                ValidatorCheckItem(
                    label = "3. Long Press / Hold (>= 400ms)",
                    passed = state.longPressValidated
                )
                ValidatorCheckItem(
                    label = "4. Hover + Side Button Combo",
                    passed = state.hoverComboValidated
                )
                ValidatorCheckItem(
                    label = "5. Secondary Barrel / Eraser Tip",
                    passed = state.secondaryOrEraserValidated
                )
                ValidatorCheckItem(
                    label = "6. Directional Air Gesture / Swipe",
                    passed = state.airGestureValidated
                )
            }
        }

        // 5. Bluetooth S Pen Link & BLE Controls
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("air_validator_bt_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (note8ModeEnabled) Icons.Filled.BluetoothDisabled else Icons.Filled.Bluetooth,
                            contentDescription = "Bluetooth S Pen link",
                            tint = if (note8ModeEnabled) tertiary else primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Bluetooth S Pen Status",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    StatusBadge(
                        text = when {
                            note8ModeEnabled -> "BT OFF (NOTE 8)"
                            !bluetoothStatus.bluetoothSupported -> "NO BT"
                            !bluetoothStatus.permissionGranted -> "PERM NEEDED"
                            bluetoothStatus.bluetoothEnabled -> "BT READY"
                            else -> "BT OFF"
                        },
                        color = if (bluetoothStatus.bluetoothEnabled && !note8ModeEnabled) secondary else tertiary
                    )
                }

                Text(
                    text = bluetoothStatus.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!note8ModeEnabled) {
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
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Grant BT Permission")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRefreshBluetooth,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh Bluetooth", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Refresh BT")
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bluetoothStatus.bluetoothEnabled) {
                                Button(
                                    onClick = onToggleBleScan,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.BluetoothSearching, contentDescription = "Scan BLE devices", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (bluetoothStatus.bleScanActive) "Stop Scan" else "Scan BLE")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onResetValidator,
                modifier = Modifier
                    .weight(1f)
                    .testTag("air_validator_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset Air Actions validator", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Validator")
            }
            Button(
                onClick = onSaveReport,
                colors = ButtonDefaults.buttonColors(containerColor = secondary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("air_validator_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = "Save Air Actions report", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Report")
            }
        }

        // 7. Recent Remote Clicks & Gesture Events Stream
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outline.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("air_validator_log_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Validated Click & Gesture Log (${state.recentEvents.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                if (state.recentEvents.isEmpty()) {
                    Text(
                        text = "Press remote S Pen button, double-click, hold, or swipe on pad above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.recentEvents.take(10).forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${entry.pattern} • ${entry.keyOrButtonLabel}",
                                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        color = primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = timeFmt.format(Date(entry.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${entry.source} | ${entry.details}",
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
private fun ValidatorCheckItem(
    label: String,
    passed: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (passed) "$label passed" else "$label waiting",
                tint = if (passed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (passed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = if (passed) "PASS" else "WAIT",
            style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = if (passed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
