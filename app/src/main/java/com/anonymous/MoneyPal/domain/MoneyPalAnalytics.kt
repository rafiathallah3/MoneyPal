package com.anonymous.MoneyPal.domain

import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class SummaryMode {
    DAY,
    MONTH,
    YEAR,
    ALL
}

data class DailySummary(
    val totalIncome: Double,
    val totalExpenses: Double,
    val netBalance: Double
)

data class CategorySlice(
    val categoryId: String,
    val name: String,
    val icon: String,
    val colorHex: String,
    val amount: Double,
    val percentage: Float,
    val count: Int
)

data class TrendPoint(
    val label: String,
    val income: Double,
    val expense: Double
)

object MoneyPalAnalytics {

    private val monthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
    private val shortMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)
    private val shortMonthYearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yy", Locale.US)

    fun filterByPeriod(
        transactions: List<TransactionEntity>,
        mode: SummaryMode,
        referenceDate: LocalDate = LocalDate.now()
    ): List<TransactionEntity> {
        return when (mode) {
            SummaryMode.DAY -> {
                val target = referenceDate.toString()
                transactions.filter { it.date.take(10) == target }
            }
            SummaryMode.MONTH -> {
                val prefix = referenceDate.format(monthFormatter)
                transactions.filter { it.date.startsWith(prefix) }
            }
            SummaryMode.YEAR -> {
                val prefix = referenceDate.year.toString()
                transactions.filter { it.date.startsWith(prefix) }
            }
            SummaryMode.ALL -> transactions
        }
    }

    fun summarizeList(transactions: List<TransactionEntity>): DailySummary {
        var totalIncome = 0.0
        var totalExpenses = 0.0
        for (tx in transactions) {
            if (tx.type == "income") {
                totalIncome += tx.amount
            } else {
                totalExpenses += tx.amount
            }
        }
        return DailySummary(
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            netBalance = totalIncome - totalExpenses
        )
    }

    fun summarizePeriod(
        transactions: List<TransactionEntity>,
        mode: SummaryMode,
        referenceDate: LocalDate = LocalDate.now()
    ): DailySummary {
        return summarizeList(filterByPeriod(transactions, mode, referenceDate))
    }

    fun categoryBreakdown(
        transactions: List<TransactionEntity>,
        type: String,
        customCategories: List<CategoryEntity> = emptyList(),
        lang: String = "en"
    ): List<CategorySlice> {
        val filtered = transactions.filter { it.type == type }
        val total = filtered.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        val defaultId = if (type == "income") "other_income" else "other_expense"
        val grouped = filtered.groupBy { it.category?.takeIf { c -> c.isNotBlank() } ?: defaultId }

        return grouped.map { (catId, items) ->
            val sum = items.sumOf { it.amount }
            val meta = DefaultCategories.getCategoryById(catId, type, customCategories)
            val name = DefaultCategories.translateCategory(catId, lang, customCategories)
                .ifBlank { meta?.name ?: catId }
            CategorySlice(
                categoryId = catId,
                name = name,
                icon = meta?.icon ?: if (type == "income") "💵" else "📦",
                colorHex = meta?.color ?: "#BDC3C7",
                amount = sum,
                percentage = ((sum / total) * 100.0).toFloat(),
                count = items.size
            )
        }.sortedByDescending { it.amount }
    }

    fun trendSeries(
        transactions: List<TransactionEntity>,
        mode: SummaryMode,
        referenceDate: LocalDate = LocalDate.now()
    ): List<TrendPoint> {
        return when (mode) {
            SummaryMode.DAY -> {
                val summary = summarizePeriod(transactions, SummaryMode.DAY, referenceDate)
                listOf(
                    TrendPoint(
                        label = referenceDate.dayOfMonth.toString(),
                        income = summary.totalIncome,
                        expense = summary.totalExpenses
                    )
                )
            }
            SummaryMode.MONTH -> {
                val ym = YearMonth.from(referenceDate)
                val prefix = ym.format(monthFormatter)
                val monthTxs = transactions.filter { it.date.startsWith(prefix) }
                val byDay = monthTxs.groupBy { it.date.take(10).takeLast(2).toIntOrNull() ?: 0 }
                (1..ym.lengthOfMonth()).map { day ->
                    val items = byDay[day].orEmpty()
                    TrendPoint(
                        label = day.toString(),
                        income = items.filter { it.type == "income" }.sumOf { it.amount },
                        expense = items.filter { it.type == "expense" }.sumOf { it.amount }
                    )
                }
            }
            SummaryMode.YEAR -> {
                val year = referenceDate.year
                val byMonth = transactions
                    .filter { it.date.startsWith("$year-") }
                    .groupBy { it.date.substring(5, 7).toIntOrNull() ?: 0 }
                (1..12).map { month ->
                    val items = byMonth[month].orEmpty()
                    val ym = YearMonth.of(year, month)
                    TrendPoint(
                        label = ym.format(shortMonthFormatter),
                        income = items.filter { it.type == "income" }.sumOf { it.amount },
                        expense = items.filter { it.type == "expense" }.sumOf { it.amount }
                    )
                }
            }
            SummaryMode.ALL -> {
                val endYm = YearMonth.from(referenceDate)
                val months = (11 downTo 0).map { endYm.minusMonths(it.toLong()) }
                val byYm = transactions.groupBy { it.date.take(7) }
                months.map { ym ->
                    val key = ym.format(monthFormatter)
                    val items = byYm[key].orEmpty()
                    TrendPoint(
                        label = ym.format(shortMonthYearFormatter),
                        income = items.filter { it.type == "income" }.sumOf { it.amount },
                        expense = items.filter { it.type == "expense" }.sumOf { it.amount }
                    )
                }
            }
        }
    }

    fun resolveBudgetLimit(
        budgets: List<BudgetEntity>,
        monthKey: String,
        categoryId: String
    ): Double? {
        val monthSpecific = budgets.firstOrNull {
            !it.isDefault && it.monthKey == monthKey && it.categoryId == categoryId
        }
        if (monthSpecific != null) return monthSpecific.amount

        val defaultLimit = budgets.firstOrNull {
            it.isDefault && it.categoryId == categoryId
        }
        return defaultLimit?.amount
    }

    fun formatCurrency(amount: Double, symbol: String): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            isGroupingUsed = true
        }
        val sign = if (amount < 0.0) "-" else ""
        val formatted = formatter.format(abs(amount))
        return "$sign$symbol$formatted"
    }
}
