package com.quvntvn.trackmycar

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

// --- CLASSE PRINCIPALE DE L'ACTIVITÉ ---
class MainActivity : ComponentActivity() {

    // Gestionnaire pour demander les permissions
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            // On peut vérifier ici si les permissions ont été accordées et informer l'utilisateur si ce n'est pas le cas.
            val allGranted = permissions.entries.all { it.value }
            if (!allGranted) {
                Toast.makeText(this, "Certaines permissions sont nécessaires pour que l'app fonctionne.", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Demande des permissions nécessaires au démarrage
        askForPermissions()

        setContent {
            TrackMyCarTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation()
                }
            }
        }
    }

    private fun askForPermissions() {
        val permissionsToRequest = mutableListOf<String>()
        permissionsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissionsToRequest.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissionsToRequest.add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }
}

// --- MODÈLE DE DONNÉES ---
data class Vehicle(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val bluetoothDeviceName: String,
    val bluetoothDeviceAddress: String,
    var lastLatitude: Double? = null,
    var lastLongitude: Double? = null,
    var lastParkedTime: Long? = null
)

// --- GESTIONNAIRE DE PERSISTANCE (SAUVEGARDE) ---
class VehicleRepository(context: Context) {
    private val sharedPreferences = context.getSharedPreferences("TrackMyCarPrefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveVehicles(vehicles: List<Vehicle>) {
        val json = gson.toJson(vehicles)
        sharedPreferences.edit().putString("vehicles_list", json).apply()
    }

    fun loadVehicles(): MutableList<Vehicle> {
        val json = sharedPreferences.getString("vehicles_list", null)
        return if (json != null) {
            val type = object : TypeToken<MutableList<Vehicle>>() {}.type
            gson.fromJson(json, type)
        } else {
            mutableListOf()
        }
    }
}


// --- NAVIGATION DE L'APPLICATION ---
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "main") {
        composable("main") { MainScreen(navController) }
        composable("vehicles") { VehicleListScreen(navController) }
    }
}

// --- ÉCRAN PRINCIPAL ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(navController: NavController) {
    val context = LocalContext.current
    val repository = remember { VehicleRepository(context) }
    val vehiclesState = remember { mutableStateOf(repository.loadVehicles()) }

    // Recharger les données quand l'écran devient visible
    LaunchedEffect(Unit) {
        vehiclesState.value = repository.loadVehicles()
    }

    // On cherche le dernier véhicule garé
    val lastParkedVehicle = vehiclesState.value.filter { it.lastParkedTime != null }.maxByOrNull { it.lastParkedTime!! }

    Scaffold(
        topBar = { TopAppBar(title = { Text("TrackMyCar") }) },
        floatingActionButton = {
            Button(onClick = { navController.navigate("vehicles") }) {
                Text("Gérer mes véhicules")
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (lastParkedVehicle != null) {
                Text("Dernière position enregistrée", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(16.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(lastParkedVehicle.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(
                            "Garé le: ${
                                SimpleDateFormat(
                                    "dd/MM/yyyy 'à' HH:mm",
                                    Locale.getDefault()
                                ).format(Date(lastParkedVehicle.lastParkedTime!!))
                            }"
                        )
                        Text("Lat: ${lastParkedVehicle.lastLatitude}, Lon: ${lastParkedVehicle.lastLongitude}")
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        val gmmIntentUri = Uri.parse("geo:0,0?q=${lastParkedVehicle.lastLatitude},${lastParkedVehicle.lastLongitude}(${Uri.encode(lastParkedVehicle.name)})")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        mapIntent.setPackage("com.google.android.apps.maps")
                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(mapIntent)
                        } else {
                            Toast.makeText(context, "Google Maps n'est pas installé.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Me guider vers mon véhicule")
                }
            } else {
                Text("Aucune position enregistrée.", fontSize = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Ajoutez un véhicule et connectez-vous en Bluetooth pour commencer.")
            }
        }
    }
}

// --- ÉCRAN DE GESTION DES VÉHICULES ---
@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleListScreen(navController: NavController) {
    val context = LocalContext.current
    val repository = remember { VehicleRepository(context) }
    val vehicles = remember { mutableStateOf(repository.loadVehicles()) }
    val showAddDialog = remember { mutableStateOf(false) }

    val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    var pairedDevices by remember { mutableStateOf(emptyList<BluetoothDevice>()) }

    // CORRIGÉ: Utilisation de "rememberLauncherForActivityResult" dans un Composable
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            pairedDevices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
        }
    }

    LaunchedEffect(key1 = true) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
            pairedDevices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }
    }


    Scaffold(
        topBar = { TopAppBar(title = { Text("Mes Véhicules") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog.value = true }) {
                Text("+", fontSize = 24.sp) // Icône simple
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
        ) {
            items(vehicles.value) { vehicle ->
                Card(modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(vehicle.name, fontWeight = FontWeight.Bold)
                            Text(vehicle.bluetoothDeviceName, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                val currentList = vehicles.value.toMutableList()
                                currentList.remove(vehicle)
                                vehicles.value = currentList
                                repository.saveVehicles(currentList)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Suppr.")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog.value) {
        AddVehicleDialog(
            pairedDevices = pairedDevices,
            onDismiss = { showAddDialog.value = false },
            onAdd = { name, device ->
                val newVehicle = Vehicle(
                    name = name,
                    bluetoothDeviceName = device.name ?: "Appareil inconnu",
                    bluetoothDeviceAddress = device.address
                )
                val currentList = vehicles.value.toMutableList()
                currentList.add(newVehicle)
                vehicles.value = currentList
                repository.saveVehicles(currentList)
                showAddDialog.value = false
            }
        )
    }
}

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVehicleDialog(
    pairedDevices: List<BluetoothDevice>,
    onDismiss: () -> Unit,
    onAdd: (String, BluetoothDevice) -> Unit
) {
    var vehicleName by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var selectedDevice by remember { mutableStateOf<BluetoothDevice?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter un véhicule") },
        text = {
            Column {
                OutlinedTextField(
                    value = vehicleName,
                    onValueChange = { vehicleName = it },
                    label = { Text("Nom du véhicule (ex: Clio)") }
                )
                Spacer(modifier = Modifier.height(16.dp))
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedDevice?.name ?: "Sélectionner un appareil Bluetooth",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        pairedDevices.forEach { device ->
                            DropdownMenuItem(
                                text = { Text(device.name ?: "Appareil inconnu") },
                                onClick = {
                                    selectedDevice = device
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (vehicleName.isNotBlank() && selectedDevice != null) {
                        onAdd(vehicleName, selectedDevice!!)
                    }
                },
                enabled = vehicleName.isNotBlank() && selectedDevice != null
            ) {
                Text("Ajouter")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) { Text("Annuler") }
        }
    )
}


// --- SERVICE D'ARRIÈRE-PLAN POUR LA LOCALISATION ---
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

// --- RECEVEUR D'ÉVÉNEMENTS BLUETOOTH ---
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


// --- THÈME DE L'APPLICATION (GÉNÉRÉ PAR DÉFAUT) ---
@Composable
fun TrackMyCarTheme(content: @Composable () -> Unit) {
    // Le thème est généré automatiquement par Android Studio dans un fichier Theme.kt
    // Pour cet exemple, on utilise un MaterialTheme basique.
    MaterialTheme(
        colorScheme = darkColorScheme(),
        content = content
    )
}

