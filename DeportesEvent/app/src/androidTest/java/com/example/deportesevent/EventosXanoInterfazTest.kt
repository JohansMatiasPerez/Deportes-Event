package com.example.deportesevent

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.deportesevent.remote.RetrofitInstance
import com.example.deportesevent.repository.RepositorioAutenticacion
import com.example.deportesevent.repository.RepositorioEventosRemotos
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventosXanoInterfazTest {
    @get:Rule val interfaz = createAndroidComposeRule<MainActivity>()

    @Test fun catalogoBusquedaActualizacionDetalleRecreacionYCierre() {
        try {
        interfaz.activityRule.scenario.onActivity {
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val correo = "catalogo-ui-${UUID.randomUUID()}@example.com"
        val clave = UUID.randomUUID().toString()
        val esperado = runBlocking {
            val acceso = RepositorioAutenticacion(RetrofitInstance.api)
            assertTrue(acceso.registrar("Persona Catálogo Interfaz", correo, clave))
            Thread.sleep(2500)
            assertNotNull(acceso.autenticar(correo, clave))
            Thread.sleep(2500)
            val listado = RepositorioEventosRemotos(RetrofitInstance.eventos) { acceso.token }.listar()
            acceso.cerrarSesion()
            listado.first { it.portada.startsWith("https://") }
        }
        escribir("Correo electrónico", correo)
        escribir("Contraseña", clave)
        Thread.sleep(3000)
        pulsar("Iniciar sesión")
        esperar("Actualizar eventos")
        interfaz.waitUntil(45_000) {
            interfaz.onAllNodesWithText("Cargando eventos…").fetchSemanticsNodes().isEmpty()
        }
        interfaz.onNodeWithText("Crear evento").assertIsEnabled()
        escribir("Buscar eventos", "consulta-sin-coincidencia-123456")
        interfaz.onNode(hasSetTextAction() and hasText("Buscar eventos")).performImeAction()
        esperarFinCarga()
        interfaz.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(interfaz.activity.getString(R.string.eventos_sin_resultados)))
        interfaz.onNodeWithText(interfaz.activity.getString(R.string.eventos_sin_resultados)).assertExists()
        captura("sin-resultados")
        escribir("Buscar eventos", esperado.nombre)
        interfaz.onNode(hasSetTextAction() and hasText("Buscar eventos")).performImeAction()
        esperarTarjeta(esperado.nombre)
        Thread.sleep(3000)
        pulsar("Actualizar eventos")
        esperarTarjeta(esperado.nombre)
        interfaz.onNode(tarjeta(esperado.nombre)).performScrollTo()
        captura("catalogo")
        Thread.sleep(3000)
        interfaz.onNode(tarjeta(esperado.nombre)).performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        esperar(interfaz.activity.getString(R.string.detalle_evento_titulo))
        esperar(esperado.nombre)
        interfaz.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(esperado.descripcion))
        interfaz.onNodeWithText(esperado.descripcion).assertExists()
        captura("detalle")
        Thread.sleep(3000)
        interfaz.activityRule.scenario.recreate()
        esperar(interfaz.activity.getString(R.string.detalle_evento_titulo))
        esperar(esperado.nombre)
        interfaz.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(esperado.descripcion))
        interfaz.onNodeWithText(esperado.descripcion).assertExists()
        interfaz.onNodeWithText(esperado.nombre).assertExists()
        captura("recreado")
        interfaz.onNodeWithContentDescription(interfaz.activity.getString(R.string.volver_a_eventos)).performClick()
        esperar("Actualizar eventos")
        pulsar("Mi perfil", desplazar = false)
        pulsar("Cerrar sesión")
        esperar("¡Bienvenido!")
        captura("cerrado")
        } catch (error: Throwable) {
            captura("fallo")
            throw error
        }
    }

    private fun escribir(etiqueta: String, valor: String) {
        interfaz.onNode(hasSetTextAction() and hasText(etiqueta)).performScrollTo().performTextReplacement(valor)
    }
    private fun pulsar(texto: String, desplazar: Boolean = true) {
        val nodo = interfaz.onNode(hasText(texto) and hasClickAction())
        if (desplazar) nodo.performScrollTo()
        nodo.performSemanticsAction(SemanticsActions.OnClick) { it() }
    }
    private fun esperar(texto: String) {
        interfaz.waitUntil(45_000) { interfaz.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun tarjeta(nombre: String) = hasText(nombre) and hasClickAction() and !hasSetTextAction()
    private fun esperarTarjeta(nombre: String) {
        esperarFinCarga()
        interfaz.onNode(hasScrollToNodeAction()).performScrollToNode(tarjeta(nombre))
        interfaz.onNode(tarjeta(nombre)).assertExists()
    }
    private fun esperarFinCarga() {
        interfaz.waitUntil(45_000) {
            interfaz.onAllNodes(hasText("Actualizar eventos") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }
    private fun captura(nombre: String) {
        val imagen = interfaz.onRoot().captureToImage().asAndroidBitmap()
        val intento = InstrumentationRegistry.getArguments().getString("bloque5_intento", "manual")
        File(interfaz.activity.getExternalFilesDir(null), "bloque5-$intento-$nombre.png").outputStream().use {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
