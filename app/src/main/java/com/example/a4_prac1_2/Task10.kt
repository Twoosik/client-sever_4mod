package com.example.a4_prac1_2

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

@Composable
fun Task10Screen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    var isLoading by remember { mutableStateOf(false) }
    var addressText by remember { mutableStateOf("Адрес ещё не получен") }
    var coordsText by remember { mutableStateOf("Координаты: —") }
    var errorText by remember { mutableStateOf("") }

    fun loadAddress() {
        scope.launch {
            isLoading = true
            errorText = ""

            try {
                val location = getCurrentLocation(context, fusedClient)

                if (location == null) {
                    errorText = "Не удалось получить текущее местоположение"
                    return@launch
                }

                val lat = location.latitude
                val lng = location.longitude

                coordsText = "Координаты: %.5f / %.5f".format(lat, lng)

                val address = getAddressFromLocation(context, lat, lng)
                if (address.isBlank()) {
                    errorText = "Адрес по координатам не найден"
                } else {
                    addressText = address
                }
            } catch (e: Exception) {
                errorText = e.message ?: "Ошибка при получении адреса"
            } finally {
                isLoading = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            loadAddress()
        } else {
            errorText = "Разрешение на геолокацию не выдано"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Задание 10. Определение местоположения",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Button(
            onClick = {
                errorText = ""

                val fineGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                val coarseGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (fineGranted || coarseGranted) {
                    loadAddress()
                } else {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Получить мой адрес")
        }

        if (isLoading) {
            CircularProgressIndicator()
            Text("Получаем местоположение...")
        }

        if (errorText.isNotBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodyLarge
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = addressText,
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = coordsText,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

private suspend fun getCurrentLocation(
    context: Context,
    fusedClient: com.google.android.gms.location.FusedLocationProviderClient
): Location? = suspendCancellableCoroutine { cont ->
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    if (!fineGranted && !coarseGranted) {
        cont.resume(null)
        return@suspendCancellableCoroutine
    }

    val cancellationTokenSource = CancellationTokenSource()

    fusedClient
        .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
        .addOnSuccessListener { location ->
            cont.resume(location)
        }
        .addOnFailureListener { exception ->
            cont.resume(null)
        }

    cont.invokeOnCancellation {
        cancellationTokenSource.cancel()
    }
}

private suspend fun getAddressFromLocation(
    context: Context,
    latitude: Double,
    longitude: Double
): String = withContext(Dispatchers.IO) {
    try {
        val geocoder = Geocoder(context, Locale.getDefault())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine<String> { cont ->
                geocoder.getFromLocation(
                    latitude,
                    longitude,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            val result = formatAddress(addresses.firstOrNull())
                            cont.resume(result)
                        }

                        override fun onError(errorMessage: String?) {
                            cont.resume("")
                        }
                    }
                )
            }
        } else {
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            formatAddress(addresses?.firstOrNull())
        }
    } catch (e: IOException) {
        ""
    } catch (e: Exception) {
        ""
    }
}

private fun formatAddress(address: Address?): String {
    if (address == null) return ""

    val parts = listOfNotNull(
        address.thoroughfare,
        address.subThoroughfare,
        address.locality,
        address.adminArea,
        address.countryName
    )

    return if (parts.isNotEmpty()) {
        parts.joinToString(", ")
    } else {
        address.getAddressLine(0) ?: ""
    }
}