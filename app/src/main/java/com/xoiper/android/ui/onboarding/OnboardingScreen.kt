package com.xoiper.android.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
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
import com.xoiper.android.core.designsystem.components.NeoCard
import com.xoiper.android.core.designsystem.components.NeoTextField
import com.xoiper.android.core.sip.TransportDetectionState

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = viewModel(),
    onSetupComplete: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoColor.Background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeoColor.Primary)
                    .border(2.5.dp, NeoColor.Border, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    tint = NeoColor.Border,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column {
                Text(
                    text = "XOIPER",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    color = NeoColor.Border
                )
                Text(
                    text = "SIP SOFTPHONE SETUP",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = NeoColor.TextSecondary
                )
            }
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
                    fontSize = 13.sp
                )
            }
        }

        when (uiState.phase) {
            SetupPhase.INPUT -> {
                NeoCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = NeoColor.Surface
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "ACCOUNT CREDENTIALS",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = NeoColor.Border
                        )

                        Text(
                            text = "Enter your PBX / SIP account details. After this step, Xoiper will automatically probe and detect your server's transport protocol.",
                            fontSize = 12.sp,
                            color = NeoColor.TextSecondary,
                            lineHeight = 16.sp
                        )

                        // Username
                        NeoTextField(
                            value = uiState.username,
                            onValueChange = { viewModel.onUsernameChanged(it) },
                            label = "Username / Extension",
                            placeholder = "e.g. 1212",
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

                        // Domain
                        NeoTextField(
                            value = uiState.domain,
                            onValueChange = { viewModel.onDomainChanged(it) },
                            label = "SIP Domain / Server IP",
                            placeholder = "e.g. 192.168.18.10 or pbx.mydomain.com",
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

                        // Auth Username (optional)
                        NeoTextField(
                            value = uiState.authUsername,
                            onValueChange = { viewModel.onAuthUsernameChanged(it) },
                            label = "Auth Username (Optional)",
                            placeholder = "Same as extension if empty",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                NeoButton(
                    onClick = { viewModel.startAutoDetection() },
                    backgroundColor = NeoColor.Primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "PROCEED & DETECT TRANSPORT",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp,
                        color = NeoColor.Border
                    )
                }
            }

            SetupPhase.DETECTING, SetupPhase.RESULT -> {
                NeoCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = NeoColor.Surface
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "AUTO-DETECT TRANSPORT",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                color = NeoColor.Border
                            )

                            if (uiState.isDetecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = NeoColor.Border
                                )
                            }
                        }

                        Text(
                            text = "Testing SIP server transports on ${uiState.domain}...",
                            fontSize = 12.sp,
                            color = NeoColor.TextSecondary
                        )

                        // Transport items
                        TransportStatusRow(
                            label = "SIP UDP (Port ${uiState.portText})",
                            state = uiState.udpStatus,
                            isSelected = uiState.selectedTransport == SipTransport.UDP,
                            onClick = { if (!uiState.isDetecting) viewModel.onTransportSelected(SipTransport.UDP) }
                        )

                        TransportStatusRow(
                            label = "SIP TCP (Port ${uiState.portText})",
                            state = uiState.tcpStatus,
                            isSelected = uiState.selectedTransport == SipTransport.TCP,
                            onClick = { if (!uiState.isDetecting) viewModel.onTransportSelected(SipTransport.TCP) }
                        )

                        TransportStatusRow(
                            label = "SIP TLS (Port 5061)",
                            state = uiState.tlsStatus,
                            isSelected = uiState.selectedTransport == SipTransport.TLS,
                            onClick = { if (!uiState.isDetecting) viewModel.onTransportSelected(SipTransport.TLS) }
                        )

                        if (uiState.phase == SetupPhase.RESULT) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NeoColor.Warning)
                                    .border(2.dp, NeoColor.Border, RoundedCornerShape(8.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "Detected & Selected: ${uiState.selectedTransport.name}. Tap any transport above to override if necessary.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeoColor.Border
                                )
                            }
                        }
                    }
                }

                if (uiState.phase == SetupPhase.RESULT) {
                    NeoButton(
                        onClick = { viewModel.finishSetup(onSetupComplete) },
                        backgroundColor = NeoColor.Primary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "FINISH & START CALLING",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            letterSpacing = 1.sp,
                            color = NeoColor.Border
                        )
                    }

                    NeoButton(
                        onClick = { viewModel.backToInput() },
                        backgroundColor = NeoColor.Surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "BACK / EDIT CREDENTIALS",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = NeoColor.Border
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportStatusRow(
    label: String,
    state: TransportDetectionState,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) NeoColor.Cyan else NeoColor.Surface
    val borderColor = NeoColor.Border

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(2.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = label,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = NeoColor.Border
                )
                if (isSelected) {
                    Text(
                        text = "ACTIVE SELECTION",
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = NeoColor.Border
                    )
                }
            }

            when (state) {
                TransportDetectionState.PENDING -> {
                    NeoBadge(text = "PENDING", backgroundColor = Color.LightGray)
                }
                TransportDetectionState.TESTING -> {
                    NeoBadge(text = "TESTING...", backgroundColor = NeoColor.Warning)
                }
                TransportDetectionState.FOUND -> {
                    NeoBadge(text = "FOUND", backgroundColor = NeoColor.Primary)
                }
                TransportDetectionState.NOT_FOUND -> {
                    NeoBadge(text = "NOT FOUND", backgroundColor = Color.LightGray)
                }
            }
        }
    }
}
