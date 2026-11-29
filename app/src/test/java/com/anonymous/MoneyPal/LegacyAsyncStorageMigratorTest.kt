package com.anonymous.MoneyPal

import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.LegacyAsyncStorageMigrator
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegacyAsyncStorageMigratorTest {

    @Test
    fun cleanV1Upgrade_migratesAllTransactionsCategoriesBudgetsAndSettings() {
        val raw = mapOf(
            LegacyAsyncStorageMigrator.KEY_TRANSACTIONS to """
                [
                  {
                    "id": "tx-1",
                    "title": "Nasi Goreng",
                    "amount": 25000,
                    "type": "expense",
                    "date": "2026-04-26T12:30:00.000Z",
                    "createdAt": "2026-04-26T12:30:00.000Z",
                    "description": "Lunch with friends",
                    "imageUri": "file:///data/user/0/com.anonymous.MoneyPal/files/receipt_1.jpg",
                    "category": "food"
                  },
                  {
                    "id": "tx-2",
                    "title": "Netflix",
                    "amount": 186000,
                    "type": "expense",
                    "date": "2026-04-01",
                    "createdAt": "2026-04-01T08:00:00.000Z",
                    "category": "entertainment",
                    "isRecurring": true,
                    "recurrenceInterval": "monthly",
                    "recurrenceEndType": "count",
                    "recurrenceCount": 12,
                    "recurrenceRemaining": 10,
                    "lastRecurrenceDate": "2026-05-01T00:00:00Z",
                    "parentId": "tx-parent-0"
                  }
                ]
            """.trimIndent(),
            LegacyAsyncStorageMigrator.KEY_CUSTOM_CATEGORIES to """
                [
                  {"id":"custom_coffee","name":"Coffee","icon":"☕","color":"#6f42c1","type":"expense"}
                ]
            """.trimIndent(),
            LegacyAsyncStorageMigrator.KEY_BUDGET to """
                {
                  "budget": {
                    "2026-04": [
                      {"categoryId": "all", "amount": 5000000},
                      {"categoryId": "food", "amount": 1500000}
                    ]
                  },
                  "default": {
                    "all": 4500000
                  }
                }
            """.trimIndent(),
            LegacyAsyncStorageMigrator.KEY_CURRENCY to "Rp",
            LegacyAsyncStorageMigrator.KEY_THEME to "dark",
            LegacyAsyncStorageMigrator.KEY_LANGUAGE to "id",
            LegacyAsyncStorageMigrator.KEY_REMINDER_ENABLED to "true",
            LegacyAsyncStorageMigrator.KEY_REMINDER_TIME to """{"hour":21,"minute":30}""",
            LegacyAsyncStorageMigrator.KEY_PIN to "1357",
            LegacyAsyncStorageMigrator.KEY_PIN_HINT to "Odd numbers",
            LegacyAsyncStorageMigrator.KEY_HAS_LAUNCHED to "true",
        )

        val payload = LegacyAsyncStorageMigrator.parseLegacyMap(raw)
        assertTrue(payload.hasAnyData)
        assertEquals(2, payload.transactions.size)
        assertEquals("2026-04-26", payload.transactions[0].date)
        assertEquals(
            "file:///data/user/0/com.anonymous.MoneyPal/files/receipt_1.jpg",
            payload.transactions[0].imageUri
        )
        assertTrue(payload.transactions[1].isRecurring)
        assertEquals("monthly", payload.transactions[1].recurrenceInterval)
        assertEquals("2026-05-01", payload.transactions[1].lastRecurrenceDate)
        assertEquals(10, payload.transactions[1].recurrenceRemaining)
        assertEquals("tx-parent-0", payload.transactions[1].parentId)

        assertEquals(1, payload.categories.size)
        assertEquals("Coffee", payload.categories[0].name)
        assertEquals(3, payload.budgets.size)

        val plan = LegacyAsyncStorageMigrator.planMerge(
            legacy = payload,
            existingTransactionIds = emptySet(),
            existingCategoryIds = emptySet(),
            existingBudgetKeys = emptySet(),
            currentSettings = UserSettings(),
        )

        assertEquals(2, plan.transactionsToInsert.size)
        assertEquals(1, plan.categoriesToInsert.size)
        assertEquals(3, plan.budgetsToInsert.size)
        assertEquals("Rp", plan.mergedSettings.currencySymbol)
        assertEquals("dark", plan.mergedSettings.themeMode)
        assertEquals("id", plan.mergedSettings.languageCode)
        assertEquals("1357", plan.mergedSettings.pin)
        assertEquals("Odd numbers", plan.mergedSettings.pinHint)
        assertTrue(plan.mergedSettings.reminderEnabled)
        assertEquals(21, plan.mergedSettings.reminderHour)
        assertEquals(30, plan.mergedSettings.reminderMinute)
        assertTrue(plan.shouldScheduleReminder)
        assertTrue(plan.mergedSettings.hasLaunched)
    }

    @Test
    fun nonDestructiveMerge_preservesV2DataAndSettingsWhenUserUsedV200BeforeHotfix() {
        val raw = mapOf(
            LegacyAsyncStorageMigrator.KEY_TRANSACTIONS to """
                [
                  {"id":"shared-id","title":"Old V1 Title","amount":100,"type":"expense","date":"2026-04-10","createdAt":"2026-04-10T10:00:00Z"},
                  {"id":"v1-only","title":"Old Rent","amount":2000000,"type":"expense","date":"2026-04-01","createdAt":"2026-04-01T09:00:00Z"}
                ]
            """.trimIndent(),
            LegacyAsyncStorageMigrator.KEY_CUSTOM_CATEGORIES to """
                [
                  {"id":"cat-shared","name":"Old Cat","icon":"🍔","color":"#ff0000","type":"expense"},
                  {"id":"cat-v1","name":"Freelance","icon":"💻","color":"#00ff00","type":"income"}
                ]
            """.trimIndent(),
            LegacyAsyncStorageMigrator.KEY_BUDGET to """
                {
                  "budget": {"2026-11": [{"categoryId": "all", "amount": 1000000}]},
                  "default": {"all": 900000}
                }
            """.trimIndent(),
            LegacyAsyncStorageMigrator.KEY_CURRENCY to "Rp",
            LegacyAsyncStorageMigrator.KEY_LANGUAGE to "id",
            LegacyAsyncStorageMigrator.KEY_THEME to "dark",
            LegacyAsyncStorageMigrator.KEY_PIN to "1111",
            LegacyAsyncStorageMigrator.KEY_PIN_HINT to "Old hint",
        )

        val legacy = LegacyAsyncStorageMigrator.parseLegacyMap(raw)
        val v2Settings = UserSettings(
            themeMode = "light",
            currencySymbol = "¥",
            languageCode = "ja",
            pin = "9999",
            pinHint = "New v2 hint",
            hasLaunched = true,
        )

        val plan = LegacyAsyncStorageMigrator.planMerge(
            legacy = legacy,
            existingTransactionIds = setOf("shared-id", "v2-new-tx"),
            existingCategoryIds = setOf("cat-shared"),
            existingBudgetKeys = setOf(Triple("2026-11", "all", false)),
            currentSettings = v2Settings,
        )

        // Only non-conflicting v1 items are inserted; v2 records stay untouched
        assertEquals(listOf("v1-only"), plan.transactionsToInsert.map { it.id })
        assertEquals(listOf("cat-v1"), plan.categoriesToInsert.map { it.id })
        assertEquals(
            listOf(BudgetEntity("default", "all", 900000.0, true)),
            plan.budgetsToInsert
        )

        // User's v2.0.0 customized preferences & PIN are preserved
        assertEquals("light", plan.mergedSettings.themeMode)
        assertEquals("¥", plan.mergedSettings.currencySymbol)
        assertEquals("ja", plan.mergedSettings.languageCode)
        assertEquals("9999", plan.mergedSettings.pin)
        assertEquals("New v2 hint", plan.mergedSettings.pinHint)
    }

    @Test
    fun idempotency_secondRunInsertsNothing() {
        val raw = mapOf(
            LegacyAsyncStorageMigrator.KEY_TRANSACTIONS to """
                [{"id":"tx-a","title":"Coffee","amount":15000,"type":"expense","date":"2026-04-20","createdAt":"2026-04-20T09:00:00Z"}]
            """.trimIndent()
        )
        val legacy = LegacyAsyncStorageMigrator.parseLegacyMap(raw)

        val firstPlan = LegacyAsyncStorageMigrator.planMerge(
            legacy = legacy,
            existingTransactionIds = emptySet(),
            existingCategoryIds = emptySet(),
            existingBudgetKeys = emptySet(),
            currentSettings = UserSettings(),
        )
        assertEquals(1, firstPlan.transactionsToInsert.size)

        val secondPlan = LegacyAsyncStorageMigrator.planMerge(
            legacy = legacy,
            existingTransactionIds = setOf("tx-a"),
            existingCategoryIds = emptySet(),
            existingBudgetKeys = emptySet(),
            currentSettings = firstPlan.mergedSettings,
        )
        assertTrue(secondPlan.transactionsToInsert.isEmpty())
        assertFalse(secondPlan.shouldScheduleReminder)
    }

    @Test
    fun corruptAndPartialJson_recoversValidEntriesWithoutCrashing() {
        val raw = mapOf(
            LegacyAsyncStorageMigrator.KEY_TRANSACTIONS to """
                [
                  "not-an-object",
                  {"id":"bad-neg","title":"Negative","amount":-50,"type":"expense","date":"2026-04-01"},
                  {"id":"bad-date","title":"No Date","amount":100,"type":"expense","date":"invalid"},
                  {"id":"","title":"Missing ID Valid","amount":42000,"type":"income","date":"2026-04-15"}
                ]
            """.trimIndent(),
            LegacyAsyncStorageMigrator.KEY_BUDGET to "{broken json!!!",
            LegacyAsyncStorageMigrator.KEY_REMINDER_TIME to "{not json",
            LegacyAsyncStorageMigrator.KEY_CURRENCY to """{"symbol":"€","name":"Euro"}""",
            LegacyAsyncStorageMigrator.KEY_PIN to "12ab", // invalid PIN
            LegacyAsyncStorageMigrator.KEY_THEME to "neon_rainbow", // invalid theme
            LegacyAsyncStorageMigrator.KEY_LANGUAGE to "xx", // invalid lang
        )

        val payload = LegacyAsyncStorageMigrator.parseLegacyMap(raw)
        assertEquals(1, payload.transactions.size)
        assertEquals("Missing ID Valid", payload.transactions[0].title)
        assertTrue(payload.transactions[0].id.startsWith("legacy_tx_"))
        assertEquals("income", payload.transactions[0].type)
        assertTrue(payload.budgets.isEmpty())
        assertEquals("€", payload.currencySymbol)
        assertNull(payload.pin)
        assertNull(payload.themeMode)
        assertNull(payload.languageCode)
        assertNull(payload.reminderHour)
    }

    @Test
    fun currencyQuotedJsonString_andMissingDbFile_handledSafely() {
        val payload = LegacyAsyncStorageMigrator.parseLegacyMap(
            mapOf(
                LegacyAsyncStorageMigrator.KEY_CURRENCY to "\"¥\"",
                LegacyAsyncStorageMigrator.KEY_LANGUAGE to "\"ja\"",
                LegacyAsyncStorageMigrator.KEY_THEME to "\"light\"",
            )
        )
        assertEquals("¥", payload.currencySymbol)
        assertEquals("ja", payload.languageCode)
        assertEquals("light", payload.themeMode)

        val missingEntries = LegacyAsyncStorageMigrator.readRkStorageFile(
            File("/tmp/does_not_exist_rkstorage_99999")
        )
        assertTrue(missingEntries.isEmpty())
    }
}
