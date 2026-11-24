package com.xoiper.android.ui.incoming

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.core.designsystem.components.NeoBadge
import com.xoiper.android.core.designsystem.components.NeoButton

@Composable
fun IncomingCallScreen(
    remoteNumber: String,
    remoteName: String? = null,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoColor.Background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header
        NeoBadge(
            text = "● INCOMING SIP CALL",
            backgroundColor = NeoColor.Primary,
            modifier = Modifier.padding(top = 16.dp)
        )

        // Caller Info Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(NeoColor.Border)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(NeoColor.Surface)
                    .border(3.dp, NeoColor.Border, RoundedCornerShape(20.dp))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(NeoColor.Lilac)
                        .border(3.dp, NeoColor.Border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = remoteName?.firstOrNull()?.uppercase()
                        ?: remoteNumber.firstOrNull()?.toString()
                        ?: "☎"
                    Text(
                        text = initial,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        color = NeoColor.Border
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = remoteName ?: remoteNumber.ifEmpty { "Incoming Call" },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoColor.Border
                )

                if (remoteName != null) {
                    Text(
                        text = "Ext: $remoteNumber",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeoColor.TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "SIP CALL INCOMING...",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = NeoColor.Border
                )
            }
        }

        // Action Buttons: Decline (Coral) & Answer (Lime)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Decline Button
            NeoButton(
                onClick = onDecline,
                backgroundColor = NeoColor.Danger,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Decline",
                        tint = NeoColor.Surface,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DECLINE",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = NeoColor.Surface
                    )
                }
            }

            // Accept Button
            NeoButton(
                onClick = onAnswer,
                backgroundColor = NeoColor.Primary,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Answer",
                        tint = NeoColor.Border,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ANSWER",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = NeoColor.Border
                    )
                }
            }
        }
    }
}
