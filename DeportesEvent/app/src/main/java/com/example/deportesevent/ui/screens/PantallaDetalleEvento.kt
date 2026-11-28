package com.example.deportesevent.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.model.Evento
import com.example.deportesevent.model.ConexionesUiState
import com.example.deportesevent.model.EstadoConexion
import com.example.deportesevent.model.ParticipanteEvento
import com.example.deportesevent.repository.RepositorioEventos
import com.example.deportesevent.ui.components.AvatarIniciales
import com.example.deportesevent.ui.components.PortadaEvento
import com.example.deportesevent.ui.components.MapaEvento
import com.example.deportesevent.ui.theme.DeportesEventTheme

@Composable
fun PantallaDetalleEvento(
    evento: Evento?,
    modifier: Modifier = Modifier,
    conexiones: ConexionesUiState = ConexionesUiState(),
    onConectar: (String) -> Unit = {},
    onAbrirChat: (String) -> Unit = {},
    onReintentar: () -> Unit = {},
    cargando: Boolean = false,
    errorGeneral: String? = null,
    onReintentarDetalle: () -> Unit = {}
) {
    val abrirEnlace = LocalUriHandler.current
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (evento == null) {
            Column(
                Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (cargando) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.detalle_cargando))
                } else if (errorGeneral != null) {
                    Text(errorGeneral, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onReintentarDetalle) {
                        Text(stringResource(R.string.reintentar), color = MaterialTheme.colorScheme.secondary)
                    }
                } else {
                Text(
                    stringResource(R.string.detalle_no_disponible),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(stringResource(R.string.detalle_volver_catalogo))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "portada") {
                    Box {
                        PortadaEvento(evento, Modifier.fillMaxWidth().height(180.dp))
                        Surface(
                            modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ) {
                            Text(
                                evento.deporte,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
                item(key = "informacion") {
                    Column(
                        Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(evento.nombre, style = MaterialTheme.typography.headlineLarge)
                        Text(
                            stringResource(R.string.detalle_fecha_hora, evento.fecha, evento.hora),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                stringResource(R.string.detalle_lugar),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                evento.lugar,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            key(evento.id) {
                                MapaEvento(ubicacion = evento.ubicacion, titulo = evento.nombre, modifier = Modifier.fillMaxWidth())
                            }
                            if (evento.id in setOf("running", "futbol", "basquet")) {
                                Text(
                                    stringResource(R.string.mapa_fuente),
                                    modifier = Modifier.clickable { abrirEnlace.openUri("https://www.openstreetmap.org/copyright") },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(evento.descripcion, style = MaterialTheme.typography.bodyLarge)
                        evento.organizador?.let { organizador ->
                            Text(
                                stringResource(R.string.organizador_evento, organizador),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                item(key = "participantes") {
                    Column(
                        Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            stringResource(R.string.detalle_participantes_titulo),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            pluralStringResource(
                                R.plurals.evento_participantes,
                                evento.participantes.size,
                                evento.participantes.size
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            stringResource(
                                if (evento.participantes.isEmpty()) R.string.detalle_sin_participantes
                                else R.string.detalle_participantes_descripcion
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (conexiones.cargando) Text(stringResource(R.string.conexiones_cargando))
                        conexiones.errorGeneral?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = onReintentar) { Text(stringResource(R.string.conexiones_reintentar), color = MaterialTheme.colorScheme.secondary) }
                        }
                    }
                }
                items(evento.participantes, key = { "participante_${it.id}" }) { participante ->
                    val conexion = conexiones.conexiones.find {
                        it.eventoId == evento.id && it.participanteId == participante.id
                    }
                    TarjetaParticipante(
                        participante, Modifier.padding(horizontal = 20.dp).testTag("participante_${participante.id}"),
                        estado = conexion?.estado,
                        habilitado = !conexiones.cargando && !conexiones.ocupado && conexiones.errorGeneral == null,
                        onAccion = {
                            if (conexion?.estado == EstadoConexion.MATCH) onAbrirChat(conexion.id)
                            else onConectar(participante.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaParticipante(
    participante: ParticipanteEvento,
    modifier: Modifier = Modifier,
    estado: EstadoConexion? = null,
    habilitado: Boolean = true,
    onAccion: () -> Unit = {}
) {
    OutlinedCard(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column {
            Row(
                Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarIniciales(participante.nombre)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(participante.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(
                        participante.biografia,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onAccion, enabled = habilitado && estado != EstadoConexion.PENDIENTE,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)
                    .testTag("conexion_${participante.id}")
            ) {
                Text(stringResource(when (estado) {
                    EstadoConexion.PENDIENTE -> R.string.conexion_pendiente
                    EstadoConexion.MATCH -> R.string.chat_abrir
                    null -> R.string.conexion_interes
                }))
            }
        }
    }
}

@Preview(name = "Detalle del evento", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PantallaDetalleEventoPreview() {
    DeportesEventTheme {
        PantallaDetalleEvento(RepositorioEventos.iniciales.first())
    }
}
