package com.gastosnap.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gastosnap.app.data.remote.UsuarioDto
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val token: String, val nombre: String, val correo: String) : SessionState
}

class SessionStore(private val context: Context) {

    private val data: Flow<Preferences> = context.sessionDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    val state: Flow<SessionState> = data.map { prefs ->
        val token = prefs[TOKEN]
        if (token.isNullOrBlank()) {
            SessionState.LoggedOut
        } else {
            SessionState.LoggedIn(token, prefs[NOMBRE].orEmpty(), prefs[CORREO].orEmpty())
        }
    }

    val token: Flow<String?> = data.map { it[TOKEN] }

    suspend fun save(token: String, usuario: UsuarioDto) {
        context.sessionDataStore.edit {
            it[TOKEN] = token
            it[NOMBRE] = usuario.nombre
            it[CORREO] = usuario.correo
        }
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }

    private companion object {
        val TOKEN = stringPreferencesKey("token")
        val NOMBRE = stringPreferencesKey("nombre")
        val CORREO = stringPreferencesKey("correo")
    }
}
