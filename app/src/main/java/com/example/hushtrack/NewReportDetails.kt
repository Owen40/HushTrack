package com.example.hushtrack

import android.Manifest
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun ClientReportDescScreen(navController: NavController, uid: String, downloadUrl: String, authManager: FireBaseAuthManager, context: Context) {
    var noiseType by remember { mutableStateOf("") }
    var location by remember { mutableStateOf<String?>(null) }
    var noiseDescription by remember { mutableStateOf("") }
    var isDropdownExpanded by remember { mutableStateOf(false ) }
    var isSubmitting by remember { mutableStateOf(false) }
    val localContext = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(localContext) }

    val locationPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    )

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false)
            || permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)) {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    location = "${loc.latitude}, ${loc.longitude}"
                } else {
                    Toast.makeText(context, "Could not get location", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(context, "Location permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        navController.popBackStack()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "New Report",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 22.sp,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            Text(text = "Noise Type", color = MaterialTheme.colorScheme.onBackground)
            Box{
                OutlinedTextField(
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        focusedBorderColor = Color.LightGray,
                        unfocusedBorderColor = Color.LightGray
                    ),
                    value = noiseType,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(10.dp),
                    trailingIcon = {
                        IconButton(
                            onClick = { isDropdownExpanded = true}
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = "DropDown",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                )
                DropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false},
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("Loud Music", "Construction", "Crowds", "Animals").forEach { type ->
                        DropdownMenuItem(
                            onClick = {
                                noiseType = type
                                isDropdownExpanded = false
                            },
                            text = {
                                Text(type)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Button(onClick = {
                if (locationPermissionsState.allPermissionsGranted) {
                    fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                        if (loc != null) {
                            location = "${loc.latitude}, ${loc.longitude}"
                        } else {
                            Toast.makeText(context, "Could not get location", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    launcher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                }
            }) {
                Text("Get Current Location")
            }

            location?.let {
                Spacer(modifier = Modifier.height(10.dp))
                Text("Location: $it", color = MaterialTheme.colorScheme.onBackground)
            }


            Spacer(modifier = Modifier.height(30.dp))

            Text(text = "Noise Description", color = MaterialTheme.colorScheme.onBackground)
            OutlinedTextField(
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    focusedBorderColor = Color.LightGray,
                    unfocusedBorderColor = Color.LightGray
                ),
                value = noiseDescription,
                onValueChange = { noiseDescription = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(120.dp),
                placeholder = { Text("Describe the noise you wish to report", color = MaterialTheme.colorScheme.onBackground.copy(0.5f))}
            )

            Spacer(modifier = Modifier.weight(1f))

            OutlinedButton(
                onClick = {
                    isSubmitting = true
                    CoroutineScope(Dispatchers.IO).launch {
                        val decodeUrl = URLDecoder.decode(downloadUrl, StandardCharsets.UTF_8.toString())
                        val success = authManager.uploadReport(uid, noiseType, location ?: "Unknown", noiseDescription, decodeUrl)
                        withContext(Dispatchers.Main) {
                            isSubmitting = false
                            if (success) {
                                navController.navigate("home/$uid")
                            } else {
                                Toast.makeText(context, "Submission Failed", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                enabled = !isSubmitting && location != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 30.dp)
            ) {
                Text( if (isSubmitting) "Submitting..." else "Submit")
            }
        }
    }
}
