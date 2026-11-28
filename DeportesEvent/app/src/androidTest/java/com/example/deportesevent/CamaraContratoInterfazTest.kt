package com.example.deportesevent

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.deportesevent.model.CrearEventoUiState
import com.example.deportesevent.ui.screens.PantallaCrearEvento
import com.example.deportesevent.ui.theme.DeportesEventTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CamaraContratoInterfazTest {
    @get:Rule val interfaz = createComposeRule()
    private val contexto = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val uri = "content://${contexto.packageName}.fotos/capturas/foto-contrato.jpg"
    private var estado by mutableStateOf(CrearEventoUiState(nombre = "Borrador conservado", portada = "Running"))
    private var resultado: Boolean? = null
    private var errorCamara = false

    private inner class Registro(val fallo: Boolean = false, val inmediato: Boolean = true) : ActivityResultRegistry() {
        var lanzamientos = 0
        var solicitud: Intent? = null
        var codigo = 0
        override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
            lanzamientos++; codigo = requestCode; solicitud = contract.createIntent(contexto, input)
            if (fallo) throw ActivityNotFoundException("Cámara no disponible")
            if (inmediato) dispatchResult(requestCode, Activity.RESULT_CANCELED, null)
        }
        fun cancelar() { dispatchResult(codigo, Activity.RESULT_CANCELED, null) }
    }

    private fun mostrar(registro: Registro) {
        val propietario = object : ActivityResultRegistryOwner { override val activityResultRegistry = registro }
        interfaz.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides propietario) {
                DeportesEventTheme {
                    PantallaCrearEvento(
                        estado = estado, onNombreChange = {}, onDeporteChange = {}, onPortadaChange = {},
                        onFechaChange = {}, onHoraChange = {}, onLugarChange = {}, onUbicacionChange = {},
                        onDescripcionChange = {}, onPublicar = {}, onCancelar = {}, onVerEvento = {}, onVerCatalogo = {},
                        onImagenSeleccionada = {}, onErrorImagen = {},
                        onTomarFoto = { estado = estado.copy(capturandoFoto = true, fotoPendiente = uri) },
                        onCamaraLanzada = { estado = estado.copy(camaraLanzada = true) },
                        onFotoRecibida = { recibida, tomada ->
                            assertEquals(uri, recibida); resultado = tomada
                            estado = estado.copy(capturandoFoto = false, fotoPendiente = null, camaraLanzada = false)
                        },
                        onErrorCamara = {
                            errorCamara = true
                            estado = estado.copy(capturandoFoto = false, fotoPendiente = null, camaraLanzada = false)
                        }
                    )
                }
            }
        }
    }

    @Test fun tomarFotoEnviaUriDeSalidaYCancelacionConservaFormulario() {
        val registro = Registro(); mostrar(registro)
        interfaz.onNodeWithText("Tomar foto").performScrollTo().performClick()
        interfaz.waitForIdle()
        assertEquals(1, registro.lanzamientos); assertEquals(MediaStore.ACTION_IMAGE_CAPTURE, registro.solicitud!!.action)
        assertEquals(Uri.parse(uri), registro.solicitud!!.getParcelableExtra<Uri>(MediaStore.EXTRA_OUTPUT))
        assertEquals(false, resultado); assertEquals("Running", estado.portada); assertEquals("Borrador conservado", estado.nombre)
        interfaz.onNodeWithText("Tomar foto").assertIsEnabled()
    }

    @Test fun ausenciaDeAplicacionMuestraEstadoRecuperableSinCerrarPantalla() {
        val registro = Registro(fallo = true); mostrar(registro)
        interfaz.onNodeWithText("Tomar foto").performScrollTo().performClick()
        interfaz.waitForIdle()
        assertTrue(errorCamara); assertEquals("Running", estado.portada); assertFalse(estado.capturandoFoto)
        interfaz.onNodeWithText("Elegir de galería").assertIsEnabled()
    }

    @Test fun recomponerMientrasCamaraEstaAbiertaNoRelanzaCaptura() {
        val registro = Registro(inmediato = false); mostrar(registro)
        interfaz.onNodeWithText("Tomar foto").performScrollTo().performClick(); interfaz.waitForIdle()
        assertTrue(estado.camaraLanzada)
        interfaz.runOnIdle { estado = estado.copy(nombre = "Estado recompuesto") }
        interfaz.waitForIdle(); assertEquals(1, registro.lanzamientos)
        interfaz.runOnIdle { registro.cancelar() }; interfaz.waitForIdle()
        assertFalse(estado.capturandoFoto); assertEquals(false, resultado)
    }
}
