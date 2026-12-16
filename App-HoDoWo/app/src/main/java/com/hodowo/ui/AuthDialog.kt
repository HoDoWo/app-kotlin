package com.hodowo.ui

import androidx.compose.ui.res.stringResource
import com.hodowo.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.hodowo.data.AuthManager
import com.hodowo.ui.accessibility.windowColourVisionFilter
import com.hodowo.ui.theme.Primary
import kotlinx.coroutines.launch
import com.hodowo.ui.components.initialFocusWithKeyboard
import androidx.compose.ui.text.input.ImeAction

@Composable
fun AuthDialog(
    authManager: AuthManager,
    onDismiss: () -> Unit,
    /** Called after signing out, so the app can go back to the login screen. */
    onSignedOut: () -> Unit = {}
) {
    val currentUser by authManager.currentUser.collectAsState()
    val scope = rememberCoroutineScope()

    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    // Read here: the click handlers below are not composable.
    val missingFieldsMessage = stringResource(R.string.auth_dialog_missing_fields)
    val passwordsDifferMessage = stringResource(R.string.auth_error_passwords_differ)
    val authFailedMessage = stringResource(R.string.auth_dialog_failed)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = if (currentUser != null && !authManager.isAnonymous) stringResource(R.string.auth_dialog_account_title)
                    else if (isSignUp) stringResource(R.string.auth_dialog_create_title) else stringResource(R.string.auth_dialog_sign_in_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentUser != null && !authManager.isAnonymous) {
                    // Logged in state
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp).semantics(mergeDescendants = true) {}) {
                            Text(
                                text = stringResource(R.string.auth_dialog_signed_in_as),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = currentUser?.email ?: stringResource(R.string.profile_user_fallback),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            authManager.signOut()
                            onSignedOut()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.profile_sign_out))
                    }
                } else {
                    // Sign in / Sign up form
                    if (authManager.isAnonymous) {
                        Text(
                            text = stringResource(R.string.auth_dialog_guest_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    errorMessage?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            // Sign-in failed: the user cannot go on until they read it.
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorMessage = null },
                        label = { Text(stringResource(R.string.auth_email)) },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        singleLine = true,
                        // Next / Tab go field to field in the order shown (#227); with a
                        // hardware keyboard the dialog opens with the focus here.
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        modifier = Modifier.initialFocusWithKeyboard().fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMessage = null },
                        label = { Text(stringResource(R.string.auth_password)) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false, // Disables autocorrect and caching for security
                            imeAction = if (isSignUp) ImeAction.Next else ImeAction.Done
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isSignUp) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; errorMessage = null },
                            label = { Text(stringResource(R.string.auth_confirm_password)) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (email.isBlank() || password.isBlank()) {
                                errorMessage = missingFieldsMessage
                                return@Button
                            }
                            if (isSignUp && password != confirmPassword) {
                                errorMessage = passwordsDifferMessage
                                return@Button
                            }

                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                try {
                                    if (isSignUp) {
                                        authManager.signUp(email, password)
                                    } else {
                                        authManager.signIn(email, password)
                                    }
                                    isLoading = false
                                    onDismiss()
                                } catch (e: Exception) {
                                    isLoading = false
                                    errorMessage = e.message ?: authFailedMessage
                                }
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        val submitLabel = if (isSignUp) stringResource(R.string.auth_dialog_sign_up) else stringResource(R.string.auth_dialog_sign_in)
                        if (isLoading) {
                            // Keeps the button named while the spinner replaces its text.
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.height(20.dp).width(20.dp).semantics { contentDescription = submitLabel },
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(submitLabel)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                isSignUp = !isSignUp
                                errorMessage = null
                            }
                        ) {
                            Text(
                                text = if (isSignUp) stringResource(R.string.auth_switch_to_login) else stringResource(R.string.auth_dialog_switch_to_register),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close))
            }
        },
        modifier = Modifier.windowColourVisionFilter()
    )
}
