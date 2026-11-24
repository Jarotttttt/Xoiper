package com.xoiper.android.core.sip.service

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.util.Log

class ProximitySensorManager(private val context: Context) {

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var wakeLock: PowerManager.WakeLock? = null

    init {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                if (powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                    wakeLock = powerManager.newWakeLock(
                        PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                        "Xoiper::ProximityWakeLock"
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("ProximitySensor", "Failed to acquire proximity wake lock capability", e)
        }
    }

    fun acquire() {
        if (wakeLock?.isHeld == false) {
            try {
                wakeLock?.acquire()
            } catch (e: Exception) {
                Log.e("ProximitySensor", "Error acquiring proximity wake lock", e)
            }
        }
    }

    fun release() {
        if (wakeLock?.isHeld == true) {
            try {
                wakeLock?.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
            } catch (e: Exception) {
                try {
                    wakeLock?.release()
                } catch (ignored: Exception) {}
            }
        }
    }
}
