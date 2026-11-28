package com.example.deportesevent.repository

import com.example.deportesevent.model.Deportes
import com.example.deportesevent.model.Evento
import com.example.deportesevent.model.FechaHoraEvento
import com.example.deportesevent.remote.ApiPublicacionEventos
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

class RepositorioPublicacionEventosRemotos(
    private val api: ApiPublicacionEventos,
    private val carpetaPortadas: File,
    private val obtenerToken: () -> String?
) : PublicacionEventos {
    override suspend fun publicar(evento: Evento): Evento = withContext(Dispatchers.IO) {
        val token = obtenerToken()?.takeIf { it.isNotBlank() }
            ?: throw ErrorEventos("La sesión no es válida. Vuelve a iniciar sesión.")
        val instante = FechaHoraEvento.instante(evento.fecha, evento.hora)
            ?: throw ErrorEventos("Revisa la fecha y la hora del evento.")
        val campos = mutableMapOf(
            "nombre" to evento.nombre, "deporte" to evento.deporte,
            "fecha" to evento.fecha, "hora" to evento.hora,
            "inicio_utc" to instante.toString(), "zona_horaria" to TimeZone.getDefault().id,
            "lugar" to evento.lugar, "descripcion" to evento.descripcion,
            "portada_recurso" to if (evento.portada in Deportes.opciones) evento.portada else evento.deporte
        )
        evento.ubicacion?.let {
            if (it.latitud !in -90.0..90.0 || it.longitud !in -180.0..180.0)
                throw ErrorEventos("Revisa la ubicación del evento.")
            campos["latitud"] = it.latitud.toString()
            campos["longitud"] = it.longitud.toString()
        }
        val imagen = prepararImagen(evento.portada)
        try {
            val respuesta = api.publicar("Bearer $token", campos.mapValues {
                it.value.toRequestBody("text/plain; charset=utf-8".toMediaType())
            }, imagen).aEvento()
            if (obtenerToken() != token) throw ErrorEventos("La sesión cambió. Vuelve a iniciar sesión.")
            respuesta
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (error: HttpException) {
            throw ErrorEventos(when (error.code()) {
                401, 403 -> "La sesión no es válida. Vuelve a iniciar sesión."
                400, 422 -> "Revisa los datos, la fecha y la imagen del evento."
                413 -> "La imagen supera los 20 MB. Elige otra."
                429 -> "Hay demasiadas solicitudes. Espera unos segundos y vuelve a intentar."
                else -> MENSAJE_SIN_CONFIRMACION
            })
        } catch (_: MalformedJsonException) {
            throw ErrorEventos(MENSAJE_SIN_CONFIRMACION)
        } catch (_: JsonParseException) {
            throw ErrorEventos(MENSAJE_SIN_CONFIRMACION)
        } catch (_: IllegalArgumentException) {
            throw ErrorEventos(MENSAJE_SIN_CONFIRMACION)
        } catch (_: NullPointerException) {
            throw ErrorEventos(MENSAJE_SIN_CONFIRMACION)
        } catch (_: IOException) {
            throw ErrorEventos("No se pudo confirmar la publicación. Revisa tu conexión y el catálogo antes de volver a publicar.")
        }
    }

    private fun prepararImagen(portada: String): MultipartBody.Part? {
        if (portada in Deportes.opciones) return null
        try {
            val archivo = File(URI(portada)).canonicalFile
            require(archivo.parentFile == carpetaPortadas.canonicalFile && archivo.isFile)
            require(archivo.length() in 1..20L * 1024 * 1024)
            val cabecera = ByteArray(12)
            val leidos = archivo.inputStream().use { it.read(cabecera) }
            val (extension, tipo) = when {
                leidos >= 8 && cabecera.take(8) == listOf(137,80,78,71,13,10,26,10).map { it.toByte() } -> "png" to "image/png"
                leidos >= 3 && cabecera[0] == 255.toByte() && cabecera[1] == 216.toByte() && cabecera[2] == 255.toByte() -> "jpg" to "image/jpeg"
                leidos >= 6 && String(cabecera, 0, 6, Charsets.US_ASCII) in listOf("GIF87a", "GIF89a") -> "gif" to "image/gif"
                leidos == 12 && String(cabecera, 0, 4, Charsets.US_ASCII) == "RIFF" && String(cabecera, 8, 4, Charsets.US_ASCII) == "WEBP" -> "webp" to "image/webp"
                else -> throw IllegalArgumentException()
            }
            return MultipartBody.Part.createFormData("imagen", "portada.$extension", archivo.asRequestBody(tipo.toMediaType()))
        } catch (_: Exception) {
            throw ErrorEventos("No se pudo abrir la imagen. Elige un archivo PNG, JPEG, GIF o WebP de hasta 20 MB.")
        }
    }

    companion object {
        const val MENSAJE_SIN_CONFIRMACION = "No se pudo confirmar la publicación. Revisa el catálogo antes de volver a publicar."
    }
}
