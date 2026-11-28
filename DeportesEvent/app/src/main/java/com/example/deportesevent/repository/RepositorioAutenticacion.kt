package com.example.deportesevent.repository

import com.example.deportesevent.model.SolicitudAcceso
import com.example.deportesevent.model.SolicitudRegistro
import com.example.deportesevent.model.Usuario
import com.example.deportesevent.model.SolicitudPerfil
import com.example.deportesevent.model.ResultadoPerfil
import com.example.deportesevent.remote.ApiAutenticacion
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.stream.MalformedJsonException
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class RepositorioAutenticacion(
    private val api: ApiAutenticacion,
    private val almacen: AlmacenSesion = SesionSoloEnMemoria
) : Autenticacion, EdicionPerfil {
    private val cerrojo = Any()
    private var revision = 0L
    @Volatile var token: String? = null
        private set

    private var usuarioId: String? = null

    override suspend fun restaurarSesion(): Usuario? = consultar {
        val turno = iniciarConsulta()
        val guardado = withContext(Dispatchers.IO) {
            synchronized(cerrojo) { if (revision == turno) almacen.leer() else null }
        } ?: return@consultar null
        val usuario = try {
            api.cuentaActual("Bearer $guardado").aUsuario()
        } catch (error: HttpException) {
            if (error.code() != 401 && error.code() != 403) throw error
            withContext(Dispatchers.IO) {
                synchronized(cerrojo) { if (revision == turno) cerrarSesion() }
            }
            return@consultar null
        }
        synchronized(cerrojo) {
            if (revision != turno) null else {
                usuarioId = usuario.id
                token = guardado
                usuario
            }
        }
    }

    override suspend fun registrar(nombre: String, correo: String, contrasena: String): Boolean = consultar {
        try {
            api.registrar(SolicitudRegistro(nombre.trim(), normalizar(correo), contrasena)).aUsuario()
            true
        } catch (error: HttpException) {
            val mensaje = mensajeServidor(error)
            if (error.code() == 400 && mensaje == "El correo ya está registrado.") false
            else throw error
        }
    }

    override suspend fun autenticar(correo: String, contrasena: String): Usuario? {
        val turno = iniciarConsulta()
        withContext(Dispatchers.IO) {
            synchronized(cerrojo) { if (revision == turno) borrarGuardado() }
        }
        return consultar {
            val recibido = try {
                api.acceder(SolicitudAcceso(normalizar(correo), contrasena)).token
            } catch (error: HttpException) {
                if (error.code() == 401 || error.code() == 403) return@consultar null
                throw error
            }
            if (recibido.isNullOrBlank()) throw ErrorAutenticacion("El servidor no entregó una sesión válida. Inténtalo nuevamente.")
            val usuario = api.cuentaActual("Bearer $recibido").aUsuario()
            withContext(Dispatchers.IO) {
                synchronized(cerrojo) {
                    if (revision != turno) null else {
                        try { almacen.guardar(recibido) }
                        catch (_: Exception) { throw ErrorAutenticacion("No se pudo guardar la sesión de forma segura. Inténtalo nuevamente.") }
                        usuarioId = usuario.id
                        token = recibido
                        usuario
                    }
                }
            }
        }
    }

    override suspend fun actualizarPerfil(correoActual: String, usuario: Usuario): ResultadoPerfil = consultar {
        val tokenActual = token ?: throw ErrorAutenticacion("La sesión no es válida. Vuelve a iniciar sesión.")
        val idActual = usuarioId
        val guardado = try {
            api.actualizarPerfil("Bearer $tokenActual", SolicitudPerfil(
                usuario.nombre.trim(), normalizar(usuario.correo), usuario.ciudad.trim(),
                usuario.deporte, usuario.biografia.trim()
            )).aUsuario()
        } catch (error: HttpException) {
            if (error.code() == 400 && mensajeServidor(error) == "El correo ya está registrado.") {
                return@consultar ResultadoPerfil.CorreoDuplicado
            }
            throw error
        }
        require(guardado.id == idActual)
        if (token != tokenActual) throw ErrorAutenticacion("La sesión cambió. Vuelve a iniciar sesión.")
        ResultadoPerfil.Guardado(guardado)
    }

    override fun cerrarSesion() = synchronized(cerrojo) {
        borrarGuardado()
        revision++
        token = null
        usuarioId = null
    }

    fun liberarMemoria() = synchronized(cerrojo) {
        revision++
        token = null
        usuarioId = null
    }

    private fun iniciarConsulta(): Long = synchronized(cerrojo) {
        revision++
        token = null
        usuarioId = null
        revision
    }

    private fun borrarGuardado() {
        try { almacen.borrar() }
        catch (_: Exception) { throw ErrorAutenticacion("No se pudo eliminar la sesión guardada. Inténtalo nuevamente.") }
    }

    private fun normalizar(correo: String) = correo.trim().lowercase(Locale.ROOT)

    private fun mensajeServidor(error: HttpException): String? = try {
        JsonParser.parseString(error.response()?.errorBody()?.string().orEmpty())
            .asJsonObject.get("message")?.asString
    } catch (_: Exception) { null }

    private suspend fun <T> consultar(operacion: suspend () -> T): T = try {
        operacion()
    } catch (cancelacion: CancellationException) {
        throw cancelacion
    } catch (error: HttpException) {
        throw ErrorAutenticacion(when (error.code()) {
            400 -> "Revisa los datos ingresados e inténtalo nuevamente."
            401, 403 -> "La sesión no es válida. Vuelve a iniciar sesión."
            429 -> "Hay demasiados intentos. Espera unos segundos y vuelve a intentar."
            else -> "El servicio no está disponible en este momento. Inténtalo nuevamente."
        })
    } catch (_: MalformedJsonException) {
        throw ErrorAutenticacion("La respuesta del servidor no es válida. Inténtalo nuevamente.")
    } catch (_: IOException) {
        throw ErrorAutenticacion("No se pudo conectar. Revisa tu conexión a Internet e inténtalo nuevamente.")
    } catch (_: JsonParseException) {
        throw ErrorAutenticacion("La respuesta del servidor no es válida. Inténtalo nuevamente.")
    } catch (_: IllegalArgumentException) {
        throw ErrorAutenticacion("La respuesta del servidor no es válida. Inténtalo nuevamente.")
    }
}
