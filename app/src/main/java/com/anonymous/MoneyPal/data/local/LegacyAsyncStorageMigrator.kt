package com.anonymous.MoneyPal.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.anonymous.MoneyPal.data.remote.BackupBudgetMapper
import com.anonymous.MoneyPal.data.remote.LegacyBudgetData
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.io.File

/**
 * Migrates legacy MoneyPal v1 (React Native / Expo) data stored in Android's
 * AsyncStorage SQLite database (`RKStorage` -> table `catalystLocalStorage`)
 * into MoneyPal v2's Room database and DataStore settings.
 *
 * The migration is strictly non-destructive:
 * - Opens `RKStorage` in READ-ONLY mode and never modifies or deletes it.
 * - Merges transactions, custom categories, and budgets without overwriting
 *   any newer records already created in v2.
 * - Restores v1 settings, PIN, and daily reminder only where v2 is still at defaults.
 */
object LegacyAsyncStorageMigrator {

    const val RK_STORAGE_DB_NAME = "RKStorage"
    const val RK_STORAGE_TABLE = "catalystLocalStorage"

    const val KEY_TRANSACTIONS = "moneypal_transactions"
    const val KEY_CUSTOM_CATEGORIES = "moneypal_custom_categories"
    const val KEY_BUDGET = "moneypal_budget"
    const val KEY_CURRENCY = "moneypal_matauang"
    const val KEY_THEME = "moneypal_theme"
    const val KEY_LANGUAGE = "moneypal_language"
    const val KEY_REMINDER_ENABLED = "moneypal_daily_reminder"
    const val KEY_REMINDER_TIME = "moneypal_daily_reminder_time"
    const val KEY_PIN = "moneypal_pin"
    const val KEY_PIN_HINT = "moneypal_pin_hint"
    const val KEY_HAS_LAUNCHED = "moneypal_has_launched"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val validCurrencies: Set<String> = CURRENCIES.map { it.symbol }.toSet()
    private val validLanguages: Set<String> = LANGUAGES.map { it.code }.toSet()
    private val validThemes: Set<String> = setOf("sistem", "light", "dark")

    data class LegacyPayload(
        val transactions: List<TransactionEntity> = emptyList(),
        val categories: List<CategoryEntity> = emptyList(),
        val budgets: List<BudgetEntity> = emptyList(),
        val themeMode: String? = null,
        val currencySymbol: String? = null,
        val languageCode: String? = null,
        val reminderEnabled: Boolean? = null,
        val reminderHour: Int? = null,
        val reminderMinute: Int? = null,
        val pin: String? = null,
        val pinHint: String? = null,
        val hasLaunched: Boolean = false,
    ) {
        val hasAnyData: Boolean
            get() = transactions.isNotEmpty() ||
                categories.isNotEmpty() ||
                budgets.isNotEmpty() ||
                themeMode != null ||
                currencySymbol != null ||
                languageCode != null ||
                reminderEnabled != null ||
                pin != null ||
                hasLaunched
    }

    data class MergePlan(
        val transactionsToInsert: List<TransactionEntity>,
        val categoriesToInsert: List<CategoryEntity>,
        val budgetsToInsert: List<BudgetEntity>,
        val mergedSettings: UserSettings,
        val shouldScheduleReminder: Boolean,
    )

    /**
     * Reads all key-value rows from React Native AsyncStorage's `RKStorage` SQLite file.
     * Returns an empty map if the file does not exist or cannot be read.
     */
    fun readRkStorage(context: Context): Map<String, String> {
        val dbFile = context.applicationContext.getDatabasePath(RK_STORAGE_DB_NAME)
        return readRkStorageFile(dbFile)
    }

    fun readRkStorageFile(dbFile: File): Map<String, String> {
        if (!dbFile.exists() || !dbFile.isFile || dbFile.length() == 0L) {
            return emptyMap()
        }
        val result = linkedMapOf<String, String>()
        var db: SQLiteDatabase? = null
        try {
            db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            val cursor = db.rawQuery(
                "SELECT key, value FROM $RK_STORAGE_TABLE",
                null
            )
            cursor.use { c ->
                val keyIdx = c.getColumnIndex("key")
                val valIdx = c.getColumnIndex("value")
                if (keyIdx >= 0 && valIdx >= 0) {
                    while (c.moveToNext()) {
                        val k = c.getString(keyIdx)
                        val v = c.getString(valIdx)
                        if (!k.isNullOrBlank() && v != null) {
                            result[k] = v
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Never crash startup if RKStorage is missing, locked, or malformed
        } finally {
            runCatching { db?.close() }
        }
        return result
    }

    /**
     * Resiliently parses all legacy `moneypal_*` keys from an AsyncStorage key-value map.
     * Malformed JSON in one key never prevents other keys from being recovered.
     */
    fun parseLegacyMap(entries: Map<String, String>): LegacyPayload {
        if (entries.isEmpty()) return LegacyPayload()

        val transactions = parseTransactions(entries[KEY_TRANSACTIONS])
        val categories = parseCategories(entries[KEY_CUSTOM_CATEGORIES])
        val budgets = parseBudgets(entries[KEY_BUDGET])

        val themeMode = unquote(entries[KEY_THEME])
            ?.lowercase()
            ?.takeIf { it in validThemes }

        val currencySymbol = parseCurrency(entries[KEY_CURRENCY])
        val languageCode = unquote(entries[KEY_LANGUAGE])
            ?.lowercase()
            ?.takeIf { it in validLanguages }

        val reminderEnabled = unquote(entries[KEY_REMINDER_ENABLED])
            ?.lowercase()
            ?.let { raw ->
                when (raw) {
                    "true", "1" -> true
                    "false", "0" -> false
                    else -> null
                }
            }

        val (reminderHour, reminderMinute) = parseReminderTime(entries[KEY_REMINDER_TIME])

        val pin = unquote(entries[KEY_PIN])
            ?.takeIf { it.length == 4 && it.all { ch -> ch.isDigit() } }

        val pinHint = unquote(entries[KEY_PIN_HINT])
            ?.takeIf { it.isNotBlank() }

        val hasLaunchedFlag = unquote(entries[KEY_HAS_LAUNCHED])
            ?.equals("true", ignoreCase = true) == true

        val hasLaunched = hasLaunchedFlag ||
            transactions.isNotEmpty() ||
            categories.isNotEmpty() ||
            budgets.isNotEmpty()

        return LegacyPayload(
            transactions = transactions,
            categories = categories,
            budgets = budgets,
            themeMode = themeMode,
            currencySymbol = currencySymbol,
            languageCode = languageCode,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            pin = pin,
            pinHint = pinHint,
            hasLaunched = hasLaunched,
        )
    }

    /**
     * Computes a non-destructive merge plan combining legacy v1 data with existing v2 state.
     * Existing v2 records always win on primary-key conflicts; v1 settings only fill v2 defaults.
     */
    fun planMerge(
        legacy: LegacyPayload,
        existingTransactionIds: Set<String>,
        existingCategoryIds: Set<String>,
        existingBudgetKeys: Set<Triple<String, String, Boolean>>,
        currentSettings: UserSettings,
    ): MergePlan {
        val txToInsert = legacy.transactions
            .distinctBy { it.id }
            .filter { it.id !in existingTransactionIds }

        val catToInsert = legacy.categories
            .distinctBy { it.id }
            .filter { it.id !in existingCategoryIds }

        val budgetToInsert = legacy.budgets
            .distinctBy { Triple(it.monthKey, it.categoryId, it.isDefault) }
            .filter { Triple(it.monthKey, it.categoryId, it.isDefault) !in existingBudgetKeys }

        val mergedTheme = if (currentSettings.themeMode == "sistem" && legacy.themeMode != null) {
            legacy.themeMode
        } else {
            currentSettings.themeMode
        }

        val mergedCurrency = if (currentSettings.currencySymbol == "$" && legacy.currencySymbol != null) {
            legacy.currencySymbol
        } else {
            currentSettings.currencySymbol
        }

        val mergedLanguage = if (currentSettings.languageCode == "en" && legacy.languageCode != null) {
            legacy.languageCode
        } else {
            currentSettings.languageCode
        }

        val restorePin = currentSettings.pin.isBlank() && !legacy.pin.isNullOrBlank()
        val mergedPin = if (restorePin) legacy.pin!! else currentSettings.pin
        val mergedPinHint = if (restorePin) {
            legacy.pinHint.orEmpty()
        } else {
            currentSettings.pinHint
        }

        val restoreReminder = !currentSettings.reminderEnabled && legacy.reminderEnabled == true
        val mergedReminderEnabled = currentSettings.reminderEnabled || (legacy.reminderEnabled == true)
        val mergedReminderHour = if (!currentSettings.reminderEnabled && legacy.reminderHour != null) {
            legacy.reminderHour
        } else {
            currentSettings.reminderHour
        }
        val mergedReminderMinute = if (!currentSettings.reminderEnabled && legacy.reminderMinute != null) {
            legacy.reminderMinute
        } else {
            currentSettings.reminderMinute
        }

        val mergedHasLaunched = currentSettings.hasLaunched || legacy.hasLaunched

        val mergedSettings = currentSettings.copy(
            themeMode = mergedTheme,
            currencySymbol = mergedCurrency,
            languageCode = mergedLanguage,
            reminderEnabled = mergedReminderEnabled,
            reminderHour = mergedReminderHour,
            reminderMinute = mergedReminderMinute,
            hasLaunched = mergedHasLaunched,
            pin = mergedPin,
            pinHint = mergedPinHint,
        )

        return MergePlan(
            transactionsToInsert = txToInsert,
            categoriesToInsert = catToInsert,
            budgetsToInsert = budgetToInsert,
            mergedSettings = mergedSettings,
            shouldScheduleReminder = restoreReminder,
        )
    }

    private fun parseTransactions(raw: String?): List<TransactionEntity> {
        if (raw.isNullOrBlank()) return emptyList()
        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull() as? JsonArray
            ?: return emptyList()

        val list = mutableListOf<TransactionEntity>()
        root.forEachIndexed { idx, element ->
            val obj = element as? JsonObject ?: return@forEachIndexed
            val amount = (obj["amount"] as? JsonPrimitive)?.let {
                it.doubleOrNull ?: it.contentOrNull?.toDoubleOrNull()
            } ?: return@forEachIndexed
            if (amount.isNaN() || amount.isInfinite() || amount < 0.0) return@forEachIndexed

            val rawDate = (obj["date"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val normalizedDate = normalizeIsoDate(rawDate) ?: return@forEachIndexed

            val rawType = (obj["type"] as? JsonPrimitive)?.contentOrNull?.trim()?.lowercase()
            val type = if (rawType == "income") "income" else "expense"

            val rawId = (obj["id"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val id = rawId.ifBlank { "legacy_tx_${idx}_${normalizedDate}_${amount.toLong()}" }

            val title = (obj["title"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val createdAt = (obj["createdAt"] as? JsonPrimitive)?.contentOrNull?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "${normalizedDate}T00:00:00Z"

            val description = (obj["description"] as? JsonPrimitive)?.contentOrNull
                ?.trim()?.takeIf { it.isNotEmpty() }
            val imageUri = (obj["imageUri"] as? JsonPrimitive)?.contentOrNull
                ?.trim()?.takeIf { it.isNotEmpty() }
            val category = (obj["category"] as? JsonPrimitive)?.contentOrNull
                ?.trim()?.takeIf { it.isNotEmpty() }
            val isRecurring = (obj["isRecurring"] as? JsonPrimitive)?.booleanOrNull ?: false
            val recurrenceInterval = (obj["recurrenceInterval"] as? JsonPrimitive)?.contentOrNull
                ?.trim()?.lowercase()?.takeIf { it in setOf("daily", "weekly", "monthly", "yearly") }
            val recurrenceEndType = (obj["recurrenceEndType"] as? JsonPrimitive)?.contentOrNull
                ?.trim()?.lowercase()?.takeIf { it in setOf("forever", "count") }
            val recurrenceCount = (obj["recurrenceCount"] as? JsonPrimitive)?.intOrNull
            val recurrenceRemaining = (obj["recurrenceRemaining"] as? JsonPrimitive)?.intOrNull
            val lastRecurrenceDate = (obj["lastRecurrenceDate"] as? JsonPrimitive)?.contentOrNull
                ?.trim()?.let { normalizeIsoDate(it) }
            val parentId = (obj["parentId"] as? JsonPrimitive)?.contentOrNull
                ?.trim()?.takeIf { it.isNotEmpty() }

            list.add(
                TransactionEntity(
                    id = id,
                    title = title,
                    amount = amount,
                    type = type,
                    date = normalizedDate,
                    createdAt = createdAt,
                    description = description,
                    imageUri = imageUri,
                    category = category,
                    isRecurring = isRecurring,
                    recurrenceInterval = recurrenceInterval,
                    recurrenceEndType = recurrenceEndType,
                    recurrenceCount = recurrenceCount,
                    recurrenceRemaining = recurrenceRemaining,
                    lastRecurrenceDate = lastRecurrenceDate,
                    parentId = parentId,
                )
            )
        }
        return list
    }

    private fun parseCategories(raw: String?): List<CategoryEntity> {
        if (raw.isNullOrBlank()) return emptyList()
        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull() as? JsonArray
            ?: return emptyList()

        val list = mutableListOf<CategoryEntity>()
        for (element in root) {
            val obj = element as? JsonObject ?: continue
            val id = (obj["id"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val name = (obj["name"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            if (id.isBlank() || name.isBlank()) continue
            val icon = (obj["icon"] as? JsonPrimitive)?.contentOrNull?.trim()
                ?.takeIf { it.isNotEmpty() } ?: "🏷️"
            val color = (obj["color"] as? JsonPrimitive)?.contentOrNull?.trim()
                ?.takeIf { it.isNotEmpty() } ?: "#007bff"
            val rawType = (obj["type"] as? JsonPrimitive)?.contentOrNull?.trim()?.lowercase()
            val type = if (rawType == "income") "income" else "expense"
            list.add(CategoryEntity(id = id, name = name, icon = icon, color = color, type = type))
        }
        return list
    }

    private fun parseBudgets(raw: String?): List<BudgetEntity> {
        if (raw.isNullOrBlank()) return emptyList()
        val data = runCatching { json.decodeFromString<LegacyBudgetData>(raw) }.getOrNull()
            ?: return emptyList()
        return BackupBudgetMapper.fromLegacyBudgetData(data)
            .filter { !it.amount.isNaN() && !it.amount.isInfinite() && it.amount > 0.0 }
    }

    private fun parseCurrency(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        // Case 1: JSON object {"symbol":"Rp","name":"Indonesian Rupiah"}
        if (trimmed.startsWith("{")) {
            val obj = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() as? JsonObject
            val sym = (obj?.get("symbol") as? JsonPrimitive)?.contentOrNull?.trim()
            if (sym != null && sym in validCurrencies) return sym
        }
        // Case 2: Plain string or JSON-quoted string
        val plain = unquote(trimmed)
        return plain?.takeIf { it in validCurrencies }
    }

    private fun parseReminderTime(raw: String?): Pair<Int?, Int?> {
        if (raw.isNullOrBlank()) return null to null
        val obj = runCatching { json.parseToJsonElement(raw) }.getOrNull() as? JsonObject
            ?: return null to null
        val hour = (obj["hour"] as? JsonPrimitive)?.intOrNull?.coerceIn(0, 23)
        val minute = (obj["minute"] as? JsonPrimitive)?.intOrNull?.coerceIn(0, 59)
        return hour to minute
    }

    private fun unquote(raw: String?): String? {
        if (raw == null) return null
        val t = raw.trim()
        if (t.isEmpty()) return null
        return if (t.length >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            t.substring(1, t.length - 1).trim().takeIf { it.isNotEmpty() }
        } else {
            t
        }
    }

    private fun normalizeIsoDate(raw: String): String? {
        if (raw.length < 10) return null
        val prefix = raw.substring(0, 10)
        // Strict YYYY-MM-DD shape check
        if (prefix[4] != '-' || prefix[7] != '-') return null
        val y = prefix.substring(0, 4).toIntOrNull() ?: return null
        val m = prefix.substring(5, 7).toIntOrNull() ?: return null
        val d = prefix.substring(8, 10).toIntOrNull() ?: return null
        if (y !in 1970..2200 || m !in 1..12 || d !in 1..31) return null
        return prefix
    }
}
