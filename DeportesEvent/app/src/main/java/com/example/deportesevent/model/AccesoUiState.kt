package com.example.deportesevent.model

data class AccesoUiState(
    val correo: String = "",
    val contrasena: String = "",
    val errores: AccesoErrores = AccesoErrores(),
    val comprobando: Boolean = false,
    val errorGeneral: String? = null,
    val usuario: Usuario? = null,
    val recuperandoSesion: Boolean = false,
    val errorRecuperacion: String? = null
)
