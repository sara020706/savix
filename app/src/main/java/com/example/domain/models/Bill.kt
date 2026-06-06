package com.example.domain.models

import com.squareup.moshi.JsonClass

/**
 * Domain model representing recurring bills or loans (which extend bills).
 */
@JsonClass(generateAdapter = true)
data class Bill(
    val id: String,
    val name: String,
    val type: String,                   // "subscription" | "recharge" | "creditcard" | "loan" | "utility" | "insurance" | "custom"
    val amount: Double,
    val dueDate: String,                // Next due date: "yyyy-MM-dd"
    val dayOfMonth: Int,                // Recurring day parameter
    val recurring: String,              // "monthly" | "weekly" | "yearly" | "onetime"
    val status: String,                 // "unpaid" | "paid" | "overdue"
    val accountId: String,              // Which account pays this bill
    val categoryId: String,
    val notifyDaysBefore: Int = 3,
    val linkedTransactionId: String? = null,
    val createdAt: String,

    // Specific loan extension fields (flattened for clean polymorphic-less JSON parsing)
    val principal: Double? = null,
    val interestRate: Double? = null,
    val tenureMonths: Int? = null,
    val emiAmount: Double? = null,
    val remainingEmis: Int? = null,
    val lender: String? = null
)
