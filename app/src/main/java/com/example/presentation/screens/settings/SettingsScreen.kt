package com.example.presentation.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.example.domain.models.Category
import com.example.data.repositories.CategoryRepository
import com.example.data.repositories.SummaryRepository
import kotlinx.coroutines.launch
import com.example.presentation.viewmodel.SessionViewModel
import com.example.presentation.viewmodel.SettingsState
import com.example.presentation.viewmodel.SettingsViewModel
import com.example.presentation.viewmodel.CategoryViewModel
import com.example.presentation.viewmodel.CategoryState
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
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
    categoryViewModel: CategoryViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val biometricEnabled by sessionViewModel.biometricEnabled.collectAsState()
    val autoLockTimeoutMinutes by sessionViewModel.autoLockTimeoutMinutes.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val categoryState by categoryViewModel.uiState.collectAsState()

    var showAddCategorySheet by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }
    var newCatType by remember { mutableStateOf("need") } // "need" | "want" | "saving"
    var newCatColor by remember { mutableStateOf("#10B981") }
    var newCatIcon by remember { mutableStateOf("restaurant") }

    val colorOptions = listOf(
        "#10B981", "#3B82F6", "#EF4444", "#F59E0B", "#EC4899",
        "#06B6D4", "#8B5CF6", "#6366F1", "#F97316", "#9E9E9E"
    )

    val iconOptions = listOf(
        "restaurant" to Icons.Default.Restaurant,
        "directions_car" to Icons.Default.DirectionsCar,
        "home" to Icons.Default.Home,
        "movie" to Icons.Default.Movie,
        "shopping_bag" to Icons.Default.ShoppingBag,
        "savings" to Icons.Default.AccountBalance,
        "more_horiz" to Icons.Default.Paid
    )

    // Form migration variables
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmNewPass by remember { mutableStateOf("") }

    var showPurgeConfirmationDialog by remember { mutableStateOf(false) }

    // Biometric confirmation password dialog state
    var showBiometricPasswordDialog by remember { mutableStateOf(false) }
    var biometricConfirmPassword by remember { mutableStateOf("") }
    var biometricConfirmError by remember { mutableStateOf("") }

    var showImportPasswordDialog by remember { mutableStateOf(false) }
    var importBackupUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var importPassword by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    settingsViewModel.exportBackup(context, os)
                }
            } catch (e: Exception) {
                // Handled
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            importBackupUri = uri
            importPassword = ""
            showImportPasswordDialog = true
        }
    }

    // Clear diagnostics on entry
    LaunchedEffect(Unit) {
        settingsViewModel.clearState()
        categoryViewModel.loadCategories()
    }

    Scaffold(
        topBar = { SavixAppBar(title = "system configurations") },
        containerColor = Color.Transparent,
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
                    Text("privacy first paradigm", style = SavixTextStyle.labelCaps, color = SavixPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "savix is fully offline, secure-at-rest, and self-contained. there are no networks or cloud dependencies. everything is aes-256 encrypted on this device.",
                        color = SavixTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            SectionHeader(text = "security lock trips")

            // 2. Biometric Switch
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
                        Text("biometric unlock", color = SavixTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("enable instant local biometrics", color = SavixTextSecondary, fontSize = 12.sp)
                    }
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = { checked ->
                        if (checked) {
                            biometricConfirmPassword = ""
                            biometricConfirmError = ""
                            showBiometricPasswordDialog = true
                        } else {
                            sessionViewModel.toggleBiometric(context, false)
                        }
                    },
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
                    Text("auto lock idle threshold", color = SavixTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("acquire lock when backgrounded", color = SavixTextSecondary, fontSize = 12.sp)
                }
                
                var lockDropdownExpanded by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { lockDropdownExpanded = true }) {
                        Text("$autoLockTimeoutMinutes minutes", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = lockDropdownExpanded,
                        onDismissRequest = { lockDropdownExpanded = false },
                        modifier = Modifier.background(SavixSurfaceElevated).border(1.dp, SavixCardBorder)
                    ) {
                        listOf(1, 2, 5, 10).forEach { mins ->
                            DropdownMenuItem(
                                text = { Text("$mins mins", color = SavixTextPrimary) },
                                onClick = {
                                    sessionViewModel.updateAutoLockTimeout(context, mins)
                                    lockDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SectionHeader(text = "monthly category spending limits")

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SavixSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SavixCardBorder, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val scope = rememberCoroutineScope()
                    var editingCategory by remember { mutableStateOf<Category?>(null) }
                    var newLimitStr by remember { mutableStateOf("") }
                    var showLimitDialog by remember { mutableStateOf(false) }

                    when (val state = categoryState) {
                        is CategoryState.Loading -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = SavixPrimary)
                            }
                        }
                        is CategoryState.Error -> {
                            Text(text = state.message.lowercase(), color = SavixDebit, modifier = Modifier.padding(8.dp))
                        }
                        is CategoryState.Success -> {
                            val categoriesList = state.categories
                            categoriesList.forEachIndexed { idx, cat ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                editingCategory = cat
                                                newLimitStr = cat.budgetCap?.toString() ?: ""
                                                showLimitDialog = true
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(
                                                    Color(android.graphics.Color.parseColor(cat.colorHex)).copy(alpha = 0.2f),
                                                    RoundedCornerShape(8.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val vectorIcon = when (cat.icon) {
                                                "restaurant" -> Icons.Default.Restaurant
                                                "directions_car" -> Icons.Default.DirectionsCar
                                                "home" -> Icons.Default.Home
                                                "movie" -> Icons.Default.Movie
                                                "shopping_bag" -> Icons.Default.ShoppingBag
                                                "savings" -> Icons.Default.AccountBalance
                                                else -> Icons.Default.Paid
                                            }
                                            Icon(
                                                imageVector = vectorIcon,
                                                contentDescription = null,
                                                tint = Color(android.graphics.Color.parseColor(cat.colorHex)),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = cat.name.lowercase(),
                                                color = SavixTextPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(text = "type: ${cat.type}", color = SavixTextMuted, fontSize = 12.sp)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.clickable {
                                                editingCategory = cat
                                                newLimitStr = cat.budgetCap?.toString() ?: ""
                                                showLimitDialog = true
                                            }
                                        ) {
                                            Text(
                                                text = if (cat.budgetCap != null) com.example.core.utils.CurrencyFormatter.format(cat.budgetCap) else "unrestricted",
                                                color = if (cat.budgetCap != null) SavixPrimary else SavixTextSecondary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(text = "tap to set limit", color = SavixTextMuted, fontSize = 10.sp)
                                        }
                                        if (!cat.isDefault) {
                                            Spacer(modifier = Modifier.width(12.dp))
                                            IconButton(
                                                onClick = {
                                                    categoryViewModel.deleteCategory(context, cat.id)
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "delete category",
                                                    tint = SavixDebit,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (idx < categoriesList.size - 1) {
                                    HorizontalDivider(color = SavixCardBorder, thickness = 0.5.dp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    GhostButton(
                        text = "add custom category",
                        onClick = {
                            newCatName = ""
                            newCatType = "need"
                            newCatColor = "#10B981"
                            newCatIcon = "restaurant"
                            showAddCategorySheet = true
                        }
                    )

                    if (showLimitDialog && editingCategory != null) {
                        AlertDialog(
                            containerColor = SavixSurfaceElevated,
                            onDismissRequest = { showLimitDialog = false },
                            title = { Text("set budget limit for ${editingCategory!!.name.lowercase()}", color = SavixTextBright, fontWeight = FontWeight.Bold) },
                            text = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(text = "enter the maximum monthly spending cap. leave empty or set to 0 for unrestricted.", color = SavixTextSecondary, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = newLimitStr,
                                        onValueChange = { newLimitStr = it },
                                        placeholder = { Text("e.g. 5000", color = SavixTextMuted) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = SavixTextPrimary,
                                            unfocusedTextColor = SavixTextPrimary,
                                            focusedContainerColor = SavixSurface,
                                            unfocusedContainerColor = SavixSurface,
                                            focusedBorderColor = SavixPrimary,
                                            unfocusedBorderColor = SavixCardBorder
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        val cap = newLimitStr.toDoubleOrNull()
                                        val updatedCap = if (cap != null && cap > 0) cap else null
                                        categoryViewModel.updateCategoryLimit(editingCategory!!.id, updatedCap)
                                        showLimitDialog = false
                                    }
                                ) {
                                    Text("save limit", color = SavixPrimary, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showLimitDialog = false }) {
                                    Text("cancel", color = SavixTextSecondary)
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SectionHeader(text = "offline vault key re-encryption")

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
                        Text("re-key security master", color = SavixTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it },
                        placeholder = { Text("enter old password", color = SavixTextMuted) },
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
                        placeholder = { Text("choose new password (min 8)", color = SavixTextMuted) },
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
                        placeholder = { Text("confirm new password", color = SavixTextMuted) },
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
                                text = st.message.lowercase(),
                                color = SavixDebit,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                        is SettingsState.Success -> {
                            Text(
                                text = st.message.lowercase(),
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
                        text = "re-encrypt all local files",
                        onClick = {
                            if (newPass != confirmNewPass) {
                                return@PrimaryButton
                            }
                            settingsViewModel.changeMasterPassword(context, oldPass, newPass)
                            oldPass = ""
                            newPass = ""
                            confirmNewPass = ""
                        }
                    )
                }
            }

            SectionHeader(text = "vault backup / restore")

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SavixSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SavixCardBorder, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("export / import database", color = SavixTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "savix backups are fully encrypted. exporting generates a .savix zip file containing your account balances, categories, bills, and ledger transactions. importing overrides the current device data.",
                        color = SavixTextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            GhostButton(
                                text = "export backup",
                                onClick = {
                                    exportLauncher.launch("savix_backup_${System.currentTimeMillis() / 1000}.savix")
                                }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            PrimaryButton(
                                text = "import backup",
                                onClick = {
                                    importLauncher.launch("*/*")
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SectionHeader(text = "danger constraints")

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
                        Text("purge offline vault", color = SavixDebit, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "permanently wipe all credentials, salts, transactions, and holdings from this telephone completely. this action cannot be reversed.",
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
                        Text("wipe encrypted system", color = Color.White, fontWeight = FontWeight.Bold)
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
                title = { Text("are you absolutely sure?", color = SavixTextBright, fontWeight = FontWeight.Bold) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = SavixDebit, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "this purges and wipes every local byte on disk. there is no cloud, meaning backups are nonexistent. you will lose your data forever.",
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
                        Text("yes, clear all", color = SavixDebit, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPurgeConfirmationDialog = false }) {
                        Text("cancel", color = SavixTextSecondary)
                    }
                }
            )
        }

        // G. Biometric password confirmation Dialog
        if (showBiometricPasswordDialog) {
            AlertDialog(
                containerColor = SavixSurfaceElevated,
                onDismissRequest = { showBiometricPasswordDialog = false },
                title = { Text("confirm master password", color = SavixTextBright, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = "please verify your master password to enable and encrypt your secure biometric key.",
                            color = SavixTextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = biometricConfirmPassword,
                            onValueChange = { biometricConfirmPassword = it },
                            placeholder = { Text("master password", color = SavixTextMuted) },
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
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (biometricConfirmError.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = biometricConfirmError,
                                color = SavixDebit,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val derivedKey = com.example.data.crypto.CryptoService.verifyAndUnlock(context, biometricConfirmPassword)
                            if (derivedKey != null) {
                                com.example.data.crypto.BiometricKeyManager.encryptAndSavePassword(context, biometricConfirmPassword)
                                sessionViewModel.toggleBiometric(context, true)
                                showBiometricPasswordDialog = false
                            } else {
                                biometricConfirmError = "incorrect master password."
                            }
                        }
                    ) {
                        Text("confirm", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showBiometricPasswordDialog = false }
                    ) {
                        Text("cancel", color = SavixTextSecondary)
                    }
                }
            )
        if (showImportPasswordDialog) {
            AlertDialog(
                containerColor = SavixSurfaceElevated,
                onDismissRequest = { showImportPasswordDialog = false },
                title = { Text("enter backup password", color = SavixTextBright, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = "please enter the master password associated with this backup to decrypt and restore the vault.",
                            color = SavixTextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = importPassword,
                            onValueChange = { importPassword = it },
                            placeholder = { Text("backup password", color = SavixTextMuted) },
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
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val uri = importBackupUri
                            if (uri != null) {
                                try {
                                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                                        settingsViewModel.importBackup(context, inputStream, importPassword)
                                    }
                                } catch (e: Exception) {
                                    // Error message will be posted to ViewModel state
                                }
                            }
                            showImportPasswordDialog = false
                        }
                    ) {
                        Text("restore vault", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showImportPasswordDialog = false }
                    ) {
                        Text("cancel", color = SavixTextSecondary)
                    }
                }
            )
        }

        if (showAddCategorySheet) {
            ModalBottomSheet(
                onDismissRequest = { showAddCategorySheet = false },
                containerColor = SavixSurfaceElevated
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "add custom category",
                        color = SavixTextBright,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        placeholder = { Text("category name", color = SavixTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SavixTextPrimary,
                            unfocusedTextColor = SavixTextPrimary,
                            focusedContainerColor = SavixSurface,
                            unfocusedContainerColor = SavixSurface,
                            focusedBorderColor = SavixPrimary,
                            unfocusedBorderColor = SavixCardBorder
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(text = "category type", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("need", "want", "saving").forEach { typeOpt ->
                            val isSel = newCatType == typeOpt
                            FilterChip(
                                selected = isSel,
                                onClick = { newCatType = typeOpt },
                                label = { Text(typeOpt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SavixPrimaryLight.copy(alpha = 0.2f),
                                    selectedLabelColor = SavixPrimary,
                                    containerColor = SavixSurface,
                                    labelColor = SavixTextSecondary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(text = "select color", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        colorOptions.take(5).forEach { colorStr ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        Color(android.graphics.Color.parseColor(colorStr)),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .border(
                                        width = if (newCatColor == colorStr) 3.dp else 0.dp,
                                        color = if (newCatColor == colorStr) SavixTextBright else Color.Transparent,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { newCatColor = colorStr }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        colorOptions.drop(5).forEach { colorStr ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        Color(android.graphics.Color.parseColor(colorStr)),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .border(
                                        width = if (newCatColor == colorStr) 3.dp else 0.dp,
                                        color = if (newCatColor == colorStr) SavixTextBright else Color.Transparent,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { newCatColor = colorStr }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(text = "select icon", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        iconOptions.forEach { (iconStr, vector) ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (newCatIcon == iconStr) SavixPrimaryLight.copy(alpha = 0.2f) else SavixSurface,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        width = if (newCatIcon == iconStr) 2.dp else 1.dp,
                                        color = if (newCatIcon == iconStr) SavixPrimary else SavixCardBorder,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { newCatIcon = iconStr }
                            ) {
                                Icon(
                                    imageVector = vector,
                                    contentDescription = null,
                                    tint = if (newCatIcon == iconStr) SavixPrimary else SavixTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    PrimaryButton(
                        text = "create category",
                        onClick = {
                            if (newCatName.trim().isNotEmpty()) {
                                categoryViewModel.addCategory(
                                    name = newCatName.trim(),
                                    type = newCatType,
                                    budgetCap = null,
                                    colorHex = newCatColor,
                                    icon = newCatIcon
                                )
                                showAddCategorySheet = false
                            }
                        }
                    )
                }
            }
        }
    }
}
