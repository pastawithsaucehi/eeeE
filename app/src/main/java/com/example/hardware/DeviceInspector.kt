package com.example.hardware

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.InputDevice
import android.view.MotionEvent
import android.view.WindowManager
import com.example.data.model.NoteDeviceProfile

object DeviceInspector {

    fun inspectDevice(context: Context): NoteDeviceProfile {
        val model = Build.MODEL.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val deviceCode = Build.DEVICE.orEmpty()
        val androidVersion = Build.VERSION.RELEASE.orEmpty()
        val apiLevel = Build.VERSION.SDK_INT

        val measuredRefreshHz = detectDisplayRefreshRate(context)
        val stylusDevices = findStylusInputDevices()
        val primaryStylus = stylusDevices.firstOrNull()

        val pressureRange = primaryStylus?.getMotionRange(MotionEvent.AXIS_PRESSURE)
        val tiltRange = primaryStylus?.getMotionRange(MotionEvent.AXIS_TILT)
        val orientationRange = primaryStylus?.getMotionRange(MotionEvent.AXIS_ORIENTATION)
        val distanceRange = primaryStylus?.getMotionRange(MotionEvent.AXIS_DISTANCE)

        val profileMatch = matchNoteGeneration(model, deviceCode, manufacturer, measuredRefreshHz)

        return NoteDeviceProfile(
            modelName = model.ifBlank { "Unknown Model" },
            manufacturer = manufacturer.ifBlank { "Unknown" },
            deviceCode = deviceCode.ifBlank { "Unknown" },
            androidVersion = androidVersion.ifBlank { "API $apiLevel" },
            apiLevel = apiLevel,
            matchedGeneration = profileMatch.generationName,
            isKnownNoteFamily = profileMatch.isKnownNote,
            expectedPressureLevels = profileMatch.expectedLevels,
            expectedRefreshHz = profileMatch.expectedRefreshHz,
            measuredRefreshHz = measuredRefreshHz,
            supportsBleSPen = profileMatch.supportsBle,
            supportsAirActions = profileMatch.supportsAirActions,
            stylusDeviceCount = stylusDevices.size,
            stylusDeviceName = primaryStylus?.name ?: "No dedicated stylus InputDevice reported",
            hasPressureAxis = pressureRange != null,
            pressureResolution = pressureRange?.resolution ?: 0f,
            hasTiltAxis = tiltRange != null,
            hasOrientationAxis = orientationRange != null,
            hasHoverDistanceAxis = distanceRange != null,
            compatibilityNotes = profileMatch.notes
        )
    }

    @Suppress("DEPRECATION")
    private fun detectDisplayRefreshRate(context: Context): Float {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
                defaultDisplay?.refreshRate ?: 60f
            } else {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.defaultDisplay?.refreshRate ?: 60f
            }
        } catch (_: Exception) {
            60f
        }
    }

    private fun findStylusInputDevices(): List<InputDevice> {
        val result = mutableListOf<InputDevice>()
        val ids = InputDevice.getDeviceIds()
        for (id in ids) {
            val device = InputDevice.getDevice(id) ?: continue
            val sources = device.sources
            val isStylus = (sources and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS ||
                (sources and InputDevice.SOURCE_BLUETOOTH_STYLUS) == InputDevice.SOURCE_BLUETOOTH_STYLUS
            if (isStylus) {
                result.add(device)
            }
        }
        return result
    }

    fun inspectStylusAxisCapabilities(): List<com.example.data.model.StylusAxisCapability> {
        val result = mutableListOf<com.example.data.model.StylusAxisCapability>()
        val devices = findStylusInputDevices()
        val axes = listOf(
            MotionEvent.AXIS_X to "AXIS_X",
            MotionEvent.AXIS_Y to "AXIS_Y",
            MotionEvent.AXIS_PRESSURE to "AXIS_PRESSURE",
            MotionEvent.AXIS_TILT to "AXIS_TILT",
            MotionEvent.AXIS_ORIENTATION to "AXIS_ORIENTATION",
            MotionEvent.AXIS_DISTANCE to "AXIS_DISTANCE",
            MotionEvent.AXIS_TOUCH_MAJOR to "AXIS_TOUCH_MAJOR",
            MotionEvent.AXIS_TOOL_MAJOR to "AXIS_TOOL_MAJOR"
        )
        for (device in devices) {
            for ((axisId, axisName) in axes) {
                val range = device.getMotionRange(axisId) ?: continue
                result.add(
                    com.example.data.model.StylusAxisCapability(
                        deviceName = device.name ?: "Stylus",
                        axisName = axisName,
                        min = range.min,
                        max = range.max,
                        flat = range.flat,
                        fuzz = range.fuzz,
                        resolution = range.resolution
                    )
                )
            }
        }
        return result
    }

    fun inspectHardwareSensors(context: Context): List<com.example.data.model.HardwareSensorInfo> {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager
            ?: return emptyList()
        val sensors = sm.getSensorList(android.hardware.Sensor.TYPE_ALL).orEmpty()
        return sensors.map { s ->
            val typeLabel = when (s.type) {
                android.hardware.Sensor.TYPE_MAGNETIC_FIELD -> "MAGNETOMETER"
                android.hardware.Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "MAG_UNCAL"
                android.hardware.Sensor.TYPE_GYROSCOPE -> "GYROSCOPE"
                android.hardware.Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "GYRO_UNCAL"
                android.hardware.Sensor.TYPE_ACCELEROMETER -> "ACCELEROMETER"
                android.hardware.Sensor.TYPE_ROTATION_VECTOR -> "ROT_VECTOR"
                android.hardware.Sensor.TYPE_GRAVITY -> "GRAVITY"
                android.hardware.Sensor.TYPE_LINEAR_ACCELERATION -> "LINEAR_ACCEL"
                android.hardware.Sensor.TYPE_PRESSURE -> "BAROMETER"
                android.hardware.Sensor.TYPE_PROXIMITY -> "PROXIMITY"
                android.hardware.Sensor.TYPE_LIGHT -> "LIGHT"
                else -> "TYPE_${s.type}"
            }
            com.example.data.model.HardwareSensorInfo(
                name = s.name ?: "Sensor",
                vendor = s.vendor ?: "Unknown",
                typeLabel = typeLabel,
                maxRange = s.maximumRange,
                resolution = s.resolution,
                minDelayUs = s.minDelay,
                powerMa = s.power
            )
        }.sortedWith(
            compareBy<com.example.data.model.HardwareSensorInfo> {
                when (it.typeLabel) {
                    "MAGNETOMETER", "MAG_UNCAL", "GYROSCOPE", "GYRO_UNCAL", "ROT_VECTOR", "ACCELEROMETER" -> 0
                    else -> 1
                }
            }.thenBy { it.typeLabel }
        )
    }

    private data class NoteMatchResult(
        val generationName: String,
        val isKnownNote: Boolean,
        val expectedLevels: Int,
        val expectedRefreshHz: Int,
        val supportsBle: Boolean,
        val supportsAirActions: Boolean,
        val notes: String
    )

    private fun matchNoteGeneration(
        model: String,
        device: String,
        manufacturer: String,
        measuredRefreshHz: Float
    ): NoteMatchResult {
        val m = model.uppercase()
        val d = device.lowercase()
        return when {
            m.contains("SM-N950") || d.startsWith("great") -> NoteMatchResult(
                generationName = "Galaxy Note 8",
                isKnownNote = true,
                expectedLevels = 4096,
                expectedRefreshHz = 60,
                supportsBle = false,
                supportsAirActions = false,
                notes = "Passive Wacom EMR S Pen (4096 pressure levels, hover & side button). No BLE Air Actions."
            )
            m.contains("SM-N960") || d.startsWith("crown") -> NoteMatchResult(
                generationName = "Galaxy Note 9",
                isKnownNote = true,
                expectedLevels = 4096,
                expectedRefreshHz = 60,
                supportsBle = true,
                supportsAirActions = false,
                notes = "BLE Remote S Pen (click & double-click remote actions) + 4096-level EMR digitizer."
            )
            m.contains("SM-N975") || m.contains("SM-N976") || d.startsWith("d2") -> NoteMatchResult(
                generationName = "Galaxy Note 10+",
                isKnownNote = true,
                expectedLevels = 4096,
                expectedRefreshHz = 60,
                supportsBle = true,
                supportsAirActions = true,
                notes = "BLE S Pen with 6-axis IMU Air Actions + 4096-level EMR digitizer."
            )
            m.contains("SM-N970") || m.contains("SM-N971") || d.startsWith("d1") -> NoteMatchResult(
                generationName = "Galaxy Note 10",
                isKnownNote = true,
                expectedLevels = 4096,
                expectedRefreshHz = 60,
                supportsBle = true,
                supportsAirActions = true,
                notes = "BLE S Pen with 6-axis IMU Air Actions + 4096-level EMR digitizer."
            )
            m.contains("SM-N985") || m.contains("SM-N986") || d.startsWith("c2") -> NoteMatchResult(
                generationName = "Galaxy Note 20 Ultra",
                isKnownNote = true,
                expectedLevels = 4096,
                expectedRefreshHz = 120,
                supportsBle = true,
                supportsAirActions = true,
                notes = "9ms ultra-low-latency EMR + 120Hz adaptive display + BLE 6-axis Air Actions."
            )
            m.contains("SM-N980") || m.contains("SM-N981") || d.startsWith("c1") -> NoteMatchResult(
                generationName = "Galaxy Note 20",
                isKnownNote = true,
                expectedLevels = 4096,
                expectedRefreshHz = 60,
                supportsBle = true,
                supportsAirActions = true,
                notes = "Low-latency EMR digitizer + BLE 6-axis Air Actions (26ms class)."
            )
            manufacturer.equals("samsung", ignoreCase = true) && (m.contains("SM-S908") || m.contains("SM-S918") || m.contains("SM-S928") || m.contains("SM-S938")) -> NoteMatchResult(
                generationName = "Galaxy S Ultra (S Pen)",
                isKnownNote = true,
                expectedLevels = 4096,
                expectedRefreshHz = 120,
                supportsBle = true,
                supportsAirActions = true,
                notes = "Modern Samsung S Pen EMR + 120Hz display compatibility profile."
            )
            else -> NoteMatchResult(
                generationName = "Android Stylus / Touch",
                isKnownNote = false,
                expectedLevels = 4096,
                expectedRefreshHz = measuredRefreshHz.toInt().coerceAtLeast(60),
                supportsBle = true,
                supportsAirActions = true,
                notes = "Generic Android device profile. All MotionEvent stylus axes, latency, hover, and BLE checks active."
            )
        }
    }
}
