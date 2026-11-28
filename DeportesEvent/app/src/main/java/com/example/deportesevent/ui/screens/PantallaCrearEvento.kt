package com.example.deportesevent.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.model.CrearEventoUiState
import com.example.deportesevent.model.Deportes
import com.example.deportesevent.model.FechaHoraEvento
import com.example.deportesevent.model.UbicacionEvento
import com.example.deportesevent.model.LugarEncontrado
import com.example.deportesevent.ui.components.BotonPrincipal
import com.example.deportesevent.ui.components.BotonSecundario
import com.example.deportesevent.ui.components.CampoTexto
import com.example.deportesevent.ui.components.PortadaEvento
import com.example.deportesevent.ui.components.MapaEvento

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCrearEvento(
    estado: CrearEventoUiState,
    onNombreChange: (String) -> Unit,
    onDeporteChange: (String) -> Unit,
    onPortadaChange: (String) -> Unit,
    onFechaChange: (String) -> Unit,
    onHoraChange: (String) -> Unit,
    onLugarChange: (String) -> Unit,
    onUbicacionChange: (UbicacionEvento) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onPublicar: () -> Unit,
    onCancelar: () -> Unit,
    onVerEvento: () -> Unit,
    onVerCatalogo: () -> Unit,
    onImagenSeleccionada: (String?) -> Unit,
    onErrorImagen: () -> Unit,
    onTomarFoto: () -> Unit = {},
    onCamaraLanzada: (String) -> Unit = {},
    onFotoRecibida: (String?, Boolean) -> Unit = { _, _ -> },
    onErrorCamara: (String?) -> Unit = {},
    onBuscarLugar: () -> Unit = {},
    onSeleccionarLugar: (LugarEncontrado) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var menuPortada by remember { mutableStateOf(false) }
    var menuDeporte by remember { mutableStateOf(false) }
    var fechaAbierta by rememberSaveable { mutableStateOf(false) }
    var horaAbierta by rememberSaveable { mutableStateOf(false) }
    val habilitado = !estado.publicando && !estado.cargandoImagen && !estado.capturandoFoto && estado.publicado == null
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        onImagenSeleccionada(uri?.toString())
    }
    var uriLanzada by rememberSaveable { mutableStateOf<String?>(null) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val uri = uriLanzada
        uriLanzada = null
        onFotoRecibida(uri, tomada)
    }
    LaunchedEffect(estado.fotoPendiente, estado.camaraLanzada) {
        val uri = estado.fotoPendiente
        if (uri != null && !estado.camaraLanzada) {
            uriLanzada = uri
            onCamaraLanzada(uri)
            try {
                camara.launch(Uri.parse(uri))
            } catch (_: ActivityNotFoundException) {
                uriLanzada = null
                onErrorCamara(uri)
            } catch (_: SecurityException) {
                uriLanzada = null
                onErrorCamara(uri)
            }
        }
    }
    val coloresAccion = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
    val foco = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    val prepararSelector: () -> Unit = {
        foco.clearFocus()
        teclado?.hide()
    }

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.crear_evento_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.imagen_evento), style = MaterialTheme.typography.titleMedium)
            if (estado.portada.isNotBlank()) {
                PortadaEvento(
                    portada = estado.portada,
                    modifier = Modifier.fillMaxWidth().aspectRatio(2.5f).clip(RoundedCornerShape(16.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                    shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.portada_invitacion), Modifier.padding(16.dp))
                    }
                }
            }
            BotonSecundario(
                texto = stringResource(if (estado.cargandoImagen) R.string.cargando_imagen else R.string.elegir_galeria),
                habilitado = habilitado,
                onClick = {
                    prepararSelector()
                    try {
                        galeria.launch("image/*")
                    } catch (_: ActivityNotFoundException) {
                        onErrorImagen()
                    } catch (_: SecurityException) {
                        onErrorImagen()
                    }
                }
            )
            BotonSecundario(
                texto = stringResource(if (estado.capturandoFoto) R.string.abriendo_camara else R.string.tomar_foto),
                habilitado = habilitado,
                onClick = { prepararSelector(); onTomarFoto() }
            )
            Box {
                SelectorEvento(
                    etiqueta = stringResource(R.string.portada_incluida),
                    valor = if (estado.portada in Deportes.opciones) estado.portada else stringResource(R.string.elegir_portada),
                    error = estado.errores.portada, habilitado = habilitado,
                    modifier = Modifier.testTag("selector_portada"),
                    onClick = { prepararSelector(); menuPortada = true }
                )
                DropdownMenu(expanded = menuPortada, onDismissRequest = { menuPortada = false }) {
                    Deportes.opciones.forEach { portada ->
                        DropdownMenuItem(text = { Text(portada) }, onClick = {
                            menuPortada = false
                            onPortadaChange(portada)
                        })
                    }
                }
            }
            CampoTexto(
                valor = estado.nombre, onValorChange = onNombreChange,
                etiqueta = stringResource(R.string.nombre_evento), placeholder = stringResource(R.string.nombre_evento_ayuda),
                error = estado.errores.nombre, habilitado = habilitado,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            Box {
                SelectorEvento(
                    etiqueta = stringResource(R.string.deporte_evento),
                    valor = estado.deporte.ifBlank { stringResource(R.string.seleccionar_deporte) },
                    error = estado.errores.deporte, habilitado = habilitado,
                    modifier = Modifier.testTag("selector_deporte"),
                    onClick = { prepararSelector(); menuDeporte = true }
                )
                DropdownMenu(expanded = menuDeporte, onDismissRequest = { menuDeporte = false }) {
                    Deportes.opciones.forEach { deporte ->
                        DropdownMenuItem(text = { Text(deporte) }, onClick = {
                            menuDeporte = false
                            onDeporteChange(deporte)
                        })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectorEvento(
                    etiqueta = stringResource(R.string.fecha_evento),
                    valor = estado.fecha.ifBlank { stringResource(R.string.fecha_evento_ayuda) },
                    error = estado.errores.fecha, habilitado = habilitado,
                    modifier = Modifier.weight(1f).testTag("selector_fecha"),
                    onClick = { prepararSelector(); fechaAbierta = true }
                )
                SelectorEvento(
                    etiqueta = stringResource(R.string.hora_evento),
                    valor = estado.hora.ifBlank { stringResource(R.string.hora_evento_ayuda) },
                    error = estado.errores.hora, habilitado = habilitado,
                    modifier = Modifier.weight(1f).testTag("selector_hora"),
                    onClick = { prepararSelector(); horaAbierta = true }
                )
            }
            Text(stringResource(R.string.horario_dispositivo), style = MaterialTheme.typography.bodySmall)
            CampoTexto(
                valor = estado.lugar, onValorChange = onLugarChange,
                etiqueta = stringResource(R.string.lugar_evento), placeholder = stringResource(R.string.lugar_evento_ayuda),
                error = estado.errores.lugar, habilitado = habilitado,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            OutlinedButton(
                onClick = { prepararSelector(); onBuscarLugar() },
                enabled = habilitado && !estado.buscandoLugar,
                modifier = Modifier.fillMaxWidth().testTag("buscar_lugar")
            ) {
                Text(stringResource(if (estado.buscandoLugar) R.string.lugar_buscando else R.string.lugar_buscar))
            }
            estado.mensajeLugar?.let { mensaje ->
                Text(mensaje, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (estado.resultadosLugar.isNotEmpty()) {
                Text(stringResource(R.string.lugar_elige_resultado), style = MaterialTheme.typography.bodySmall)
                estado.resultadosLugar.forEach { resultado ->
                    OutlinedButton(
                        onClick = { onSeleccionarLugar(resultado) },
                        enabled = habilitado,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(resultado.nombre) }
                }
            }
            MapaEvento(
                ubicacion = estado.ubicacion,
                titulo = estado.lugar,
                modifier = Modifier.fillMaxWidth(),
                onSeleccionar = if (habilitado) onUbicacionChange else null,
                revisionMapa = estado.revisionMapa
            )
            CampoTexto(
                valor = estado.descripcion, onValorChange = onDescripcionChange,
                etiqueta = stringResource(R.string.descripcion_evento), placeholder = stringResource(R.string.descripcion_evento_ayuda),
                error = estado.errores.descripcion, habilitado = habilitado, unaLinea = false, lineasMinimas = 3
            )
            Text(
                stringResource(R.string.contador_descripcion_evento, estado.descripcion.length),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AnimatedVisibility(estado.errorGeneral != null) {
                Text(estado.errorGeneral.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
            BotonPrincipal(
                texto = stringResource(if (estado.publicando) R.string.publicando_evento else R.string.publicar_evento),
                onClick = onPublicar, habilitado = habilitado
            )
            BotonSecundario(stringResource(R.string.cancelar), onClick = onCancelar, habilitado = habilitado)
        }
    }

    if (fechaAbierta) {
        val hoy = FechaHoraEvento.fechaParaSelector(FechaHoraEvento.hoy(System.currentTimeMillis()))!!
        val selector = rememberDatePickerState(
            initialSelectedDateMillis = FechaHoraEvento.fechaParaSelector(estado.fecha),
            initialDisplayedMonthMillis = FechaHoraEvento.fechaParaSelector(estado.fecha) ?: hoy,
            selectableDates = remember(hoy) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= hoy
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { fechaAbierta = false },
            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            confirmButton = {
                TextButton(onClick = {
                    selector.selectedDateMillis?.let { onFechaChange(FechaHoraEvento.fechaDesdeSelector(it)) }
                    fechaAbierta = false
                }, enabled = selector.selectedDateMillis != null, colors = coloresAccion) {
                    Text(stringResource(R.string.aceptar))
                }
            },
            dismissButton = { TextButton(onClick = { fechaAbierta = false }, colors = coloresAccion) { Text(stringResource(R.string.cancelar)) } }
        ) {
            DatePicker(state = selector, colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface))
        }
    }
    if (horaAbierta) {
        val partes = estado.hora.split(":")
        val selector = rememberTimePickerState(
            initialHour = partes.firstOrNull()?.toIntOrNull() ?: 10,
            initialMinute = partes.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { horaAbierta = false }, title = { Text(stringResource(R.string.hora_evento)) },
            containerColor = MaterialTheme.colorScheme.surface,
            text = { TimeInput(state = selector) },
            confirmButton = {
                TextButton(onClick = {
                    onHoraChange(FechaHoraEvento.hora(selector.hour, selector.minute))
                    horaAbierta = false
                }, colors = coloresAccion) { Text(stringResource(R.string.aceptar)) }
            },
            dismissButton = { TextButton(onClick = { horaAbierta = false }, colors = coloresAccion) { Text(stringResource(R.string.cancelar)) } }
        )
    }
    estado.publicado?.let { evento ->
        AlertDialog(
            onDismissRequest = onVerCatalogo,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.evento_creado)) },
            text = { Text(stringResource(R.string.evento_creado_descripcion, evento.nombre)) },
            confirmButton = { TextButton(onClick = onVerEvento, colors = coloresAccion) { Text(stringResource(R.string.abrir_evento_creado)) } },
            dismissButton = { TextButton(onClick = onVerCatalogo, colors = coloresAccion) { Text(stringResource(R.string.volver_a_eventos)) } }
        )
    }
}

@Composable
private fun SelectorEvento(
    etiqueta: String,
    valor: String,
    error: String?,
    habilitado: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(
            onClick = onClick, enabled = habilitado,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (error == null) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error)
        ) {
            Text(valor, color = MaterialTheme.colorScheme.onSurface)
        }
        AnimatedVisibility(error != null) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
