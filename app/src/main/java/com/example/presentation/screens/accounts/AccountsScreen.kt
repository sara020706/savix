package com.example.presentation.screens.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.utils.CurrencyFormatter
import com.example.domain.models.Account
import com.example.presentation.viewmodel.AccountsState
import com.example.presentation.viewmodel.AccountsViewModel
import com.example.presentation.widgets.*
import com.example.ui.theme.*

import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.MoreVert

/**
 * Screen presenting vertical lists of and details overlays for local capital holdings.
 * Features editing bounds for starting balances and new vault allocations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    accountsViewModel: AccountsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by accountsViewModel.uiState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var selectedAccountToEdit by remember { mutableStateOf<Account?>(null) }
    var showDeleteConfirmSheet by remember { mutableStateOf(false) }
    var selectedAccountToDelete by remember { mutableStateOf<Account?>(null) }
    var isSafeToDelete by remember { mutableStateOf(true) }

    // Forms states
    var accName by remember { mutableStateOf("") }
    var accType by remember { mutableStateOf("bank") } // "cash" | "bank" | "upi" | "credit" | "other"
    var accBalanceStr by remember { mutableStateOf("") }
    var accLimitStr by remember { mutableStateOf("") }
    var accDescription by remember { mutableStateOf("") }

    var typeDropdownExpanded by remember { mutableStateOf(false) }
    val typeOptions = listOf("cash", "bank", "upi", "credit", "other")

    // Fetch lists
    LaunchedEffect(Unit) {
        accountsViewModel.loadAccounts()
    }

    Scaffold(
        topBar = {
            SavixAppBar(
                title = "vaults & holdings",
                actions = {
                    IconButton(onClick = {
                        accName = ""
                        accType = "bank"
                        accBalanceStr = ""
                        accLimitStr = ""
                        accDescription = ""
                        showAddDialog = true
                    }) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "add account", tint = SavixPrimary)
                    }
                }
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is AccountsState.Loading -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        CircularProgressIndicator(color = SavixPrimary)
                    }
                }
                is AccountsState.Error -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Text(text = state.message.lowercase(), color = SavixDebit)
                    }
                }
                is AccountsState.Success -> {
                    val accountsList = state.accounts

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            Text(
                                text = "monitor active assets & cores",
                                style = SavixTextStyle.labelCaps,
                                color = SavixTextSecondary
                            )
                        }

                        items(accountsList) { acc ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, SavixCardBorder, RoundedCornerShape(12.dp))
                                    .background(SavixSurface, RoundedCornerShape(12.dp))
                                    .padding(16.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = acc.name.lowercase(),
                                            color = SavixTextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusPill(
                                            status = if (acc.type.equals("other", ignoreCase = true) && !acc.description.isNullOrEmpty()) {
                                                acc.description.lowercase()
                                            } else {
                                                acc.type.lowercase()
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AmountText(
                                        amount = acc.balance,
                                        type = if (acc.type.equals("credit", ignoreCase = true)) "debit" else null,
                                        style = SavixTextStyle.amountCard.copy(fontSize = 20.sp)
                                    )
                                    if (acc.type.lowercase() == "credit" && acc.creditLimit != null) {
                                        Text(
                                            text = "limit: ₹" + CurrencyFormatter.format(acc.creditLimit),
                                            color = SavixTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                var menuExpanded by remember { mutableStateOf(false) }
                                Box {
                                    IconButton(onClick = { menuExpanded = true }) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "options",
                                            tint = SavixTextSecondary
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false },
                                        modifier = Modifier.background(SavixSurface)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("edit", color = SavixTextPrimary) },
                                            onClick = {
                                                menuExpanded = false
                                                selectedAccountToEdit = acc
                                                accName = acc.name
                                                accType = acc.type
                                                accBalanceStr = acc.balance.toString()
                                                accLimitStr = (acc.creditLimit ?: 0.0).toString()
                                                accDescription = acc.description ?: ""
                                                showEditDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("delete", color = SavixDebit) },
                                            onClick = {
                                                menuExpanded = false
                                                selectedAccountToDelete = acc
                                                isSafeToDelete = accountsViewModel.checkAccountSafeToDelete(context, acc.id)
                                                showDeleteConfirmSheet = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // D. Create Dialog Overlay
        if (showAddDialog) {
            AlertDialog(
                containerColor = SavixSurfaceElevated,
                onDismissRequest = { showAddDialog = false },
                title = { Text("instantiate local vault", color = SavixTextBright) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = accName,
                            onValueChange = { accName = it },
                            placeholder = { Text("account nickname", color = SavixTextMuted) },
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

                        Spacer(modifier = Modifier.height(12.dp))

                        // Type dropdown selection selection
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = accType.lowercase(),
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = SavixTextSecondary) },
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
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { typeDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = typeDropdownExpanded,
                                onDismissRequest = { typeDropdownExpanded = false }
                            ) {
                                typeOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.lowercase(), color = SavixTextPrimary) },
                                        onClick = {
                                            accType = opt
                                            typeDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = accBalanceStr,
                            onValueChange = { accBalanceStr = it },
                            placeholder = { Text("initial ledger balance", color = SavixTextMuted) },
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

                        if (accType.lowercase() == "other") {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = accDescription,
                                onValueChange = { accDescription = it },
                                placeholder = { Text("describe asset type (e.g. gold, stocks)", color = SavixTextMuted) },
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
                        }

                        if (accType.lowercase() == "credit") {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = accLimitStr,
                                onValueChange = { accLimitStr = it },
                                placeholder = { Text("ultimate credit limit (inr)", color = SavixTextMuted) },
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
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val bal = accBalanceStr.toDoubleOrNull() ?: 0.0
                            val lim = accLimitStr.toDoubleOrNull()
                            if (accName.trim().isNotEmpty()) {
                                accountsViewModel.addAccount(
                                    name = accName.trim(),
                                    type = accType,
                                    balance = bal,
                                    creditLimit = lim,
                                    description = if (accType.lowercase() == "other") accDescription.trim().ifEmpty { null } else null
                                )
                                showAddDialog = false
                            }
                        }
                    ) {
                        Text("instantiate", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("cancel", color = SavixTextSecondary)
                    }
                }
            )
        }

        // E. Edit Dialog Overlay
        if (showEditDialog && selectedAccountToEdit != null) {
            AlertDialog(
                containerColor = SavixSurfaceElevated,
                onDismissRequest = { showEditDialog = false },
                title = { Text("mutate core parameters", color = SavixTextBright) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = accName,
                            onValueChange = { accName = it },
                            placeholder = { Text("account nickname", color = SavixTextMuted) },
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

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = accBalanceStr,
                            onValueChange = { accBalanceStr = it },
                            placeholder = { Text("balance level", color = SavixTextMuted) },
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

                        if (selectedAccountToEdit!!.type.lowercase() == "other") {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = accDescription,
                                onValueChange = { accDescription = it },
                                placeholder = { Text("describe asset type (e.g. gold, stocks)", color = SavixTextMuted) },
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
                        }

                        if (selectedAccountToEdit!!.type.lowercase() == "credit") {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = accLimitStr,
                                onValueChange = { accLimitStr = it },
                                placeholder = { Text("ultimate credit limit (inr)", color = SavixTextMuted) },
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
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val bal = accBalanceStr.toDoubleOrNull() ?: 0.0
                            val lim = accLimitStr.toDoubleOrNull()
                            if (accName.trim().isNotEmpty()) {
                                accountsViewModel.editAccount(
                                    id = selectedAccountToEdit!!.id,
                                    newName = accName.trim(),
                                    newBalance = bal,
                                    creditLimit = lim,
                                    description = if (selectedAccountToEdit!!.type.lowercase() == "other") accDescription.trim().ifEmpty { null } else null
                                )
                                showEditDialog = false
                            }
                        }
                    ) {
                        Text("commit mutation", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditDialog = false }) {
                        Text("cancel", color = SavixTextSecondary)
                    }
                }
            )
        }

        if (showDeleteConfirmSheet && selectedAccountToDelete != null) {
            val acc = selectedAccountToDelete!!

            ModalBottomSheet(
                onDismissRequest = { showDeleteConfirmSheet = false },
                containerColor = SavixSurfaceElevated
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Text(
                        text = "delete account",
                        color = SavixTextBright,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (!isSafeToDelete) {
                        Text(
                            text = "this account has existing transactions and cannot be deleted.",
                            color = SavixDebit,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { showDeleteConfirmSheet = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SavixPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("close", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = "delete ${acc.name.lowercase()}? this cannot be undone.",
                            color = SavixTextSecondary,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            GhostButton(
                                text = "cancel",
                                onClick = { showDeleteConfirmSheet = false },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Button(
                                onClick = {
                                    accountsViewModel.deleteAccount(context, acc.id)
                                    showDeleteConfirmSheet = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFEA4335),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                  Text("delete", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
