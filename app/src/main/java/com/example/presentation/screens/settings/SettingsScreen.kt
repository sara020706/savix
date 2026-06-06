package com.example.presentation.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.presentation.viewmodel.SessionViewModel
import com.example.presentation.viewmodel.SettingsState
import com.example.presentation.viewmodel.SettingsViewModel
import com.example.presentation.widgets.*
import com.example.ui.theme.*

/**
 * Screen containing configuration vectors, biometric triggers, offline key migrations and master purge actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    sessionViewModel: SessionViewModel,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val biometricEnabled by sessionViewModel.biometricEnabled.collectAsState()
    val autoLockTimeoutMinutes by sessionViewModel.autoLockTimeoutMinutes.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()

    // Form migration variables
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmNewPass by remember { mutableStateOf("") }

    var showPurgeConfirmationDialog by remember { mutableStateOf(false) }

    // Clear diagnostics on entry
    LaunchedEffect(Unit) {
        settingsViewModel.clearState()
    }

    Scaffold(
        topBar = { SavixAppBar(title = "System Configurations") },
        containerColor = SavixBackground,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // 1. Local-first security info
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = SavixSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, SavixGreenBorder, RoundedCornerShape(8.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PRIVACY FIRST PARADIGM", style = SavixTextStyle.labelCaps, color = SavixPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Savix is fully offline, secure-at-rest, and self-contained. There are no networks or cloud dependencies. Everything is AES-256 encrypted on this device.",
                        color = SavixTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            SectionHeader(text = "SECURITY LOCK TRIPS")

            // 2. Biometric simulated switch
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SavixSurface, RoundedCornerShape(8.dp))
                    .border(1.dp, SavixCardBorder, RoundedCornerShape(8.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null, tint = SavixPrimary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Biometric Unlock", color = SavixTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Enable instant local biometrics", color = SavixTextSecondary, fontSize = 12.sp)
                    }
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = { sessionViewModel.toggleBiometric(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SavixTextOnPrimary,
                        checkedTrackColor = SavixPrimary,
                        uncheckedThumbColor = SavixTextSecondary,
                        uncheckedTrackColor = SavixSurfaceElevated
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Auto lock dropdown selection
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SavixSurface, RoundedCornerShape(8.dp))
                    .border(1.dp, SavixCardBorder, RoundedCornerShape(8.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Auto Lock Idle Threshold", color = SavixTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Acquire lock when backgrounded", color = SavixTextSecondary, fontSize = 12.sp)
                }
                
                var lockDropdownExpanded by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { lockDropdownExpanded = true }) {
                        Text("$autoLockTimeoutMinutes Minutes", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = lockDropdownExpanded,
                        onDismissRequest = { lockDropdownExpanded = false },
                        modifier = Modifier.background(SavixSurfaceElevated).border(1.dp, SavixCardBorder)
                    ) {
                        listOf(1, 2, 5, 10).forEach { mins ->
                            DropdownMenuItem(
                                text = { Text("$mins Mins", color = SavixTextPrimary) },
                                onClick = {
                                    sessionViewModel.updateAutoLockTimeout(context, mins)
                                    lockDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            SectionHeader(text = "OFFLINE VAULT KEY RE-ENCRYPTION")

            // 4. Custom Re-keying Form Formations
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SavixSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SavixCardBorder, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Key, contentDescription = null, tint = SavixTextSecondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Re-key Security Master", color = SavixTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it },
                        placeholder = { Text("Enter Old Password", color = SavixTextMuted) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SavixTextPrimary,
                            unfocusedTextColor = SavixTextPrimary,
                            focusedContainerColor = SavixSurfaceElevated,
                            unfocusedContainerColor = SavixSurfaceElevated,
                            focusedBorderColor = SavixPrimary,
                            unfocusedBorderColor = SavixCardBorder
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        placeholder = { Text("Choose New Password (min 8)", color = SavixTextMuted) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SavixTextPrimary,
                            unfocusedTextColor = SavixTextPrimary,
                            focusedContainerColor = SavixSurfaceElevated,
                            unfocusedContainerColor = SavixSurfaceElevated,
                            focusedBorderColor = SavixPrimary,
                            unfocusedBorderColor = SavixCardBorder
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = confirmNewPass,
                        onValueChange = { confirmNewPass = it },
                        placeholder = { Text("Confirm New Password", color = SavixTextMuted) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SavixTextPrimary,
                            unfocusedTextColor = SavixTextPrimary,
                            focusedContainerColor = SavixSurfaceElevated,
                            unfocusedContainerColor = SavixSurfaceElevated,
                            focusedBorderColor = SavixPrimary,
                            unfocusedBorderColor = SavixCardBorder
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Diagnostic alerts logs inside panel
                    when (val st = settingsState) {
                        is SettingsState.Error -> {
                            Text(
                                text = st.message,
                                color = SavixDebit,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                        is SettingsState.Success -> {
                            Text(
                                text = st.message,
                                color = SavixPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                        is SettingsState.Loading -> {
                            CircularProgressIndicator(
                                color = SavixPrimary,
                                modifier = Modifier
                                    .size(24.dp)
                                    .padding(top = 10.dp)
                            )
                        }
                        else -> {}
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    PrimaryButton(
                        text = "RE-ENCRYPT ALL LOCAL FILES",
                        onClick = {
                            if (newPass != confirmNewPass) {
                                // Double match validation failure bypassed triggers
                                return@PrimaryButton
                            }
                            settingsViewModel.changeMasterPassword(context, oldPass, newPass)
                            // Clear forms inputs on successful commits
                            oldPass = ""
                            newPass = ""
                            confirmNewPass = ""
                        }
                    )
                }
            }

            SectionHeader(text = "DANGER CONSTRAINTS")

            // 5. PURGE MASTER BUTTON (Secured with interactive Alerts double confirmations)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SavixSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SavixDebit, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, tint = SavixDebit)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Purge Offline Vault", color = SavixDebit, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Permanently wipe all credentials, salts, transactions, and holdings from this telephone completely. This action CANNOT be reversed.",
                        color = SavixTextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { showPurgeConfirmationDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SavixDebit,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("WIPE ENCRYPTED SYSTEM", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // F. Force WIPE double confirmation Dialog
        if (showPurgeConfirmationDialog) {
            AlertDialog(
                containerColor = SavixSurfaceElevated,
                onDismissRequest = { showPurgeConfirmationDialog = false },
                title = { Text("Are you absolutely sure?", color = SavixTextBright, fontWeight = FontWeight.Bold) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = SavixDebit, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "This purges and wipes every local byte on disk. There is no cloud, meaning backups are nonexistent. You will lose your data forever.",
                            color = SavixTextSecondary,
                            fontSize = 14.sp
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            sessionViewModel.clearAllData(context)
                            showPurgeConfirmationDialog = false
                        }
                    ) {
                        Text("YES, CLEAR ALL", color = SavixDebit, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPurgeConfirmationDialog = false }) {
                        Text("CANCEL", color = SavixTextSecondary)
                    }
                }
            )
        }
    }
}
