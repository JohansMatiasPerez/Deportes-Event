package com.example.deportesevent

import android.view.WindowManager
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.UUID
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AutenticacionXanoInterfazTest {
    @get:Rule val interfaz = createAndroidComposeRule<MainActivity>()

    @Test fun registroAccesoIncorrectoAccesoCorrectoYCierre() {
        interfaz.activityRule.scenario.onActivity {
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val correo = "android-${UUID.randomUUID()}@example.com"
        val clave = UUID.randomUUID().toString()
        pulsar("Crear cuenta")
        escribir("Nombre", "Persona Android Retrofit")
        escribir("Correo electrónico", correo)
        escribir("Contraseña", clave)
        escribir("Confirmar contraseña", clave)
        pulsar("Crear cuenta")
        esperar("¡Bienvenido!")
        escribir("Contraseña", "Incorrecta123")
        pulsar("Iniciar sesión")
        esperar("Correo o contraseña incorrectos.")
        guardarCaptura("clave-incorrecta")
        escribir("Contraseña", clave)
        pulsar("Iniciar sesión")
        esperar("Eventos para ti")
        pulsar("Mi perfil")
        esperar("Persona Android Retrofit")
        interfaz.onNodeWithText(correo).assertExists()
        interfaz.onNode(hasText("Editar") and hasClickAction()).assertIsEnabled()
        guardarCaptura("perfil")
        interfaz.activityRule.scenario.recreate()
        esperar("Persona Android Retrofit")
        guardarCaptura("perfil-recreado")
        pulsar("Cerrar sesión")
        esperar("¡Bienvenido!")
        interfaz.onNodeWithText("Persona Android Retrofit").assertDoesNotExist()
        assertEquals("", interfaz.onNode(hasSetTextAction() and hasText("Contraseña"))
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        guardarCaptura("sesion-cerrada")
    }

    private fun escribir(etiqueta: String, valor: String) {
        interfaz.onNode(hasSetTextAction() and hasText(etiqueta))
            .performScrollTo().performTextReplacement(valor)
    }
    private fun pulsar(texto: String) {
        val nodo = interfaz.onNode(hasText(texto) and hasClickAction())
        when (texto) {
            "Mi perfil" -> Unit
            else -> nodo.performScrollTo()
        }
        nodo.performSemanticsAction(SemanticsActions.OnClick) { it() }
    }
    private fun esperar(texto: String) {
        interfaz.waitUntil(45_000) { interfaz.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun guardarCaptura(nombre: String) {
        val imagen = interfaz.onRoot().captureToImage().asAndroidBitmap()
        File(interfaz.activity.getExternalFilesDir(null), "bloque3-$nombre.png").outputStream().use {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
