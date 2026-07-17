package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: FinanceViewModel,
    onNavigateToAddTransaction: () -> Unit,
    onNavigateToInvestments: () -> Unit,
    onNavigateToEditTransaction: (Int) -> Unit
) {
    val summary by viewModel.financialSummary.collectAsState()
    val txs by viewModel.filteredTransactions.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val syncState by viewModel.googleWorkspaceManager.syncStatus.collectAsState()
    val insights by viewModel.geminiInsights.collectAsState()
    val isInsightsLoading by viewModel.isInsightsLoading.collectAsState()

    var showQuickAddDialog by remember { mutableStateOf(false) }
    var quickAddType by remember { mutableStateOf("EXPENSE") }
    var currentPage by remember { mutableStateOf(0) }

    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()

    LaunchedEffect(searchQuery, selectedFilter) {
        currentPage = 0
    }

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Finance OS AI",
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 20.sp
                    )
                },
                actions = {
                    val isConnected by viewModel.googleWorkspaceManager.isSignedIn.collectAsState()
                    IconButton(
                        onClick = { viewModel.triggerSheetsSync() },
                        modifier = Modifier.testTag("sync_action_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Sync Spreadsheet",
                            tint = if (isConnected) EmeraldPrimary else TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BackgroundDark
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToAddTransaction() },
                containerColor = EmeraldPrimary,
                contentColor = Color.Black,
                modifier = Modifier.testTag("fab_add_tx")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Transaction")
            }
        },
        containerColor = BackgroundDark
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Net Worth Glass Card
            NetWorthCard(
                netWorth = summary.netWorth,
                balance = summary.currentBalance,
                investments = summary.totalInvestments,
                syncState = syncState
            )

            // Income / Expense Dual Mini Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowStatsCard(
                    title = "Monthly Income",
                    value = summary.monthlyIncome,
                    color = EmeraldPrimary,
                    icon = Icons.Default.TrendingUp,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        quickAddType = "INCOME"
                        showQuickAddDialog = true
                    }
                )
                FlowStatsCard(
                    title = "Monthly Expense",
                    value = summary.monthlyExpense,
                    color = AlertRed,
                    icon = Icons.Default.TrendingDown,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        quickAddType = "EXPENSE"
                        showQuickAddDialog = true
                    }
                )
            }

            // Quick Filters
            FilterSection(viewModel)

            // Health Score & Daily spending
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HealthScoreCard(
                    score = summary.financialHealthScore,
                    modifier = Modifier.weight(1f)
                )

                DailySpendingCard(
                    spentToday = summary.dailySpending,
                    remainingBudget = budgets.sumOf { it.amount } - summary.monthlyExpense,
                    modifier = Modifier.weight(1.5f)
                )
            }

            // AI Insights Engine Card
            GeminiInsightsCard(
                insights = insights,
                isLoading = isInsightsLoading,
                onRefresh = { viewModel.generateGeminiInsights() }
            )

            // Beautiful Budget Utilization Chart
            if (budgets.isNotEmpty()) {
                BudgetChartSection(budgets)
            }

            // Recent Transactions Heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Recent Activity",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )
                TextButton(onClick = { onNavigateToInvestments() }) {
                    Text("Investments & Goals", color = CyanSecondary)
                    Icon(
                        Icons.Default.ArrowForward,
                        contentDescription = "Go",
                        modifier = Modifier.size(16.dp),
                        tint = CyanSecondary
                    )
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search merchant, amount, category...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextSecondary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanSecondary,
                    unfocusedBorderColor = BorderColor,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark
                ),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Transaction List Column with Pagination
            if (txs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Inbox,
                            contentDescription = "No items",
                            modifier = Modifier.size(48.dp),
                            tint = TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No transactions found", color = TextSecondary)
                    }
                }
            } else {
                val pageSize = 5
                val totalPages = (txs.size + pageSize - 1) / pageSize
                val coercedPage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                val paginatedTxs = txs.chunked(pageSize).getOrNull(coercedPage) ?: emptyList()

                paginatedTxs.forEach { tx ->
                    TransactionItemRow(
                        transaction = tx,
                        onDuplicate = { viewModel.duplicateTransaction(tx) },
                        onDelete = { viewModel.deleteTransaction(tx) },
                        onEdit = { onNavigateToEditTransaction(tx.id) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Pagination Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { if (coercedPage > 0) currentPage-- },
                        enabled = coercedPage > 0,
                        colors = ButtonDefaults.textButtonColors(contentColor = CyanSecondary)
                    ) {
                        Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Previous Page")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Previous")
                    }

                    Text(
                        text = "Page ${coercedPage + 1} of $totalPages",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    TextButton(
                        onClick = { if (coercedPage < totalPages - 1) currentPage++ },
                        enabled = coercedPage < totalPages - 1,
                        colors = ButtonDefaults.textButtonColors(contentColor = CyanSecondary)
                    ) {
                        Text("Next")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next Page")
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    // Quick Add Dialog
    if (showQuickAddDialog) {
        QuickAddDialog(
            type = quickAddType,
            onDismiss = { showQuickAddDialog = false },
            onConfirm = { title, amount, cat, payMode, merchant ->
                viewModel.addTransaction(
                    title = title,
                    amount = amount,
                    type = quickAddType,
                    category = cat,
                    note = "Quick added via Home shortcut",
                    paymentMode = payMode,
                    merchant = merchant
                )
                showQuickAddDialog = false
            }
        )
    }
}

@Composable
fun NetWorthCard(
    netWorth: Double,
    balance: Double,
    investments: Double,
    syncState: GoogleWorkspaceManager.SyncState
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = GlassBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Accent linear brush for glow
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x2210B981), Color.Transparent),
                            center = Offset(size.width * 0.8f, 0f),
                            radius = size.width * 0.6f
                        )
                    )
                }
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        "NET WORTH (SHEETS SYNCD)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Text(
                        "₹${String.format("%,.2f", netWorth)}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                }
                // Sync badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (syncState) {
                                is GoogleWorkspaceManager.SyncState.Success -> Color(0x3D10B981)
                                is GoogleWorkspaceManager.SyncState.Syncing -> Color(0x3D06B6D4)
                                else -> Color(0x3D9CA3AF)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when (syncState) {
                            is GoogleWorkspaceManager.SyncState.Success -> "LIVE SYNCD"
                            is GoogleWorkspaceManager.SyncState.Syncing -> "SYNCING..."
                            else -> "CACHED"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (syncState) {
                            is GoogleWorkspaceManager.SyncState.Success -> EmeraldPrimary
                            is GoogleWorkspaceManager.SyncState.Syncing -> CyanSecondary
                            else -> TextSecondary
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sub items divider
            HorizontalDivider(color = Color(0x1AFFFFFF), thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cash / Liquid", fontSize = 11.sp, color = TextSecondary)
                    Text("₹${String.format("%,.2f", balance)}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Investments", fontSize = 11.sp, color = TextSecondary)
                    Text("₹${String.format("%,.2f", investments)}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CyanSecondary)
                }
            }
        }
    }
}

@Composable
fun FlowStatsCard(
    title: String,
    value: Double,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                }
                Icon(Icons.Default.AddCircleOutline, contentDescription = "Quick add", tint = TextSecondary.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, fontSize = 11.sp, color = TextSecondary)
            Text(
                "₹${String.format("%,.0f", value)}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun FilterSection(viewModel: FinanceViewModel) {
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterRange.values().forEach { filter ->
            val isSelected = filter == selectedFilter
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) CyanSecondary.copy(alpha = 0.25f) else SurfaceDark)
                    .border(
                        1.dp,
                        if (isSelected) CyanSecondary else BorderColor,
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { viewModel.setFilter(filter) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = filter.name.replace("_", " "),
                    color = if (isSelected) TextPrimary else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun HealthScoreCard(score: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("HEALTH SCORE", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            Box(contentAlignment = Alignment.Center) {
                // Circular arc
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .drawBehind {
                            drawArc(
                                color = BorderColor,
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = EmeraldPrimary,
                                startAngle = 140f,
                                sweepAngle = (score / 100f) * 260f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                )
                Text(
                    "$score",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (score > 80) "Optimal" else if (score > 60) "Stable" else "Needs Audit",
                color = if (score > 80) EmeraldPrimary else if (score > 60) AccentGold else AlertRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DailySpendingCard(spentToday: Double, remainingBudget: Double, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("TODAY'S SPENDING", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("₹${String.format("%,.0f", spentToday)}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column {
                Text("Remaining Month Budget", fontSize = 10.sp, color = TextMuted)
                Text(
                    "₹${String.format("%,.0f", remainingBudget)}",
                    fontSize = 12.sp,
                    color = if (remainingBudget > 0) EmeraldPrimary else AlertRed,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun GeminiInsightsCard(
    insights: String,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = GlassBg)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI",
                        tint = CyanSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "AI FINANCIAL COMPANION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyanSecondary,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier.size(24.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyanSecondary, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedVisibility(
                visible = !isLoading,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Text(
                    text = insights,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }

            if (isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Gemini is reading Sheets database...", color = TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun BudgetChartSection(budgets: List<BudgetEntity>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Budget Utilization", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
            Spacer(modifier = Modifier.height(14.dp))

            budgets.take(4).forEach { budget ->
                val progress = (budget.spent / budget.amount).toFloat().coerceIn(0f, 1f)
                val pct = (progress * 100).toInt()
                
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(budget.category, fontSize = 12.sp, color = TextSecondary)
                        Text("₹${budget.spent.toInt()} / ₹${budget.amount.toInt()} ($pct%)", fontSize = 11.sp, color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BorderColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (progress > 0.85f) AlertRed else EmeraldPrimary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionItemRow(
    transaction: TransactionEntity,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    val df = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault())
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable { onEdit() },
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Category icon placeholder
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (transaction.type == "INCOME") EmeraldPrimary.copy(alpha = 0.15f)
                            else AlertRed.copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getCategoryIcon(transaction.category),
                        contentDescription = null,
                        tint = if (transaction.type == "INCOME") EmeraldPrimary else AlertRed,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        transaction.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            transaction.category,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("•", fontSize = 11.sp, color = TextMuted)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            df.format(Date(transaction.date)),
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${if (transaction.type == "INCOME") "+" else "-"} ₹${String.format("%,.0f", transaction.amount)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (transaction.type == "INCOME") EmeraldPrimary else TextPrimary
                )
                
                Spacer(modifier = Modifier.width(4.dp))
                
                // Extra actions dropdown
                var expanded by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { expanded = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Actions", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit / Update", color = TextPrimary) },
                            onClick = {
                                onEdit()
                                expanded = false
                            },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(16.dp)) }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate", color = TextPrimary) },
                            onClick = {
                                onDuplicate()
                                expanded = false
                            },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp)) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = AlertRed) },
                            onClick = {
                                onDelete()
                                expanded = false
                            },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = AlertRed, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }
    }
}

fun getCategoryIcon(cat: String): ImageVector {
    return when (cat.lowercase()) {
        "food" -> Icons.Default.Restaurant
        "groceries" -> Icons.Default.ShoppingCart
        "fuel" -> Icons.Default.LocalGasStation
        "transport" -> Icons.Default.DirectionsCar
        "rent" -> Icons.Default.Home
        "emi", "loan" -> Icons.Default.CreditCard
        "shopping" -> Icons.Default.ShoppingBag
        "medical" -> Icons.Default.MedicalServices
        "entertainment" -> Icons.Default.Movie
        "utilities" -> Icons.Default.Bolt
        "salary" -> Icons.Default.Payments
        "subscriptions" -> Icons.Default.Subscriptions
        "investment" -> Icons.Default.ShowChart
        else -> Icons.Default.Paid
    }
}

// Quick Add Dialog implementation
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddDialog(
    type: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(if (type == "INCOME") "Salary" else "Food") }
    var paymentMode by remember { mutableStateOf("UPI") }
    var merchant by remember { mutableStateOf("") }

    val categories = if (type == "INCOME") {
        listOf("Salary", "Freelancing", "Interest", "Rental", "Cash", "Bonus", "Dividend", "Other")
    } else {
        listOf("Food", "Groceries", "Fuel", "Transport", "Rent", "EMI", "Shopping", "Medical", "Entertainment", "Utilities", "Subscriptions", "Miscellaneous")
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, BorderColor, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Quick Add ${type.lowercase().replaceFirstChar { it.uppercase() }}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (type == "INCOME") EmeraldPrimary else AlertRed
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth().testTag("quick_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanSecondary,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount (₹)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth().testTag("quick_amount_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanSecondary,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                // Category dropdown simulation
                var catExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { catExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderColor),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Category: $category", color = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, color = TextPrimary) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                // Payment mode select row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("CASH", "CARD", "UPI").forEach { mode ->
                        val isSelected = paymentMode == mode
                        Button(
                            onClick = { paymentMode = mode },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) CyanSecondary else SurfaceVariantDark,
                                contentColor = if (isSelected) Color.Black else TextSecondary
                            )
                        ) {
                            Text(mode, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant / Payee (Optional)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanSecondary,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    val amount = amountStr.toDoubleOrNull() ?: 0.0
                    Button(
                        onClick = { onConfirm(title, amount, category, paymentMode, merchant) },
                        enabled = title.isNotEmpty() && amount > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Save", color = Color.Black)
                    }
                }
            }
        }
    }
}
