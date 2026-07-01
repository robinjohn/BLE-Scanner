package com.example.blescanner.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.blescanner.model.BleDevice
import com.example.blescanner.scanner.BleScannerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class BleViewModel(application: Application) : AndroidViewModel(application) {

    private val _rssiThreshold = MutableStateFlow(-100)
    val rssiThreshold: StateFlow<Int> = _rssiThreshold

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    val filteredDevices: StateFlow<List<BleDevice>> = combine(
        BleScannerService.devices,
        _rssiThreshold
    ) { devices, threshold ->
        devices.values.filter { it.rssi >= threshold }
            .sortedByDescending { it.rssi }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun setRssiThreshold(threshold: Int) {
        _rssiThreshold.value = threshold
    }

    fun toggleScan() {
        val intent = Intent(getApplication(), BleScannerService::class.java)
        if (_isScanning.value) {
            getApplication<Application>().stopService(intent)
            _isScanning.value = false
        } else {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                getApplication<Application>().startForegroundService(intent)
            } else {
                getApplication<Application>().startService(intent)
            }
            _isScanning.value = true
        }
    }
}
