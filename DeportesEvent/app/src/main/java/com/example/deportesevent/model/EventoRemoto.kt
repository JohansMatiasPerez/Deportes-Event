package com.example.deportesevent.model

data class EventoRemoto(
    val id: Long?,
    val nombre: String?,
    val deporte: String?,
    val fecha: String?,
    val hora: String?,
    val lugar: String?,
    val descripcion: String?,
    val portada: String?,
    val organizador: String?,
    val organizadorId: Long?,
    val ubicacion: UbicacionRemota? = null,
    val participantes: List<ParticipanteRemoto>? = null
) {
    fun aEvento(): Evento {
        require(id != null && id > 0 && !nombre.isNullOrBlank() && !deporte.isNullOrBlank())
        require(!fecha.isNullOrBlank() && !hora.isNullOrBlank() && !lugar.isNullOrBlank() && !descripcion.isNullOrBlank())
        require(organizadorId != null && organizadorId > 0 && !organizador.isNullOrBlank())
        val imagen = portada?.takeIf { it.isNotBlank() } ?: deporte
        require(imagen in Deportes.opciones || imagen.startsWith("https://"))
        return Evento(
            id = "xano:$id", nombre = nombre, deporte = deporte, fecha = fecha, hora = hora,
            lugar = lugar, descripcion = descripcion, portada = imagen,
            organizador = organizador, organizadorId = "xano:$organizadorId", ubicacion = ubicacion?.aUbicacion(),
            participantes = participantes.orEmpty().map { it.aParticipante() }
        )
    }
}

data class UbicacionRemota(val latitud: Double?, val longitud: Double?) {
    fun aUbicacion(): UbicacionEvento {
        require(latitud != null && longitud != null && latitud in -90.0..90.0 && longitud in -180.0..180.0)
        return UbicacionEvento(latitud, longitud)
    }
}

data class ParticipanteRemoto(val id: Long?, val nombre: String?, val biografia: String?) {
    fun aParticipante(): ParticipanteEvento {
        require(id != null && id > 0 && !nombre.isNullOrBlank())
        return ParticipanteEvento("xano:$id", nombre, biografia.orEmpty())
    }
}
