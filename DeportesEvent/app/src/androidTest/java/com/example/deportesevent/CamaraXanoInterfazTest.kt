package com.example.deportesevent

import android.graphics.Bitmap
import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityNodeInfo
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Calendar
import java.util.TimeZone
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
class CamaraXanoInterfazTest {
    @get:Rule val interfaz = createAndroidComposeRule<MainActivity>()

    @Test fun cancelaCamaraTomaFotoYPublicaEnXano() {
        var acceso: RepositorioAutenticacion? = null
        try {
            interfaz.activityRule.scenario.onActivity { it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            val correo = "camara-ui-${UUID.randomUUID()}@example.com"
            val clave = UUID.randomUUID().toString()
            val nombre = "CamaraUI-${System.currentTimeMillis()}"
            val sesion = RepositorioAutenticacion(RetrofitInstance.api)
            acceso = sesion
            val usuario = runBlocking {
                assertTrue(sesion.registrar("Persona Cámara Interfaz", correo, clave))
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
            selector("portada").performScrollTo().performClick()
            interfaz.onNode(hasText("Running") and hasAnyAncestor(isPopup())).performClick()
            val temporales = File(interfaz.activity.cacheDir, "camara").list().orEmpty().toSet()
            pulsar("Tomar foto"); esperarCamara()
            InstrumentationRegistry.getInstrumentation().uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            esperar("Tomar foto")
            interfaz.onNode(hasSetTextAction() and hasText(nombre)).assertExists()
            interfaz.onNodeWithText("Running").assertExists()
            esperarTemporales(temporales)
            pulsar("Tomar foto"); esperarCamara(); captura("camara")
            tomarYConfirmar()
            esperarImagen(); esperarTemporales(temporales)
            interfaz.onNodeWithContentDescription(interfaz.activity.getString(R.string.portada_imagen_evento), useUnmergedTree = true).performScrollTo()
            captura("foto")
            selector("deporte").performScrollTo().performClick()
            interfaz.onNode(hasText("Running") and hasAnyAncestor(isPopup())).performClick()
            elegirFecha()
            selector("hora").performScrollTo().performClick()
            interfaz.onNode(hasText("Aceptar") and hasAnyAncestor(isDialog())).performClick()
            escribir("Lugar del encuentro", "Lugar sintético Santiago")
            escribir("Descripción", "Evento sintético para comprobar una foto de cámara.")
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
            esperar(nombre); esperarImagen()
            interfaz.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(publicado.descripcion))
            interfaz.onNodeWithText(publicado.descripcion).assertExists(); captura("detalle")
            interfaz.activityRule.scenario.recreate(); esperar(nombre); esperarImagen()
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


    private fun esperarTemporales(antes: Set<String>) = interfaz.waitUntil(15_000) {
        File(interfaz.activity.cacheDir, "camara").list().orEmpty().toSet() == antes
    }

    private fun nodosCamara(): List<AccessibilityNodeInfo> {
        val automatizacion = InstrumentationRegistry.getInstrumentation().uiAutomation
        if (android.os.Build.VERSION.SDK_INT >= 34) automatizacion.clearCache()
        val raices = automatizacion.windows.mapNotNull { it.root } + listOfNotNull(automatizacion.rootInActiveWindow)
        raices.forEach { it.refresh() }
        File(interfaz.activity.getExternalFilesDir(null), "bloque7-ventanas-camara.txt").appendText(
            raices.joinToString(" | ") { "${it.packageName}:visible=${it.isVisibleToUser}:hijos=${it.childCount}" } + "\n"
        )
        val raiz = raices.firstOrNull { it.packageName.toString().contains("camera", true) } ?: return emptyList()
        raiz.refresh()
        val nodos = mutableListOf<AccessibilityNodeInfo>()
        fun visitar(nodo: AccessibilityNodeInfo) {
            if (nodo.isVisibleToUser) nodos.add(nodo)
            for (i in 0 until nodo.childCount) nodo.getChild(i)?.let { visitar(it) }
        }
        visitar(raiz)
        return nodos
    }

    private fun esperarCamara() {
        val automatizacion = InstrumentationRegistry.getInstrumentation().uiAutomation
        automatizacion.serviceInfo = automatizacion.serviceInfo.apply {
            packageNames = null
            eventTypes = android.view.accessibility.AccessibilityEvent.TYPES_ALL_MASK
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or
                android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
        interfaz.waitUntil(20_000) { nodosCamara().isNotEmpty() }
    }

    private fun tocar(nodo: AccessibilityNodeInfo) {
        val limites = android.graphics.Rect(); nodo.getBoundsInScreen(limites)
        check(!limites.isEmpty)
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("input tap ${limites.centerX()} ${limites.centerY()}")
            .use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().readText() }
    }

    private fun tomarYConfirmar() {
        val limite = SystemClock.uptimeMillis() + 25_000
        var tomada = false
        var aceptacionMotorola = false
        while (SystemClock.uptimeMillis() < limite) {
            val automatizacion = InstrumentationRegistry.getInstrumentation().uiAutomation
            val nodos = nodosCamara()
            if (tomada && nodos.isEmpty() && automatizacion.rootInActiveWindow?.packageName?.toString() == interfaz.activity.packageName) return
            File(interfaz.activity.getExternalFilesDir(null), "bloque7-controles-camara.txt").writeText(
                nodos.joinToString("\n") { "${it.viewIdResourceName} | ${it.contentDescription} | ${it.text}" }
            )
            if (!tomada) {
                val disparador = nodos.firstOrNull {
                    val id = it.viewIdResourceName.orEmpty().substringAfterLast('/').lowercase()
                    val descripcion = it.contentDescription?.toString().orEmpty()
                    it.isEnabled && (descripcion.matches(Regex("(?i)(capturar|tomar foto|obturador|shutter|capture|take picture)( foto)?")) ||
                        id in listOf("shutter_button", "capture_button", "capture_bar_shutter_button", "capture", "shutter"))
                }
                if (disparador != null) { tocar(disparador); tomada = true }
            } else {
                val aceptar = nodos.firstOrNull {
                    val id = it.viewIdResourceName.orEmpty().substringAfterLast('/').lowercase()
                    val etiqueta = it.contentDescription?.toString() ?: it.text?.toString().orEmpty()
                    it.isEnabled && (etiqueta.matches(Regex("(?i)(listo|aceptar|usar foto|guardar|ok|done|use photo)")) ||
                        id in listOf("review_approve", "review_done", "confirm_button", "done_button"))
                }
                if (aceptar != null) tocar(aceptar)
                else if (!aceptacionMotorola && nodos.none { it.viewIdResourceName.orEmpty().endsWith("/capture_bar_shutter_button") }) {
                    val imagen = automatizacion.takeScreenshot()
                    if (imagen != null) {
                        fun blanco(x: Int, y: Int): Boolean {
                            val color = imagen.getPixel(x, y)
                            return android.graphics.Color.red(color) > 230 && android.graphics.Color.green(color) > 230 && android.graphics.Color.blue(color) > 230
                        }
                        // El visor de Motorola dibuja la aceptación sin un nodo accesible.
                        if (imagen.width == 1080 && imagen.height == 2400 &&
                            nodos.any { it.packageName?.toString() == "com.motorola.camera3" } && blanco(40, 600) && blanco(1040, 600)) {
                            automatizacion.executeShellCommand("input tap 630 1755").use {
                                android.os.ParcelFileDescriptor.AutoCloseInputStream(it).bufferedReader().readText()
                            }
                            aceptacionMotorola = true
                        }
                        imagen.recycle()
                    }
                }
            }
            SystemClock.sleep(300)
        }
        captura("fallo-camara")
        error("No se pudo tomar o confirmar la foto; revisar los controles de cámara del intento")
    }

    private fun captura(nombre: String) {
        interfaz.waitForIdle()
        InstrumentationRegistry.getInstrumentation().uiAutomation.waitForIdle(400, 5_000)
        val imagen = requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        File(interfaz.activity.getExternalFilesDir(null), "bloque7-${InstrumentationRegistry.getArguments().getString("bloque7_intento", "manual")}-$nombre.png").outputStream().use {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
