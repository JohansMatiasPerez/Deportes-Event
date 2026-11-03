package com.example.deportesevent.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.model.Deportes
import com.example.deportesevent.model.PerfilUiState
import com.example.deportesevent.ui.components.AvatarIniciales
import com.example.deportesevent.ui.components.BotonPrincipal
import com.example.deportesevent.ui.components.BotonSecundario
import com.example.deportesevent.ui.components.CampoTexto

@Composable
fun PantallaEditarPerfil(
    estado: PerfilUiState,
    onNombreChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onCiudadChange: (String) -> Unit,
    onDeporteChange: (String) -> Unit,
    onBiografiaChange: (String) -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AvatarIniciales(estado.nombre)
                Column {
                    Text(stringResource(R.string.perfil_deportivo), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.perfil_invitacion),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            CampoTexto(
                valor = estado.nombre,
                onValorChange = onNombreChange,
                etiqueta = stringResource(R.string.nombre),
                placeholder = stringResource(R.string.nombre_placeholder),
                error = estado.errores.nombre,
                habilitado = !estado.guardando,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            CampoTexto(
                valor = estado.correo,
                onValorChange = onCorreoChange,
                etiqueta = stringResource(R.string.correo_electronico),
                placeholder = stringResource(R.string.correo_placeholder),
                error = estado.errores.correo,
                habilitado = !estado.guardando,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email, imeAction = ImeAction.Next
                )
            )
            CampoTexto(
                valor = estado.ciudad,
                onValorChange = onCiudadChange,
                etiqueta = stringResource(R.string.ciudad),
                placeholder = stringResource(R.string.ciudad_placeholder),
                error = estado.errores.ciudad,
                habilitado = !estado.guardando,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            SelectorDeporte(estado.deporte, estado.errores.deporte, !estado.guardando, onDeporteChange)
            CampoTexto(
                valor = estado.biografia,
                onValorChange = onBiografiaChange,
                etiqueta = stringResource(R.string.biografia),
                placeholder = stringResource(R.string.biografia_placeholder),
                error = estado.errores.biografia,
                habilitado = !estado.guardando,
                unaLinea = false,
                lineasMinimas = 3
            )
            Text(
                stringResource(R.string.contador_biografia, estado.biografia.length),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AnimatedVisibility(visible = estado.errorGeneral != null) {
                Text(estado.errorGeneral.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
            BotonPrincipal(
                texto = stringResource(
                    if (estado.guardando) R.string.guardando_cambios else R.string.guardar_cambios
                ),
                onClick = onGuardar,
                habilitado = !estado.guardando
            )
            BotonSecundario(
                texto = stringResource(R.string.cancelar),
                onClick = onCancelar,
                habilitado = !estado.guardando
            )
        }
    }
}

@Composable
private fun SelectorDeporte(valor: String, error: String?, habilitado: Boolean, onSeleccionar: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.deporte_favorito), style = MaterialTheme.typography.bodySmall)
        Box {
            OutlinedButton(
                onClick = { abierto = true },
                enabled = habilitado,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(valor, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                Text("▾", color = MaterialTheme.colorScheme.secondary)
            }
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                Deportes.opciones.forEach { deporte ->
                    DropdownMenuItem(
                        text = { Text(deporte) },
                        onClick = {
                            abierto = false
                            onSeleccionar(deporte)
                        }
                    )
                }
            }
        }
        AnimatedVisibility(visible = error != null) {
            Text(
                error.orEmpty(), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
