package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FinanceRepository(
    private val dao: FinanceDao,
    private val googleWorkspaceManager: GoogleWorkspaceManager,
    private val geminiFinanceHelper: GeminiFinanceHelper
) {
    // Flow sources
    val allTransactions: Flow<List<TransactionEntity>> = dao.getAllTransactions()
    val allBudgets: Flow<List<BudgetEntity>> = dao.getAllBudgets()
    val allGoals: Flow<List<GoalEntity>> = dao.getAllGoals()
    val allInvestments: Flow<List<InvestmentEntity>> = dao.getAllInvestments()
    val allLoans: Flow<List<LoanEntity>> = dao.getAllLoans()
    val allAssets: Flow<List<AssetEntity>> = dao.getAllAssets()
    val allCustomCategories: Flow<List<CustomCategoryEntity>> = dao.getAllCustomCategories()

    // Base Database Transactions
    suspend fun insertTransaction(transaction: TransactionEntity): Long {
        val id = dao.insertTransaction(transaction)
        // Auto trigger budget update if needed
        updateBudgetSpent(transaction.category)
        return id
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        dao.updateTransaction(transaction)
        updateBudgetSpent(transaction.category)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        dao.deleteTransaction(transaction)
        updateBudgetSpent(transaction.category)
    }

    private suspend fun updateBudgetSpent(category: String) {
        val txs = allTransactions.first()
        val totalSpent = txs.filter { it.category == category && it.type == "EXPENSE" }.sumOf { it.amount }
        val budgetsList = allBudgets.first()
        val budget = budgetsList.find { it.category == category }
        if (budget != null) {
            dao.updateBudget(budget.copy(spent = totalSpent))
        }
    }

    // Budgets
    suspend fun insertBudget(budget: BudgetEntity) = dao.insertBudget(budget)
    suspend fun updateBudget(budget: BudgetEntity) = dao.updateBudget(budget)
    suspend fun deleteBudget(budget: BudgetEntity) = dao.deleteBudget(budget)

    // Goals
    suspend fun insertGoal(goal: GoalEntity) = dao.insertGoal(goal)
    suspend fun updateGoal(goal: GoalEntity) = dao.updateGoal(goal)
    suspend fun deleteGoal(goal: GoalEntity) = dao.deleteGoal(goal)

    // Investments
    suspend fun insertInvestment(investment: InvestmentEntity) = dao.insertInvestment(investment)
    suspend fun updateInvestment(investment: InvestmentEntity) = dao.updateInvestment(investment)
    suspend fun deleteInvestment(investment: InvestmentEntity) = dao.deleteInvestment(investment)

    // Loans
    suspend fun insertLoan(loan: LoanEntity) = dao.insertLoan(loan)
    suspend fun updateLoan(loan: LoanEntity) = dao.updateLoan(loan)
    suspend fun deleteLoan(loan: LoanEntity) = dao.deleteLoan(loan)

    // Assets
    suspend fun insertAsset(asset: AssetEntity) = dao.insertAsset(asset)
    suspend fun updateAsset(asset: AssetEntity) = dao.updateAsset(asset)
    suspend fun deleteAsset(asset: AssetEntity) = dao.deleteAsset(asset)

    // Custom categories
    suspend fun insertCustomCategory(category: CustomCategoryEntity) = dao.insertCustomCategory(category)
    suspend fun deleteCustomCategory(category: CustomCategoryEntity) = dao.deleteCustomCategory(category)

    // Google Workspace Sync
    suspend fun syncWithGoogleSheets() {
        val txs = allTransactions.first()
        val bds = allBudgets.first()
        val gls = allGoals.first()
        val invs = allInvestments.first()
        val lns = allLoans.first()
        val asts = allAssets.first()

        googleWorkspaceManager.performFullSync(txs, bds, gls, invs, lns, asts)

        // Mark local cached transactions as synced
        txs.forEach {
            if (!it.isSynced) {
                dao.updateTransaction(it.copy(isSynced = true))
            }
        }
    }

    // Receipt OCR & Drive upload
    suspend fun uploadReceiptToDrive(fileName: String, fileBytes: ByteArray): String {
        return googleWorkspaceManager.uploadReceiptToDrive(fileName, fileBytes)
    }

    // Docs Report Generation
    suspend fun generateFinancialReport(title: String, content: String): String {
        return googleWorkspaceManager.generateDocReport(title, content)
    }

    // Gmail sending
    suspend fun sendEmailAlert(subject: String, body: String) {
        googleWorkspaceManager.sendEmailAlert(subject, body)
    }

    // Calendar adding
    suspend fun addCalendarReminder(title: String, description: String, dateMillis: Long) {
        googleWorkspaceManager.addCalendarReminder(title, description, dateMillis)
    }

    // Gemini Integrations
    suspend fun getGeminiInsights(): String {
        val txs = allTransactions.first()
        val bds = allBudgets.first()
        val gls = allGoals.first()
        return geminiFinanceHelper.getFinancialInsights(txs, bds, gls)
    }

    suspend fun askGemini(query: String): String {
        val txs = allTransactions.first()
        val bds = allBudgets.first()
        val gls = allGoals.first()
        return geminiFinanceHelper.askFinancialQuestion(query, txs, bds, gls)
    }

    suspend fun parseVoiceInput(text: String): ParsedTransaction {
        return geminiFinanceHelper.parseVoiceCommand(text)
    }
}
