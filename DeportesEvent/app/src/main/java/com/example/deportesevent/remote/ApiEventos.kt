package com.example.deportesevent.remote

import com.example.deportesevent.model.EventoRemoto
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path

interface ApiEventos {
    @GET("eventos")
    suspend fun listar(@Header("Authorization") autorizacion: String): List<EventoRemoto>

    @GET("eventos/{evento_id}")
    suspend fun detalle(@Header("Authorization") autorizacion: String, @Path("evento_id") id: Long): EventoRemoto
}
