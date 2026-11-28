package com.example.deportesevent.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.deportesevent.remote.RetrofitInstance
import com.example.deportesevent.repository.RepositorioAutenticacion
import com.example.deportesevent.repository.AlmacenSesionSeguro

class SesionViewModel(application: Application) : AndroidViewModel(application) {
    val autenticacion = RepositorioAutenticacion(RetrofitInstance.api, AlmacenSesionSeguro(application))

    override fun onCleared() {
        autenticacion.liberarMemoria()
    }
}
