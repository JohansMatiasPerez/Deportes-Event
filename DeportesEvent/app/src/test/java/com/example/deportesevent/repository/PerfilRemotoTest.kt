package com.example.deportesevent.repository

import com.example.deportesevent.model.ResultadoPerfil
import com.example.deportesevent.model.Usuario
import com.example.deportesevent.remote.ApiAutenticacion
import com.google.gson.JsonParser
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
import java.util.concurrent.TimeUnit

class PerfilRemotoTest {
    private val servidor = MockWebServer()
    private lateinit var repositorio: RepositorioAutenticacion
    private val cuenta = """{"id":23,"name":"Ana","email":"ana@example.com"}"""
    private val cambios = Usuario(" Ana Nueva ", " NUEVA@EXAMPLE.COM ", " Santiago ", "Fútbol", " Biografía ")

    @Before fun preparar() {
        servidor.start()
        repositorio = RepositorioAutenticacion(Retrofit.Builder().baseUrl(servidor.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build().create(ApiAutenticacion::class.java))
    }
    @After fun cerrar() { servidor.shutdown() }
    private fun respuesta(cuerpo: String = "{}", codigo: Int = 200) {
        servidor.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo).setHeader("Content-Type", "application/json"))
    }
    private suspend fun acceder() {
        respuesta("""{"authToken":"token-sintetico"}""")
        respuesta(cuenta)
        repositorio.autenticar("ana@example.com", "Prueba123")
        servidor.takeRequest(); servidor.takeRequest()
    }
    private suspend fun error(): String {
        try { repositorio.actualizarPerfil("ana@example.com", cambios); fail("Debe rechazarse") }
        catch (error: ErrorAutenticacion) { return error.mensaje }
        return ""
    }

    @Test fun patchEnviaSoloLosCincoCamposYBearerYUsaLaRespuestaDelServidor() = runBlocking {
        acceder()
        respuesta("""{"id":23,"name":"Nombre del servidor","email":"nueva@example.com","ciudad":"Santiago","deporte":"Fútbol","biografia":"Biografía"}""")
        val resultado = repositorio.actualizarPerfil("correo-no-enviado@example.com", cambios) as ResultadoPerfil.Guardado
        assertEquals("Nombre del servidor", resultado.usuario.nombre)
        assertEquals("xano:23", resultado.usuario.id)
        val solicitud = servidor.takeRequest()
        assertEquals("PATCH", solicitud.method)
        assertEquals("/perfil", solicitud.path)
        assertEquals("Bearer token-sintetico", solicitud.getHeader("Authorization"))
        val cuerpo = JsonParser.parseString(solicitud.body.readUtf8()).asJsonObject
        assertEquals(setOf("name", "email", "ciudad", "deporte", "biografia"), cuerpo.keySet())
        assertEquals("Ana Nueva", cuerpo["name"].asString)
        assertEquals("nueva@example.com", cuerpo["email"].asString)
        assertEquals("Santiago", cuerpo["ciudad"].asString)
        assertEquals("Biografía", cuerpo["biografia"].asString)
    }
    @Test fun sinSesionNoHacePeticiones() = runBlocking {
        assertTrue(error().contains("Vuelve a iniciar sesión"))
        assertEquals(0, servidor.requestCount)
    }
    @Test fun cerrarSesionImpideGuardar() = runBlocking {
        acceder(); repositorio.cerrarSesion()
        error()
        assertEquals(2, servidor.requestCount)
    }
    @Test fun duplicadoEsCorregibleSinPerderToken() = runBlocking {
        acceder()
        respuesta("""{"message":"El correo ya está registrado."}""", 400)
        assertEquals(ResultadoPerfil.CorreoDuplicado, repositorio.actualizarPerfil("ana@example.com", cambios))
        assertNotNull(repositorio.token)
        respuesta(cuenta)
        assertTrue(repositorio.actualizarPerfil("ana@example.com", cambios) is ResultadoPerfil.Guardado)
    }
    @Test fun otro400NoSeConfundeConDuplicado() = runBlocking {
        acceder(); respuesta("""{"message":"Invalid input"}""", 400)
        assertTrue(error().contains("Revisa los datos"))
    }
    @Test fun sesionRechazadaTieneMensajeParaVolverAAcceder() = runBlocking {
        acceder(); respuesta(codigo = 401)
        assertTrue(error().contains("Vuelve a iniciar sesión"))
    }
    @Test fun limite429PermiteReintentarSinBorrarToken() = runBlocking {
        acceder(); respuesta(codigo = 429)
        assertTrue(error().contains("Espera unos segundos"))
        assertNotNull(repositorio.token)
    }
    @Test fun error500NoExponeMensajeNativo() = runBlocking {
        acceder(); respuesta("""{"message":"ERROR_FATAL"}""", 500)
        assertTrue(error().contains("servicio no está disponible"))
    }
    @Test fun respuestaIncompletaNoConfirmaGuardado() = runBlocking {
        acceder(); respuesta()
        assertTrue(error().contains("respuesta del servidor"))
    }
    @Test fun otraIdentidadNoSustituyeLaCuentaActual() = runBlocking {
        acceder(); respuesta(cuenta.replace("23", "24"))
        assertTrue(error().contains("respuesta del servidor"))
    }
    @Test fun jsonInvalidoNoConfirmaGuardado() = runBlocking {
        acceder(); respuesta("no es json")
        assertTrue(error().contains("respuesta del servidor"))
    }
    @Test fun desconexionProduceErrorRecuperable() = runBlocking {
        acceder(); servidor.shutdown()
        assertTrue(error().contains("conexión a Internet"))
    }
    @Test fun cancelarPropagaLaCancelacion() = runBlocking {
        acceder()
        servidor.enqueue(MockResponse().setBody(cuenta).setBodyDelay(1, TimeUnit.SECONDS))
        val peticion = async(Dispatchers.Default) { repositorio.actualizarPerfil("ana@example.com", cambios) }
        assertNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
        peticion.cancel()
        try { peticion.await(); fail("Debe cancelarse") } catch (_: CancellationException) { }
    }
    @Test fun cerrarDurantePatchNoPublicaUnResultadoEnOtraSesion() = runBlocking {
        acceder()
        servidor.enqueue(MockResponse().setBody(cuenta).setBodyDelay(1, TimeUnit.SECONDS))
        val peticion = async(Dispatchers.Default) {
            try { repositorio.actualizarPerfil("ana@example.com", cambios); false }
            catch (_: ErrorAutenticacion) { true }
        }
        assertNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
        repositorio.cerrarSesion()
        assertTrue(peticion.await())
        assertNull(repositorio.token)
    }
}
