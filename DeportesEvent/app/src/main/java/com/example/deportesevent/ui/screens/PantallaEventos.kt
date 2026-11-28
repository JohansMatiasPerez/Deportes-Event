package com.example.deportesevent.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.model.Deportes
import com.example.deportesevent.model.EventosUiState
import com.example.deportesevent.repository.RepositorioEventos
import com.example.deportesevent.ui.components.TarjetaEvento
import com.example.deportesevent.ui.components.BotonPrincipal
import com.example.deportesevent.ui.theme.DeportesEventTheme

@Composable
fun PantallaEventos(
    estado: EventosUiState,
    onBusquedaChange: (String) -> Unit,
    onDeporteChange: (String?) -> Unit,
    onRestablecerFiltros: () -> Unit,
    onAbrirEvento: (String) -> Unit,
    onCrearEvento: () -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier,
    publicacionHabilitada: Boolean = true
) {
    val focusManager = LocalFocusManager.current
    val coloresFiltro = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
    )
    val coloresBoton = ButtonDefaults.textButtonColors(
        contentColor = MaterialTheme.colorScheme.secondary
    )
    Box(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 340.dp),
            modifier = Modifier.widthIn(max = 1100.dp).fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.eventos_etiqueta),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        stringResource(R.string.eventos_encuentra),
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        stringResource(R.string.eventos_invitacion),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BotonPrincipal(
                        stringResource(R.string.crear_evento), onClick = onCrearEvento,
                        habilitado = publicacionHabilitada && !estado.cargando && estado.errorGeneral == null
                    )
                    if (!publicacionHabilitada) {
                        Text(stringResource(R.string.publicacion_remota_pendiente), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = onReintentar, enabled = !estado.cargando, colors = coloresBoton) {
                        Text(stringResource(R.string.actualizar_eventos))
                    }
                    OutlinedTextField(
                        value = estado.busqueda,
                        onValueChange = onBusquedaChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.buscar_eventos)) },
                        placeholder = { Text(stringResource(R.string.buscar_eventos_ayuda)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = {
                            if (estado.busqueda.isNotEmpty()) {
                                TextButton(onClick = { onBusquedaChange("") }, colors = coloresBoton) {
                                    Text(stringResource(R.string.borrar_busqueda))
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            focusedLabelColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            cursorColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = estado.deporte == null,
                            onClick = { onDeporteChange(null) },
                            shape = RoundedCornerShape(24.dp),
                            colors = coloresFiltro,
                            label = { Text(stringResource(R.string.filtro_todos)) }
                        )
                        Deportes.opciones.forEach { deporte ->
                            FilterChip(
                                selected = estado.deporte == deporte,
                                onClick = { onDeporteChange(deporte) },
                                shape = RoundedCornerShape(24.dp),
                                colors = coloresFiltro,
                                label = { Text(deporte) }
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.eventos_para_ti),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (!estado.cargando && estado.errorGeneral == null) Text(
                            pluralStringResource(R.plurals.cantidad_eventos, estado.eventos.size, estado.eventos.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (estado.cargando) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Text(stringResource(R.string.eventos_cargando))
                    }
                }
            } else if (estado.errorGeneral != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text(estado.errorGeneral, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onReintentar, colors = coloresBoton) {
                            Text(stringResource(R.string.reintentar))
                        }
                    }
                }
            } else if (estado.eventos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.eventos_sin_resultados))
                            TextButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onRestablecerFiltros()
                                },
                                colors = coloresBoton
                            ) {
                                Text(stringResource(R.string.restablecer_filtros))
                            }
                        }
                    }
                }
            }
            items(estado.eventos, key = { it.id }) { evento ->
                TarjetaEvento(evento = evento, onVerEvento = { onAbrirEvento(evento.id) })
            }
        }
    }
}

@Preview(name = "Eventos", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PantallaEventosPreview() {
    DeportesEventTheme {
        PantallaEventos(
            estado = EventosUiState(eventos = RepositorioEventos.iniciales),
            onBusquedaChange = {},
            onDeporteChange = {},
            onRestablecerFiltros = {},
            onAbrirEvento = {},
            onCrearEvento = {},
            onReintentar = {}
        )
    }
}
