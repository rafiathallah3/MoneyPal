package com.anonymous.MoneyPal

import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.domain.CsvExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    @Test
    fun generatesExactMoneyPalCsvFormatWithEscapingAndSummary() {
        val customCats = listOf(
            CategoryEntity("c1", "Coffee, Tea", "☕", "#6F4E37", "expense")
        )
        val txs = listOf(
            TransactionEntity(
                id = "1",
                title = "Salary \"March\"",
                amount = 2000.0,
                type = "income",
                date = "2025-03-01",
                createdAt = "2025-03-01T09:00:00Z",
                description = "Monthly pay",
                category = "salary"
            ),
            TransactionEntity(
                id = "2",
                title = "Espresso",
                amount = 4.5,
                type = "expense",
                date = "2025-03-10",
                createdAt = "2025-03-10T08:15:00Z",
                description = null,
                category = "c1"
            ),
            TransactionEntity(
                id = "3",
                title = "Out of range",
                amount = 50.0,
                type = "expense",
                date = "2025-02-01",
                createdAt = "2025-02-01T10:00:00Z",
                category = "food"
            )
        )

        val csv = CsvExporter.generateCsv(
            transactions = txs,
            customCategories = customCats,
            startDate = "2025-03-01",
            endDate = "2025-03-31"
        )
        val lines = csv.lines()

        assertEquals("Date,Title,Type,Amount,Category,Description,Created At", lines[0])
        assertEquals(
            "2025-03-01,\"Salary \"\"March\"\"\",income (+),2000,Salary,\"Monthly pay\",2025-03-01T09:00:00Z",
            lines[1]
        )
        assertEquals(
            "2025-03-10,\"Espresso\",expense (-),4.5,\"Coffee, Tea\",,2025-03-10T08:15:00Z",
            lines[2]
        )
        assertTrue(csv.contains("\n\nSummary\nTotal Transactions,2\nTotal Income,2000\nTotal Expenses,4.5\nNet Balance,1995.5"))
    }
}
