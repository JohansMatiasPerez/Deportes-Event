package com.example.deportesevent.repository

import com.example.deportesevent.model.Evento
import com.example.deportesevent.remote.ApiEventos
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

class RepositorioEventosRemotos(
    private val api: ApiEventos,
    private val obtenerToken: () -> String?
) : LecturaEventos {
    override suspend fun listar(): List<Evento> = consultar { autorizacion ->
        api.listar(autorizacion).map { it.aEvento() }.also { eventos ->
            require(eventos.map { it.id }.distinct().size == eventos.size)
        }
    }

    override suspend fun detalle(id: String): Evento = consultar { autorizacion ->
        val numero = id.removePrefix("xano:").toLongOrNull()
        require(id.startsWith("xano:") && numero != null && numero > 0)
        api.detalle(autorizacion, numero).aEvento().also { require(it.id == id) }
    }

    private suspend fun <T> consultar(operacion: suspend (String) -> T): T = try {
        val token = obtenerToken()?.takeIf { it.isNotBlank() }
            ?: throw ErrorEventos("La sesión no es válida. Vuelve a iniciar sesión.")
        val resultado = operacion("Bearer $token")
        if (obtenerToken() != token) throw ErrorEventos("La sesión cambió. Vuelve a iniciar sesión.")
        resultado
    } catch (cancelacion: CancellationException) {
        throw cancelacion
    } catch (error: HttpException) {
        throw ErrorEventos(when (error.code()) {
            401, 403 -> "La sesión no es válida. Vuelve a iniciar sesión."
            404 -> "Este evento ya no está disponible. Vuelve al catálogo."
            429 -> "Hay demasiadas solicitudes. Espera unos segundos y vuelve a intentar."
            else -> "No se pudieron consultar los eventos. Inténtalo nuevamente."
        })
    } catch (_: MalformedJsonException) {
        throw ErrorEventos("La respuesta del servidor no es válida. Inténtalo nuevamente.")
    } catch (_: JsonParseException) {
        throw ErrorEventos("La respuesta del servidor no es válida. Inténtalo nuevamente.")
    } catch (_: IllegalArgumentException) {
        throw ErrorEventos("La respuesta del servidor no es válida. Inténtalo nuevamente.")
    } catch (_: NullPointerException) {
        throw ErrorEventos("La respuesta del servidor no es válida. Inténtalo nuevamente.")
    } catch (_: IOException) {
        throw ErrorEventos("No se pudo conectar. Revisa tu conexión a Internet e inténtalo nuevamente.")
    }
}
