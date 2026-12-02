package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppRoleMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "civicnexus_settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8000"
        private val KEY_SERVER_URL = stringPreferencesKey("server_url")
        private val KEY_LANGUAGE = stringPreferencesKey("app_language")
        private val KEY_ROLE_MODE = stringPreferencesKey("role_mode")
        private val KEY_PANCHAYAT_ID = stringPreferencesKey("active_panchayat_id")
    }

    val serverUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SERVER_URL] ?: DEFAULT_SERVER_URL
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        val code = prefs[KEY_LANGUAGE] ?: AppLanguage.ENGLISH.code
        AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.ENGLISH
    }

    val roleModeFlow: Flow<AppRoleMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_ROLE_MODE] ?: AppRoleMode.PANCHAYAT.name
        runCatching { AppRoleMode.valueOf(raw) }.getOrDefault(AppRoleMode.PANCHAYAT)
    }

    val activePanchayatIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_PANCHAYAT_ID] ?: "moulivakkam"
    }

    suspend fun saveServerUrl(url: String) {
        val normalized = url.trim().trimEnd('/')
        if (normalized.isNotEmpty()) {
            context.dataStore.edit { it[KEY_SERVER_URL] = normalized }
        }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language.code }
    }

    suspend fun saveRoleMode(mode: AppRoleMode) {
        context.dataStore.edit { it[KEY_ROLE_MODE] = mode.name }
    }

    suspend fun saveActivePanchayatId(panchayatId: String) {
        context.dataStore.edit { it[KEY_PANCHAYAT_ID] = panchayatId }
    }
}
