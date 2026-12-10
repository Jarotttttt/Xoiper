package com.xoiper.android.ui.incall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xoiper.android.core.sip.SipManager
import com.xoiper.android.core.sip.audio.DtmfTonePlayer
import com.xoiper.android.core.sip.model.CallSessionState
import com.xoiper.android.core.sip.service.SipForegroundService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class InCallUiState(
    val remoteNumber: String = "",
    val remoteName: String? = null,
    val callState: CallSessionState = CallSessionState.Idle,
    val durationSeconds: Long = 0,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isHeld: Boolean = false,
    val isKeypadVisible: Boolean = false,
    val isTransferDialogVisible: Boolean = false
) {
    val formattedDuration: String
        get() = formatDuration(durationSeconds)

    companion object {
        fun formatDuration(seconds: Long): String {
            val minutes = seconds / 60
            val remSecs = seconds % 60
            return String.format(Locale.US, "%02d:%02d", minutes, remSecs)
        }
    }
}

class InCallViewModel : ViewModel() {

    private val sipManager: SipManager?
        get() = SipForegroundService.getSipManager()

    private val _uiState = MutableStateFlow(InCallUiState())
    val uiState: StateFlow<InCallUiState> = _uiState.asStateFlow()

    init {
        observeActiveCall()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeActiveCall() {
        viewModelScope.launch {
            var hasSeenActiveCall = false
            SipForegroundService.sipManagerFlow
                .filterNotNull()
                .flatMapLatest { it.activeCall }
                .collect { callInfo ->
                    if (callInfo != null) {
                        hasSeenActiveCall = true
                        _uiState.update {
                            it.copy(
                                remoteNumber = callInfo.remoteNumber,
                                remoteName = callInfo.remoteDisplayName,
                                callState = callInfo.state,
                                durationSeconds = callInfo.durationSeconds,
                                isMuted = callInfo.isMuted,
                                isSpeakerOn = callInfo.isSpeakerOn,
                                isHeld = callInfo.isHeld
                            )
                        }
                    } else if (hasSeenActiveCall) {
                        _uiState.update {
                            it.copy(
                                callState = CallSessionState.Released,
                                durationSeconds = 0,
                                isHeld = false,
                                isKeypadVisible = false,
                                isTransferDialogVisible = false
                            )
                        }
                    } else {
                        // Safety fallback if the call already ended before this screen subscribed
                        delay(800)
                        if (sipManager?.activeCall?.value == null) {
                            _uiState.update {
                                it.copy(
                                    callState = CallSessionState.Released,
                                    durationSeconds = 0
                                )
                            }
                        }
                    }
                }
        }
    }

    fun toggleMute() {
        val currentMuted = _uiState.value.isMuted
        sipManager?.toggleMute(!currentMuted)
    }

    fun toggleSpeaker() {
        val currentSpeaker = _uiState.value.isSpeakerOn
        sipManager?.toggleSpeaker(!currentSpeaker)
    }

    fun toggleHold() {
        val currentHeld = _uiState.value.isHeld
        sipManager?.toggleHold(!currentHeld)
    }

    fun sendDtmf(digit: Char) {
        DtmfTonePlayer.shared.playTone(digit)
        sipManager?.sendDtmf(digit)
    }

    fun showTransferDialog(visible: Boolean) {
        _uiState.update { it.copy(isTransferDialogVisible = visible) }
    }

    fun transferCall(targetNumber: String) {
        if (targetNumber.isBlank()) return
        sipManager?.transferCall(targetNumber.trim())
        showTransferDialog(false)
    }

    fun toggleKeypad(visible: Boolean = !_uiState.value.isKeypadVisible) {
        _uiState.update { it.copy(isKeypadVisible = visible) }
    }

    fun answerCall() {
        sipManager?.answerCall()
    }

    fun endCall() {
        sipManager?.hangupCall()
    }
}
