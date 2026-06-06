package com.example.domain.models

import com.squareup.moshi.JsonClass

/**
 * Domain model representing an on-device personal transaction entry.
 */
@JsonClass(generateAdapter = true)
data class Transaction(
    val id: String,
    val amount: Double,
    val type: String,                   // "debit" | "credit"
    val mode: String,                   // "upi" | "cash" | "card" | "netbanking" | "cheque"
    val merchant: String,
    val description: String,
    val notes: String? = null,
    val tags: List<String> = emptyList(),
    val referenceNumber: String? = null,
    val accountId: String,              // Foreign key reference to Account
    val categoryId: String,             // Foreign key reference to Category
    val date: String,                   // Format: "yyyy-MM-dd"
    val createdAt: String,              // Timestamp string in UTC
    val syncStatus: String = "synced"   // "pending" | "synced" | "failed" (offline-first state flag)
)
