package com.anonymous.MoneyPal

import com.anonymous.MoneyPal.data.remote.BackupBudgetMapper
import com.anonymous.MoneyPal.data.remote.DriveSyncManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCompatibilityTest {

    private val syncManager = DriveSyncManager()

    private val legacyReactNativeJson = """
        {
          "transactions": [
            {
              "id": "1736928000000",
              "title": "Nasi Goreng",
              "amount": 25000,
              "type": "expense",
              "date": "2025-01-15",
              "createdAt": "2025-01-15T12:30:00.000Z",
              "description": "Extra egg",
              "imageUri": "file:///data/user/0/com.anonymous.MoneyPal/files/img1.jpg",
              "category": "food",
              "isRecurring": false
            },
            {
              "id": "1736928000001",
              "title": "Netflix",
              "amount": 120000,
              "type": "expense",
              "date": "2025-01-01",
              "createdAt": "2025-01-01T08:00:00.000Z",
              "category": "entertainment",
              "isRecurring": true,
              "recurrenceInterval": "monthly",
              "recurrenceEndType": "forever",
              "lastRecurrenceDate": "2025-01-01"
            }
          ],
          "categories": [
            {
              "id": "cat_custom_1",
              "name": "Coffee",
              "icon": "☕",
              "color": "#6F4E37",
              "type": "expense"
            }
          ],
          "images": {
            "file:///data/user/0/com.anonymous.MoneyPal/files/img1.jpg": "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
          },
          "budget": {
            "budget": {
              "2025-01": [
                { "categoryId": "all", "amount": 5000000 },
                { "categoryId": "food", "amount": 1500000 }
              ]
            },
            "default": {
              "all": 4000000
            }
          },
          "preference": {
            "mataUang": {
              "symbol": "Rp",
              "name": "Indonesian Rupiah"
            },
            "notifikasi": {
              "opsi": true,
              "waktu": {
                "hour": 21,
                "minute": 30
              }
            }
          },
          "backupCreatedAt": "2025-01-15T13:00:00.000Z",
          "version": 1
        }
    """.trimIndent()

    @Test
    fun parsesLegacyMoneyPalV1BackupAndRoundTripsCleanly() {
        val parsed = syncManager.decodeBackup(legacyReactNativeJson)

        assertEquals(1, parsed.version)
        assertEquals(2, parsed.transactions.size)
        assertEquals("Nasi Goreng", parsed.transactions[0].title)
        assertEquals("monthly", parsed.transactions[1].recurrenceInterval)
        assertTrue(parsed.transactions[1].isRecurring)

        assertEquals(1, parsed.categories.size)
        assertEquals("☕", parsed.categories[0].icon)

        assertEquals(1, parsed.images.size)
        assertTrue(parsed.images.containsKey("file:///data/user/0/com.anonymous.MoneyPal/files/img1.jpg"))

        assertEquals("Rp", parsed.preference.mataUang.symbol)
        assertTrue(parsed.preference.notifikasi.opsi)
        assertEquals(21, parsed.preference.notifikasi.waktu.hour)
        assertEquals(30, parsed.preference.notifikasi.waktu.minute)

        // Verify BudgetEntity conversion round-trip
        val entities = BackupBudgetMapper.fromLegacyBudgetData(parsed.budget)
        assertEquals(3, entities.size)
        val rebuiltBudget = BackupBudgetMapper.toLegacyBudgetData(entities)
        assertEquals(parsed.budget, rebuiltBudget)

        // Verify JSON encode -> decode round-trip
        val encoded = syncManager.encodeBackup(parsed)
        val reparsed = syncManager.decodeBackup(encoded)
        assertEquals(parsed, reparsed)
    }
}
