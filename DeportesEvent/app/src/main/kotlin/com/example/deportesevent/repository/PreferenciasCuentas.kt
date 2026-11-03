package com.example.deportesevent.repository

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

val Context.preferenciasCuentas by preferencesDataStore(name = "cuentas")
