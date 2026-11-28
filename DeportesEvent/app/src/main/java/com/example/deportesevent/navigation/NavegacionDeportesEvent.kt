package com.example.deportesevent.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.deportesevent.R
import com.example.deportesevent.ui.screens.PantallaAcceso
import com.example.deportesevent.ui.screens.PantallaEventos
import com.example.deportesevent.ui.screens.PantallaRegistro
import com.example.deportesevent.ui.screens.PantallaPerfil
import com.example.deportesevent.ui.screens.PantallaEditarPerfil
import com.example.deportesevent.ui.screens.PantallaDetalleEvento
import com.example.deportesevent.ui.screens.PantallaCrearEvento
import com.example.deportesevent.ui.screens.PantallaChat
import com.example.deportesevent.ui.components.BarraChat
import com.example.deportesevent.viewmodel.ConexionesViewModel
import com.example.deportesevent.ui.components.BarraMarca
import com.example.deportesevent.ui.components.BarraEdicionPerfil
import com.example.deportesevent.ui.components.BarraNavegacion
import com.example.deportesevent.ui.components.BarraDetalleEvento
import com.example.deportesevent.ui.components.BarraCrearEvento
import com.example.deportesevent.viewmodel.AccesoViewModel
import com.example.deportesevent.viewmodel.RegistroViewModel
import com.example.deportesevent.viewmodel.PerfilViewModel
import com.example.deportesevent.viewmodel.EventosViewModel
import kotlinx.coroutines.launch

@Composable
fun NavegacionDeportesEvent(
    accesoViewModel: AccesoViewModel,
    registroViewModel: RegistroViewModel,
    perfilViewModel: PerfilViewModel,
    eventosViewModel: EventosViewModel,
    conexionesViewModel: ConexionesViewModel
) {
    val estadoAcceso by accesoViewModel.estado.collectAsStateWithLifecycle()
    val destinoInicial = remember {
        if (estadoAcceso.usuario != null) Ruta.Eventos.nombre else Ruta.Acceso.nombre
    }
    val estadoRegistro by registroViewModel.estado.collectAsStateWithLifecycle()
    val estadoPerfil by perfilViewModel.estado.collectAsStateWithLifecycle()
    val estadoEventos by eventosViewModel.estado.collectAsStateWithLifecycle()
    val estadoDetalle by eventosViewModel.detalle.collectAsStateWithLifecycle()
    val estadoCreacion by eventosViewModel.creacion.collectAsStateWithLifecycle()
    val estadoConexiones by conexionesViewModel.estado.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val entrada by navController.currentBackStackEntryAsState()
    val destino = entrada?.destination?.route
    val mensajes = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val mensajeCuentaCreada = stringResource(R.string.cuenta_creada)
    val mensajePerfilActualizado = stringResource(R.string.perfil_actualizado)
    val destinosAcceso = listOf(Ruta.Acceso.nombre, Ruta.Registro.nombre)
    val destinosPrincipales = listOf(Ruta.Eventos.nombre, Ruta.Perfil.nombre)
    val esDetalle = destino == Ruta.DetalleEvento.nombre
    val destinosPrivados = destinosPrincipales + listOf(
        Ruta.EditarPerfil.nombre, Ruta.DetalleEvento.nombre, Ruta.CrearEvento.nombre, Ruta.Chat.nombre
    )
    val abrirChat: (String) -> Unit = { id ->
        conexionesViewModel.abrirChat(id)
        navController.navigate(Ruta.Chat.paraConexion(id)) { launchSingleTop = true }
    }
    val volverDelChat: () -> Unit = {
        focusManager.clearFocus()
        conexionesViewModel.cerrarChat()
        navController.popBackStack()
    }
    val volverAEventos: () -> Unit = {
        focusManager.clearFocus()
        if (!navController.popBackStack(Ruta.Eventos.nombre, inclusive = false)) {
            navController.navigate(Ruta.Eventos.nombre) {
                popUpTo(navController.graph.id)
                launchSingleTop = true
            }
        }
    }
    val cancelarEdicion: () -> Unit = {
        if (!estadoPerfil.guardando) {
            focusManager.clearFocus()
            perfilViewModel.limpiar()
            navController.popBackStack()
        }
    }
    val cancelarCreacion: () -> Unit = {
        if (!estadoCreacion.publicando && !estadoCreacion.cargandoImagen && !estadoCreacion.capturandoFoto) {
            eventosViewModel.prepararCreacion()
            volverAEventos()
        }
    }

    LaunchedEffect(estadoAcceso.usuario?.id) {
        conexionesViewModel.cambiarCuenta(estadoAcceso.usuario?.id)
        eventosViewModel.cambiarCuenta(estadoAcceso.usuario?.id)
    }

    LaunchedEffect(estadoAcceso.usuario, destino) {
        if (destino == null) return@LaunchedEffect
        val rutaEsperada = when {
            estadoAcceso.usuario != null && destino in destinosAcceso -> Ruta.Eventos
            estadoAcceso.usuario == null && destino in destinosPrivados -> Ruta.Acceso
            else -> null
        }
        if (rutaEsperada != null) {
            navController.navigate(rutaEsperada.nombre) {
                popUpTo(navController.graph.id)
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(estadoRegistro.completado) {
        if (estadoRegistro.completado) {
            accesoViewModel.prepararAcceso(estadoRegistro.correo)
            registroViewModel.limpiar()
            navController.popBackStack(Ruta.Acceso.nombre, inclusive = false)
            scope.launch {
                mensajes.currentSnackbarData?.dismiss()
                mensajes.showSnackbar(mensajeCuentaCreada)
            }
        }
    }

    LaunchedEffect(estadoPerfil.guardado) {
        val usuario = estadoPerfil.guardado
        if (usuario != null) {
            accesoViewModel.actualizarUsuario(usuario)
            perfilViewModel.limpiar()
            navController.popBackStack(Ruta.Perfil.nombre, inclusive = false)
            scope.launch {
                mensajes.currentSnackbarData?.dismiss()
                mensajes.showSnackbar(mensajePerfilActualizado)
            }
        }
    }

    estadoConexiones.match?.takeIf { estadoAcceso.usuario != null }?.let { conexion ->
        AlertDialog(
            onDismissRequest = conexionesViewModel::cerrarMatch,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.match_titulo)) },
            text = { Text(stringResource(R.string.match_descripcion, conexion.participanteNombre, conexion.eventoNombre)) },
            confirmButton = {
                TextButton(onClick = { conexionesViewModel.cerrarMatch(); abrirChat(conexion.id) }) {
                    Text(stringResource(R.string.chat_abrir), color = MaterialTheme.colorScheme.secondary)
                }
            },
            dismissButton = {
                TextButton(onClick = conexionesViewModel::cerrarMatch) {
                    Text(stringResource(R.string.match_despues), color = MaterialTheme.colorScheme.secondary)
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(mensajes) },
        topBar = {
            if (estadoAcceso.usuario != null) {
                if (destino in destinosPrincipales) BarraMarca()
                if (destino == Ruta.EditarPerfil.nombre) {
                    BarraEdicionPerfil(cancelarEdicion, habilitado = !estadoPerfil.guardando)
                }
                if (esDetalle) BarraDetalleEvento(volverAEventos)
                if (destino == Ruta.Chat.nombre) BarraChat(volverDelChat)
                if (destino == Ruta.CrearEvento.nombre) {
                    BarraCrearEvento(cancelarCreacion, habilitado = !estadoCreacion.publicando && !estadoCreacion.cargandoImagen && !estadoCreacion.capturandoFoto)
                }
            }
        },
        bottomBar = {
            if (estadoAcceso.usuario != null && (destino in destinosPrincipales || esDetalle)) {
                BarraNavegacion(destinoActual = if (esDetalle) Ruta.Eventos.nombre else destino) { ruta ->
                    if (destino != ruta.nombre) {
                        navController.navigate(ruta.nombre) {
                            popUpTo(Ruta.Eventos.nombre)
                            launchSingleTop = true
                        }
                    }
                }
            }
        }
    ) { padding ->
        val modificador = Modifier.padding(padding).consumeWindowInsets(padding)
        NavHost(navController = navController, startDestination = destinoInicial) {
            composable(Ruta.Acceso.nombre) {
                PantallaAcceso(
                    correo = estadoAcceso.correo,
                    contrasena = estadoAcceso.contrasena,
                    onCorreoChange = accesoViewModel::actualizarCorreo,
                    onContrasenaChange = accesoViewModel::actualizarContrasena,
                    onIniciarSesion = {
                        focusManager.clearFocus()
                        mensajes.currentSnackbarData?.dismiss()
                        accesoViewModel.iniciarSesion()
                    },
                    onCrearCuenta = {
                        focusManager.clearFocus()
                        mensajes.currentSnackbarData?.dismiss()
                        accesoViewModel.prepararAcceso(estadoAcceso.correo)
                        registroViewModel.limpiar()
                        navController.navigate(Ruta.Registro.nombre) {
                            launchSingleTop = true
                        }
                    },
                    modifier = modificador,
                    errores = estadoAcceso.errores,
                    comprobando = estadoAcceso.comprobando,
                    errorGeneral = estadoAcceso.errorGeneral
                )
            }
            composable(Ruta.Registro.nombre) {
                val volverAlAcceso: () -> Unit = {
                    if (!estadoRegistro.guardando) {
                        focusManager.clearFocus()
                        registroViewModel.limpiar()
                        navController.popBackStack()
                    }
                }
                BackHandler { volverAlAcceso() }
                PantallaRegistro(
                    estado = estadoRegistro,
                    onNombreChange = registroViewModel::actualizarNombre,
                    onCorreoChange = registroViewModel::actualizarCorreo,
                    onContrasenaChange = registroViewModel::actualizarContrasena,
                    onConfirmacionChange = registroViewModel::actualizarConfirmacion,
                    onCrearCuenta = {
                        focusManager.clearFocus()
                        registroViewModel.registrar()
                    },
                    onVolver = volverAlAcceso,
                    modifier = modificador
                )
            }
            composable(Ruta.Eventos.nombre) {
                val usuario = estadoAcceso.usuario
                if (usuario != null) {
                    PantallaEventos(
                        estado = estadoEventos,
                        publicacionHabilitada = eventosViewModel.puedePublicar,
                        onBusquedaChange = eventosViewModel::actualizarBusqueda,
                        onDeporteChange = eventosViewModel::actualizarDeporte,
                        onRestablecerFiltros = eventosViewModel::restablecerFiltros,
                        onReintentar = eventosViewModel::cargarEventos,
                        onAbrirEvento = { eventoId ->
                            focusManager.clearFocus()
                            mensajes.currentSnackbarData?.dismiss()
                            navController.navigate(Ruta.DetalleEvento.paraEvento(eventoId)) {
                                launchSingleTop = true
                            }
                        },
                        onCrearEvento = {
                            if (eventosViewModel.puedePublicar) {
                            focusManager.clearFocus()
                            mensajes.currentSnackbarData?.dismiss()
                            eventosViewModel.prepararCreacion()
                            navController.navigate(Ruta.CrearEvento.nombre) { launchSingleTop = true }
                            }
                        },
                        modifier = modificador
                    )
                }
            }
            composable(Ruta.CrearEvento.nombre) {
                val usuario = estadoAcceso.usuario
                if (usuario != null && eventosViewModel.puedePublicar) {
                    BackHandler { cancelarCreacion() }
                    PantallaCrearEvento(
                        estado = estadoCreacion,
                        onNombreChange = eventosViewModel::actualizarNombreEvento,
                        onDeporteChange = eventosViewModel::actualizarDeporteEvento,
                        onPortadaChange = eventosViewModel::actualizarPortadaEvento,
                        onImagenSeleccionada = eventosViewModel::seleccionarImagen,
                        onErrorImagen = eventosViewModel::informarErrorImagen,
                        onTomarFoto = eventosViewModel::prepararFoto,
                        onCamaraLanzada = eventosViewModel::marcarCamaraLanzada,
                        onFotoRecibida = eventosViewModel::recibirFoto,
                        onErrorCamara = eventosViewModel::informarErrorCamara,
                        onFechaChange = eventosViewModel::actualizarFechaEvento,
                        onHoraChange = eventosViewModel::actualizarHoraEvento,
                        onLugarChange = eventosViewModel::actualizarLugarEvento,
                        onUbicacionChange = eventosViewModel::actualizarUbicacionEvento,
                        onBuscarLugar = eventosViewModel::buscarLugar,
                        onSeleccionarLugar = eventosViewModel::seleccionarLugar,
                        onDescripcionChange = eventosViewModel::actualizarDescripcionEvento,
                        onPublicar = {
                            focusManager.clearFocus()
                            eventosViewModel.publicarEvento(usuario)
                        },
                        onCancelar = cancelarCreacion,
                        onVerCatalogo = cancelarCreacion,
                        onVerEvento = {
                            estadoCreacion.publicado?.let { evento ->
                                eventosViewModel.prepararCreacion()
                                navController.navigate(Ruta.DetalleEvento.paraEvento(evento.id)) {
                                    popUpTo(Ruta.Eventos.nombre)
                                    launchSingleTop = true
                                }
                            }
                        },
                        modifier = modificador
                    )
                }
            }
            composable(
                route = Ruta.DetalleEvento.nombre,
                arguments = listOf(navArgument(Ruta.DetalleEvento.ARGUMENTO_ID) { type = NavType.StringType })
            ) { entradaDetalle ->
                if (estadoAcceso.usuario != null) {
                    val eventoId = entradaDetalle.arguments?.getString(Ruta.DetalleEvento.ARGUMENTO_ID)
                    LaunchedEffect(eventoId, estadoAcceso.usuario?.id) { eventosViewModel.cargarDetalle(eventoId) }
                    PantallaDetalleEvento(
                        evento = eventosViewModel.obtenerEvento(eventoId),
                        cargando = eventosViewModel.usaEventosRemotos && (estadoDetalle.id != eventoId || estadoDetalle.cargando),
                        errorGeneral = estadoDetalle.takeIf { it.id == eventoId }?.errorGeneral,
                        onReintentarDetalle = { eventosViewModel.cargarDetalle(eventoId) },
                        modifier = modificador,
                        conexiones = estadoConexiones,
                        onConectar = { participanteId ->
                            eventosViewModel.obtenerEvento(eventoId)?.let { conexionesViewModel.conectar(it, participanteId) }
                        },
                        onAbrirChat = abrirChat,
                        onReintentar = conexionesViewModel::cargar
                    )
                }
            }
            composable(Ruta.Perfil.nombre) {
                val usuario = estadoAcceso.usuario
                if (usuario != null) {
                    PantallaPerfil(
                        usuario = usuario,
                        onEditar = {
                            perfilViewModel.prepararEdicion(usuario)
                            navController.navigate(Ruta.EditarPerfil.nombre) {
                                launchSingleTop = true
                            }
                        },
                        onCerrarSesion = {
                            if (accesoViewModel.cerrarSesion()) {
                            focusManager.clearFocus()
                            registroViewModel.limpiar()
                            perfilViewModel.limpiar()
                            eventosViewModel.restablecerFiltros()
                            eventosViewModel.prepararCreacion()
                            mensajes.currentSnackbarData?.dismiss()
                            conexionesViewModel.cambiarCuenta(null)
                            eventosViewModel.cambiarCuenta(null)
                            } else {
                                scope.launch { mensajes.showSnackbar("No se pudo cerrar la sesión. Inténtalo nuevamente.") }
                            }
                        },
                        modifier = modificador,
                        conexiones = estadoConexiones,
                        onAbrirChat = abrirChat,
                        onReintentar = conexionesViewModel::cargar
                    )
                }
            }
            composable(
                route = Ruta.Chat.nombre,
                arguments = listOf(navArgument(Ruta.Chat.ARGUMENTO_ID) { type = NavType.StringType })
            ) { entradaChat ->
                if (estadoAcceso.usuario != null) {
                    val id = entradaChat.arguments?.getString(Ruta.Chat.ARGUMENTO_ID)
                    LaunchedEffect(id) { id?.let(conexionesViewModel::abrirChat) }
                    BackHandler { volverDelChat() }
                    PantallaChat(
                        estadoConexiones, conexionesViewModel::actualizarTexto,
                        conexionesViewModel::enviar, conexionesViewModel::cargar, modificador
                    )
                }
            }
            composable(Ruta.EditarPerfil.nombre) {
                if (estadoAcceso.usuario != null) {
                    BackHandler { cancelarEdicion() }
                    PantallaEditarPerfil(
                        estado = estadoPerfil,
                        onNombreChange = perfilViewModel::actualizarNombre,
                        onCorreoChange = perfilViewModel::actualizarCorreo,
                        onCiudadChange = perfilViewModel::actualizarCiudad,
                        onDeporteChange = perfilViewModel::actualizarDeporte,
                        onBiografiaChange = perfilViewModel::actualizarBiografia,
                        onGuardar = {
                            focusManager.clearFocus()
                            perfilViewModel.guardar()
                        },
                        onCancelar = cancelarEdicion,
                        modifier = modificador
                    )
                }
            }
        }
    }
}
