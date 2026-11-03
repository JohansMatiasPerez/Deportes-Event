package com.example.deportesevent.model

data class EventosUiState(
    val busqueda: String = "",
    val deporte: String? = null,
    val eventos: List<Evento> = emptyList(),
    val cargando: Boolean = false,
    val errorGeneral: String? = null
)
