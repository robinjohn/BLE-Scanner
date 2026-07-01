package com.example.blescanner.model

data class BleDevice(
    val name: String?,
    val address: String,
    val rssi: Int,
    val iBeaconData: IBeaconData? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class IBeaconData(
    val uuid: String,
    val major: Int,
    val minor: Int
)
