package com.anonymous.MoneyPal.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anonymous.MoneyPal.MoneyPalApp
import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.data.remote.MoneyPalBackup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

data class MoneyPalUiState(
    val isSettingsLoaded: Boolean = false,
    val transactions: List<TransactionEntity> = emptyList(),
    val customCategories: List<CategoryEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val pendingRestoreBackup: MoneyPalBackup? = null,
    val pendingRestoreSummary: String? = null,
)

class MoneyPalViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MoneyPalApp
    private val repository = app.repository
    private val localizationManager = app.localizationManager

    private val _isMigrationComplete = MutableStateFlow(false)
    private val _isSyncing = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _pendingRestoreBackup = MutableStateFlow<MoneyPalBackup?>(null)

    private data class LocalSyncState(
        val isMigrationComplete: Boolean,
        val isSyncing: Boolean,
        val statusMessage: String?,
        val pendingRestoreBackup: MoneyPalBackup?,
    )

    private val localSyncState = combine(
        _isMigrationComplete,
        _isSyncing,
        _statusMessage,
        _pendingRestoreBackup,
    ) { migrated, syncing, status, pending ->
        LocalSyncState(migrated, syncing, status, pending)
    }

    val uiState: StateFlow<MoneyPalUiState> = combine(
        repository.transactions,
        repository.customCategories,
        repository.budgets,
        repository.settings,
        localSyncState,
    ) { transactions, categories, budgets, settings, sync ->
        MoneyPalUiState(
            isSettingsLoaded = sync.isMigrationComplete,
            transactions = transactions,
            customCategories = categories,
            budgets = budgets,
            settings = settings,
            isSyncing = sync.isSyncing,
            statusMessage = sync.statusMessage,
            pendingRestoreBackup = sync.pendingRestoreBackup,
            pendingRestoreSummary = sync.pendingRestoreBackup?.let {
                formatBackupSummary(it, settings.languageCode)
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MoneyPalUiState(),
    )

    init {
        viewModelScope.launch {
            try {
                repository.migrateLegacyV1DataIfNeeded()
            } finally {
                _isMigrationComplete.value = true
            }
            repository.processRecurringTransactions()
        }
    }

    fun t(key: String, args: Map<String, String> = emptyMap()): String {
        val lang = uiState.value.settings.languageCode
        return localizationManager.t(key, lang, args)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun saveTransaction(
        existing: TransactionEntity?,
        title: String,
        amount: Double,
        type: String,
        date: String,
        description: String?,
        categoryId: String,
        imageUri: String?,
        isRecurring: Boolean,
        recurrenceInterval: String?,
        recurrenceEndType: String?,
        recurrenceCount: Int?,
    ) {
        viewModelScope.launch {
            val resolvedImageUri = when {
                imageUri.isNullOrBlank() -> null
                imageUri.startsWith("content://") -> {
                    repository.copyReceiptImageToInternalStorage(Uri.parse(imageUri)) ?: imageUri
                }
                else -> imageUri
            }

            val interval = if (isRecurring) (recurrenceInterval ?: "monthly") else null
            val endType = if (isRecurring) (recurrenceEndType ?: "forever") else null
            val count = if (isRecurring && endType == "count") recurrenceCount?.coerceAtLeast(1) else null
            val remaining = if (isRecurring && endType == "count") {
                if (existing != null && existing.isRecurring && existing.recurrenceCount == count) {
                    existing.recurrenceRemaining ?: count
                } else {
                    count
                }
            } else {
                null
            }

            val entity = TransactionEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                title = title.trim(),
                amount = amount,
                type = type,
                date = date,
                createdAt = existing?.createdAt ?: Instant.now().toString(),
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                imageUri = resolvedImageUri,
                category = categoryId,
                isRecurring = isRecurring,
                recurrenceInterval = interval,
                recurrenceEndType = endType,
                recurrenceCount = count,
                recurrenceRemaining = remaining,
                lastRecurrenceDate = if (isRecurring) (existing?.lastRecurrenceDate ?: date) else null,
                parentId = existing?.parentId,
            )

            repository.upsertTransaction(entity)
            if (isRecurring) {
                repository.processRecurringTransactions()
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun resetAllTransactions() {
        viewModelScope.launch {
            repository.resetAllTransactions()
            _statusMessage.value = t("reset_expenses.title")
        }
    }

    fun saveCategory(
        existing: CategoryEntity?,
        name: String,
        icon: String,
        colorHex: String,
        type: String,
    ) {
        viewModelScope.launch {
            val entity = CategoryEntity(
                id = existing?.id ?: "custom_${UUID.randomUUID()}",
                name = name.trim(),
                icon = icon.trim(),
                color = colorHex,
                type = type,
            )
            repository.upsertCategory(entity)
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    fun setBudget(
        monthKey: String,
        categoryId: String,
        amount: Double,
        setAsDefault: Boolean,
    ) {
        viewModelScope.launch {
            repository.setBudget(monthKey, categoryId, amount, setAsDefault)
        }
    }

    fun deleteBudget(monthKey: String, categoryId: String, isDefault: Boolean) {
        viewModelScope.launch {
            repository.deleteBudget(monthKey, categoryId, isDefault)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch {
            repository.setCurrencySymbol(symbol)
        }
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch {
            repository.setLanguageCode(code)
        }
    }

    fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setReminder(enabled, hour, minute)
        }
    }

    fun setHasLaunched() {
        viewModelScope.launch {
            repository.setHasLaunched(true)
        }
    }

    fun setPin(pin: String, hint: String) {
        viewModelScope.launch {
            repository.setPin(pin, hint)
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            repository.clearPin()
        }
    }

    suspend fun generateCsv(startDate: String?, endDate: String?): String {
        return repository.generateCsv(startDate, endDate)
    }

    suspend fun exportBackupJson(): String {
        return repository.exportBackupJson()
    }

    fun loadLocalBackupJson(jsonString: String) {
        val parsed = repository.parseBackupJson(jsonString)
        parsed.onSuccess { backup ->
            _pendingRestoreBackup.value = backup
            _statusMessage.value = t("restore.loaded_desc")
        }.onFailure {
            _pendingRestoreBackup.value = null
            _statusMessage.value = t("restore.invalid_backup_desc")
        }
    }

    fun confirmLocalRestore() {
        val backup = _pendingRestoreBackup.value ?: return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.restoreBackup(backup)
            _isSyncing.value = false
            result.onSuccess {
                _pendingRestoreBackup.value = null
                _statusMessage.value = t("restore.restore_successful_desc")
            }.onFailure { err ->
                _statusMessage.value = err.message ?: t("restore.restore_failed_desc")
            }
        }
    }

    fun cancelLocalRestore() {
        _pendingRestoreBackup.value = null
    }

    fun backupToDrive(accessToken: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.uploadBackupToDrive(accessToken)
            _isSyncing.value = false
            result.onSuccess {
                _statusMessage.value = t("backup.success_title")
            }.onFailure { err ->
                _statusMessage.value = err.message ?: t("backup.failed_message")
            }
        }
    }

    fun restoreFromDrive(accessToken: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.restoreBackupFromDrive(accessToken)
            _isSyncing.value = false
            result.onSuccess { found ->
                _statusMessage.value = if (found) {
                    t("restore.restore_successful_desc")
                } else {
                    t("restore.invalid_backup_desc")
                }
            }.onFailure { err ->
                _statusMessage.value = err.message ?: t("restore.restore_failed_desc")
            }
        }
    }

    private fun formatBackupSummary(backup: MoneyPalBackup, lang: String): String {
        val budgetCount = backup.budget.budget.values.sumOf { it.size } + backup.budget.default.size
        val txLabel = localizationManager.t("restore.total_transactions", lang)
        val catLabel = localizationManager.t("restore.categories", lang)
        val budgetLabel = localizationManager.t("restore.total_budgets", lang)
        val imgLabel = localizationManager.t("restore.images", lang)
        val curLabel = localizationManager.t("restore.currency", lang)
        return buildString {
            append("$txLabel: ${backup.transactions.size}\n")
            append("$catLabel: ${backup.categories.size}\n")
            append("$budgetLabel: $budgetCount\n")
            append("$imgLabel: ${backup.images.size}\n")
            append("$curLabel: ${backup.preference.mataUang.symbol} (${backup.preference.mataUang.name})")
        }
    }
}
