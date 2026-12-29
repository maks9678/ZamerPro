package com.example.zamerpro.ui.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import com.example.zamerpro.BuildConfig
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraListener
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.CameraUpdateReason
import com.yandex.mapkit.mapview.MapView
import java.lang.ref.WeakReference

private const val DEFAULT_ZOOM = 16f

/**
 * Экран выбора местоположения объекта на карте (Яндекс MapKit).
 * Если ключ MapKit не задан в local.properties (MAPKIT_API_KEY), показывает
 * запасной вариант — ручной ввод координат.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerScreen(
    initialLatitude: Double?,
    initialLongitude: Double?,
    onConfirm: (latitude: Double, longitude: Double) -> Unit,
    onCancel: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Местоположение объекта") })
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (BuildConfig.MAPKIT_API_KEY.isBlank()) {
                ManualLocationInput(
                    initialLatitude = initialLatitude,
                    initialLongitude = initialLongitude,
                    onConfirm = onConfirm,
                    onCancel = onCancel,
                )
            } else {
                MapLocationPicker(
                    initialLatitude = initialLatitude,
                    initialLongitude = initialLongitude,
                    onConfirm = onConfirm,
                )
            }
        }
    }
}

@Composable
private fun ManualLocationInput(
    initialLatitude: Double?,
    initialLongitude: Double?,
    onConfirm: (latitude: Double, longitude: Double) -> Unit,
    onCancel: () -> Unit,
) {
    var latText by remember { mutableStateOf(initialLatitude?.toString().orEmpty()) }
    var lonText by remember { mutableStateOf(initialLongitude?.toString().orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Ключ Яндекс MapKit не настроен, поэтому карта недоступна. " +
                "Координаты можно ввести вручную (например, из Яндекс.Карт или Google Maps).",
            color = MaterialTheme.colorScheme.outline
        )
        OutlinedTextField(
            value = latText,
            onValueChange = { latText = it },
            label = { Text("Широта") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = lonText,
            onValueChange = { lonText = it },
            label = { Text("Долгота") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val lat = latText.replace(',', '.').toDoubleOrNull()
                val lon = lonText.replace(',', '.').toDoubleOrNull()
                if (lat != null && lon != null && lat.isFinite() && lon.isFinite()) {
                    onConfirm(lat, lon)
                }
            }) {
                Text("Сохранить")
            }
            Button(onClick = onCancel) {
                Text("Отмена")
            }
        }
    }
}

@Composable
private fun MapLocationPicker(
    initialLatitude: Double?,
    initialLongitude: Double?,
    onConfirm: (latitude: Double, longitude: Double) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val startPoint = remember {
        Point(initialLatitude ?: 55.751244, initialLongitude ?: 37.618423)
    }
    var centerPoint by remember { mutableStateOf(startPoint) }

    val mapView = remember {
        MapView(context).apply {
            map.move(CameraPosition(startPoint, DEFAULT_ZOOM, 0f, 0f))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val cameraListener = CameraListener { _, cameraPosition, _: CameraUpdateReason, _ ->
            centerPoint = cameraPosition.target
        }
        // Оборачиваем, а не приводим тип: `as WeakReference` падает с ClassCastException.
        // Сильную ссылку на cameraListener держит onDispose.
        mapView.map.addCameraListener(WeakReference<CameraListener?>(cameraListener))

        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    MapKitFactory.getInstance().onStart()
                    mapView.onStart()
                }
                Lifecycle.Event.ON_STOP -> {
                    mapView.onStop()
                    MapKitFactory.getInstance().onStop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            mapView.map.removeCameraListener(cameraListener)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            moveToDeviceLocation(context, mapView)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

        // Неподвижная метка в центре экрана — пользователь двигает карту под ней.
        Icon(
            Icons.Default.LocationOn,
            contentDescription = "Выбранная точка",
            modifier = Modifier.align(Alignment.Center),
            tint = MaterialTheme.colorScheme.primary
        )

        FloatingActionButton(
            onClick = {
                if (hasLocationPermission(context)) {
                    moveToDeviceLocation(context, mapView)
                } else {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "Моё местоположение")
        }

        Button(
            onClick = { onConfirm(centerPoint.latitude, centerPoint.longitude) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Text("Готово")
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

private fun moveToDeviceLocation(context: Context, mapView: MapView) {
    if (!hasLocationPermission(context)) return
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return
    val provider = when {
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        else -> return
    }
    @Suppress("MissingPermission")
    val lastLocation = locationManager.getLastKnownLocation(provider) ?: return
    mapView.map.move(
        CameraPosition(
            Point(lastLocation.latitude, lastLocation.longitude),
            DEFAULT_ZOOM,
            0f,
            0f
        )
    )
}
