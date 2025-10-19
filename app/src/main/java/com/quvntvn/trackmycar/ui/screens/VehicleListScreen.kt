package com.quvntvn.trackmycar.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.navigation.NavController
import com.quvntvn.trackmycar.data.Vehicle
import com.quvntvn.trackmycar.data.VehicleRepository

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
