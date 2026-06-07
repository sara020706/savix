package com.example.presentation.screens.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.presentation.viewmodel.SessionViewModel
import com.example.presentation.widgets.PrimaryButton
import com.example.presentation.widgets.SavixLogo
import com.example.ui.theme.*

/**
 * Lock Screen presenting returning users with password validation or biometric scanning triggers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockScreen(
    sessionViewModel: SessionViewModel,
    onUnlockCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val errorState by sessionViewModel.errorState.collectAsState()
    val biometricEnabled by sessionViewModel.biometricEnabled.collectAsState()

    val lockoutEndTime by sessionViewModel.lockoutEndTime.collectAsState()
    val isLockedOut = lockoutEndTime > System.currentTimeMillis()

    // Countdown timer for lockout display
    var lockoutRemainingSeconds by remember { mutableStateOf(0L) }
    LaunchedEffect(lockoutEndTime) {
        if (lockoutEndTime > 0L) {
            while (true) {
                val remaining = (lockoutEndTime - System.currentTimeMillis()) / 1000
                if (remaining <= 0) {
                    lockoutRemainingSeconds = 0
                    break
                }
                lockoutRemainingSeconds = remaining
                kotlinx.coroutines.delay(1000L)
            }
        } else {
            lockoutRemainingSeconds = 0
        }
    }

    // Clean errors upon initial display
    LaunchedEffect(Unit) {
        sessionViewModel.clearErrors()
    }

    // Auto-trigger biometrics if enabled
    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) {
            val activity = context as? androidx.fragment.app.FragmentActivity
            if (activity != null) {
                showBiometricPrompt(
                    context = activity,
                    onSuccess = { masterPassword ->
                        if (sessionViewModel.unlockWithPassword(context, masterPassword)) {
                            onUnlockCompleted()
                        }
                    },
                    onFailure = {
                        // Biometric authentication failed
                    }
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SavixSurfaceDim)
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
        ) {
            // A. Logo header
            SavixLogo()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "your money. only yours.",
                color = SavixTextSecondary,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(42.dp))

            // B. Password input
            Text(
                text = "enter secure key",
                style = SavixTextStyle.labelCaps,
                color = SavixTextMuted,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("master password", color = SavixTextMuted) },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SavixTextPrimary,
                    unfocusedTextColor = SavixTextPrimary,
                    focusedContainerColor = SavixSurface,
                    unfocusedContainerColor = SavixSurface,
                    focusedBorderColor = SavixPrimary,
                    unfocusedBorderColor = SavixCardBorder
                ),
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(imageVector = image, contentDescription = "Toggle password visibility", tint = SavixTextSecondary)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Lockout warning
            if (isLockedOut && lockoutRemainingSeconds > 0) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0x30FF5252)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = SavixDebit,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "locked out \u2014 try again in ${lockoutRemainingSeconds}s",
                            color = SavixDebit,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // C. Diagnostics / Authentication Warnings
            errorState?.let { err ->
                Text(
                    text = err.lowercase(),
                    color = SavixDebit,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            // D. Unlock actions Row (Support side-by-side Biometrics when configured)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // If biometrics is fully enabled, render a nice fingerprint scanner button
                if (biometricEnabled) {
                    IconButton(
                        onClick = {
                            val activity = context as? androidx.fragment.app.FragmentActivity
                            if (activity != null) {
                                showBiometricPrompt(
                                    context = activity,
                                    onSuccess = { masterPassword ->
                                        if (sessionViewModel.unlockWithPassword(context, masterPassword)) {
                                            onUnlockCompleted()
                                        }
                                    },
                                    onFailure = {
                                        // Biometric authentication failed or password not saved
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .background(SavixSurface, RoundedCornerShape(8.dp))
                            .border(1.dp, SavixCardBorder, RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "simulate biometric unlock",
                            tint = SavixPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Box(modifier = Modifier.weight(1f)) {
                    PrimaryButton(
                        text = if (isLockedOut) "locked" else "unlock secure vault",
                        onClick = {
                            if (!isLockedOut) {
                                if (sessionViewModel.unlockWithPassword(context, password)) {
                                    if (biometricEnabled) {
                                        com.example.data.crypto.BiometricKeyManager.encryptAndSavePassword(context, password)
                                    }
                                    onUnlockCompleted()
                                }
                            }
                        },
                        enabled = !isLockedOut
                    )
                }
            }
        }

        // E. Safeguard seals
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = SavixTextMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "end-to-end encrypted",
                style = SavixTextStyle.labelCaps,
                color = SavixTextMuted
            )
        }
    }
}

private fun showBiometricPrompt(
    context: androidx.fragment.app.FragmentActivity,
    onSuccess: (String) -> Unit,
    onFailure: () -> Unit
) {
    val executor = androidx.core.content.ContextCompat.getMainExecutor(context)
    val biometricPrompt = androidx.biometric.BiometricPrompt(
        context,
        executor,
        object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onFailure()
            }

            override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                val password = com.example.data.crypto.BiometricKeyManager.getDecryptedPassword(context)
                if (password != null) {
                    onSuccess(password)
                } else {
                    onFailure()
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onFailure()
            }
        }
    )

    val promptInfo = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
        .setTitle("unlock savix")
        .setSubtitle("confirm your biometrics to access your secure vault")
        .setNegativeButtonText("use password")
        .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
        .build()

    biometricPrompt.authenticate(promptInfo)
}
