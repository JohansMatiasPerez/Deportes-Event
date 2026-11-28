package com.example.deportesevent.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {
    private const val URL_BASE = "https://x8ki-letl-twmt.n7.xano.io/api:IUshkr3Y/"

    private val retrofit: Retrofit by lazy {
        val cliente = OkHttpClient.Builder()
            .retryOnConnectionFailure(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val api: ApiAutenticacion by lazy { retrofit.create(ApiAutenticacion::class.java) }
    val publicacion: ApiPublicacionEventos by lazy { retrofit.create(ApiPublicacionEventos::class.java) }

    val eventos: ApiEventos by lazy { retrofit.create(ApiEventos::class.java) }
}
