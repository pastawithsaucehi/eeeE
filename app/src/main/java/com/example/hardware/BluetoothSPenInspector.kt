package com.example.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.BluetoothSPenStatus
import com.example.data.model.BondedStylusDevice

class BluetoothSPenInspector(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private var leScanner: BluetoothLeScanner? = null
    private var activeScanCallback: ScanCallback? = null
    private val discoveredMap = LinkedHashMap<String, BondedStylusDevice>()
    private var latestMeasuredRssiDbm: Int? = null

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED && hasConnectPermission()
        } else {
            // Note 8 - Note 20 on Android 7.1 - 11 can inspect bonded S Pen devices without location;
            // active BLE scanning on pre-S requires fine location only if explicitly granted.
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun inspectStatus(isScanning: Boolean = activeScanCallback != null): BluetoothSPenStatus {
        if (adapter == null) {
            return BluetoothSPenStatus(
                bluetoothSupported = false,
                bluetoothEnabled = false,
                permissionGranted = false,
                needsRuntimePermission = false,
                statusMessage = "Bluetooth adapter unavailable on this device."
            )
        }

        val enabled = try {
            adapter.isEnabled
        } catch (_: SecurityException) {
            false
        }

        val connectPerm = hasConnectPermission()
        if (!connectPerm) {
            return BluetoothSPenStatus(
                bluetoothSupported = true,
                bluetoothEnabled = enabled,
                permissionGranted = false,
                needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                statusMessage = "Grant Nearby Devices (Bluetooth) permission to inspect bonded S Pen BLE devices."
            )
        }

        if (!enabled) {
            return BluetoothSPenStatus(
                bluetoothSupported = true,
                bluetoothEnabled = false,
                permissionGranted = true,
                needsRuntimePermission = false,
                statusMessage = "Bluetooth is disabled. Enable Bluetooth to validate S Pen Remote / Air Actions."
            )
        }

        val connectedAddresses = HashSet<String>()
        try {
            val gattConnected = bluetoothManager?.getConnectedDevices(BluetoothProfile.GATT).orEmpty()
            gattConnected.forEach { connectedAddresses.add(it.address) }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }

        val bonded = try {
            adapter.bondedDevices?.toList().orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }

        val stylusDevices = bonded.map { device ->
            val name = safeDeviceName(device)
            val isSPen = isLikelySPenDevice(name, device)
            BondedStylusDevice(
                name = name,
                address = device.address ?: "Unknown",
                isLikelySPen = isSPen,
                transportType = deviceTypeLabel(device),
                isGattConnected = connectedAddresses.contains(device.address)
            )
        }.sortedByDescending { it.isLikelySPen }

        val sPenCount = stylusDevices.count { it.isLikelySPen }
        val statusMsg = when {
            sPenCount > 0 && stylusDevices.any { it.isLikelySPen && it.isGattConnected } ->
                "Bonded & GATT-connected S Pen detected."
            sPenCount > 0 ->
                "Bonded S Pen profile found ($sPenCount). Press S Pen button to wake BLE link."
            else ->
                "Bluetooth active (${bonded.size} bonded devices). Samsung system S Pen BLE may also run via system HID service."
        }

        return BluetoothSPenStatus(
            bluetoothSupported = true,
            bluetoothEnabled = true,
            permissionGranted = true,
            needsRuntimePermission = false,
            bondedStylusDevices = stylusDevices,
            allBondedCount = bonded.size,
            bleScanActive = isScanning,
            discoveredDevices = discoveredMap.values.toList(),
            latestRssiDbm = latestMeasuredRssiDbm,
            statusMessage = statusMsg
        )
    }

    @SuppressLint("MissingPermission")
    fun startBleScan(onUpdate: (BluetoothSPenStatus) -> Unit): Boolean {
        if (adapter == null || !adapter.isEnabled || !hasConnectPermission()) {
            onUpdate(inspectStatus(false))
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasScanPermission()) {
            onUpdate(
                inspectStatus(false).copy(
                    statusMessage = "Grant Bluetooth Scan permission to discover nearby BLE S Pen beacons."
                )
            )
            return false
        }
        if (activeScanCallback != null) return true

        val scanner = adapter.bluetoothLeScanner ?: return false
        leScanner = scanner
        discoveredMap.clear()
        latestMeasuredRssiDbm = null

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device ?: return
                val name = result.scanRecord?.deviceName ?: safeDeviceName(device)
                val address = device.address ?: return
                val isSPen = isLikelySPenDevice(name, device)
                if (isSPen || latestMeasuredRssiDbm == null) {
                    latestMeasuredRssiDbm = result.rssi
                }
                discoveredMap[address] = BondedStylusDevice(
                    name = "$name (${result.rssi} dBm)",
                    address = address,
                    isLikelySPen = isSPen,
                    transportType = "BLE",
                    isGattConnected = false,
                    rssiDbm = result.rssi
                )
                onUpdate(inspectStatus(isScanning = true))
            }

            override fun onScanFailed(errorCode: Int) {
                activeScanCallback = null
                onUpdate(
                    inspectStatus(isScanning = false).copy(
                        statusMessage = "BLE scan failed (code $errorCode). Ensure Bluetooth is on."
                    )
                )
            }
        }

        return try {
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(null, settings, callback)
            activeScanCallback = callback
            onUpdate(inspectStatus(isScanning = true))
            true
        } catch (_: SecurityException) {
            activeScanCallback = null
            onUpdate(inspectStatus(isScanning = false))
            false
        } catch (_: Exception) {
            activeScanCallback = null
            onUpdate(inspectStatus(isScanning = false))
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopBleScan(onUpdate: ((BluetoothSPenStatus) -> Unit)? = null) {
        val cb = activeScanCallback ?: return
        try {
            if (hasConnectPermission()) {
                leScanner?.stopScan(cb)
            }
        } catch (_: Exception) {
        } finally {
            activeScanCallback = null
            onUpdate?.invoke(inspectStatus(isScanning = false))
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice): String {
        return try {
            device.name?.takeIf { it.isNotBlank() } ?: "Unnamed BLE Device"
        } catch (_: SecurityException) {
            "Restricted Device"
        }
    }

    private fun isLikelySPenDevice(name: String, device: BluetoothDevice): Boolean {
        val lower = name.lowercase()
        if (lower.contains("s pen") || lower.contains("spen") || lower.contains("stylus") || lower.contains("note")) {
            return true
        }
        return try {
            val uuids = device.uuids
            uuids?.any { it.uuid.toString().startsWith("00001812", ignoreCase = true) } == true
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun deviceTypeLabel(device: BluetoothDevice): String {
        return try {
            when (device.type) {
                BluetoothDevice.DEVICE_TYPE_LE -> "BLE"
                BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic"
                BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual-Mode"
                else -> "Unknown"
            }
        } catch (_: SecurityException) {
            "BT"
        }
    }
}
