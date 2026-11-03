package com.example.deportesevent.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.deportesevent.model.Conexion
import com.example.deportesevent.model.EstadoConexion
import com.example.deportesevent.model.Evento
import com.example.deportesevent.model.MensajeChat
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioConexiones(private val preferencias: DataStore<Preferences>) {
    private val orden = stringPreferencesKey("orden")

    fun conexiones(cuentaId: String): Flow<List<Conexion>> = preferencias.data.map { datos ->
        leer(datos).filter { it.cuentaId == cuentaId }
    }

    suspend fun conectar(cuentaId: String, evento: Evento, participanteId: String): Conexion {
        require(cuentaId.isNotBlank() && evento.id.isNotBlank())
        val participante = requireNotNull(evento.participantes.find { it.id == participanteId })
        var resultado: Conexion? = null
        preferencias.edit { datos ->
            val existente = leer(datos).find {
                it.cuentaId == cuentaId && it.eventoId == evento.id && it.participanteId == participanteId
            }
            if (existente != null) {
                resultado = existente
            } else {
                val conexion = Conexion(
                    id = UUID.randomUUID().toString(), cuentaId = cuentaId,
                    eventoId = evento.id, eventoNombre = evento.nombre,
                    participanteId = participante.id, participanteNombre = participante.nombre,
                    estado = if (participante.interesReciproco) EstadoConexion.MATCH else EstadoConexion.PENDIENTE
                )
                val id = conexion.id
                datos[clave(id, "cuenta")] = cuentaId
                datos[clave(id, "evento")] = evento.id
                datos[clave(id, "eventoNombre")] = evento.nombre
                datos[clave(id, "participante")] = participante.id
                datos[clave(id, "participanteNombre")] = participante.nombre
                datos[clave(id, "estado")] = conexion.estado.name
                datos[orden] = unir(id, datos[orden].orEmpty())
                resultado = conexion
            }
        }
        return requireNotNull(resultado)
    }

    suspend fun enviar(cuentaId: String, conexionId: String, texto: String) {
        val limpio = texto.trim()
        require(limpio.isNotBlank() && limpio.length <= MAXIMO_MENSAJE)
        preferencias.edit { datos ->
            val conexion = requireNotNull(leer(datos).find { it.id == conexionId && it.cuentaId == cuentaId })
            require(conexion.estado == EstadoConexion.MATCH)
            val ahora = System.currentTimeMillis()
            val propio = MensajeChat(UUID.randomUUID().toString(), limpio, true, ahora)
            val respuesta = MensajeChat(
                UUID.randomUUID().toString(),
                "¡Hola! Gracias por escribir. Coordinemos el encuentro en ${conexion.eventoNombre}.",
                false, ahora
            )
            // El envío y su respuesta local se guardan en una misma transacción.
            guardarMensaje(datos, conexionId, propio)
            guardarMensaje(datos, conexionId, respuesta)
        }
    }

    private fun guardarMensaje(datos: MutablePreferences, conexionId: String, mensaje: MensajeChat) {
        val id = mensaje.id
        datos[clave(id, "texto")] = mensaje.texto
        datos[clave(id, "propio")] = mensaje.esPropio.toString()
        datos[clave(id, "fecha")] = mensaje.fecha.toString()
        val ordenMensajes = clave(conexionId, "mensajes")
        datos[ordenMensajes] = unir(datos[ordenMensajes].orEmpty(), id)
    }

    private fun leer(datos: Preferences): List<Conexion> = ids(datos[orden]).map { id ->
        Conexion(
            id, requireNotNull(datos[clave(id, "cuenta")]),
            requireNotNull(datos[clave(id, "evento")]), requireNotNull(datos[clave(id, "eventoNombre")]),
            requireNotNull(datos[clave(id, "participante")]), requireNotNull(datos[clave(id, "participanteNombre")]),
            EstadoConexion.valueOf(requireNotNull(datos[clave(id, "estado")])),
            ids(datos[clave(id, "mensajes")]).map { mensajeId ->
                MensajeChat(
                    mensajeId, requireNotNull(datos[clave(mensajeId, "texto")]),
                    requireNotNull(datos[clave(mensajeId, "propio")]).toBooleanStrict(),
                    requireNotNull(datos[clave(mensajeId, "fecha")]).toLong()
                )
            }
        )
    }

    private fun clave(id: String, campo: String) = stringPreferencesKey("$id.$campo")
    private fun ids(valor: String?) = valor.orEmpty().split(',').filter { it.isNotBlank() }
    // Estos separadores solo contienen UUID; los textos se guardan en claves independientes.
    private fun unir(primero: String, segundo: String) = listOf(primero, segundo).filter { it.isNotEmpty() }.joinToString(",")

    companion object { const val MAXIMO_MENSAJE = 500 }
}
