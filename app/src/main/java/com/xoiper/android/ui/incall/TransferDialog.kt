package com.xoiper.android.ui.incall

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.core.designsystem.components.NeoButton
import com.xoiper.android.core.designsystem.components.NeoTextField

@Composable
fun TransferDialog(
    onDismiss: () -> Unit,
    onTransfer: (String) -> Unit
) {
    var targetNumber by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Box {
            // Shadow
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(NeoColor.Border)
            )

            // Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NeoColor.Surface)
                    .border(2.5.dp, NeoColor.Border, RoundedCornerShape(16.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "TRANSFER CALL",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = NeoColor.Border
                )

                Spacer(modifier = Modifier.height(16.dp))

                NeoTextField(
                    value = targetNumber,
                    onValueChange = { targetNumber = it },
                    label = "Target Extension / Number",
                    placeholder = "e.g. 1003",
                    isMonospace = true
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    NeoButton(
                        onClick = onDismiss,
                        backgroundColor = NeoColor.Surface,
                        borderWidth = 2.dp,
                        shadowOffset = 2.dp
                    ) {
                        Text(
                            text = "CANCEL",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NeoColor.Border
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    NeoButton(
                        onClick = { onTransfer(targetNumber) },
                        backgroundColor = NeoColor.Primary,
                        borderWidth = 2.dp,
                        shadowOffset = 2.dp,
                        enabled = targetNumber.isNotBlank()
                    ) {
                        Text(
                            text = "TRANSFER",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NeoColor.Border
                        )
                    }
                }
            }
        }
    }
}
