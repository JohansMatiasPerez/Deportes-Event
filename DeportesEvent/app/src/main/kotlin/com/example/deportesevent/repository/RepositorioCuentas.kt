package com.example.deportesevent.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.deportesevent.model.ResultadoPerfil
import com.example.deportesevent.model.Usuario
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class RepositorioCuentas(
    private val preferencias: DataStore<Preferences>,
    private val despachador: CoroutineDispatcher = Dispatchers.Default
) {
    suspend fun registrar(nombre: String, correo: String, contrasena: String): Boolean =
        withContext(despachador) {
            val correoNormalizado = normalizarCorreo(correo)
            if (preferencias.data.first()[claveCorreo(correoNormalizado)] != null) return@withContext false
            val protegida = ProtectorContrasena.proteger(contrasena)
            var registrada = false
            preferencias.edit { datos ->
                if (datos[claveCorreo(correoNormalizado)] == null) {
                    val id = UUID.randomUUID().toString()
                    datos[claveCorreo(correoNormalizado)] = id
                    guardarPerfil(datos, Usuario(nombre.trim(), correoNormalizado, id = id))
                    datos[byteArrayPreferencesKey("$id.hash")] = protegida.hash
                    datos[byteArrayPreferencesKey("$id.sal")] = protegida.sal
                    datos[intPreferencesKey("$id.iteraciones")] = protegida.iteraciones
                    datos[claveTexto(id, "algoritmo")] = protegida.algoritmo
                    registrada = true
                }
            }
            registrada
        }

    suspend fun autenticar(correo: String, contrasena: String): Usuario? = withContext(despachador) {
        val datos = preferencias.data.first()
        val correoNormalizado = normalizarCorreo(correo)
        val id = datos[claveCorreo(correoNormalizado)] ?: return@withContext null
        val protegida = ContrasenaProtegida(
            hash = requireNotNull(datos[byteArrayPreferencesKey("$id.hash")]),
            sal = requireNotNull(datos[byteArrayPreferencesKey("$id.sal")]),
            iteraciones = requireNotNull(datos[intPreferencesKey("$id.iteraciones")]),
            algoritmo = requireNotNull(datos[claveTexto(id, "algoritmo")])
        )
        if (ProtectorContrasena.coincide(contrasena, protegida)) {
            leerPerfil(datos, id, correoNormalizado)
        } else {
            null
        }
    }

    suspend fun actualizarPerfil(correoActual: String, usuario: Usuario): ResultadoPerfil {
        val anterior = normalizarCorreo(correoActual)
        val actualizado = usuario.copy(
            nombre = usuario.nombre.trim(), correo = normalizarCorreo(usuario.correo),
            ciudad = usuario.ciudad.trim(), biografia = usuario.biografia.trim()
        )
        var resultado: ResultadoPerfil = ResultadoPerfil.CuentaNoEncontrada
        // La comprobación y el guardado se realizan juntos para evitar correos duplicados.
        preferencias.edit { datos ->
            val id = datos[claveCorreo(anterior)] ?: return@edit
            val otraCuenta = datos[claveCorreo(actualizado.correo)]
            if (otraCuenta != null && otraCuenta != id) {
                resultado = ResultadoPerfil.CorreoDuplicado
            } else {
                datos.remove(claveCorreo(anterior))
                datos[claveCorreo(actualizado.correo)] = id
                val guardado = actualizado.copy(id = id)
                guardarPerfil(datos, guardado)
                resultado = ResultadoPerfil.Guardado(guardado)
            }
        }
        return resultado
    }

    private fun guardarPerfil(datos: MutablePreferences, usuario: Usuario) {
        datos[claveTexto(usuario.id, "nombre")] = usuario.nombre
        datos[claveTexto(usuario.id, "ciudad")] = usuario.ciudad
        datos[claveTexto(usuario.id, "deporte")] = usuario.deporte
        datos[claveTexto(usuario.id, "biografia")] = usuario.biografia
    }

    private fun leerPerfil(datos: Preferences, id: String, correo: String) = Usuario(
        nombre = requireNotNull(datos[claveTexto(id, "nombre")]), correo = correo,
        ciudad = datos[claveTexto(id, "ciudad")].orEmpty(),
        deporte = datos[claveTexto(id, "deporte")] ?: "Running",
        biografia = datos[claveTexto(id, "biografia")].orEmpty(), id = id
    )

    private fun claveCorreo(correo: String) = stringPreferencesKey("cuenta:$correo")
    private fun claveTexto(id: String, campo: String) = stringPreferencesKey("$id.$campo")
    private fun normalizarCorreo(correo: String) = correo.trim().lowercase(Locale.ROOT)
}
