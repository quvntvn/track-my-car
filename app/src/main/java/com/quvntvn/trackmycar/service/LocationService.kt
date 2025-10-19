package com.quvntvn.trackmycar.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.quvntvn.trackmycar.data.VehicleRepository

class LocationService : Service() {

    private val notificationChannelId = "TrackMyCarChannel"
    private val notificationId = 1
    private lateinit var vehicleAddress: String

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        vehicleAddress = intent?.getStringExtra("VEHICLE_ADDRESS") ?: ""
        if (vehicleAddress.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        createNotificationChannel()
        val notification = createNotification("Enregistrement de la position...")
        startForeground(notificationId, notification)

        fetchLocation()

        return START_NOT_STICKY // Le service n'a pas besoin de redémarrer automatiquement
    }

    private fun fetchLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return
        }

        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    val repository = VehicleRepository(this)
                    val vehicles = repository.loadVehicles()
                    val vehicle = vehicles.find { it.bluetoothDeviceAddress == vehicleAddress }
                    vehicle?.let {
                        it.lastLatitude = location.latitude
                        it.lastLongitude = location.longitude
                        it.lastParkedTime = System.currentTimeMillis()
                        repository.saveVehicles(vehicles)
                        updateNotification("Position de '${it.name}' enregistrée.")
                    }
                } else {
                    updateNotification("Impossible d'obtenir la position.")
                }
                stopServiceAfterDelay()
            }
            .addOnFailureListener {
                updateNotification("Erreur lors de la récupération de la position.")
                stopServiceAfterDelay()
            }
    }

    private fun stopServiceAfterDelay() {
        // Laisser la notification visible quelques secondes
        val handler = android.os.Handler(mainLooper)
        handler.postDelayed({ stopSelf() }, 5000)
    }

    private fun createNotification(text: String): Notification {
        return NotificationCompat.Builder(this, notificationChannelId)
            .setContentTitle("TrackMyCar")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation) // TODO: Remplacer par une icône personnalisée
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, createNotification(text))
    }



    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                notificationChannelId,
                "TrackMyCar Channel",
                NotificationManager.IMPORTANCE_LOW // Moins intrusif
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
