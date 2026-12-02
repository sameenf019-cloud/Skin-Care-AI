package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.onGoogleSignInClicked
import com.example.model.AppLanguage
import com.example.model.UserSkinProfile
import com.example.reminders.ReminderScheduler
import com.example.ui.components.BotanicalCard
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRose
import com.example.ui.theme.BlushPinkDeep
import com.example.ui.theme.BlushPinkSoft
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SageGreenMist
import com.example.viewmodel.SkincareDashboardData

@Composable
fun ProfileAndSettingsScreen(
    data: SkincareDashboardData,
    isGuestMode: Boolean,
    onEditProfile: () -> Unit,
    onOpenProductLibrary: () -> Unit,
    onUpdateProfile: (UserSkinProfile) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onClearDemoData: () -> Unit,
    onClearAllPhotos: () -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var showClearPhotosDialog by remember { mutableStateOf(false) }
    var showDeleteDataDialog by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
            onShowMessage("Notification permission granted.")
        } else {
            onShowMessage("Notifications permission denied. Reminders saved inside app.")
        }
        pendingNotificationAction = null
    }

    fun requestNotificationIfNeeded(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val profile = data.profile
    val selectedLang = AppLanguage.fromRaw(profile.language)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Profile & Settings",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // User Identity & Skin Profile Card
            item {
                BotanicalCard(containerColor = SageGreenMist) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BlushPinkSoft,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = BlushPinkDeep,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = SageGreenDeep)
                            Text(
                                text = if (isGuestMode) "Guest Mode (Stored Locally)" else profile.email.ifBlank { "Google Account Synced" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            StatusPill(text = "${profile.skinType} • ${profile.ageRange}")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onEditProfile,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_edit_profile_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Skin Profile")
                        }
                        OutlinedButton(
                            onClick = onOpenProductLibrary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_open_library_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Products (${data.products.size})")
                        }
                    }

                    if (isGuestMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { onShowMessage("Signed in with Google!") },
                                    onAuthError = { msg -> onShowMessage(msg) },
                                    scope = scope
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_upgrade_google_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Sign in with Google for Cloud Sync")
                        }
                    }
                }
            }

            // Language Preferences
            item {
                BotanicalCard {
                    Text("Language Preference", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Choose English or Roman Urdu for SkinCare AI guidance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppLanguage.entries.forEachIndexed { idx, lang ->
                            SegmentedButton(
                                selected = selectedLang == lang,
                                onClick = { onUpdateLanguage(lang) },
                                shape = SegmentedButtonDefaults.itemShape(idx, AppLanguage.entries.size),
                                modifier = Modifier.testTag("settings_lang_${lang.name.lowercase()}")
                            ) {
                                Text(lang.label)
                            }
                        }
                    }
                }
            }

            // Reminders & Notifications
            item {
                BotanicalCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Skincare Reminders", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    ReminderToggleRow(
                        title = "Morning Skincare (${profile.morningReminderTime})",
                        subtitle = "Cleanser, moisturizer, and daily sunscreen",
                        checked = profile.morningReminderEnabled,
                        testTag = "toggle_morning_reminder",
                        onCheckedChange = { enabled ->
                            requestNotificationIfNeeded {
                                onUpdateProfile(profile.copy(morningReminderEnabled = enabled))
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("07:00", "07:30", "08:30").forEach { time ->
                            FilterChip(
                                selected = profile.morningReminderTime == time,
                                onClick = { onUpdateProfile(profile.copy(morningReminderTime = time)) },
                                label = { Text(time) }
                            )
                        }
                    }

                    ReminderToggleRow(
                        title = "Evening Skincare (${profile.eveningReminderTime})",
                        subtitle = "Evening cleanse and barrier repair",
                        checked = profile.eveningReminderEnabled,
                        testTag = "toggle_evening_reminder",
                        onCheckedChange = { enabled ->
                            requestNotificationIfNeeded {
                                onUpdateProfile(profile.copy(eveningReminderEnabled = enabled))
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("20:30", "21:30", "22:30").forEach { time ->
                            FilterChip(
                                selected = profile.eveningReminderTime == time,
                                onClick = { onUpdateProfile(profile.copy(eveningReminderTime = time)) },
                                label = { Text(time) }
                            )
                        }
                    }

                    ReminderToggleRow(
                        title = "Product Expiration Alerts",
                        subtitle = "Warn 30 days before shelf products expire",
                        checked = profile.expirationReminderEnabled,
                        testTag = "toggle_expiration_reminder",
                        onCheckedChange = { enabled ->
                            onUpdateProfile(profile.copy(expirationReminderEnabled = enabled))
                        }
                    )

                    ReminderToggleRow(
                        title = "Daily Skin Tracking Check-In",
                        subtitle = "Evening prompt to log your skin journal",
                        checked = profile.trackingReminderEnabled,
                        testTag = "toggle_tracking_reminder",
                        onCheckedChange = { enabled ->
                            requestNotificationIfNeeded {
                                onUpdateProfile(profile.copy(trackingReminderEnabled = enabled))
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            requestNotificationIfNeeded {
                                ReminderScheduler.postNotification(
                                    context = context,
                                    title = "SkinCare AI Gentle Check-In",
                                    body = "Your reminders are active! Stay hydrated and don't forget SPF.",
                                    notificationId = 999
                                )
                                onShowMessage("Test notification sent!")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_notification_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Send Test Reminder Notification")
                    }
                }
            }

            // Privacy & Data Controls
            item {
                BotanicalCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Privacy & Data Controls", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your skin progress photos are stored strictly in private on-device storage and are never sent to AI without your explicit consent per photo. Authenticated cloud data is isolated to your account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (profile.demoSeeded || data.routineSteps.any { it.demoItem } || data.products.any { it.demoItem }) {
                        OutlinedButton(
                            onClick = onClearDemoData,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Clear Sample Demo Data")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedButton(
                        onClick = { showClearPhotosDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_all_photos_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear All Progress Photos")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { showDeleteDataDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRose),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_all_data_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isGuestMode) "Wipe All Local Data" else "Delete Account Data")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlushPinkSoft,
                            contentColor = BlushPinkDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isGuestMode) "Exit Guest Mode" else "Sign Out")
                    }
                }
            }

            item {
                MedicalDisclaimerBanner()
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showClearPhotosDialog) {
        AlertDialog(
            onDismissRequest = { showClearPhotosDialog = false },
            title = { Text("Clear All Progress Photos?") },
            text = { Text("This permanently deletes all private skin progress photos stored on this device. Your written journal ratings and notes will remain.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearPhotosDialog = false
                        onClearAllPhotos()
                    }
                ) {
                    Text("Clear Photos")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearPhotosDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDataDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDataDialog = false },
            title = { Text(if (isGuestMode) "Wipe All Local Data?" else "Delete All Saved Data?") },
            text = { Text("This removes your skin profile, routines, product library, progress logs, and private photos.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDataDialog = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRose)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDataDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReminderToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
