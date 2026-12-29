package com.example.feature.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.common.AppPreferencesState
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageConfirmDialog
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.core.design.ThemeMode
import com.example.data.models.CreatorOptions
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferencesState,
    userEmail: String?,
    isGuest: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onToggleGoalReminders: (Boolean) -> Unit,
    onToggleContentReminders: (Boolean) -> Unit,
    onToggleDealReminders: (Boolean) -> Unit,
    onToggleWeeklySummary: (Boolean) -> Unit,
    onCreateAccount: () -> Unit,
    onExitGuestMode: () -> Unit,
    onClearGuestData: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccountData: () -> Unit,
    onBack: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val context = LocalContext.current
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showClearGuestDialog by remember { mutableStateOf(false) }
    var showExitGuestDialog by remember { mutableStateOf(false) }
    var notifPermissionMessage by remember { mutableStateOf<String?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notifPermissionMessage = null
            onToggleContentReminders(true)
        } else {
            notifPermissionMessage = "Notification permission denied. Enable notifications in Android Settings to receive reminders."
            onToggleContentReminders(false)
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InflumanageTopBar(
            title = "Settings",
            subtitle = "Preferences & account",
            onBackClick = onBack
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Theme
                item {
                    InflumanageCard {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Choose how INFLUMANAGE looks. Saved on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                InflumanageFilterChip(
                                    label = mode.label,
                                    selected = preferences.themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    testTag = "theme_chip_${mode.name.lowercase()}"
                                )
                            }
                        }
                    }
                }

                // Currency
                item {
                    InflumanageCard {
                        Text(
                            text = "Default currency",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Used across brand deals and creator finance (INR default).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreatorOptions.currencies.forEach { (code, label) ->
                                InflumanageFilterChip(
                                    label = label,
                                    selected = preferences.currencyCode == code,
                                    onClick = { onSelectCurrency(code) },
                                    testTag = "currency_chip_${code.lowercase()}"
                                )
                            }
                        }
                    }
                }

                // Notifications
                item {
                    InflumanageCard {
                        Text(
                            text = "Notifications & reminders",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Local WorkManager scheduling is active for Content Planner deadlines.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (notifPermissionMessage != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = notifPermissionMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.warning
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        ToggleRow("Daily creator goals", preferences.goalRemindersEnabled, onToggleGoalReminders)
                        HorizontalDivider(color = ext.border)
                        ToggleRow(
                            label = "Scheduled content deadlines",
                            checked = preferences.contentRemindersEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                                    != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notifPermissionMessage = null
                                    onToggleContentReminders(enabled)
                                }
                            }
                        )
                        HorizontalDivider(color = ext.border)
                        ToggleRow("Brand deal & payment reminders", preferences.dealRemindersEnabled, onToggleDealReminders)
                        HorizontalDivider(color = ext.border)
                        ToggleRow("Weekly progress summary", preferences.weeklySummaryEnabled, onToggleWeeklySummary)
                    }
                }

                // Subscription Plans (Architecture Ready — No simulated purchase)
                item {
                    InflumanageCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Plans (Planned)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            InflumanageStatusBadge(label = "BILLING LATER", isGold = true)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        PlanRow("Free", "Current workspace foundation")
                        PlanRow("Pro", "Proposed ₹199 / month — higher AI limits")
                        PlanRow("Studio", "Proposed ₹499 / month — advanced business suite")
                        Spacer(modifier = Modifier.height(6.dp))
                        if (isGuest) {
                            Text(
                                text = "Create an account to unlock and manage your premium subscription.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.champagneGold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            com.example.core.design.InflumanagePrimaryButton(
                                text = "Create Account",
                                onClick = onCreateAccount,
                                testTag = "plans_create_account_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(
                            text = "Google Play Billing will be integrated in a future milestone. No charges or simulated purchases occur here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                }

                // About & Account
                item {
                    InflumanageCard {
                        Text(
                            text = "Account & privacy",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                isGuest -> "Guest Account • Saved locally on this device (${preferences.guestAiUsageCount}/${preferences.guestAiUsageLimit} AI uses)"
                                userEmail != null -> "Signed in as $userEmail"
                                else -> "Signed in via Firebase Authentication"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "INFLUMANAGE v1.0 — Create. Manage. Grow.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (isGuest) {
                            com.example.core.design.InflumanagePrimaryButton(
                                text = "Create Account",
                                onClick = onCreateAccount,
                                testTag = "settings_create_account_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            InflumanageSecondaryButton(
                                text = "Continue as Guest",
                                onClick = onBack,
                                testTag = "settings_continue_guest_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            InflumanageSecondaryButton(
                                text = "Exit Guest Mode",
                                leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                                onClick = { showExitGuestDialog = true },
                                testTag = "exit_guest_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            InflumanageSecondaryButton(
                                text = "Clear Guest Data",
                                leadingIcon = Icons.Outlined.DeleteOutline,
                                onClick = { showClearGuestDialog = true },
                                testTag = "clear_guest_data_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            InflumanageSecondaryButton(
                                text = "Sign out",
                                leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                                onClick = { showLogoutDialog = true },
                                testTag = "logout_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            InflumanageSecondaryButton(
                                text = "Delete profile data",
                                leadingIcon = Icons.Outlined.DeleteOutline,
                                onClick = { showDeleteDialog = true },
                                testTag = "delete_account_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    if (showLogoutDialog) {
        InflumanageConfirmDialog(
            title = "Sign out?",
            message = "You can sign back in with Google anytime to access your saved creator profile.",
            confirmText = "Sign out",
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    if (showDeleteDialog) {
        InflumanageConfirmDialog(
            title = "Delete all creator data?",
            message = "This permanently deletes your profile, ideas, scripts, Creator Brain chats, planner items, tasks, growth snapshots, brand deals, and finance entries from Cloud Firestore, clears local reminders, and signs you out.",
            confirmText = "Delete data",
            destructive = true,
            onConfirm = {
                showDeleteDialog = false
                onDeleteAccountData()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showClearGuestDialog) {
        InflumanageConfirmDialog(
            title = "Clear Guest Data?",
            message = "Your saved ideas, scripts, schedules and other guest data will be permanently deleted from this device.",
            confirmText = "Clear Guest Data",
            destructive = true,
            onConfirm = {
                showClearGuestDialog = false
                onClearGuestData()
            },
            onDismiss = { showClearGuestDialog = false }
        )
    }

    if (showExitGuestDialog) {
        InflumanageConfirmDialog(
            title = "Exit Guest Mode?",
            message = "Your saved guest data will remain available on this device and will restore if you choose Continue as Guest again.",
            confirmText = "Exit Guest Mode",
            onConfirm = {
                showExitGuestDialog = false
                onExitGuestMode()
            },
            onDismiss = { showExitGuestDialog = false }
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ext.onCharcoal,
                checkedTrackColor = ext.champagneGold,
                uncheckedThumbColor = ext.mutedText,
                uncheckedTrackColor = ext.secondarySurface
            )
        )
    }
}

@Composable
private fun PlanRow(tier: String, description: String) {
    val ext = InflumanageThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = tier,
            style = MaterialTheme.typography.labelLarge,
            color = ext.champagneGold,
            modifier = Modifier.widthIn(min = 64.dp)
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
