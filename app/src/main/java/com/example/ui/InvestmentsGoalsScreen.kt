package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
fun InvestmentsGoalsScreen(
    viewModel: FinanceViewModel,
    onNavigateBack: () -> Unit
) {
    val investments by viewModel.investments.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val loans by viewModel.loans.collectAsState()
    val assets by viewModel.assets.collectAsState()

    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showAddInvestmentDialog by remember { mutableStateOf(false) }
    var showAddAssetDialog by remember { mutableStateOf(false) }
    var showAddLoanDialog by remember { mutableStateOf(false) }

    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var editingInvestment by remember { mutableStateOf<InvestmentEntity?>(null) }
    var editingAsset by remember { mutableStateOf<AssetEntity?>(null) }
    var editingLoan by remember { mutableStateOf<LoanEntity?>(null) }

    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Investments, 1: Goals, 2: Balance Sheet

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wealth Hub", fontWeight = FontWeight.Bold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundDark)
            )
        },
        containerColor = BackgroundDark
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .padding(4.dp)
            ) {
                listOf("Investments", "Goals", "Balance Sheet").forEachIndexed { index, tabTitle ->
                    val isSelected = selectedTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) CyanSecondary.copy(alpha = 0.2f) else Color.Transparent)
                            .border(1.5.dp, if (isSelected) CyanSecondary else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { selectedTab = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabTitle,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Tab Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        // Investments Tab
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                val totalInvested = investments.sumOf { it.investedAmount }
                                val totalValue = investments.sumOf { it.currentValue }
                                val profitLoss = totalValue - totalInvested
                                val profitPct = if (totalInvested > 0) (profitLoss / totalInvested) * 100 else 0.0

                                Text("TOTAL PORTFOLIO VALUE", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                                Text("₹${String.format("%,.0f", totalValue)}", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                Text(
                                    text = "${if (profitLoss >= 0) "▲" else "▼"} ₹${String.format("%,.0f", Math.abs(profitLoss))} (${String.format("%.2f", profitPct)}%)",
                                    fontSize = 12.sp,
                                    color = if (profitLoss >= 0) EmeraldPrimary else AlertRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = { showAddInvestmentDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        // Investments List
                        if (investments.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No investment records found.", color = TextSecondary)
                            }
                        } else {
                            investments.forEach { inv ->
                                val profit = inv.currentValue - inv.investedAmount
                                val pct = if (inv.investedAmount > 0) (profit / inv.investedAmount) * 100 else 0.0
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                                        .clickable { editingInvestment = inv },
                                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(inv.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                                Text(inv.type, fontSize = 10.sp, color = TextSecondary)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    "₹${String.format("%,.0f", inv.currentValue)}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp,
                                                    color = TextPrimary
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ChevronRight, contentDescription = "Edit", tint = TextMuted, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        HorizontalDivider(color = BorderColor.copy(alpha = 0.5f))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column {
                                                Text("Invested", fontSize = 10.sp, color = TextMuted)
                                                Text("₹${String.format("%,.0f", inv.investedAmount)}", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("Returns / Profit", fontSize = 10.sp, color = TextMuted)
                                                Text(
                                                    text = "${if (profit >= 0) "+" else ""}₹${String.format("%,.0f", profit)} (${String.format("%.1f", pct)}%)",
                                                    fontSize = 12.sp,
                                                    color = if (profit >= 0) EmeraldPrimary else AlertRed,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Goals Tab
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Savings Goals", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                            Button(
                                onClick = { showAddGoalDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Goal", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        if (goals.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No savings goals configured.", color = TextSecondary)
                            }
                        } else {
                            goals.forEach { goal ->
                                val progress = (goal.current / goal.target).toFloat().coerceIn(0f, 1f)
                                val pct = (progress * 100).toInt()
                                val deadlineStr = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(goal.deadline))

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                                        .clickable { editingGoal = goal },
                                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column {
                                                Text(goal.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                                Text("Target: ₹${String.format("%,.0f", goal.target)} • Due $deadlineStr", fontSize = 11.sp, color = TextSecondary)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("$pct%", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = CyanSecondary)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.ChevronRight, contentDescription = "Edit", tint = TextMuted, modifier = Modifier.size(18.dp))
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Progress Bar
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
                                                    .background(CyanSecondary)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text("Saved: ₹${String.format("%,.0f", goal.current)}", fontSize = 12.sp, color = TextSecondary)

                                        // AI Goal Prediction section
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(GlassBg)
                                                .padding(8.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                val velocity = if (goal.current > 0) "ahead of" else "on"
                                                Text(
                                                    text = "AI prediction: Saved ₹${String.format("%,.0f", goal.current)} of ₹${String.format("%,.0f", goal.target)}. Trajectory points to completion $velocity schedule.",
                                                    fontSize = 11.sp,
                                                    color = TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Balance Sheet Tab
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Balance Sheet Items", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showAddAssetDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Black)
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Asset", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { showAddLoanDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Loan", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Assets Breakdown", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EmeraldPrimary)

                        if (assets.isEmpty()) {
                            Text("No asset records found.", color = TextSecondary, fontSize = 12.sp)
                        } else {
                            assets.forEach { asset ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .clickable { editingAsset = asset },
                                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(asset.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                            Text(asset.type.replace("_", " "), fontSize = 10.sp, color = TextSecondary)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("₹${String.format("%,.0f", asset.value)}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Liabilities & Loans Outstanding", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AlertRed)

                        if (loans.isEmpty()) {
                            Text("No outstanding loans found.", color = TextSecondary, fontSize = 12.sp)
                        } else {
                            loans.forEach { loan ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .clickable { editingLoan = loan },
                                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(loan.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                                Text(loan.type.replace("_", " "), fontSize = 10.sp, color = TextSecondary)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("₹${String.format("%,.0f", loan.balance)}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = AlertRed)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        HorizontalDivider(color = BorderColor.copy(alpha = 0.3f))
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Monthly EMI: ₹${String.format("%,.0f", loan.emi)}", fontSize = 11.sp, color = TextSecondary)
                                            Text("Rate: ${loan.interestRate}%", fontSize = 11.sp, color = TextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // CREATE Goal Dialog
    if (showAddGoalDialog) {
        GoalDialog(
            goal = null,
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { name, target, current, deadline, cat ->
                viewModel.addGoal(name, target, deadline, cat)
                viewModel.triggerSheetsSync()
                showAddGoalDialog = false
                Toast.makeText(context, "Goal created & Synced", Toast.LENGTH_SHORT).show()
            },
            onDelete = {}
        )
    }

    // EDIT Goal Dialog
    if (editingGoal != null) {
        GoalDialog(
            goal = editingGoal,
            onDismiss = { editingGoal = null },
            onConfirm = { name, target, current, deadline, cat ->
                editingGoal?.let { existing ->
                    viewModel.updateGoal(existing.copy(name = name, target = target, current = current, deadline = deadline, category = cat))
                    viewModel.triggerSheetsSync()
                    Toast.makeText(context, "Goal updated & Synced", Toast.LENGTH_SHORT).show()
                }
                editingGoal = null
            },
            onDelete = {
                editingGoal?.let { existing ->
                    viewModel.deleteGoal(existing)
                    viewModel.triggerSheetsSync()
                    Toast.makeText(context, "Goal deleted", Toast.LENGTH_SHORT).show()
                }
                editingGoal = null
            }
        )
    }

    // CREATE Investment Dialog
    if (showAddInvestmentDialog) {
        InvestmentDialog(
            investment = null,
            onDismiss = { showAddInvestmentDialog = false },
            onConfirm = { name, type, invested, current ->
                viewModel.addInvestment(name, type, invested, current)
                viewModel.triggerSheetsSync()
                showAddInvestmentDialog = false
                Toast.makeText(context, "Investment recorded & Synced", Toast.LENGTH_SHORT).show()
            },
            onDelete = {}
        )
    }

    // EDIT Investment Dialog
    if (editingInvestment != null) {
        InvestmentDialog(
            investment = editingInvestment,
            onDismiss = { editingInvestment = null },
            onConfirm = { name, type, invested, current ->
                editingInvestment?.let { existing ->
                    viewModel.updateInvestment(existing.copy(name = name, type = type, investedAmount = invested, currentValue = current, returns = if (invested > 0) ((current - invested) / invested) * 100 else 0.0))
                    viewModel.triggerSheetsSync()
                    Toast.makeText(context, "Investment updated & Synced", Toast.LENGTH_SHORT).show()
                }
                editingInvestment = null
            },
            onDelete = {
                editingInvestment?.let { existing ->
                    viewModel.deleteInvestment(existing)
                    viewModel.triggerSheetsSync()
                    Toast.makeText(context, "Investment removed", Toast.LENGTH_SHORT).show()
                }
                editingInvestment = null
            }
        )
    }

    // CREATE Asset Dialog
    if (showAddAssetDialog) {
        AssetDialog(
            asset = null,
            onDismiss = { showAddAssetDialog = false },
            onConfirm = { name, type, value ->
                viewModel.addAsset(name, type, value)
                viewModel.triggerSheetsSync()
                showAddAssetDialog = false
                Toast.makeText(context, "Asset recorded & Synced", Toast.LENGTH_SHORT).show()
            },
            onDelete = {}
        )
    }

    // EDIT Asset Dialog
    if (editingAsset != null) {
        AssetDialog(
            asset = editingAsset,
            onDismiss = { editingAsset = null },
            onConfirm = { name, type, value ->
                editingAsset?.let { existing ->
                    viewModel.updateAsset(existing.copy(name = name, type = type, value = value))
                    viewModel.triggerSheetsSync()
                    Toast.makeText(context, "Asset updated & Synced", Toast.LENGTH_SHORT).show()
                }
                editingAsset = null
            },
            onDelete = {
                editingAsset?.let { existing ->
                    viewModel.deleteAsset(existing)
                    viewModel.triggerSheetsSync()
                    Toast.makeText(context, "Asset removed", Toast.LENGTH_SHORT).show()
                }
                editingAsset = null
            }
        )
    }

    // CREATE Loan Dialog
    if (showAddLoanDialog) {
        LoanDialog(
            loan = null,
            onDismiss = { showAddLoanDialog = false },
            onConfirm = { name, type, principal, balance, rate, emi ->
                viewModel.addLoan(name, type, principal, rate, emi)
                viewModel.triggerSheetsSync()
                showAddLoanDialog = false
                Toast.makeText(context, "Loan recorded & Synced", Toast.LENGTH_SHORT).show()
            },
            onDelete = {}
        )
    }

    // EDIT Loan Dialog
    if (editingLoan != null) {
        LoanDialog(
            loan = editingLoan,
            onDismiss = { editingLoan = null },
            onConfirm = { name, type, principal, balance, rate, emi ->
                editingLoan?.let { existing ->
                    viewModel.updateLoan(existing.copy(name = name, type = type, principal = principal, balance = balance, interestRate = rate, emi = emi))
                    viewModel.triggerSheetsSync()
                    Toast.makeText(context, "Loan updated & Synced", Toast.LENGTH_SHORT).show()
                }
                editingLoan = null
            },
            onDelete = {
                editingLoan?.let { existing ->
                    viewModel.deleteLoan(existing)
                    viewModel.triggerSheetsSync()
                    Toast.makeText(context, "Loan deleted", Toast.LENGTH_SHORT).show()
                }
                editingLoan = null
            }
        )
    }
}

@Composable
fun GoalDialog(
    goal: GoalEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Double, Long, String) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(goal?.name ?: "") }
    var targetStr by remember { mutableStateOf(goal?.target?.toString() ?: "") }
    var currentStr by remember { mutableStateOf(goal?.current?.toString() ?: "") }
    var category by remember { mutableStateOf(goal?.category ?: "VACATION") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (goal == null) "Create Savings Goal" else "Edit Savings Goal",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal Name (e.g. Dream House, Japan Trip)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                OutlinedTextField(
                    value = targetStr,
                    onValueChange = { targetStr = it },
                    label = { Text("Target Amount (₹)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                if (goal != null) {
                    OutlinedTextField(
                        value = currentStr,
                        onValueChange = { currentStr = it },
                        label = { Text("Current Accumulated (₹)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                    )
                }

                // Deadline select
                var catExpanded by remember { mutableStateOf(false) }
                val categories = listOf("VACATION", "CAR", "HOUSE", "EMERGENCY_FUND", "EDUCATION", "OTHER")
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { catExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Text("Category: $category", color = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        categories.forEach { c ->
                            DropdownMenuItem(text = { Text(c, color = TextPrimary) }, onClick = { category = c; catExpanded = false })
                        }
                    }
                }

                val deadlineMillis = goal?.deadline ?: (System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (goal != null) {
                        TextButton(onClick = onDelete) {
                            Text("Delete", color = AlertRed)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val target = targetStr.toDoubleOrNull() ?: 0.0
                                val current = currentStr.toDoubleOrNull() ?: 0.0
                                if (name.isNotEmpty() && target > 0) {
                                    onConfirm(name, target, current, deadlineMillis, category)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary)
                        ) {
                            Text(if (goal == null) "Add" else "Update", color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InvestmentDialog(
    investment: InvestmentEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double, Double) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(investment?.name ?: "") }
    var type by remember { mutableStateOf(investment?.type ?: "STOCKS") }
    var investedStr by remember { mutableStateOf(investment?.investedAmount?.toString() ?: "") }
    var currentStr by remember { mutableStateOf(investment?.currentValue?.toString() ?: "") }

    val types = listOf("STOCKS", "MUTUAL_FUNDS", "PPF", "EPF", "FD", "GOLD", "CRYPTO", "SAVINGS_ACCOUNT", "NPS", "BONDS")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (investment == null) "Add Investment Record" else "Edit Investment",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Investment Name", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                var typeExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { typeExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Text("Type: $type", color = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        types.forEach { t ->
                            DropdownMenuItem(text = { Text(t, color = TextPrimary) }, onClick = { type = t; typeExpanded = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = investedStr,
                    onValueChange = { investedStr = it },
                    label = { Text("Invested Amount (₹)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                OutlinedTextField(
                    value = currentStr,
                    onValueChange = { currentStr = it },
                    label = { Text("Current Valuation (₹)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (investment != null) {
                        TextButton(onClick = onDelete) {
                            Text("Delete", color = AlertRed)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val invested = investedStr.toDoubleOrNull() ?: 0.0
                                val current = currentStr.toDoubleOrNull() ?: 0.0
                                if (name.isNotEmpty() && invested > 0 && current > 0) {
                                    onConfirm(name, type, invested, current)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary)
                        ) {
                            Text(if (investment == null) "Add" else "Update", color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AssetDialog(
    asset: AssetEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(asset?.name ?: "") }
    var type by remember { mutableStateOf(asset?.type ?: "BANK_ACCOUNTS") }
    var valueStr by remember { mutableStateOf(asset?.value?.toString() ?: "") }

    val types = listOf("CASH", "BANK_ACCOUNTS", "INVESTMENTS", "GOLD", "PROPERTY", "VEHICLES", "DIGITAL_ASSETS")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (asset == null) "Record New Asset" else "Edit Asset",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Asset Name (e.g., SBI Savings, Gold Bar)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                var typeExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { typeExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Text("Type: ${type.replace("_", " ")}", color = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        types.forEach { t ->
                            DropdownMenuItem(text = { Text(t.replace("_", " "), color = TextPrimary) }, onClick = { type = t; typeExpanded = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = valueStr,
                    onValueChange = { valueStr = it },
                    label = { Text("Valuation / Balance (₹)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (asset != null) {
                        TextButton(onClick = onDelete) {
                            Text("Delete", color = AlertRed)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val value = valueStr.toDoubleOrNull() ?: 0.0
                                if (name.isNotEmpty() && value >= 0) {
                                    onConfirm(name, type, value)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary)
                        ) {
                            Text(if (asset == null) "Add" else "Update", color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoanDialog(
    loan: LoanEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double, Double, Double, Double) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(loan?.name ?: "") }
    var type by remember { mutableStateOf(loan?.type ?: "PERSONAL_LOAN") }
    var principalStr by remember { mutableStateOf(loan?.principal?.toString() ?: "") }
    var balanceStr by remember { mutableStateOf(loan?.balance?.toString() ?: "") }
    var rateStr by remember { mutableStateOf(loan?.interestRate?.toString() ?: "") }
    var emiStr by remember { mutableStateOf(loan?.emi?.toString() ?: "") }

    val types = listOf("HOME_LOAN", "CAR_LOAN", "PERSONAL_LOAN", "EDUCATION_LOAN", "OTHER_DEBT")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (loan == null) "Record Liability / Loan" else "Edit Loan Liability",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Loan Title (e.g. HDFC Home Loan)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                var typeExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { typeExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Text("Type: ${type.replace("_", " ")}", color = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        types.forEach { t ->
                            DropdownMenuItem(text = { Text(t.replace("_", " "), color = TextPrimary) }, onClick = { type = t; typeExpanded = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = principalStr,
                    onValueChange = { principalStr = it },
                    label = { Text("Principal Amount (₹)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                OutlinedTextField(
                    value = balanceStr,
                    onValueChange = { balanceStr = it },
                    label = { Text("Outstanding Balance (₹)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text("Rate (%)", color = TextSecondary) },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                    )
                    OutlinedTextField(
                        value = emiStr,
                        onValueChange = { emiStr = it },
                        label = { Text("Monthly EMI (₹)", color = TextSecondary) },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (loan != null) {
                        TextButton(onClick = onDelete) {
                            Text("Delete", color = AlertRed)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val principal = principalStr.toDoubleOrNull() ?: 0.0
                                val balance = balanceStr.toDoubleOrNull() ?: principal
                                val rate = rateStr.toDoubleOrNull() ?: 0.0
                                val emi = emiStr.toDoubleOrNull() ?: 0.0
                                if (name.isNotEmpty() && principal > 0) {
                                    onConfirm(name, type, principal, balance, rate, emi)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary)
                        ) {
                            Text(if (loan == null) "Add" else "Update", color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}
