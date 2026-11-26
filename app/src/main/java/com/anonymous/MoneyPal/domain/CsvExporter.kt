package com.anonymous.MoneyPal.domain

import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity

object CsvExporter {

    private const val HEADER = "Date,Title,Type,Amount,Category,Description,Created At"

    fun generateCsv(
        transactions: List<TransactionEntity>,
        customCategories: List<CategoryEntity> = emptyList(),
        startDate: String? = null,
        endDate: String? = null
    ): String {
        val filtered = transactions.filter { tx ->
            val txDate = tx.date.take(10)
            val afterStart = startDate.isNullOrBlank() || txDate >= startDate
            val beforeEnd = endDate.isNullOrBlank() || txDate <= endDate
            afterStart && beforeEnd
        }

        val rows = filtered.map { tx ->
            val typeLabel = if (tx.type == "income") "income (+)" else "expense (-)"
            val categoryName = tx.category?.let { catId ->
                DefaultCategories.getCategoryById(catId, tx.type, customCategories)?.name
            }.orEmpty()
            val escapedTitle = escapeCsvField(tx.title)
            val escapedDesc = if (tx.description.isNullOrEmpty()) "" else escapeCsvField(tx.description)
            val escapedCategory = if (categoryName.contains(',') || categoryName.contains('"')) {
                escapeCsvField(categoryName)
            } else {
                categoryName
            }

            listOf(
                tx.date,
                escapedTitle,
                typeLabel,
                formatCsvNumber(tx.amount),
                escapedCategory,
                escapedDesc,
                tx.createdAt
            ).joinToString(",")
        }

        val summary = MoneyPalAnalytics.summarizeList(filtered)
        val summaryLines = listOf(
            "",
            "Summary",
            "Total Transactions,${filtered.size}",
            "Total Income,${formatCsvNumber(summary.totalIncome)}",
            "Total Expenses,${formatCsvNumber(summary.totalExpenses)}",
            "Net Balance,${formatCsvNumber(summary.netBalance)}"
        )

        val mainLines = buildList {
            add(HEADER)
            addAll(rows)
        }

        return (mainLines + summaryLines).joinToString("\n")
    }

    private fun escapeCsvField(value: String): String {
        val sanitized = value.replace("\"", "\"\"")
        return "\"$sanitized\""
    }

    private fun formatCsvNumber(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }
}
