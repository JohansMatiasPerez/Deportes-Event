package com.example.deportesevent.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.model.RegistroUiState
import com.example.deportesevent.ui.components.BotonPrincipal
import com.example.deportesevent.ui.components.BotonSecundario
import com.example.deportesevent.ui.components.CampoContrasena
import com.example.deportesevent.ui.components.CampoTexto
import com.example.deportesevent.ui.theme.DeportesEventTheme

@Composable
fun PantallaRegistro(
    estado: RegistroUiState,
    onNombreChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onContrasenaChange: (String) -> Unit,
    onConfirmacionChange: (String) -> Unit,
    onCrearCuenta: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onVolver, enabled = !estado.guardando) {
                    Icon(
                        painter = painterResource(R.drawable.ic_volver),
                        contentDescription = stringResource(R.string.volver_al_acceso)
                    )
                }
                Text(
                    stringResource(R.string.crear_cuenta),
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                    style = MaterialTheme.typography.titleMedium
                )
                Image(
                    painter = painterResource(R.drawable.logo_deportes_event),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.height(32.dp))
            Text(
                stringResource(R.string.acceso_lema),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.registro_titulo),
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.registro_descripcion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            ImagenRegistro()
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(
                    valor = estado.nombre,
                    onValorChange = onNombreChange,
                    etiqueta = stringResource(R.string.nombre),
                    placeholder = stringResource(R.string.nombre_placeholder),
                    error = estado.errores.nombre,
                    habilitado = !estado.guardando,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )
                CampoTexto(
                    valor = estado.correo,
                    onValorChange = onCorreoChange,
                    etiqueta = stringResource(R.string.correo_electronico),
                    placeholder = stringResource(R.string.correo_placeholder),
                    error = estado.errores.correo,
                    habilitado = !estado.guardando,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    )
                )
                CampoContrasena(
                    valor = estado.contrasena,
                    onValorChange = onContrasenaChange,
                    error = estado.errores.contrasena,
                    habilitado = !estado.guardando,
                    placeholder = stringResource(R.string.registro_contrasena_placeholder),
                    imeAction = ImeAction.Next
                )
                Text(
                    stringResource(R.string.registro_ayuda_contrasena),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CampoContrasena(
                    valor = estado.confirmacion,
                    onValorChange = onConfirmacionChange,
                    error = estado.errores.confirmacion,
                    esConfirmacion = true,
                    habilitado = !estado.guardando
                )
            }
            AnimatedVisibility(visible = estado.errorGeneral != null) {
                Text(estado.errorGeneral.orEmpty(), modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(24.dp))
            BotonPrincipal(
                texto = stringResource(
                    if (estado.guardando) R.string.creando_cuenta else R.string.crear_cuenta
                ),
                onClick = onCrearCuenta,
                habilitado = !estado.guardando
            )
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.registro_con_cuenta),
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            BotonSecundario(
                texto = stringResource(R.string.iniciar_sesion),
                onClick = onVolver,
                habilitado = !estado.guardando
            )
        }
    }
}

@Composable
private fun ImagenRegistro() {
    Box(Modifier.fillMaxWidth().aspectRatio(3.3f).clip(RoundedCornerShape(18.dp))) {
        Image(
            painter = painterResource(R.drawable.imagen_bienvenida),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)))
            )
        )
        Text(
            stringResource(R.string.acceso_imagen_lema),
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Preview(name = "Crear cuenta", showBackground = true, widthDp = 360, heightDp = 900)
@Preview(name = "Registro con texto ampliado", showBackground = true, widthDp = 320, heightDp = 640, fontScale = 1.3f)
@Composable
private fun PantallaRegistroPreview() {
    DeportesEventTheme {
        PantallaRegistro(RegistroUiState(), {}, {}, {}, {}, {}, {})
    }
}
