package com.example.deportesevent.repository

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AlmacenSesionSeguro(contexto: Context) : AlmacenSesion {
    private val carpeta = File(contexto.applicationContext.noBackupFilesDir, "sesion")
    private val archivo = AtomicFile(File(carpeta, "token.bin"))

    @Synchronized override fun leer(): String? {
        if (!archivo.baseFile.exists() && !File(archivo.baseFile.path + ".bak").exists()) return null
        return try {
            val datos = archivo.openRead().use {
                require(it.channel.size() in 31L..65_536L)
                it.readBytes()
            }
            require(datos[0].toInt() == 1 && datos[1].toInt() == 12)
            val cifrador = Cipher.getInstance("AES/GCM/NoPadding")
            cifrador.init(Cipher.DECRYPT_MODE, clave(crear = false), GCMParameterSpec(128, datos.copyOfRange(2, 14)))
            String(cifrador.doFinal(datos.copyOfRange(14, datos.size)), Charsets.UTF_8)
                .also { require(it.isNotBlank() && it.length <= 32_768) }
        } catch (_: Exception) {
            // Un archivo corrupto o una clave perdida exigen un nuevo acceso.
            runCatching { borrar() }
            null
        }
    }

    @Synchronized override fun guardar(token: String) {
        require(token.isNotBlank() && token.length <= 32_768)
        if (!carpeta.isDirectory && !carpeta.mkdirs()) throw IOException("No se pudo preparar la sesión.")
        val cifrador = Cipher.getInstance("AES/GCM/NoPadding")
        cifrador.init(Cipher.ENCRYPT_MODE, clave(crear = true))
        val iv = cifrador.iv
        require(iv.size == 12)
        val datos = byteArrayOf(1, 12) + iv + cifrador.doFinal(token.toByteArray(Charsets.UTF_8))
        val salida = archivo.startWrite()
        try {
            salida.write(datos)
            archivo.finishWrite(salida)
        } catch (error: Exception) {
            archivo.failWrite(salida)
            throw error
        }
    }

    @Synchronized override fun borrar() {
        archivo.delete()
        if (listOf("", ".bak", ".new").any { File(archivo.baseFile.path + it).exists() }) {
            throw IOException("No se pudo eliminar la sesión guardada.")
        }
    }

    private fun clave(crear: Boolean): SecretKey {
        val llavero = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (llavero.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        check(crear) { "La clave de sesión no está disponible." }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build())
            generateKey()
        }
    }

    private companion object { const val ALIAS = "deportes_event.sesion.v1" }
}
