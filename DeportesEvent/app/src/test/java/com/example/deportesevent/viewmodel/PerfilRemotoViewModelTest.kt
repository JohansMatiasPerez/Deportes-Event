package com.example.deportesevent.viewmodel

import com.example.deportesevent.model.ResultadoPerfil
import com.example.deportesevent.model.Usuario
import com.example.deportesevent.repository.EdicionPerfil
import com.example.deportesevent.repository.ErrorAutenticacion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilRemotoViewModelTest {
    private val despachador = StandardTestDispatcher()
    @Before fun preparar() { Dispatchers.setMain(despachador) }
    @After fun cerrar() { Dispatchers.resetMain() }
    private val original = Usuario("Ana", "ana@example.com", "Santiago", "Running", id = "xano:23")
    private class Remoto : EdicionPerfil {
        var llamadas = 0
        var fallo: String? = null
        val respuesta = CompletableDeferred<ResultadoPerfil>()
        override suspend fun actualizarPerfil(correoActual: String, usuario: Usuario): ResultadoPerfil {
            llamadas++
            fallo?.let { throw ErrorAutenticacion(it) }
            return respuesta.await()
        }
    }
    @Test fun esperaBloqueaDobleEnvioYNoConfirmaAntesDeLaRespuesta() = runTest {
        val remoto = Remoto()
        val vm = PerfilViewModel(remoto)
        vm.prepararEdicion(original)
        vm.actualizarNombre("Ana Nueva")
        vm.guardar(); vm.guardar(); vm.actualizarNombre("Cambio tardío"); vm.limpiar()
        runCurrent()
        assertEquals(1, remoto.llamadas)
        assertTrue(vm.estado.value.guardando)
        assertNull(vm.estado.value.guardado)
        assertEquals("Ana Nueva", vm.estado.value.nombre)
        remoto.respuesta.complete(ResultadoPerfil.Guardado(original.copy(nombre = "Servidor")))
        advanceUntilIdle()
        assertEquals("Servidor", vm.estado.value.guardado?.nombre)
        assertEquals("xano:23", vm.estado.value.guardado?.id)
        assertFalse(vm.estado.value.guardando)
    }
    @Test fun errorDeRedConservaBorradorYPermiteReintentar() = runTest {
        val remoto = Remoto().apply { fallo = "Revisa tu conexión a Internet." }
        val vm = PerfilViewModel(remoto)
        vm.prepararEdicion(original); vm.actualizarNombre("Borrador"); vm.guardar()
        advanceUntilIdle()
        assertEquals(remoto.fallo, vm.estado.value.errorGeneral)
        assertFalse(vm.estado.value.guardando)
        assertNull(vm.estado.value.guardado)
        assertEquals("Borrador", vm.estado.value.nombre)
        remoto.fallo = null
        remoto.respuesta.complete(ResultadoPerfil.Guardado(original.copy(nombre = "Borrador")))
        vm.guardar(); advanceUntilIdle()
        assertEquals(2, remoto.llamadas)
        assertEquals("Borrador", vm.estado.value.guardado?.nombre)
        assertNull(vm.estado.value.errorGeneral)
    }
    @Test fun duplicadoApareceEnCorreoSinConfirmacion() = runTest {
        val remoto = Remoto().apply { respuesta.complete(ResultadoPerfil.CorreoDuplicado) }
        val vm = PerfilViewModel(remoto)
        vm.prepararEdicion(original); vm.actualizarCorreo("otra@example.com"); vm.guardar()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.errores.correo)
        assertNull(vm.estado.value.guardado)
        assertEquals("otra@example.com", vm.estado.value.correo)
        vm.actualizarCorreo(original.correo)
        assertNull(vm.estado.value.errores.correo)
    }
    @Test fun cancelarYValidarNoInvocanElServidor() = runTest {
        val remoto = Remoto()
        val vm = PerfilViewModel(remoto)
        vm.prepararEdicion(original); vm.actualizarNombre(""); vm.guardar()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.errores.nombre)
        vm.limpiar()
        assertEquals(0, remoto.llamadas)
        assertNull(vm.estado.value.guardado)
    }
}
