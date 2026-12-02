package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccountStatus
import com.example.data.model.AppLanguage
import com.example.data.model.AppRoleMode
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.domain.auth.AuthSession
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

        private val KEY_SESSION_USER_ID = stringPreferencesKey("session_user_id")
        private val KEY_SESSION_ROLE = stringPreferencesKey("session_role")
        private val KEY_SESSION_PANCHAYAT_ID = stringPreferencesKey("session_panchayat_id")
        private val KEY_SESSION_PANCHAYAT_NAME = stringPreferencesKey("session_panchayat_name")
        private val KEY_SESSION_DISPLAY_NAME = stringPreferencesKey("session_display_name")
        private val KEY_SESSION_EMAIL = stringPreferencesKey("session_email")
        private val KEY_SESSION_PHONE = stringPreferencesKey("session_phone")
        private val KEY_SESSION_VERIFICATION = stringPreferencesKey("session_verification")
        private val KEY_SESSION_ACCOUNT_STATUS = stringPreferencesKey("session_account_status")
        private val KEY_SESSION_IS_DEMO = booleanPreferencesKey("session_is_demo")
        private val KEY_SESSION_LINKED_RESOLVER = stringPreferencesKey("session_linked_resolver")
        private val KEY_SESSION_ORG_NAME = stringPreferencesKey("session_org_name")
        private val KEY_SESSION_LOGIN_TS = longPreferencesKey("session_login_ts")
        private val KEY_SESSION_EXPIRES_TS = longPreferencesKey("session_expires_ts")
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

    val persistedSessionFlow: Flow<AuthSession?> = context.dataStore.data.map { prefs ->
        val userId = prefs[KEY_SESSION_USER_ID] ?: return@map null
        val role = runCatching { UserRole.valueOf(prefs[KEY_SESSION_ROLE] ?: "") }.getOrNull()
            ?: return@map null
        val expiresAt = prefs[KEY_SESSION_EXPIRES_TS] ?: 0L
        if (System.currentTimeMillis() > expiresAt) return@map null

        AuthSession(
            userId = userId,
            role = role,
            panchayatId = prefs[KEY_SESSION_PANCHAYAT_ID] ?: "moulivakkam",
            panchayatName = prefs[KEY_SESSION_PANCHAYAT_NAME] ?: "Moulivakkam",
            displayName = prefs[KEY_SESSION_DISPLAY_NAME] ?: "User",
            email = prefs[KEY_SESSION_EMAIL] ?: "",
            phone = prefs[KEY_SESSION_PHONE] ?: "",
            verificationStatus = runCatching {
                VerificationStatus.valueOf(prefs[KEY_SESSION_VERIFICATION] ?: VerificationStatus.VERIFIED.name)
            }.getOrDefault(VerificationStatus.VERIFIED),
            accountStatus = runCatching {
                AccountStatus.valueOf(prefs[KEY_SESSION_ACCOUNT_STATUS] ?: AccountStatus.ACTIVE.name)
            }.getOrDefault(AccountStatus.ACTIVE),
            isDemoAccount = prefs[KEY_SESSION_IS_DEMO] ?: false,
            linkedResolverId = prefs[KEY_SESSION_LINKED_RESOLVER]?.takeIf { it.isNotBlank() },
            organizationName = prefs[KEY_SESSION_ORG_NAME]?.takeIf { it.isNotBlank() },
            loginTimestampMillis = prefs[KEY_SESSION_LOGIN_TS] ?: System.currentTimeMillis(),
            expiresAtMillis = expiresAt
        )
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

    suspend fun saveAuthSession(session: AuthSession) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SESSION_USER_ID] = session.userId
            prefs[KEY_SESSION_ROLE] = session.role.name
            prefs[KEY_SESSION_PANCHAYAT_ID] = session.panchayatId
            prefs[KEY_SESSION_PANCHAYAT_NAME] = session.panchayatName
            prefs[KEY_SESSION_DISPLAY_NAME] = session.displayName
            prefs[KEY_SESSION_EMAIL] = session.email
            prefs[KEY_SESSION_PHONE] = session.phone
            prefs[KEY_SESSION_VERIFICATION] = session.verificationStatus.name
            prefs[KEY_SESSION_ACCOUNT_STATUS] = session.accountStatus.name
            prefs[KEY_SESSION_IS_DEMO] = session.isDemoAccount
            prefs[KEY_SESSION_LINKED_RESOLVER] = session.linkedResolverId ?: ""
            prefs[KEY_SESSION_ORG_NAME] = session.organizationName ?: ""
            prefs[KEY_SESSION_LOGIN_TS] = session.loginTimestampMillis
            prefs[KEY_SESSION_EXPIRES_TS] = session.expiresAtMillis
            prefs[KEY_PANCHAYAT_ID] = session.panchayatId
            prefs[KEY_ROLE_MODE] = session.role.toLegacyMode().name
        }
    }

    suspend fun clearAuthSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_SESSION_USER_ID)
            prefs.remove(KEY_SESSION_ROLE)
            prefs.remove(KEY_SESSION_PANCHAYAT_ID)
            prefs.remove(KEY_SESSION_PANCHAYAT_NAME)
            prefs.remove(KEY_SESSION_DISPLAY_NAME)
            prefs.remove(KEY_SESSION_EMAIL)
            prefs.remove(KEY_SESSION_PHONE)
            prefs.remove(KEY_SESSION_VERIFICATION)
            prefs.remove(KEY_SESSION_ACCOUNT_STATUS)
            prefs.remove(KEY_SESSION_IS_DEMO)
            prefs.remove(KEY_SESSION_LINKED_RESOLVER)
            prefs.remove(KEY_SESSION_ORG_NAME)
            prefs.remove(KEY_SESSION_LOGIN_TS)
            prefs.remove(KEY_SESSION_EXPIRES_TS)
        }
    }
}
