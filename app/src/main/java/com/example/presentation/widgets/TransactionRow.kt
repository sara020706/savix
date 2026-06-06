package com.example.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.models.Category
import com.example.domain.models.Transaction
import com.example.ui.theme.*

/**
 * Maps the generic icon labels stored in our JSON categories back to native ImageVectors.
 */
fun getCategoryIconVector(iconName: String): ImageVector {
    return when (iconName.lowercase().trim()) {
        "restaurant" -> Icons.Default.Restaurant
        "directions_car" -> Icons.Default.DirectionsCar
        "home" -> Icons.Default.Home
        "movie" -> Icons.Default.Movie
        "shopping_bag" -> Icons.Default.ShoppingBag
        "savings" -> Icons.Default.AccountBalance
        else -> Icons.Default.Paid
    }
}

/**
 * Standard horizontal list cell representing a financial transaction.
 * Formatted with circular icon backgrounds and right aligned signed cash amounts.
 */
@Composable
fun StandardTransactionRow(
    transaction: Transaction,
    category: Category?,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        // A. Padded Icon Circle
        val iconVec = getCategoryIconVector(category?.icon ?: "paid")
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(SavixIconCircle, CircleShape)
        ) {
            Icon(
                imageVector = iconVec,
                contentDescription = category?.name ?: "Transaction",
                tint = SavixTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // B. Context Details (Merchant, descriptions, categorization etc.)
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = transaction.merchant,
                color = SavixTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${category?.name ?: "Uncategorized"} • ${transaction.date}",
                color = SavixTextSecondary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // C. Signed Ledger value
        AmountText(
            amount = transaction.amount,
            type = transaction.type,
            style = if (transaction.type.equals("debit", ignoreCase = true)) {
                SavixTextStyle.amountDebit
            } else {
                SavixTextStyle.amountCredit
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionRow(
    transaction: Transaction,
    category: Category?,
    modifier: Modifier = Modifier,
    onDeleteClick: (() -> Unit)? = null
) {
    if (onDeleteClick == null) {
        StandardTransactionRow(transaction, category, modifier)
    } else {
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) {
                    onDeleteClick()
                }
                false
            }
        )

        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            backgroundContent = {
                val alignment = Alignment.CenterEnd
                val color = when (dismissState.dismissDirection) {
                    SwipeToDismissBoxValue.EndToStart -> SavixDebit
                    else -> Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color)
                        .padding(horizontal = 16.dp),
                    contentAlignment = alignment
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onDeleteClick() }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Delete",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            },
            content = {
                Box(modifier = Modifier.background(SavixSurface)) {
                    StandardTransactionRow(transaction, category, modifier)
                }
            }
        )
    }
}

