package com.example.presentation.screens.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.utils.CurrencyFormatter
import com.example.data.repositories.AccountRepository
import com.example.data.repositories.CategoryRepository
import com.example.domain.models.*
import com.example.presentation.viewmodel.DashboardState
import com.example.presentation.viewmodel.DashboardViewModel
import com.example.presentation.widgets.*
import com.example.ui.theme.*

/**
 * Prime dashboard interface showing capital aggregation, overdue alerts, and direct spend tracking controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    onNavigateToAddTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by dashboardViewModel.uiState.collectAsState()

    // Trigger dashboard refresh on screen launch
    LaunchedEffect(Unit) {
        dashboardViewModel.loadDashboard()
    }

    Scaffold(
        topBar = {
            SavixAppBar(
                title = "savix secure ledger"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddTransaction,
                containerColor = Color.Transparent,
                contentColor = SavixTextOnPrimary,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .size(56.dp)
                    .background(SavixBrandGradient, RoundedCornerShape(16.dp))
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "add transaction", modifier = Modifier.size(24.dp))
            }
        },
        containerColor = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        when (val state = uiState) {
            is DashboardState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    CircularProgressIndicator(color = SavixPrimary)
                }
            }
            is DashboardState.Error -> {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp)
                ) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = SavixDebit, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = state.message.lowercase(), color = SavixTextPrimary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(modifier = Modifier.height(16.dp))
                    GhostButton(text = "retry decrypt", onClick = { dashboardViewModel.loadDashboard() })
                }
            }
            is DashboardState.Success -> {
                val summary = state.summary

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // 1. Net worth Hero Metric
                    item {
                        Column {
                            Text(
                                text = "offline net worth",
                                style = SavixTextStyle.labelCaps,
                                color = SavixTextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            AmountText(
                                amount = summary.netWorth,
                                style = MaterialTheme.typography.displayLarge
                            )
                        }
                    }

                    // 2. Impending bill alert card
                    if (summary.upcomingBills.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(20.dp))
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = SavixSurface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, SavixDebit.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = SavixDebit)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "impending bill payment reminder",
                                            style = SavixTextStyle.labelCaps,
                                            color = SavixDebit
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "you have ${summary.upcomingBills.size} bills due in the next 7 days. pay off now to avoid overdues.",
                                            color = SavixTextPrimary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Vaults horizontal scroll context (Accounts)
                    item {
                        SectionHeader(text = "your cash vaults & bank accounts")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(AccountRepository.loadAccounts()) { acc ->
                                AccountCard(account = acc)
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        NetWorthDonutChart()
                    }

                    // 4. Monthly Credit vs Debit volumes custom chart
                    item {
                        SectionHeader(text = "monthly cash flow monitor")
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SavixSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, SavixCardBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // Legend indicators
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(10.dp).background(SavixCredit))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("credits/inflow", fontSize = 11.sp, color = SavixTextSecondary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(10.dp).background(SavixDebit))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("debits/outflow", fontSize = 11.sp, color = SavixTextSecondary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                MetricBarChart(monthlyTotals = summary.monthlyTotals)
                            }
                        }
                    }

                    // 5. Category budget caps utilization bars
                    item {
                        SectionHeader(text = "monthly categories spending limits")
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SavixSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, SavixCardBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                val categories = CategoryRepository.loadCategories()
                                val currentMonthKey = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date())
                                val juneTotals = summary.categoryTotals[currentMonthKey] ?: emptyMap()

                                categories.forEach { cat ->
                                    val spentCap = juneTotals[cat.id]
                                    val spent = spentCap?.spent ?: 0.0
                                    val cap = cat.budgetCap ?: 0.0

                                    if (cap > 0.0) {
                                        val fillRatio = (spent / cap).toFloat().coerceIn(0f, 1f)
                                        val isOvercap = spent > cap

                                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(text = cat.name.lowercase(), color = SavixTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                                Text(
                                                    text = "${CurrencyFormatter.format(spent)} of ${CurrencyFormatter.format(cap)}".lowercase(),
                                                    color = if (isOvercap) SavixDebit else SavixTextSecondary,
                                                    fontSize = 12.sp,
                                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = { fillRatio },
                                                color = if (isOvercap) SavixDebit else SavixPrimary,
                                                trackColor = SavixSurfaceElevated,
                                                modifier = Modifier.fillMaxWidth().height(4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. Recent ledger entries
                    item {
                        SectionHeader(text = "recent ledger entries")
                    }

                    if (summary.recentTransactions.isEmpty()) {
                        item {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            ) {
                                Text(text = "no recent transactions logged.", color = SavixTextSecondary, fontSize = 14.sp)
                            }
                        }
                    } else {
                        val categories = CategoryRepository.loadCategories()
                        items(summary.recentTransactions) { tx ->
                            val cat = categories.find { it.id == tx.categoryId }
                            TransactionRow(transaction = tx, category = cat)
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Solid flat canvas custom bar chart representing historical Credit vs Debit values.
 */
@Composable
fun MetricBarChart(
    monthlyTotals: Map<String, MonthlyTotal>,
    modifier: Modifier = Modifier
) {
    val orderedKeys = monthlyTotals.keys.sorted().ifEmpty {
        listOf(java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date()))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasW = size.width
            val canvasH = size.height
            val slotWidth = canvasW / orderedKeys.size

            var maxRecordAmount = 1000.0
            orderedKeys.forEach { m ->
                val stats = monthlyTotals[m] ?: MonthlyTotal(0.0, 0.0)
                maxRecordAmount = maxOf(maxRecordAmount, stats.credit, stats.debit)
            }

            // Draw horizontal coordinate lines
            for (step in 0..2) {
                val yCoord = canvasH - 20f - (step * (canvasH - 40f) / 2)
                drawLine(
                    color = SavixCardBorder,
                    start = androidx.compose.ui.geometry.Offset(0f, yCoord),
                    end = androidx.compose.ui.geometry.Offset(canvasW, yCoord),
                    strokeWidth = 1f
                )
            }

            // Draw Flat bar groups
            orderedKeys.forEachIndexed { i, monthKey ->
                val stats = monthlyTotals[monthKey] ?: MonthlyTotal(0.0, 0.0)
                val groupLeft = i * slotWidth
                val groupCenter = groupLeft + slotWidth / 2f

                // Debit bar
                val debitBarHeight = (stats.debit / maxRecordAmount * (canvasH - 40f)).toFloat()
                val debitLeft = groupCenter - 22f
                val debitTop = canvasH - 20f - debitBarHeight

                // Credit bar
                val creditBarHeight = (stats.credit / maxRecordAmount * (canvasH - 40f)).toFloat()
                val creditLeft = groupCenter + 2f
                val creditTop = canvasH - 20f - creditBarHeight

                if (debitBarHeight > 0f) {
                    drawRect(
                        color = SavixDebit,
                        topLeft = androidx.compose.ui.geometry.Offset(debitLeft, debitTop),
                        size = androidx.compose.ui.geometry.Size(20f, debitBarHeight)
                    )
                }

                if (creditBarHeight > 0f) {
                    drawRect(
                        color = SavixCredit,
                        topLeft = androidx.compose.ui.geometry.Offset(creditLeft, creditTop),
                        size = androidx.compose.ui.geometry.Size(20f, creditBarHeight)
                    )
                }
            }
        }
    }
}

@Composable
fun NetWorthDonutChart(
    modifier: Modifier = Modifier
) {
    val accounts = remember { AccountRepository.loadAccounts() }
    val totalAssets = accounts.filter { it.balance > 0 }.sumOf { it.balance }
    if (totalAssets <= 0.0) return

    val chartColors = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen, SavixPrimaryLight, SavixTextMuted)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SavixSurface),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, SavixCardBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "capital distribution",
                style = SavixTextStyle.labelCaps,
                color = SavixTextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Donut Canvas
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(90.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var startAngle = 0f
                        accounts.filter { it.balance > 0 }.forEachIndexed { index, account ->
                            val sweepAngle = ((account.balance / totalAssets) * 360f).toFloat()
                            val color = chartColors[index % chartColors.size]
                            drawArc(
                                color = color,
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                style = Stroke(width = 20f)
                            )
                            startAngle += sweepAngle
                        }
                    }
                    Text(
                        text = "vaults",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SavixTextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(20.dp))

                // Legend Column
                Column(modifier = Modifier.weight(1f)) {
                    accounts.filter { it.balance > 0 }.forEachIndexed { index, account ->
                        val color = chartColors[index % chartColors.size]
                        val percentage = ((account.balance / totalAssets) * 100).toInt()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(color, RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${account.name.lowercase()} ($percentage%)",
                                color = SavixTextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "₹${CurrencyFormatter.format(account.balance)}",
                                color = SavixTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
