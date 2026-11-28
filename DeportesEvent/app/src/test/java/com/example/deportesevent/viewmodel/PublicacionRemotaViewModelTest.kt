package com.example.deportesevent.viewmodel

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.deportesevent.model.*
import com.example.deportesevent.repository.*
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class PublicacionRemotaViewModelTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val despachador = StandardTestDispatcher()
    private val usuario = Usuario("Ana", "ana@example.com", id = "xano:23")
    private val evento = Evento("xano:81", "Respuesta servidor", "Running", "30/11/2026", "09:00", "Santiago", "Descripción sintética", organizador = "Ana", organizadorId = "xano:23")
    private class Remoto(val respuesta: Evento) : LecturaEventos, PublicacionEventos {
        var envios = 0
        var error: String? = null
        var espera: CompletableDeferred<Unit>? = null
        var recibido: Evento? = null
        override suspend fun listar(): List<Evento> = emptyList()
        override suspend fun detalle(id: String): Evento = respuesta
        override suspend fun publicar(evento: Evento): Evento {
            envios++; recibido = evento; espera?.await()
            error?.let { throw ErrorEventos(it) }; return respuesta
        }
    }
    @Before fun preparar() { Dispatchers.setMain(despachador) }
    @After fun cerrar() { Dispatchers.resetMain() }
    private fun TestScope.preparar(remoto: Remoto): Pair<EventosViewModel, RepositorioEventos> {
        val datos = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { File(carpeta.root, "eventos.preferences_pb") })
        val local = RepositorioEventos(datos)
        val vm = EventosViewModel(local, ahora = { FechaHoraEvento.instante("24/11/2026", "10:00")!! }, remoto = remoto, publicacionRemota = remoto)
        vm.cambiarCuenta(usuario.id)
        vm.actualizarPortadaEvento("Running"); vm.actualizarNombreEvento("  Corrida de prueba  ")
        vm.actualizarDeporteEvento("Running"); vm.actualizarFechaEvento("30/11/2026"); vm.actualizarHoraEvento("09:00")
        vm.actualizarLugarEvento("  Santiago  "); vm.actualizarDescripcionEvento("  Descripción sintética  ")
        return vm to local
    }
    @Test fun publicaRespuestaServidorYNoGuardaEnRepositorioLocal() = runTest {
        val remoto = Remoto(evento); val (vm, local) = preparar(remoto)
        val antes = local.eventos.first()
        vm.publicarEvento(usuario); advanceUntilIdle()
        assertEquals(evento, vm.creacion.value.publicado)
        assertEquals(listOf(evento), vm.estado.value.eventos)
        assertEquals("Corrida de prueba", remoto.recibido!!.nombre)
        assertEquals(antes, local.eventos.first())
    }
    @Test fun doblePulsacionSoloEnviaUnaVezYBloqueaEdicion() = runTest {
        val remoto = Remoto(evento); remoto.espera = CompletableDeferred()
        val (vm, _) = preparar(remoto)
        vm.publicarEvento(usuario); vm.publicarEvento(usuario); runCurrent()
        assertTrue(vm.creacion.value.publicando); assertEquals(1, remoto.envios)
        vm.actualizarNombreEvento("Cambio durante envío"); vm.prepararCreacion()
        assertEquals("  Corrida de prueba  ", vm.creacion.value.nombre)
        remoto.espera!!.complete(Unit); advanceUntilIdle()
        vm.publicarEvento(usuario); advanceUntilIdle(); assertEquals(1, remoto.envios)
    }
    @Test fun errorConservaBorradorYPermiteReintentoExplicito() = runTest {
        val remoto = Remoto(evento); remoto.error = "Revisa el catálogo antes de volver a publicar."
        val (vm, _) = preparar(remoto); vm.publicarEvento(usuario); advanceUntilIdle()
        assertFalse(vm.creacion.value.publicando); assertNull(vm.creacion.value.publicado)
        assertEquals(remoto.error, vm.creacion.value.errorGeneral)
        assertEquals("  Corrida de prueba  ", vm.creacion.value.nombre)
        remoto.error = null; vm.publicarEvento(usuario); advanceUntilIdle()
        assertEquals(2, remoto.envios); assertEquals(evento, vm.creacion.value.publicado)
    }
    @Test fun cierreDuranteEnvioCancelaYLimpiaFormulario() = runTest {
        val remoto = Remoto(evento); remoto.espera = CompletableDeferred()
        val (vm, _) = preparar(remoto); vm.publicarEvento(usuario); runCurrent()
        vm.cambiarCuenta(null); remoto.espera!!.complete(Unit); advanceUntilIdle()
        assertEquals(CrearEventoUiState(), vm.creacion.value); assertTrue(vm.estado.value.eventos.isEmpty())
    }
    @Test fun cambioDeCuentaDescartaBorradorYResultadoAnterior() = runTest {
        val remoto = Remoto(evento); remoto.espera = CompletableDeferred()
        val (vm, _) = preparar(remoto); vm.publicarEvento(usuario); runCurrent()
        vm.cambiarCuenta("xano:24"); remoto.espera!!.complete(Unit); advanceUntilIdle()
        assertNull(vm.creacion.value.publicado); assertTrue(vm.creacion.value.nombre.isEmpty())
        assertTrue(vm.estado.value.eventos.isEmpty())
    }
    @Test fun cuentaDesactualizadaYFormularioInvalidoNoEnvian() = runTest {
        val remoto = Remoto(evento); val (vm, _) = preparar(remoto)
        vm.publicarEvento(usuario.copy(id = "xano:99")); advanceUntilIdle(); assertEquals(0, remoto.envios)
        vm.actualizarNombreEvento(""); vm.publicarEvento(usuario); advanceUntilIdle()
        assertNotNull(vm.creacion.value.errores.nombre); assertEquals(0, remoto.envios)
    }
}
