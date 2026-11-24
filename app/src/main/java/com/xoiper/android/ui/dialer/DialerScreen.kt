package com.xoiper.android.ui.dialer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.core.designsystem.components.NeoBadge
import com.xoiper.android.core.designsystem.components.NeoButton
import com.xoiper.android.core.designsystem.components.NeoKeypadButton

@Composable
fun DialerScreen(
    viewModel: DialerViewModel = viewModel(),
    onNavigateToInCall: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoColor.Background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header: App Title & SIP Registration Status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "XOIPER",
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

        // Display Card for dialed number
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            // Shadow
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeoColor.Border)
            )

            // Surface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeoColor.Surface)
                    .border(2.5.dp, NeoColor.Border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = uiState.inputNumber.ifEmpty { "Enter Number" },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = if (uiState.inputNumber.isEmpty()) NeoColor.TextSecondary else NeoColor.TextPrimary,
                    modifier = Modifier.weight(1f)
                )

                if (uiState.inputNumber.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.onBackspacePressed() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = NeoColor.Border
                        )
                    }
                }
            }
        }

        // Keypad 3x4 Grid
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                NeoKeypadButton(digit = "1", letters = "", onClick = { viewModel.onDigitPressed('1') })
                NeoKeypadButton(digit = "2", letters = "ABC", onClick = { viewModel.onDigitPressed('2') })
                NeoKeypadButton(digit = "3", letters = "DEF", onClick = { viewModel.onDigitPressed('3') })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                NeoKeypadButton(digit = "4", letters = "GHI", onClick = { viewModel.onDigitPressed('4') })
                NeoKeypadButton(digit = "5", letters = "JKL", onClick = { viewModel.onDigitPressed('5') })
                NeoKeypadButton(digit = "6", letters = "MNO", onClick = { viewModel.onDigitPressed('6') })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                NeoKeypadButton(digit = "7", letters = "PQRS", onClick = { viewModel.onDigitPressed('7') })
                NeoKeypadButton(digit = "8", letters = "TUV", onClick = { viewModel.onDigitPressed('8') })
                NeoKeypadButton(digit = "9", letters = "WXYZ", onClick = { viewModel.onDigitPressed('9') })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                NeoKeypadButton(digit = "*", letters = "", onClick = { viewModel.onDigitPressed('*') })
                NeoKeypadButton(
                    digit = "0",
                    letters = "+",
                    onClick = { viewModel.onDigitPressed('0') },
                    onLongClick = { viewModel.onZeroLongPressed() }
                )
                NeoKeypadButton(digit = "#", letters = "", onClick = { viewModel.onDigitPressed('#') })
            }
        }

        // Bottom Call Action Button
        NeoButton(
            onClick = {
                viewModel.onCallPressed()
                onNavigateToInCall()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            backgroundColor = NeoColor.Primary,
            enabled = uiState.inputNumber.isNotEmpty()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Call",
                    tint = NeoColor.Border,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CALL",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = NeoColor.Border
                )
            }
        }
    }
}
