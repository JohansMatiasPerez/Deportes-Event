package com.example.deportesevent.repository

import com.example.deportesevent.model.Evento

interface PublicacionEventos {
    suspend fun publicar(evento: Evento): Evento
}
