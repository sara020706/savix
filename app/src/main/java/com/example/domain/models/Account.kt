package com.example.domain.models

import com.squareup.moshi.JsonClass

/**
 * Domain model representing a financial account (e.g., Bank Savings, Cash hand, UPI, Credit Card).
 */
@JsonClass(generateAdapter = true)
data class Account(
    val id: String,
    val name: String,
    val type: String,               // "cash" | "bank" | "upi" | "credit"
    val balance: Double,
    val creditLimit: Double? = null,        // Only applicable for "credit" type
    val billGenerationDate: Int? = null,    // Day of month (1-28) for credit statements
    val dueDate: Int? = null,               // Day of month (1-28) for credit payments
    val currency: String = "INR",
    val description: String? = null,
    val createdAt: String
)
