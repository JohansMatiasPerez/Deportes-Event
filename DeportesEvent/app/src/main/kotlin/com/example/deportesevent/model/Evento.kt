package com.example.deportesevent.model

data class Evento(
    val id: String,
    val nombre: String,
    val deporte: String,
    val fecha: String,
    val hora: String,
    val lugar: String,
    val descripcion: String,
    val participantes: List<ParticipanteEvento> = emptyList(),
    val portada: String = deporte,
    val organizador: String? = null,
    val organizadorId: String? = null,
    val ubicacion: UbicacionEvento? = null
)

data class UbicacionEvento(val latitud: Double, val longitud: Double)

data class ParticipanteEvento(
    val id: String,
    val nombre: String,
    val biografia: String,
    val interesReciproco: Boolean = false
)
