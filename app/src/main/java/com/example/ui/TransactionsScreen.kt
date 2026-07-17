package com.example.ui

import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    viewModel: FinanceViewModel,
    onNavigateToAddTransaction: () -> Unit,
    onNavigateToEditTransaction: (Int) -> Unit
) {
    val txs by viewModel.filteredTransactions.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    
    // Additional Filters collected from ViewModel
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsState()
    val selectedPaymentMode by viewModel.selectedPaymentModeFilter.collectAsState()
    val customStartDate by viewModel.customStartDate.collectAsState()
    val customEndDate by viewModel.customEndDate.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    
    val context = LocalContext.current
    var showFilterSheet by remember { mutableStateOf(false) }

    // Dynamic Category List Generation
    val standardCategories = listOf(
        "Food", "Groceries", "Fuel", "Rent", "EMI", "Shopping", "Medical", "Entertainment", 
        "Travel", "Education", "Bills", "Salary", "Freelancing"
    )
    val txsList by viewModel.transactions.collectAsState()
    val categories = remember(txsList) {
        (txsList.map { it.category } + standardCategories).distinct().sorted()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Transactions Ledger",
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 18.sp
                    )
                },
                actions = {
                    val isConnected by viewModel.googleWorkspaceManager.isSignedIn.collectAsState()
                    IconButton(onClick = { viewModel.triggerSheetsSync() }) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Sync",
                            tint = if (isConnected) EmeraldPrimary else TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundDark)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddTransaction,
                containerColor = EmeraldPrimary,
                contentColor = Color.Black,
                modifier = Modifier.testTag("transactions_fab_add")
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Global search bar and advanced filter button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Search merchant, category, notes...", color = TextMuted, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextSecondary, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("transactions_search_input"),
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

                // Advanced Filter Trigger Button
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceDark)
                        .border(
                            width = 1.dp,
                            color = if (selectedCategory != null || selectedPaymentMode != null || selectedFilter == FilterRange.CUSTOM || sortOption != SortOption.DATE_DESC) CyanSecondary else BorderColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { showFilterSheet = true }
                        .testTag("advanced_filter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Advanced Filters",
                        tint = if (selectedCategory != null || selectedPaymentMode != null || selectedFilter == FilterRange.CUSTOM || sortOption != SortOption.DATE_DESC) CyanSecondary else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    // Indicator badge for active filters
                    if (selectedCategory != null || selectedPaymentMode != null || selectedFilter == FilterRange.CUSTOM || sortOption != SortOption.DATE_DESC) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(8.dp)
                                .background(CyanSecondary, CircleShape)
                        )
                    }
                }
            }

            // Duration Filter Row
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
                            .border(1.dp, if (isSelected) CyanSecondary else BorderColor, RoundedCornerShape(20.dp))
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

            // Advanced Filters details sheet/dialog
            if (showFilterSheet) {
                AlertDialog(
                    onDismissRequest = { showFilterSheet = false },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                tint = CyanSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Advanced Filters",
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Sort Section
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "SORT BY",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val sortOptions = listOf(
                                    SortOption.DATE_DESC to "Newest Date",
                                    SortOption.DATE_ASC to "Oldest Date",
                                    SortOption.AMOUNT_DESC to "Highest Amount",
                                    SortOption.AMOUNT_ASC to "Lowest Amount"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    sortOptions.forEach { (option, label) ->
                                        val isSelected = sortOption == option
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) CyanSecondary.copy(alpha = 0.2f) else SurfaceDark)
                                                .border(1.dp, if (isSelected) CyanSecondary else BorderColor, RoundedCornerShape(8.dp))
                                                .clickable { viewModel.setSortOption(option) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                color = if (isSelected) TextPrimary else TextSecondary,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }

                            // Category Section
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "FILTER BY CATEGORY",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                var categoryExpanded by remember { mutableStateOf(false) }
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { categoryExpanded = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        border = BorderStroke(1.dp, if (selectedCategory != null) CyanSecondary else BorderColor),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceDark),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = selectedCategory ?: "All Categories",
                                                color = if (selectedCategory != null) CyanSecondary else TextPrimary,
                                                fontSize = 13.sp
                                            )
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextSecondary)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = categoryExpanded,
                                        onDismissRequest = { categoryExpanded = false },
                                        modifier = Modifier
                                            .fillMaxWidth(0.7f)
                                            .background(SurfaceDark)
                                            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("All Categories", color = TextPrimary) },
                                            onClick = {
                                                viewModel.setCategoryFilter(null)
                                                categoryExpanded = false
                                            }
                                        )
                                        categories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat, color = TextPrimary) },
                                                onClick = {
                                                    viewModel.setCategoryFilter(cat)
                                                    categoryExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Payment Mode Section
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "FILTER BY PAYMENT MODE",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isAllSelected = selectedPaymentMode == null
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isAllSelected) CyanSecondary.copy(alpha = 0.2f) else SurfaceDark)
                                            .border(1.dp, if (isAllSelected) CyanSecondary else BorderColor, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setPaymentModeFilter(null) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "All Modes",
                                            fontSize = 11.sp,
                                            color = if (isAllSelected) TextPrimary else TextSecondary,
                                            fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }

                                    listOf("CASH", "CARD", "UPI", "NET_BANKING").forEach { mode ->
                                        val isSelected = selectedPaymentMode == mode
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) CyanSecondary.copy(alpha = 0.2f) else SurfaceDark)
                                                .border(1.dp, if (isSelected) CyanSecondary else BorderColor, RoundedCornerShape(8.dp))
                                                .clickable { viewModel.setPaymentModeFilter(mode) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = mode.replace("_", " "),
                                                fontSize = 11.sp,
                                                color = if (isSelected) TextPrimary else TextSecondary,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }

                            // Custom Date Range Section
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "FILTER BY CUSTOM DATE RANGE",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            showDatePicker(context, customStartDate) { start ->
                                                viewModel.setCustomDateRange(start, customEndDate)
                                                viewModel.setFilter(FilterRange.CUSTOM)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(1.dp, if (customStartDate != null) CyanSecondary else BorderColor),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceDark),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = customStartDate?.let { sdf.format(Date(it)) } ?: "Start Date",
                                            color = if (customStartDate != null) CyanSecondary else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            showDatePicker(context, customEndDate) { end ->
                                                viewModel.setCustomDateRange(customStartDate, end)
                                                viewModel.setFilter(FilterRange.CUSTOM)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(1.dp, if (customEndDate != null) CyanSecondary else BorderColor),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceDark),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = customEndDate?.let { sdf.format(Date(it)) } ?: "End Date",
                                            color = if (customEndDate != null) CyanSecondary else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (customStartDate != null || customEndDate != null) {
                                    TextButton(
                                        onClick = {
                                            viewModel.setCustomDateRange(null, null)
                                            viewModel.setFilter(FilterRange.THIS_MONTH)
                                        },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("Clear Dates", color = AlertRed, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { showFilterSheet = false },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary, contentColor = Color.Black),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.clearAllFilters()
                                showFilterSheet = false
                            }
                        ) {
                            Text("Reset All", color = AlertRed)
                        }
                    },
                    containerColor = SurfaceDark,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                )
            }

            // Active Filters Row (Dynamic Breadcrumbs)
            val hasActiveFilters = selectedCategory != null || selectedPaymentMode != null || selectedFilter == FilterRange.CUSTOM || sortOption != SortOption.DATE_DESC
            if (hasActiveFilters) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active Filters:", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    
                    // Category Chip
                    if (selectedCategory != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanSecondary.copy(alpha = 0.15f))
                                .border(1.dp, CyanSecondary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable { viewModel.setCategoryFilter(null) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = selectedCategory!!, color = TextPrimary, fontSize = 10.sp)
                                Icon(Icons.Default.Close, contentDescription = "Remove category filter", tint = TextSecondary, modifier = Modifier.size(12.dp))
                            }
                        }
                    }

                    // Payment Mode Chip
                    if (selectedPaymentMode != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanSecondary.copy(alpha = 0.15f))
                                .border(1.dp, CyanSecondary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable { viewModel.setPaymentModeFilter(null) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = "Mode: $selectedPaymentMode", color = TextPrimary, fontSize = 10.sp)
                                Icon(Icons.Default.Close, contentDescription = "Remove payment mode filter", tint = TextSecondary, modifier = Modifier.size(12.dp))
                            }
                        }
                    }

                    // Custom Date Chip
                    if (selectedFilter == FilterRange.CUSTOM) {
                        val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
                        val dateText = when {
                            customStartDate != null && customEndDate != null -> "${sdf.format(Date(customStartDate!!))}-${sdf.format(Date(customEndDate!!))}"
                            customStartDate != null -> "From ${sdf.format(Date(customStartDate!!))}"
                            customEndDate != null -> "To ${sdf.format(Date(customEndDate!!))}"
                            else -> "Custom Date"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanSecondary.copy(alpha = 0.15f))
                                .border(1.dp, CyanSecondary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.setCustomDateRange(null, null)
                                    viewModel.setFilter(FilterRange.THIS_MONTH)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = dateText, color = TextPrimary, fontSize = 10.sp)
                                Icon(Icons.Default.Close, contentDescription = "Remove date filter", tint = TextSecondary, modifier = Modifier.size(12.dp))
                            }
                        }
                    }

                    // Sort Chip
                    if (sortOption != SortOption.DATE_DESC) {
                        val sortLabel = when (sortOption) {
                            SortOption.DATE_ASC -> "Oldest first"
                            SortOption.AMOUNT_DESC -> "Highest amount"
                            SortOption.AMOUNT_ASC -> "Lowest amount"
                            else -> ""
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanSecondary.copy(alpha = 0.15f))
                                .border(1.dp, CyanSecondary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable { viewModel.setSortOption(SortOption.DATE_DESC) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = "Sort: $sortLabel", color = TextPrimary, fontSize = 10.sp)
                                Icon(Icons.Default.Close, contentDescription = "Remove sort", tint = TextSecondary, modifier = Modifier.size(12.dp))
                            }
                        }
                    }

                    // Reset Filters Button
                    TextButton(
                        onClick = { viewModel.clearAllFilters() },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Text("Clear All", color = AlertRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Ledger Summary Bar
            val totalInflow = txs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val totalOutflow = txs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val netDifference = totalInflow - totalOutflow

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp)),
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
                        Text("TOTAL INFLOW", fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Text("₹${String.format("%,.0f", totalInflow)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TOTAL OUTFLOW", fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Text("₹${String.format("%,.0f", totalOutflow)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlertRed)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("NET MARGIN", fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${if (netDifference >= 0) "+" else ""}₹${String.format("%,.0f", netDifference)}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (netDifference >= 0) EmeraldPrimary else AlertRed
                        )
                    }
                }
            }

            // Transactions lazy list
            if (txs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Inbox,
                            contentDescription = "No items",
                            modifier = Modifier.size(48.dp),
                            tint = TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No transactions found in this range", color = TextSecondary, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(txs, key = { it.id }) { tx ->
                        val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable { onNavigateToEditTransaction(tx.id) },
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
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (tx.type == "INCOME") EmeraldPrimary.copy(alpha = 0.15f)
                                                else AlertRed.copy(alpha = 0.15f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = getCategoryIcon(tx.category),
                                            contentDescription = null,
                                            tint = if (tx.type == "INCOME") EmeraldPrimary else AlertRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            tx.title,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(tx.category, fontSize = 11.sp, color = TextSecondary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("•", fontSize = 11.sp, color = TextMuted)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(df.format(Date(tx.date)), fontSize = 11.sp, color = TextMuted)
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${if (tx.type == "INCOME") "+" else "-"} ₹${String.format("%,.0f", tx.amount)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (tx.type == "INCOME") EmeraldPrimary else TextPrimary
                                    )

                                    Spacer(modifier = Modifier.width(4.dp))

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
                                                    expanded = false
                                                    onNavigateToEditTransaction(tx.id)
                                                },
                                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(16.dp)) }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Duplicate", color = TextPrimary) },
                                                onClick = {
                                                    viewModel.duplicateTransaction(tx)
                                                    expanded = false
                                                    Toast.makeText(context, "Transaction duplicated", Toast.LENGTH_SHORT).show()
                                                },
                                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp)) }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Delete", color = AlertRed) },
                                                onClick = {
                                                    viewModel.deleteTransaction(tx)
                                                    viewModel.triggerSheetsSync()
                                                    expanded = false
                                                    Toast.makeText(context, "Deleted & Synced", Toast.LENGTH_SHORT).show()
                                                },
                                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = AlertRed, modifier = Modifier.size(16.dp)) }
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
    }
}

private fun showDatePicker(
    context: android.content.Context,
    initialTime: Long?,
    onDateSelected: (Long) -> Unit
) {
    val calendar = Calendar.getInstance()
    if (initialTime != null) {
        calendar.timeInMillis = initialTime
    }
    android.app.DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val selectedCal = Calendar.getInstance()
            selectedCal.set(year, month, dayOfMonth, 0, 0, 0)
            selectedCal.set(Calendar.MILLISECOND, 0)
            onDateSelected(selectedCal.timeInMillis)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}
