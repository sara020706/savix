package com.example.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

/**
 * Custom bottom navigation layout for Savix.
 * Displays 5 tabs: Home, Transactions, Bills, Accounts, Settings.
 */
@Composable
fun SavixBottomNav(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        containerColor = Color.White.copy(alpha = 0.75f),
        tonalElevation = 0.dp,
        windowInsets = NavigationBarDefaults.windowInsets,
        modifier = modifier
            .height(64.dp)
            .border(1.dp, SavixCardBorder, RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp))
            .navigationBarsPadding()
    ) {
        val items = listOf(
            Triple("home", Icons.Default.Home, "home"),
            Triple("transactions", Icons.Default.SwapHoriz, "ledger"),
            Triple("bills", Icons.Default.Receipt, "bills"),
            Triple("accounts", Icons.Default.AccountBalance, "vaults"),
            Triple("settings", Icons.Default.Settings, "config")
        )

        items.forEach { (route, icon, label) ->
            val isSelected = currentRoute == route

            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(route) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        text = label.lowercase(),
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = SavixPrimary,
                    selectedTextColor = SavixPrimary,
                    indicatorColor = SavixPrimaryLight.copy(alpha = 0.2f),
                    unselectedIconColor = SavixTextSecondary,
                    unselectedTextColor = SavixTextSecondary
                )
            )
        }
    }
}
