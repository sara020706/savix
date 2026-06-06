package com.example.domain.models

import com.squareup.moshi.JsonClass

/**
 * Domain model representing a transaction category with budgeting caps and branding attributes.
 */
@JsonClass(generateAdapter = true)
data class Category(
    val id: String,
    val name: String,
    val type: String,               // "need" | "want" | "saving"
    val budgetCap: Double? = null,  // Monthly budget cap, null if unrestricted
    val colorHex: String,           // Hex color representative (e.g., "#10B981")
    val icon: String,               // Symbol name matching standard Material icons
    val isDefault: Boolean = false
)
