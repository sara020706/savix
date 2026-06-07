package com.example.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.models.Account
import com.example.ui.theme.*

/**
 * Standard card cell encapsulating cash ledger nodes, banks, or active credit card utilization metrics.
 * Styled with classy Gemini-inspired glassmorphism and soft glow borders.
 */
@Composable
fun AccountCard(
    account: Account,
    modifier: Modifier = Modifier
) {
    val roundedShape = RoundedCornerShape(16.dp)
    val isCreditCardType = account.type.equals("credit", ignoreCase = true)
    
    // Glassmorphic border brush
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            SavixCardBorder,
            Color(0x3D8B5CF6), // Subtle lavender glow
            Color(0x118B5CF6),
            SavixCardBorder
        )
    )

    Box(
        modifier = modifier
            .width(260.dp)
            .border(1.dp, borderBrush, roundedShape)
            .background(SavixSurface, roundedShape)
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // A. Uppercase Primary Label
                Text(
                    text = if (isCreditCardType) "OUTSTANDING" else account.type.uppercase(),
                    color = if (isCreditCardType) SavixDebit else SavixPrimary,
                    style = SavixTextStyle.labelCaps
                )

                // B. Structural Indicator Icon (Credit Card or general Wallet symbol)
                Icon(
                    imageVector = if (isCreditCardType) Icons.Default.CreditCard else Icons.Default.Wallet,
                    contentDescription = null,
                    tint = if (isCreditCardType) SavixDebit else SavixTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // C. Account Native nickname
            Text(
                text = account.name,
                color = SavixTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(6.dp))

            // D. Numerical value (Credit outstanding printed in debit red)
            AmountText(
                amount = account.balance,
                type = if (isCreditCardType) "debit" else null,
                style = SavixTextStyle.amountCard
            )

            // E. Utilizing Limit ratio bars for credit models
            if (isCreditCardType && account.creditLimit != null && account.creditLimit > 0.0) {
                Spacer(modifier = Modifier.height(14.dp))

                val absoluteOutstanding = Math.abs(account.balance)
                val ultimateLimit = account.creditLimit
                val utilizationRatio = (absoluteOutstanding / ultimateLimit).toFloat().coerceIn(0.0f, 1.0f)

                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Limit Utilized",
                            color = SavixTextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${(utilizationRatio * 100).toInt()}%",
                            color = SavixTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { utilizationRatio },
                        color = SavixDebit,
                        trackColor = SavixSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    )
                }
            }
        }
    }
}
