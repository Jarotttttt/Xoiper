package com.xoiper.android.core.sip.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import com.xoiper.android.MainActivity
import com.xoiper.android.R
import com.xoiper.android.ui.incoming.IncomingCallActivity

class CallNotificationHelper(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val vibrator =
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private var ringtone: Ringtone? = null

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                SERVICE_CHANNEL_ID,
                "Xoiper Background Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps SIP connection alive for incoming calls"
                setShowBadge(false)
            }

            val incomingChannel = NotificationChannel(
                INCOMING_CALL_CHANNEL_ID,
                "Xoiper Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for incoming VoIP calls"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                setSound(null, null) // In-app custom ringtone player handles audio
            }

            notificationManager.createNotificationChannel(serviceChannel)
            notificationManager.createNotificationChannel(incomingChannel)
        }
    }

    fun buildServiceNotification(statusText: String): Notification {
        val launchIntent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, SERVICE_CHANNEL_ID)
            .setContentTitle("Xoiper Softphone")
            .setContentText(statusText)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun buildIncomingCallNotification(remoteNumber: String, remoteName: String?): Notification {
        val fullScreenIntent = Intent(context, IncomingCallActivity::class.java).apply {
            putExtra("EXTRA_REMOTE_NUMBER", remoteNumber)
            putExtra("EXTRA_REMOTE_NAME", remoteName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            1,
            fullScreenIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val answerIntent = Intent(context, IncomingCallActivity::class.java).apply {
            action = "ACTION_ANSWER_CALL"
            putExtra("EXTRA_REMOTE_NUMBER", remoteNumber)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val answerPendingIntent = PendingIntent.getActivity(
            context,
            2,
            answerIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val declineIntent = Intent(context, IncomingCallActivity::class.java).apply {
            action = "ACTION_DECLINE_CALL"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val declinePendingIntent = PendingIntent.getActivity(
            context,
            3,
            declineIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val displayName = remoteName ?: remoteNumber

        return NotificationCompat.Builder(context, INCOMING_CALL_CHANNEL_ID)
            .setContentTitle("Incoming VoIP Call")
            .setContentText(displayName)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(android.R.drawable.ic_menu_call, "Answer", answerPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePendingIntent)
            .build()
    }

    fun showIncomingCallNotification(remoteNumber: String, remoteName: String?) {
        startRingtoneAndVibrate()
        val notification = buildIncomingCallNotification(remoteNumber, remoteName)
        notificationManager.notify(INCOMING_CALL_NOTIFICATION_ID, notification)
    }

    fun cancelIncomingCallNotification() {
        stopRingtoneAndVibrate()
        notificationManager.cancel(INCOMING_CALL_NOTIFICATION_ID)
    }

    private fun startRingtoneAndVibrate() {
        try {
            if (ringtone == null) {
                val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ringtone = RingtoneManager.getRingtone(context, ringtoneUri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone?.isLooping = true
                }
            }
            if (ringtone?.isPlaying == false) {
                ringtone?.play()
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 1000, 1000), 0)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 1000, 1000), 0)
            }
        } catch (e: Exception) {
            // Log audio/vibrate error safely
        }
    }

    private fun stopRingtoneAndVibrate() {
        try {
            if (ringtone?.isPlaying == true) {
                ringtone?.stop()
            }
            ringtone = null
            vibrator?.cancel()
        } catch (e: Exception) {
            // Ignore stop errors
        }
    }

    companion object {
        const val SERVICE_CHANNEL_ID = "xoiper_service_channel"
        const val INCOMING_CALL_CHANNEL_ID = "xoiper_incoming_calls_channel"
        const val SERVICE_NOTIFICATION_ID = 1001
        const val INCOMING_CALL_NOTIFICATION_ID = 1002
    }
}
