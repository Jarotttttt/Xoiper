package com.xoiper.android.ui.incoming

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.xoiper.android.MainActivity
import com.xoiper.android.core.designsystem.NeoTheme
import com.xoiper.android.core.sip.service.SipForegroundService

class IncomingCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupLockscreenFlags()

        val remoteNumber = intent.getStringExtra("EXTRA_REMOTE_NUMBER") ?: "Unknown"
        val remoteName = intent.getStringExtra("EXTRA_REMOTE_NAME")

        if (intent.action == "ACTION_ANSWER_CALL") {
            handleAnswer()
            return
        } else if (intent.action == "ACTION_DECLINE_CALL") {
            handleDecline()
            return
        }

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

    private fun handleAnswer() {
        SipForegroundService.instance?.sipManager?.answerCall()
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAVIGATE_TO", "incall")
        }
        startActivity(mainIntent)
        finish()
    }

    private fun handleDecline() {
        SipForegroundService.instance?.sipManager?.hangupCall()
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
