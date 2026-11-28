package com.example.deportesevent

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.UUID
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PerfilXanoInterfazTest {
    @get:Rule val interfaz = createAndroidComposeRule<MainActivity>()

    @Test fun cancelarEditarRecrearGuardarYRecuperarTrasNuevoAcceso() {
        interfaz.activityRule.scenario.onActivity {
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val correo = "perfil-android-${UUID.randomUUID()}@example.com"
        val nuevoCorreo = "perfil-nuevo-${UUID.randomUUID()}@example.com"
        val clave = UUID.randomUUID().toString()
        pulsar("Crear cuenta")
        escribir("Nombre", "Persona Perfil Android")
        escribir("Correo electrónico", correo)
        escribir("Contraseña", clave)
        escribir("Confirmar contraseña", clave)
        pulsar("Crear cuenta")
        esperar("¡Bienvenido!")
        Thread.sleep(2500)
        escribir("Contraseña", clave)
        pulsar("Iniciar sesión")
        esperar("Eventos para ti")
        pulsar("Mi perfil")
        esperar("Persona Perfil Android")
        pulsar("Editar")
        escribir("Nombre", "Borrador descartado")
        pulsar("Cancelar")
        esperar("Persona Perfil Android")
        interfaz.onNodeWithText("Borrador descartado").assertDoesNotExist()
        pulsar("Editar")
        escribir("Nombre", "Perfil Android Editado")
        escribir("Correo electrónico", nuevoCorreo)
        escribir("Ciudad", "Santiago")
        pulsar("▾")
        pulsar("Fútbol")
        escribir(interfaz.activity.getString(R.string.biografia), "Perfil sintético guardado en Xano.")
        interfaz.activityRule.scenario.recreate()
        interfaz.onNode(hasSetTextAction() and hasText("Nombre")).assertTextContains("Perfil Android Editado")
        pulsar("Guardar cambios")
        esperar("Editar")
        esperar("Perfil Android Editado")
        interfaz.onNodeWithText(nuevoCorreo).assertExists()
        interfaz.onNodeWithText("Santiago").assertExists()
        interfaz.onNodeWithText("Fútbol").assertExists()
        interfaz.onNodeWithText("Perfil sintético guardado en Xano.").assertExists()
        captura("guardado")
        interfaz.activityRule.scenario.recreate()
        esperar("Perfil Android Editado")
        // Un segundo guardado después de recrear comprueba que comparte la sesión retenida.
        pulsar("Editar")
        escribir(interfaz.activity.getString(R.string.biografia), "Segundo guardado tras recrear.")
        Thread.sleep(2500)
        pulsar("Guardar cambios")
        esperar("Editar")
        esperar("Segundo guardado tras recrear.")
        captura("recreado")
        pulsar("Cerrar sesión")
        esperar("¡Bienvenido!")
        escribir("Correo electrónico", correo)
        escribir("Contraseña", clave)
        Thread.sleep(2500)
        pulsar("Iniciar sesión")
        esperar("Correo o contraseña incorrectos.")
        escribir("Correo electrónico", nuevoCorreo)
        Thread.sleep(2500)
        pulsar("Iniciar sesión")
        esperar("Eventos para ti")
        pulsar("Mi perfil")
        esperar("Perfil Android Editado")
        interfaz.onNodeWithText(nuevoCorreo).assertExists()
        interfaz.onNodeWithText("Segundo guardado tras recrear.").assertExists()
        interfaz.onNodeWithText("Santiago").assertExists()
        interfaz.onNodeWithText("Fútbol").assertExists()
        captura("recuperado")
        pulsar("Cerrar sesión")
        esperar("¡Bienvenido!")
        captura("cerrado")
    }

    private fun escribir(etiqueta: String, valor: String) {
        interfaz.onNode(hasSetTextAction() and hasText(etiqueta)).performScrollTo().performTextReplacement(valor)
    }
    private fun pulsar(texto: String) {
        val nodo = interfaz.onNode(hasText(texto) and hasClickAction())
        if (texto !in listOf("Mi perfil", "Fútbol")) nodo.performScrollTo()
        nodo.performSemanticsAction(SemanticsActions.OnClick) { it() }
    }
    private fun esperar(texto: String) {
        interfaz.waitUntil(45_000) { interfaz.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun captura(nombre: String) {
        val imagen = interfaz.onRoot().captureToImage().asAndroidBitmap()
        File(interfaz.activity.getExternalFilesDir(null), "bloque4-$nombre.png").outputStream().use {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
