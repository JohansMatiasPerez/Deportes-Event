package com.example.deportesevent.remote

import com.example.deportesevent.model.CuentaRemota
import com.example.deportesevent.model.RespuestaAcceso
import com.example.deportesevent.model.SolicitudAcceso
import com.example.deportesevent.model.SolicitudRegistro
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PATCH
import com.example.deportesevent.model.SolicitudPerfil

interface ApiAutenticacion {
    @POST("auth/signup")
    suspend fun registrar(@Body solicitud: SolicitudRegistro): CuentaRemota

    @POST("auth/login")
    suspend fun acceder(@Body solicitud: SolicitudAcceso): RespuestaAcceso

    @PATCH("perfil")
    suspend fun actualizarPerfil(
        @Header("Authorization") autorizacion: String,
        @Body solicitud: SolicitudPerfil
    ): CuentaRemota

    @GET("auth/me")
    suspend fun cuentaActual(@Header("Authorization") autorizacion: String): CuentaRemota
}
