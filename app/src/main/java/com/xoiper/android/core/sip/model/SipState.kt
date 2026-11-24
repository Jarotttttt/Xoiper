package com.xoiper.android.core.sip.model

sealed class RegistrationStatus(val displayLabel: String) {
    object Unregistered : RegistrationStatus("● OFFLINE")
    data class Progress(val account: String) : RegistrationStatus("● CONNECTING...")
    data class Ok(val account: String) : RegistrationStatus("● $account")
    data class Failed(val reason: String) : RegistrationStatus(
        if (reason.isNotBlank()) "● FAILED: $reason" else "● FAILED"
    )

    val isRegistered: Boolean
        get() = this is Ok
}

enum class CallSessionState {
    Idle,
    OutgoingInit,
    OutgoingRinging,
    IncomingReceived,
    Connected,
    Paused,
    Ending,
    Released,
    Error
}

enum class AudioRoute {
    Earpiece,
    Speakerphone,
    Bluetooth
}

data class ActiveCallInfo(
    val remoteNumber: String,
    val remoteDisplayName: String? = null,
    val state: CallSessionState = CallSessionState.Idle,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isHeld: Boolean = false,
    val durationSeconds: Long = 0,
    val audioRoute: AudioRoute = AudioRoute.Earpiece
)
