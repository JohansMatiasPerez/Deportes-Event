package com.example.deportesevent.model

sealed interface ResultadoPerfil {
    data class Guardado(val usuario: Usuario) : ResultadoPerfil
    data object CorreoDuplicado : ResultadoPerfil
    data object CuentaNoEncontrada : ResultadoPerfil
}
