package com.example.deportesevent.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deportesevent.model.ConexionesUiState
import com.example.deportesevent.model.EstadoConexion
import com.example.deportesevent.model.Evento
import com.example.deportesevent.repository.RepositorioConexiones
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ConexionesViewModel(private val repositorio: RepositorioConexiones) : ViewModel() {
    private val _estado = MutableStateFlow(ConexionesUiState())
    val estado = _estado.asStateFlow()
    private var cuentaId: String? = null
    private var lectura: Job? = null
    private var operacion: Job? = null

    fun cambiarCuenta(id: String?) {
        if (cuentaId == id) return
        lectura?.cancel()
        operacion?.cancel()
        cuentaId = id
        _estado.value = ConexionesUiState(cargando = id != null)
        if (id != null) cargar()
    }

    fun cargar() {
        val cuenta = cuentaId ?: return
        lectura?.cancel()
        _estado.update { it.copy(cargando = true, errorGeneral = null) }
        lectura = viewModelScope.launch {
            try {
                repositorio.conexiones(cuenta).collect { conexiones ->
                    _estado.update { it.copy(conexiones = conexiones, cargando = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _estado.update { it.copy(cargando = false, errorGeneral = "No se pudieron cargar las conexiones. Intenta nuevamente.") }
            }
        }
    }

    fun conectar(evento: Evento, participanteId: String) {
        val cuenta = cuentaId ?: return
        if (_estado.value.ocupado || _estado.value.cargando || _estado.value.errorGeneral != null) return
        _estado.update { it.copy(ocupado = true, errorGeneral = null) }
        operacion = viewModelScope.launch {
            try {
                val conexion = repositorio.conectar(cuenta, evento, participanteId)
                if (cuentaId == cuenta) {
                    _estado.update { estado ->
                        estado.copy(
                            ocupado = false,
                            conexiones = estado.conexiones.filterNot { it.id == conexion.id } + conexion,
                            match = conexion.takeIf { it.estado == EstadoConexion.MATCH }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (cuentaId == cuenta) _estado.update {
                    it.copy(ocupado = false, errorGeneral = "No se pudo guardar el interés. Intenta nuevamente.")
                }
            }
        }
    }

    fun cerrarMatch() { _estado.update { it.copy(match = null) } }

    fun abrirChat(id: String) {
        if (_estado.value.chatId == id) return
        _estado.update { it.copy(chatId = id, texto = "", errorMensaje = null, match = null) }
    }

    fun cerrarChat() {
        _estado.update { it.copy(chatId = null, texto = "", errorMensaje = null) }
    }

    fun actualizarTexto(texto: String) {
        if (!_estado.value.ocupado) _estado.update { it.copy(texto = texto, errorMensaje = null) }
    }

    fun enviar() {
        val cuenta = cuentaId ?: return
        val actual = _estado.value
        if (actual.ocupado || actual.cargando) return
        val chat = actual.chat ?: return
        val texto = actual.texto.trim()
        val error = when {
            texto.isBlank() -> "Escribe un mensaje."
            texto.length > RepositorioConexiones.MAXIMO_MENSAJE -> "Usa hasta 500 caracteres."
            else -> null
        }
        if (error != null) {
            _estado.update { it.copy(errorMensaje = error) }
            return
        }
        _estado.update { it.copy(ocupado = true, errorMensaje = null) }
        operacion = viewModelScope.launch {
            try {
                repositorio.enviar(cuenta, chat.id, texto)
                if (cuentaId == cuenta) _estado.update {
                    it.copy(ocupado = false, texto = if (it.chatId == chat.id) "" else it.texto)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (cuentaId == cuenta) _estado.update {
                    it.copy(ocupado = false, errorMensaje = "No se pudo enviar. Tu mensaje se conserva; intenta nuevamente.")
                }
            }
        }
    }
}
