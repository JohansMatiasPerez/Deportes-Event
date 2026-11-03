package com.example.deportesevent.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R

@Composable
fun CampoTexto(
    valor: String,
    onValorChange: (String) -> Unit,
    etiqueta: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
    error: String? = null,
    habilitado: Boolean = true,
    unaLinea: Boolean = true,
    lineasMinimas: Int = 1
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        enabled = habilitado,
        modifier = modifier.fillMaxWidth(),
        label = { Text(etiqueta) },
        placeholder = { Text(placeholder) },
        isError = error != null,
        supportingText = {
            AnimatedVisibility(visible = error != null) {
                Text(error.orEmpty())
            }
        },
        singleLine = unaLinea,
        minLines = lineasMinimas,
        shape = RoundedCornerShape(12.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.secondary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedLabelColor = MaterialTheme.colorScheme.secondary,
            cursorColor = MaterialTheme.colorScheme.secondary
        )
    )
}

@Composable
fun CampoContrasena(
    valor: String,
    onValorChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    esConfirmacion: Boolean = false,
    habilitado: Boolean = true,
    placeholder: String? = null,
    imeAction: ImeAction = ImeAction.Done
) {
    var visible by remember { mutableStateOf(false) }

    CampoTexto(
        valor = valor,
        onValorChange = onValorChange,
        etiqueta = stringResource(
            if (esConfirmacion) R.string.confirmar_contrasena else R.string.contrasena
        ),
        placeholder = placeholder ?: stringResource(
            if (esConfirmacion) R.string.confirmacion_placeholder else R.string.contrasena_placeholder
        ),
        modifier = modifier,
        error = error,
        habilitado = habilitado,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        visualTransformation = if (visible) VisualTransformation.None
        else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }, enabled = habilitado) {
                Icon(
                    painter = painterResource(
                        if (visible) R.drawable.ic_ocultar_contrasena
                        else R.drawable.ic_mostrar_contrasena
                    ),
                    contentDescription = stringResource(
                        when {
                            esConfirmacion && visible -> R.string.ocultar_confirmacion
                            esConfirmacion -> R.string.mostrar_confirmacion
                            visible -> R.string.ocultar_contrasena
                            else -> R.string.mostrar_contrasena
                        }
                    ),
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
