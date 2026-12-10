package com.xoiper.android.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xoiper.android.core.database.CallRecordEntity
import com.xoiper.android.core.database.CallType
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.core.designsystem.components.NeoButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = viewModel(),
    onRedial: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoColor.Background)
            .padding(16.dp)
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
                text = "RECENTS",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                color = NeoColor.Border
            )

            if (uiState.calls.isNotEmpty()) {
                IconButton(onClick = { viewModel.clearAllHistory() }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear All",
                        tint = NeoColor.Border
                    )
                }
            }
        }

        // Filter Chips Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            items(HistoryFilter.values()) { filter ->
                val isSelected = filter == uiState.selectedFilter
                val bgColor = if (isSelected) NeoColor.Warning else NeoColor.Surface
                val shadow = if (isSelected) 3.dp else 0.dp

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(bgColor)
                        .border(2.dp, NeoColor.Border, RoundedCornerShape(8.dp))
                        .clickable { viewModel.setFilter(filter) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = filter.label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = NeoColor.Border
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // History List
        if (uiState.filteredCalls.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "NO CALL HISTORY",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = NeoColor.TextSecondary
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(uiState.filteredCalls, key = { it.id }) { call ->
                    CallHistoryCard(
                        call = call,
                        onRedial = {
                            viewModel.redial(call.remoteNumber)
                            onRedial(call.remoteNumber)
                        },
                        onDelete = { viewModel.deleteCall(call.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CallHistoryCard(
    call: CallRecordEntity,
    onRedial: () -> Unit,
    onDelete: () -> Unit
) {
    val icon: ImageVector
    val iconTint: androidx.compose.ui.graphics.Color

    when (call.type) {
        CallType.INCOMING -> {
            icon = Icons.AutoMirrored.Filled.CallReceived
            iconTint = NeoColor.Primary
        }
        CallType.OUTGOING -> {
            icon = Icons.AutoMirrored.Filled.CallMade
            iconTint = NeoColor.Cyan
        }
        CallType.MISSED -> {
            icon = Icons.AutoMirrored.Filled.CallMissed
            iconTint = NeoColor.Danger
        }
    }

    val dateStr = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(call.timestamp))

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NeoColor.Border)
        )

        // Card Surface
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(NeoColor.Surface)
                .border(2.dp, NeoColor.Border, RoundedCornerShape(12.dp))
                .clickable(onClick = onRedial)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Call type icon container
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconTint)
                        .border(2.dp, NeoColor.Border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = call.type.name,
                        tint = NeoColor.Border,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = call.remoteName ?: call.remoteNumber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = NeoColor.Border
                    )

                    if (call.remoteName != null) {
                        Text(
                            text = call.remoteNumber,
                            fontSize = 12.sp,
                            color = NeoColor.TextSecondary
                        )
                    }

                    Text(
                        text = "$dateStr • ${call.formattedDuration}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = NeoColor.TextSecondary
                    )
                }
            }

            // Quick Redial Button
            NeoButton(
                onClick = onRedial,
                backgroundColor = NeoColor.Primary,
                borderWidth = 2.dp,
                shadowOffset = 2.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Redial",
                    tint = NeoColor.Border,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
