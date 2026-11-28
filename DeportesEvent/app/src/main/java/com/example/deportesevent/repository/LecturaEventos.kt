package com.example.deportesevent.repository

import com.example.deportesevent.model.Evento

interface LecturaEventos {
    suspend fun listar(): List<Evento>
    suspend fun detalle(id: String): Evento
}

class ErrorEventos(val mensaje: String) : Exception(mensaje)
