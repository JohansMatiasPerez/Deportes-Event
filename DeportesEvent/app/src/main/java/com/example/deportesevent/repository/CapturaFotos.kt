package com.example.deportesevent.repository

interface CapturaFotos {
    suspend fun preparar(): String
    suspend fun eliminar(uri: String)
}
