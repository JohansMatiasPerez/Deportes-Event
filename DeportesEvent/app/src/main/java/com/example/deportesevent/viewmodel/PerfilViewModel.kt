package com.example.deportesevent.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deportesevent.model.PerfilErrores
import com.example.deportesevent.model.PerfilUiState
import com.example.deportesevent.model.ResultadoPerfil
import com.example.deportesevent.model.Usuario
import com.example.deportesevent.repository.EdicionPerfil
import com.example.deportesevent.repository.ErrorAutenticacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PerfilViewModel(
    private val repositorio: EdicionPerfil
) : ViewModel() {
    private val _estado = MutableStateFlow(PerfilUiState())
    val estado = _estado.asStateFlow()
    private var correoOriginal: String? = null

    fun prepararEdicion(usuario: Usuario) {
        if (_estado.value.guardando) return
        correoOriginal = usuario.correo
        _estado.value = PerfilUiState(
            nombre = usuario.nombre, correo = usuario.correo,
            ciudad = usuario.ciudad, deporte = usuario.deporte, biografia = usuario.biografia
        )
    }

    fun actualizarNombre(valor: String) {
        if (!_estado.value.guardando) _estado.update {
            it.copy(nombre = valor, errores = it.errores.copy(nombre = null), errorGeneral = null)
        }
    }

    fun actualizarCorreo(valor: String) {
        if (!_estado.value.guardando) _estado.update {
            it.copy(correo = valor, errores = it.errores.copy(correo = null), errorGeneral = null)
        }
    }

    fun actualizarCiudad(valor: String) {
        if (!_estado.value.guardando) _estado.update {
            it.copy(ciudad = valor, errores = it.errores.copy(ciudad = null), errorGeneral = null)
        }
    }

    fun actualizarDeporte(valor: String) {
        if (!_estado.value.guardando) _estado.update {
            it.copy(deporte = valor, errores = it.errores.copy(deporte = null), errorGeneral = null)
        }
    }

    fun actualizarBiografia(valor: String) {
        if (!_estado.value.guardando) _estado.update {
            it.copy(biografia = valor, errores = it.errores.copy(biografia = null), errorGeneral = null)
        }
    }

    fun guardar() {
        val correoAnterior = correoOriginal ?: return
        val formulario = _estado.value
        if (formulario.guardando || formulario.guardado != null) return
        val errores = ValidadorPerfil.validar(formulario)
        _estado.update { it.copy(errores = errores, errorGeneral = null) }
        if (errores != PerfilErrores()) return
        _estado.update { it.copy(guardando = true) }
        viewModelScope.launch {
            try {
                val usuario = Usuario(
                    nombre = formulario.nombre, correo = formulario.correo,
                    ciudad = formulario.ciudad, deporte = formulario.deporte,
                    biografia = formulario.biografia
                )
                when (val resultado = repositorio.actualizarPerfil(correoAnterior, usuario)) {
                    is ResultadoPerfil.Guardado -> _estado.update {
                        it.copy(guardando = false, guardado = resultado.usuario)
                    }
                    ResultadoPerfil.CorreoDuplicado -> _estado.update {
                        it.copy(guardando = false, errores = it.errores.copy(correo = "Este correo ya tiene una cuenta."))
                    }
                    ResultadoPerfil.CuentaNoEncontrada -> _estado.update {
                        it.copy(guardando = false, errorGeneral = "No se encontró la cuenta. Vuelve a iniciar sesión.")
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: ErrorAutenticacion) {
                _estado.update { it.copy(guardando = false, errorGeneral = error.mensaje) }
            } catch (_: Exception) {
                _estado.update {
                    it.copy(guardando = false, errorGeneral = "No se pudieron guardar los cambios. Inténtalo nuevamente.")
                }
            } finally {
                _estado.update { it.copy(guardando = false) }
            }
        }
    }

    fun limpiar() {
        if (_estado.value.guardando) return
        correoOriginal = null
        _estado.value = PerfilUiState()
    }
}
