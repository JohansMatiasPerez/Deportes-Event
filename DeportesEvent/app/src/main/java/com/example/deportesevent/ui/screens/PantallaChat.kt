package com.example.deportesevent.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.model.ConexionesUiState
import com.example.deportesevent.repository.RepositorioConexiones
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PantallaChat(
    estado: ConexionesUiState,
    onTextoChange: (String) -> Unit,
    onEnviar: () -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chat = estado.chat
    val lista = rememberLazyListState()
    LaunchedEffect(chat?.id, chat?.mensajes?.size) {
        if (chat != null && chat.mensajes.isNotEmpty()) lista.animateScrollToItem(chat.mensajes.lastIndex)
    }
    Box(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (estado.cargando) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            } else if (estado.errorGeneral != null) {
                Text(estado.errorGeneral, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onReintentar) { Text(stringResource(R.string.conexiones_reintentar), color = MaterialTheme.colorScheme.secondary) }
            } else if (chat == null) {
                Text(stringResource(R.string.chat_no_disponible))
            } else {
                Text(chat.participanteNombre, style = MaterialTheme.typography.headlineSmall)
                Text(chat.eventoNombre, style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.chat_prueba), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                if (chat.mensajes.isEmpty()) Text(stringResource(R.string.chat_saludo))
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(), state = lista,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(chat.mensajes, key = { it.id }) { mensaje ->
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = if (mensaje.esPropio) Alignment.End else Alignment.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (mensaje.esPropio) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(Modifier.widthIn(max = 300.dp).padding(12.dp)) {
                                    Text(
                                        if (mensaje.esPropio) stringResource(R.string.chat_tu) else chat.participanteNombre,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(mensaje.texto)
                                    Text(
                                        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(mensaje.fecha)),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = estado.texto, onValueChange = onTextoChange,
                    modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.chat_mensaje)) },
                    enabled = !estado.ocupado, maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedLabelColor = MaterialTheme.colorScheme.secondary,
                        cursorColor = MaterialTheme.colorScheme.secondary
                    ),
                    isError = estado.errorMensaje != null,
                    supportingText = {
                        Text(estado.errorMensaje ?: "${estado.texto.trim().length}/${RepositorioConexiones.MAXIMO_MENSAJE}")
                    }
                )
                Button(onClick = onEnviar, enabled = !estado.ocupado, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (estado.ocupado) R.string.chat_enviando else R.string.chat_enviar))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
