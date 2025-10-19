package com.quvntvn.trackmycar.receiver

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import com.quvntvn.trackmycar.data.VehicleRepository
import com.quvntvn.trackmycar.service.LocationService

class BluetoothStateReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == BluetoothDevice.ACTION_ACL_DISCONNECTED) {
            val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }

            device?.let {
                val repository = VehicleRepository(context)
                val vehicles = repository.loadVehicles()
                val vehicleToTrack = vehicles.find { v -> v.bluetoothDeviceAddress == it.address }

                if (vehicleToTrack != null) {
                    Toast.makeText(context, "Déconnexion de ${vehicleToTrack.name}. Enregistrement...", Toast.LENGTH_SHORT).show()
                    val serviceIntent = Intent(context, LocationService::class.java).apply {
                        putExtra("VEHICLE_ADDRESS", it.address)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                }
            }
        }
    }
}
