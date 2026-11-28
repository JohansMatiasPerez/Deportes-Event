package com.example.deportesevent.navigation

import android.net.Uri

sealed class Ruta(val nombre: String) {
    data object Acceso : Ruta("acceso")
    data object Registro : Ruta("registro")
    data object Eventos : Ruta("eventos")
    data object CrearEvento : Ruta("crear_evento")
    data object Perfil : Ruta("perfil")
    data object EditarPerfil : Ruta("editar_perfil")
    data object Chat : Ruta("chat/{conexionId}") {
        const val ARGUMENTO_ID = "conexionId"
        fun paraConexion(id: String): String = "chat/${Uri.encode(id)}"
    }
    data object DetalleEvento : Ruta("detalle_evento/{eventoId}") {
        const val ARGUMENTO_ID = "eventoId"

        fun paraEvento(id: String): String = "detalle_evento/${Uri.encode(id)}"
    }
}
