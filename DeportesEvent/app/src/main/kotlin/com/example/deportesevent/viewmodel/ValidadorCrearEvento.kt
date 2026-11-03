package com.example.deportesevent.viewmodel

import com.example.deportesevent.model.CrearEventoErrores
import com.example.deportesevent.model.CrearEventoUiState
import com.example.deportesevent.model.Deportes
import com.example.deportesevent.model.FechaHoraEvento

object ValidadorCrearEvento {
    fun validar(formulario: CrearEventoUiState, ahora: Long): CrearEventoErrores {
        val fecha = FechaHoraEvento.fechaParaSelector(formulario.fecha)
        val hoy = FechaHoraEvento.fechaParaSelector(FechaHoraEvento.hoy(ahora))!!
        val horaValida = FechaHoraEvento.horaValida(formulario.hora)
        val instante = FechaHoraEvento.instante(formulario.fecha, formulario.hora)
        return CrearEventoErrores(
            portada = if (formulario.portada !in Deportes.opciones && !formulario.portada.startsWith("file:///"))
                "Elige una portada para el evento." else null,
            nombre = validarTexto(formulario.nombre, "el nombre del evento", 3, 80),
            deporte = if (formulario.deporte !in Deportes.opciones) "Selecciona un deporte de la lista." else null,
            fecha = when {
                formulario.fecha.isBlank() -> "Selecciona la fecha del evento."
                fecha == null -> "Selecciona una fecha válida."
                fecha < hoy -> "La fecha no puede ser anterior a hoy."
                else -> null
            },
            hora = when {
                formulario.hora.isBlank() -> "Selecciona la hora del evento."
                !horaValida -> "Selecciona una hora válida entre 00:00 y 23:59."
                fecha != null && instante == null -> "Esa hora no existe en la zona del dispositivo por el cambio de horario."
                fecha != null && fecha >= hoy && instante != null && instante <= ahora ->
                    "Selecciona una hora futura para el evento."
                else -> null
            },
            lugar = validarTexto(formulario.lugar, "el lugar del encuentro", 3, 120),
            descripcion = validarTexto(formulario.descripcion, "la descripción", 10, 180)
        )
    }

    private fun validarTexto(valor: String, campo: String, minimo: Int, maximo: Int): String? = when {
        valor.isBlank() -> "Ingresa $campo."
        valor.trim().length !in minimo..maximo -> "Usa entre $minimo y $maximo caracteres."
        else -> null
    }
}
