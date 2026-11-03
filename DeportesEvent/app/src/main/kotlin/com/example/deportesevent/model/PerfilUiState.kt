package com.example.deportesevent.model

data class PerfilErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val ciudad: String? = null,
    val deporte: String? = null,
    val biografia: String? = null
)

data class PerfilUiState(
    val nombre: String = "",
    val correo: String = "",
    val ciudad: String = "",
    val deporte: String = "",
    val biografia: String = "",
    val errores: PerfilErrores = PerfilErrores(),
    val guardando: Boolean = false,
    val guardado: Usuario? = null,
    val errorGeneral: String? = null
)
