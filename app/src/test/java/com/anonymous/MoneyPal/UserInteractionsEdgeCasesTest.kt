package com.anonymous.MoneyPal

import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.LocalizationManager
import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.LANGUAGES
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.domain.CalculatorLogic
import com.anonymous.MoneyPal.domain.CalculatorState
import com.anonymous.MoneyPal.domain.CsvExporter
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.domain.RecurringEngine
import com.anonymous.MoneyPal.domain.SummaryMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * Covers both everyday and uncommon user interaction flows:
 * - Recurring transactions across month-ends, leap years, count limits, and long absences
 * - Budget overrides vs defaults and deleted custom category fallbacks
 * - Calculator edge cases (divide-by-zero, chained ops, 10-digit limit)
 * - CSV export with commas, quotes, newlines, and Unicode
 * - Localization key parity & placeholder substitution across all 8 languages
 */
class UserInteractionsEdgeCasesTest {

    @Test
    fun recurringEngine_jan31Monthly_handlesFeb28AndLeapYearFeb29Safely() {
        val parent = TransactionEntity(
            id = "rec-jan31",
            title = "Rent",
            amount = 3000000.0,
            type = "expense",
            date = "2028-01-31",
            createdAt = "2028-01-31T08:00:00Z",
            category = "housing",
            isRecurring = true,
            recurrenceInterval = "monthly",
            recurrenceEndType = "forever",
            lastRecurrenceDate = "2028-01-31",
        )

        // 2028 is a leap year: Jan 31 -> Feb 29 -> Mar 29
        val (updated, changed) = RecurringEngine.processRecurring(
            transactions = listOf(parent),
            today = LocalDate.of(2028, 4, 1)
        )
        assertTrue(changed)
        val generatedDates = updated.filter { it.parentId == "rec-jan31" }.map { it.date }
        assertTrue(generatedDates.contains("2028-02-29"))
        assertTrue(generatedDates.size >= 2)

        // Running again on the same day must be idempotent
        val (_, changedAgain) = RecurringEngine.processRecurring(
            transactions = updated,
            today = LocalDate.of(2028, 4, 1)
        )
        assertFalse(changedAgain)
    }

    @Test
    fun recurringEngine_countLimitedStopsExactlyAtZeroEvenAfterLongAbsence() {
        val parent = TransactionEntity(
            id = "rec-installment",
            title = "Laptop Installment",
            amount = 1500000.0,
            type = "expense",
            date = "2026-01-01",
            createdAt = "2026-01-01T08:00:00Z",
            category = "shopping",
            isRecurring = true,
            recurrenceInterval = "monthly",
            recurrenceEndType = "count",
            recurrenceCount = 3,
            recurrenceRemaining = 2,
            lastRecurrenceDate = "2026-01-01",
        )

        // User disappears for 10 months — should ONLY generate the remaining 2 occurrences!
        val (updated, changed) = RecurringEngine.processRecurring(
            transactions = listOf(parent),
            today = LocalDate.of(2026, 11, 15)
        )
        assertTrue(changed)
        val children = updated.filter { it.parentId == "rec-installment" }
        assertEquals(2, children.size)
        val updatedParent = updated.first { it.id == "rec-installment" }
        assertEquals(0, updatedParent.recurrenceRemaining)
    }

    @Test
    fun budgetAndAnalytics_monthOverrideVsDefaultAndDeletedCustomCategoryFallback() {
        val budgets = listOf(
            BudgetEntity("default", "all", 4000000.0, isDefault = true),
            BudgetEntity("2026-11", "all", 5500000.0, isDefault = false),
            BudgetEntity("default", "food", 1200000.0, isDefault = true),
        )

        // Month-specific overrides default
        assertEquals(5500000.0, MoneyPalAnalytics.resolveBudgetLimit(budgets, "2026-11", "all")!!, 0.01)
        // Future month falls back to default
        assertEquals(4000000.0, MoneyPalAnalytics.resolveBudgetLimit(budgets, "2026-12", "all")!!, 0.01)
        assertEquals(1200000.0, MoneyPalAnalytics.resolveBudgetLimit(budgets, "2026-12", "food")!!, 0.01)

        // Deleted custom category still renders cleanly in breakdown
        val txs = listOf(
            TransactionEntity("1", "Old Coffee", 30000.0, "expense", "2026-11-27", "2026-11-27T09:00:00Z", category = "deleted_custom_cat"),
            TransactionEntity("2", "Food", 70000.0, "expense", "2026-11-27", "2026-11-27T12:00:00Z", category = "food"),
        )
        val slices = MoneyPalAnalytics.categoryBreakdown(txs, "expense", emptyList(), "ja")
        assertEquals(2, slices.size)
        val totalPct = slices.sumOf { it.percentage.toDouble() }
        assertEquals(100.0, totalPct, 0.2)

        // Year boundary filtering: Dec 31 vs Jan 1
        val boundaryTxs = listOf(
            TransactionEntity("a", "NYE", 100.0, "expense", "2025-12-31", "2025-12-31T23:59:00Z"),
            TransactionEntity("b", "NYD", 200.0, "expense", "2026-01-01", "2026-01-01T00:01:00Z"),
        )
        val year2026 = MoneyPalAnalytics.filterByPeriod(boundaryTxs, SummaryMode.YEAR, LocalDate.of(2026, 6, 15))
        assertEquals(listOf("b"), year2026.map { it.id })
    }

    @Test
    fun calculatorLogic_divideByZeroChainedOpsAndDigitLimit() {
        var state = CalculatorState()
        // 100 ÷ 0 should never crash or produce NaN/Infinity
        state = CalculatorLogic.onDigit(state, '1')
        state = CalculatorLogic.onDigit(state, '0')
        state = CalculatorLogic.onDigit(state, '0')
        state = CalculatorLogic.onOperator(state, '÷')
        state = CalculatorLogic.onDigit(state, '0')
        state = CalculatorLogic.onEquals(state)
        assertTrue(state.hasError)
        assertEquals(0.0, CalculatorLogic.currentNumericValue(state), 0.001)

        // Chained: 25 + 15 × 2 = 80
        state = CalculatorLogic.onClear()
        state = CalculatorLogic.onDigit(state, '2')
        state = CalculatorLogic.onDigit(state, '5')
        state = CalculatorLogic.onOperator(state, '+')
        state = CalculatorLogic.onDigit(state, '1')
        state = CalculatorLogic.onDigit(state, '5')
        state = CalculatorLogic.onOperator(state, '×')
        state = CalculatorLogic.onDigit(state, '2')
        state = CalculatorLogic.onEquals(state)
        assertEquals("80", state.display)

        // 10-digit cap
        state = CalculatorLogic.onClear()
        repeat(12) { state = CalculatorLogic.onDigit(state, '9') }
        assertTrue(state.display.count { ch -> ch.isDigit() } <= 10)
    }

    @Test
    fun csvExporter_escapesCommasQuotesNewlinesAndUnicode() {
        val txs = listOf(
            TransactionEntity(
                id = "tx-unicode",
                title = "ラーメン, \"Special\"",
                amount = 85000.0,
                type = "expense",
                date = "2026-11-27",
                createdAt = "2026-11-27T12:00:00Z",
                description = "Line1\nLine2, extra",
                category = "food"
            )
        )
        val csv = CsvExporter.generateCsv(
            transactions = txs,
            customCategories = emptyList(),
            startDate = "2026-11-01",
            endDate = "2026-11-30"
        )
        assertTrue(csv.contains("\"ラーメン, \"\"Special\"\"\""))
        assertTrue(csv.contains("\"Line1\nLine2, extra\""))
    }

    @Test
    fun allEightLocales_haveExactKeyParityAndValidTranslations() {
        val localesDir = listOf(
            File("src/main/assets/locales"),
            File("app/src/main/assets/locales"),
        ).first { it.exists() && it.isDirectory }

        val jsonParser = Json { ignoreUnknownKeys = true }
        fun flatten(obj: JsonObject, prefix: String = ""): Map<String, String> {
            val out = linkedMapOf<String, String>()
            for ((k, v) in obj) {
                val full = if (prefix.isEmpty()) k else "$prefix.$k"
                if (v is JsonObject) {
                    out.putAll(flatten(v, full))
                } else {
                    out[full] = v.toString().trim('"')
                }
            }
            return out
        }

        val allMaps = LANGUAGES.associate { lang ->
            val file = File(localesDir, "${lang.code}.json")
            assertTrue("Missing locale file: ${lang.code}.json", file.exists())
            val obj = jsonParser.parseToJsonElement(file.readText(Charsets.UTF_8)) as JsonObject
            lang.code to flatten(obj)
        }

        val enKeys = allMaps.getValue("en").keys
        assertTrue("Expected >300 translation keys", enKeys.size >= 300)

        for ((lang, map) in allMaps) {
            assertEquals("Key mismatch in $lang.json", enKeys, map.keys)
            for ((k, v) in map) {
                assertTrue("Blank translation for $lang:$k", v.isNotBlank())
            }
            // Verify LocalizationManager loads and substitutes placeholders
            val mgr = LocalizationManager { code ->
                File(localesDir, "$code.json").takeIf { it.exists() }?.readText(Charsets.UTF_8)
            }
            val step = mgr.t("welcome.step", lang, mapOf("step" to "2", "total" to "3"))
            assertFalse("Unresolved placeholder in $lang welcome.step: $step", step.contains("{{"))
            assertNotEquals("reset_expenses.message", mgr.t("reset_expenses.message", lang))
            assertNotEquals("calculator.confirm", mgr.t("calculator.confirm", lang))
            assertNotEquals("add_transaction.recurring_section_title", mgr.t("add_transaction.recurring_section_title", lang))

            // Verify category translation & locale helper
            assertTrue(DefaultCategories.translateCategory("food", lang, emptyList()).isNotBlank())
            assertTrue(LocalizationManager.localeForLanguage(lang).language.isNotBlank())
        }
    }
}
