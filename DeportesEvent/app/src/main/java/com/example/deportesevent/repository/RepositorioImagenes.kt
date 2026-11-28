package com.example.deportesevent.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.net.toUri
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class RepositorioImagenes(contexto: Context) : ImagenesEventos {
    private val contexto = contexto.applicationContext
    private val carpeta = File(this.contexto.filesDir, "portadas")

    override suspend fun importar(uri: String): String = withContext(Dispatchers.IO) {
        require(uri.toUri().scheme == "content")
        check(carpeta.isDirectory || carpeta.mkdirs())
        val archivo = File(carpeta, "${UUID.randomUUID()}.imagen")
        try {
            val entrada = contexto.contentResolver.openInputStream(uri.toUri())
                ?: throw IOException("No se pudo abrir la imagen.")
            entrada.use { origen ->
                archivo.outputStream().use { destino ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        ensureActive()
                        val leidos = origen.read(buffer)
                        if (leidos == -1) break
                        total += leidos
                        require(total <= 20L * 1024 * 1024) { "La imagen supera los 20 MB." }
                        destino.write(buffer, 0, leidos)
                    }
                }
            }
            // Comprueba el contenido y limita la memoria usada al decodificarlo.
            val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(archivo.path, opciones)
            require(opciones.outWidth > 0 && opciones.outHeight > 0)
            opciones.inJustDecodeBounds = false
            opciones.inSampleSize = 1
            while (maxOf(opciones.outWidth, opciones.outHeight) / opciones.inSampleSize > 1600) {
                opciones.inSampleSize *= 2
            }
            val imagen = BitmapFactory.decodeFile(archivo.path, opciones)
                ?: throw IOException("El archivo no contiene una imagen compatible.")
            imagen.recycle()
            ensureActive()
            Uri.fromFile(archivo).toString()
        } catch (error: Exception) {
            archivo.delete()
            throw error
        }
    }

    override suspend fun eliminarBorrador(portada: String) = withContext(Dispatchers.IO) {
        val uri = portada.toUri()
        if (uri.scheme == "file") {
            val archivo = File(uri.path.orEmpty())
            if (archivo.canonicalFile.parentFile == carpeta.canonicalFile) archivo.delete()
        }
        Unit
    }
}
