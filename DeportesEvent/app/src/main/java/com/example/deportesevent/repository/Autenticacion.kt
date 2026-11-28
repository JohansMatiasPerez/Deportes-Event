package com.example.deportesevent.repository

import com.example.deportesevent.model.Usuario

interface Autenticacion {
    suspend fun restaurarSesion(): Usuario? = null
    suspend fun registrar(nombre: String, correo: String, contrasena: String): Boolean
    suspend fun autenticar(correo: String, contrasena: String): Usuario?
    fun cerrarSesion() {}
}

class ErrorAutenticacion(val mensaje: String) : Exception(mensaje)
