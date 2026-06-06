package com.example.presentation.screens.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.utils.CurrencyFormatter
import com.example.domain.models.Account
import com.example.domain.models.Bill
import com.example.domain.models.Category
import com.example.presentation.viewmodel.BillsState
import com.example.presentation.viewmodel.BillsViewModel
import com.example.presentation.widgets.*
import com.example.ui.theme.*

import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.MoreVert

/**
 * Screen orchestrating dynamic bill calendars, recharge alerts, subscription trackers,
 * and advanced collateralized EMI Loan parameters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsScreen(
    billsViewModel: BillsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by billsViewModel.uiState.collectAsState()
    val filterType by billsViewModel.filterType.collectAsState()

    var showPayDialog by remember { mutableStateOf(false) }
    var selectedBillToPay by remember { mutableStateOf<Bill?>(null) }
    var selectedAccountToPayFrom by remember { mutableStateOf<Account?>(null) }
    var accountDropdownExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmSheet by remember { mutableStateOf(false) }
    var selectedBillToDelete by remember { mutableStateOf<Bill?>(null) }

    // Trigger loads
    LaunchedEffect(Unit) {
        billsViewModel.loadBills()
    }

    Scaffold(
        topBar = {
            SavixAppBar(title = "billing & credit emis")
        },
        containerColor = SavixBackground,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // A. Type Filters Scrolls
            val filters = listOf("all", "recharge", "subscription", "utility", "loan")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filters) { filterStr ->
                    val isSelected = filterType.lowercase() == filterStr.lowercase()
                    FilterChip(
                        selected = isSelected,
                        onClick = { billsViewModel.updateFilter(filterStr) },
                        label = { Text(filterStr.lowercase()) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SavixPrimaryLight.copy(alpha = 0.2f),
                            selectedLabelColor = SavixPrimary,
                            containerColor = SavixSurface,
                            labelColor = SavixTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = SavixCardBorder,
                            selectedBorderColor = SavixPrimary
                        )
                    )
                }
            }

            // B. Aggregate Metrics Header Card
            when (val state = uiState) {
                is BillsState.Loading -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        CircularProgressIndicator(color = SavixPrimary)
                    }
                }
                is BillsState.Error -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Text(state.message.lowercase(), color = SavixDebit, fontSize = 14.sp)
                    }
                }
                is BillsState.Success -> {
                    val bills = state.bills
                    val accounts = state.accounts
                    val categories = state.categories

                    // Render Total Outstanding banner
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .border(1.dp, SavixCardBorder, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SavixSurface)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(SavixPrimaryLight.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            ) {
                                Icon(imageVector = Icons.Default.Receipt, contentDescription = null, tint = SavixPrimary)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "outstanding billing duos",
                                    style = SavixTextStyle.labelCaps,
                                    color = SavixTextSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    AmountText(
                                        amount = state.totalUnpaidAmount,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "due across ${state.unpaidCount} billings",
                                        color = SavixTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // C. Feed Lists
                    if (bills.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Text("no billing cycles scheduled in this category.", color = SavixTextSecondary)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(bills) { bill ->
                                val isPaid = bill.status.lowercase() == "paid"

                                if (bill.type.lowercase().trim() == "loan") {
                                    // 1. ADVANCED EMI LOAN DETAILED CARD
                                    val principalAmt = bill.principal ?: 500000.0
                                    val remainingYears = (bill.remainingEmis ?: 48)
                                    val totalYears = (bill.tenureMonths ?: 60)
                                    val interest = bill.interestRate ?: 8.5
                                    val lender = bill.lender ?: "lender"
                                    
                                    val emisPaid = totalYears - remainingYears
                                    val paidPrincipalRatio = emisPaid.toFloat() / totalYears.toFloat()

                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = SavixSurface),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, SavixCardBorder, RoundedCornerShape(16.dp))
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column {
                                                    Text(text = lender.lowercase(), style = SavixTextStyle.labelCaps, color = SavixPrimary)
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(text = bill.name.lowercase(), color = SavixTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    StatusPill(status = bill.status.lowercase())
                                                    Spacer(modifier = Modifier.width(4.dp))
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
                                                                }
                                                            )
                                                            if (bill.status.lowercase() != "paid") {
                                                                DropdownMenuItem(
                                                                    text = { Text("mark as paid", color = SavixPrimary) },
                                                                    onClick = {
                                                                        menuExpanded = false
                                                                        selectedBillToPay = bill
                                                                        selectedAccountToPayFrom = accounts.firstOrNull()
                                                                        showPayDialog = true
                                                                    }
                                                                )
                                                            }
                                                            DropdownMenuItem(
                                                                text = { Text("delete", color = SavixDebit) },
                                                                onClick = {
                                                                    menuExpanded = false
                                                                    selectedBillToDelete = bill
                                                                    showDeleteConfirmSheet = true
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(14.dp))

                                            // EMI configurations grid
                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("emi amount", fontSize = 10.sp, color = SavixTextSecondary)
                                                    AmountText(amount = bill.amount, style = SavixTextStyle.amountDebit)
                                                }
                                                Column(modifier = Modifier.weight(1.0f)) {
                                                    Text("interest rate", fontSize = 10.sp, color = SavixTextSecondary)
                                                    Text("$interest% p.a.", color = SavixTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                }
                                                Column(modifier = Modifier.weight(1.0f)) {
                                                    Text("tenure remaining", fontSize = 10.sp, color = SavixTextSecondary)
                                                    Text("$remainingYears/$totalYears mos", color = SavixTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(14.dp))

                                            // Repayment progress outlines
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text("principal repaid", fontSize = 11.sp, color = SavixTextSecondary)
                                                    Text(
                                                        text = "${((paidPrincipalRatio) * 100).toInt()}% paid",
                                                        fontSize = 11.sp,
                                                        color = SavixTextSecondary
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                LinearProgressIndicator(
                                                    progress = { paidPrincipalRatio },
                                                    color = SavixPrimary,
                                                    trackColor = SavixSurfaceElevated,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                )
                                            }

                                            if (!isPaid) {
                                                Spacer(modifier = Modifier.height(16.dp))
                                                PrimaryButton(
                                                    text = "pay monthly emi",
                                                    onClick = {
                                                        selectedBillToPay = bill
                                                        selectedAccountToPayFrom = accounts.firstOrNull()
                                                        showPayDialog = true
                                                    }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // 2. STANDARD SUBSCRIPTION / RECHARGE UTILITY CARDS
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = SavixSurface),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, SavixCardBorder, RoundedCornerShape(16.dp))
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column {
                                                    Text(text = bill.type.lowercase(), style = SavixTextStyle.labelCaps, color = SavixTextSecondary)
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(text = bill.name.lowercase(), color = SavixTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    StatusPill(status = bill.status.lowercase())
                                                    Spacer(modifier = Modifier.width(4.dp))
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
                                                                }
                                                            )
                                                            if (bill.status.lowercase() != "paid") {
                                                                DropdownMenuItem(
                                                                    text = { Text("mark as paid", color = SavixPrimary) },
                                                                    onClick = {
                                                                        menuExpanded = false
                                                                        selectedBillToPay = bill
                                                                        selectedAccountToPayFrom = accounts.firstOrNull()
                                                                        showPayDialog = true
                                                                    }
                                                                )
                                                            }
                                                            DropdownMenuItem(
                                                                text = { Text("delete", color = SavixDebit) },
                                                                onClick = {
                                                                    menuExpanded = false
                                                                    selectedBillToDelete = bill
                                                                    showDeleteConfirmSheet = true
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))

                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column {
                                                    Text("amount due", fontSize = 10.sp, color = SavixTextSecondary)
                                                    AmountText(amount = bill.amount, style = SavixTextStyle.amountDebit)
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text("due date", fontSize = 10.sp, color = SavixTextSecondary)
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, tint = SavixTextMuted, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(text = bill.dueDate, color = SavixTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                    }
                                                }
                                            }

                                            if (!isPaid) {
                                                Spacer(modifier = Modifier.height(16.dp))
                                                GhostButton(
                                                    text = "settle bill",
                                                    onClick = {
                                                        selectedBillToPay = bill
                                                        selectedAccountToPayFrom = accounts.firstOrNull()
                                                        showPayDialog = true
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // D. Settle Bill Dialog
                    if (showPayDialog && selectedBillToPay != null) {
                        AlertDialog(
                            containerColor = SavixSurfaceElevated,
                            onDismissRequest = { showPayDialog = false },
                            title = { Text("complete bill debit", color = SavixTextBright) },
                            text = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "select cache wallet or bank account to process the ₹${CurrencyFormatter.format(selectedBillToPay!!.amount)} settlement for ${selectedBillToPay!!.name.lowercase()}.",
                                        color = SavixTextSecondary,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Custom clickable Dropdown inside Dialog
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = selectedAccountToPayFrom?.name?.lowercase() ?: "select payment account",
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
                                                .clickable { accountDropdownExpanded = true }
                                        )
                                        DropdownMenu(
                                            expanded = accountDropdownExpanded,
                                            onDismissRequest = { accountDropdownExpanded = false },
                                            modifier = Modifier
                                                .fillMaxWidth(0.8f)
                                                .background(SavixSurface)
                                                .border(1.dp, SavixCardBorder, RoundedCornerShape(4.dp))
                                        ) {
                                            accounts.forEach { acc ->
                                                DropdownMenuItem(
                                                    text = { Text("${acc.name.lowercase()} (bal: ₹${CurrencyFormatter.format(acc.balance)})", color = SavixTextPrimary, fontSize = 13.sp) },
                                                    onClick = {
                                                        selectedAccountToPayFrom = acc
                                                        accountDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        if (selectedAccountToPayFrom != null) {
                                            billsViewModel.markBillAsPaid(
                                                selectedBillToPay!!,
                                                selectedAccountToPayFrom!!.id
                                            )
                                            showPayDialog = false
                                        }
                                    }
                                ) {
                                    Text("confirm debit", color = SavixPrimary, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showPayDialog = false }) {
                                    Text("cancel", color = SavixTextSecondary)
                                }
                            }
                        )
                    }

                    if (showDeleteConfirmSheet && selectedBillToDelete != null) {
                        val bill = selectedBillToDelete!!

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
                                    text = "delete bill",
                                    color = SavixTextBright,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "delete ${bill.name.lowercase()}? future reminders will be cancelled.",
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
                                            billsViewModel.deleteBill(context, bill.id)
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
    }
}
