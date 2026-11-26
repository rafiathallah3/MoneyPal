package com.anonymous.MoneyPal.data.remote

import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import kotlinx.serialization.Serializable

@Serializable
data class LegacyBudgetLimit(
    val categoryId: String,
    val amount: Double
)

@Serializable
data class LegacyBudgetData(
    val budget: Map<String, List<LegacyBudgetLimit>> = emptyMap(),
    val default: Map<String, Double> = emptyMap()
)

@Serializable
data class LegacyCurrency(
    val symbol: String = "$",
    val name: String = "US Dollar"
)

@Serializable
data class LegacyNotificationTime(
    val hour: Int = 20,
    val minute: Int = 0
)

@Serializable
data class LegacyNotificationPref(
    val opsi: Boolean = false,
    val waktu: LegacyNotificationTime = LegacyNotificationTime()
)

@Serializable
data class LegacyPreferenceData(
    val mataUang: LegacyCurrency = LegacyCurrency(),
    val notifikasi: LegacyNotificationPref = LegacyNotificationPref()
)

@Serializable
data class MoneyPalBackup(
    val transactions: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val images: Map<String, String> = emptyMap(),
    val budget: LegacyBudgetData = LegacyBudgetData(),
    val preference: LegacyPreferenceData = LegacyPreferenceData(),
    val backupCreatedAt: String = "",
    val version: Int = 1
)

object BackupBudgetMapper {
    fun toLegacyBudgetData(entities: List<BudgetEntity>): LegacyBudgetData {
        val monthly = linkedMapOf<String, MutableList<LegacyBudgetLimit>>()
        val defaults = linkedMapOf<String, Double>()

        for (entity in entities) {
            if (entity.isDefault) {
                defaults[entity.categoryId] = entity.amount
            } else {
                monthly.getOrPut(entity.monthKey) { mutableListOf() }
                    .add(LegacyBudgetLimit(entity.categoryId, entity.amount))
            }
        }
        return LegacyBudgetData(budget = monthly, default = defaults)
    }

    fun fromLegacyBudgetData(data: LegacyBudgetData): List<BudgetEntity> {
        val entities = mutableListOf<BudgetEntity>()
        for ((monthKey, limits) in data.budget) {
            for (limit in limits) {
                entities.add(
                    BudgetEntity(
                        monthKey = monthKey,
                        categoryId = limit.categoryId,
                        amount = limit.amount,
                        isDefault = false
                    )
                )
            }
        }
        for ((categoryId, amount) in data.default) {
            entities.add(
                BudgetEntity(
                    monthKey = "default",
                    categoryId = categoryId,
                    amount = amount,
                    isDefault = true
                )
            )
        }
        return entities
    }
}
