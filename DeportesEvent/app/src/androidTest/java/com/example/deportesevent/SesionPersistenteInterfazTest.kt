package com.example.deportesevent

import android.graphics.Bitmap
import android.os.Build
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.deportesevent.remote.RetrofitInstance
import com.example.deportesevent.repository.RepositorioAutenticacion
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Ejecutar las tres fases por separado, deteniendo el proceso entre ellas. */
@RunWith(AndroidJUnit4::class)
class SesionPersistenteInterfazTest {
    @get:Rule val interfaz = createAndroidComposeRule<MainActivity>()
    private val archivo get() = File(interfaz.activity.noBackupFilesDir, "sesion/token.bin")

    @Test fun fase1AccedeYCerrarActividadConservaLaSesion() {
        preparar()
        esperar("Iniciar sesión")
        val correo = "sesion-ui-${UUID.randomUUID()}@example.com"
        val clave = UUID.randomUUID().toString()
        runBlocking {
            assertTrue(RepositorioAutenticacion(RetrofitInstance.api).registrar("Persona Sesión Persistente", correo, clave))
        }
        Thread.sleep(2500)
        interfaz.onNode(hasSetTextAction() and hasText("Correo electrónico")).performScrollTo().performTextReplacement(correo)
        interfaz.onNode(hasSetTextAction() and hasText("Contraseña")).performScrollTo().performTextReplacement(clave)
        pulsar("Iniciar sesión")
        esperar("Actualizar eventos")
        pulsar("Mi perfil", false)
        esperar("Persona Sesión Persistente")
        assertTrue(archivo.isFile)
        val ruta = archivo.absolutePath
        captura("1-acceso")
        interfaz.activityRule.scenario.close()
        assertTrue(File(ruta).isFile)
    }

    @Test fun fase2TrasDetenerProcesoRestauraYPermiteCerrarSesion() {
        preparar()
        esperar("Actualizar eventos")
        pulsar("Mi perfil", false)
        esperar("Persona Sesión Persistente")
        captura("2-restaurada")
        pulsar("Cerrar sesión")
        esperar("Iniciar sesión")
        assertFalse(archivo.exists())
        assertEquals("", interfaz.onNode(hasSetTextAction() and hasText("Contraseña"))
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        captura("2-cerrada")
    }

    @Test fun fase3TrasOtroReinicioNoRecuperaLaSesionCerrada() {
        preparar()
        esperar("Iniciar sesión")
        assertFalse(archivo.exists())
        interfaz.onAllNodesWithText("Actualizar eventos").assertCountEquals(0)
        captura("3-acceso-sin-sesion")
    }

    private fun preparar() {
        check(Build.MODEL.contains("sdk")) { "Recorrido reservado al emulador de pruebas." }
        interfaz.activityRule.scenario.onActivity {
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    private fun esperar(texto: String) {
        interfaz.waitUntil(60_000) { interfaz.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun pulsar(texto: String, desplazar: Boolean = true) {
        val nodo = interfaz.onNode(hasText(texto) and hasClickAction())
        if (desplazar) nodo.performScrollTo()
        nodo.performSemanticsAction(SemanticsActions.OnClick) { it() }
    }
    private fun captura(nombre: String) {
        val instrumento = InstrumentationRegistry.getInstrumentation()
        val imagen = instrumento.uiAutomation.takeScreenshot()
        File(instrumento.targetContext.getExternalFilesDir(null), "sesion-$nombre.png").outputStream().use {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        imagen.recycle()
    }
}
