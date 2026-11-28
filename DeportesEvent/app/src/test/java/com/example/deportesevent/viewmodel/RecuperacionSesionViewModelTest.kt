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
class RecuperacionSesionViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun preparar() { Dispatchers.setMain(dispatcher) }
    @After fun cerrar() { Dispatchers.resetMain() }
    private class Repo : Autenticacion {
        var consultas = 0
        var cierres = 0
        var error = false
        var usuario: Usuario? = Usuario("Persona", "persona@example.com", id = "xano:23")
        var espera: CompletableDeferred<Unit>? = null
        override suspend fun restaurarSesion(): Usuario? {
            consultas++; espera?.await()
            if (error) throw ErrorAutenticacion("Revisa tu conexión.")
            return usuario
        }
        override suspend fun registrar(nombre: String, correo: String, contrasena: String) = true
        override suspend fun autenticar(correo: String, contrasena: String) = usuario
        override fun cerrarSesion() { cierres++ }
    }
    @Test fun restauraLaCuentaSinPedirContrasena() = runTest {
        val repo = Repo(); val vm = AccesoViewModel(repo)
        vm.restaurarSesion(); assertTrue(vm.estado.value.recuperandoSesion)
        advanceUntilIdle()
        assertEquals("xano:23", vm.estado.value.usuario?.id)
        assertEquals("", vm.estado.value.contrasena)
        assertFalse(vm.estado.value.recuperandoSesion)
    }
    @Test fun recrearLaActividadNoDuplicaLaRestauracion() = runTest {
        val repo = Repo(); val vm = AccesoViewModel(repo)
        vm.restaurarSesion(); vm.restaurarSesion(); advanceUntilIdle(); vm.restaurarSesion()
        assertEquals(1, repo.consultas)
    }
    @Test fun errorDeRedOfreceReintentarSinCerrarLaSesionGuardada() = runTest {
        val repo = Repo().apply { error = true }; val vm = AccesoViewModel(repo)
        vm.restaurarSesion(); advanceUntilIdle()
        assertNotNull(vm.estado.value.errorRecuperacion)
        assertEquals(0, repo.cierres)
        repo.error = false; vm.reintentarRestauracion(); advanceUntilIdle()
        assertNotNull(vm.estado.value.usuario)
        assertEquals(2, repo.consultas)
    }
    @Test fun otraCuentaDescartaLaSesionYVuelveAlAcceso() = runTest {
        val repo = Repo().apply { error = true }; val vm = AccesoViewModel(repo)
        vm.restaurarSesion(); advanceUntilIdle(); vm.descartarSesionGuardada()
        assertEquals(1, repo.cierres)
        assertNull(vm.estado.value.errorRecuperacion)
        assertNull(vm.estado.value.usuario)
    }
    @Test fun sinTokenOCaducadoSeMuestraElAccesoNormal() = runTest {
        val vm = AccesoViewModel(Repo().apply { usuario = null })
        vm.restaurarSesion(); advanceUntilIdle()
        assertFalse(vm.estado.value.recuperandoSesion)
        assertNull(vm.estado.value.usuario)
        assertNull(vm.estado.value.errorRecuperacion)
    }
    @Test fun noPermiteAccesoManualMientrasRecupera() = runTest {
        val repo = Repo().apply { espera = CompletableDeferred() }; val vm = AccesoViewModel(repo)
        vm.restaurarSesion(); runCurrent(); vm.actualizarCorreo("otra@example.com"); vm.iniciarSesion()
        assertEquals("", vm.estado.value.correo)
        assertFalse(vm.cerrarSesion())
        assertEquals(0, repo.cierres)
        repo.espera!!.complete(Unit); advanceUntilIdle()
    }
}
