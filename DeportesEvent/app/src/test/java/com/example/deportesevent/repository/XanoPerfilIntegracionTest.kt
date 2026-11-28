package com.example.deportesevent.repository

import com.example.deportesevent.model.ResultadoPerfil
import com.example.deportesevent.remote.RetrofitInstance
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class XanoPerfilIntegracionTest {
    @Test fun editarYRecuperarConCorreoNuevoConservaIdYContrasena() = runBlocking {
        assumeTrue(System.getenv("DEPORTES_XANO_PERFIL_PRUEBA") == "1")
        val repositorio = RepositorioAutenticacion(RetrofitInstance.api)
        val correo = "perfil-${UUID.randomUUID()}@example.com"
        val correoNuevo = "perfil-editado-${UUID.randomUUID()}@example.com"
        val clave = UUID.randomUUID().toString()
        assertTrue(repositorio.registrar("Persona Perfil Retrofit", correo, clave))
        delay(2500)
        val original = repositorio.autenticar(correo, clave)!!
        delay(5000)
        val cambios = original.copy(nombre = " Perfil Editado ", correo = " ${correoNuevo.uppercase()} ",
            ciudad = " Santiago ", deporte = "Fútbol", biografia = " Perfil sintético remoto. ")
        val guardado = (repositorio.actualizarPerfil(correo, cambios) as ResultadoPerfil.Guardado).usuario
        assertEquals(original.id, guardado.id)
        assertEquals("Perfil Editado", guardado.nombre)
        assertEquals(correoNuevo, guardado.correo)
        assertEquals("Santiago", guardado.ciudad)
        assertEquals("Fútbol", guardado.deporte)
        assertEquals("Perfil sintético remoto.", guardado.biografia)
        delay(2500)
        assertEquals(guardado, RetrofitInstance.api.cuentaActual("Bearer ${repositorio.token}").aUsuario())
        repositorio.cerrarSesion()
        delay(5000)
        assertNull(repositorio.autenticar(correo, clave))
        delay(5000)
        assertEquals(guardado, repositorio.autenticar(correoNuevo, clave))
        repositorio.cerrarSesion()
        assertNull(repositorio.token)
    }
}
