package com.xoiper.android.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.ui.contacts.ContactsScreen
import com.xoiper.android.ui.dialer.DialerScreen
import com.xoiper.android.ui.history.HistoryScreen
import com.xoiper.android.ui.incall.InCallScreen
import com.xoiper.android.ui.onboarding.OnboardingScreen
import com.xoiper.android.ui.settings.SettingsScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    startDestination: String = Screen.Dialer.route
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute != Screen.InCall.route && currentRoute != Screen.Onboarding.route

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NeoBottomNavigationBar(
                    currentRoute = currentRoute,
                    onNavigate = { screen ->
                        navController.navigate(screen.route) {
                            popUpTo(Screen.Dialer.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onSetupComplete = {
                        navController.navigate(Screen.Dialer.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Dialer.route) {
                DialerScreen(
                    onNavigateToInCall = { navController.navigate(Screen.InCall.route) }
                )
            }

            composable(Screen.History.route) {
                HistoryScreen(
                    onRedial = { navController.navigate(Screen.InCall.route) }
                )
            }

            composable(Screen.Contacts.route) {
                ContactsScreen(
                    onCallContact = { navController.navigate(Screen.InCall.route) }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToOnboarding = { navController.navigate(Screen.Onboarding.route) }
                )
            }

            composable(Screen.InCall.route) {
                InCallScreen(
                    onCallEnded = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun NeoBottomNavigationBar(
    currentRoute: String?,
    onNavigate: (Screen) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeoColor.Surface)
            .border(2.5.dp, NeoColor.Border)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Screen.getBottomNavItems().forEach { screen ->
            val isSelected = currentRoute == screen.route
            val itemBg = if (isSelected) NeoColor.Warning else NeoColor.Surface

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(itemBg)
                    .border(
                        width = if (isSelected) 2.dp else 0.dp,
                        color = if (isSelected) NeoColor.Border else androidx.compose.ui.graphics.Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onNavigate(screen) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title,
                        tint = NeoColor.Border,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = screen.title.uppercase(),
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                        fontSize = 10.sp,
                        color = NeoColor.Border
                    )
                }
            }
        }
    }
}
