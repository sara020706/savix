package com.example.presentation.screens.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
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
import com.example.ui.theme.*

/**
 * Onboarding screen displayed on very first launch. Guides the user to formulate their offline Master Password.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    sessionViewModel: SessionViewModel,
    onOnboardCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val errorState by sessionViewModel.errorState.collectAsState()
    val successState by sessionViewModel.successState.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SavixSurfaceDim)
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing) // Avoid camera notch clippings
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
        ) {
            // A. Logo Wordmark + Tagline
            Text(
                text = "SAVIX",
                fontSize = 44.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp,
                style = androidx.compose.ui.text.TextStyle(
                    brush = GeminiGradient
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Your money. Only yours.",
                color = SavixTextSecondary,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(42.dp))

            // B. Interactive Input Fields
            Text(
                text = "CHOOSE MASTER PASSWORD",
                style = SavixTextStyle.labelCaps,
                color = SavixTextMuted,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("At least 8 characters", color = SavixTextMuted) },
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

            Text(
                text = "CONFIRM PASSWORD",
                style = SavixTextStyle.labelCaps,
                color = SavixTextMuted,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                placeholder = { Text("Re-enter master password", color = SavixTextMuted) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SavixTextPrimary,
                    unfocusedTextColor = SavixTextPrimary,
                    focusedContainerColor = SavixSurface,
                    unfocusedContainerColor = SavixSurface,
                    focusedBorderColor = SavixPrimary,
                    unfocusedBorderColor = SavixCardBorder
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // C. Error Notifications
            errorState?.let { err ->
                Text(
                    text = err,
                    color = SavixDebit,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            // D. CTA Submission triggers
            PrimaryButton(
                text = "INITIATE VAULT CRYPTO",
                onClick = {
                    if (password != confirmPassword) {
                        sessionViewModel.setupMasterPassword(context, "") // Triggers field clear/validation
                        // Explicit validation fail
                        return@PrimaryButton
                    }
                    if (sessionViewModel.setupMasterPassword(context, password)) {
                        onOnboardCompleted()
                    }
                }
            )
        }

        // E. Footer Guard indicators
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
                text = "END-TO-END ENCRYPTED",
                style = SavixTextStyle.labelCaps,
                color = SavixTextMuted
            )
        }
    }
}
