package com.quvntvn.trackmycar.data

import java.util.UUID

data class Vehicle(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val bluetoothDeviceName: String,
    val bluetoothDeviceAddress: String,
    var lastLatitude: Double? = null,
    var lastLongitude: Double? = null,
    var lastParkedTime: Long? = null
)
