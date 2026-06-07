package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.fragment.app.FragmentActivity
import com.example.data.crypto.SessionManager
import com.example.presentation.screens.accounts.AccountsScreen
import com.example.presentation.screens.bills.BillsScreen
import com.example.presentation.screens.dashboard.DashboardScreen
import com.example.presentation.screens.lock.LockScreen
import com.example.presentation.screens.lock.OnboardingScreen
import com.example.presentation.screens.settings.SettingsScreen
import com.example.presentation.screens.transactions.AddTransactionScreen
import com.example.presentation.screens.transactions.TransactionsScreen
import com.example.presentation.viewmodel.*
import com.example.ui.theme.MyApplicationTheme
import com.example.presentation.widgets.SavixBottomNav

/**
 * Main Activity driving Savix.
 * Handles edge-to-edge screens, viewport lifecycle auto-locks, and secure screen overlays.
 */
class MainActivity : FragmentActivity() {

    private val sessionViewModel: SessionViewModel by viewModels()

    private var lastPausedTime: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Prevent screenshots and app switcher preview leaks
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        // Initialize local security directories
        sessionViewModel.initSecurityState(this)

        setContent {
            MyApplicationTheme {
                // Read reactive state flows from the ViewModel
                val isInitialized by sessionViewModel.isInitialized.collectAsState()
                val isLocked by sessionViewModel.isLocked.collectAsState()

                // High-efficiency compose key reset
                var activeTab by remember { mutableStateOf("home") }

                // Retrieve local ViewModels
                val dashboardViewModel: DashboardViewModel = viewModel()
                val transactionsViewModel: TransactionsViewModel = viewModel()
                val billsViewModel: BillsViewModel = viewModel()
                val accountsViewModel: AccountsViewModel = viewModel()
                val settingsViewModel: SettingsViewModel = viewModel()
                val categoryViewModel: CategoryViewModel = viewModel()

                when {
                    // A. Onboarding state: setting secure master password
                    !isInitialized -> {
                        OnboardingScreen(
                            sessionViewModel = sessionViewModel,
                            onOnboardCompleted = { activeTab = "home" }
                        )
                    }

                    // B. Lock state: returning session credentials entry
                    isLocked -> {
                        LockScreen(
                            sessionViewModel = sessionViewModel,
                            onUnlockCompleted = { activeTab = "home" }
                        )
                    }

                    // C. Main dashboard scaffold navigation map
                    else -> {
                        Scaffold(
                            bottomBar = {
                                // Bottom navigational bar hides if visual forms are expanded
                                if (activeTab != "add_transaction") {
                                    SavixBottomNav(
                                        currentRoute = activeTab,
                                        onNavigate = { route ->
                                            activeTab = route
                                            sessionViewModel.tapUserActivity() // Refresh lock timer on navigation clicks
                                        }
                                    )
                                }
                            },
                            containerColor = Color.Transparent,
                            modifier = Modifier.fillMaxSize()
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFFF8F9FA),
                                                Color(0xFFE8F0FE), // Google Blue
                                                Color(0xFFFCE8E6), // Google Red
                                                Color(0xFFFEF7E0), // Google Yellow
                                                Color(0xFFE6F4EA)  // Google Green
                                            )
                                        )
                                    )
                                    .padding(innerPadding)
                            ) {
                                when (activeTab) {
                                    "home" -> {
                                        DashboardScreen(
                                            dashboardViewModel = dashboardViewModel,
                                            onNavigateToAddTransaction = { activeTab = "add_transaction" }
                                        )
                                    }
                                    "transactions" -> {
                                        TransactionsScreen(
                                            transactionsViewModel = transactionsViewModel,
                                            onNavigateToAddTransaction = { activeTab = "add_transaction" }
                                        )
                                    }
                                    "bills" -> {
                                        BillsScreen(billsViewModel = billsViewModel)
                                    }
                                    "accounts" -> {
                                        AccountsScreen(accountsViewModel = accountsViewModel)
                                    }
                                    "settings" -> {
                                        SettingsScreen(
                                            sessionViewModel = sessionViewModel,
                                            settingsViewModel = settingsViewModel,
                                            categoryViewModel = categoryViewModel
                                        )
                                    }
                                    "add_transaction" -> {
                                        AddTransactionScreen(
                                            dashboardViewModel = dashboardViewModel,
                                            onNavigateBack = { activeTab = "home" }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Record timestamp when the app enters the background
        lastPausedTime = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        // Retrieve and run idle timeouts when resuming focus
        if (lastPausedTime > 0) {
            val idleDurationMs = System.currentTimeMillis() - lastPausedTime
            val timeoutThresholdMs = SessionManager.getAutoLockTimeoutMinutes() * 60 * 1000L
            if (idleDurationMs >= timeoutThresholdMs) {
                // Lock the session key
                sessionViewModel.manualLock()
            }
        }
    }
}
