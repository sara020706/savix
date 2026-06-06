package com.example.presentation.widgets

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.example.core.utils.CurrencyFormatter
import com.example.ui.theme.*

/**
 * Reusable text component for currency balances.
 * Automatically handles coloring (green for credit, red for debit) and Indian lakhs/crores formatting formats.
 */
@Composable
fun AmountText(
    amount: Double,
    type: String? = null, // "debit", "credit" or null (neutral)
    style: TextStyle = SavixTextStyle.amountDebit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val color = when (type?.lowercase()?.trim()) {
        "debit", "expense" -> SavixDebit
        "credit", "income" -> SavixPrimary
        else -> SavixTextPrimary
    }

    val text = when {
        type != null -> CurrencyFormatter.formatSigned(amount, type)
        compact -> CurrencyFormatter.formatCompact(amount)
        else -> CurrencyFormatter.format(amount)
    }

    Text(
        text = text,
        color = color,
        style = style,
        modifier = modifier
    )
}
