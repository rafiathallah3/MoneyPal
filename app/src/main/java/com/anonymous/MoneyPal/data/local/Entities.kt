package com.anonymous.MoneyPal.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "transactions")
@Serializable
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val type: String, // "income" | "expense"
    val date: String, // YYYY-MM-DD
    val createdAt: String, // ISO-8601
    val description: String? = null,
    val imageUri: String? = null,
    val category: String? = null,
    val isRecurring: Boolean = false,
    val recurrenceInterval: String? = null, // "daily" | "weekly" | "monthly" | "yearly"
    val recurrenceEndType: String? = null, // "forever" | "count"
    val recurrenceCount: Int? = null,
    val recurrenceRemaining: Int? = null,
    val lastRecurrenceDate: String? = null,
    val parentId: String? = null
)

@Entity(tableName = "categories")
@Serializable
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,
    val color: String,
    val type: String // "income" | "expense"
)

@Entity(
    tableName = "budgets",
    primaryKeys = ["monthKey", "categoryId", "isDefault"]
)
data class BudgetEntity(
    val monthKey: String, // "YYYY-MM" or "default"
    val categoryId: String, // "all" for overall
    val amount: Double,
    val isDefault: Boolean
)
