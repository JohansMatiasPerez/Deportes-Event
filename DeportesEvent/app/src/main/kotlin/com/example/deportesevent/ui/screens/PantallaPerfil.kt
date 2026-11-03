package com.example.deportesevent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.model.Usuario
import com.example.deportesevent.model.ConexionesUiState
import com.example.deportesevent.model.EstadoConexion
import com.example.deportesevent.ui.components.AvatarIniciales
import com.example.deportesevent.ui.components.BotonSecundario

@Composable
fun PantallaPerfil(
    usuario: Usuario,
    onEditar: () -> Unit,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier,
    conexiones: ConexionesUiState = ConexionesUiState(),
    onAbrirChat: (String) -> Unit = {},
    onReintentar: () -> Unit = {}
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(132.dp)) {
            Box(Modifier.fillMaxWidth().height(100.dp).background(MaterialTheme.colorScheme.secondary))
            AvatarIniciales(usuario.nombre, Modifier.align(Alignment.BottomStart).padding(start = 20.dp))
        }
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
            TextButton(onClick = onEditar, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.editar), color = MaterialTheme.colorScheme.secondary)
            }
            Text(usuario.nombre, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            Text(usuario.correo, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(20.dp))
            Text(usuario.biografia.ifBlank { stringResource(R.string.perfil_sin_biografia) }, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column {
                    DatoPerfil(stringResource(R.string.ciudad), usuario.ciudad.ifBlank { stringResource(R.string.ciudad_sin_especificar) })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DatoPerfil(stringResource(R.string.deporte_favorito), usuario.deporte)
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.mis_conexiones), style = MaterialTheme.typography.titleLarge)
                Text(conexiones.conexiones.size.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(12.dp))
            if (conexiones.cargando) Text(stringResource(R.string.conexiones_cargando))
            else if (conexiones.errorGeneral != null) {
                Text(conexiones.errorGeneral, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onReintentar) { Text(stringResource(R.string.conexiones_reintentar), color = MaterialTheme.colorScheme.secondary) }
            } else if (conexiones.conexiones.isEmpty()) {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(stringResource(R.string.sin_conexiones), Modifier.fillMaxWidth().padding(20.dp), style = MaterialTheme.typography.bodyMedium)
                }
            } else conexiones.conexiones.forEach { conexion ->
                OutlinedCard(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("perfil_conexion_${conexion.participanteNombre}"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(conexion.participanteNombre, style = MaterialTheme.typography.titleMedium)
                        Text(conexion.eventoNombre, style = MaterialTheme.typography.bodyMedium)
                        if (conexion.estado == EstadoConexion.MATCH) {
                            TextButton(onClick = { onAbrirChat(conexion.id) }) {
                                Text(stringResource(R.string.chat_abrir), color = MaterialTheme.colorScheme.secondary)
                            }
                        } else Text(stringResource(R.string.conexion_pendiente))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            BotonSecundario(stringResource(R.string.cerrar_sesion), onCerrarSesion)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DatoPerfil(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(etiqueta, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
    }
}
