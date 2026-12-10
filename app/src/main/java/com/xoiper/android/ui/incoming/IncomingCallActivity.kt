package com.xoiper.android.ui.incoming

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.xoiper.android.MainActivity
import com.xoiper.android.core.designsystem.NeoTheme
import com.xoiper.android.core.sip.model.CallSessionState
import com.xoiper.android.core.sip.service.SipForegroundService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

class IncomingCallActivity : ComponentActivity() {

    private var hasHandledAction = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupLockscreenFlags()

        if (handleActionIntent(intent)) return

        val remoteNumber = intent.getStringExtra("EXTRA_REMOTE_NUMBER") ?: "Unknown"
        val remoteName = intent.getStringExtra("EXTRA_REMOTE_NAME")

        observeCallCancellation()

        setContent {
            NeoTheme {
                IncomingCallScreen(
                    remoteNumber = remoteNumber,
                    remoteName = remoteName,
                    onAnswer = { handleAnswer() },
                    onDecline = { handleDecline() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleActionIntent(intent)
    }

    private fun handleActionIntent(intent: Intent?): Boolean {
        return when (intent?.action) {
            "ACTION_ANSWER_CALL" -> {
                handleAnswer()
                true
            }
            "ACTION_DECLINE_CALL" -> {
                handleDecline()
                true
            }
            else -> false
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeCallCancellation() {
        lifecycleScope.launch {
            SipForegroundService.sipManagerFlow
                .filterNotNull()
                .flatMapLatest { it.activeCall }
                .collect { callInfo ->
                    if (!hasHandledAction && (callInfo == null || callInfo.state != CallSessionState.IncomingReceived)) {
                        finish()
                    }
                }
        }
    }

    private fun handleAnswer() {
        if (hasHandledAction) return
        hasHandledAction = true
        SipForegroundService.getSipManager()?.answerCall()
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAVIGATE_TO", "incall")
        }
        startActivity(mainIntent)
        finish()
    }

    private fun handleDecline() {
        if (hasHandledAction) return
        hasHandledAction = true
        SipForegroundService.getSipManager()?.hangupCall()
        finish()
    }

    private fun setupLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}
