package com.example.deportesevent.viewmodel

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.deportesevent.model.Evento
import com.example.deportesevent.repository.*
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class EventosRemotosViewModelTest {
    private val despachador = StandardTestDispatcher()
    @get:Rule val carpeta = TemporaryFolder()
    @Before fun preparar() { Dispatchers.setMain(despachador) }
    @After fun cerrar() { Dispatchers.resetMain() }
    private val evento = Evento("xano:7", "Corrida Ñuñoa", "Running", "30/11/2026", "09:00", "Santiago", "Descripción")
    private class Remoto(var lista: List<Evento>) : LecturaEventos {
        var consultas = 0
        var fallo: String? = null
        var espera: CompletableDeferred<Evento>? = null
        override suspend fun listar(): List<Evento> { consultas++; fallo?.let { throw ErrorEventos(it) }; return lista }
        override suspend fun detalle(id: String): Evento {
            fallo?.let { throw ErrorEventos(it) }
            return espera?.await() ?: lista.first { it.id == id }.copy(nombre = "Detalle actualizado")
        }
    }
    private fun TestScope.vm(remoto: Remoto): EventosViewModel {
        val local = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { File(carpeta.root, "eventos.preferences_pb") })
        return EventosViewModel(RepositorioEventos(local), remoto = remoto)
    }
    @Test fun soloCargaTrasAccesoSinMezclarEjemplosLocales() = runTest {
        val remoto = Remoto(listOf(evento)); val vm = vm(remoto)
        advanceUntilIdle(); assertEquals(0, remoto.consultas)
        vm.cambiarCuenta("xano:23"); advanceUntilIdle()
        assertEquals(listOf(evento), vm.estado.value.eventos)
        vm.cambiarCuenta("xano:23"); advanceUntilIdle(); assertEquals(1, remoto.consultas)
    }
    @Test fun busquedaYFiltroSeAplicanALaRespuestaRemota() = runTest {
        val remoto = Remoto(listOf(evento)); val vm = vm(remoto)
        vm.cambiarCuenta("xano:23"); advanceUntilIdle()
        vm.actualizarBusqueda("nunoa"); assertEquals(1, vm.estado.value.eventos.size)
        vm.actualizarDeporte("Fútbol"); assertTrue(vm.estado.value.eventos.isEmpty())
        vm.restablecerFiltros(); assertEquals(1, vm.estado.value.eventos.size)
    }
    @Test fun errorYReintentoConservanFiltrosSinListaEnganosa() = runTest {
        val remoto = Remoto(listOf(evento)); val vm = vm(remoto)
        vm.cambiarCuenta("xano:23"); advanceUntilIdle(); vm.actualizarBusqueda("corrida")
        remoto.fallo = "Revisa tu conexión"; vm.cargarEventos(); advanceUntilIdle()
        assertEquals(remoto.fallo, vm.estado.value.errorGeneral); assertTrue(vm.estado.value.eventos.isEmpty())
        remoto.fallo = null; vm.cargarEventos(); advanceUntilIdle()
        assertNull(vm.estado.value.errorGeneral); assertEquals("corrida", vm.estado.value.busqueda)
        assertEquals(listOf(evento), vm.estado.value.eventos)
    }
    @Test fun detalleEsIndependienteDelListado() = runTest {
        val remoto = Remoto(listOf(evento)); val vm = vm(remoto)
        vm.cambiarCuenta("xano:23"); advanceUntilIdle()
        assertNull(vm.obtenerEvento(evento.id))
        vm.cargarDetalle(evento.id); advanceUntilIdle()
        assertEquals("Detalle actualizado", vm.obtenerEvento(evento.id)?.nombre)
    }
    @Test fun detalle404PermiteReintentarSinMostrarElAnterior() = runTest {
        val remoto = Remoto(listOf(evento)); val vm = vm(remoto)
        vm.cambiarCuenta("xano:23"); advanceUntilIdle()
        remoto.fallo = "Este evento ya no está disponible. Vuelve al catálogo."
        vm.cargarDetalle(evento.id); advanceUntilIdle()
        assertNull(vm.obtenerEvento(evento.id)); assertEquals(remoto.fallo, vm.detalle.value.errorGeneral)
        remoto.fallo = null; vm.cargarDetalle(evento.id); advanceUntilIdle()
        assertNotNull(vm.obtenerEvento(evento.id)); assertNull(vm.detalle.value.errorGeneral)
    }
    @Test fun cierreCancelaDetallePendienteYVaciaDatos() = runTest {
        val remoto = Remoto(listOf(evento)); val vm = vm(remoto)
        vm.cambiarCuenta("xano:23"); advanceUntilIdle()
        remoto.espera = CompletableDeferred(); vm.cargarDetalle(evento.id); runCurrent()
        assertTrue(vm.detalle.value.cargando)
        vm.cambiarCuenta(null); remoto.espera!!.complete(evento); advanceUntilIdle()
        assertNull(vm.detalle.value.evento); assertTrue(vm.estado.value.eventos.isEmpty())
        vm.cargarEventos(); advanceUntilIdle(); assertEquals(1, remoto.consultas)
    }
    @Test fun cambiarDetalleDescartaRespuestaAnterior() = runTest {
        val remoto = Remoto(listOf(evento)); val vm = vm(remoto)
        vm.cambiarCuenta("xano:23"); advanceUntilIdle()
        val anterior = CompletableDeferred<Evento>(); remoto.espera = anterior
        vm.cargarDetalle(evento.id); runCurrent()
        remoto.espera = null; vm.cargarDetalle("xano:8"); runCurrent()
        anterior.complete(evento); advanceUntilIdle()
        assertEquals("xano:8", vm.detalle.value.id); assertNull(vm.detalle.value.evento)
    }
}
