package com.quvntvn.trackmycar.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.quvntvn.trackmycar.data.VehicleRepository
import java.text.SimpleDateFormat
import java.util.*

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
