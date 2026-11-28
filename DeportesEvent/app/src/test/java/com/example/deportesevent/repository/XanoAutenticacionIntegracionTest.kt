package com.example.deportesevent.repository

import com.example.deportesevent.remote.RetrofitInstance
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class XanoAutenticacionIntegracionTest {
    @Test fun registroDuplicadoAccesoIncorrectoYCuentaActualEnXano() = runBlocking {
        assumeTrue(System.getenv("DEPORTES_XANO_PRUEBA") == "1")
        val repositorio = RepositorioAutenticacion(RetrofitInstance.api)
        val correo = "retrofit-${UUID.randomUUID()}@example.com"
        val clave = UUID.randomUUID().toString()
        assertTrue(repositorio.registrar("Persona Retrofit", correo, clave))
        delay(2500)
        assertFalse(repositorio.registrar("Persona Retrofit", correo.uppercase(), clave))
        delay(2500)
        assertNull(repositorio.autenticar(correo, "Incorrecta123"))
        delay(2500)
        val usuario = repositorio.autenticar(correo.uppercase(), clave)!!
        assertEquals(correo, usuario.correo)
        assertEquals("Persona Retrofit", usuario.nombre)
        assertTrue(usuario.id.startsWith("xano:"))
        assertFalse(repositorio.token.isNullOrBlank())
        repositorio.cerrarSesion()
        assertNull(repositorio.token)
    }
}
