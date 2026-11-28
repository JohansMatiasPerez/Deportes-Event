package com.example.deportesevent.model

data class DetalleEventoUiState(
    val id: String? = null,
    val evento: Evento? = null,
    val cargando: Boolean = false,
    val errorGeneral: String? = null
)
