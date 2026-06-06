package com.example.presentation.screens.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repositories.AccountRepository
import com.example.data.repositories.CategoryRepository
import com.example.domain.models.Account
import com.example.domain.models.Category
import com.example.domain.models.Transaction
import com.example.presentation.viewmodel.DashboardViewModel
import com.example.presentation.widgets.PrimaryButton
import com.example.presentation.widgets.SavixAppBar
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * High-fidelity form logging financial events (credits vs debits) and committing them to the security pipelines.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    dashboardViewModel: DashboardViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    // Form states
    var amountStr by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("debit") } // "debit" | "credit"
    var mode by remember { mutableStateOf("upi") } // "upi" | "cash" | "card" | "netbanking"
    var merchant by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    // Dropdowns data state limits
    val accountsList = remember { AccountRepository.loadAccounts() }
    val categoriesList = remember { CategoryRepository.loadCategories() }

    var selectedAccount by remember { mutableStateOf(accountsList.firstOrNull()) }
    var selectedCategory by remember { mutableStateOf(categoriesList.firstOrNull()) }

    var accDropdownExpanded by remember { mutableStateOf(false) }
    var catDropdownExpanded by remember { mutableStateOf(false) }
    var modeDropdownExpanded by remember { mutableStateOf(false) }

    val modeOptions = listOf("upi", "cash", "card", "netbanking")

    Scaffold(
        topBar = {
            SavixAppBar(
                title = "log local transaction",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "back", tint = SavixTextBright)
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
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // 1. Transaction Type Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .border(1.dp, SavixCardBorder, RoundedCornerShape(8.dp))
                    .background(SavixSurface, RoundedCornerShape(8.dp))
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (type == "debit") SavixDebit else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { type = "debit" }
                ) {
                    Text(
                        text = "debit/expense",
                        color = if (type == "debit") Color.White else SavixTextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        style = SavixTextStyle.labelCaps
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (type == "credit") SavixPrimary else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { type = "credit" }
                ) {
                    Text(
                        text = "credit/income",
                        color = if (type == "credit") Color.White else SavixTextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        style = SavixTextStyle.labelCaps
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Numerical Input Value (Amount in Rupees)
            Text(text = "amount (inr ₹)", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it },
                placeholder = { Text("0.00", color = SavixTextMuted) },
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
                textStyle = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Merchant nick
            Text(text = "merchant/payee", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                placeholder = { Text("e.g., dinner, subscription, utility bills", color = SavixTextMuted) },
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

            // 4. Source account selection Dropdown
            Text(text = "source account/wallet", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedAccount?.name?.lowercase() ?: "select vault account",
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
                        .clickable { accDropdownExpanded = true }
                )
                // Expanded Overlay Menu
                DropdownMenu(
                    expanded = accDropdownExpanded,
                    onDismissRequest = { accDropdownExpanded = false }
                ) {
                    accountsList.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text("${acc.name} (${acc.type.lowercase()})".lowercase(), color = SavixTextPrimary) },
                            onClick = {
                                selectedAccount = acc
                                accDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Category budget selection Dropdown
            Text(text = "budget category", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedCategory?.name?.lowercase() ?: "select budget cap",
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
                        .clickable { catDropdownExpanded = true }
                )
                DropdownMenu(
                    expanded = catDropdownExpanded,
                    onDismissRequest = { catDropdownExpanded = false }
                ) {
                    categoriesList.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name.lowercase(), color = SavixTextPrimary) },
                            onClick = {
                                selectedCategory = cat
                                catDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Payment Modes selection Dropdown
            Text(text = "payment mode", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = mode.lowercase(),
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
                        .clickable { modeDropdownExpanded = true }
                )
                DropdownMenu(
                    expanded = modeDropdownExpanded,
                    onDismissRequest = { modeDropdownExpanded = false }
                ) {
                    modeOptions.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt.lowercase(), color = SavixTextPrimary) },
                            onClick = {
                                mode = opt
                                modeDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 7. Context specs
            Text(text = "details/notes (optional)", style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text("e.g., dinner with family or fuel refills", color = SavixTextMuted) },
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

            Spacer(modifier = Modifier.height(32.dp))

            // 8. Log local details
            PrimaryButton(
                text = "log local transaction",
                onClick = {
                    val amount = amountStr.toDoubleOrNull() ?: 0.0
                    if (amount <= 0.0 || merchant.trim().isEmpty() || selectedAccount == null || selectedCategory == null) {
                        return@PrimaryButton
                    }

                    val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val utcDf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                    val today = df.format(Date())
                    val utcNow = utcDf.format(Date())

                    val tx = Transaction(
                        id = UUID.randomUUID().toString(),
                        amount = amount,
                        type = type,
                        mode = mode,
                        merchant = merchant.trim(),
                        description = description.trim().ifEmpty { "cash ledger log" },
                        notes = null,
                        accountId = selectedAccount!!.id,
                        categoryId = selectedCategory!!.id,
                        date = today,
                        createdAt = utcNow
                    )

                    dashboardViewModel.addTransaction(tx)
                    onNavigateBack()
                }
            )
        }
    }
}
