package com.example.deportesevent.repository

import com.example.deportesevent.model.*
import com.example.deportesevent.remote.ApiPublicacionEventos
import java.io.File
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import okhttp3.mockwebserver.*
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class PublicacionRemotaTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val servidor = MockWebServer()
    private var token: String? = "token-prueba"
    private lateinit var repositorio: RepositorioPublicacionEventosRemotos
    private val entrada = Evento("", "Corrida de prueba", "Running", "30/11/2026", "09:00", "Santiago", "Descripción sintética", organizadorId = "cuenta-inventada")
    private val respuesta = """{"id":81,"nombre":"Corrida de prueba","deporte":"Running","fecha":"30/11/2026","hora":"09:00","lugar":"Santiago","descripcion":"Descripción sintética","portada":"Running","organizador":"Ana","organizadorId":23,"participantes":[]}"""
    @Before fun preparar() {
        servidor.start()
        repositorio = RepositorioPublicacionEventosRemotos(Retrofit.Builder().baseUrl(servidor.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build().create(ApiPublicacionEventos::class.java), carpeta.root) { token }
    }
    @After fun cerrar() { servidor.shutdown() }
    private fun responder(cuerpo: String = respuesta, codigo: Int = 200) {
        servidor.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo).setHeader("Content-Type", "application/json"))
    }
    private suspend fun error(evento: Evento = entrada): String {
        try { repositorio.publicar(evento); fail("Debe rechazar") }
        catch (error: ErrorEventos) { return error.mensaje }
        return ""
    }
    @Test fun multipartSinImagenUsaTokenSinEnviarIdentidadNiParticipantes() = runBlocking {
        responder()
        val recibido = repositorio.publicar(entrada)
        assertEquals("xano:81", recibido.id)
        assertEquals("xano:23", recibido.organizadorId)
        assertTrue(recibido.participantes.isEmpty())
        val solicitud = servidor.takeRequest()
        assertEquals("POST", solicitud.method); assertEquals("/eventos", solicitud.path)
        assertEquals("Bearer token-prueba", solicitud.getHeader("Authorization"))
        assertTrue(solicitud.getHeader("Content-Type")!!.startsWith("multipart/form-data"))
        val cuerpo = solicitud.body.readUtf8()
        assertTrue(cuerpo.contains("name=\"inicio_utc\""))
        assertTrue(cuerpo.contains(FechaHoraEvento.instante(entrada.fecha, entrada.hora).toString()))
        assertTrue(cuerpo.contains(TimeZone.getDefault().id))
        assertTrue(cuerpo.contains("name=\"portada_recurso\""))
        assertFalse(cuerpo.contains("name=\"imagen\"")); assertFalse(cuerpo.contains("name=\"latitud\""))
        assertFalse(cuerpo.contains("organizador")); assertFalse(cuerpo.contains("participantes"))
    }
    @Test fun archivoPrivadoConExtensionImagenSeEnviaConCoordenadas() = runBlocking {
        val archivo = carpeta.newFile("galeria.imagen")
        archivo.writeBytes(java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAAAXNSR0IArs4c6QAAAARnQU1BAACxjwv8YQUAAAAJcEhZcwAADsMAAA7DAcdvqGQAAAAcSURBVDhPY1DqVvpPCR41YNQAEB41YBgYoPQfAJP3zhBuXk/aAAAAAElFTkSuQmCC"))
        responder(respuesta.replace("\"portada\":\"Running\"", "\"portada\":\"https://example.com/imagen.png\""))
        val publicado = repositorio.publicar(entrada.copy(portada = archivo.toURI().toString(), ubicacion = UbicacionEvento(-33.4, -70.6)))
        assertTrue(publicado.portada.startsWith("https://"))
        val cuerpo = servidor.takeRequest().body.readUtf8()
        assertTrue(cuerpo.contains("name=\"imagen\"; filename=\"portada.png\""))
        assertTrue(cuerpo.contains("Content-Type: image/png"))
        assertTrue(cuerpo.contains("name=\"latitud\"")); assertTrue(cuerpo.contains("-33.4")); assertTrue(cuerpo.contains("-70.6"))
        assertTrue(archivo.exists())
    }
    @Test fun archivoFueraDeCarpetaNoSeSube() = runBlocking {
        val ajeno = File(carpeta.root.parentFile, "ajeno.png")
        assertTrue(error(entrada.copy(portada = ajeno.toURI().toString())).contains("No se pudo abrir"))
        assertEquals(0, servidor.requestCount)
    }
    @Test fun imagenInvalidaOExcesivaNoLlegaAlServidor() = runBlocking {
        val archivo = carpeta.newFile("invalida.imagen"); archivo.writeText("No es una imagen")
        assertTrue(error(entrada.copy(portada = archivo.toURI().toString())).contains("PNG"))
        java.io.RandomAccessFile(archivo, "rw").use { it.setLength(20L * 1024 * 1024 + 1) }
        assertTrue(error(entrada.copy(portada = archivo.toURI().toString())).contains("20 MB"))
        assertEquals(0, servidor.requestCount)
    }
    @Test fun sinTokenNoPublica() = runBlocking {
        token = null; assertTrue(error().contains("iniciar sesión")); assertEquals(0, servidor.requestCount)
    }
    @Test fun erroresHttpNoExponenMensajeNativoNiConfirmanExito() = runBlocking {
        for ((codigo, texto) in listOf(400 to "Revisa los datos", 401 to "iniciar sesión", 403 to "iniciar sesión", 413 to "20 MB", 429 to "Espera unos segundos", 500 to "Revisa el catálogo")) {
            responder("Sensitive native error", codigo)
            val mensaje = error(); assertTrue("$codigo: $mensaje", mensaje.contains(texto)); assertFalse(mensaje.contains("Sensitive"))
        }
    }
    @Test fun respuestaMalformadaOIncompletaAdvierteResultadoIncierto() = runBlocking {
        responder("{malformado"); assertTrue(error().contains("Revisa el catálogo"))
        responder("{\"id\":81}"); assertTrue(error().contains("Revisa el catálogo"))
    }
    @Test fun desconexionNoProvocaReenvioAutomatico() = runBlocking {
        servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
        assertTrue(error().contains("antes de volver a publicar"))
        assertEquals(1, servidor.requestCount)
    }
    @Test fun cambiarSesionDuranteEnvioDescartaRespuesta() = runBlocking {
        servidor.enqueue(MockResponse().setBody(respuesta).setBodyDelay(300, TimeUnit.MILLISECONDS))
        val envio = async(Dispatchers.IO) { error() }
        assertNotNull(servidor.takeRequest(5, TimeUnit.SECONDS)); token = null
        assertTrue(envio.await().contains("sesión cambió"))
    }
    @Test fun coordenadasInvalidasNoPublican() = runBlocking {
        assertTrue(error(entrada.copy(ubicacion = UbicacionEvento(Double.NaN, 0.0))).contains("ubicación"))
        assertEquals(0, servidor.requestCount)
    }
}
