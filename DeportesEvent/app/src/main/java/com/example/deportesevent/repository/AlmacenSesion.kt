package com.example.deportesevent.repository

/** Guarda solo el token; nunca recibe ni conserva la contraseña. */
interface AlmacenSesion {
    fun leer(): String?
    fun guardar(token: String)
    fun borrar()
}

object SesionSoloEnMemoria : AlmacenSesion {
    override fun leer(): String? = null
    override fun guardar(token: String) {}
    override fun borrar() {}
}
