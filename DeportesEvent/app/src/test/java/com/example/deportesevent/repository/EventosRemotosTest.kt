package com.example.deportesevent.repository

import com.example.deportesevent.remote.ApiEventos
import com.example.deportesevent.model.EventoRemoto
import java.io.IOException
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class EventosRemotosTest {
    private val servidor = MockWebServer()
    private var token: String? = "token-prueba"
    private lateinit var repositorio: RepositorioEventosRemotos
    private val evento = """{"id":7,"nombre":"Encuentro remoto","deporte":"Running","fecha":"30/11/2026","hora":"09:00","lugar":"Santiago","descripcion":"Descripción remota","portada":"Running","organizador":"Ana","organizadorId":23,"ubicacion":{"latitud":-33.4,"longitud":-70.6},"participantes":[]}"""

    @Before fun preparar() {
        servidor.start()
        repositorio = RepositorioEventosRemotos(Retrofit.Builder().baseUrl(servidor.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build().create(ApiEventos::class.java)) { token }
    }
    @After fun cerrar() { servidor.shutdown() }
    private fun respuesta(cuerpo: String = "{}", codigo: Int = 200) {
        servidor.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo).setHeader("Content-Type", "application/json"))
    }
    private suspend fun error(detalle: Boolean = false): String {
        try {
            if (detalle) repositorio.detalle("xano:7") else repositorio.listar()
            fail("Debe rechazarse")
        } catch (error: ErrorEventos) { return error.mensaje }
        return ""
    }
    @Test fun listadoEnviaBearerYConvierteIdentidadesSinParticipantesInventados() = runBlocking {
        respuesta("[$evento]")
        val recibido = repositorio.listar().single()
        assertEquals("xano:7", recibido.id)
        assertEquals("xano:23", recibido.organizadorId)
        assertEquals("Encuentro remoto", recibido.nombre)
        assertEquals(-33.4, recibido.ubicacion!!.latitud, 0.0)
        assertTrue(recibido.participantes.isEmpty())
        val solicitud = servidor.takeRequest()
        assertEquals("GET", solicitud.method)
        assertEquals("/eventos", solicitud.path)
        assertEquals("Bearer token-prueba", solicitud.getHeader("Authorization"))
        assertEquals(0L, solicitud.bodySize)
    }
    @Test fun detalleConsultaElEndpointYConservaPortadaHttps() = runBlocking {
        respuesta(evento.replace("\"portada\":\"Running\"", "\"portada\":\"https://example.com/imagen.png\""))
        assertEquals("https://example.com/imagen.png", repositorio.detalle("xano:7").portada)
        val solicitud = servidor.takeRequest()
        assertEquals("/eventos/7", solicitud.path)
        assertEquals("Bearer token-prueba", solicitud.getHeader("Authorization"))
    }
    @Test fun listaVaciaEsValida() = runBlocking { respuesta("[]"); assertTrue(repositorio.listar().isEmpty()) }
    @Test fun sinTokenNoConsulta() = runBlocking {
        token = null
        assertTrue(error().contains("Vuelve a iniciar sesión"))
        assertEquals(0, servidor.requestCount)
    }
    @Test fun identificadorLocalNoSeEnviaAlServidor() = runBlocking {
        try { repositorio.detalle("running"); fail() } catch (_: ErrorEventos) { }
        assertEquals(0, servidor.requestCount)
    }
    @Test fun eventoInexistenteExplicaEl404() = runBlocking {
        respuesta(codigo = 404); assertTrue(error(true).contains("ya no está disponible"))
    }
    @Test fun tokenRechazadoPideNuevoAcceso() = runBlocking {
        respuesta(codigo = 401); assertTrue(error().contains("Vuelve a iniciar sesión"))
    }
    @Test fun limite429SeTraduce() = runBlocking {
        respuesta(codigo = 429); assertTrue(error().contains("Espera unos segundos"))
    }
    @Test fun error500NoExponeTextoNativo() = runBlocking {
        respuesta("Sensitive native error", 500); assertEquals("No se pudieron consultar los eventos. Inténtalo nuevamente.", error())
    }
    @Test fun datosIncompletosNoSeMuestranComoEventos() = runBlocking {
        respuesta("[{\"id\":7}]"); assertTrue(error().contains("respuesta del servidor no es válida"))
    }
    @Test fun jsonMalformadoNoSeClasificaComoConexion() = runBlocking {
        respuesta("[{malformado"); assertTrue(error().contains("respuesta del servidor no es válida"))
    }
    @Test fun coordenadasIncompletasNoSeConviertenEnCero() = runBlocking {
        respuesta("[${evento.replace("\"longitud\":-70.6", "\"longitud\":null")}]")
        assertTrue(error().contains("respuesta del servidor no es válida"))
    }
    @Test fun detalleDeOtroEventoEsRechazado() = runBlocking {
        respuesta(evento.replace("\"id\":7", "\"id\":8")); assertTrue(error(true).contains("respuesta del servidor no es válida"))
    }
    @Test fun idsDuplicadosNoLleganALaCuadricula() = runBlocking {
        respuesta("[$evento,$evento]"); assertTrue(error().contains("respuesta del servidor no es válida"))
    }
    @Test fun cambioDeSesionDuranteLaConsultaDescartaRespuesta() = runBlocking {
        servidor.enqueue(MockResponse().setBody("[$evento]").setBodyDelay(300, TimeUnit.MILLISECONDS))
        val consulta = async(Dispatchers.IO) { error() }
        assertNotNull(servidor.takeRequest(5, TimeUnit.SECONDS))
        token = null
        assertTrue(consulta.await().contains("sesión cambió"))
    }
    @Test fun sinConexionPermiteReintentar() = runBlocking {
        val sinRed = object : ApiEventos {
            override suspend fun listar(autorizacion: String): List<EventoRemoto> = throw IOException("Sin red")
            override suspend fun detalle(autorizacion: String, id: Long): EventoRemoto = throw IOException("Sin red")
        }
        repositorio = RepositorioEventosRemotos(sinRed) { token }
        assertTrue(error().contains("Revisa tu conexión a Internet"))
    }
    @Test fun cancelacionNoSePresentaComoErrorDeRed() = runBlocking {
        val cancelado = object : ApiEventos {
            override suspend fun listar(autorizacion: String): List<EventoRemoto> = throw CancellationException()
            override suspend fun detalle(autorizacion: String, id: Long): EventoRemoto = throw CancellationException()
        }
        repositorio = RepositorioEventosRemotos(cancelado) { token }
        try { repositorio.listar(); fail() } catch (_: CancellationException) { }
    }
}
