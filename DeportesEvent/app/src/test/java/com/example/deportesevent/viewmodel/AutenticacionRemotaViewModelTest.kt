package com.example.deportesevent.viewmodel

import com.example.deportesevent.model.Usuario
import com.example.deportesevent.repository.Autenticacion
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
class AutenticacionRemotaViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun preparar() { Dispatchers.setMain(dispatcher) }
    @After fun cerrar() { Dispatchers.resetMain() }

    private class CuentaFalsa : Autenticacion {
        var llamadas = 0
        var cierres = 0
        var error: String? = null
        var espera: CompletableDeferred<Unit>? = null
        override suspend fun registrar(nombre: String, correo: String, contrasena: String): Boolean {
            llamadas++
            espera?.await()
            error?.let { throw ErrorAutenticacion(it) }
            return true
        }
        override suspend fun autenticar(correo: String, contrasena: String): Usuario {
            llamadas++
            espera?.await()
            error?.let { throw ErrorAutenticacion(it) }
            return Usuario("Ana", correo, id = "xano:1")
        }
        override fun cerrarSesion() { cierres++ }
    }

    @Test fun errorDeRedConservaFormularioYPermiteReintentar() = runTest {
        val repo = CuentaFalsa().apply { error = "Revisa tu conexión a Internet." }
        val vm = AccesoViewModel(repo)
        vm.actualizarCorreo("ana@example.com")
        vm.actualizarContrasena("Prueba123")
        vm.iniciarSesion()
        advanceUntilIdle()
        assertEquals(repo.error, vm.estado.value.errorGeneral)
        assertEquals("Prueba123", vm.estado.value.contrasena)
        assertFalse(vm.estado.value.comprobando)
        assertNull(vm.estado.value.usuario)
        repo.error = null
        vm.iniciarSesion()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.usuario)
        assertEquals("", vm.estado.value.contrasena)
        vm.cerrarSesion()
        assertEquals(1, repo.cierres)
        assertNull(vm.estado.value.usuario)
    }

    @Test fun accesoNoDuplicaLaPeticionMientrasEsperaLaRed() = runTest {
        val repo = CuentaFalsa().apply { espera = CompletableDeferred() }
        val vm = AccesoViewModel(repo)
        vm.actualizarCorreo("ana@example.com")
        vm.actualizarContrasena("Prueba123")
        vm.iniciarSesion()
        runCurrent()
        vm.iniciarSesion()
        vm.actualizarCorreo("otra@example.com")
        assertEquals(1, repo.llamadas)
        assertTrue(vm.estado.value.comprobando)
        assertEquals("ana@example.com", vm.estado.value.correo)
        repo.espera!!.complete(Unit)
        advanceUntilIdle()
        assertEquals("xano:1", vm.estado.value.usuario?.id)
    }

    @Test fun registroTrataElErrorYCompletaSoloAlConfirmarElServidor() = runTest {
        val repo = CuentaFalsa().apply { error = "Espera unos segundos." }
        val vm = RegistroViewModel(repo)
        vm.actualizarNombre("Ana Prueba")
        vm.actualizarCorreo("ana@example.com")
        vm.actualizarContrasena("Prueba123")
        vm.actualizarConfirmacion("Prueba123")
        vm.registrar()
        advanceUntilIdle()
        assertFalse(vm.estado.value.completado)
        assertFalse(vm.estado.value.guardando)
        assertEquals(repo.error, vm.estado.value.errorGeneral)
        assertEquals("Ana Prueba", vm.estado.value.nombre)
        repo.error = null
        vm.registrar()
        advanceUntilIdle()
        assertTrue(vm.estado.value.completado)
        assertEquals("", vm.estado.value.contrasena)
        assertEquals("", vm.estado.value.confirmacion)
    }
}
