package com.example.deportesevent.repository

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

val Context.preferenciasEventos by preferencesDataStore(name = "eventos")
