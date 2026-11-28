package com.example.deportesevent.repository

import com.example.deportesevent.model.*
import com.example.deportesevent.remote.RetrofitInstance
import java.io.File
import java.util.UUID
import java.util.TimeZone
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import okhttp3.OkHttpClient
import okhttp3.Request

class XanoPublicacionIntegracionTest {
    @get:Rule val carpeta = TemporaryFolder()
    @Test fun publicaDosEventosSinteticosYRecuperaPortadaCoordenadasEIdentidad() = runBlocking {
        assumeTrue(System.getenv("DEPORTES_XANO_PUBLICACION_PRUEBA") == "1")
        val anterior = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Santiago"))
        val acceso = RepositorioAutenticacion(RetrofitInstance.api)
        try {
            val correo = "publicacion-${UUID.randomUUID()}@example.com"
            val clave = UUID.randomUUID().toString()
            assertTrue(acceso.registrar("Persona Publicación Retrofit", correo, clave))
            delay(2500)
            val usuario = acceso.autenticar(correo, clave)!!
            val publicacion = RepositorioPublicacionEventosRemotos(RetrofitInstance.publicacion, carpeta.root) { acceso.token }
            val lectura = RepositorioEventosRemotos(RetrofitInstance.eventos) { acceso.token }
            val futuro = Date(System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000)
            val base = Evento("", "Prueba publicación Android ${UUID.randomUUID().toString().take(8)}", "Running",
                SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(futuro),
                SimpleDateFormat("HH:mm", Locale.ROOT).format(futuro),
                "Lugar sintético Santiago", "Evento sintético de integración de publicación remota.",
                organizador = "Nombre inventado", organizadorId = "xano:99999999")
            delay(2500)
            val sinImagen = publicacion.publicar(base)
            assertEquals(usuario.id, sinImagen.organizadorId)
            assertEquals(usuario.nombre, sinImagen.organizador)
            assertEquals("Running", sinImagen.portada); assertNull(sinImagen.ubicacion)
            assertTrue(sinImagen.participantes.isEmpty())
            delay(2500); assertEquals(sinImagen, lectura.detalle(sinImagen.id))
            val archivo = carpeta.newFile("galeria.imagen")
            archivo.writeBytes(java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAAAXNSR0IArs4c6QAAAARnQU1BAACxjwv8YQUAAAAJcEhZcwAADsMAAA7DAcdvqGQAAAAcSURBVDhPY1DqVvpPCR41YNQAEB41YBgYoPQfAJP3zhBuXk/aAAAAAElFTkSuQmCC"))
            delay(2500)
            val conImagen = publicacion.publicar(base.copy(nombre = base.nombre + " imagen", portada = archivo.toURI().toString(), ubicacion = UbicacionEvento(-33.435, -70.634)))
            assertNotEquals(sinImagen.id, conImagen.id)
            assertEquals(usuario.id, conImagen.organizadorId)
            assertTrue(conImagen.portada.startsWith("https://")); assertTrue(conImagen.participantes.isEmpty())
            assertEquals(-33.435, conImagen.ubicacion!!.latitud, 0.000001)
            assertEquals(-70.634, conImagen.ubicacion.longitud, 0.000001)
            delay(2500); assertEquals(conImagen, lectura.detalle(conImagen.id))
            delay(2500)
            val lista = lectura.listar()
            assertEquals(sinImagen, lista.single { it.id == sinImagen.id })
            assertEquals(conImagen, lista.single { it.id == conImagen.id })
            OkHttpClient().newCall(Request.Builder().url(conImagen.portada).build()).execute().use {
                assertEquals(200, it.code)
                assertTrue(it.header("Content-Type").orEmpty().startsWith("image/"))
                assertTrue(it.body!!.bytes().isNotEmpty())
            }
        } finally {
            acceso.cerrarSesion(); TimeZone.setDefault(anterior)
        }
    }
}
