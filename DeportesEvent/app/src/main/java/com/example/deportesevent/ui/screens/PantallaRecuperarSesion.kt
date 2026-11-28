package com.example.deportesevent.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.deportesevent.R
import com.example.deportesevent.ui.components.EncabezadoMarca

@Composable
fun PantallaRecuperarSesion(error: String?, onReintentar: () -> Unit, onOtraCuenta: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EncabezadoMarca()
        if (error == null) {
            CircularProgressIndicator()
            Text(stringResource(R.string.sesion_recuperando), style = MaterialTheme.typography.titleMedium)
        } else {
            Text(error, style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onReintentar) { Text(stringResource(R.string.sesion_reintentar)) }
            TextButton(onClick = onOtraCuenta) { Text(stringResource(R.string.sesion_otra_cuenta)) }
        }
    }
}
