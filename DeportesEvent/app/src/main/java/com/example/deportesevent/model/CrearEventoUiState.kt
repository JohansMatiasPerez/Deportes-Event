package com.example.deportesevent.model

data class CrearEventoErrores(
    val portada: String? = null,
    val nombre: String? = null,
    val deporte: String? = null,
    val fecha: String? = null,
    val hora: String? = null,
    val lugar: String? = null,
    val descripcion: String? = null
)

data class LugarEncontrado(val nombre: String, val ubicacion: UbicacionEvento)

data class CrearEventoUiState(
    val portada: String = "",
    val nombre: String = "",
    val deporte: String = "",
    val fecha: String = "",
    val hora: String = "",
    val lugar: String = "",
    val ubicacion: UbicacionEvento? = null,
    val resultadosLugar: List<LugarEncontrado> = emptyList(),
    val buscandoLugar: Boolean = false,
    val mensajeLugar: String? = null,
    val revisionMapa: Int = 0,
    val descripcion: String = "",
    val errores: CrearEventoErrores = CrearEventoErrores(),
    val cargandoImagen: Boolean = false,
    val capturandoFoto: Boolean = false,
    val fotoPendiente: String? = null,
    val camaraLanzada: Boolean = false,
    val publicando: Boolean = false,
    val publicado: Evento? = null,
    val errorGeneral: String? = null
)
