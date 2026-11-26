package com.anonymous.MoneyPal

import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.domain.RecurringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecurringEngineTest {

    private fun sampleTemplate(
        id: String = "tpl-1",
        date: String = "2025-01-01",
        interval: String = "daily",
        endType: String = "forever",
        count: Int? = null,
        remaining: Int? = null
    ) = TransactionEntity(
        id = id,
        title = "Coffee Subscription",
        amount = 5.0,
        type = "expense",
        date = date,
        createdAt = "2025-01-01T08:00:00Z",
        category = "food",
        isRecurring = true,
        recurrenceInterval = interval,
        recurrenceEndType = endType,
        recurrenceCount = count,
        recurrenceRemaining = remaining,
        lastRecurrenceDate = null,
        parentId = null
    )

    @Test
    fun dailyForeverGeneratesAllDueInstancesAndIsIdempotent() {
        val template = sampleTemplate(date = "2025-01-01", interval = "daily", endType = "forever")
        val today = LocalDate.of(2025, 1, 4)

        val (firstRun, changed1) = RecurringEngine.processRecurring(listOf(template), today)
        assertTrue(changed1)
        assertEquals(4, firstRun.size) // 1 template + 3 generated (Jan 2, 3, 4)

        val generated = firstRun.filter { it.parentId == template.id }
        assertEquals(listOf("2025-01-02", "2025-01-03", "2025-01-04"), generated.map { it.date })
        assertTrue(generated.all { !it.isRecurring && it.id.startsWith("rec_${template.id}_") })
        assertTrue(generated.all { it.recurrenceInterval == null })

        val updatedTemplate = firstRun.first { it.id == template.id }
        assertEquals("2025-01-04", updatedTemplate.lastRecurrenceDate)

        // Running again on the same day must be idempotent
        val (secondRun, changed2) = RecurringEngine.processRecurring(firstRun, today)
        assertFalse(changed2)
        assertEquals(firstRun.size, secondRun.size)
    }

    @Test
    fun countLimitStopsAtRemainingZero() {
        val template = sampleTemplate(
            id = "tpl-weekly",
            date = "2025-01-01",
            interval = "weekly",
            endType = "count",
            count = 2,
            remaining = 2
        )
        val today = LocalDate.of(2025, 2, 15)

        val (result, changed) = RecurringEngine.processRecurring(listOf(template), today)
        assertTrue(changed)
        val generated = result.filter { it.parentId == "tpl-weekly" }
        assertEquals(2, generated.size)
        assertEquals(listOf("2025-01-08", "2025-01-15"), generated.map { it.date })

        val updatedTemplate = result.first { it.id == "tpl-weekly" }
        assertEquals(0, updatedTemplate.recurrenceRemaining)
        assertEquals("2025-01-15", updatedTemplate.lastRecurrenceDate)
    }

    @Test
    fun monthlyAndYearlyIntervalsWorkCorrectly() {
        val monthly = sampleTemplate(id = "tpl-m", date = "2025-01-31", interval = "monthly", endType = "forever")
        val yearly = sampleTemplate(id = "tpl-y", date = "2023-03-10", interval = "yearly", endType = "forever")
        val today = LocalDate.of(2025, 4, 1)

        val (result, changed) = RecurringEngine.processRecurring(listOf(monthly, yearly), today)
        assertTrue(changed)

        val monthlyInstances = result.filter { it.parentId == "tpl-m" }
        assertEquals(listOf("2025-02-28", "2025-03-28"), monthlyInstances.map { it.date })

        val yearlyInstances = result.filter { it.parentId == "tpl-y" }
        assertEquals(listOf("2024-03-10", "2025-03-10"), yearlyInstances.map { it.date })
        assertNull(yearlyInstances.first().recurrenceEndType)
    }
}
