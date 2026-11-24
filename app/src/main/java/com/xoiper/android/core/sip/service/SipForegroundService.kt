package com.xoiper.android.core.sip.service

import android.app.Service
import android.content.Intent
import android.os.IBinder

class SipForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
