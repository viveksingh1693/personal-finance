package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.*
import com.example.viewmodel.*

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private var onQuickAddTriggered: (() -> Unit)? = null

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("quick_add", false)) {
            onQuickAddTriggered?.invoke()
            intent.removeExtra("quick_add")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core Dependency Injection Architecture (Manual / Constructor Injection Pattern)
        val database = AppDatabase.getDatabase(applicationContext)
        val dao = database.financeDao()
        val googleWorkspaceManager = GoogleWorkspaceManager.getInstance(applicationContext)
        val geminiFinanceHelper = GeminiFinanceHelper()
        val repository = FinanceRepository(dao, googleWorkspaceManager, geminiFinanceHelper)
        val viewModelFactory = FinanceViewModelFactory(application, repository, googleWorkspaceManager)

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val currentBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = currentBackStackEntry?.destination?.route

                LaunchedEffect(navController) {
                    onQuickAddTriggered = {
                        navController.navigate("add_transaction") {
                            launchSingleTop = true
                        }
                    }
                    if (intent.getBooleanExtra("quick_add", false)) {
                        navController.navigate("add_transaction") {
                            launchSingleTop = true
                        }
                        intent.removeExtra("quick_add")
                    }
                }

                // Central state manager initialization
                val mainViewModel: FinanceViewModel = viewModel(factory = viewModelFactory)

                val budgetAlert by mainViewModel.activeBudgetAlert.collectAsState()

                budgetAlert?.let { alert ->
                    val color = if (alert.isExceeded) AlertRed else AccentGold
                    val title = if (alert.isExceeded) "Budget Limit Exceeded!" else "Approaching Budget Limit"
                    val icon = if (alert.isExceeded) Icons.Default.Dangerous else Icons.Default.Warning
                    val percent = ((alert.spent / alert.limit) * 100).toInt()

                    AlertDialog(
                        onDismissRequest = { mainViewModel.dismissBudgetAlert() },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(40.dp)
                            )
                        },
                        title = {
                            Text(
                                text = title,
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Your monthly spending in ${alert.category} is currently ₹${alert.spent.toInt()} of ₹${alert.limit.toInt()} limit ($percent%). This was verified against Google Sheets budget limits.",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                
                                // Progress Bar
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Spent: ₹${alert.spent.toInt()}", fontSize = 11.sp, color = TextSecondary)
                                        Text("Limit: ₹${alert.limit.toInt()}", fontSize = 11.sp, color = TextSecondary)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(BorderColor)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((alert.spent / alert.limit).toFloat().coerceIn(0f, 1f))
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(color)
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    mainViewModel.dismissBudgetAlert()
                                    navController.navigate("transactions") {
                                        popUpTo("dashboard") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.Black),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("View Ledger", fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { mainViewModel.dismissBudgetAlert() }
                            ) {
                                Text("Dismiss", color = TextSecondary)
                            }
                        },
                        containerColor = SurfaceDark,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                            .testTag("budget_alert_dialog")
                    )
                }

                val mainTabs = listOf("dashboard", "transactions", "insights", "settings")
                val showBottomBar = currentRoute in mainTabs

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = SurfaceDark,
                                contentColor = TextPrimary,
                                tonalElevation = 8.dp,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                NavigationBarItem(
                                    selected = currentRoute == "dashboard",
                                    onClick = {
                                        if (currentRoute != "dashboard") {
                                            navController.navigate("dashboard") {
                                                popUpTo("dashboard") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                                    label = { Text("Dashboard") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EmeraldPrimary,
                                        selectedTextColor = EmeraldPrimary,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                        indicatorColor = Color(0x2210B981)
                                    ),
                                    modifier = Modifier.testTag("nav_home_tab")
                                )

                                NavigationBarItem(
                                    selected = currentRoute == "transactions",
                                    onClick = {
                                        if (currentRoute != "transactions") {
                                            navController.navigate("transactions") {
                                                popUpTo("dashboard") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Transactions") },
                                    label = { Text("Ledger") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyanSecondary,
                                        selectedTextColor = CyanSecondary,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                        indicatorColor = Color(0x2206B6D4)
                                    ),
                                    modifier = Modifier.testTag("nav_transactions_tab")
                                )

                                NavigationBarItem(
                                    selected = currentRoute == "insights",
                                    onClick = {
                                        if (currentRoute != "insights") {
                                            navController.navigate("insights") {
                                                popUpTo("dashboard") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Insights") },
                                    label = { Text("AI Insights") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = IndigoTertiary,
                                        selectedTextColor = IndigoTertiary,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                        indicatorColor = Color(0x226366F1)
                                    ),
                                    modifier = Modifier.testTag("nav_insights_tab")
                                )

                                NavigationBarItem(
                                    selected = currentRoute == "settings",
                                    onClick = {
                                        if (currentRoute != "settings") {
                                            navController.navigate("settings") {
                                                popUpTo("dashboard") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                    label = { Text("Settings") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TextPrimary,
                                        selectedTextColor = TextPrimary,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                        indicatorColor = Color(0x22FFFFFF)
                                    ),
                                    modifier = Modifier.testTag("nav_settings_tab")
                                )
                            }
                        }
                    }
                ) { paddingValues ->
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.padding(
                            bottom = if (showBottomBar) paddingValues.calculateBottomPadding() else 0.dp
                        )
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                viewModel = mainViewModel,
                                onNavigateToAddTransaction = { navController.navigate("add_transaction") },
                                onNavigateToInvestments = { navController.navigate("investments_goals") },
                                onNavigateToEditTransaction = { id -> navController.navigate("add_transaction?id=$id") }
                            )
                        }

                        composable("add_transaction?id={id}") { backStackEntry ->
                            val idStr = backStackEntry.arguments?.getString("id")
                            val id = idStr?.toIntOrNull()
                            AddTransactionScreen(
                                viewModel = mainViewModel,
                                transactionId = id,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("add_transaction") {
                            AddTransactionScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("transactions") {
                            TransactionsScreen(
                                viewModel = mainViewModel,
                                onNavigateToAddTransaction = { navController.navigate("add_transaction") },
                                onNavigateToEditTransaction = { id -> navController.navigate("add_transaction?id=$id") }
                            )
                        }

                        composable("insights") {
                            InsightsScreen(
                                viewModel = mainViewModel
                            )
                        }

                        composable("investments_goals") {
                            InvestmentsGoalsScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                viewModel = mainViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
