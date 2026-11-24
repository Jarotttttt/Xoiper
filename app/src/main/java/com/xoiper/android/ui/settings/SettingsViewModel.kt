package com.xoiper.android.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xoiper.android.core.data.model.SipAccountConfig
import com.xoiper.android.core.data.model.SipTransport
import com.xoiper.android.core.data.repository.AccountPreferencesRepository
import com.xoiper.android.core.sip.model.RegistrationStatus
import com.xoiper.android.core.sip.service.SipForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val domain: String = "",
    val portText: String = "5060",
    val username: String = "",
    val password: String = "",
    val authUsername: String = "",
    val transport: SipTransport = SipTransport.UDP,
    val registrationText: String = "● OFFLINE",
    val isRegistered: Boolean = false,
    val saveSuccessMessage: String? = null,
    val errorMessage: String? = null
) {
    fun toConfig(): SipAccountConfig? {
        val port = portText.toIntOrNull() ?: return null
        return SipAccountConfig(
            domain = domain.trim(),
            port = port,
            username = username.trim(),
            password = password,
            authUsername = authUsername.trim(),
            transport = transport
        )
    }
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AccountPreferencesRepository(application)

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSavedSettings()
        observeRegistrationStatus()
    }

    private fun loadSavedSettings() {
        viewModelScope.launch {
            repository.accountConfigFlow.collect { config ->
                _uiState.update {
                    it.copy(
                        domain = config.domain,
                        portText = config.port.toString(),
                        username = config.username,
                        password = config.password,
                        authUsername = config.authUsername,
                        transport = config.transport
                    )
                }
            }
        }
    }

    private fun observeRegistrationStatus() {
        viewModelScope.launch {
            SipForegroundService.registrationStatusFlow.collect { status ->
                _uiState.update {
                    it.copy(
                        registrationText = status.displayLabel,
                        isRegistered = status is RegistrationStatus.Ok
                    )
                }
            }
        }
    }

    fun onDomainChanged(value: String) = _uiState.update { it.copy(domain = value.replace(',', '.'), errorMessage = null) }
    fun onPortChanged(value: String) = _uiState.update { it.copy(portText = value, errorMessage = null) }
    fun onUsernameChanged(value: String) = _uiState.update { it.copy(username = value, errorMessage = null) }
    fun onPasswordChanged(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun onAuthUsernameChanged(value: String) = _uiState.update { it.copy(authUsername = value) }
    fun onTransportChanged(transport: SipTransport) = _uiState.update { it.copy(transport = transport) }

    fun saveAndConnect() {
        val config = _uiState.value.toConfig()
        if (config == null || !config.isValid()) {
            _uiState.update { it.copy(errorMessage = "Please enter valid Domain, Extension/Username, and Port (1-65535)") }
            return
        }

        viewModelScope.launch {
            repository.saveAccountConfig(config)
            SipForegroundService.getSipManager()?.registerAccount(config)
            _uiState.update { it.copy(saveSuccessMessage = "Account saved! Connecting...", errorMessage = null) }
        }
    }

    fun clearAccount() {
        viewModelScope.launch {
            repository.clearAccountConfig()
            SipForegroundService.getSipManager()?.unregisterAccount()
            _uiState.update {
                SettingsUiState()
            }
        }
    }
}
