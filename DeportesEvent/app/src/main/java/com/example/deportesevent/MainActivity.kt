package com.example.deportesevent

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.deportesevent.ui.screens.PantallaRecuperarSesion
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.deportesevent.viewmodel.SesionViewModel
import com.example.deportesevent.repository.RepositorioEventos
import com.example.deportesevent.repository.RepositorioPublicacionEventosRemotos
import java.io.File
import com.example.deportesevent.repository.RepositorioEventosRemotos
import com.example.deportesevent.remote.RetrofitInstance
import com.example.deportesevent.repository.RepositorioCamara
import com.example.deportesevent.repository.RepositorioImagenes
import com.example.deportesevent.repository.BuscadorLugares
import com.example.deportesevent.repository.preferenciasEventos
import com.example.deportesevent.repository.preferenciasConexiones
import com.example.deportesevent.repository.RepositorioConexiones
import com.example.deportesevent.viewmodel.ConexionesViewModel
import com.example.deportesevent.navigation.NavegacionDeportesEvent
import com.example.deportesevent.ui.theme.DeportesEventTheme
import com.example.deportesevent.viewmodel.AccesoViewModel
import com.example.deportesevent.viewmodel.RegistroViewModel
import com.example.deportesevent.viewmodel.PerfilViewModel
import com.example.deportesevent.viewmodel.EventosViewModel

class MainActivity : ComponentActivity() {
    private val sesionViewModel: SesionViewModel by viewModels()
    private val fabricaViewModels by lazy {
        val autenticacion = sesionViewModel.autenticacion
        val eventos = RepositorioEventos(applicationContext.preferenciasEventos)
        viewModelFactory {
            initializer { AccesoViewModel(autenticacion) }
            initializer { RegistroViewModel(autenticacion) }
            initializer { PerfilViewModel(autenticacion) }
            initializer { EventosViewModel(eventos, imagenes = RepositorioImagenes(applicationContext),
                buscarLugares = BuscadorLugares(applicationContext)::buscar,
                camara = RepositorioCamara(applicationContext),
                remoto = RepositorioEventosRemotos(RetrofitInstance.eventos) { autenticacion.token },
                publicacionRemota = RepositorioPublicacionEventosRemotos(RetrofitInstance.publicacion,
                    File(filesDir, "portadas")) { autenticacion.token }) }
            initializer { ConexionesViewModel(RepositorioConexiones(applicationContext.preferenciasConexiones)) }
        }
    }
    private val accesoViewModel: AccesoViewModel by viewModels { fabricaViewModels }
    private val registroViewModel: RegistroViewModel by viewModels { fabricaViewModels }
    private val perfilViewModel: PerfilViewModel by viewModels { fabricaViewModels }
    private val eventosViewModel: EventosViewModel by viewModels { fabricaViewModels }
    private val conexionesViewModel: ConexionesViewModel by viewModels { fabricaViewModels }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        )
        accesoViewModel.restaurarSesion()
        setContent {
            DeportesEventTheme {
                val acceso by accesoViewModel.estado.collectAsStateWithLifecycle()
                if (acceso.recuperandoSesion || acceso.errorRecuperacion != null) {
                    PantallaRecuperarSesion(
                        error = acceso.errorRecuperacion,
                        onReintentar = accesoViewModel::reintentarRestauracion,
                        onOtraCuenta = accesoViewModel::descartarSesionGuardada
                    )
                } else {
                NavegacionDeportesEvent(
                    accesoViewModel, registroViewModel, perfilViewModel, eventosViewModel, conexionesViewModel
                )
                }
            }
        }
    }
}
