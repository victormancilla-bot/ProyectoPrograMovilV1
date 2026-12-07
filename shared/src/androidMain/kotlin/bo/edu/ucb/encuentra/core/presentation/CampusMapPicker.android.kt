package bo.edu.ucb.encuentra.core.presentation

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.config.Secrets
import bo.edu.ucb.encuentra.core.domain.model.CampusMap
import bo.edu.ucb.encuentra.core.domain.model.GeoPoint
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Sin API key (local.properties) el mapa saldría gris: se usa la lista de zonas. */
actual val mapsAvailable: Boolean = Secrets.MAPS_API_KEY.isNotBlank()

@Composable
actual fun CampusMapPicker(selected: GeoPoint?, onPick: (GeoPoint) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom((selected ?: CampusMap.CENTER).toLatLng(), CampusMap.ZOOM)
    }
    var askLocation by remember { mutableStateOf(false) }
    val locate: () -> Unit = {
        scope.launch {
            currentLocation(context)?.let { point ->
                onPick(point)
                camera.position = CameraPosition.fromLatLngZoom(point.toLatLng(), CampusMap.ZOOM)
            }
        }
    }
    val permission = rememberPermissionRequester(AppPermission.LOCATION) { granted -> if (granted) locate() }

    Box(modifier.fillMaxWidth().height(280.dp)) {
        GoogleMap(
            modifier = Modifier.fillMaxWidth().height(280.dp),
            cameraPositionState = camera,
            onMapClick = { onPick(GeoPoint(it.latitude, it.longitude)) }
        ) {
            // Zonas del campus: tocar una la elige.
            CampusMap.ZONES.forEach { (zone, point) ->
                Marker(
                    state = remember(zone) { MarkerState(point.toLatLng()) },
                    title = zone.label,
                    alpha = 0.55f,
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                    onClick = {
                        onPick(point)
                        false
                    }
                )
            }
            // El pin elegido.
            selected?.let { point ->
                key(point) { Marker(state = MarkerState(point.toLatLng()), title = "Aquí") }
            }
        }
        SmallFloatingActionButton(
            onClick = { if (permission.isGranted()) locate() else askLocation = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
        ) {
            Icon(Icons.Outlined.MyLocation, contentDescription = "Mi ubicación")
        }
    }
    // F11: se explica el permiso antes de pedirlo; sin él queda la lista de zonas.
    if (askLocation) {
        PermissionRationaleDialog(
            permission = AppPermission.LOCATION,
            permanentlyDenied = permission.isPermanentlyDenied(),
            onContinue = {
                askLocation = false
                if (permission.isPermanentlyDenied()) permission.openSettings() else permission.request()
            },
            onDismiss = { askLocation = false }
        )
    }
}

private fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

@SuppressLint("MissingPermission") // solo se llama con el permiso concedido
private suspend fun currentLocation(context: Context): GeoPoint? = runCatching {
    suspendCancellableCoroutine { cont ->
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc -> cont.resume(loc?.let { GeoPoint(it.latitude, it.longitude) }) }
            .addOnFailureListener { cont.resume(null) }
    }
}.getOrNull()
