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
    val uiState by accountsViewModel.uiState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var selectedAccountToEdit by remember { mutableStateOf<Account?>(null) }

    // Forms states
    var accName by remember { mutableStateOf("") }
    var accType by remember { mutableStateOf("bank") } // "cash" | "bank" | "upi" | "credit"
    var accBalanceStr by remember { mutableStateOf("") }
    var accLimitStr by remember { mutableStateOf("") }

    var typeDropdownExpanded by remember { mutableStateOf(false) }
    val typeOptions = listOf("cash", "bank", "upi", "credit")

    // Fetch lists
    LaunchedEffect(Unit) {
        accountsViewModel.loadAccounts()
    }

    Scaffold(
        topBar = {
            SavixAppBar(
                title = "Vaults & Holdings",
                actions = {
                    IconButton(onClick = {
                        accName = ""
                        accType = "bank"
                        accBalanceStr = ""
                        accLimitStr = ""
                        showAddDialog = true
                    }) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Account", tint = SavixPrimary)
                    }
                }
            )
        },
        containerColor = SavixBackground,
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
                        Text(text = state.message, color = SavixDebit)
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
                                text = "MONITOR ACTIVE ASSETS & CORES",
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
                                            text = acc.name,
                                            color = SavixTextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusPill(status = acc.type)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AmountText(
                                        amount = acc.balance,
                                        type = if (acc.type.equals("credit", ignoreCase = true)) "debit" else null,
                                        style = SavixTextStyle.amountCard.copy(fontSize = 20.sp)
                                    )
                                    if (acc.type.lowercase() == "credit" && acc.creditLimit != null) {
                                        Text(
                                            text = "Limit: ₹" + CurrencyFormatter.format(acc.creditLimit),
                                            color = SavixTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        selectedAccountToEdit = acc
                                        accName = acc.name
                                        accBalanceStr = acc.balance.toString()
                                        accLimitStr = (acc.creditLimit ?: 0.0).toString()
                                        showEditDialog = true
                                    }
                                ) {
                                    Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = SavixPrimaryLight)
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
                title = { Text("Instantiate Local Vault", color = SavixTextBright) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = accName,
                            onValueChange = { accName = it },
                            placeholder = { Text("Account Nickname", color = SavixTextMuted) },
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
                                value = accType.uppercase(),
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { typeDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = typeDropdownExpanded,
                                onDismissRequest = { typeDropdownExpanded = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .background(SavixSurface)
                                    .border(1.dp, SavixCardBorder, RoundedCornerShape(4.dp))
                            ) {
                                typeOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.uppercase(), color = SavixTextPrimary) },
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
                            placeholder = { Text("Initial Ledger Balance", color = SavixTextMuted) },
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

                        if (accType.lowercase() == "credit") {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = accLimitStr,
                                onValueChange = { accLimitStr = it },
                                placeholder = { Text("Ultimate Credit Limit (INR)", color = SavixTextMuted) },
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
                                accountsViewModel.addAccount(accName.trim(), accType, bal, lim)
                                showAddDialog = false
                            }
                        }
                    ) {
                        Text("INSTANTIATE", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("CANCEL", color = SavixTextSecondary)
                    }
                }
            )
        }

        // E. Edit Dialog Overlay
        if (showEditDialog && selectedAccountToEdit != null) {
            AlertDialog(
                containerColor = SavixSurfaceElevated,
                onDismissRequest = { showEditDialog = false },
                title = { Text("Mutate Core Parameters", color = SavixTextBright) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = accName,
                            onValueChange = { accName = it },
                            placeholder = { Text("Account Nickname", color = SavixTextMuted) },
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
                            placeholder = { Text("Balance Level", color = SavixTextMuted) },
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

                        if (selectedAccountToEdit!!.type.lowercase() == "credit") {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = accLimitStr,
                                onValueChange = { accLimitStr = it },
                                placeholder = { Text("Ultimate Credit Limit (INR)", color = SavixTextMuted) },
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
                                accountsViewModel.editAccount(selectedAccountToEdit!!.id, accName.trim(), bal, lim)
                                showEditDialog = false
                            }
                        }
                    ) {
                        Text("COMMIT MUTATION", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditDialog = false }) {
                        Text("CANCEL", color = SavixTextSecondary)
                    }
                }
            )
        }
    }
}
