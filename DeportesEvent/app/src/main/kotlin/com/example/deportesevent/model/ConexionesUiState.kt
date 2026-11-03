package com.example.deportesevent.model

data class ConexionesUiState(
    val conexiones: List<Conexion> = emptyList(),
    val cargando: Boolean = false,
    val ocupado: Boolean = false,
    val errorGeneral: String? = null,
    val match: Conexion? = null,
    val chatId: String? = null,
    val texto: String = "",
    val errorMensaje: String? = null
) {
    val chats: List<Conexion> get() = conexiones.filter { it.estado == EstadoConexion.MATCH }
    val chat: Conexion? get() = chats.find { it.id == chatId }
}
