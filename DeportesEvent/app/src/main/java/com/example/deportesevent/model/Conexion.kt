package com.example.deportesevent.model

enum class EstadoConexion { PENDIENTE, MATCH }

data class MensajeChat(
    val id: String,
    val texto: String,
    val esPropio: Boolean,
    val fecha: Long
)

data class Conexion(
    val id: String,
    val cuentaId: String,
    val eventoId: String,
    val eventoNombre: String,
    val participanteId: String,
    val participanteNombre: String,
    val estado: EstadoConexion,
    val mensajes: List<MensajeChat> = emptyList()
)
