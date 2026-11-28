package com.example.deportesevent.model

data class Usuario(
    val nombre: String,
    val correo: String,
    val ciudad: String = "",
    val deporte: String = "Running",
    val biografia: String = "",
    val id: String = ""
)
