package com.example.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageThemeTokens

@Composable
fun UpgradeAccountDialog(
    onBeforeAuthStart: suspend () -> Unit,
    onAuthCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val ext = InflumanageThemeTokens.colors

    var isGoogleLoading by remember { mutableStateOf(false) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isGoogleLoading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.goldTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = ext.champagneGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Create Your Free Account",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isGoogleLoading
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = ext.mutedText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Back up your workspace to the cloud and sync across devices. Your saved ideas, scripts, planner entries, growth records, brand deals, and finance logs will be safely migrated after sign-up.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    InflumanageCard(
                        backgroundColor = ext.error.copy(alpha = 0.08f),
                        borderColor = ext.error.copy(alpha = 0.4f),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.error
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                InflumanagePrimaryButton(
                    text = "Continue with Google",
                    isLoading = isGoogleLoading,
                    onClick = {
                        errorMessage = null
                        isGoogleLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignIn = onBeforeAuthStart,
                            onAuthSuccess = {
                                isGoogleLoading = false
                                onAuthCompleted()
                            },
                            onAuthError = { msg ->
                                isGoogleLoading = false
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                isGoogleLoading = false
                            }
                        )
                    },
                    testTag = "upgrade_google_button",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                InflumanageSecondaryButton(
                    text = "Register with Email",
                    leadingIcon = Icons.Outlined.Email,
                    enabled = !isGoogleLoading,
                    onClick = { showEmailDialog = true },
                    testTag = "upgrade_email_button",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Your local guest data stays intact until cloud migration succeeds and is verified.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }
        }
    }

    if (showEmailDialog) {
        EmailAuthDialog(
            initialSignUp = true,
            title = "Create your account",
            subtitle = "Your guest workspace will migrate once signed in.",
            onBeforeAuth = onBeforeAuthStart,
            onAuthSuccess = {
                showEmailDialog = false
                onAuthCompleted()
            },
            onDismiss = { showEmailDialog = false }
        )
    }
}
