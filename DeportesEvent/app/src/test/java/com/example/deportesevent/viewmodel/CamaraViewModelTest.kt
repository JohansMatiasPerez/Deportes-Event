package com.example.deportesevent.viewmodel

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.deportesevent.model.*
import com.example.deportesevent.repository.*
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class CamaraViewModelTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val despachador = StandardTestDispatcher()
    private class Camara : CapturaFotos {
        val uri = "content://prueba.fotos/capturas/foto-1.jpg"
        var solicitudes = 0
        var fallo = false
        val eliminadas = mutableListOf<String>()
        override suspend fun preparar(): String {
            solicitudes++
            if (fallo) throw IllegalStateException("No disponible")
            return uri
        }
        override suspend fun eliminar(uri: String) { eliminadas.add(uri) }
    }
    private class Imagenes : ImagenesEventos {
        val importadas = mutableListOf<String>()
        val eliminadas = mutableListOf<String>()
        var fallo = false
        var espera: CompletableDeferred<Unit>? = null
        override suspend fun importar(uri: String): String {
            importadas.add(uri); espera?.await()
            if (fallo) throw IllegalArgumentException("Imagen inválida")
            return "file:///privado/portadas/foto.imagen"
        }
        override suspend fun eliminarBorrador(portada: String) { eliminadas.add(portada) }
    }
    private val remoto = object : LecturaEventos {
        override suspend fun listar(): List<Evento> = emptyList()
        override suspend fun detalle(id: String): Evento = error("No se usa")
    }
    @Before fun preparar() { Dispatchers.setMain(despachador) }
    @After fun cerrar() { Dispatchers.resetMain() }
    private fun TestScope.vm(camara: Camara? = Camara(), imagenes: Imagenes = Imagenes()): EventosViewModel {
        val datos = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(carpeta.root, "${UUID.randomUUID()}.preferences_pb") })
        return EventosViewModel(RepositorioEventos(datos), imagenes = imagenes, remoto = remoto, camara = camara).also {
            it.cambiarCuenta("xano:23"); it.actualizarNombreEvento("Borrador de cámara"); it.actualizarPortadaEvento("Running")
        }
    }
    @Test fun preparaUnaSolaSolicitudYBloqueaEdicion() = runTest {
        val camara = Camara(); val vm = vm(camara)
        vm.prepararFoto(); vm.prepararFoto(); advanceUntilIdle()
        assertEquals(1, camara.solicitudes); assertEquals(camara.uri, vm.creacion.value.fotoPendiente)
        assertTrue(vm.creacion.value.capturandoFoto); assertFalse(vm.creacion.value.camaraLanzada)
        vm.actualizarNombreEvento("No cambiar"); vm.actualizarPortadaEvento("Fútbol"); vm.prepararCreacion()
        assertEquals("Borrador de cámara", vm.creacion.value.nombre); assertEquals("Running", vm.creacion.value.portada)
        vm.marcarCamaraLanzada(camara.uri); assertTrue(vm.creacion.value.camaraLanzada)
    }
    @Test fun cancelarConservaPortadaYBorradorYLimpiaTemporal() = runTest {
        val camara = Camara(); val imagenes = Imagenes(); val vm = vm(camara, imagenes)
        vm.prepararFoto(); advanceUntilIdle(); vm.marcarCamaraLanzada(camara.uri)
        vm.recibirFoto(camara.uri, false); advanceUntilIdle()
        assertEquals("Running", vm.creacion.value.portada); assertEquals("Borrador de cámara", vm.creacion.value.nombre)
        assertFalse(vm.creacion.value.capturandoFoto); assertNull(vm.creacion.value.fotoPendiente)
        assertNull(vm.creacion.value.errores.portada); assertTrue(imagenes.importadas.isEmpty())
        assertEquals(listOf(camara.uri), camara.eliminadas)
    }
    @Test fun confirmarImportaAntesDeEliminarTemporalYSustituyePortada() = runTest {
        val camara = Camara(); val imagenes = Imagenes(); imagenes.espera = CompletableDeferred()
        val vm = vm(camara, imagenes); vm.prepararFoto(); advanceUntilIdle(); vm.marcarCamaraLanzada(camara.uri)
        vm.recibirFoto(camara.uri, true); runCurrent()
        assertTrue(vm.creacion.value.cargandoImagen); assertTrue(camara.eliminadas.isEmpty())
        assertEquals("Running", vm.creacion.value.portada)
        imagenes.espera!!.complete(Unit); advanceUntilIdle()
        assertEquals("file:///privado/portadas/foto.imagen", vm.creacion.value.portada)
        assertEquals(listOf(camara.uri), imagenes.importadas); assertEquals(listOf(camara.uri), camara.eliminadas)
        assertTrue("Running" in imagenes.eliminadas); assertFalse(vm.creacion.value.cargandoImagen)
    }
    @Test fun fotoVaciaOInvalidaMantieneLaAnteriorYMuestraError() = runTest {
        val camara = Camara(); val imagenes = Imagenes(); imagenes.fallo = true
        val vm = vm(camara, imagenes); vm.prepararFoto(); advanceUntilIdle(); vm.marcarCamaraLanzada(camara.uri)
        vm.recibirFoto(camara.uri, true); advanceUntilIdle()
        assertEquals("Running", vm.creacion.value.portada); assertNotNull(vm.creacion.value.errores.portada)
        assertFalse(vm.creacion.value.cargandoImagen); assertEquals(listOf(camara.uri), camara.eliminadas)
    }
    @Test fun falloAlPrepararNoBloqueaFormulario() = runTest {
        val camara = Camara(); camara.fallo = true; val vm = vm(camara)
        vm.prepararFoto(); advanceUntilIdle()
        assertFalse(vm.creacion.value.capturandoFoto); assertNull(vm.creacion.value.fotoPendiente)
        assertTrue(vm.creacion.value.errores.portada!!.contains("galería"))
        vm.actualizarNombreEvento("Puedo editar"); assertEquals("Puedo editar", vm.creacion.value.nombre)
    }
    @Test fun aplicacionDeCamaraNoDisponibleLiberaEstadoYConservaAnterior() = runTest {
        val camara = Camara(); val vm = vm(camara)
        vm.prepararFoto(); advanceUntilIdle(); vm.marcarCamaraLanzada(camara.uri); vm.informarErrorCamara(camara.uri); advanceUntilIdle()
        assertFalse(vm.creacion.value.capturandoFoto); assertEquals("Running", vm.creacion.value.portada)
        assertTrue(vm.creacion.value.errores.portada!!.contains("cámara")); assertEquals(listOf(camara.uri), camara.eliminadas)
    }
    @Test fun sinRepositorioDeCamaraNoDejaCargaPermanente() = runTest {
        val vm = vm(camara = null); vm.prepararFoto(); advanceUntilIdle()
        assertFalse(vm.creacion.value.capturandoFoto); assertNotNull(vm.creacion.value.errores.portada)
    }
    @Test fun cierreDuranteCamaraDescartaRespuestaTardia() = runTest {
        val camara = Camara(); val imagenes = Imagenes(); val vm = vm(camara, imagenes)
        vm.prepararFoto(); advanceUntilIdle(); vm.marcarCamaraLanzada(camara.uri)
        vm.cambiarCuenta(null); vm.recibirFoto(camara.uri, true); advanceUntilIdle()
        assertEquals(CrearEventoUiState(), vm.creacion.value); assertTrue(imagenes.importadas.isEmpty())
        assertTrue(camara.uri in camara.eliminadas)
    }
    @Test fun cierreDuranteImportacionCancelaYLimpiaCaptura() = runTest {
        val camara = Camara(); val imagenes = Imagenes(); imagenes.espera = CompletableDeferred()
        val vm = vm(camara, imagenes); vm.prepararFoto(); advanceUntilIdle(); vm.marcarCamaraLanzada(camara.uri)
        vm.recibirFoto(camara.uri, true); runCurrent(); vm.cambiarCuenta("xano:24")
        imagenes.espera!!.complete(Unit); advanceUntilIdle()
        assertEquals(CrearEventoUiState(), vm.creacion.value); assertTrue(camara.uri in camara.eliminadas)
    }
    @Test fun resultadoAjenoNoSustituyeLaCapturaActual() = runTest {
        val camara = Camara(); val imagenes = Imagenes(); val vm = vm(camara, imagenes)
        vm.prepararFoto(); advanceUntilIdle(); vm.marcarCamaraLanzada(camara.uri)
        vm.recibirFoto("content://prueba.fotos/capturas/foto-anterior.jpg", true); advanceUntilIdle()
        assertEquals(camara.uri, vm.creacion.value.fotoPendiente); assertTrue(vm.creacion.value.capturandoFoto)
        assertTrue(imagenes.importadas.isEmpty()); assertEquals("Running", vm.creacion.value.portada)
    }
}
