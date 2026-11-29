package com.anonymous.MoneyPal.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.anonymous.MoneyPal.data.local.AppDatabase
import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.LegacyAsyncStorageMigrator
import com.anonymous.MoneyPal.data.local.SettingsStore
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.data.local.findCurrencyBySymbol
import com.anonymous.MoneyPal.data.remote.BackupBudgetMapper
import com.anonymous.MoneyPal.data.remote.DriveSyncManager
import com.anonymous.MoneyPal.data.remote.LegacyCurrency
import com.anonymous.MoneyPal.data.remote.LegacyNotificationPref
import com.anonymous.MoneyPal.data.remote.LegacyNotificationTime
import com.anonymous.MoneyPal.data.remote.LegacyPreferenceData
import com.anonymous.MoneyPal.data.remote.MoneyPalBackup
import com.anonymous.MoneyPal.domain.CsvExporter
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.domain.RecurringEngine
import com.anonymous.MoneyPal.domain.SummaryMode
import com.anonymous.MoneyPal.platform.DailyReminderScheduler
import com.anonymous.MoneyPal.platform.MoneyPalWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class MoneyPalRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val settingsStore: SettingsStore,
    private val localizationManager: LocalizationManager,
    private val driveSyncManager: DriveSyncManager = DriveSyncManager()
) {
    private val transactionDao = database.transactionDao()
    private val categoryDao = database.categoryDao()
    private val budgetDao = database.budgetDao()

    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val customCategories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val settings: Flow<UserSettings> = settingsStore.settings

    suspend fun migrateLegacyV1DataIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        if (settingsStore.isLegacyV1Migrated()) return@withContext false

        val rawEntries = LegacyAsyncStorageMigrator.readRkStorage(context)
        if (rawEntries.isEmpty()) {
            settingsStore.setLegacyV1Migrated(true)
            return@withContext false
        }

        val legacy = LegacyAsyncStorageMigrator.parseLegacyMap(rawEntries)
        if (!legacy.hasAnyData) {
            settingsStore.setLegacyV1Migrated(true)
            return@withContext false
        }

        val existingTxIds = transactionDao.getAll().map { it.id }.toSet()
        val existingCatIds = categoryDao.getAll().map { it.id }.toSet()
        val existingBudgetKeys = budgetDao.getAll()
            .map { Triple(it.monthKey, it.categoryId, it.isDefault) }
            .toSet()
        val currentSettings = settingsStore.getCurrentSettings()

        val plan = LegacyAsyncStorageMigrator.planMerge(
            legacy = legacy,
            existingTransactionIds = existingTxIds,
            existingCategoryIds = existingCatIds,
            existingBudgetKeys = existingBudgetKeys,
            currentSettings = currentSettings,
        )

        if (plan.categoriesToInsert.isNotEmpty()) {
            categoryDao.insertIgnoreAll(plan.categoriesToInsert)
        }
        if (plan.transactionsToInsert.isNotEmpty()) {
            transactionDao.insertIgnoreAll(plan.transactionsToInsert)
        }
        if (plan.budgetsToInsert.isNotEmpty()) {
            budgetDao.insertIgnoreAll(plan.budgetsToInsert)
        }

        val merged = plan.mergedSettings
        if (merged.themeMode != currentSettings.themeMode) {
            settingsStore.setThemeMode(merged.themeMode)
        }
        if (merged.currencySymbol != currentSettings.currencySymbol) {
            settingsStore.setCurrencySymbol(merged.currencySymbol)
        }
        if (merged.languageCode != currentSettings.languageCode) {
            settingsStore.setLanguageCode(merged.languageCode)
        }
        if (merged.pin != currentSettings.pin) {
            settingsStore.setPin(merged.pin, merged.pinHint)
        }
        if (merged.reminderEnabled != currentSettings.reminderEnabled ||
            merged.reminderHour != currentSettings.reminderHour ||
            merged.reminderMinute != currentSettings.reminderMinute
        ) {
            settingsStore.setReminder(
                merged.reminderEnabled,
                merged.reminderHour,
                merged.reminderMinute
            )
            if (plan.shouldScheduleReminder) {
                DailyReminderScheduler.scheduleDailyReminder(context, merged.reminderHour, merged.reminderMinute)
            }
        }
        if (merged.hasLaunched && !currentSettings.hasLaunched) {
            settingsStore.setHasLaunched(true)
        }

        settingsStore.setLegacyV1Migrated(true)
        refreshWidget()
        true
    }

    suspend fun upsertTransaction(transaction: TransactionEntity) {
        transactionDao.upsert(transaction)
        refreshWidget()
    }

    suspend fun deleteTransaction(id: String) {
        transactionDao.deleteById(id)
        refreshWidget()
    }

    suspend fun resetAllTransactions() {
        transactionDao.deleteAll()
        refreshWidget()
    }

    suspend fun processRecurringTransactions(today: LocalDate = LocalDate.now()): Boolean {
        val current = transactionDao.getAll()
        val (updated, changed) = RecurringEngine.processRecurring(current, today)
        if (changed) {
            transactionDao.upsertAll(updated)
            refreshWidget()
        }
        return changed
    }

    suspend fun upsertCategory(category: CategoryEntity) {
        categoryDao.upsert(category)
    }

    suspend fun deleteCategory(id: String) {
        categoryDao.deleteById(id)
    }

    suspend fun setBudget(
        monthKey: String,
        categoryId: String,
        amount: Double,
        setAsDefault: Boolean
    ) {
        if (amount <= 0.0) {
            budgetDao.delete(monthKey, categoryId, isDefault = false)
            if (setAsDefault) {
                budgetDao.delete("default", categoryId, isDefault = true)
            }
            return
        }
        budgetDao.upsert(
            BudgetEntity(
                monthKey = monthKey,
                categoryId = categoryId,
                amount = amount,
                isDefault = false
            )
        )
        if (setAsDefault) {
            budgetDao.upsert(
                BudgetEntity(
                    monthKey = "default",
                    categoryId = categoryId,
                    amount = amount,
                    isDefault = true
                )
            )
        }
    }

    suspend fun deleteBudget(monthKey: String, categoryId: String, isDefault: Boolean) {
        budgetDao.delete(monthKey, categoryId, isDefault)
    }

    suspend fun setThemeMode(mode: String) {
        settingsStore.setThemeMode(mode)
    }

    suspend fun setCurrencySymbol(symbol: String) {
        settingsStore.setCurrencySymbol(symbol)
        refreshWidget()
    }

    suspend fun setLanguageCode(code: String) {
        settingsStore.setLanguageCode(code)
        refreshWidget()
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        settingsStore.setReminder(enabled, hour, minute)
        if (enabled) {
            DailyReminderScheduler.scheduleDailyReminder(context, hour, minute)
        } else {
            DailyReminderScheduler.cancelDailyReminder(context)
        }
    }

    suspend fun setHasLaunched(hasLaunched: Boolean) {
        settingsStore.setHasLaunched(hasLaunched)
    }

    suspend fun setPin(pin: String, hint: String) {
        settingsStore.setPin(pin, hint)
    }

    suspend fun clearPin() {
        settingsStore.clearPin()
    }

    suspend fun copyReceiptImageToInternalStorage(sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
                val destFile = File(receiptsDir, "receipt_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
                destFile.absolutePath
            }.getOrNull()
        }

    suspend fun createBackup(): MoneyPalBackup = withContext(Dispatchers.IO) {
        val txs = transactionDao.getAll()
        val cats = categoryDao.getAll()
        val budgetEntities = budgetDao.getAll()
        val userSettings = settingsStore.getCurrentSettings()
        val currency = findCurrencyBySymbol(userSettings.currencySymbol)

        val images = linkedMapOf<String, String>()
        txs.mapNotNull { it.imageUri }.distinct().forEach { uri ->
            val encoded = readImageAsBase64(uri)
            if (encoded != null) {
                images[uri] = encoded
            }
        }

        MoneyPalBackup(
            transactions = txs,
            categories = cats,
            images = images,
            budget = BackupBudgetMapper.toLegacyBudgetData(budgetEntities),
            preference = LegacyPreferenceData(
                mataUang = LegacyCurrency(currency.symbol, currency.name),
                notifikasi = LegacyNotificationPref(
                    opsi = userSettings.reminderEnabled,
                    waktu = LegacyNotificationTime(
                        hour = userSettings.reminderHour,
                        minute = userSettings.reminderMinute
                    )
                )
            ),
            backupCreatedAt = Instant.now().toString(),
            version = 1
        )
    }

    suspend fun exportBackupJson(): String {
        val backup = createBackup()
        return driveSyncManager.encodeBackup(backup)
    }

    fun parseBackupJson(jsonString: String): Result<MoneyPalBackup> {
        return runCatching { driveSyncManager.decodeBackup(jsonString) }
    }

    suspend fun restoreBackup(
        backup: MoneyPalBackup,
        onProgress: (String) -> Unit = {}
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
            val uriRemap = mutableMapOf<String, String>()
            val totalImages = backup.images.size
            var restoredCount = 0

            for ((oldUri, base64Data) in backup.images) {
                restoredCount++
                onProgress("Restoring images: $restoredCount/$totalImages")
                val bytes = runCatching { Base64.decode(base64Data, Base64.DEFAULT) }.getOrNull()
                    ?: continue
                val file = File(receiptsDir, "restored_${UUID.randomUUID()}.jpg")
                file.writeBytes(bytes)
                uriRemap[oldUri] = file.absolutePath
            }

            val restoredTransactions = backup.transactions.map { tx ->
                val mappedUri = tx.imageUri?.let { uriRemap[it] ?: it }
                tx.copy(imageUri = mappedUri)
            }

            transactionDao.replaceAll(restoredTransactions)
            categoryDao.replaceAll(backup.categories)
            budgetDao.replaceAll(BackupBudgetMapper.fromLegacyBudgetData(backup.budget))

            val restoredCurrency = backup.preference.mataUang.symbol
            if (restoredCurrency.isNotBlank()) {
                settingsStore.setCurrencySymbol(restoredCurrency)
            }

            val notif = backup.preference.notifikasi
            settingsStore.setReminder(
                enabled = notif.opsi,
                hour = notif.waktu.hour,
                minute = notif.waktu.minute
            )
            if (notif.opsi) {
                DailyReminderScheduler.scheduleDailyReminder(context, notif.waktu.hour, notif.waktu.minute)
            } else {
                DailyReminderScheduler.cancelDailyReminder(context)
            }

            refreshWidget()
        }
    }

    suspend fun uploadBackupToDrive(accessToken: String): Result<String> {
        val backup = createBackup()
        val result = driveSyncManager.uploadBackup(accessToken, backup)
        if (result.isSuccess) {
            settingsStore.setLastDriveSyncMillis(System.currentTimeMillis())
        }
        return result
    }

    suspend fun restoreBackupFromDrive(
        accessToken: String,
        onProgress: (String) -> Unit = {}
    ): Result<Boolean> {
        val downloadResult = driveSyncManager.downloadBackup(accessToken)
        if (downloadResult.isFailure) {
            return Result.failure(downloadResult.exceptionOrNull() ?: IllegalStateException("Download failed"))
        }
        val backup = downloadResult.getOrNull() ?: return Result.success(false)
        val restoreResult = restoreBackup(backup, onProgress)
        if (restoreResult.isFailure) {
            return Result.failure(restoreResult.exceptionOrNull() ?: IllegalStateException("Restore failed"))
        }
        settingsStore.setLastDriveSyncMillis(System.currentTimeMillis())
        return Result.success(true)
    }

    suspend fun generateCsv(
        startDate: String? = null,
        endDate: String? = null
    ): String {
        val txs = transactionDao.getAll()
        val cats = categoryDao.getAll()
        return CsvExporter.generateCsv(txs, cats, startDate, endDate)
    }

    suspend fun refreshWidget() {
        runCatching {
            val today = LocalDate.now()
            val allTxs = transactionDao.getAll()
            val customCats = categoryDao.getAll()
            val userSettings = settingsStore.getCurrentSettings()
            val lang = userSettings.languageCode
            val symbol = userSettings.currencySymbol

            val todayTxs = MoneyPalAnalytics.filterByPeriod(allTxs, SummaryMode.DAY, today)
            val summary = MoneyPalAnalytics.summarizeList(todayTxs)
            val isPositive = summary.netBalance >= 0.0
            val prefix = if (isPositive) "+ " else "- "
            val netText = "$prefix${MoneyPalAnalytics.formatCurrency(kotlin.math.abs(summary.netBalance), symbol)}"

            val latest = todayTxs.firstOrNull()
            val latestCategoryName = latest?.let { tx ->
                val catMeta = DefaultCategories.getCategoryById(tx.category, tx.type, customCats)
                val translated = DefaultCategories.translateCategory(tx.category, lang, customCats)
                val icon = catMeta?.icon?.let { "$it " }.orEmpty()
                "$icon${translated.ifBlank { tx.title }}"
            }
            val latestDesc = latest?.description?.takeIf { it.isNotBlank() } ?: latest?.title
            val latestAmountText = latest?.let { tx ->
                val sign = if (tx.type == "income") "+" else "-"
                "$sign${MoneyPalAnalytics.formatCurrency(tx.amount, symbol)}"
            }

            MoneyPalWidgetProvider.updateCacheAndRefresh(
                context = context,
                todayLabel = localizationManager.todayLabel(lang),
                txHeaderLabel = localizationManager.t("transactions", lang),
                noTxLabel = localizationManager.t("no_transactions_for_this_summary_mode", lang),
                netText = netText,
                isPositive = isPositive,
                latestCategory = latestCategoryName,
                latestDesc = latestDesc,
                latestAmountText = latestAmountText,
                latestIsIncome = latest?.type == "income",
                extraCount = (todayTxs.size - 1).coerceAtLeast(0)
            )
        }
    }

    private fun readImageAsBase64(uriOrPath: String): String? {
        return runCatching {
            val cleanPath = if (uriOrPath.startsWith("file://")) {
                uriOrPath.removePrefix("file://")
            } else {
                uriOrPath
            }
            val file = File(cleanPath)
            if (file.exists() && file.isFile) {
                Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            } else if (uriOrPath.startsWith("content://")) {
                context.contentResolver.openInputStream(Uri.parse(uriOrPath))?.use { input ->
                    Base64.encodeToString(input.readBytes(), Base64.NO_WRAP)
                }
            } else {
                null
            }
        }.getOrNull()
    }
}
