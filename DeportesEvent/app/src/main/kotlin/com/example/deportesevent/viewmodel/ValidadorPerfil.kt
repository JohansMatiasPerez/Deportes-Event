package com.example.deportesevent.viewmodel

import com.example.deportesevent.model.Deportes
import com.example.deportesevent.model.PerfilErrores
import com.example.deportesevent.model.PerfilUiState

object ValidadorPerfil {
    fun validar(formulario: PerfilUiState): PerfilErrores = PerfilErrores(
        nombre = ValidadorCuenta.validarNombre(formulario.nombre),
        correo = ValidadorCuenta.validarCorreo(formulario.correo),
        ciudad = when {
            formulario.ciudad.isBlank() -> "Ingresa tu ciudad."
            formulario.ciudad.trim().length !in 2..80 -> "Usa una ciudad de entre 2 y 80 caracteres."
            else -> null
        },
        deporte = if (formulario.deporte !in Deportes.opciones) "Selecciona un deporte de la lista." else null,
        biografia = if (formulario.biografia.length > 120) "La biografía admite hasta 120 caracteres." else null
    )
}
