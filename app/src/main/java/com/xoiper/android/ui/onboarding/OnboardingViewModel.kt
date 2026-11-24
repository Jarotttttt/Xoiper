package com.xoiper.android.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xoiper.android.core.data.model.SipAccountConfig
import com.xoiper.android.core.data.model.SipTransport
import com.xoiper.android.core.data.repository.AccountPreferencesRepository
import com.xoiper.android.core.sip.TransportDetectionState
import com.xoiper.android.core.sip.TransportDetector
import com.xoiper.android.core.sip.service.SipForegroundService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SetupPhase {
    INPUT,
    DETECTING,
    RESULT
}

data class OnboardingUiState(
    val phase: SetupPhase = SetupPhase.INPUT,
    val domain: String = "",
    val portText: String = "5060",
    val username: String = "",
    val password: String = "",
    val authUsername: String = "",
    val udpStatus: TransportDetectionState = TransportDetectionState.PENDING,
    val tcpStatus: TransportDetectionState = TransportDetectionState.PENDING,
    val tlsStatus: TransportDetectionState = TransportDetectionState.PENDING,
    val selectedTransport: SipTransport = SipTransport.UDP,
    val errorMessage: String? = null,
    val isDetecting: Boolean = false
) {
    fun toConfig(): SipAccountConfig? {
        val port = portText.toIntOrNull() ?: 5060
        val cleanDomain = domain.replace(',', '.').trim()
        val cleanUsername = username.trim()
        if (cleanDomain.isEmpty() || cleanUsername.isEmpty()) return null
        return SipAccountConfig(
            domain = cleanDomain,
            port = port,
            username = cleanUsername,
            password = password,
            authUsername = authUsername.trim(),
            transport = selectedTransport
        )
    }
}

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AccountPreferencesRepository(application)

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onUsernameChanged(value: String) = _uiState.update { it.copy(username = value, errorMessage = null) }
    fun onPasswordChanged(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun onDomainChanged(value: String) = _uiState.update { it.copy(domain = value.replace(',', '.'), errorMessage = null) }
    fun onPortChanged(value: String) = _uiState.update { it.copy(portText = value, errorMessage = null) }
    fun onAuthUsernameChanged(value: String) = _uiState.update { it.copy(authUsername = value) }
    fun onTransportSelected(transport: SipTransport) = _uiState.update { it.copy(selectedTransport = transport) }

    fun startAutoDetection() {
        val domain = _uiState.value.domain.trim()
        val username = _uiState.value.username.trim()
        val port = _uiState.value.portText.toIntOrNull() ?: 5060

        if (domain.isEmpty() || username.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter Domain and Username / Extension") }
            return
        }

        _uiState.update {
            it.copy(
                phase = SetupPhase.DETECTING,
                isDetecting = true,
                errorMessage = null,
                udpStatus = TransportDetectionState.TESTING,
                tcpStatus = TransportDetectionState.PENDING,
                tlsStatus = TransportDetectionState.PENDING
            )
        }

        viewModelScope.launch {
            // Test 1: UDP Probe
            val udpOk = TransportDetector.probeUdp(domain, port, username)
            _uiState.update {
                it.copy(
                    udpStatus = if (udpOk) TransportDetectionState.FOUND else TransportDetectionState.NOT_FOUND,
                    tcpStatus = TransportDetectionState.TESTING
                )
            }
            delay(400)

            // Test 2: TCP Probe
            val tcpOk = TransportDetector.probeTcp(domain, port)
            _uiState.update {
                it.copy(
                    tcpStatus = if (tcpOk) TransportDetectionState.FOUND else TransportDetectionState.NOT_FOUND,
                    tlsStatus = TransportDetectionState.TESTING
                )
            }
            delay(400)

            // Test 3: TLS Probe
            val tlsOk = TransportDetector.probeTls(domain, 5061)
            _uiState.update {
                it.copy(
                    tlsStatus = if (tlsOk) TransportDetectionState.FOUND else TransportDetectionState.NOT_FOUND
                )
            }

            // Determine best transport like Zoiper: UDP preferred if found, else TCP, else TLS, or default UDP
            val bestTransport = when {
                udpOk -> SipTransport.UDP
                tcpOk -> SipTransport.TCP
                tlsOk -> SipTransport.TLS
                else -> SipTransport.UDP // Default fallback for local PBX/SIP
            }

            _uiState.update {
                it.copy(
                    phase = SetupPhase.RESULT,
                    isDetecting = false,
                    selectedTransport = bestTransport
                )
            }
        }
    }

    fun backToInput() {
        _uiState.update { it.copy(phase = SetupPhase.INPUT, errorMessage = null) }
    }

    fun finishSetup(onSuccess: () -> Unit) {
        val config = _uiState.value.toConfig()
        if (config == null || !config.isValid()) {
            _uiState.update { it.copy(errorMessage = "Invalid configuration details") }
            return
        }

        viewModelScope.launch {
            repository.saveAccountConfig(config)
            SipForegroundService.getSipManager()?.registerAccount(config)
            onSuccess()
        }
    }
}
