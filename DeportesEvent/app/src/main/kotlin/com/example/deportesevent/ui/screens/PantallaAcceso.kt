package com.example.deportesevent.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.model.AccesoErrores
import com.example.deportesevent.ui.components.BotonPrincipal
import com.example.deportesevent.ui.components.BotonSecundario
import com.example.deportesevent.ui.components.CampoContrasena
import com.example.deportesevent.ui.components.CampoTexto
import com.example.deportesevent.ui.components.EncabezadoMarca
import com.example.deportesevent.ui.theme.DeportesEventTheme

@Composable
fun PantallaAcceso(
    correo: String,
    contrasena: String,
    onCorreoChange: (String) -> Unit,
    onContrasenaChange: (String) -> Unit,
    onIniciarSesion: () -> Unit,
    onCrearCuenta: () -> Unit,
    modifier: Modifier = Modifier,
    errores: AccesoErrores = AccesoErrores(),
    comprobando: Boolean = false,
    errorGeneral: String? = null
) {
    Column(
        modifier = modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(20.dp)
        ) {
            EncabezadoMarca()
            Spacer(Modifier.height(32.dp))
            Text(
                stringResource(R.string.acceso_lema),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.acceso_titulo),
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.acceso_descripcion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            ImagenBienvenida()
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.acceso_bienvenida),
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.acceso_invitacion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(
                    valor = correo,
                    onValorChange = onCorreoChange,
                    etiqueta = stringResource(R.string.correo_electronico),
                    placeholder = stringResource(R.string.correo_placeholder),
                    error = errores.correo,
                    habilitado = !comprobando,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    )
                )
                CampoContrasena(
                    valor = contrasena,
                    onValorChange = onContrasenaChange,
                    error = errores.contrasena,
                    habilitado = !comprobando
                )
            }
            AnimatedVisibility(visible = errorGeneral != null) {
                Text(errorGeneral.orEmpty(), modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(24.dp))
            BotonPrincipal(
                texto = stringResource(
                    if (comprobando) R.string.comprobando_acceso else R.string.iniciar_sesion
                ),
                onClick = onIniciarSesion,
                habilitado = !comprobando
            )
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.acceso_sin_cuenta),
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            BotonSecundario(
                texto = stringResource(R.string.crear_cuenta),
                onClick = onCrearCuenta,
                habilitado = !comprobando
            )
        }
    }
}

@Composable
private fun ImagenBienvenida() {
    Box(modifier = Modifier.fillMaxWidth().aspectRatio(2.06f).clip(RoundedCornerShape(18.dp))) {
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

@Preview(name = "Acceso", showBackground = true, widthDp = 360, heightDp = 900)
@Preview(name = "Texto ampliado", showBackground = true, widthDp = 320, heightDp = 640, fontScale = 1.3f)
@Preview(name = "Horizontal", showBackground = true, widthDp = 640, heightDp = 360)
@Composable
private fun PantallaAccesoPreview() {
    DeportesEventTheme {
        PantallaAcceso("", "", {}, {}, {}, {})
    }
}
