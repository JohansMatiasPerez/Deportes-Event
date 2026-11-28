package com.example.deportesevent

import android.content.Context
import android.content.ContentValues
import android.graphics.Color
import android.provider.MediaStore
import android.graphics.Bitmap
import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityNodeInfo
import android.os.SystemClock
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.deportesevent.model.FechaHoraEvento
import com.example.deportesevent.repository.RepositorioEventos
import com.example.deportesevent.repository.preferenciasEventos
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

import com.example.deportesevent.remote.RetrofitInstance
import com.example.deportesevent.repository.RepositorioAutenticacion
import com.example.deportesevent.repository.RepositorioEventosRemotos
import java.util.UUID
import kotlinx.coroutines.delay

@RunWith(AndroidJUnit4::class)
class PublicacionXanoInterfazTest {
    @get:Rule val interfaz = createAndroidComposeRule<MainActivity>()

    @Test fun validaBorradorPublicaGaleriaYRecuperaDesdeXano() {
        var acceso: RepositorioAutenticacion? = null
        try {
            interfaz.activityRule.scenario.onActivity { it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            val correo = "publicacion-ui-${UUID.randomUUID()}@example.com"
            val clave = UUID.randomUUID().toString()
            val nombre = "PublicacionUI-${System.currentTimeMillis()}"
            val sesion = RepositorioAutenticacion(RetrofitInstance.api)
            acceso = sesion
            val usuario = runBlocking {
                assertTrue(sesion.registrar("Persona Publicación Interfaz", correo, clave))
                delay(2500)
                sesion.autenticar(correo, clave)!!
            }
            escribir("Correo electrónico", correo); escribir("Contraseña", clave)
            Thread.sleep(3000); pulsar("Iniciar sesión"); esperarCatalogo()
            pulsar("Crear evento")
            escribir("Nombre del evento", "Borrador remoto")
            pulsar("Publicar evento")
            interfaz.onNodeWithText("Ingresa la descripción.").assertExists()
            interfaz.activityRule.scenario.recreate()
            interfaz.onNode(hasSetTextAction() and hasText("Borrador remoto")).assertExists()
            captura("validacion")
            pulsar("Cancelar"); esperarCatalogo(); pulsar("Crear evento")
            interfaz.onNodeWithText("Borrador remoto").assertDoesNotExist()
            escribir("Nombre del evento", nombre)
            val origen = crearImagenPublicacion(interfaz.activity, "$nombre.png")
            pulsar("Elegir de galería"); esperarSelector(); seleccionarArchivo("$nombre.png"); esperarImagen()
            interfaz.activity.contentResolver.delete(origen, null, null)
            selector("deporte").performScrollTo().performClick()
            interfaz.onNode(hasText("Running") and hasAnyAncestor(isPopup())).performClick()
            elegirFecha()
            selector("hora").performScrollTo().performClick()
            interfaz.onNode(hasText("Aceptar") and hasAnyAncestor(isDialog())).performClick()
            escribir("Lugar del encuentro", "Lugar sintético Santiago")
            escribir("Descripción", "Evento sintético publicado desde el formulario Android.")
            interfaz.activityRule.scenario.recreate()
            interfaz.onNode(hasSetTextAction() and hasText(nombre)).assertExists()
            selector("portada").performScrollTo(); captura("formulario")
            pulsar("Publicar evento"); esperar("Evento creado"); captura("confirmacion")
            interfaz.activityRule.scenario.recreate(); esperar("Evento creado")
            val publicado = runBlocking {
                delay(2500)
                RepositorioEventosRemotos(RetrofitInstance.eventos) { sesion.token }.listar().single { it.nombre == nombre }
            }
            assertTrue(publicado.id.startsWith("xano:")); assertEquals(usuario.id, publicado.organizadorId)
            assertTrue(publicado.portada.startsWith("https://")); assertTrue(publicado.participantes.isEmpty())
            interfaz.onNode(hasText("Ver evento") and hasAnyAncestor(isDialog())).performClick()
            esperar(nombre)
            interfaz.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(publicado.descripcion))
            interfaz.onNodeWithText(publicado.descripcion).assertExists(); captura("detalle")
            interfaz.activityRule.scenario.recreate(); esperar(nombre)
            interfaz.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(publicado.descripcion))
            interfaz.onNodeWithText(publicado.descripcion).assertExists(); captura("recreado")
            interfaz.onNodeWithContentDescription("Volver a eventos").performClick(); esperarCatalogo()
            escribir("Buscar eventos", nombre)
            interfaz.onNode(hasSetTextAction() and hasText("Buscar eventos")).performImeAction()
            interfaz.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(nombre) and hasClickAction() and !hasSetTextAction())
            interfaz.onNodeWithText("1 evento").assertExists(); captura("catalogo")
            pulsar("Mi perfil"); pulsar("Cerrar sesión"); esperar("¡Bienvenido!"); captura("cerrado")
        } catch (error: Throwable) {
            runCatching { captura("fallo") }; throw error
        } finally { acceso?.cerrarSesion() }
    }

    private fun crearImagenPublicacion(contexto: Context, nombre: String): Uri {
        val uri = requireNotNull(contexto.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, nombre)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/DeportesEventPruebas")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }))
        val imagen = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(35, 135, 65))
            for (x in 300..340) for (y in 0 until height) setPixel(x, y, Color.WHITE)
        }
        contexto.contentResolver.openOutputStream(uri)!!.use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        imagen.recycle()
        contexto.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        return uri
    }

    private fun esperarCatalogo() = interfaz.waitUntil(45_000) {
        interfaz.onAllNodes(hasText("Actualizar eventos") and isEnabled()).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
    }

    private fun elegirFecha() {
        selector("fecha").performScrollTo().performClick()
        val fecha = Calendar.getInstance(TimeZone.getTimeZone("America/Santiago")).apply { add(Calendar.DAY_OF_MONTH, 1) }
        if (fecha.get(Calendar.DAY_OF_MONTH) == 1) {
            val id = interfaz.activity.resources.getIdentifier("m3c_date_picker_switch_to_next_month", "string", interfaz.activity.packageName)
            interfaz.onNodeWithContentDescription(interfaz.activity.getString(id)).performClick()
        }
        val dia = fecha.get(Calendar.DAY_OF_MONTH)
        val descripcion = SemanticsMatcher("Día $dia del calendario") { nodo ->
            nodo.config.getOrNull(SemanticsProperties.Text).orEmpty().any {
                Regex("(?<![0-9])$dia(?![0-9])").containsMatchIn(it.text)
            }
        }
        interfaz.onNode(descripcion and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        interfaz.onNode(hasText("Aceptar") and hasAnyAncestor(isDialog())).performClick()
    }

    private fun selector(nombre: String) = interfaz.onNode(hasClickAction() and hasAnyAncestor(hasTestTag("selector_$nombre")))
    private fun escribir(etiqueta: String, valor: String) = interfaz.onNode(hasSetTextAction() and hasText(etiqueta)).performScrollTo().performTextReplacement(valor)
    private fun pulsar(texto: String) {
        val nodo = interfaz.onNode(hasText(texto) and hasClickAction())
        if (texto != "Mi perfil") nodo.performScrollTo()
        nodo.performSemanticsAction(SemanticsActions.OnClick) { it() }
    }
    private fun esperar(texto: String) = interfaz.waitUntil(45_000) {
        interfaz.onAllNodesWithText(texto).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
    }
    private fun esperarImagen() = interfaz.waitUntil(45_000) {
        interfaz.onAllNodesWithContentDescription(interfaz.activity.getString(R.string.portada_imagen_evento), useUnmergedTree = true)
            .fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
    }

    private fun esperarSelector() {
        val automatizacion = InstrumentationRegistry.getInstrumentation().uiAutomation
        val limite = SystemClock.uptimeMillis() + 15_000
        while (SystemClock.uptimeMillis() < limite) {
            val paquete = automatizacion.rootInActiveWindow?.packageName?.toString()
            if (paquete != null && paquete != interfaz.activity.packageName) return
            SystemClock.sleep(100)
        }
        error("No se abrió el selector del sistema")
    }

    private fun seleccionarArchivo(nombre: String) {
        val automatizacion = InstrumentationRegistry.getInstrumentation().uiAutomation
        val limite = SystemClock.uptimeMillis() + 15_000
        var menuAbierto = false
        while (SystemClock.uptimeMillis() < limite) {
            val raiz = automatizacion.rootInActiveWindow
            val nodos = mutableListOf<AccessibilityNodeInfo>()
            fun visitar(nodo: AccessibilityNodeInfo?) {
                if (nodo == null) return
                nodos.add(nodo)
                for (i in 0 until nodo.childCount) visitar(nodo.getChild(i))
            }
            visitar(raiz)
            File(interfaz.activity.getExternalFilesDir(null), "bloque6-selector.txt").writeText(
                nodos.joinToString("\n") { "${it.viewIdResourceName} | ${it.text} | ${it.contentDescription}" }
            )
            val archivo = nodos.firstOrNull {
                it.isVisibleToUser && (it.text?.contains(nombre) == true || it.contentDescription?.contains(nombre) == true)
            }
            if (archivo != null) {
                val limites = android.graphics.Rect()
                archivo.getBoundsInScreen(limites)
                check(!limites.isEmpty)
                automatizacion.executeShellCommand("input tap ${limites.centerX()} ${limites.centerY()}")
                    .use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().readText() }
                return
            }
            val explorar = nodos.firstOrNull {
                it.text?.toString()?.let { texto ->
                    texto.contains("Explorar", true) || texto.contains("Examinar", true) || texto.contains("Browse", true)
                } == true
            }
            val mas = if (!menuAbierto) nodos.firstOrNull { it.contentDescription?.toString() == "Más" } else null
            val siguiente = explorar ?: mas
            if (siguiente != null) {
                var accion: AccessibilityNodeInfo? = siguiente
                while (accion != null && !accion.isClickable) accion = accion.parent
                accion?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                menuAbierto = true
            }
            SystemClock.sleep(250)
        }
        error("No se encontró el archivo sintético en el selector. Revisar bloque6-selector.txt")
    }

    private fun captura(nombre: String) {
        interfaz.waitForIdle()
        InstrumentationRegistry.getInstrumentation().uiAutomation.waitForIdle(400, 5_000)
        val imagen = requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        File(interfaz.activity.getExternalFilesDir(null), "bloque6-${InstrumentationRegistry.getArguments().getString("bloque6_intento", "manual")}-$nombre.png").outputStream().use {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
