package com.xoiper.android.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Onboarding : Screen("onboarding", "Setup", Icons.Default.Settings)
    object Dialer : Screen("dialer", "Keypad", Icons.Default.Dialpad)
    object History : Screen("history", "Recents", Icons.Default.History)
    object Contacts : Screen("contacts", "Contacts", Icons.Default.Contacts)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object InCall : Screen("incall", "Call", Icons.Default.Call)

    companion object {
        fun getBottomNavItems(): List<Screen> = listOf(Dialer, History, Contacts, Settings)
    }
}
