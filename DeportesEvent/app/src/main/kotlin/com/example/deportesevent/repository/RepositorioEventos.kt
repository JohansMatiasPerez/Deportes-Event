package com.example.deportesevent.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.deportesevent.model.Evento
import com.example.deportesevent.model.ParticipanteEvento
import com.example.deportesevent.model.UbicacionEvento
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioEventos(private val preferencias: DataStore<Preferences>) {
    private val claveOrden = stringPreferencesKey("orden")
    val eventos: Flow<List<Evento>> = preferencias.data.map { leerGuardados(it) + iniciales }

    suspend fun publicar(evento: Evento): Evento {
        require(!evento.organizadorId.isNullOrBlank() && !evento.organizador.isNullOrBlank())
        val publicado = evento.copy(id = UUID.randomUUID().toString(), participantes = emptyList())
        preferencias.edit { datos ->
            val id = publicado.id
            datos[clave(id, "nombre")] = publicado.nombre
            datos[clave(id, "deporte")] = publicado.deporte
            datos[clave(id, "fecha")] = publicado.fecha
            datos[clave(id, "hora")] = publicado.hora
            datos[clave(id, "lugar")] = publicado.lugar
            publicado.ubicacion?.let { ubicacion ->
                datos[clave(id, "latitud")] = ubicacion.latitud.toString()
                datos[clave(id, "longitud")] = ubicacion.longitud.toString()
            }
            datos[clave(id, "descripcion")] = publicado.descripcion
            datos[clave(id, "portada")] = publicado.portada
            datos[clave(id, "organizador")] = requireNotNull(publicado.organizador)
            datos[clave(id, "organizadorId")] = requireNotNull(publicado.organizadorId)
            // Solo los identificadores UUID, generados aquí, se separan por comas.
            val anterior = datos[claveOrden].orEmpty()
            datos[claveOrden] = if (anterior.isEmpty()) id else "$id,$anterior"
        }
        return publicado
    }

    private fun leerGuardados(datos: Preferences): List<Evento> =
        datos[claveOrden].orEmpty().split(',').filter { it.isNotBlank() }.map { id ->
            Evento(
                id = id,
                nombre = requireNotNull(datos[clave(id, "nombre")]),
                deporte = requireNotNull(datos[clave(id, "deporte")]),
                fecha = requireNotNull(datos[clave(id, "fecha")]),
                hora = requireNotNull(datos[clave(id, "hora")]),
                lugar = requireNotNull(datos[clave(id, "lugar")]),
                descripcion = requireNotNull(datos[clave(id, "descripcion")]),
                portada = requireNotNull(datos[clave(id, "portada")]),
                organizador = requireNotNull(datos[clave(id, "organizador")]),
                organizadorId = requireNotNull(datos[clave(id, "organizadorId")]),
                ubicacion = leerUbicacion(datos, id)
            )
        }

    private fun leerUbicacion(datos: Preferences, id: String): UbicacionEvento? {
        val latitud = datos[clave(id, "latitud")]?.toDoubleOrNull() ?: return null
        val longitud = datos[clave(id, "longitud")]?.toDoubleOrNull() ?: return null
        return if (latitud in -90.0..90.0 && longitud in -180.0..180.0) UbicacionEvento(latitud, longitud) else null
    }

    private fun clave(id: String, campo: String) = stringPreferencesKey("$id.$campo")

    companion object {
        val iniciales = listOf(
            Evento(
                id = "running",
                nombre = "Corrida Parque Metropolitano",
                deporte = "Running",
                fecha = "14/11/2026",
                hora = "09:00",
                lugar = "Parque Metropolitano · acceso Pío Nono · Santiago, Chile",
                ubicacion = UbicacionEvento(-33.4305537, -70.6363473),
                descripcion = "Comparte una corrida recreativa de 5 km en el Parque Metropolitano. " +
                    "Nos reunimos en el acceso de Pío Nono para disfrutar del deporte en compañía.",
                participantes = listOf(
                    ParticipanteEvento("vale", "Valentina Rojas", "5 km · Ritmo tranquilo"),
                    ParticipanteEvento("nico", "Nicolás Soto", "Primera corrida de 5 km", interesReciproco = true)
                )
            ),
            Evento(
                id = "futbol",
                nombre = "Fútbol en el Estadio Nacional",
                deporte = "Fútbol",
                fecha = "15/11/2026",
                hora = "11:00",
                lugar = "Estadio Nacional · Ñuñoa · Santiago, Chile",
                ubicacion = UbicacionEvento(-33.4644934, -70.6118801),
                descripcion = "Un encuentro amistoso en Ñuñoa para compartir una mañana de fútbol. " +
                    "Conoce a otros aficionados y coordina tu participación.",
                participantes = listOf(
                    ParticipanteEvento("luz", "Lucía Torres", "Partidos amistosos"),
                    ParticipanteEvento("tomi", "Tomás Díaz", "Juego por diversión", interesReciproco = true)
                )
            ),
            Evento(
                id = "basquet",
                nombre = "Básquet Parque O’Higgins",
                deporte = "Básquet",
                fecha = "21/11/2026",
                hora = "10:00",
                lugar = "Parque O’Higgins · Santiago, Chile",
                ubicacion = UbicacionEvento(-33.4641564, -70.6607714),
                descripcion = "Disfruta una mañana de básquet en las canchas del Parque O’Higgins. " +
                    "Encuentra compañía y organiza el punto de encuentro antes de jugar.",
                participantes = listOf(
                    ParticipanteEvento("dani", "Daniela Muñoz", "Básquet recreativo"),
                    ParticipanteEvento("cris", "Cristóbal Silva", "Aprendiendo a jugar", interesReciproco = true)
                )
            )
        )
    }
}
