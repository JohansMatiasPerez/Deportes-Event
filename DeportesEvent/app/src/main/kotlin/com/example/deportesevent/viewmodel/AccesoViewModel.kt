package com.example.deportesevent.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deportesevent.model.AccesoErrores
import com.example.deportesevent.model.AccesoUiState
import com.example.deportesevent.model.Usuario
import com.example.deportesevent.repository.RepositorioCuentas
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AccesoViewModel(
    private val repositorio: RepositorioCuentas
) : ViewModel() {
    private val _estado = MutableStateFlow(AccesoUiState())
    val estado: StateFlow<AccesoUiState> = _estado.asStateFlow()

    fun cerrarSesion() {
        if (_estado.value.comprobando) return
        _estado.value = AccesoUiState(correo = _estado.value.correo)
    }

    fun actualizarUsuario(usuario: Usuario) {
        if (_estado.value.usuario == null) return
        _estado.update { it.copy(correo = usuario.correo, usuario = usuario) }
    }

    fun prepararAcceso(correo: String) {
        if (_estado.value.comprobando) return
        _estado.value = AccesoUiState(correo = correo.trim())
    }

    fun actualizarCorreo(correo: String) {
        if (_estado.value.comprobando) return
        _estado.update {
            it.copy(
                correo = correo,
                errores = it.errores.copy(correo = null),
                errorGeneral = null
            )
        }
    }

    fun actualizarContrasena(contrasena: String) {
        if (_estado.value.comprobando) return
        _estado.update {
            it.copy(
                contrasena = contrasena,
                errores = it.errores.copy(contrasena = null),
                errorGeneral = null
            )
        }
    }

    fun validarFormulario(): Boolean {
        val formulario = _estado.value
        val errores = AccesoErrores(
            correo = ValidadorCuenta.validarCorreo(formulario.correo),
            contrasena = ValidadorCuenta.validarContrasena(formulario.contrasena)
        )

        _estado.update { it.copy(errores = errores, errorGeneral = null) }
        return errores.correo == null && errores.contrasena == null
    }

    fun iniciarSesion() {
        if (_estado.value.comprobando || _estado.value.usuario != null) return
        if (!validarFormulario()) return
        val formulario = _estado.value
        _estado.update { it.copy(comprobando = true) }

        viewModelScope.launch {
            try {
                val usuario = repositorio.autenticar(formulario.correo, formulario.contrasena)
                if (usuario != null) {
                    _estado.value = AccesoUiState(correo = usuario.correo, usuario = usuario)
                } else {
                    _estado.update {
                        it.copy(
                            comprobando = false,
                            errorGeneral = "Correo o contraseña incorrectos."
                        )
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _estado.update {
                    it.copy(
                        comprobando = false,
                        errorGeneral = "No se pudo iniciar sesión. Inténtalo nuevamente."
                    )
                }
            }
        }
    }
}
