package com.example.blescanner.scanner

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.blescanner.MainActivity
import com.example.blescanner.model.BleDevice
import com.example.blescanner.utils.IBeaconParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BleScannerService : Service() {

    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private var cleanupJob: Job? = null

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val manufacturerData = result.scanRecord?.getManufacturerSpecificData(0x004C)
            val iBeaconData = IBeaconParser.parse(manufacturerData)
            val deviceName = try {
                result.device.name
            } catch (e: SecurityException) {
                null
            }
            val device = BleDevice(
                name = deviceName,
                address = result.device.address,
                rssi = result.rssi,
                iBeaconData = iBeaconData
            )
            updateDevice(device)
        }

        override fun onBatchScanResults(results: List<ScanResult>) {
            results.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
        }

        override fun onScanFailed(errorCode: Int) {
            // Handle error
        }
    }

    override fun onCreate() {
        super.onCreate()
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothLeScanner = bluetoothManager.adapter.bluetoothLeScanner
        startCleanupJob()
    }

    private fun startCleanupJob() {
        cleanupJob?.cancel()
        cleanupJob = serviceScope.launch {
            while (isActive) {
                delay(5000) // Check every 5 seconds
                removeStaleDevices()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SCAN) {
            stopScanning()
            stopSelf()
            return START_NOT_STICKY
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                createNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                } else {
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                }
            )
        } else {
            startForeground(NOTIFICATION_ID, createNotification())
        }
        startScanning()
        return START_STICKY
    }

    private fun startScanning() {
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        try {
            bluetoothLeScanner?.startScan(null, settings, scanCallback)
        } catch (e: SecurityException) {
            // Permissions not granted
        }
    }

    private fun stopScanning() {
        try {
            bluetoothLeScanner?.stopScan(scanCallback)
        } catch (e: SecurityException) {
            // Permissions not granted
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopScanning()
        cleanupJob?.cancel()
        clearDevices()
        super.onDestroy()
    }

    private fun createNotification(): Notification {
        val channelId = "ble_scanner_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "BLE Scanner Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, BleScannerService::class.java).apply {
            action = ACTION_STOP_SCAN
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Scanning for BLE Beacons")
            .setContentText("The app is scanning for beacons in the background.")
            .setSmallIcon(android.R.drawable.ic_menu_search)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Scanning", stopPendingIntent)
            .build()
    }

    companion object {
        const val NOTIFICATION_ID = 1
        const val ACTION_STOP_SCAN = "STOP_SCAN"

        private val _devices = MutableStateFlow<Map<String, BleDevice>>(emptyMap())
        val devices: StateFlow<Map<String, BleDevice>> = _devices

        private fun updateDevice(device: BleDevice) {
            val currentMap = _devices.value.toMutableMap()
            currentMap[device.address] = device
            _devices.value = currentMap
        }

        fun clearDevices() {
            _devices.value = emptyMap()
        }

        private fun removeStaleDevices() {
            val currentTime = System.currentTimeMillis()
            val timeout = 10000 // 10 seconds
            val currentMap = _devices.value.toMutableMap()
            val iterator = currentMap.entries.iterator()
            var changed = false

            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (currentTime - entry.value.timestamp > timeout) {
                    iterator.remove()
                    changed = true
                }
            }

            if (changed) {
                _devices.value = currentMap
            }
        }
    }
}
