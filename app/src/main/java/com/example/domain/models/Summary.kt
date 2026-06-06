package com.example.domain.models

import com.squareup.moshi.JsonClass

/**
 * Nested domain helper representing credit/debit monthly volumes.
 */
@JsonClass(generateAdapter = true)
data class MonthlyTotal(
    val debit: Double,
    val credit: Double
)

/**
 * Nested domain helper tracking category spending limits and actuals.
 */
@JsonClass(generateAdapter = true)
data class CategorySpentCap(
    val spent: Double,
    val cap: Double? = null
)

/**
 * Global dashboard summary representing the decrypted local metrics stored in summary.enc
 */
@JsonClass(generateAdapter = true)
data class Summary(
    val lastUpdated: String,
    val totalBalances: Map<String, Double>,                 // "cash", "bank", "upi", "credit" balances
    val netWorth: Double,
    val monthlyTotals: Map<String, MonthlyTotal>,           // Key format "yyyy-MM" -> volumes
    val categoryTotals: Map<String, Map<String, CategorySpentCap>>, // Month -> { categoryId -> spend/cap }
    val recentTransactionIds: List<String>,                 // Top 10 IDs
    val recentTransactions: List<Transaction>,             // Top 10 full records
    val upcomingBills: List<Bill>                           // Bills due in next 7 days
)
