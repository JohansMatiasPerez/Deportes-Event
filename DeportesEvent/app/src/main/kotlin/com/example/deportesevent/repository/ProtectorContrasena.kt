package com.example.deportesevent.repository

import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal data class ContrasenaProtegida(
    val hash: ByteArray,
    val sal: ByteArray,
    val iteraciones: Int,
    val algoritmo: String
)

internal object ProtectorContrasena {
    fun proteger(
        contrasena: String,
        algoritmo: String = algoritmoDisponible()
    ): ContrasenaProtegida {
        val iteraciones = when (algoritmo) {
            "PBKDF2WithHmacSHA256" -> 600_000
            "PBKDF2WithHmacSHA1" -> 1_400_000
            else -> error("Algoritmo de contraseña no compatible")
        }
        val sal = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return ContrasenaProtegida(
            hash = derivar(contrasena, sal, iteraciones, algoritmo),
            sal = sal,
            iteraciones = iteraciones,
            algoritmo = algoritmo
        )
    }

    fun coincide(contrasena: String, protegida: ContrasenaProtegida): Boolean {
        val hash = derivar(contrasena, protegida.sal, protegida.iteraciones, protegida.algoritmo)
        return MessageDigest.isEqual(hash, protegida.hash)
    }

    private fun algoritmoDisponible(): String {
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            "PBKDF2WithHmacSHA256"
        } catch (_: NoSuchAlgorithmException) {
            // Android 24 y 25 no garantizan el proveedor PBKDF2 con HMAC-SHA256.
            "PBKDF2WithHmacSHA1"
        }
    }

    private fun derivar(
        contrasena: String,
        sal: ByteArray,
        iteraciones: Int,
        algoritmo: String
    ): ByteArray {
        val caracteres = contrasena.toCharArray()
        val especificacion = PBEKeySpec(caracteres, sal, iteraciones, 256)
        return try {
            SecretKeyFactory.getInstance(algoritmo).generateSecret(especificacion).encoded
        } finally {
            especificacion.clearPassword()
            caracteres.fill('\u0000')
        }
    }
}
