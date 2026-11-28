package com.example.deportesevent.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.deportesevent.R
import com.example.deportesevent.model.Evento

@Composable
fun PortadaEvento(evento: Evento, modifier: Modifier = Modifier) {
    PortadaEvento(portada = evento.portada, modifier = modifier)
}

@Composable
fun PortadaEvento(portada: String, modifier: Modifier = Modifier) {
    if (portada.startsWith("file:///") || portada.startsWith("https://")) {
        var error by remember(portada) { mutableStateOf(false) }
        var cargada by remember(portada) { mutableStateOf(false) }
        Box(modifier) {
            AsyncImage(
                model = portada,
                contentDescription = if (cargada) stringResource(R.string.portada_imagen_evento) else null,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.logo_deportes_event),
                error = painterResource(R.drawable.logo_deportes_event),
                onSuccess = { cargada = true; error = false },
                onError = { cargada = false; error = true },
                modifier = Modifier.matchParentSize()
            )
            if (error) Text(
                stringResource(R.string.imagen_no_disponible),
                Modifier.align(Alignment.BottomCenter).padding(8.dp),
                color = MaterialTheme.colorScheme.error
            )
        }
        return
    }
    val imagen = when (portada) {
        "Running" -> R.drawable.portada_running
        "Fútbol" -> R.drawable.portada_futbol
        "Básquet" -> R.drawable.portada_basquet
        else -> R.drawable.logo_deportes_event
    }
    Image(
        painter = painterResource(imagen),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}
