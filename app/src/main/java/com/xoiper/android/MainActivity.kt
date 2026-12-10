package com.xoiper.android

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.xoiper.android.core.data.repository.AccountPreferencesRepository
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.core.designsystem.NeoTheme
import com.xoiper.android.core.sip.service.SipForegroundService
import com.xoiper.android.ui.navigation.AppNavigation
import com.xoiper.android.ui.navigation.Screen

class MainActivity : ComponentActivity() {

    private var pendingNavigateTo by mutableStateOf<String?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Permissions handled
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("EXTRA_NAVIGATE_TO")?.let { dest ->
            pendingNavigateTo = dest
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pendingNavigateTo = intent.getStringExtra("EXTRA_NAVIGATE_TO")

        // Launch persistent SIP background service
        SipForegroundService.start(this)

        setupLockscreenFlags()
        // Request runtime permissions
        requestPermissions()
        requestBatteryOptimizationExemption()

        setContent {
            NeoTheme {
                val accountRepo = remember { AccountPreferencesRepository(applicationContext) }
                val accountConfig by accountRepo.accountConfigFlow.collectAsState(initial = null)

                if (accountConfig == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NeoColor.Background)
                    )
                } else {
                    val navigateTo = intent.getStringExtra("EXTRA_NAVIGATE_TO")
                    val startDestination = when {
                        navigateTo == "incall" -> Screen.InCall.route
                        !accountConfig!!.isValid() -> Screen.Onboarding.route
                        else -> Screen.Dialer.route
                    }

                    val navController = rememberNavController()

                    LaunchedEffect(pendingNavigateTo) {
                        if (pendingNavigateTo == "incall") {
                            navController.navigate(Screen.InCall.route) {
                                launchSingleTop = true
                            }
                            pendingNavigateTo = null
                        }
                    }

                    AppNavigation(
                        navController = navController,
                        startDestination = startDestination
                    )
                }
            }
        }
    }

    private fun setupLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    private fun requestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        permissionLauncher.launch(permissions.toTypedArray())
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryOptimizationExemption() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    // Fallback to general battery settings
                }
            }
        }
    }
}
