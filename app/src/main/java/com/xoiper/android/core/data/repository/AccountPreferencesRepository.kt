package com.xoiper.android.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.xoiper.android.core.data.model.SipAccountConfig
import com.xoiper.android.core.data.model.SipTransport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "xoiper_settings")

class AccountPreferencesRepository(private val context: Context) {

    private object PreferencesKeys {
        val DOMAIN = stringPreferencesKey("sip_domain")
        val PORT = intPreferencesKey("sip_port")
        val USERNAME = stringPreferencesKey("sip_username")
        val PASSWORD = stringPreferencesKey("sip_password")
        val AUTH_USERNAME = stringPreferencesKey("sip_auth_username")
        val TRANSPORT = stringPreferencesKey("sip_transport")
    }

    val accountConfigFlow: Flow<SipAccountConfig> = context.dataStore.data.map { preferences ->
        val domain = preferences[PreferencesKeys.DOMAIN] ?: ""
        val port = preferences[PreferencesKeys.PORT] ?: 5060
        val username = preferences[PreferencesKeys.USERNAME] ?: ""
        val password = preferences[PreferencesKeys.PASSWORD] ?: ""
        val authUsername = preferences[PreferencesKeys.AUTH_USERNAME] ?: ""
        val transportName = preferences[PreferencesKeys.TRANSPORT] ?: SipTransport.UDP.name
        val transport = runCatching { SipTransport.valueOf(transportName) }.getOrDefault(SipTransport.UDP)

        SipAccountConfig(
            domain = domain,
            port = port,
            username = username,
            password = password,
            authUsername = authUsername,
            transport = transport
        )
    }

    suspend fun saveAccountConfig(config: SipAccountConfig) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DOMAIN] = config.domain
            preferences[PreferencesKeys.PORT] = config.port
            preferences[PreferencesKeys.USERNAME] = config.username
            preferences[PreferencesKeys.PASSWORD] = config.password
            preferences[PreferencesKeys.AUTH_USERNAME] = config.authUsername
            preferences[PreferencesKeys.TRANSPORT] = config.transport.name
        }
    }

    suspend fun clearAccountConfig() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
