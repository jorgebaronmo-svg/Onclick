package com.onclick.app.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.onclick.app.data.model.UserDto
import com.onclick.app.data.model.UserRole
import com.onclick.app.data.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.onclickDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "onclick_session_prefs"
)

class SessionManager(private val context: Context) {

    @Volatile
    private var cachedToken: String? = null

    private object Keys {
        val TOKEN = stringPreferencesKey("auth_token")
        val USER_ID = intPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_SENOMBRE = stringPreferencesKey("user_senombre")
        val USER_APELLIDO = stringPreferencesKey("user_apellido")
        val USER_SEAPELLIDO = stringPreferencesKey("user_seapellido")
        val USER_TELEFONO = stringPreferencesKey("user_telefono")
        val USER_DIRECCION = stringPreferencesKey("user_direccion")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_MUNICIPIO_ID = intPreferencesKey("user_municipio_id")
        val USER_ROLE = stringPreferencesKey("user_role")
        val USER_ACTIVO = booleanPreferencesKey("user_activo")
    }

    val sessionFlow: Flow<UserSession?> = context.onclickDataStore.data.map { prefs ->
        val token = prefs[Keys.TOKEN]
        val userId = prefs[Keys.USER_ID]
        val email = prefs[Keys.USER_EMAIL]
        cachedToken = token?.takeIf { it.isNotBlank() }

        if (token.isNullOrBlank() || userId == null || email.isNullOrBlank()) {
            null
        } else {
            UserSession(
                token = token,
                user = UserDto(
                    id = userId,
                    name = prefs[Keys.USER_NAME].orEmpty(),
                    senombre = prefs[Keys.USER_SENOMBRE],
                    apellido = prefs[Keys.USER_APELLIDO].orEmpty(),
                    seapellido = prefs[Keys.USER_SEAPELLIDO],
                    telefono = prefs[Keys.USER_TELEFONO].orEmpty(),
                    direccion = prefs[Keys.USER_DIRECCION].orEmpty(),
                    email = email,
                    municipioId = prefs[Keys.USER_MUNICIPIO_ID],
                    role = prefs[Keys.USER_ROLE] ?: UserRole.USUARIO.apiValue,
                    activo = prefs[Keys.USER_ACTIVO] ?: true
                )
            )
        }
    }

    fun getCachedToken(): String? = cachedToken

    suspend fun getSession(): UserSession? {
        val session = sessionFlow.first()
        cachedToken = session?.token?.takeIf { it.isNotBlank() }
        return session
    }

    suspend fun saveSession(token: String, user: UserDto) {
        cachedToken = token
        context.onclickDataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            writeUser(prefs, user)
        }
    }

    suspend fun updateUser(user: UserDto) {
        context.onclickDataStore.edit { prefs ->
            writeUser(prefs, user)
        }
    }

    suspend fun clearSession() {
        cachedToken = null
        context.onclickDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun writeUser(prefs: androidx.datastore.preferences.core.MutablePreferences, user: UserDto) {
        prefs[Keys.USER_ID] = user.id
        prefs[Keys.USER_NAME] = user.name
        prefs[Keys.USER_SENOMBRE] = user.senombre.orEmpty()
        prefs[Keys.USER_APELLIDO] = user.apellido
        prefs[Keys.USER_SEAPELLIDO] = user.seapellido.orEmpty()
        prefs[Keys.USER_TELEFONO] = user.telefono
        prefs[Keys.USER_DIRECCION] = user.direccion
        prefs[Keys.USER_EMAIL] = user.email
        if (user.municipioId != null) {
            prefs[Keys.USER_MUNICIPIO_ID] = user.municipioId
        } else {
            prefs.remove(Keys.USER_MUNICIPIO_ID)
        }
        prefs[Keys.USER_ROLE] = user.role
        prefs[Keys.USER_ACTIVO] = user.activo
    }
}
