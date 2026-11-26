package com.anonymous.MoneyPal

import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.domain.SummaryMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MoneyPalAnalyticsTest {

    private val sampleTransactions = listOf(
        TransactionEntity("1", "Salary", 3000.0, "income", "2025-03-01", "2025-03-01T09:00:00Z", category = "salary"),
        TransactionEntity("2", "Lunch", 25.0, "expense", "2025-03-15", "2025-03-15T12:00:00Z", category = "food"),
        TransactionEntity("3", "Bus", 5.0, "expense", "2025-03-15", "2025-03-15T18:00:00Z", category = "transport"),
        TransactionEntity("4", "Dinner", 70.0, "expense", "2025-03-20", "2025-03-20T19:00:00Z", category = "food"),
        TransactionEntity("5", "Bonus", 500.0, "income", "2025-02-10", "2025-02-10T10:00:00Z", category = "gift"),
        TransactionEntity("6", "Old Expense", 200.0, "expense", "2024-12-05", "2024-12-05T10:00:00Z", category = "shopping")
    )

    @Test
    fun summarizeDayMonthYearAndAllTime() {
        val ref = LocalDate.of(2025, 3, 15)

        val day = MoneyPalAnalytics.summarizePeriod(sampleTransactions, SummaryMode.DAY, ref)
        assertEquals(0.0, day.totalIncome, 0.001)
        assertEquals(30.0, day.totalExpenses, 0.001)
        assertEquals(-30.0, day.netBalance, 0.001)

        val month = MoneyPalAnalytics.summarizePeriod(sampleTransactions, SummaryMode.MONTH, ref)
        assertEquals(3000.0, month.totalIncome, 0.001)
        assertEquals(100.0, month.totalExpenses, 0.001)
        assertEquals(2900.0, month.netBalance, 0.001)

        val year = MoneyPalAnalytics.summarizePeriod(sampleTransactions, SummaryMode.YEAR, ref)
        assertEquals(3500.0, year.totalIncome, 0.001)
        assertEquals(100.0, year.totalExpenses, 0.001)
        assertEquals(3400.0, year.netBalance, 0.001)

        val all = MoneyPalAnalytics.summarizePeriod(sampleTransactions, SummaryMode.ALL, ref)
        assertEquals(3500.0, all.totalIncome, 0.001)
        assertEquals(300.0, all.totalExpenses, 0.001)
        assertEquals(3200.0, all.netBalance, 0.001)
    }

    @Test
    fun categoryBreakdownComputesPercentagesAndCustomNames() {
        val customCats = listOf(
            CategoryEntity("custom_pet", "Pets", "🐾", "#FFAA00", "expense")
        )
        val txs = listOf(
            TransactionEntity("1", "Lunch", 75.0, "expense", "2025-03-15", "2025-03-15T12:00:00Z", category = "food"),
            TransactionEntity("2", "Dog Food", 25.0, "expense", "2025-03-16", "2025-03-16T12:00:00Z", category = "custom_pet")
        )

        val slices = MoneyPalAnalytics.categoryBreakdown(txs, "expense", customCats, lang = "id")
        assertEquals(2, slices.size)
        assertEquals("food", slices[0].categoryId)
        assertEquals("Makanan & Minuman", slices[0].name)
        assertEquals(75f, slices[0].percentage, 0.01f)

        assertEquals("custom_pet", slices[1].categoryId)
        assertEquals("Pets", slices[1].name)
        assertEquals("🐾", slices[1].icon)
        assertEquals(25f, slices[1].percentage, 0.01f)
    }

    @Test
    fun resolveBudgetLimitPrefersMonthSpecificOverDefault() {
        val budgets = listOf(
            BudgetEntity("default", "all", 1000.0, isDefault = true),
            BudgetEntity("2025-03", "all", 1200.0, isDefault = false),
            BudgetEntity("default", "food", 300.0, isDefault = true)
        )

        assertEquals(1200.0, MoneyPalAnalytics.resolveBudgetLimit(budgets, "2025-03", "all")!!, 0.001)
        assertEquals(1000.0, MoneyPalAnalytics.resolveBudgetLimit(budgets, "2025-04", "all")!!, 0.001)
        assertEquals(300.0, MoneyPalAnalytics.resolveBudgetLimit(budgets, "2025-03", "food")!!, 0.001)
        assertNull(MoneyPalAnalytics.resolveBudgetLimit(budgets, "2025-03", "transport"))
    }

    @Test
    fun trendSeriesReturnsExpectedBucketCounts() {
        val ref = LocalDate.of(2025, 3, 15)
        assertEquals(31, MoneyPalAnalytics.trendSeries(sampleTransactions, SummaryMode.MONTH, ref).size)
        assertEquals(12, MoneyPalAnalytics.trendSeries(sampleTransactions, SummaryMode.YEAR, ref).size)
        assertEquals(12, MoneyPalAnalytics.trendSeries(sampleTransactions, SummaryMode.ALL, ref).size)
    }

    @Test
    fun formatCurrencyHandlesPositiveNegativeAndSymbols() {
        assertEquals("$1,234.50", MoneyPalAnalytics.formatCurrency(1234.5, "$"))
        assertEquals("-Rp50,000.00", MoneyPalAnalytics.formatCurrency(-50000.0, "Rp"))
        assertEquals("€0.00", MoneyPalAnalytics.formatCurrency(0.0, "€"))
    }
}
