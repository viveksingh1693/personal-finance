package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val amount: Double,
    val type: String, // "INCOME" or "EXPENSE"
    val category: String,
    val date: Long, // timestamp
    val note: String = "",
    val paymentMode: String = "CASH", // "CASH", "CARD", "UPI", "NET_BANKING"
    val merchant: String = "",
    val priority: String = "MEDIUM", // "LOW", "MEDIUM", "HIGH"
    val tags: String = "", // comma-separated
    val driveReceiptUrl: String? = null,
    val location: String? = null,
    val recurrence: String = "NONE", // "NONE", "WEEKLY", "MONTHLY", "YEARLY"
    val isEmi: Boolean = false,
    val isSynced: Boolean = false
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String, // "ALL" or specific category
    val amount: Double,
    val period: String, // "DAILY", "WEEKLY", "MONTHLY"
    val spent: Double = 0.0
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val target: Double,
    val current: Double = 0.0,
    val deadline: Long, // timestamp
    val category: String, // e.g., "VACATION", "CAR", "HOUSE", "EMERGENCY_FUND"
    val prediction: String = ""
)

@Entity(tableName = "investments")
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "STOCKS", "MUTUAL_FUNDS", "PPF", "EPF", "FD", "GOLD", "CRYPTO", "SAVINGS_ACCOUNT", "NPS", "BONDS"
    val investedAmount: Double,
    val currentValue: Double,
    val units: Double = 0.0,
    val returns: Double = 0.0
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "HOME_LOAN", "CAR_LOAN", "PERSONAL_LOAN", "EDUCATION_LOAN"
    val principal: Double,
    val balance: Double,
    val interestRate: Double, // e.g., 8.5 (percent)
    val emi: Double
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "CASH", "BANK_ACCOUNTS", "INVESTMENTS", "GOLD", "PROPERTY", "VEHICLES", "DIGITAL_ASSETS"
    val value: Double
)

@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey val name: String,
    val type: String // "INCOME" or "EXPENSE"
)
