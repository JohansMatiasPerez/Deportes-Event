package com.example.deportesevent.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class ProveedorFotos : FileProvider()

class RepositorioCamara(contexto: Context) : CapturaFotos {
    private val contexto = contexto.applicationContext
    private val carpeta = File(this.contexto.cacheDir, "camara")
    private val autoridad = "${this.contexto.packageName}.fotos"

    override suspend fun preparar(): String {
        var archivo: File? = null
        try {
            return withContext(Dispatchers.IO) {
                check(carpeta.isDirectory || carpeta.mkdirs())
                val nuevo = File.createTempFile("foto-", ".jpg", carpeta)
                archivo = nuevo
                val uri = FileProvider.getUriForFile(contexto, autoridad, nuevo).toString()
                ensureActive()
                uri
            }
        } catch (error: Exception) {
            archivo?.delete()
            throw error
        }
    }

    override suspend fun eliminar(uri: String) = withContext(Dispatchers.IO) {
        val contenido = Uri.parse(uri)
        val segmentos = contenido.pathSegments
        if (contenido.scheme != "content" || contenido.authority != autoridad ||
            segmentos.size != 2 || segmentos[0] != "capturas") return@withContext
        val nombre = segmentos[1]
        if (!nombre.startsWith("foto-") || !nombre.endsWith(".jpg")) return@withContext
        val archivo = File(carpeta, nombre).canonicalFile
        if (archivo.parentFile != carpeta.canonicalFile) return@withContext
        contexto.revokeUriPermission(contenido, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        archivo.delete()
        Unit
    }
}
