package com.example.deportesevent.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deportesevent.model.AccesoErrores
import com.example.deportesevent.model.AccesoUiState
import com.example.deportesevent.model.Usuario
import com.example.deportesevent.repository.Autenticacion
import com.example.deportesevent.repository.ErrorAutenticacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AccesoViewModel(
    private val repositorio: Autenticacion
) : ViewModel() {
    private val _estado = MutableStateFlow(AccesoUiState())
    val estado: StateFlow<AccesoUiState> = _estado.asStateFlow()
    private var restauracionIniciada = false

    fun restaurarSesion() {
        if (restauracionIniciada || _estado.value.comprobando || _estado.value.usuario != null) return
        restauracionIniciada = true
        _estado.value = AccesoUiState(recuperandoSesion = true)
        viewModelScope.launch {
            try {
                val usuario = repositorio.restaurarSesion()
                _estado.value = AccesoUiState(correo = usuario?.correo.orEmpty(), usuario = usuario)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: ErrorAutenticacion) {
                _estado.value = AccesoUiState(errorRecuperacion = error.mensaje)
            } catch (_: Exception) {
                _estado.value = AccesoUiState(errorRecuperacion = "No se pudo recuperar la sesión. Inténtalo nuevamente.")
            }
        }
    }

    fun reintentarRestauracion() {
        if (_estado.value.recuperandoSesion || _estado.value.errorRecuperacion == null) return
        restauracionIniciada = false
        restaurarSesion()
    }

    fun descartarSesionGuardada() {
        if (_estado.value.recuperandoSesion) return
        try {
            repositorio.cerrarSesion()
            _estado.value = AccesoUiState()
        } catch (_: Exception) {
            _estado.update { it.copy(errorRecuperacion = "No se pudo eliminar la sesión guardada. Inténtalo nuevamente.") }
        }
    }

    fun cerrarSesion(): Boolean {
        if (_estado.value.comprobando || _estado.value.recuperandoSesion) return false
        try { repositorio.cerrarSesion() }
        catch (_: Exception) { return false }
        _estado.value = AccesoUiState(correo = _estado.value.correo)
        return true
    }

    fun actualizarUsuario(usuario: Usuario) {
        if (_estado.value.usuario == null) return
        _estado.update { it.copy(correo = usuario.correo, usuario = usuario) }
    }

    fun prepararAcceso(correo: String) {
        if (_estado.value.comprobando || _estado.value.recuperandoSesion) return
        _estado.value = AccesoUiState(correo = correo.trim())
    }

    fun actualizarCorreo(correo: String) {
        if (_estado.value.comprobando || _estado.value.recuperandoSesion) return
        _estado.update {
            it.copy(
                correo = correo,
                errores = it.errores.copy(correo = null),
                errorGeneral = null
            )
        }
    }

    fun actualizarContrasena(contrasena: String) {
        if (_estado.value.comprobando || _estado.value.recuperandoSesion) return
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
        if (_estado.value.comprobando || _estado.value.recuperandoSesion || _estado.value.usuario != null) return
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
            } catch (error: ErrorAutenticacion) {
                _estado.update { it.copy(comprobando = false, errorGeneral = error.mensaje) }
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
