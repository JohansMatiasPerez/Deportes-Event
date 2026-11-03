package com.example.deportesevent.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deportesevent.model.Deportes
import com.example.deportesevent.model.Evento
import com.example.deportesevent.model.Usuario
import com.example.deportesevent.model.UbicacionEvento
import com.example.deportesevent.model.LugarEncontrado
import com.example.deportesevent.model.EventosUiState
import com.example.deportesevent.model.CrearEventoErrores
import com.example.deportesevent.model.CrearEventoUiState
import com.example.deportesevent.repository.RepositorioEventos
import com.example.deportesevent.repository.RepositorioImagenes
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update

class EventosViewModel(
    private val repositorio: RepositorioEventos,
    private val ahora: () -> Long = System::currentTimeMillis,
    private val imagenes: RepositorioImagenes? = null,
    private val buscarLugares: (suspend (String) -> List<LugarEncontrado>)? = null
) : ViewModel() {
    private val _estado = MutableStateFlow(EventosUiState(cargando = true))
    val estado: StateFlow<EventosUiState> = _estado.asStateFlow()
    private val _creacion = MutableStateFlow(CrearEventoUiState())
    val creacion: StateFlow<CrearEventoUiState> = _creacion.asStateFlow()

    private var todosLosEventos: List<Evento> = emptyList()
    private var carga: Job? = null
    private var busquedaLugar: Job? = null

    init { cargarEventos() }

    fun cargarEventos() {
        carga?.cancel()
        _estado.update { it.copy(cargando = true, errorGeneral = null) }
        carga = viewModelScope.launch {
            try {
                repositorio.eventos.collect { eventos ->
                    todosLosEventos = eventos
                    _estado.update {
                        it.copy(eventos = filtrar(it.busqueda, it.deporte), cargando = false, errorGeneral = null)
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _estado.update {
                    it.copy(cargando = false, errorGeneral = "No se pudieron cargar los eventos. Inténtalo nuevamente.")
                }
            }
        }
    }

    fun obtenerEvento(id: String?): Evento? = todosLosEventos.find { it.id == id }

    fun actualizarBusqueda(busqueda: String) {
        _estado.update {
            it.copy(busqueda = busqueda, eventos = filtrar(busqueda, it.deporte))
        }
    }

    fun actualizarDeporte(deporte: String?) {
        if (deporte != null && deporte !in Deportes.opciones) return
        _estado.update {
            it.copy(deporte = deporte, eventos = filtrar(it.busqueda, deporte))
        }
    }

    fun restablecerFiltros() {
        _estado.update { it.copy(busqueda = "", deporte = null, eventos = todosLosEventos) }
    }

    fun prepararCreacion() {
        val anterior = _creacion.value
        if (anterior.publicando || anterior.cargandoImagen) return
        busquedaLugar?.cancel()
        _creacion.value = CrearEventoUiState()
        if (anterior.publicado == null) eliminarImagenBorrador(anterior.portada)
    }

    fun actualizarNombreEvento(valor: String) = editar { copy(nombre = valor, errores = errores.copy(nombre = null)) }
    fun actualizarDeporteEvento(valor: String) = editar { copy(deporte = valor, errores = errores.copy(deporte = null)) }
    fun actualizarPortadaEvento(valor: String) {
        if (valor !in Deportes.opciones || !puedeEditar()) return
        val anterior = _creacion.value.portada
        editar { copy(portada = valor, errores = errores.copy(portada = null)) }
        eliminarImagenBorrador(anterior)
    }

    fun seleccionarImagen(uri: String?) {
        if (uri == null || !puedeEditar()) return
        val almacenamiento = imagenes ?: return
        val anterior = _creacion.value.portada
        _creacion.update { it.copy(cargandoImagen = true, errores = it.errores.copy(portada = null)) }
        viewModelScope.launch {
            try {
                val portada = almacenamiento.importar(uri)
                _creacion.update { it.copy(portada = portada, cargandoImagen = false) }
                eliminarImagenBorrador(anterior)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                informarErrorImagen()
            }
        }
    }

    fun informarErrorImagen() {
        _creacion.update { it.copy(cargandoImagen = false, errores = it.errores.copy(
            portada = "No se pudo abrir la imagen. Elige otra de hasta 20 MB."
        )) }
    }

    private fun eliminarImagenBorrador(portada: String) {
        viewModelScope.launch { imagenes?.eliminarBorrador(portada) }
    }

    private fun puedeEditar(): Boolean = !_creacion.value.let {
        it.publicando || it.cargandoImagen || it.publicado != null
    }
    fun actualizarFechaEvento(valor: String) = editar {
        copy(fecha = valor, errores = errores.copy(fecha = null, hora = null))
    }
    fun actualizarHoraEvento(valor: String) = editar { copy(hora = valor, errores = errores.copy(hora = null)) }
    fun actualizarLugarEvento(valor: String) {
        if (!puedeEditar()) return
        if (valor != _creacion.value.lugar) busquedaLugar?.cancel()
        editar {
            if (valor == lugar) copy(errores = errores.copy(lugar = null))
            else copy(lugar = valor, ubicacion = null, resultadosLugar = emptyList(), buscandoLugar = false,
                mensajeLugar = null, errores = errores.copy(lugar = null))
        }
    }
    fun actualizarUbicacionEvento(ubicacion: UbicacionEvento) {
        if (!puedeEditar()) return
        busquedaLugar?.cancel()
        editar { copy(ubicacion = ubicacion, resultadosLugar = emptyList(), buscandoLugar = false, mensajeLugar = null) }
    }

    fun buscarLugar() {
        if (!puedeEditar()) return
        busquedaLugar?.cancel()
        val consulta = _creacion.value.lugar.trim()
        if (consulta.length < 3) {
            editar { copy(resultadosLugar = emptyList(), buscandoLugar = false, mensajeLugar = "Escribe al menos 3 caracteres para buscar.") }
            return
        }
        val buscador = buscarLugares
        if (buscador == null) {
            editar { copy(resultadosLugar = emptyList(), buscandoLugar = false, mensajeLugar = "No se pudo buscar el lugar. Puedes marcarlo en el mapa.") }
            return
        }
        editar { copy(resultadosLugar = emptyList(), buscandoLugar = true, mensajeLugar = null) }
        busquedaLugar = viewModelScope.launch {
            try {
                val encontrados = withTimeoutOrNull(15_000) { buscador(consulta) }
                _creacion.update { estado ->
                    if (estado.lugar.trim() != consulta || estado.publicado != null) estado
                    else estado.copy(
                        buscandoLugar = false, resultadosLugar = encontrados.orEmpty(),
                        mensajeLugar = when {
                            encontrados == null -> "La búsqueda tardó demasiado. Puedes intentarlo otra vez o marcar el mapa."
                            encontrados.isEmpty() -> "No encontramos ese lugar. Prueba otra dirección o márcalo en el mapa."
                            else -> null
                        }
                    )
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _creacion.update { estado ->
                    if (estado.lugar.trim() != consulta || estado.publicado != null) estado
                    else estado.copy(buscandoLugar = false, resultadosLugar = emptyList(),
                        mensajeLugar = "No se pudo buscar el lugar. Revisa tu conexión o márcalo en el mapa.")
                }
            }
        }
    }

    fun seleccionarLugar(lugar: LugarEncontrado) {
        if (!puedeEditar() || lugar !in _creacion.value.resultadosLugar) return
        busquedaLugar?.cancel()
        editar { copy(lugar = lugar.nombre, ubicacion = lugar.ubicacion, resultadosLugar = emptyList(),
            buscandoLugar = false, mensajeLugar = null, revisionMapa = revisionMapa + 1,
            errores = errores.copy(lugar = null)) }
    }
    fun actualizarDescripcionEvento(valor: String) = editar {
        copy(descripcion = valor, errores = errores.copy(descripcion = null))
    }

    fun publicarEvento(organizador: Usuario) {
        val formulario = _creacion.value
        if (!puedeEditar()) return
        busquedaLugar?.cancel()
        _creacion.update { it.copy(buscandoLugar = false, resultadosLugar = emptyList()) }
        val errores = ValidadorCrearEvento.validar(formulario, ahora())
        _creacion.update { it.copy(errores = errores, errorGeneral = null) }
        if (errores != CrearEventoErrores()) return
        if (organizador.nombre.isBlank() || organizador.id.isBlank()) {
            _creacion.update { it.copy(errorGeneral = "Vuelve a iniciar sesión para publicar.") }
            return
        }
        _creacion.update { it.copy(publicando = true) }
        viewModelScope.launch {
            try {
                val publicado = repositorio.publicar(
                    Evento(
                        id = "", nombre = formulario.nombre.trim(), deporte = formulario.deporte,
                        fecha = formulario.fecha, hora = formulario.hora, lugar = formulario.lugar.trim(),
                        descripcion = formulario.descripcion.trim(), portada = formulario.portada,
                        organizador = organizador.nombre.trim(), organizadorId = organizador.id,
                        ubicacion = formulario.ubicacion
                    )
                )
                todosLosEventos = listOf(publicado) + todosLosEventos.filterNot { it.id == publicado.id }
                restablecerFiltros()
                _creacion.update { it.copy(publicando = false, publicado = publicado) }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _creacion.update {
                    it.copy(publicando = false, errorGeneral = "No se pudo publicar el evento. Inténtalo nuevamente.")
                }
            }
        }
    }

    private fun editar(cambio: CrearEventoUiState.() -> CrearEventoUiState) {
        if (!puedeEditar()) return
        _creacion.update { it.cambio().copy(errorGeneral = null) }
    }

    private fun filtrar(busqueda: String, deporte: String?): List<Evento> {
        val consulta = normalizar(busqueda.trim())
        return todosLosEventos.filter { evento ->
            val coincideDeporte = deporte == null || evento.deporte == deporte
            val texto = normalizar("${evento.nombre} ${evento.deporte} ${evento.lugar}")
            coincideDeporte && texto.contains(consulta)
        }
    }

    private fun normalizar(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
}
