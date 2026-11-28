package com.example.deportesevent.model

import com.google.gson.annotations.SerializedName

data class SolicitudRegistro(
    @SerializedName("name") val nombre: String,
    @SerializedName("email") val correo: String,
    @SerializedName("password") val contrasena: String
)

data class SolicitudAcceso(
    @SerializedName("email") val correo: String,
    @SerializedName("password") val contrasena: String
)

data class SolicitudPerfil(
    @SerializedName("name") val nombre: String,
    @SerializedName("email") val correo: String,
    @SerializedName("ciudad") val ciudad: String,
    @SerializedName("deporte") val deporte: String,
    @SerializedName("biografia") val biografia: String
)

data class RespuestaAcceso(@SerializedName("authToken") val token: String?)

data class CuentaRemota(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val nombre: String?,
    @SerializedName("email") val correo: String?,
    @SerializedName("ciudad") val ciudad: String? = null,
    @SerializedName("deporte") val deporte: String? = null,
    @SerializedName("biografia") val biografia: String? = null
) {
    fun aUsuario(): Usuario {
        require(id != null && id > 0 && !nombre.isNullOrBlank() && !correo.isNullOrBlank())
        return Usuario(nombre, correo, ciudad.orEmpty(), deporte.orEmpty(), biografia.orEmpty(), "xano:$id")
    }
}
