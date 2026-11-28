package com.example.deportesevent.model

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object FechaHoraEvento {
    private val zonaUtc = TimeZone.getTimeZone("UTC")

    // El selector representa días a medianoche UTC; el horario usa la zona del dispositivo.
    fun fechaDesdeSelector(milisegundos: Long): String =
        formato("dd/MM/yyyy", zonaUtc).format(Date(milisegundos))

    fun fechaParaSelector(fecha: String): Long? {
        if (!fecha.matches(Regex("[0-9]{2}/[0-9]{2}/[0-9]{4}"))) return null
        return leer(fecha, "dd/MM/yyyy", zonaUtc)
    }

    fun hoy(ahora: Long): String = formato("dd/MM/yyyy", TimeZone.getDefault()).format(Date(ahora))

    fun horaValida(hora: String): Boolean = hora.matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]"))

    fun hora(horas: Int, minutos: Int): String = String.format(Locale.ROOT, "%02d:%02d", horas, minutos)

    fun instante(fecha: String, hora: String): Long? {
        if (fechaParaSelector(fecha) == null || !horaValida(hora)) return null
        return leer("$fecha $hora", "dd/MM/yyyy HH:mm", TimeZone.getDefault())
    }

    private fun leer(texto: String, patron: String, zona: TimeZone): Long? {
        val posicion = ParsePosition(0)
        val resultado = formato(patron, zona).parse(texto, posicion)
        return resultado?.time?.takeIf { posicion.index == texto.length }
    }

    private fun formato(patron: String, zona: TimeZone) =
        SimpleDateFormat(patron, Locale.ROOT).apply {
            isLenient = false
            timeZone = zona
        }
}
