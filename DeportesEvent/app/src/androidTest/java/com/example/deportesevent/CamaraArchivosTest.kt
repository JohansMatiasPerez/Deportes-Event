package com.example.deportesevent

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.deportesevent.repository.RepositorioCamara
import com.example.deportesevent.repository.RepositorioImagenes
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CamaraArchivosTest {
    private val contexto = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val autoridad get() = "${contexto.packageName}.fotos"

    @Test fun proveedorPrivadoSoloExponeLaCarpetaTemporal() {
        val proveedor = contexto.packageManager.resolveContentProvider(autoridad, 0)!!
        assertFalse(proveedor.exported); assertTrue(proveedor.grantUriPermissions)
        val permisos = contexto.packageManager.getPackageInfo(contexto.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse("La cámara se delega a su aplicación", "android.permission.CAMERA" in permisos)
        try {
            FileProvider.getUriForFile(contexto, autoridad, File(contexto.filesDir, "cuentas-no-compartidas.txt"))
            fail("No debe exponer filesDir")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun fotoJpegSeImportaYPermaneceTrasEliminarTemporal() = runBlocking {
        val camara = RepositorioCamara(contexto); val imagenes = RepositorioImagenes(contexto)
        val uri = camara.preparar(); var portada: String? = null
        try {
            assertEquals("content", Uri.parse(uri).scheme); assertEquals(autoridad, Uri.parse(uri).authority)
            val foto = Bitmap.createBitmap(64, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(30, 140, 60)) }
            contexto.contentResolver.openOutputStream(Uri.parse(uri), "wt")!!.use { assertTrue(foto.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
            foto.recycle()
            portada = imagenes.importar(uri)
            camara.eliminar(uri)
            val archivo = File(Uri.parse(portada).path!!)
            assertEquals(File(contexto.filesDir, "portadas").canonicalFile, archivo.parentFile!!.canonicalFile)
            val copiada = BitmapFactory.decodeFile(archivo.path)!!
            assertEquals(64, copiada.width); assertEquals(32, copiada.height); copiada.recycle()
            try { contexto.contentResolver.openInputStream(Uri.parse(uri))!!.close(); fail("El temporal ya no debe existir") }
            catch (_: java.io.FileNotFoundException) { }
        } finally {
            camara.eliminar(uri); portada?.let { imagenes.eliminarBorrador(it) }
        }
    }

    @Test fun cancelarBorraElArchivoVacioCreadoParaLaCamara() = runBlocking {
        val camara = RepositorioCamara(contexto)
        val uri = camara.preparar()
        assertEquals(0, contexto.contentResolver.openInputStream(Uri.parse(uri))!!.use { it.readBytes().size })
        camara.eliminar(uri); camara.eliminar(uri)
        try { contexto.contentResolver.openInputStream(Uri.parse(uri))!!.close(); fail() }
        catch (_: java.io.FileNotFoundException) { }
    }

    @Test fun limpiezaNoBorraArchivosAjenosNiRutasFueraDeCamara() = runBlocking {
        val camara = RepositorioCamara(contexto)
        val ajeno = File(contexto.cacheDir, "foto-ajena.jpg").apply { writeText("Conservar") }
        try {
            camara.eliminar(Uri.fromFile(ajeno).toString())
            camara.eliminar("content://otra.app/capturas/foto-ajena.jpg")
            camara.eliminar("content://$autoridad/capturas/../foto-ajena.jpg")
            assertTrue(ajeno.exists()); assertEquals("Conservar", ajeno.readText())
        } finally { ajeno.delete() }
    }

    @Test fun resultadoVacioNoDejaUnaPortadaPrivadaInvalida() = runBlocking {
        val camara = RepositorioCamara(contexto); val imagenes = RepositorioImagenes(contexto)
        val carpeta = File(contexto.filesDir, "portadas")
        val antes = carpeta.list().orEmpty().toSet()
        val uri = camara.preparar()
        try {
            try { imagenes.importar(uri); fail("Debe rechazar la foto vacía") }
            catch (_: IllegalArgumentException) { }
            assertEquals(antes, carpeta.list().orEmpty().toSet())
        } finally { camara.eliminar(uri) }
    }
}
