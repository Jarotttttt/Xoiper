package com.xoiper.android.ui.contacts

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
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
import com.xoiper.android.core.contacts.ContactModel
import com.xoiper.android.core.designsystem.NeoColor
import com.xoiper.android.core.designsystem.components.NeoButton
import com.xoiper.android.core.designsystem.components.NeoTextField

@Composable
fun ContactsScreen(
    viewModel: ContactsViewModel = viewModel(),
    onCallContact: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onPermissionResult(isGranted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoColor.Background)
            .padding(16.dp)
    ) {
        // Top Header
        Text(
            text = "CONTACTS",
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
            color = NeoColor.Border,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Search Bar
        NeoTextField(
            value = uiState.searchQuery,
            onValueChange = { viewModel.onSearchQueryChanged(it) },
            placeholder = "Search contacts...",
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = NeoColor.Border
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )

        if (!uiState.hasPermission) {
            // Permission request banner card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NeoColor.Border)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NeoColor.Surface)
                        .border(2.5.dp, NeoColor.Border, RoundedCornerShape(14.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Contacts,
                        contentDescription = null,
                        tint = NeoColor.Border,
                        modifier = Modifier.size(48.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "PERMISSION REQUIRED",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = NeoColor.Border
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Grant contacts access to view and dial directly from your address book.",
                        fontSize = 12.sp,
                        color = NeoColor.TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    NeoButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                        backgroundColor = NeoColor.Warning
                    ) {
                        Text(
                            text = "GRANT PERMISSION",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = NeoColor.Border
                        )
                    }
                }
            }
        } else if (uiState.contacts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (uiState.searchQuery.isNotEmpty()) "NO MATCHING CONTACTS" else "NO CONTACTS FOUND",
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
                items(uiState.contacts, key = { it.id }) { contact ->
                    ContactCard(
                        contact = contact,
                        onCall = {
                            viewModel.callContact(contact.phoneNumber)
                            onCallContact(contact.phoneNumber)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactCard(
    contact: ContactModel,
    onCall: () -> Unit
) {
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
                .clickable(onClick = onCall)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Avatar initial
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(NeoColor.Lilac)
                        .border(2.dp, NeoColor.Border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = contact.displayName.firstOrNull()?.uppercase() ?: "?",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = NeoColor.Border
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = contact.displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = NeoColor.Border
                    )

                    Text(
                        text = contact.phoneNumber,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = NeoColor.TextSecondary
                    )
                }
            }

            // Call Button
            NeoButton(
                onClick = onCall,
                backgroundColor = NeoColor.Primary,
                borderWidth = 2.dp,
                shadowOffset = 2.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Call",
                    tint = NeoColor.Border,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
