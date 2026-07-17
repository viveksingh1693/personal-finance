package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class FinanceViewModel(
    application: Application,
    private val repository: FinanceRepository,
    val googleWorkspaceManager: GoogleWorkspaceManager
) : AndroidViewModel(application) {

    // Reactive Flows from DB
    val transactions = repository.allTransactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val budgets = repository.allBudgets.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val goals = repository.allGoals.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val investments = repository.allInvestments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val loans = repository.allLoans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val assets = repository.allAssets.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customCategories = repository.allCustomCategories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI state
    private val _geminiInsights = MutableStateFlow<String>("Tap the refresh button below to invoke Gemini AI for a deep analysis of your cash flow...")
    val geminiInsights: StateFlow<String> = _geminiInsights.asStateFlow()

    private val _isInsightsLoading = MutableStateFlow(false)
    val isInsightsLoading: StateFlow<Boolean> = _isInsightsLoading.asStateFlow()

    private val _voiceParseState = MutableStateFlow<VoiceParseState>(VoiceParseState.Idle)
    val voiceParseState: StateFlow<VoiceParseState> = _voiceParseState.asStateFlow()

    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(listOf(
        ChatMessage("Hello! I am your Finance OS AI Agent. Ask me anything about your spreadsheets, cash flow, spending trends, or budget improvement opportunities.", false)
    ))
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // Filter range state
    private val _selectedFilter = MutableStateFlow(FilterRange.THIS_MONTH)
    val selectedFilter: StateFlow<FilterRange> = _selectedFilter.asStateFlow()

    // Global Search Query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Additional Filters
    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    private val _selectedPaymentModeFilter = MutableStateFlow<String?>(null)
    val selectedPaymentModeFilter: StateFlow<String?> = _selectedPaymentModeFilter.asStateFlow()

    private val _customStartDate = MutableStateFlow<Long?>(null)
    val customStartDate: StateFlow<Long?> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow<Long?>(null)
    val customEndDate: StateFlow<Long?> = _customEndDate.asStateFlow()

    private val _sortOption = MutableStateFlow<SortOption>(SortOption.DATE_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    val transactionFilters = combine(
        _selectedCategoryFilter,
        _selectedPaymentModeFilter,
        _customStartDate,
        _customEndDate,
        _sortOption
    ) { category, paymentMode, start, end, sort ->
        TransactionFilters(category, paymentMode, start, end, sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionFilters())

    private val _activeBudgetAlert = MutableStateFlow<BudgetAlert?>(null)
    val activeBudgetAlert: StateFlow<BudgetAlert?> = _activeBudgetAlert.asStateFlow()

    init {
        // Seed initial data if DB is empty
        viewModelScope.launch {
            delayForSeeding()
        }
    }

    private suspend fun delayForSeeding() {
        // Check if database is empty to seed
        if (transactions.value.isEmpty()) {
            seedDatabase()
        }
    }

    private suspend fun seedDatabase() {
        // Assets Seeding
        repository.insertAsset(AssetEntity(name = "SBI Savings Account", type = "BANK_ACCOUNTS", value = 85000.0))
        repository.insertAsset(AssetEntity(name = "HDFC Savings Account", type = "BANK_ACCOUNTS", value = 145000.0))
        repository.insertAsset(AssetEntity(name = "Physical Cash", type = "CASH", value = 12500.0))
        repository.insertAsset(AssetEntity(name = "Emergency Fund Cache", type = "BANK_ACCOUNTS", value = 50000.0))

        // Investments Seeding
        repository.insertInvestment(InvestmentEntity(name = "Nifty 50 Index Fund", type = "MUTUAL_FUNDS", investedAmount = 120000.0, currentValue = 142000.0, units = 450.0, returns = 18.33))
        repository.insertInvestment(InvestmentEntity(name = "HDFC Stock", type = "STOCKS", investedAmount = 65000.0, currentValue = 72400.0, units = 40.0, returns = 11.38))
        repository.insertInvestment(InvestmentEntity(name = "Bitcoin", type = "CRYPTO", investedAmount = 40000.0, currentValue = 46500.0, units = 0.015, returns = 16.25))
        repository.insertInvestment(InvestmentEntity(name = "Sovereign Gold Bond", type = "GOLD", investedAmount = 35000.0, currentValue = 39800.0, units = 5.0, returns = 13.71))

        // Loans Seeding
        repository.insertLoan(LoanEntity(name = "HDFC Car Loan", type = "CAR_LOAN", principal = 850000.0, balance = 412000.0, interestRate = 8.75, emi = 15400.0))
        repository.insertLoan(LoanEntity(name = "Education Loan", type = "EDUCATION_LOAN", principal = 400000.0, balance = 185000.0, interestRate = 9.20, emi = 8500.0))

        // Budgets Seeding
        repository.insertBudget(BudgetEntity(category = "Food", amount = 15000.0, period = "MONTHLY", spent = 6750.0))
        repository.insertBudget(BudgetEntity(category = "Groceries", amount = 10000.0, period = "MONTHLY", spent = 4200.0))
        repository.insertBudget(BudgetEntity(category = "Entertainment", amount = 8000.0, period = "MONTHLY", spent = 5800.0))
        repository.insertBudget(BudgetEntity(category = "Fuel", amount = 6000.0, period = "MONTHLY", spent = 3400.0))
        repository.insertBudget(BudgetEntity(category = "Shopping", amount = 12000.0, period = "MONTHLY", spent = 8900.0))

        // Goals Seeding
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, 18)
        repository.insertGoal(GoalEntity(name = "Japan Trip 2027", target = 250000.0, current = 85000.0, deadline = cal.timeInMillis, category = "VACATION"))
        cal.add(Calendar.MONTH, 24)
        repository.insertGoal(GoalEntity(name = "New Laptop Pro", target = 150000.0, current = 90000.0, deadline = cal.timeInMillis, category = "LAPTOP"))

        // Transactions Seeding (Income & Expenses)
        val today = System.currentTimeMillis()
        val oneDay = 24 * 60 * 60 * 1000L

        repository.insertTransaction(TransactionEntity(title = "Monthly Salary Credited", amount = 125000.0, type = "INCOME", category = "Salary", date = today - 15 * oneDay, note = "Primary employer credit", paymentMode = "NET_BANKING"))
        repository.insertTransaction(TransactionEntity(title = "Freelance UI Design Contract", amount = 35000.0, type = "INCOME", category = "Freelancing", date = today - 5 * oneDay, note = "Dashboard wireframe project", paymentMode = "UPI"))
        repository.insertTransaction(TransactionEntity(title = "Stock Dividend Credit", amount = 2400.0, type = "INCOME", category = "Dividend", date = today - 12 * oneDay, note = "TCS dividend", paymentMode = "NET_BANKING"))

        repository.insertTransaction(TransactionEntity(title = "Apartment Rent", amount = 22000.0, type = "EXPENSE", category = "Rent", date = today - 14 * oneDay, note = "Rent for July", paymentMode = "NET_BANKING"))
        repository.insertTransaction(TransactionEntity(title = "Car Loan EMI", amount = 15400.0, type = "EXPENSE", category = "EMI", date = today - 10 * oneDay, note = "Auto-debited", paymentMode = "NET_BANKING", isEmi = true))
        repository.insertTransaction(TransactionEntity(title = "Starbucks Coffee & Snacks", amount = 420.0, type = "EXPENSE", category = "Food", date = today - 1 * oneDay, note = "With team", paymentMode = "UPI", merchant = "Starbucks"))
        repository.insertTransaction(TransactionEntity(title = "Zomato Dinner Order", amount = 1250.0, type = "EXPENSE", category = "Food", date = today - 2 * oneDay, note = "Weekend sushi feast", paymentMode = "UPI", merchant = "Zomato"))
        repository.insertTransaction(TransactionEntity(title = "Weekly Grocery Restock", amount = 3450.0, type = "EXPENSE", category = "Groceries", date = today - 4 * oneDay, note = "Supermarket haul", paymentMode = "CARD", merchant = "Reliance Fresh"))
        repository.insertTransaction(TransactionEntity(title = "Shell Petrol Refuel", amount = 3200.0, type = "EXPENSE", category = "Fuel", date = today - 8 * oneDay, note = "Full tank", paymentMode = "UPI", merchant = "Shell"))
        repository.insertTransaction(TransactionEntity(title = "Movie Tickets & Popcorn", amount = 1100.0, type = "EXPENSE", category = "Entertainment", date = today - 6 * oneDay, note = "Inception re-release", paymentMode = "UPI", merchant = "PVR"))
        repository.insertTransaction(TransactionEntity(title = "Netflix Premium Subscription", amount = 649.0, type = "EXPENSE", category = "Subscriptions", date = today - 12 * oneDay, note = "Monthly billing", paymentMode = "CARD"))
        repository.insertTransaction(TransactionEntity(title = "Amazon Shopping - Running Shoes", amount = 5400.0, type = "EXPENSE", category = "Shopping", date = today - 7 * oneDay, note = "Daily trainers upgrade", paymentMode = "UPI", merchant = "Amazon"))
        repository.insertTransaction(TransactionEntity(title = "Emergency Medical Pharmacy", amount = 1250.0, type = "EXPENSE", category = "Medical", date = today - 3 * oneDay, note = "Prescription pills", paymentMode = "CASH"))
    }

    // Calculations & State Expositions
    val filteredTransactions = combine(
        transactions,
        _selectedFilter,
        _searchQuery,
        transactionFilters
    ) { txs, filter, query, filters ->
        var filtered = txs.filter { tx ->
            when (filter) {
                FilterRange.TODAY -> isSameDay(tx.date, System.currentTimeMillis())
                FilterRange.YESTERDAY -> isSameDay(tx.date, System.currentTimeMillis() - 24 * 60 * 60 * 1000L)
                FilterRange.THIS_WEEK -> isThisWeek(tx.date)
                FilterRange.THIS_MONTH -> isThisMonth(tx.date)
                FilterRange.LAST_MONTH -> isLastMonth(tx.date)
                FilterRange.THIS_YEAR -> isThisYear(tx.date)
                FilterRange.CUSTOM -> {
                    val startOk = filters.customStartDate == null || tx.date >= filters.customStartDate
                    val endOk = filters.customEndDate == null || tx.date <= filters.customEndDate + 86400000L - 1L
                    startOk && endOk
                }
                FilterRange.ALL -> true
            }
        }

        if (filters.category != null) {
            filtered = filtered.filter { it.category.equals(filters.category, ignoreCase = true) }
        }

        if (filters.paymentMode != null) {
            filtered = filtered.filter { it.paymentMode.equals(filters.paymentMode, ignoreCase = true) }
        }

        if (query.isNotEmpty()) {
            filtered = filtered.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.category.contains(query, ignoreCase = true) ||
                        it.merchant.contains(query, ignoreCase = true) ||
                        it.note.contains(query, ignoreCase = true) ||
                        it.paymentMode.contains(query, ignoreCase = true) ||
                        it.tags.contains(query, ignoreCase = true)
            }
        }

        filtered = when (filters.sortOption) {
            SortOption.DATE_DESC -> filtered.sortedByDescending { it.date }
            SortOption.DATE_ASC -> filtered.sortedBy { it.date }
            SortOption.AMOUNT_DESC -> filtered.sortedByDescending { it.amount }
            SortOption.AMOUNT_ASC -> filtered.sortedBy { it.amount }
        }

        filtered
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val financialSummary = combine(transactions, investments, loans, assets) { txs, invs, lns, asts ->
        val currentMonthTxs = txs.filter { isThisMonth(it.date) }
        val income = currentMonthTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
        val expense = currentMonthTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }

        val totalInvs = invs.sumOf { it.currentValue }
        val totalAssets = asts.sumOf { it.value } + totalInvs
        val totalLiabilities = lns.sumOf { it.balance }

        val netWorth = totalAssets - totalLiabilities
        val balance = asts.filter { it.type == "BANK_ACCOUNTS" || it.type == "CASH" }.sumOf { it.value }

        val dailySpending = txs.filter { isSameDay(it.date, System.currentTimeMillis()) && it.type == "EXPENSE" }.sumOf { it.amount }

        FinancialSummaryData(
            currentBalance = balance,
            monthlyIncome = income,
            monthlyExpense = expense,
            savings = (income - expense).coerceAtLeast(0.0),
            totalInvestments = totalInvs,
            netWorth = netWorth,
            dailySpending = dailySpending,
            financialHealthScore = computeHealthScore(income, expense, totalAssets, totalLiabilities)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FinancialSummaryData())

    private fun computeHealthScore(income: Double, expense: Double, assets: Double, liabilities: Double): Int {
        if (income == 0.0 && assets == 0.0) return 50
        val savingsRate = if (income > 0.0) ((income - expense) / income).coerceIn(0.0, 1.0) else 0.0
        val debtRatio = if (assets > 0) (liabilities / assets).coerceIn(0.0, 1.0) else 1.0

        val savingsScore = (savingsRate * 100).toInt()
        val debtScore = ((1.0 - debtRatio) * 100).toInt()

        return ((savingsScore * 0.6) + (debtScore * 0.4)).toInt().coerceIn(10, 100)
    }

    // Actions
    fun setFilter(filter: FilterRange) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: String?) {
        _selectedCategoryFilter.value = category
    }

    fun setPaymentModeFilter(paymentMode: String?) {
        _selectedPaymentModeFilter.value = paymentMode
    }

    fun setCustomDateRange(start: Long?, end: Long?) {
        _customStartDate.value = start
        _customEndDate.value = end
    }

    fun setSortOption(sort: SortOption) {
        _sortOption.value = sort
    }

    fun clearAllFilters() {
        _selectedCategoryFilter.value = null
        _selectedPaymentModeFilter.value = null
        _customStartDate.value = null
        _customEndDate.value = null
        _selectedFilter.value = FilterRange.THIS_MONTH
        _searchQuery.value = ""
        _sortOption.value = SortOption.DATE_DESC
    }

    fun dismissBudgetAlert() {
        _activeBudgetAlert.value = null
    }

    fun checkBudgetLimitsForCategory(category: String) {
        viewModelScope.launch {
            kotlinx.coroutines.delay(300) // Ensure DB update completed
            val allBds = repository.allBudgets.first()
            val budget = allBds.find { it.category.equals(category, ignoreCase = true) }
            if (budget != null) {
                val limit = budget.amount
                val spent = budget.spent
                val ratio = spent / limit
                if (spent > limit) {
                    _activeBudgetAlert.value = BudgetAlert(
                        category = budget.category,
                        limit = limit,
                        spent = spent,
                        isExceeded = true
                    )
                } else if (ratio >= 0.85) {
                    _activeBudgetAlert.value = BudgetAlert(
                        category = budget.category,
                        limit = limit,
                        spent = spent,
                        isExceeded = false
                    )
                }
            }
        }
    }

    fun checkAllBudgetLimits() {
        viewModelScope.launch {
            kotlinx.coroutines.delay(300) // Ensure DB updates completed
            val allBds = repository.allBudgets.first()
            for (budget in allBds) {
                val limit = budget.amount
                val spent = budget.spent
                val ratio = spent / limit
                if (spent > limit) {
                    _activeBudgetAlert.value = BudgetAlert(
                        category = budget.category,
                        limit = limit,
                        spent = spent,
                        isExceeded = true
                    )
                    break
                } else if (ratio >= 0.85) {
                    _activeBudgetAlert.value = BudgetAlert(
                        category = budget.category,
                        limit = limit,
                        spent = spent,
                        isExceeded = false
                    )
                    break
                }
            }
        }
    }

    fun addTransaction(title: String, amount: Double, type: String, category: String, note: String, paymentMode: String, merchant: String, recurrence: String = "NONE", isEmi: Boolean = false, date: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            repository.insertTransaction(
                TransactionEntity(
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    date = date,
                    note = note,
                    paymentMode = paymentMode,
                    merchant = merchant,
                    recurrence = recurrence,
                    isEmi = isEmi
                )
            )
            if (type == "EXPENSE") {
                checkBudgetLimitsForCategory(category)
            }
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.updateTransaction(transaction)
            if (transaction.type == "EXPENSE") {
                checkBudgetLimitsForCategory(transaction.category)
            }
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun duplicateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.insertTransaction(
                transaction.copy(id = 0, date = System.currentTimeMillis(), isSynced = false)
            )
            if (transaction.type == "EXPENSE") {
                checkBudgetLimitsForCategory(transaction.category)
            }
        }
    }

    fun addCustomCategory(name: String, type: String) {
        viewModelScope.launch {
            repository.insertCustomCategory(CustomCategoryEntity(name, type))
        }
    }

    fun addBudget(category: String, amount: Double, period: String) {
        viewModelScope.launch {
            repository.insertBudget(BudgetEntity(category = category, amount = amount, period = period))
        }
    }

    fun addGoal(name: String, target: Double, deadline: Long, category: String) {
        viewModelScope.launch {
            repository.insertGoal(GoalEntity(name = name, target = target, deadline = deadline, category = category))
        }
    }

    fun addInvestment(name: String, type: String, invested: Double, current: Double, units: Double = 0.0) {
        viewModelScope.launch {
            repository.insertInvestment(
                InvestmentEntity(
                    name = name,
                    type = type,
                    investedAmount = invested,
                    currentValue = current,
                    units = units,
                    returns = if (invested > 0) ((current - invested) / invested) * 100 else 0.0
                )
            )
        }
    }

    fun addLoan(name: String, type: String, principal: Double, rate: Double, emi: Double) {
        viewModelScope.launch {
            repository.insertLoan(
                LoanEntity(
                    name = name,
                    type = type,
                    principal = principal,
                    balance = principal,
                    interestRate = rate,
                    emi = emi
                )
            )
        }
    }

    fun addAsset(name: String, type: String, value: Double) {
        viewModelScope.launch {
            repository.insertAsset(AssetEntity(name = name, type = type, value = value))
        }
    }

    fun updateBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.updateBudget(budget)
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
        }
    }

    fun updateGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repository.updateGoal(goal)
        }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
        }
    }

    fun updateInvestment(investment: InvestmentEntity) {
        viewModelScope.launch {
            repository.updateInvestment(investment)
        }
    }

    fun deleteInvestment(investment: InvestmentEntity) {
        viewModelScope.launch {
            repository.deleteInvestment(investment)
        }
    }

    fun updateLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.updateLoan(loan)
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.deleteLoan(loan)
        }
    }

    fun updateAsset(asset: AssetEntity) {
        viewModelScope.launch {
            repository.updateAsset(asset)
        }
    }

    fun deleteAsset(asset: AssetEntity) {
        viewModelScope.launch {
            repository.deleteAsset(asset)
        }
    }

    fun triggerGoogleSignIn() {
        googleWorkspaceManager.signInSimulated()
    }

    fun triggerGoogleSignOut() {
        googleWorkspaceManager.signOut()
    }

    fun triggerSheetsSync() {
        viewModelScope.launch {
            repository.syncWithGoogleSheets()
            checkAllBudgetLimits()
        }
    }

    fun generateGeminiInsights() {
        _isInsightsLoading.value = true
        viewModelScope.launch {
            val res = repository.getGeminiInsights()
            _geminiInsights.value = res
            _isInsightsLoading.value = false
        }
    }

    fun sendChatMessage(text: String) {
        if (text.trim().isEmpty()) return
        val userMsg = ChatMessage(text, true)
        _chatHistory.value = _chatHistory.value + userMsg
        _isChatLoading.value = true

        viewModelScope.launch {
            val response = repository.askGemini(text)
            val aiMsg = ChatMessage(response, false)
            _chatHistory.value = _chatHistory.value + aiMsg
            _isChatLoading.value = false
        }
    }

    fun startVoiceParsing(spokenText: String) {
        _voiceParseState.value = VoiceParseState.Parsing
        viewModelScope.launch {
            val parsed = repository.parseVoiceInput(spokenText)
            _voiceParseState.value = VoiceParseState.Success(parsed)
        }
    }

    fun clearVoiceState() {
        _voiceParseState.value = VoiceParseState.Idle
    }

    // Date Helper Utilities
    private fun isSameDay(millis1: Long, millis2: Long): Boolean {
        val cal1 = Calendar.getInstance().apply { timeInMillis = millis1 }
        val cal2 = Calendar.getInstance().apply { timeInMillis = millis2 }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    private fun isThisWeek(millis: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val now = Calendar.getInstance()
        return cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                cal.get(Calendar.WEEK_OF_YEAR) == now.get(Calendar.WEEK_OF_YEAR)
    }

    private fun isThisMonth(millis: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val now = Calendar.getInstance()
        return cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                cal.get(Calendar.MONTH) == now.get(Calendar.MONTH)
    }

    private fun isLastMonth(millis: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val lastMonth = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
        return cal.get(Calendar.YEAR) == lastMonth.get(Calendar.YEAR) &&
                cal.get(Calendar.MONTH) == lastMonth.get(Calendar.MONTH)
    }

    private fun isThisYear(millis: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val now = Calendar.getInstance()
        return cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    }
}

// Support Classes
data class BudgetAlert(
    val category: String,
    val limit: Double,
    val spent: Double,
    val isExceeded: Boolean
)

enum class SortOption {
    DATE_DESC, DATE_ASC, AMOUNT_DESC, AMOUNT_ASC
}

data class TransactionFilters(
    val category: String? = null,
    val paymentMode: String? = null,
    val customStartDate: Long? = null,
    val customEndDate: Long? = null,
    val sortOption: SortOption = SortOption.DATE_DESC
)

data class FinancialSummaryData(
    val currentBalance: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val savings: Double = 0.0,
    val totalInvestments: Double = 0.0,
    val netWorth: Double = 0.0,
    val dailySpending: Double = 0.0,
    val financialHealthScore: Int = 75
)

data class ChatMessage(val text: String, val isUser: Boolean)

sealed class VoiceParseState {
    object Idle : VoiceParseState()
    object Parsing : VoiceParseState()
    data class Success(val parsed: ParsedTransaction) : VoiceParseState()
}

enum class FilterRange {
    TODAY, YESTERDAY, THIS_WEEK, THIS_MONTH, LAST_MONTH, THIS_YEAR, CUSTOM, ALL
}

class FinanceViewModelFactory(
    private val application: Application,
    private val repository: FinanceRepository,
    private val googleWorkspaceManager: GoogleWorkspaceManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FinanceViewModel(application, repository, googleWorkspaceManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
