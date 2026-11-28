package com.example.deportesevent.repository

import com.example.deportesevent.remote.RetrofitInstance
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class XanoEventosIntegracionTest {
    @Test fun consultaListadoDetalleY404ConSesionRealSinPublicarEventos() = runBlocking {
        assumeTrue(System.getenv("DEPORTES_XANO_EVENTOS_PRUEBA") == "1")
        val autenticacion = RepositorioAutenticacion(RetrofitInstance.api)
        val correo = "catalogo-${UUID.randomUUID()}@example.com"
        val clave = UUID.randomUUID().toString()
        assertTrue(autenticacion.registrar("Persona Catálogo Retrofit", correo, clave))
        delay(2500)
        assertNotNull(autenticacion.autenticar(correo, clave))
        val eventos = RepositorioEventosRemotos(RetrofitInstance.eventos) { autenticacion.token }
        delay(2500)
        val listado = eventos.listar()
        assertTrue("Se requieren los eventos sintéticos conservados del bloque 2", listado.isNotEmpty())
        val conImagen = listado.firstOrNull { it.portada.startsWith("https://") }
        assertNotNull("Se conserva la portada HTTPS del bloque 2", conImagen)
        delay(2500)
        val detalle = eventos.detalle(conImagen!!.id)
        assertEquals(conImagen, detalle)
        assertTrue(detalle.participantes.isEmpty())
        delay(2500)
        try { eventos.detalle("xano:99999999"); fail("Debe devolver 404") }
        catch (error: ErrorEventos) { assertTrue(error.mensaje.contains("ya no está disponible")) }
        autenticacion.cerrarSesion()
        try { eventos.listar(); fail("No debe consultar sin token") }
        catch (error: ErrorEventos) { assertTrue(error.mensaje.contains("Vuelve a iniciar sesión")) }
    }
}
