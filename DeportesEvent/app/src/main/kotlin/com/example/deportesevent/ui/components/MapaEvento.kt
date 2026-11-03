package com.example.deportesevent.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.deportesevent.BuildConfig
import com.example.deportesevent.R
import com.example.deportesevent.model.UbicacionEvento
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.delay

@Composable
fun MapaEvento(
    ubicacion: UbicacionEvento?,
    titulo: String,
    modifier: Modifier = Modifier,
    onSeleccionar: ((UbicacionEvento) -> Unit)? = null,
    revisionMapa: Int = 0
) {
    if (!BuildConfig.MAPS_CONFIGURADO) {
        Text(stringResource(R.string.mapa_no_disponible), modifier, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    if (ubicacion == null && onSeleccionar == null) {
        Text(stringResource(R.string.mapa_sin_ubicacion), modifier, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    val inicial = ubicacion ?: UbicacionEvento(-33.4489, -70.6693)
    val camara = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(inicial.latitud, inicial.longitud), if (ubicacion == null) 11f else 15f)
    }
    LaunchedEffect(revisionMapa) {
        if (revisionMapa > 0 && ubicacion != null) {
            camara.animate(CameraUpdateFactory.newLatLngZoom(LatLng(ubicacion.latitud, ubicacion.longitud), 15f))
        }
    }
    var cargado by remember { mutableStateOf(false) }
    var esperaAgotada by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(15_000)
        esperaAgotada = true
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onSeleccionar != null) Text(stringResource(R.string.mapa_elegir_punto), style = MaterialTheme.typography.bodySmall)
        Box(Modifier.fillMaxWidth().height(220.dp).testTag(if (cargado) "mapa_cargado" else "mapa_cargando")) {
            GoogleMap(
                modifier = Modifier.matchParentSize(),
                cameraPositionState = camara,
                uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
                onMapLoaded = { cargado = true },
                onMapClick = { punto -> onSeleccionar?.invoke(UbicacionEvento(punto.latitude, punto.longitude)) }
            ) {
                ubicacion?.let { punto ->
                    Marker(
                        state = rememberUpdatedMarkerState(position = LatLng(punto.latitud, punto.longitud)),
                        title = titulo
                    )
                }
            }
        }
        if (!cargado) {
            Text(
                stringResource(if (esperaAgotada) R.string.mapa_error_carga else R.string.mapa_cargando),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
