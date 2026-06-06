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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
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

/**
 * Screen exposing complete Ledger entries compiled across monthly encrypted files on memory.
 * Features inline filtering overlays, search queries and cash flow summary metrics cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    transactionsViewModel: TransactionsViewModel,
    onNavigateToAddTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by transactionsViewModel.uiState.collectAsState()
    val searchQuery by transactionsViewModel.searchQuery.collectAsState()
    val selectedMonth by transactionsViewModel.selectedMonth.collectAsState()

    val selectedAccountId by transactionsViewModel.selectedAccountId.collectAsState()
    val selectedCategoryId by transactionsViewModel.selectedCategoryId.collectAsState()
    val selectedType by transactionsViewModel.selectedType.collectAsState()

    // Query on startups
    LaunchedEffect(Unit) {
        transactionsViewModel.loadTransactions()
    }

    Scaffold(
        topBar = {
            SavixAppBar(
                title = "Secure Cash Ledger",
                actions = {
                    IconButton(onClick = onNavigateToAddTransaction) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add", tint = SavixPrimary)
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
            // A. Search Input bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { transactionsViewModel.updateSearchQuery(it) },
                placeholder = { Text("Search Swiggy, KFC, Amazon...", color = SavixTextMuted) },
                singleLine = true,
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = SavixTextSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { transactionsViewModel.updateSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = SavixTextSecondary)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            // B. Filter chips scrolls (Month, Type etc)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // 1. Months chips (May vs June 2026)
                item {
                    FilterChip(
                        selected = selectedMonth == 6,
                        onClick = { transactionsViewModel.changeMonth(6) },
                        label = { Text("June 2026") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SavixPrimaryDark,
                            selectedLabelColor = SavixTextBright,
                            containerColor = SavixSurface,
                            labelColor = SavixTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selectedMonth == 6, borderColor = SavixCardBorder, selectedBorderColor = SavixPrimary)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedMonth == 5,
                        onClick = { transactionsViewModel.changeMonth(5) },
                        label = { Text("May 2026") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SavixPrimaryDark,
                            selectedLabelColor = SavixTextBright,
                            containerColor = SavixSurface,
                            labelColor = SavixTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selectedMonth == 5, borderColor = SavixCardBorder, selectedBorderColor = SavixPrimary)
                    )
                }

                // 2. Debit/Credit toggles
                item {
                    FilterChip(
                        selected = selectedType == "debit",
                        onClick = {
                            if (selectedType == "debit") transactionsViewModel.filterByType(null)
                            else transactionsViewModel.filterByType("debit")
                        },
                        label = { Text("Expenses Only") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SavixPrimaryDark,
                            selectedLabelColor = SavixTextBright,
                            containerColor = SavixSurface,
                            labelColor = SavixTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selectedType == "debit", borderColor = SavixCardBorder, selectedBorderColor = SavixPrimary)
                    )
                }
                item {
                    FilterChip(
                        selected = selectedType == "credit",
                        onClick = {
                            if (selectedType == "credit") transactionsViewModel.filterByType(null)
                            else transactionsViewModel.filterByType("credit")
                        },
                        label = { Text("Income Only") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SavixPrimaryDark,
                            selectedLabelColor = SavixTextBright,
                            containerColor = SavixSurface,
                            labelColor = SavixTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selectedType == "credit", borderColor = SavixCardBorder, selectedBorderColor = SavixPrimary)
                    )
                }
            }

            // C. Live summary values rollup of current selection
            when (val state = uiState) {
                is TransactionsState.Loading -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        CircularProgressIndicator(color = SavixPrimary)
                    }
                }
                is TransactionsState.Error -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Text(text = state.message, color = SavixDebit, fontSize = 14.sp)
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
                                Text("TOTAL RECEIVED", color = SavixTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                                Text("TOTAL SPENT", color = SavixTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                AmountText(totalOutflow, "debit", style = SavixTextStyle.amountDebit)
                            }
                        }
                    }

                    // D. List of ledger rows
                    if (filteredTxs.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Text("No transactions match selections.", color = SavixTextSecondary)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredTxs) { tx ->
                                val matchedCat = categories.find { it.id == tx.categoryId }
                                TransactionRow(transaction = tx, category = matchedCat)
                                HorizontalDivider(color = SavixCardBorder, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
