package com.anonymous.MoneyPal.domain

import com.anonymous.MoneyPal.data.local.TransactionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object RecurringEngine {

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun processRecurring(
        transactions: List<TransactionEntity>,
        today: LocalDate = LocalDate.now()
    ): Pair<List<TransactionEntity>, Boolean> {
        if (transactions.isEmpty()) return transactions to false

        val todayStr = today.format(isoDateFormatter)
        val result = transactions.toMutableList()
        val existingIds = transactions.mapTo(HashSet(transactions.size)) { it.id }
        var hasOverallChanges = false

        val templates = transactions.filter { it.isRecurring && it.parentId == null }

        for (template in templates) {
            val interval = template.recurrenceInterval ?: continue
            val endType = template.recurrenceEndType ?: "forever"
            val lastDateStr = template.lastRecurrenceDate ?: template.date
            var lastDate = parseDateOrNull(lastDateStr) ?: continue
            var remaining = template.recurrenceRemaining ?: template.recurrenceCount ?: 0
            var nextDate = addInterval(lastDate, interval) ?: continue
            var hasTemplateChanges = false

            while (
                nextDate.format(isoDateFormatter) <= todayStr &&
                (endType == "forever" || remaining > 0)
            ) {
                val epochMillis = nextDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                val instanceId = "rec_${template.id}_$epochMillis"
                val nextDateStr = nextDate.format(isoDateFormatter)

                if (existingIds.add(instanceId)) {
                    val instance = template.copy(
                        id = instanceId,
                        date = nextDateStr,
                        createdAt = Instant.now().toString(),
                        isRecurring = false,
                        recurrenceInterval = null,
                        recurrenceEndType = null,
                        recurrenceCount = null,
                        recurrenceRemaining = null,
                        lastRecurrenceDate = null,
                        parentId = template.id
                    )
                    result.add(instance)
                    hasTemplateChanges = true
                    hasOverallChanges = true
                }

                lastDate = nextDate
                if (endType == "count") {
                    remaining = (remaining - 1).coerceAtLeast(0)
                }
                nextDate = addInterval(lastDate, interval) ?: break
            }

            if (hasTemplateChanges) {
                val updatedLastDateStr = lastDate.format(isoDateFormatter)
                val idx = result.indexOfFirst { it.id == template.id }
                if (idx >= 0) {
                    result[idx] = result[idx].copy(
                        lastRecurrenceDate = updatedLastDateStr,
                        recurrenceRemaining = if (endType == "count") remaining else template.recurrenceRemaining
                    )
                }
            }
        }

        return result to hasOverallChanges
    }

    fun addInterval(date: LocalDate, interval: String): LocalDate? = when (interval) {
        "daily" -> date.plusDays(1)
        "weekly" -> date.plusWeeks(1)
        "monthly" -> date.plusMonths(1)
        "yearly" -> date.plusYears(1)
        else -> null
    }

    private fun parseDateOrNull(dateStr: String): LocalDate? =
        runCatching { LocalDate.parse(dateStr.take(10), isoDateFormatter) }.getOrNull()
}
