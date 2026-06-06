package com.example.core.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Utility for formatting currency values within the Savix application, using Indian numbering grouping rules.
 */
object CurrencyFormatter {

    /**
     * Formats a double amount into Indian Rupees format with Lakhs/Crores grouping.
     * Example: 485200.00 -> ₹4,85,200.00
     */
    fun format(amount: Double): String {
        return try {
            val symbols = DecimalFormatSymbols(Locale("en", "IN"))
            val formatter = DecimalFormat("##,##,##,##0.00", symbols)
            "₹" + formatter.format(amount)
        } catch (e: Exception) {
            "₹" + String.format(Locale.US, "%.2f", amount)
        }
    }

    /**
     * Formats an amount with its sign indicator for credit (+) and debit (-) labels.
     * Example: formatSigned(450.00, "debit") -> "- ₹450.00"
     */
    fun formatSigned(amount: Double, type: String): String {
        val absVal = Math.abs(amount)
        val formattedValue = format(absVal).substring(1) // Remove default ₹ prefix to insert custom spacing
        return if (type.equals("debit", ignoreCase = true)) {
            "- ₹$formattedValue"
        } else {
            "+ ₹$formattedValue"
        }
    }

    /**
     * Formats an amount compactly, omitting decimals for whole numbers.
     * Example: 450.00 -> ₹450
     */
    fun formatCompact(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            try {
                val symbols = DecimalFormatSymbols(Locale("en", "IN"))
                val formatter = DecimalFormat("##,##,##,##0", symbols)
                "₹" + formatter.format(amount)
            } catch (e: Exception) {
                "₹" + amount.toLong().toString()
            }
        } else {
            format(amount)
        }
    }

    /**
     * Formats an amount to a short string suitable for graphs or narrow margins.
     * Example: 485123.00 -> ₹4.85L, 12000000.00 -> ₹1.20Cr
     */
    fun formatShort(amount: Double): String {
        val sign = if (amount < 0) "-" else ""
        val absVal = Math.abs(amount)
        return when {
            absVal >= 10_000_000.0 -> {
                val cr = absVal / 10_000_000.0
                "${sign}₹${String.format(Locale.US, "%.2f", cr)}Cr"
            }
            absVal >= 100_000.0 -> {
                val lakhs = absVal / 100_000.0
                "${sign}₹${String.format(Locale.US, "%.2f", lakhs)}L"
            }
            absVal >= 1000.0 -> {
                val k = absVal / 1000.0
                "${sign}₹${String.format(Locale.US, "%.1f", k)}K"
            }
            else -> {
                "${sign}₹${String.format(Locale.US, "%.0f", absVal)}"
            }
        }
    }
}
