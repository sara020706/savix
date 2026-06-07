package com.example.presentation.screens.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.models.Account
import com.example.domain.models.Category
import com.example.domain.models.Transaction
import com.example.presentation.viewmodel.TransactionsState
import com.example.presentation.viewmodel.TransactionsViewModel
import com.example.presentation.widgets.*
import com.example.ui.theme.*

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

/**
 * Screen exposing complete Ledger entries compiled across monthly encrypted files on memory.
 * Features inline filtering overlays, search queries and cash flow summary metrics cards.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TransactionsScreen(
    transactionsViewModel: TransactionsViewModel,
    onNavigateToAddTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentCal = remember { java.util.Calendar.getInstance() }
    val month1 = currentCal.get(java.util.Calendar.MONTH) + 1
    val year1 = currentCal.get(java.util.Calendar.YEAR)
    val label1 = ((currentCal.getDisplayName(java.util.Calendar.MONTH, java.util.Calendar.LONG, java.util.Locale.US) ?: "") + " " + year1).lowercase()

    val prevCal = remember {
        java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH, -1) }
    }
    val month2 = prevCal.get(java.util.Calendar.MONTH) + 1
    val year2 = prevCal.get(java.util.Calendar.YEAR)
    val label2 = ((prevCal.getDisplayName(java.util.Calendar.MONTH, java.util.Calendar.LONG, java.util.Locale.US) ?: "") + " " + year2).lowercase()

    val uiState by transactionsViewModel.uiState.collectAsState()
    val searchQuery by transactionsViewModel.searchQuery.collectAsState()
    val selectedMonth by transactionsViewModel.selectedMonth.collectAsState()

    val selectedAccountId by transactionsViewModel.selectedAccountId.collectAsState()
    val selectedCategoryId by transactionsViewModel.selectedCategoryId.collectAsState()
    val selectedType by transactionsViewModel.selectedType.collectAsState()

    var showDeleteConfirmSheet by remember { mutableStateOf(false) }
    var selectedTransactionToDelete by remember { mutableStateOf<Transaction?>(null) }

    var showEditDialog by remember { mutableStateOf(false) }
    var selectedTransactionToEdit by remember { mutableStateOf<Transaction?>(null) }

    // Edit Form states
    var editAmountStr by remember { mutableStateOf("") }
    var editType by remember { mutableStateOf("debit") }
    var editMerchant by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editMode by remember { mutableStateOf("upi") }
    var editDateStr by remember { mutableStateOf("") }
    var editSelectedAccount by remember { mutableStateOf<Account?>(null) }
    var editSelectedCategory by remember { mutableStateOf<Category?>(null) }

    var editAccountDropdownExpanded by remember { mutableStateOf(false) }
    var editCategoryDropdownExpanded by remember { mutableStateOf(false) }
    var editModeDropdownExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Query on startups
    LaunchedEffect(Unit) {
        transactionsViewModel.loadTransactions()
    }

    Scaffold(
        topBar = {
            SavixAppBar(
                title = "secure cash ledger",
                actions = {
                    IconButton(onClick = onNavigateToAddTransaction) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "add", tint = SavixPrimary)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // A. Compact Search and Dropdown Filter Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Reduced size Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { transactionsViewModel.updateSearchQuery(it) },
                    placeholder = { Text("search...", color = SavixTextMuted, fontSize = 13.sp) },
                    singleLine = true,
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = SavixTextSecondary, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { transactionsViewModel.updateSearchQuery("") }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "clear", tint = SavixTextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SavixTextPrimary,
                        unfocusedTextColor = SavixTextPrimary,
                        focusedContainerColor = SavixSurface,
                        unfocusedContainerColor = SavixSurface,
                        focusedBorderColor = SavixPrimary,
                        unfocusedBorderColor = SavixCardBorder
                    ),
                    shape = RoundedCornerShape(8.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(44.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Month dropdown selection
                var monthMenuExpanded by remember { mutableStateOf(false) }
                val selectedMonthLabel = if (selectedMonth == month1) label1 else label2
                
                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(44.dp)
                        .border(1.dp, SavixCardBorder, RoundedCornerShape(8.dp))
                        .background(SavixSurface, RoundedCornerShape(8.dp))
                        .clickable { monthMenuExpanded = true }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedMonthLabel,
                            color = SavixTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = SavixTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = monthMenuExpanded,
                        onDismissRequest = { monthMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(label1, fontSize = 13.sp, color = SavixTextPrimary) },
                            onClick = {
                                transactionsViewModel.changeYear(year1)
                                transactionsViewModel.changeMonth(month1)
                                monthMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(label2, fontSize = 13.sp, color = SavixTextPrimary) },
                            onClick = {
                                transactionsViewModel.changeYear(year2)
                                transactionsViewModel.changeMonth(month2)
                                monthMenuExpanded = false
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Type dropdown selection
                var typeMenuExpanded by remember { mutableStateOf(false) }
                val selectedTypeLabel = when (selectedType) {
                    "debit" -> "expenses"
                    "credit" -> "income"
                    else -> "all ledger"
                }

                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(44.dp)
                        .border(1.dp, SavixCardBorder, RoundedCornerShape(8.dp))
                        .background(SavixSurface, RoundedCornerShape(8.dp))
                        .clickable { typeMenuExpanded = true }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedTypeLabel,
                            color = SavixTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = SavixTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = typeMenuExpanded,
                        onDismissRequest = { typeMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("all ledger", fontSize = 13.sp, color = SavixTextPrimary) },
                            onClick = {
                                transactionsViewModel.filterByType(null)
                                typeMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("expenses", fontSize = 13.sp, color = SavixTextPrimary) },
                            onClick = {
                                transactionsViewModel.filterByType("debit")
                                typeMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("income", fontSize = 13.sp, color = SavixTextPrimary) },
                            onClick = {
                                transactionsViewModel.filterByType("credit")
                                typeMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // C. Live summary values rollup
            when (val state = uiState) {
                is TransactionsState.Loading -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        CircularProgressIndicator(color = SavixPrimary)
                    }
                }
                is TransactionsState.Error -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Text(text = state.message.lowercase(), color = SavixDebit, fontSize = 14.sp)
                    }
                }
                is TransactionsState.Success -> {
                    val filteredTxs = state.transactions
                    val accounts = state.accounts
                    val categories = state.categories

                    // Recalculate totals in real time on UI
                    var totalInflow = 0.0
                    var totalOutflow = 0.0
                    filteredTxs.forEach { tx ->
                        if (tx.type.equals("credit", ignoreCase = true)) {
                            totalInflow += tx.amount
                        } else {
                            totalOutflow += tx.amount
                        }
                    }

                    // Total Cards Banner
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, SavixCardBorder, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SavixSurface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("total received", color = SavixTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                AmountText(totalInflow, "credit", style = SavixTextStyle.amountCredit)
                            }
                        }
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, SavixCardBorder, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SavixSurface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("total spent", color = SavixTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                AmountText(totalOutflow, "debit", style = SavixTextStyle.amountDebit)
                            }
                        }
                    }

                    // D. List of ledger rows
                    if (filteredTxs.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Text("no transactions match selections.", color = SavixTextSecondary)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredTxs) { tx ->
                                val matchedCat = categories.find { it.id == tx.categoryId }
                                TransactionRow(
                                    transaction = tx,
                                    category = matchedCat,
                                    onClick = {
                                        selectedTransactionToEdit = tx
                                        editAmountStr = tx.amount.toString()
                                        editType = tx.type
                                        editMerchant = tx.merchant
                                        editDescription = tx.description
                                        editMode = tx.mode
                                        editDateStr = tx.date
                                        editSelectedAccount = accounts.find { it.id == tx.accountId }
                                        editSelectedCategory = categories.find { it.id == tx.categoryId }
                                        showEditDialog = true
                                    },
                                    onLongClick = {
                                        selectedTransactionToDelete = tx
                                        showDeleteConfirmSheet = true
                                    },
                                    onDeleteClick = {
                                        selectedTransactionToDelete = tx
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

    if (showDeleteConfirmSheet && selectedTransactionToDelete != null) {
        val tx = selectedTransactionToDelete!!
        val accounts = (uiState as? TransactionsState.Success)?.accounts ?: emptyList()
        val accountName = accounts.find { it.id == tx.accountId }?.name ?: "unknown account"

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
                    text = "delete transaction",
                    color = SavixTextBright,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "delete ${tx.merchant.lowercase()} ₹${com.example.core.utils.CurrencyFormatter.format(tx.amount)}? this will reverse the balance on ${accountName.lowercase()}.",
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
                            scope.launch {
                                transactionsViewModel.deleteTransaction(context, tx.id)
                                showDeleteConfirmSheet = false
                                snackbarHostState.showSnackbar("transaction deleted")
                            }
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

    if (showEditDialog && selectedTransactionToEdit != null) {
        val successState = uiState as? TransactionsState.Success
        if (successState != null) {
            val accounts = successState.accounts
            val categories = successState.categories
            val tx = selectedTransactionToEdit!!

            AlertDialog(
                containerColor = SavixSurfaceElevated,
                onDismissRequest = { showEditDialog = false },
                title = { Text("modify ledger entry", color = SavixTextBright, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // 1. Debit/Credit Selector Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .border(1.dp, SavixCardBorder, RoundedCornerShape(8.dp))
                                .background(SavixSurface, RoundedCornerShape(8.dp))
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        if (editType == "debit") SavixDebit else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { editType = "debit" }
                            ) {
                                Text(
                                    text = "debit/expense",
                                    color = if (editType == "debit") Color.White else SavixTextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    style = SavixTextStyle.labelCaps
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        if (editType == "credit") SavixPrimary else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { editType = "credit" }
                            ) {
                                Text(
                                    text = "credit/income",
                                    color = if (editType == "credit") Color.White else SavixTextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    style = SavixTextStyle.labelCaps
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = editAmountStr,
                            onValueChange = { editAmountStr = it },
                            label = { Text("amount (inr ₹)", color = SavixTextSecondary) },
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

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = editMerchant,
                            onValueChange = { editMerchant = it },
                            label = { Text("merchant/payee", color = SavixTextSecondary) },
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

                        // Source Account Dropdown
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = editSelectedAccount?.name?.lowercase() ?: "select vault account",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("source account", color = SavixTextSecondary) },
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
                                    .clickable { editAccountDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = editAccountDropdownExpanded,
                                onDismissRequest = { editAccountDropdownExpanded = false }
                            ) {
                                accounts.forEach { acc ->
                                    DropdownMenuItem(
                                        text = { Text(acc.name.lowercase(), color = SavixTextPrimary) },
                                        onClick = {
                                            editSelectedAccount = acc
                                            editAccountDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Category Dropdown - Conditional Label for Data Consistency
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val categoryLabel = if (editType == "credit") "income source category" else "budget category"
                            OutlinedTextField(
                                value = editSelectedCategory?.name?.lowercase() ?: "select category",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(categoryLabel, color = SavixTextSecondary) },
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
                                    .clickable { editCategoryDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = editCategoryDropdownExpanded,
                                onDismissRequest = { editCategoryDropdownExpanded = false }
                            ) {
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.name.lowercase(), color = SavixTextPrimary) },
                                        onClick = {
                                            editSelectedCategory = cat
                                            editCategoryDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Mode Dropdown
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = editMode.lowercase(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("payment mode", color = SavixTextSecondary) },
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
                                    .clickable { editModeDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = editModeDropdownExpanded,
                                onDismissRequest = { editModeDropdownExpanded = false }
                            ) {
                                listOf("upi", "cash", "card", "netbanking").forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.lowercase(), color = SavixTextPrimary) },
                                        onClick = {
                                            editMode = opt
                                            editModeDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = editDateStr,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("date", color = SavixTextSecondary) },
                                trailingIcon = { Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = "select date", tint = SavixTextSecondary) },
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
                                    .clickable { showDatePicker = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = editDescription,
                            onValueChange = { editDescription = it },
                            label = { Text("details/notes", color = SavixTextSecondary) },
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
                            val amount = editAmountStr.toDoubleOrNull() ?: 0.0
                            if (amount > 0 && editMerchant.trim().isNotEmpty() && editSelectedAccount != null && editSelectedCategory != null && editDateStr.split("-").size >= 3) {
                                val updatedTx = tx.copy(
                                    amount = amount,
                                    type = editType,
                                    merchant = editMerchant.trim(),
                                    description = editDescription.trim(),
                                    mode = editMode,
                                    date = editDateStr.trim(),
                                    accountId = editSelectedAccount!!.id,
                                    categoryId = editSelectedCategory!!.id
                                )
                                transactionsViewModel.editTransaction(context, tx, updatedTx)
                                showEditDialog = false
                            }
                        }
                    ) {
                        Text("save changes", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditDialog = false }) {
                        Text("cancel", color = SavixTextSecondary)
                    }
                }
            )

            if (showDatePicker) {
                SavixDatePickerDialog(
                    initialDateStr = editDateStr,
                    onDateSelected = { selectedDate ->
                        editDateStr = selectedDate
                    },
                    onDismiss = { showDatePicker = false }
                )
            }
        }
    }
}
