package com.example.deportesevent.repository

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.example.deportesevent.model.LugarEncontrado
import com.example.deportesevent.model.UbicacionEvento
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class BuscadorLugares(contexto: Context) {
    private val contextoAplicacion = contexto.applicationContext

    suspend fun buscar(consulta: String): List<LugarEncontrado> {
        if (!Geocoder.isPresent()) throw IOException("Búsqueda no disponible")
        val geocoder = Geocoder(contextoAplicacion)
        val direcciones = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuacion ->
                geocoder.getFromLocationName(consulta, 5, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        if (continuacion.isActive) continuacion.resume(addresses)
                    }

                    override fun onError(errorMessage: String?) {
                        if (continuacion.isActive) continuacion.resumeWithException(IOException("Búsqueda no disponible"))
                    }
                })
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(consulta, 5).orEmpty()
            }
        }
        return direcciones.mapNotNull { direccion ->
            val nombre = direccion.getAddressLine(0)?.trim().orEmpty()
            if (!direccion.hasLatitude() || !direccion.hasLongitude() || nombre.isBlank()) null
            else LugarEncontrado(nombre.take(120), UbicacionEvento(direccion.latitude, direccion.longitude))
        }.distinctBy { Triple(it.nombre, it.ubicacion.latitud, it.ubicacion.longitud) }
    }
}
