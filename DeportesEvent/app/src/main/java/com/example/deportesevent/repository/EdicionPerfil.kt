package com.example.deportesevent.repository

import com.example.deportesevent.model.ResultadoPerfil
import com.example.deportesevent.model.Usuario

interface EdicionPerfil {
    suspend fun actualizarPerfil(correoActual: String, usuario: Usuario): ResultadoPerfil
}
