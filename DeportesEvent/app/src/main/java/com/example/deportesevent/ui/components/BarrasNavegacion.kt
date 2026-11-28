package com.example.deportesevent.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.navigation.Ruta

@Composable
fun BarraMarca() {
    EncabezadoMarca(
        Modifier.fillMaxWidth().statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    )
}

@Composable
fun BarraEdicionPerfil(onVolver: () -> Unit, habilitado: Boolean) {
    BarraConRegreso(
        titulo = stringResource(R.string.editar_perfil),
        descripcionVolver = stringResource(R.string.volver_al_perfil),
        onVolver = onVolver,
        habilitado = habilitado
    )
}

@Composable
fun BarraDetalleEvento(onVolver: () -> Unit) {
    BarraConRegreso(
        titulo = stringResource(R.string.detalle_evento_titulo),
        descripcionVolver = stringResource(R.string.volver_a_eventos),
        onVolver = onVolver
    )
}

@Composable
fun BarraChat(onVolver: () -> Unit) {
    BarraConRegreso(
        titulo = stringResource(R.string.chat_titulo),
        descripcionVolver = stringResource(R.string.chat_volver),
        onVolver = onVolver
    )
}

@Composable
fun BarraCrearEvento(onVolver: () -> Unit, habilitado: Boolean) {
    BarraConRegreso(
        titulo = stringResource(R.string.crear_evento),
        descripcionVolver = stringResource(R.string.volver_a_eventos),
        onVolver = onVolver,
        habilitado = habilitado
    )
}

@Composable
private fun BarraConRegreso(
    titulo: String,
    descripcionVolver: String,
    onVolver: () -> Unit,
    habilitado: Boolean = true
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onVolver, enabled = habilitado) {
            Icon(painterResource(R.drawable.ic_volver), descripcionVolver)
        }
        Text(
            titulo, Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge
        )
        Image(
            painterResource(R.drawable.logo_deportes_event), null,
            Modifier.padding(end = 12.dp).size(32.dp)
        )
    }
}

@Composable
fun BarraNavegacion(destinoActual: String?, onDestinoChange: (Ruta) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        listOf(Ruta.Eventos, Ruta.Perfil).forEach { ruta ->
            val esPerfil = ruta == Ruta.Perfil
            NavigationBarItem(
                selected = destinoActual == ruta.nombre,
                onClick = { onDestinoChange(ruta) },
                icon = {
                    Icon(painterResource(if (esPerfil) R.drawable.ic_perfil else R.drawable.ic_eventos), null)
                },
                label = { Text(stringResource(if (esPerfil) R.string.perfil_titulo else R.string.eventos_destino)) }
            )
        }
    }
}
