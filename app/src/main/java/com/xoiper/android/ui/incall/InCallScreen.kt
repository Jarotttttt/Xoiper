package com.xoiper.android.ui.incall

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneForwarded
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.core.designsystem.components.NeoBadge
import com.xoiper.android.core.designsystem.components.NeoButton
import com.xoiper.android.core.designsystem.components.NeoKeypadButton
import com.xoiper.android.core.sip.model.CallSessionState

@Composable
fun InCallScreen(
    viewModel: InCallViewModel = viewModel(),
    onCallEnded: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var hasExited by remember { mutableStateOf(false) }

    fun safeExit() {
        if (!hasExited) {
            hasExited = true
            onCallEnded()
        }
    }

    LaunchedEffect(uiState.callState) {
        if (uiState.callState == CallSessionState.Released ||
            uiState.callState == CallSessionState.Ending ||
            uiState.callState == CallSessionState.Error
        ) {
            kotlinx.coroutines.delay(450)
            safeExit()
        }
    }

    if (uiState.isTransferDialogVisible) {
        TransferDialog(
            onDismiss = { viewModel.showTransferDialog(false) },
            onTransfer = { target -> viewModel.transferCall(target) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoColor.Background)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Status Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            val statusText = when {
                uiState.isHeld -> "ON HOLD"
                uiState.callState == CallSessionState.Connected -> "CONNECTED"
                uiState.callState == CallSessionState.OutgoingRinging -> "RINGING..."
                uiState.callState == CallSessionState.IncomingReceived -> "INCOMING CALL"
                uiState.callState == CallSessionState.Released -> "CALL ENDED"
                else -> "CALLING..."
            }
            val statusColor = when {
                uiState.isHeld -> NeoColor.Warning
                uiState.callState == CallSessionState.IncomingReceived -> NeoColor.Cyan
                uiState.callState == CallSessionState.Released -> NeoColor.Danger
                else -> NeoColor.Primary
            }

            NeoBadge(
                text = statusText,
                backgroundColor = statusColor
            )
        }

        // Caller Info Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(NeoColor.Border)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NeoColor.Surface)
                    .border(2.5.dp, NeoColor.Border, RoundedCornerShape(16.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar Placeholder
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(NeoColor.Cyan)
                        .border(2.5.dp, NeoColor.Border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = uiState.remoteName?.firstOrNull()?.uppercase()
                        ?: uiState.remoteNumber.firstOrNull()?.toString()
                        ?: "?"
                    Text(
                        text = initial,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = NeoColor.Border
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = uiState.remoteName ?: uiState.remoteNumber.ifEmpty { "VoIP Call" },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoColor.Border
                )

                if (uiState.remoteName != null) {
                    Text(
                        text = "Ext: ${uiState.remoteNumber}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NeoColor.TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val subtitleText = when {
                    uiState.callState == CallSessionState.Connected || uiState.callState == CallSessionState.Paused ->
                        uiState.formattedDuration
                    uiState.callState == CallSessionState.OutgoingRinging -> "Ringing..."
                    uiState.callState == CallSessionState.IncomingReceived -> "Incoming Call..."
                    uiState.callState == CallSessionState.Released ||
                        uiState.callState == CallSessionState.Ending ||
                        uiState.callState == CallSessionState.Error -> "Call Ended"
                    else -> "Calling..."
                }

                Text(
                    text = subtitleText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    color = NeoColor.Border
                )
            }
        }

        // In-call Keypad or Control Grid
        if (uiState.callState == CallSessionState.IncomingReceived) {
            Spacer(modifier = Modifier.weight(1f))
        } else if (uiState.isKeypadVisible) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeoKeypadButton(digit = "1", onClick = { viewModel.sendDtmf('1') }, size = 60.dp)
                    NeoKeypadButton(digit = "2", onClick = { viewModel.sendDtmf('2') }, size = 60.dp)
                    NeoKeypadButton(digit = "3", onClick = { viewModel.sendDtmf('3') }, size = 60.dp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeoKeypadButton(digit = "4", onClick = { viewModel.sendDtmf('4') }, size = 60.dp)
                    NeoKeypadButton(digit = "5", onClick = { viewModel.sendDtmf('5') }, size = 60.dp)
                    NeoKeypadButton(digit = "6", onClick = { viewModel.sendDtmf('6') }, size = 60.dp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeoKeypadButton(digit = "7", onClick = { viewModel.sendDtmf('7') }, size = 60.dp)
                    NeoKeypadButton(digit = "8", onClick = { viewModel.sendDtmf('8') }, size = 60.dp)
                    NeoKeypadButton(digit = "9", onClick = { viewModel.sendDtmf('9') }, size = 60.dp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeoKeypadButton(digit = "*", onClick = { viewModel.sendDtmf('*') }, size = 60.dp)
                    NeoKeypadButton(digit = "0", onClick = { viewModel.sendDtmf('0') }, size = 60.dp)
                    NeoKeypadButton(digit = "#", onClick = { viewModel.sendDtmf('#') }, size = 60.dp)
                }
                NeoButton(
                    onClick = { viewModel.toggleKeypad(false) },
                    backgroundColor = NeoColor.Surface,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text("HIDE KEYPAD", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        } else {
            // Control Grid 2x3
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    InCallControlButton(
                        icon = if (uiState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        label = if (uiState.isMuted) "UNMUTE" else "MUTE",
                        isActive = uiState.isMuted,
                        onClick = { viewModel.toggleMute() }
                    )
                    InCallControlButton(
                        icon = if (uiState.isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
                        label = "SPEAKER",
                        isActive = uiState.isSpeakerOn,
                        onClick = { viewModel.toggleSpeaker() }
                    )
                    InCallControlButton(
                        icon = if (uiState.isHeld) Icons.Default.PlayArrow else Icons.Default.Pause,
                        label = if (uiState.isHeld) "RESUME" else "HOLD",
                        isActive = uiState.isHeld,
                        onClick = { viewModel.toggleHold() }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    InCallControlButton(
                        icon = Icons.Default.Dialpad,
                        label = "KEYPAD",
                        isActive = false,
                        onClick = { viewModel.toggleKeypad(true) }
                    )
                    InCallControlButton(
                        icon = Icons.Default.PhoneForwarded,
                        label = "TRANSFER",
                        isActive = false,
                        onClick = { viewModel.showTransferDialog(true) }
                    )
                }
            }
        }

        // Action Buttons: Accept/Decline for incoming, End Call for active
        if (uiState.callState == CallSessionState.IncomingReceived) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp, horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Decline Button (Red)
                NeoButton(
                    onClick = {
                        viewModel.endCall()
                        safeExit()
                    },
                    backgroundColor = NeoColor.Danger,
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Decline",
                        tint = NeoColor.Surface,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Accept Button (Green)
                NeoButton(
                    onClick = { viewModel.answerCall() },
                    backgroundColor = NeoColor.Primary,
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Accept",
                        tint = NeoColor.Border,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        } else {
            // End Call Button
            NeoButton(
                onClick = {
                    viewModel.endCall()
                    safeExit()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                backgroundColor = NeoColor.Danger
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "End Call",
                        tint = NeoColor.Surface,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "END CALL",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = NeoColor.Surface
                    )
                }
            }
        }
    }
}

@Composable
private fun InCallControlButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isActive) NeoColor.Border else NeoColor.Surface
    val iconColor = if (isActive) NeoColor.Surface else NeoColor.Border

    NeoButton(
        onClick = onClick,
        backgroundColor = bgColor,
        modifier = Modifier.size(80.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = iconColor
            )
        }
    }
}
