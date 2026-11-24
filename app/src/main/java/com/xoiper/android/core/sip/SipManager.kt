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
import org.linphone.core.AccountParams
import org.linphone.core.Address
import org.linphone.core.AuthInfo
import org.linphone.core.Call
import org.linphone.core.CallParams
import org.linphone.core.Core
import org.linphone.core.CoreListenerStub
import org.linphone.core.Factory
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
    private val dtmfTonePlayer = DtmfTonePlayer()

    private val _registrationState = MutableStateFlow<RegistrationStatus>(RegistrationStatus.Unregistered)
    val registrationState: StateFlow<RegistrationStatus> = _registrationState.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallInfo?>(null)
    val activeCall: StateFlow<ActiveCallInfo?> = _activeCall.asStateFlow()

    private var currentCall: Call? = null
    private var durationTimerJob: Job? = null
    private var callDurationSeconds: Long = 0
    private var audioFocusRequest: AudioFocusRequest? = null

    init {
        initLinphoneCore()
    }

    private fun initLinphoneCore() {
        try {
            val factory = Factory.instance()
            factory.setDebugMode(false, "LinphoneCore")
            core = factory.createCore(null, null, context)

            core?.addListener(object : CoreListenerStub() {
                override fun onAccountRegistrationStateChanged(
                    core: Core,
                    account: Account,
                    state: RegistrationState,
                    message: String
                ) {
                    val username = account.params.identityAddress?.username ?: "account"
                    val domain = account.params.identityAddress?.domain ?: ""
                    val accountLabel = "$username@$domain"

                    Log.d(tag, "SIP Registration State: $state ($message)")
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

                override fun onCallStateChanged(
                    core: Core,
                    call: Call,
                    state: Call.State,
                    message: String
                ) {
                    Log.d(tag, "SIP Call State: $state ($message)")
                    handleCallStateChange(call, state)
                }
            })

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
            _registrationState.value = RegistrationStatus.Progress("${config.username}@${config.domain}")
            val factory = Factory.instance()

            coreInstance.clearAccounts()
            coreInstance.clearAllAuthInfo()

            val authInfo: AuthInfo = factory.createAuthInfo(
                config.username,
                if (config.authUsername.isNotBlank()) config.authUsername else null,
                config.password,
                null,
                null,
                config.domain
            )
            coreInstance.addAuthInfo(authInfo)

            val accountParams: AccountParams = coreInstance.createAccountParams()
            val identityAddress: Address = factory.createAddress("sip:${config.username}@${config.domain}")
                ?: throw IllegalArgumentException("Invalid SIP identity address")
            accountParams.identityAddress = identityAddress

            val transportType = when (config.transport) {
                SipTransport.UDP -> TransportType.Udp
                SipTransport.TCP -> TransportType.Tcp
                SipTransport.TLS -> TransportType.Tls
            }

            val serverAddress: Address = factory.createAddress("sip:${config.domain}:${config.port}")
                ?: throw IllegalArgumentException("Invalid server address")
            serverAddress.transport = transportType
            accountParams.serverAddress = serverAddress
            accountParams.isRegisterEnabled = true

            val account: Account = coreInstance.createAccount(accountParams)
            coreInstance.addAccount(account)
            coreInstance.defaultAccount = account
        } catch (e: Exception) {
            Log.e(tag, "Error registering account", e)
            _registrationState.value = RegistrationStatus.Failed(e.message ?: "Registration error")
        }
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

        requestAudioFocus()
        val call = coreInstance.inviteAddress(remoteAddress)
        currentCall = call
    }

    fun answerCall() {
        val call = currentCall ?: return
        call.accept()
        requestAudioFocus()
    }

    fun hangupCall() {
        currentCall?.terminate()
        currentCall = null
        stopDurationTimer()
        releaseAudioFocus()
        _activeCall.value = null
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
        dtmfTonePlayer.playTone(char)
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
        val remoteNumber = remoteAddress?.username ?: "Unknown"
        val remoteDisplayName = remoteAddress?.displayName

        when (state) {
            Call.State.IncomingReceived -> {
                currentCall = call
                _activeCall.value = ActiveCallInfo(
                    remoteNumber = remoteNumber,
                    remoteDisplayName = remoteDisplayName,
                    state = CallSessionState.IncomingReceived
                )
            }
            Call.State.OutgoingInit -> {
                currentCall = call
                _activeCall.value = ActiveCallInfo(
                    remoteNumber = remoteNumber,
                    remoteDisplayName = remoteDisplayName,
                    state = CallSessionState.OutgoingInit
                )
            }
            Call.State.OutgoingRinging -> {
                _activeCall.value = _activeCall.value?.copy(state = CallSessionState.OutgoingRinging)
            }
            Call.State.Connected, Call.State.StreamsRunning -> {
                _activeCall.value = _activeCall.value?.copy(state = CallSessionState.Connected)
                startDurationTimer()
            }
            Call.State.Paused, Call.State.Pausing -> {
                _activeCall.value = _activeCall.value?.copy(isHeld = true, state = CallSessionState.Paused)
            }
            Call.State.Resuming -> {
                _activeCall.value = _activeCall.value?.copy(isHeld = false, state = CallSessionState.Connected)
            }
            Call.State.End, Call.State.Error -> {
                if (currentCall != null) {
                    val callType = when {
                        call.dir == Call.Dir.Outgoing -> CallType.OUTGOING
                        callDurationSeconds > 0 -> CallType.INCOMING
                        else -> CallType.MISSED
                    }

                    val duration = callDurationSeconds
                    scope.launch {
                        callHistoryRepository?.logCall(
                            remoteNumber = remoteNumber,
                            remoteName = remoteDisplayName,
                            durationSeconds = duration,
                            type = callType
                        )
                    }

                    hangupCall()
                }
            }
            Call.State.Released -> {
                currentCall = null
                stopDurationTimer()
                releaseAudioFocus()
                _activeCall.value = null
            }
            else -> {}
        }
    }

    private fun startDurationTimer() {
        stopDurationTimer()
        callDurationSeconds = 0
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
        core?.iterate()
    }

    fun destroy() {
        stopDurationTimer()
        dtmfTonePlayer.release()
        core?.stop()
        core = null
    }
}
