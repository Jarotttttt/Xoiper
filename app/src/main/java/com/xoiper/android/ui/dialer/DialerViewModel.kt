package com.xoiper.android.ui.dialer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xoiper.android.core.sip.SipManager
import com.xoiper.android.core.sip.audio.DtmfTonePlayer
import com.xoiper.android.core.sip.model.RegistrationStatus
import com.xoiper.android.core.sip.service.SipForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DialerUiState(
    val inputNumber: String = "",
    val registrationText: String = "OFFLINE",
    val isRegistered: Boolean = false
)

class DialerViewModel : ViewModel() {

    private val sipManager: SipManager?
        get() = SipForegroundService.getSipManager()

    private val _uiState = MutableStateFlow(DialerUiState())
    val uiState: StateFlow<DialerUiState> = _uiState.asStateFlow()

    init {
        observeSipRegistration()
    }

    private fun observeSipRegistration() {
        viewModelScope.launch {
            SipForegroundService.registrationStatusFlow.collect { status ->
                _uiState.update { current ->
                    current.copy(
                        registrationText = status.displayLabel,
                        isRegistered = status is RegistrationStatus.Ok
                    )
                }
            }
        }
    }

    fun onDigitPressed(digit: Char) {
        DtmfTonePlayer.shared.playTone(digit)
        sipManager?.sendDtmf(digit)
        _uiState.update { it.copy(inputNumber = it.inputNumber + digit) }
    }

    fun onZeroLongPressed() {
        DtmfTonePlayer.shared.playTone('0')
        _uiState.update { it.copy(inputNumber = it.inputNumber + "+") }
    }

    fun onBackspacePressed() {
        _uiState.update {
            if (it.inputNumber.isNotEmpty()) {
                it.copy(inputNumber = it.inputNumber.dropLast(1))
            } else {
                it
            }
        }
    }

    fun onClearPressed() {
        _uiState.update { it.copy(inputNumber = "") }
    }

    fun onNumberChanged(newNumber: String) {
        _uiState.update { it.copy(inputNumber = newNumber) }
    }

    fun onCallPressed(destination: String = _uiState.value.inputNumber) {
        if (destination.isBlank()) return
        sipManager?.makeCall(destination.trim())
    }
}
