package com.xoiper.android.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xoiper.android.core.data.model.SipTransport
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.core.designsystem.components.NeoBadge
import com.xoiper.android.core.designsystem.components.NeoButton
import com.xoiper.android.core.designsystem.components.NeoTextField

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onNavigateToOnboarding: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var passwordVisible by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoColor.Background)
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SIP ACCOUNT",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                color = NeoColor.Border
            )

            val badgeColor = if (uiState.isRegistered) NeoColor.Primary else NeoColor.Danger
            NeoBadge(
                text = uiState.registrationText,
                backgroundColor = badgeColor
            )
        }

        if (uiState.errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(NeoColor.Danger)
                    .border(2.dp, NeoColor.Border, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = uiState.errorMessage ?: "",
                    color = NeoColor.Surface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        if (uiState.saveSuccessMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(NeoColor.Primary)
                    .border(2.dp, NeoColor.Border, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = uiState.saveSuccessMessage ?: "",
                    color = NeoColor.Border,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        // Domain / Server IP
        NeoTextField(
            value = uiState.domain,
            onValueChange = { viewModel.onDomainChanged(it) },
            label = "SIP Domain / Server IP",
            placeholder = "e.g. sip.mycompany.com or 192.168.1.100",
            modifier = Modifier.fillMaxWidth()
        )

        // Port
        NeoTextField(
            value = uiState.portText,
            onValueChange = { viewModel.onPortChanged(it) },
            label = "SIP Port",
            placeholder = "5060",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        // Username / Extension
        NeoTextField(
            value = uiState.username,
            onValueChange = { viewModel.onUsernameChanged(it) },
            label = "Username / Extension",
            placeholder = "e.g. 101",
            modifier = Modifier.fillMaxWidth()
        )

        // Auth Username (optional)
        NeoTextField(
            value = uiState.authUsername,
            onValueChange = { viewModel.onAuthUsernameChanged(it) },
            label = "Auth Username (Optional)",
            placeholder = "Same as extension if empty",
            modifier = Modifier.fillMaxWidth()
        )

        // Password
        NeoTextField(
            value = uiState.password,
            onValueChange = { viewModel.onPasswordChanged(it) },
            label = "Password / Secret",
            placeholder = "••••••••",
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password visibility",
                        tint = NeoColor.Border,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        // Transport Selector
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "TRANSPORT PROTOCOL",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = NeoColor.Border,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SipTransport.values().forEach { transport ->
                    val isSelected = transport == uiState.transport
                    val bgColor = if (isSelected) NeoColor.Cyan else NeoColor.Surface

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(bgColor)
                            .border(2.dp, NeoColor.Border, RoundedCornerShape(8.dp))
                            .clickable { viewModel.onTransportChanged(transport) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = transport.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = NeoColor.Border
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Auto-detect Transport & Wizard
        NeoButton(
            onClick = onNavigateToOnboarding,
            backgroundColor = NeoColor.Warning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "AUTO-DETECT TRANSPORT & SETUP",
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                letterSpacing = 1.sp,
                color = NeoColor.Border
            )
        }

        // Save & Connect Button
        NeoButton(
            onClick = { viewModel.saveAndConnect() },
            backgroundColor = NeoColor.Primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SAVE & CONNECT",
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                letterSpacing = 1.sp,
                color = NeoColor.Border
            )
        }

        // Reset / Clear Account Button
        NeoButton(
            onClick = { viewModel.clearAccount() },
            backgroundColor = NeoColor.Surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "CLEAR ACCOUNT DATA",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = NeoColor.Danger
            )
        }
    }
}
