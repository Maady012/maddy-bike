package dev.tvsopen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tvsopen.ui.theme.MaddyBike
import dev.tvsopen.ui.theme.MaddySurface
import dev.tvsopen.ui.viewmodel.SettingsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.foundation.clickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(LocalContext.current)),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var riderNameText by remember { mutableStateOf(uiState.riderName ?: "") }

    MaddyBike {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                ),
            )

            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Connection Section
                SettingsSection(title = "Connection", icon = Icons.Filled.Bluetooth) {
                    SettingsRow(
                        title = "Auto Connect",
                        subtitle = "Connect automatically when scooter is in range",
                        icon = Icons.Filled.Search,
                        trailing = {
                            Switch(
                                checked = uiState.autoConnect,
                                onCheckedChange = { viewModel.setAutoConnect(it) },
                            )
                        },
                    )
                    SettingsRow(
                        title = "SmartXonnect Only",
                        subtitle = "Filter scan to only TVS SmartXonnect devices",
                        icon = Icons.Filled.Search,
                        trailing = {
                            Switch(
                                checked = uiState.onlySmartXonnect,
                                onCheckedChange = { viewModel.setOnlySmartXonnect(it) },
                            )
                        },
                    )
                }

                // Navigation Section
                SettingsSection(title = "Navigation", icon = Icons.Filled.Navigation) {
                    SettingsRow(
                        title = "Mirror to Cluster",
                        subtitle = "Show turn-by-turn on scooter display",
                        icon = Icons.Filled.Navigation,
                        trailing = {
                            Switch(
                                checked = uiState.navigationMirroring,
                                onCheckedChange = { viewModel.setNavigationMirroring(it) },
                            )
                        },
                    )
                    SettingsRow(
                        title = "Voice Guidance",
                        subtitle = "Spoken turn instructions",
                        icon = Icons.Filled.VolumeUp,
                        trailing = {
                            // Placeholder - would need pref
                            Switch(
                                checked = true,
                                onCheckedChange = { },
                            )
                        },
                    )
                }

                // Notifications Section
                SettingsSection(title = "Notifications", icon = Icons.Filled.Notifications) {
                    SettingsRow(
                        title = "Phone Calls",
                        subtitle = "Show caller name/number on cluster",
                        icon = Icons.Filled.Call,
                        trailing = {
                            Switch(
                                checked = uiState.mirrorPhoneCalls,
                                onCheckedChange = { viewModel.setMirrorPhoneCalls(it) },
                            )
                        },
                    )
                    SettingsRow(
                        title = "Messages",
                        subtitle = "Show message sender and count",
                        icon = Icons.Filled.Chat,
                        trailing = {
                            Switch(
                                checked = uiState.mirrorMessages,
                                onCheckedChange = { viewModel.setMirrorMessages(it) },
                            )
                        },
                    )
                    SettingsRow(
                        title = "All App Notifications",
                        subtitle = "Mirror any app's notifications",
                        icon = Icons.Filled.Apps,
                        trailing = {
                            Switch(
                                checked = uiState.mirrorAnyAppNotifications,
                                onCheckedChange = { viewModel.setMirrorAnyAppNotifications(it) },
                            )
                        },
                    )
                    SettingsRow(
                        title = "Message Text",
                        subtitle = "Show message body (not just sender)",
                        icon = Icons.Filled.Sms,
                        trailing = {
                            Switch(
                                checked = uiState.mirrorMessageText,
                                onCheckedChange = { viewModel.setMirrorMessageText(it) },
                            )
                        },
                    )
                    SettingsRow(
                        title = "Call Details",
                        subtitle = "Show call type (missed/outgoing)",
                        icon = Icons.Filled.Call,
                        trailing = {
                            Switch(
                                checked = uiState.mirrorCallDetails,
                                onCheckedChange = { viewModel.setMirrorCallDetails(it) },
                            )
                        },
                    )
                }

                // Display Section
                SettingsSection(title = "Display", icon = Icons.Filled.Settings) {
                    SettingsRow(
                        title = "Dark Theme",
                        subtitle = "Use dark mode",
                        icon = Icons.Filled.DarkMode,
                        trailing = {
                            Switch(
                                checked = uiState.darkTheme,
                                onCheckedChange = { viewModel.setDarkTheme(it) },
                            )
                        },
                    )
                    SettingsRow(
                        title = "Keep Screen On",
                        subtitle = "Prevent screen timeout while app is open",
                        icon = Icons.Filled.Power,
                        trailing = {
                            Switch(
                                checked = uiState.keepScreenOn,
                                onCheckedChange = { viewModel.setKeepScreenOn(it) },
                            )
                        },
                    )
                }

                // Find My Section
                SettingsSection(title = "Find My Scooter", icon = Icons.Filled.MyLocation) {
                    SettingsRow(
                        title = "Enable Find My",
                        subtitle = "Make scooter beep to locate it",
                        icon = Icons.Filled.Vibration,
                        trailing = {
                            Switch(
                                checked = uiState.findMyEnabled,
                                onCheckedChange = { viewModel.setFindMyEnabled(it) },
                            )
                        },
                    )
                }

                // Profile Section
                SettingsSection(title = "Profile", icon = Icons.Filled.Person) {
                    SettingsRow(
                        title = "Rider Name",
                        subtitle = "Name shown on cluster greeting",
                        icon = Icons.Filled.Person,
                        trailing = {
                            OutlinedTextField(
                                value = riderNameText,
                                onValueChange = { riderNameText = it },
                                modifier = Modifier.width(160.dp),
                                singleLine = true,
                            )
                        },
                        onClick = { },
                    )
                    Button(
                        onClick = { viewModel.setRiderName(riderNameText.takeIf { it.isNotBlank() }) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        Text("Save Rider Name")
                    }
                }

                // Account Section
                SettingsSection(title = "Account", icon = Icons.Filled.AccountCircle) {
                    SettingsRow(
                        title = "Sign Out",
                        subtitle = "Sign out of Google account",
                        icon = Icons.Filled.Logout,
                        trailing = { },
                        onClick = { viewModel.signOut() },
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            content()
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null,
) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp)
        .background(if (onClick != null) androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant else androidx.compose.material3.MaterialTheme.colorScheme.surface)
        .clip(RoundedCornerShape(8.dp))

    Box(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column {
                    Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(text = subtitle, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            trailing()
        }
    }
}