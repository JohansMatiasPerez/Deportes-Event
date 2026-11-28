package com.example.deportesevent.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deportesevent.model.RegistroErrores
import com.example.deportesevent.model.RegistroUiState
import com.example.deportesevent.repository.Autenticacion
import com.example.deportesevent.repository.ErrorAutenticacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegistroViewModel(
    private val repositorio: Autenticacion
) : ViewModel() {
    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    fun actualizarNombre(nombre: String) {
        if (_estado.value.guardando) return
        _estado.update {
            it.copy(nombre = nombre, errores = it.errores.copy(nombre = null), errorGeneral = null)
        }
    }

    fun actualizarCorreo(correo: String) {
        if (_estado.value.guardando) return
        _estado.update {
            it.copy(correo = correo, errores = it.errores.copy(correo = null), errorGeneral = null)
        }
    }

    fun actualizarContrasena(contrasena: String) {
        if (_estado.value.guardando) return
        _estado.update {
            it.copy(
                contrasena = contrasena,
                errores = it.errores.copy(contrasena = null, confirmacion = null),
                errorGeneral = null
            )
        }
    }

    fun actualizarConfirmacion(confirmacion: String) {
        if (_estado.value.guardando) return
        _estado.update {
            it.copy(
                confirmacion = confirmacion,
                errores = it.errores.copy(confirmacion = null),
                errorGeneral = null
            )
        }
    }

    fun validarFormulario(): Boolean {
        val formulario = _estado.value
        val errores = RegistroErrores(
            nombre = ValidadorCuenta.validarNombre(formulario.nombre),
            correo = ValidadorCuenta.validarCorreo(formulario.correo),
            contrasena = ValidadorCuenta.validarContrasena(formulario.contrasena),
            confirmacion = ValidadorCuenta.validarConfirmacion(
                formulario.contrasena,
                formulario.confirmacion
            )
        )
        _estado.update { it.copy(errores = errores, errorGeneral = null) }
        return errores == RegistroErrores()
    }

    fun registrar() {
        if (_estado.value.guardando || _estado.value.completado) return
        if (!validarFormulario()) return
        val formulario = _estado.value
        _estado.update { it.copy(guardando = true) }

        viewModelScope.launch {
            try {
                val creada = repositorio.registrar(
                    formulario.nombre,
                    formulario.correo,
                    formulario.contrasena
                )
                if (creada) {
                    _estado.value = RegistroUiState(
                        correo = formulario.correo.trim(),
                        completado = true
                    )
                } else {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            errores = it.errores.copy(correo = "Este correo ya tiene una cuenta.")
                        )
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: ErrorAutenticacion) {
                _estado.update { it.copy(guardando = false, errorGeneral = error.mensaje) }
            } catch (_: Exception) {
                _estado.update {
                    it.copy(
                        guardando = false,
                        errorGeneral = "No se pudo crear la cuenta. Inténtalo nuevamente."
                    )
                }
            }
        }
    }

    fun limpiar() {
        if (!_estado.value.guardando) _estado.value = RegistroUiState()
    }
}
