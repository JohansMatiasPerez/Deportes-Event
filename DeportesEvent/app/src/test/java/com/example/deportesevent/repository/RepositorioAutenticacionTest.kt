package com.example.deportesevent.repository

import com.example.deportesevent.remote.ApiAutenticacion
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RepositorioAutenticacionTest {
    private val servidor = MockWebServer()
    private lateinit var repositorio: RepositorioAutenticacion
    private val cuenta = """{"id":23,"name":"Ana Prueba","email":"ana@ejemplo.com","ciudad":null,"deporte":null,"biografia":null}"""

    @Before fun preparar() {
        servidor.start()
        repositorio = RepositorioAutenticacion(Retrofit.Builder()
            .baseUrl(servidor.url("/api/"))
            .addConverterFactory(GsonConverterFactory.create()).build()
            .create(ApiAutenticacion::class.java))
    }

    @After fun cerrar() { servidor.shutdown() }

    private fun respuesta(cuerpo: String, codigo: Int = 200) {
        servidor.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo)
            .setHeader("Content-Type", "application/json"))
    }

    @Test fun registroEnviaElContratoNormalizadoSinConfirmacionNiToken() = runBlocking {
        respuesta(cuenta)
        assertTrue(repositorio.registrar(" Ana Prueba ", " ANA@Ejemplo.com ", "Prueba123"))
        val solicitud = servidor.takeRequest()
        assertEquals("POST", solicitud.method)
        assertEquals("/api/auth/signup", solicitud.path)
        assertEquals("""{"name":"Ana Prueba","email":"ana@ejemplo.com","password":"Prueba123"}""", solicitud.body.readUtf8())
        assertNull(solicitud.getHeader("Authorization"))
        assertNull(repositorio.token)
    }

    @Test fun duplicadoEsUnResultadoDelRegistro() = runBlocking {
        respuesta("""{"message":"El correo ya está registrado."}""", 400)
        assertFalse(repositorio.registrar("Ana", "ana@ejemplo.com", "Prueba123"))
    }

    @Test fun otroError400NoSeConfundeConCorreoDuplicado() = runBlocking {
        respuesta("""{"message":"Invalid input"}""", 400)
        assertTrue(error { repositorio.registrar("Ana", "ana@ejemplo.com", "Prueba123") }.contains("Revisa los datos"))
    }

    @Test fun accesoConsultaMeConBearerYSeparaElIdentificadorLocal() = runBlocking {
        respuesta("""{"authToken":"token-sintetico"}""")
        respuesta(cuenta)
        val usuario = repositorio.autenticar(" ANA@Ejemplo.com ", "Prueba123")!!
        assertEquals("Ana Prueba", usuario.nombre)
        assertEquals("xano:23", usuario.id)
        assertEquals("", usuario.ciudad)
        val acceso = servidor.takeRequest()
        assertEquals("/api/auth/login", acceso.path)
        assertEquals("POST", acceso.method)
        assertEquals("""{"email":"ana@ejemplo.com","password":"Prueba123"}""", acceso.body.readUtf8())
        val consulta = servidor.takeRequest()
        assertEquals("GET", consulta.method)
        assertEquals("/api/auth/me", consulta.path)
        assertEquals("Bearer token-sintetico", consulta.getHeader("Authorization"))
        assertEquals("token-sintetico", repositorio.token)
        repositorio.cerrarSesion()
        assertNull(repositorio.token)
    }

    @Test fun claveIncorrectaNoConsultaMeNiConservaToken() = runBlocking {
        respuesta("{}", 403)
        assertNull(repositorio.autenticar("ana@ejemplo.com", "Otra1234"))
        assertNull(repositorio.token)
        assertEquals(1, servidor.requestCount)
    }

    @Test fun tokenVacioNoIniciaSesion() = runBlocking {
        respuesta("""{"authToken":""}""")
        assertTrue(error { repositorio.autenticar("ana@ejemplo.com", "Prueba123") }.contains("sesión válida"))
        assertNull(repositorio.token)
        assertEquals(1, servidor.requestCount)
    }

    @Test fun falloDeMeNoDejaUnaSesionParcial() = runBlocking {
        respuesta("""{"authToken":"temporal"}""")
        respuesta("{}", 401)
        assertTrue(error { repositorio.autenticar("ana@ejemplo.com", "Prueba123") }.contains("Vuelve a iniciar"))
        assertNull(repositorio.token)
    }

    @Test fun respuestaDeCuentaIncompletaSeRechaza() = runBlocking {
        respuesta("""{"authToken":"temporal"}""")
        respuesta("{}")
        assertTrue(error { repositorio.autenticar("ana@ejemplo.com", "Prueba123") }.contains("respuesta del servidor"))
        assertNull(repositorio.token)
    }

    @Test fun limiteDeSolicitudesTieneMensajeEnEspanol() = runBlocking {
        respuesta("""{"message":"Too many requests"}""", 429)
        assertTrue(error { repositorio.autenticar("ana@ejemplo.com", "Prueba123") }.contains("Espera unos segundos"))
    }

    @Test fun error500NoExponeElTextoNativo() = runBlocking {
        respuesta("""{"message":"ERROR_FATAL internal details"}""", 500)
        val mensaje = error { repositorio.registrar("Ana", "ana@ejemplo.com", "Prueba123") }
        assertTrue(mensaje.contains("servicio no está disponible"))
        assertFalse(mensaje.contains("ERROR_FATAL"))
    }

    @Test fun jsonInvalidoNoIniciaSesion() = runBlocking {
        respuesta("esto no es json")
        error { repositorio.autenticar("ana@ejemplo.com", "Prueba123") }
        assertNull(repositorio.token)
    }

    @Test fun cancelarDuranteMeNoGuardaToken() = runBlocking {
        respuesta("""{"authToken":"temporal"}""")
        servidor.enqueue(MockResponse().setBody(cuenta).setBodyDelay(1, TimeUnit.SECONDS))
        val operacion = async(Dispatchers.Default) { repositorio.autenticar("ana@ejemplo.com", "Prueba123") }
        assertNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
        assertNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
        operacion.cancel()
        try { operacion.await(); fail("Debe propagarse la cancelación") } catch (_: CancellationException) { }
        assertNull(repositorio.token)
    }

    private suspend fun error(operacion: suspend () -> Any?): String {
        try { operacion(); fail("Se esperaba un error recuperable") }
        catch (error: ErrorAutenticacion) { return error.mensaje }
        return ""
    }
}
