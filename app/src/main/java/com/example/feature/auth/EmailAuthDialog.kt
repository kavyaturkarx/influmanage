package com.example.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import kotlinx.coroutines.launch

@Composable
fun EmailAuthDialog(
    initialSignUp: Boolean = false,
    title: String? = null,
    subtitle: String? = null,
    onBeforeAuth: (suspend () -> Unit)? = null,
    onAuthSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val scope = rememberCoroutineScope()

    var isSignUp by remember(initialSignUp) { mutableStateOf(initialSignUp) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title ?: if (isSignUp) "Create account" else "Sign in with email",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isLoading
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = ext.mutedText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InflumanageFilterChip(
                        label = "Sign In",
                        selected = !isSignUp,
                        onClick = {
                            isSignUp = false
                            errorMessage = null
                            infoMessage = null
                        },
                        testTag = "email_mode_signin_chip"
                    )
                    InflumanageFilterChip(
                        label = "Create Account",
                        selected = isSignUp,
                        onClick = {
                            isSignUp = true
                            errorMessage = null
                            infoMessage = null
                        },
                        testTag = "email_mode_signup_chip"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                InflumanageTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = "Email address",
                    placeholder = "you@example.com",
                    leadingIcon = Icons.Outlined.Email,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    testTag = "email_auth_input"
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Password",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_auth_input"),
                    placeholder = {
                        Text(
                            text = if (isSignUp) "At least 6 characters" else "Enter password",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = ext.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = ext.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = ext.champagneGold,
                        unfocusedBorderColor = ext.border,
                        cursorColor = ext.champagneGold
                    )
                )

                if (isSignUp) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Confirm password",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_password_auth_input"),
                        placeholder = {
                            Text(
                                text = "Re-enter password",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = ext.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = ext.champagneGold,
                            unfocusedBorderColor = ext.border,
                            cursorColor = ext.champagneGold
                        )
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                isLoading = true
                                scope.launch {
                                    val result = EmailAuthHelper.sendPasswordReset(email)
                                    isLoading = false
                                    when (result) {
                                        is EmailAuthResult.Success ->
                                            infoMessage = "Password reset link sent to ${email.trim()}."
                                        is EmailAuthResult.Error ->
                                            errorMessage = result.message
                                    }
                                }
                            },
                            enabled = !isLoading
                        ) {
                            Text(
                                text = "Forgot password?",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.champagneGold
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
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

                if (infoMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    InflumanageCard(
                        backgroundColor = ext.success.copy(alpha = 0.1f),
                        borderColor = ext.success.copy(alpha = 0.4f),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = infoMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.success
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                InflumanagePrimaryButton(
                    text = if (isSignUp) "Create Account" else "Sign In",
                    isLoading = isLoading,
                    onClick = {
                        errorMessage = null
                        infoMessage = null
                        if (isSignUp && password != confirmPassword) {
                            errorMessage = "Passwords do not match."
                            return@InflumanagePrimaryButton
                        }
                        isLoading = true
                        scope.launch {
                            val validationError = EmailAuthHelper.validateInputs(email, password, isSignUp)
                            if (validationError != null) {
                                isLoading = false
                                errorMessage = validationError
                                return@launch
                            }
                            onBeforeAuth?.invoke()
                            val result = if (isSignUp) {
                                EmailAuthHelper.registerWithEmail(email, password)
                            } else {
                                EmailAuthHelper.signInWithEmail(email, password)
                            }
                            isLoading = false
                            when (result) {
                                is EmailAuthResult.Success -> onAuthSuccess()
                                is EmailAuthResult.Error -> errorMessage = result.message
                            }
                        }
                    },
                    testTag = "email_auth_submit_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
