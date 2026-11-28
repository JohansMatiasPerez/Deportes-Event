package com.example.deportesevent.repository

import com.example.deportesevent.model.*
import com.example.deportesevent.remote.ApiAutenticacion
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class SesionPersistenteTest {
    private class Almacen : AlmacenSesion {
        var valor: String? = null
        var falloGuardar = false
        var falloBorrar = false
        @Synchronized override fun leer() = valor
        @Synchronized override fun guardar(token: String) {
            if (falloGuardar) throw IOException()
            valor = token
        }
        @Synchronized override fun borrar() {
            if (falloBorrar) throw IOException()
            valor = null
        }
    }
    private class Api : ApiAutenticacion {
        var accesos = 0
        var consultas = 0
        var bearer: String? = null
        var error: Exception? = null
        var espera: CompletableDeferred<Unit>? = null
        val consultada = CompletableDeferred<Unit>()
        var alConsultar: (() -> Unit)? = null
        override suspend fun registrar(solicitud: SolicitudRegistro) = cuenta()
        override suspend fun acceder(solicitud: SolicitudAcceso): RespuestaAcceso {
            accesos++
            return RespuestaAcceso("token-nuevo-sintetico")
        }
        override suspend fun cuentaActual(autorizacion: String): CuentaRemota {
            consultas++; bearer = autorizacion; consultada.complete(Unit)
            espera?.await()
            error?.let { throw it }
            alConsultar?.invoke()
            return cuenta()
        }
        override suspend fun actualizarPerfil(autorizacion: String, solicitud: SolicitudPerfil) = cuenta()
        private fun cuenta() = CuentaRemota(23, "Persona prueba", "prueba@example.com")
    }
    private fun http(codigo: Int) = HttpException(Response.error<Any>(codigo, "{}".toResponseBody()))

    @Test fun guardaSoloTrasValidarLaCuenta() = runBlocking {
        val almacen = Almacen()
        val api = Api().apply { alConsultar = { assertNull(almacen.valor) } }
        val repo = RepositorioAutenticacion(api, almacen)
        assertEquals("xano:23", repo.autenticar("prueba@example.com", "Clave123")!!.id)
        assertEquals("token-nuevo-sintetico", almacen.valor)
        assertEquals(almacen.valor, repo.token)
    }

    @Test fun reabrirValidaMeSinVolverAEnviarContrasena() = runBlocking {
        val almacen = Almacen().apply { valor = "token-guardado-sintetico" }
        val api = Api()
        val repo = RepositorioAutenticacion(api, almacen)
        assertEquals("xano:23", repo.restaurarSesion()!!.id)
        assertEquals(0, api.accesos)
        assertEquals("Bearer token-guardado-sintetico", api.bearer)
        assertEquals(almacen.valor, repo.token)
    }

    @Test fun sinSesionGuardadaNoConsultaLaRed() = runBlocking {
        val api = Api()
        assertNull(RepositorioAutenticacion(api, Almacen()).restaurarSesion())
        assertEquals(0, api.consultas)
    }

    @Test fun cerrarActividadSoloLiberaMemoriaYPermiteRestaurar() = runBlocking {
        val almacen = Almacen()
        val anterior = RepositorioAutenticacion(Api(), almacen)
        anterior.autenticar("prueba@example.com", "Clave123")
        anterior.liberarMemoria()
        assertNull(anterior.token)
        assertNotNull(almacen.valor)
        assertNotNull(RepositorioAutenticacion(Api(), almacen).restaurarSesion())
    }

    @Test fun cerrarSesionImpideLaRestauracionPosterior() = runBlocking {
        val almacen = Almacen()
        val repo = RepositorioAutenticacion(Api(), almacen)
        repo.autenticar("prueba@example.com", "Clave123")
        repo.cerrarSesion()
        assertNull(repo.token)
        assertNull(almacen.valor)
        assertNull(RepositorioAutenticacion(Api(), almacen).restaurarSesion())
    }

    @Test fun rechazo401O403BorraLaSesionGuardada() = runBlocking {
        for (codigo in listOf(401, 403)) {
            val almacen = Almacen().apply { valor = "token-rechazado-sintetico" }
            val repo = RepositorioAutenticacion(Api().apply { error = http(codigo) }, almacen)
            assertNull(repo.restaurarSesion())
            assertNull(repo.token)
            assertNull(almacen.valor)
        }
    }

    @Test fun faltaDeInternetConservaElTokenParaReintentar() = runBlocking {
        val almacen = Almacen().apply { valor = "token-guardado-sintetico" }
        val api = Api().apply { error = IOException() }
        val repo = RepositorioAutenticacion(api, almacen)
        try { repo.restaurarSesion(); fail() } catch (_: ErrorAutenticacion) {}
        assertEquals("token-guardado-sintetico", almacen.valor)
        assertNull(repo.token)
        api.error = null
        assertNotNull(repo.restaurarSesion())
    }

    @Test fun error500NoSeConfundeConSesionCaducada() = runBlocking {
        val almacen = Almacen().apply { valor = "token-guardado-sintetico" }
        try {
            RepositorioAutenticacion(Api().apply { error = http(500) }, almacen).restaurarSesion()
            fail()
        } catch (_: ErrorAutenticacion) {}
        assertNotNull(almacen.valor)
    }

    @Test fun falloAlGuardarNoIniciaSesionNiUsaTextoSinCifrar() = runBlocking {
        val almacen = Almacen().apply { falloGuardar = true }
        val repo = RepositorioAutenticacion(Api(), almacen)
        try { repo.autenticar("prueba@example.com", "Clave123"); fail() } catch (_: ErrorAutenticacion) {}
        assertNull(repo.token)
        assertNull(almacen.valor)
    }

    @Test fun respuestaTardiaNoResucitaUnaSesionCerrada() = runBlocking {
        val api = Api().apply { espera = CompletableDeferred() }
        val almacen = Almacen()
        val repo = RepositorioAutenticacion(api, almacen)
        val peticion = async(Dispatchers.Default) { repo.autenticar("prueba@example.com", "Clave123") }
        api.consultada.await()
        repo.cerrarSesion()
        api.espera!!.complete(Unit)
        assertNull(peticion.await())
        assertNull(repo.token)
        assertNull(almacen.valor)
    }

    @Test fun restauracionTardiaNoVuelveAGuardarTrasCerrarSesion() = runBlocking {
        val api = Api().apply { espera = CompletableDeferred() }
        val almacen = Almacen().apply { valor = "token-guardado-sintetico" }
        val repo = RepositorioAutenticacion(api, almacen)
        val peticion = async(Dispatchers.Default) { repo.restaurarSesion() }
        api.consultada.await()
        repo.cerrarSesion()
        api.espera!!.complete(Unit)
        assertNull(peticion.await())
        assertNull(almacen.valor)
    }

    @Test fun falloDeBorradoNoFingeQueLaSesionSeCerro() = runBlocking {
        val almacen = Almacen()
        val repo = RepositorioAutenticacion(Api(), almacen)
        repo.autenticar("prueba@example.com", "Clave123")
        almacen.falloBorrar = true
        try { repo.cerrarSesion(); fail() } catch (_: ErrorAutenticacion) {}
        assertNotNull(repo.token)
        assertNotNull(almacen.valor)
    }
}
