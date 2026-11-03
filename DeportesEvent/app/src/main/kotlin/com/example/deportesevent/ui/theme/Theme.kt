package com.example.deportesevent.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColoresDeportesEvent = lightColorScheme(
    primary = VerdePrincipal,
    onPrimary = TextoSobreVerde,
    primaryContainer = VerdeSuave,
    onPrimaryContainer = TextoPrincipal,
    secondary = VerdeOscuro,
    onSecondary = Color.White,
    secondaryContainer = VerdeSuave,
    onSecondaryContainer = TextoPrincipal,
    background = Color.White,
    onBackground = TextoPrincipal,
    surface = Color.White,
    onSurface = TextoPrincipal,
    surfaceVariant = VerdeSuave,
    onSurfaceVariant = TextoSecundario,
    outline = TextoSecundario,
    outlineVariant = BordeSuave,
    error = RojoError,
    onError = Color.White
)

@Composable
fun DeportesEventTheme(content: @Composable () -> Unit) {

    MaterialTheme(
        colorScheme = ColoresDeportesEvent,
        typography = Typography,
        content = content
    )
}