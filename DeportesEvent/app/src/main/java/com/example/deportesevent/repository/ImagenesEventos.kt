package com.example.deportesevent.repository

interface ImagenesEventos {
    suspend fun importar(uri: String): String
    suspend fun eliminarBorrador(portada: String)
}
