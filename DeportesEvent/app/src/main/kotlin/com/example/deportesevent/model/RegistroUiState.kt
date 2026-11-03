package com.example.deportesevent.model

data class RegistroErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val contrasena: String? = null,
    val confirmacion: String? = null
)

data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val errores: RegistroErrores = RegistroErrores(),
    val guardando: Boolean = false,
    val completado: Boolean = false,
    val errorGeneral: String? = null
)
