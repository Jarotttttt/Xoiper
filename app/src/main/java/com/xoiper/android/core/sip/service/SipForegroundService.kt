package com.xoiper.android.core.sip.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import com.xoiper.android.core.data.repository.AccountPreferencesRepository
import com.xoiper.android.core.data.repository.CallHistoryRepository
import com.xoiper.android.core.database.XoiperDatabase
import com.xoiper.android.core.sip.SipManager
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

class SipForegroundService : Service() {

    private val binder = LocalBinder()
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    lateinit var sipManager: SipManager
        private set

    private lateinit var notificationHelper: CallNotificationHelper
    private lateinit var proximityManager: ProximitySensorManager
    private lateinit var accountPreferencesRepository: AccountPreferencesRepository

    private var iterateJob: Job? = null
    private var networkCallback: android.net.ConnectivityManager.NetworkCallback? = null

    inner class LocalBinder : Binder() {
        fun getService(): SipForegroundService = this@SipForegroundService
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        notificationHelper = CallNotificationHelper(this)
        proximityManager = ProximitySensorManager(this)

        val database = XoiperDatabase.getInstance(this)
        val historyRepo = CallHistoryRepository(database.callDao())
        accountPreferencesRepository = AccountPreferencesRepository(this)

        sipManager = SipManager(this, historyRepo, scope)
        _sipManagerFlow.value = sipManager

        startForegroundService()
        observeRegistrationState()
        observeActiveCall()
        startLinphoneIterator()
        observeSavedAccount()
        registerNetworkCallback()
    }

    private fun registerNetworkCallback() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                sipManager.onNetworkChanged(isReachable = true)
            }
            override fun onLost(network: android.net.Network) {
                sipManager.onNetworkChanged(isReachable = false)
            }
        }
        networkCallback = callback
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (e: Exception) {
            Log.e("SipForegroundService", "Error registering network callback", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundService()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    private fun startForegroundService() {
        val notification = notificationHelper.buildServiceNotification("Connecting...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                CallNotificationHelper.SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
            )
        } else {
            startForeground(CallNotificationHelper.SERVICE_NOTIFICATION_ID, notification)
        }
    }

    private fun observeRegistrationState() {
        scope.launch {
            sipManager.registrationState.collect { status ->
                _registrationStatusFlow.value = status
                val notification = notificationHelper.buildServiceNotification(status.displayLabel)
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                notificationManager.notify(CallNotificationHelper.SERVICE_NOTIFICATION_ID, notification)
            }
        }
    }

    private fun observeActiveCall() {
        scope.launch {
            sipManager.activeCall.collect { callInfo ->
                if (callInfo == null) {
                    notificationHelper.cancelIncomingCallNotification()
                    proximityManager.release()
                    return@collect
                }

                when (callInfo.state) {
                    CallSessionState.IncomingReceived -> {
                        notificationHelper.showIncomingCallNotification(
                            callInfo.remoteNumber,
                            callInfo.remoteDisplayName
                        )
                        launchIncomingCallUi(callInfo.remoteNumber, callInfo.remoteDisplayName)
                    }
                    CallSessionState.Connected,
                    CallSessionState.OutgoingInit,
                    CallSessionState.OutgoingRinging -> {
                        notificationHelper.cancelIncomingCallNotification()
                        if (callInfo.audioRoute == AudioRoute.Earpiece) {
                            proximityManager.acquire()
                        } else {
                            proximityManager.release()
                        }
                    }
                    CallSessionState.Ending, CallSessionState.Released, CallSessionState.Error -> {
                        notificationHelper.cancelIncomingCallNotification()
                        proximityManager.release()
                    }
                    else -> {}
                }
            }
        }
    }

    private fun launchIncomingCallUi(remoteNumber: String, remoteName: String?) {
        try {
            val intent = Intent(this, com.xoiper.android.ui.incoming.IncomingCallActivity::class.java).apply {
                putExtra("EXTRA_REMOTE_NUMBER", remoteNumber)
                putExtra("EXTRA_REMOTE_NAME", remoteName)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                )
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.w("SipForegroundService", "Direct launch of IncomingCallActivity blocked; relying on full-screen notification", e)
        }
    }

    private fun observeSavedAccount() {
        scope.launch {
            accountPreferencesRepository.accountConfigFlow.collect { config ->
                if (config.isValid()) {
                    sipManager.registerAccount(config)
                }
            }
        }
    }

    private fun startLinphoneIterator() {
        iterateJob?.cancel()
        iterateJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                delay(20)
                sipManager.iterateCore()
            }
        }
    }

    override fun onDestroy() {
        iterateJob?.cancel()
        networkCallback?.let {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            cm?.unregisterNetworkCallback(it)
        }
        proximityManager.release()
        sipManager.destroy()
        _sipManagerFlow.value = null
        instance = null
        super.onDestroy()
    }

    companion object {
        private val _sipManagerFlow = MutableStateFlow<SipManager?>(null)
        val sipManagerFlow: StateFlow<SipManager?> = _sipManagerFlow.asStateFlow()

        private val _registrationStatusFlow = MutableStateFlow<RegistrationStatus>(RegistrationStatus.Unregistered)
        val registrationStatusFlow: StateFlow<RegistrationStatus> = _registrationStatusFlow.asStateFlow()

        var instance: SipForegroundService? = null
            private set

        fun getSipManager(): SipManager? = instance?.sipManager ?: _sipManagerFlow.value

        fun start(context: Context) {
            val intent = Intent(context, SipForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
