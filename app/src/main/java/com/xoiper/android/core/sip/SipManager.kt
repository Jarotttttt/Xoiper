package com.xoiper.android.core.sip

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.util.Log
import com.xoiper.android.core.data.model.SipAccountConfig
import com.xoiper.android.core.data.model.SipTransport
import com.xoiper.android.core.data.repository.CallHistoryRepository
import com.xoiper.android.core.database.CallType
import com.xoiper.android.core.sip.audio.DtmfTonePlayer
import com.xoiper.android.core.sip.model.ActiveCallInfo
import com.xoiper.android.core.sip.model.AudioRoute
import com.xoiper.android.core.sip.model.CallSessionState
import com.xoiper.android.core.sip.model.RegistrationStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.linphone.core.Account
import org.linphone.core.AccountListener
import org.linphone.core.AccountParams
import org.linphone.core.Address
import org.linphone.core.AuthInfo
import org.linphone.core.Call
import org.linphone.core.CallParams
import org.linphone.core.Core
import org.linphone.core.CoreListenerStub
import org.linphone.core.Factory
import org.linphone.core.ProxyConfig
import org.linphone.core.RegistrationState
import org.linphone.core.TransportType

class SipManager(
    private val context: Context,
    private val callHistoryRepository: CallHistoryRepository? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + Job())
) {
    private val tag = "SipManager"
    private var core: Core? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _registrationState = MutableStateFlow<RegistrationStatus>(RegistrationStatus.Unregistered)
    val registrationState: StateFlow<RegistrationStatus> = _registrationState.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallInfo?>(null)
    val activeCall: StateFlow<ActiveCallInfo?> = _activeCall.asStateFlow()

    private var currentCall: Call? = null
    private var durationTimerJob: Job? = null
    private var callDurationSeconds: Long = 0
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasLoggedCall = false
    private var currentRemoteNumber: String = ""
    private var currentRemoteDisplayName: String? = null
    private var currentCallDir: Call.Dir? = null

    init {
        initLinphoneCore()
    }

    private val coreListener = object : CoreListenerStub() {
        override fun onAccountRegistrationStateChanged(
            core: Core,
            account: Account,
            state: RegistrationState,
            message: String
        ) {
            val username = account.params.identityAddress?.username ?: "account"
            val domain = account.params.identityAddress?.domain ?: ""
            val accountLabel = "$username@$domain"

            Log.i(tag, "SIP Account Registration State: $state ($message)")
            updateRegistrationStatus(state, accountLabel, message)
        }

        override fun onRegistrationStateChanged(
            core: Core,
            proxyConfig: ProxyConfig,
            state: RegistrationState,
            message: String
        ) {
            val username = proxyConfig.identityAddress?.username ?: "account"
            val domain = proxyConfig.identityAddress?.domain ?: ""
            val accountLabel = "$username@$domain"

            Log.i(tag, "SIP Proxy Registration State: $state ($message)")
            updateRegistrationStatus(state, accountLabel, message)
        }

        override fun onCallStateChanged(
            core: Core,
            call: Call,
            state: Call.State,
            message: String
        ) {
            Log.i(tag, "SIP Call State: $state ($message)")
            handleCallStateChange(call, state)
        }
    }

    private fun updateRegistrationStatus(state: RegistrationState, accountLabel: String, message: String) {
        when (state) {
            RegistrationState.Ok -> {
                _registrationState.value = RegistrationStatus.Ok(accountLabel)
            }
            RegistrationState.Progress, RegistrationState.Refreshing -> {
                _registrationState.value = RegistrationStatus.Progress(accountLabel)
            }
            RegistrationState.Failed -> {
                _registrationState.value = RegistrationStatus.Failed(message)
            }
            RegistrationState.Cleared, RegistrationState.None -> {
                _registrationState.value = RegistrationStatus.Unregistered
            }
            else -> {
                _registrationState.value = RegistrationStatus.Unregistered
            }
        }
    }

    private fun initLinphoneCore() {
        try {
            val factory = Factory.instance()
            factory.setDebugMode(true, "LinphoneCore")
            core = factory.createCore(null, null, context)

            core?.let { c ->
                val transports = c.transports
                transports.udpPort = -1
                transports.tcpPort = -1
                transports.tlsPort = -1
                c.transports = transports
                c.isNetworkReachable = true
                c.isIpv6Enabled = false
            }

            core?.addListener(coreListener)
            core?.start()
        } catch (e: Exception) {
            Log.e(tag, "Error initializing Linphone Core", e)
        }
    }

    fun registerAccount(config: SipAccountConfig) {
        val coreInstance = core ?: return
        if (!config.isValid()) {
            _registrationState.value = RegistrationStatus.Failed("Invalid configuration")
            return
        }

        try {
            val cleanDomain = config.domain.replace(',', '.').trim()
            val cleanUsername = config.username.trim()
            val cleanAuthUsername = config.authUsername.trim()

            _registrationState.value = RegistrationStatus.Progress("$cleanUsername@$cleanDomain")
            val factory = Factory.instance()

            // Ensure transports listening ports are enabled before registering
            val currentTransports = coreInstance.transports
            currentTransports.udpPort = -1
            currentTransports.tcpPort = -1
            currentTransports.tlsPort = -1
            coreInstance.transports = currentTransports
            coreInstance.isNetworkReachable = true

            coreInstance.clearAccounts()
            coreInstance.clearAllAuthInfo()

            val authInfo: AuthInfo = factory.createAuthInfo(
                cleanUsername,
                if (cleanAuthUsername.isNotBlank()) cleanAuthUsername else null,
                config.password,
                null,
                null,
                cleanDomain
            )
            coreInstance.addAuthInfo(authInfo)

            val accountParams: AccountParams = coreInstance.createAccountParams()
            val identityAddress: Address = factory.createAddress("sip:$cleanUsername@$cleanDomain")
                ?: throw IllegalArgumentException("Invalid SIP identity address")
            accountParams.identityAddress = identityAddress

            val transportType = when (config.transport) {
                SipTransport.UDP -> TransportType.Udp
                SipTransport.TCP -> TransportType.Tcp
                SipTransport.TLS -> TransportType.Tls
            }
            val transportParam = when (config.transport) {
                SipTransport.UDP -> "udp"
                SipTransport.TCP -> "tcp"
                SipTransport.TLS -> "tls"
            }

            val serverAddress: Address = factory.createAddress("sip:$cleanDomain:${config.port};transport=$transportParam")
                ?: throw IllegalArgumentException("Invalid server address")
            serverAddress.transport = transportType
            accountParams.serverAddress = serverAddress
            accountParams.transport = transportType
            accountParams.isRegisterEnabled = true
            accountParams.expires = 300
            accountParams.isPublishEnabled = false
            accountParams.isOutboundProxyEnabled = false

            val account: Account = coreInstance.createAccount(accountParams)
            account.addListener(object : AccountListener {
                override fun onRegistrationStateChanged(
                    account: Account,
                    state: RegistrationState,
                    message: String
                ) {
                    val username = account.params.identityAddress?.username ?: "account"
                    val domain = account.params.identityAddress?.domain ?: ""
                    Log.i(tag, "AccountListener onRegistrationStateChanged: $state ($message)")
                    updateRegistrationStatus(state, "$username@$domain", message)
                }
            })
            coreInstance.addAccount(account)
            coreInstance.defaultAccount = account
            account.refreshRegister()
            coreInstance.iterate()
        } catch (e: Exception) {
            Log.e(tag, "Error registering account", e)
            _registrationState.value = RegistrationStatus.Failed(e.message ?: "Registration error")
        }
    }

    fun unregisterAccount() {
        val coreInstance = core ?: return
        coreInstance.clearAccounts()
        coreInstance.clearAllAuthInfo()
        _registrationState.value = RegistrationStatus.Unregistered
    }

    fun makeCall(destination: String) {
        val coreInstance = core ?: return
        val currentAccount = coreInstance.defaultAccount
        val domain = currentAccount?.params?.identityAddress?.domain ?: ""

        val sipUri = if (destination.contains("@")) {
            if (destination.startsWith("sip:")) destination else "sip:$destination"
        } else {
            "sip:$destination@$domain"
        }

        val remoteAddress = coreInstance.interpretUrl(sipUri, false)
        if (remoteAddress == null) {
            Log.e(tag, "Invalid destination address: $destination")
            return
        }

        hasLoggedCall = false
        currentRemoteNumber = destination
        currentRemoteDisplayName = null
        currentCallDir = Call.Dir.Outgoing

        requestAudioFocus()
        _activeCall.value = ActiveCallInfo(
            remoteNumber = destination,
            state = CallSessionState.OutgoingInit
        )
        val call = coreInstance.inviteAddress(remoteAddress)
        currentCall = call
        coreInstance.iterate()
    }

    fun answerCall() {
        val call = currentCall ?: return
        call.accept()
        requestAudioFocus()
    }

    fun hangupCall() {
        val duration = callDurationSeconds
        logCallRecord(currentCall, duration)
        try {
            currentCall?.terminate()
        } catch (e: Exception) {
            Log.e(tag, "Error terminating call", e)
        }
        currentCall = null
        stopDurationTimer()
        releaseAudioFocus()
        _activeCall.value = null
    }

    private fun logCallRecord(call: Call?, duration: Long) {
        if (hasLoggedCall) return
        hasLoggedCall = true

        val number = when {
            currentRemoteNumber.isNotBlank() && currentRemoteNumber != "Unknown" -> currentRemoteNumber
            !call?.remoteAddress?.username.isNullOrBlank() -> call!!.remoteAddress!!.username!!
            !_activeCall.value?.remoteNumber.isNullOrBlank() -> _activeCall.value!!.remoteNumber
            else -> "Unknown"
        }
        val name = currentRemoteDisplayName
            ?: call?.remoteAddress?.displayName
            ?: _activeCall.value?.remoteDisplayName

        val dir = call?.dir ?: currentCallDir ?: Call.Dir.Outgoing
        val callType = when {
            dir == Call.Dir.Outgoing -> CallType.OUTGOING
            duration > 0 -> CallType.INCOMING
            else -> CallType.MISSED
        }

        Log.i(tag, "Logging call to history: number=$number, name=$name, type=$callType, duration=$duration")
        scope.launch {
            try {
                callHistoryRepository?.logCall(
                    remoteNumber = number,
                    remoteName = name,
                    durationSeconds = duration,
                    type = callType
                )
            } catch (e: Exception) {
                Log.e(tag, "Error saving call history", e)
            }
        }
    }

    fun toggleMute(muted: Boolean) {
        core?.isMicEnabled = !muted
        _activeCall.value = _activeCall.value?.copy(isMuted = muted)
    }

    fun toggleSpeaker(speakerOn: Boolean) {
        audioManager.isSpeakerphoneOn = speakerOn
        val newRoute = if (speakerOn) AudioRoute.Speakerphone else AudioRoute.Earpiece
        _activeCall.value = _activeCall.value?.copy(isSpeakerOn = speakerOn, audioRoute = newRoute)
    }

    fun toggleHold(hold: Boolean) {
        val call = currentCall ?: return
        if (hold) {
            call.pause()
        } else {
            call.resume()
        }
        _activeCall.value = _activeCall.value?.copy(isHeld = hold)
    }

    fun sendDtmf(char: Char) {
        currentCall?.sendDtmf(char)
    }

    fun transferCall(targetNumber: String) {
        val call = currentCall ?: return
        val coreInstance = core ?: return
        val domain = coreInstance.defaultAccount?.params?.identityAddress?.domain ?: ""
        val targetUri = if (targetNumber.contains("@")) {
            if (targetNumber.startsWith("sip:")) targetNumber else "sip:$targetNumber"
        } else {
            "sip:$targetNumber@$domain"
        }

        val targetAddress = coreInstance.interpretUrl(targetUri, false)
        if (targetAddress != null) {
            call.transferTo(targetAddress)
        }
    }

    private fun handleCallStateChange(call: Call, state: Call.State) {
        val remoteAddress = call.remoteAddress
        val addressUsername = remoteAddress?.username
        val remoteNumber = when {
            !addressUsername.isNullOrBlank() -> addressUsername
            currentRemoteNumber.isNotBlank() && currentRemoteNumber != "Unknown" -> currentRemoteNumber
            !_activeCall.value?.remoteNumber.isNullOrBlank() -> _activeCall.value!!.remoteNumber
            else -> "Unknown"
        }
        val remoteDisplayName = remoteAddress?.displayName ?: currentRemoteDisplayName ?: _activeCall.value?.remoteDisplayName

        when (state) {
            Call.State.IncomingReceived -> {
                if (currentCall != call || _activeCall.value?.state != CallSessionState.IncomingReceived) {
                    hasLoggedCall = false
                    currentRemoteNumber = remoteNumber
                    currentRemoteDisplayName = remoteDisplayName
                    currentCallDir = Call.Dir.Incoming
                    currentCall = call
                    stopDurationTimer()
                    _activeCall.value = ActiveCallInfo(
                        remoteNumber = remoteNumber,
                        remoteDisplayName = remoteDisplayName,
                        state = CallSessionState.IncomingReceived,
                        durationSeconds = 0
                    )
                }
            }
            Call.State.OutgoingInit, Call.State.OutgoingProgress -> {
                currentCall = call
                if (_activeCall.value?.state != CallSessionState.OutgoingInit) {
                    _activeCall.value = ActiveCallInfo(
                        remoteNumber = remoteNumber,
                        remoteDisplayName = remoteDisplayName,
                        state = CallSessionState.OutgoingInit,
                        durationSeconds = 0
                    )
                }
            }
            Call.State.OutgoingRinging, Call.State.OutgoingEarlyMedia -> {
                currentCall = call
                _activeCall.value = (_activeCall.value ?: ActiveCallInfo(
                    remoteNumber = remoteNumber,
                    remoteDisplayName = remoteDisplayName,
                    state = CallSessionState.OutgoingRinging
                )).copy(
                    remoteNumber = remoteNumber,
                    remoteDisplayName = remoteDisplayName,
                    state = CallSessionState.OutgoingRinging
                )
            }
            Call.State.Connected, Call.State.StreamsRunning -> {
                currentCall = call
                _activeCall.value = (_activeCall.value ?: ActiveCallInfo(
                    remoteNumber = remoteNumber,
                    remoteDisplayName = remoteDisplayName,
                    state = CallSessionState.Connected
                )).copy(
                    remoteNumber = remoteNumber,
                    remoteDisplayName = remoteDisplayName,
                    isHeld = false,
                    state = CallSessionState.Connected
                )
                startDurationTimer()
            }
            Call.State.Paused, Call.State.Pausing -> {
                _activeCall.value = _activeCall.value?.copy(isHeld = true, state = CallSessionState.Paused)
            }
            Call.State.Resuming -> {
                _activeCall.value = _activeCall.value?.copy(isHeld = false, state = CallSessionState.Connected)
            }
            Call.State.End, Call.State.Error, Call.State.Released -> {
                finalizeCallEnded(call)
            }
            else -> {}
        }
    }

    private fun finalizeCallEnded(call: Call?) {
        val duration = callDurationSeconds
        if (currentCall != null || _activeCall.value != null) {
            logCallRecord(call, duration)
        }
        currentCall = null
        currentRemoteNumber = ""
        currentRemoteDisplayName = null
        currentCallDir = null
        stopDurationTimer()
        releaseAudioFocus()
        _activeCall.value = null
    }

    private fun startDurationTimer() {
        if (durationTimerJob?.isActive == true) return
        callDurationSeconds = 0
        _activeCall.value = _activeCall.value?.copy(durationSeconds = 0)
        durationTimerJob = scope.launch {
            while (isActive) {
                delay(1000)
                callDurationSeconds++
                _activeCall.value = _activeCall.value?.copy(durationSeconds = callDurationSeconds)
            }
        }
    }

    private fun stopDurationTimer() {
        durationTimerJob?.cancel()
        durationTimerJob = null
        callDurationSeconds = 0
    }

    private fun requestAudioFocus() {
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val playbackAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(playbackAttributes)
                .setOnAudioFocusChangeListener { focusChange ->
                    if (focusChange == AudioManager.AUDIOFOCUS_LOSS || focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                        toggleHold(true)
                    }
                }
                .build()
            audioFocusRequest = focusRequest
            audioManager.requestAudioFocus(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                { focusChange ->
                    if (focusChange == AudioManager.AUDIOFOCUS_LOSS || focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                        toggleHold(true)
                    }
                },
                AudioManager.STREAM_VOICE_CALL,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
        }
    }

    private fun releaseAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
        audioManager.mode = AudioManager.MODE_NORMAL
        audioManager.isSpeakerphoneOn = false
    }

    fun onNetworkChanged(isReachable: Boolean) {
        Log.d(tag, "Network changed: isReachable=$isReachable")
        core?.setNetworkReachable(isReachable)
        if (isReachable) {
            core?.refreshRegisters()
            core?.reloadSoundDevices()
        }
    }

    fun iterateCore() {
        val c = core ?: return
        c.iterate()

        // Sync registration state defensively
        val defaultAcc = c.defaultAccount
        if (defaultAcc != null) {
            val state = defaultAcc.state
            val username = defaultAcc.params.identityAddress?.username ?: "account"
            val domain = defaultAcc.params.identityAddress?.domain ?: ""
            val accountLabel = "$username@$domain"

            if (state == RegistrationState.Ok && _registrationState.value !is RegistrationStatus.Ok) {
                Log.i(tag, "Syncing state from default account: OK ($accountLabel)")
                _registrationState.value = RegistrationStatus.Ok(accountLabel)
            } else if (state == RegistrationState.Failed && _registrationState.value !is RegistrationStatus.Failed) {
                _registrationState.value = RegistrationStatus.Failed("Registration failed")
            }
        }

        // Sync active/incoming call state defensively in case a callback is missed
        val coreCalls = c.calls
        if (coreCalls.isEmpty()) {
            if (currentCall != null || _activeCall.value != null) {
                Log.i(tag, "Core has 0 active calls; cleaning up stale call state")
                finalizeCallEnded(currentCall)
            }
        } else {
            val liveCall = c.currentCall ?: coreCalls.firstOrNull()
            if (liveCall != null) {
                val liveState = liveCall.state
                when (liveState) {
                    Call.State.IncomingReceived -> {
                        if (_activeCall.value?.state != CallSessionState.IncomingReceived) {
                            handleCallStateChange(liveCall, liveState)
                        }
                    }
                    Call.State.OutgoingRinging, Call.State.OutgoingEarlyMedia -> {
                        if (_activeCall.value?.state != CallSessionState.OutgoingRinging) {
                            handleCallStateChange(liveCall, liveState)
                        }
                    }
                    Call.State.Connected, Call.State.StreamsRunning -> {
                        if (_activeCall.value?.state != CallSessionState.Connected) {
                            handleCallStateChange(liveCall, liveState)
                        }
                    }
                    Call.State.End, Call.State.Error, Call.State.Released -> {
                        if (currentCall != null || _activeCall.value != null) {
                            handleCallStateChange(liveCall, liveState)
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    fun destroy() {
        stopDurationTimer()
        DtmfTonePlayer.shared.release()
        core?.stop()
        core = null
    }
}
