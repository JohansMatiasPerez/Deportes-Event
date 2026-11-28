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
import com.example.deportesevent.repository.PublicacionEventos
import com.example.deportesevent.repository.LecturaEventos
import com.example.deportesevent.repository.ErrorEventos
import com.example.deportesevent.model.DetalleEventoUiState
import com.example.deportesevent.repository.ImagenesEventos
import com.example.deportesevent.repository.CapturaFotos
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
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
    private val imagenes: ImagenesEventos? = null,
    private val buscarLugares: (suspend (String) -> List<LugarEncontrado>)? = null,
    private val remoto: LecturaEventos? = null,
    private val publicacionRemota: PublicacionEventos? = null,
    private val camara: CapturaFotos? = null
) : ViewModel() {
    private val _estado = MutableStateFlow(EventosUiState(cargando = true))
    val estado: StateFlow<EventosUiState> = _estado.asStateFlow()
    private val _creacion = MutableStateFlow(CrearEventoUiState())
    val creacion: StateFlow<CrearEventoUiState> = _creacion.asStateFlow()
    private val _detalle = MutableStateFlow(DetalleEventoUiState())
    val detalle: StateFlow<DetalleEventoUiState> = _detalle.asStateFlow()
    val usaEventosRemotos: Boolean get() = remoto != null
    val puedePublicar: Boolean get() = remoto == null || publicacionRemota != null
    private var publicacion: Job? = null
    private var cargaImagen: Job? = null
    private var preparacionFoto: Job? = null
    private var cuentaId: String? = null
    private var cargaDetalle: Job? = null

    private var todosLosEventos: List<Evento> = emptyList()
    private var carga: Job? = null
    private var busquedaLugar: Job? = null

    init { if (remoto == null) cargarEventos() }

    fun cambiarCuenta(id: String?) {
        if (remoto == null || cuentaId == id) return
        cuentaId = id
        publicacion?.cancel()
        cargaImagen?.cancel()
        preparacionFoto?.cancel()
        _creacion.value.fotoPendiente?.let { eliminarCaptura(it) }
        busquedaLugar?.cancel()
        val borrador = _creacion.value.portada
        _creacion.value = CrearEventoUiState()
        eliminarImagenBorrador(borrador)
        carga?.cancel()
        cargaDetalle?.cancel()
        todosLosEventos = emptyList()
        _estado.value = EventosUiState()
        _detalle.value = DetalleEventoUiState()
        if (id != null) cargarEventos()
    }

    fun cargarEventos() {
        if (remoto != null && cuentaId == null) return
        carga?.cancel()
        if (remoto != null) todosLosEventos = emptyList()
        _estado.update { it.copy(eventos = emptyList(), cargando = true, errorGeneral = null) }
        carga = viewModelScope.launch {
            try {
                if (remoto != null) {
                    todosLosEventos = remoto.listar()
                    _estado.update { it.copy(eventos = filtrar(it.busqueda, it.deporte), cargando = false, errorGeneral = null) }
                    return@launch
                }
                repositorio.eventos.collect { eventos ->
                    todosLosEventos = eventos
                    _estado.update {
                        it.copy(eventos = filtrar(it.busqueda, it.deporte), cargando = false, errorGeneral = null)
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                todosLosEventos = emptyList()
                _estado.update {
                    it.copy(eventos = emptyList(), cargando = false, errorGeneral =
                        (error as? ErrorEventos)?.mensaje ?: "No se pudieron cargar los eventos. Inténtalo nuevamente.")
                }
            }
        }
    }

    fun obtenerEvento(id: String?): Evento? = if (remoto == null) todosLosEventos.find { it.id == id }
        else _detalle.value.takeIf { it.id == id }?.evento

    fun cargarDetalle(id: String?) {
        if (remoto == null || cuentaId == null || id == null) return
        cargaDetalle?.cancel()
        _detalle.value = DetalleEventoUiState(id = id, cargando = true)
        cargaDetalle = viewModelScope.launch {
            try {
                _detalle.value = DetalleEventoUiState(id = id, evento = remoto.detalle(id))
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                _detalle.value = DetalleEventoUiState(id = id, errorGeneral =
                    (error as? ErrorEventos)?.mensaje ?: "No se pudo cargar el evento. Inténtalo nuevamente.")
            }
        }
    }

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
        if (anterior.publicando || anterior.cargandoImagen || anterior.capturandoFoto) return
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
        importarImagen(uri)
    }

    private fun importarImagen(uri: String, captura: String? = null) {
        val almacenamiento = imagenes
        if (almacenamiento == null) {
            informarErrorImagen()
            captura?.let { eliminarCaptura(it) }
            return
        }
        val anterior = _creacion.value.portada
        _creacion.update { it.copy(cargandoImagen = true, errores = it.errores.copy(portada = null)) }
        cargaImagen = viewModelScope.launch {
            try {
                val portada = almacenamiento.importar(uri)
                _creacion.update { it.copy(portada = portada, cargandoImagen = false) }
                eliminarImagenBorrador(anterior)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                informarErrorImagen()
            } finally {
                if (captura != null) limpiarCaptura(captura)
            }
        }
    }

    fun prepararFoto() {
        if (!puedeEditar()) return
        val captura = camara
        if (captura == null) { informarErrorCamara(); return }
        _creacion.update { it.copy(capturandoFoto = true) }
        preparacionFoto = viewModelScope.launch {
            try {
                val uri = captura.preparar()
                _creacion.update { it.copy(fotoPendiente = uri, camaraLanzada = false) }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                informarErrorCamara()
            }
        }
    }

    fun marcarCamaraLanzada(uri: String) {
        _creacion.update { if (it.fotoPendiente == uri) it.copy(camaraLanzada = true) else it }
    }

    fun recibirFoto(uri: String?, tomada: Boolean) {
        if (uri == null) return
        val actual = _creacion.value
        if (actual.fotoPendiente != uri || !actual.camaraLanzada) {
            eliminarCaptura(uri)
            return
        }
        _creacion.update { it.copy(capturandoFoto = false, fotoPendiente = null, camaraLanzada = false) }
        if (tomada) importarImagen(uri, captura = uri) else eliminarCaptura(uri)
    }

    fun informarErrorCamara(uri: String? = null) {
        if (uri != null && _creacion.value.fotoPendiente != uri) {
            eliminarCaptura(uri)
            return
        }
        val pendiente = _creacion.value.fotoPendiente
        _creacion.update { it.copy(capturandoFoto = false, fotoPendiente = null, camaraLanzada = false,
            errores = it.errores.copy(portada = "No se pudo abrir la cámara. Puedes elegir una imagen de galería.")) }
        pendiente?.let { eliminarCaptura(it) }
    }

    private fun eliminarCaptura(uri: String) {
        viewModelScope.launch { limpiarCaptura(uri) }
    }

    private suspend fun limpiarCaptura(uri: String) = withContext(NonCancellable) {
        try { camara?.eliminar(uri) } catch (_: Exception) { }
        Unit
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
        it.publicando || it.cargandoImagen || it.capturandoFoto || it.publicado != null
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
        if (!puedePublicar) return
        if (remoto != null && cuentaId != organizador.id) {
            _creacion.update { it.copy(errorGeneral = "Vuelve a iniciar sesión para publicar.") }
            return
        }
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
        publicacion = viewModelScope.launch {
            try {
                val publicado = (if (remoto != null) publicacionRemota!!::publicar else repositorio::publicar).invoke(
                    Evento(
                        id = "", nombre = formulario.nombre.trim(), deporte = formulario.deporte,
                        fecha = formulario.fecha, hora = formulario.hora, lugar = formulario.lugar.trim(),
                        descripcion = formulario.descripcion.trim(), portada = formulario.portada,
                        organizador = organizador.nombre.trim(), organizadorId = organizador.id,
                        ubicacion = formulario.ubicacion
                    )
                )
                if (remoto != null) eliminarImagenBorrador(formulario.portada)
                if (remoto != null) carga?.cancel()
                todosLosEventos = listOf(publicado) + todosLosEventos.filterNot { it.id == publicado.id }
                restablecerFiltros()
                _creacion.update { it.copy(publicando = false, publicado = publicado) }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                _creacion.update {
                    it.copy(publicando = false, errorGeneral = (error as? ErrorEventos)?.mensaje ?: "No se pudo publicar el evento. Inténtalo nuevamente.")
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
