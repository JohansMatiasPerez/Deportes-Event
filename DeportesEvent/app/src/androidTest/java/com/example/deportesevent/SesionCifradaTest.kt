package com.example.deportesevent

import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.deportesevent.repository.AlmacenSesionSeguro
import java.io.File
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SesionCifradaTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val almacen = AlmacenSesionSeguro(contexto)
    private val archivo get() = File(contexto.noBackupFilesDir, "sesion/token.bin")
    @Before fun preparar() {
        check(Build.MODEL.contains("sdk")) { "Esta prueba de almacenamiento se limita al emulador de pruebas." }
        almacen.borrar()
    }
    @After fun limpiar() { if (Build.MODEL.contains("sdk")) almacen.borrar() }

    @Test fun cifraSinTextoPlanoConIvNuevoYSeRecuperaConOtraInstancia() {
        val sintetico = "token-sintetico-no-real-sesion"
        almacen.guardar(sintetico)
        val primero = archivo.readBytes()
        assertFalse(String(primero, Charsets.ISO_8859_1).contains(sintetico))
        assertTrue(archivo.canonicalPath.startsWith(contexto.noBackupFilesDir.canonicalPath + File.separator))
        assertEquals(sintetico, AlmacenSesionSeguro(contexto).leer())
        almacen.guardar(sintetico)
        assertFalse(primero.contentEquals(archivo.readBytes()))
        assertEquals(sintetico, almacen.leer())
    }

    @Test fun archivoAlteradoNoAbreSesionYSeDescarta() {
        almacen.guardar("token-sintetico-no-real-sesion")
        val bytes = archivo.readBytes()
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
        archivo.writeBytes(bytes)
        assertNull(AlmacenSesionSeguro(contexto).leer())
        assertFalse(archivo.exists())
    }

    @Test fun borrarImpideRestaurarEnOtraInstancia() {
        almacen.guardar("token-sintetico-no-real-sesion")
        almacen.borrar()
        assertFalse(archivo.exists())
        assertNull(AlmacenSesionSeguro(contexto).leer())
    }
}
