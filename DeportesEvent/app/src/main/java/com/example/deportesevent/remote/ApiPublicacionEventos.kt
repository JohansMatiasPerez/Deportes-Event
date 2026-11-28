package com.example.deportesevent.remote

import com.example.deportesevent.model.EventoRemoto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.*

interface ApiPublicacionEventos {
    @Multipart
    @POST("eventos")
    suspend fun publicar(
        @Header("Authorization") autorizacion: String,
        @PartMap campos: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part imagen: MultipartBody.Part?
    ): EventoRemoto
}
