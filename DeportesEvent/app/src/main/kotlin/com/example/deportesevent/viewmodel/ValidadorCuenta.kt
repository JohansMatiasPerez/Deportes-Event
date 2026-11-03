package com.example.deportesevent.viewmodel

import androidx.core.util.PatternsCompat

object ValidadorCuenta {
    fun validarNombre(nombre: String): String? {
        return when {
            nombre.isBlank() -> "Ingresa tu nombre."
            nombre.trim().length !in 2..60 -> "Usa un nombre de entre 2 y 60 caracteres."
            else -> null
        }
    }

    fun validarCorreo(correo: String): String? {
        val correoLimpio = correo.trim()

        return when {
            correoLimpio.isEmpty() -> "Ingresa tu correo electrónico."
            !PatternsCompat.EMAIL_ADDRESS.matcher(correoLimpio).matches() ->
                "Ingresa un correo válido, como nombre@ejemplo.com."
            else -> null
        }
    }

    fun validarContrasena(contrasena: String): String? {
        return when {
            contrasena.isBlank() -> "Ingresa tu contraseña."
            contrasena.length !in 8..64 ->
                "La contraseña debe tener entre 8 y 64 caracteres."
            else -> null
        }
    }

    fun validarConfirmacion(contrasena: String, confirmacion: String): String? {
        return when {
            confirmacion.isEmpty() -> "Repite tu contraseña."
            confirmacion != contrasena -> "Las contraseñas no coinciden."
            else -> null
        }
    }
}
