package com.anonymous.MoneyPal

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.remote.DriveSyncManager
import com.anonymous.MoneyPal.ui.MoneyPalViewModel
import com.anonymous.MoneyPal.ui.components.AddTransactionSheet
import com.anonymous.MoneyPal.ui.components.DrawerDestination
import com.anonymous.MoneyPal.ui.components.MoneyPalDrawerContent
import com.anonymous.MoneyPal.ui.screens.AllTransactionsScreen
import com.anonymous.MoneyPal.ui.screens.AnalysisScreen
import com.anonymous.MoneyPal.ui.screens.BackupRestoreScreen
import com.anonymous.MoneyPal.ui.screens.BudgetScreen
import com.anonymous.MoneyPal.ui.screens.CategoriesScreen
import com.anonymous.MoneyPal.ui.screens.ExportRecordScreen
import com.anonymous.MoneyPal.ui.screens.PreferencesScreen
import com.anonymous.MoneyPal.ui.screens.RecordsScreen
import com.anonymous.MoneyPal.ui.theme.MoneyPalTheme
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private enum class MainTab(
    val icon: ImageVector,
    val labelKey: String,
) {
    RECORDS(Icons.AutoMirrored.Rounded.ReceiptLong, "tabs.home"),
    ANALYSIS(Icons.Rounded.BarChart, "tabs.analysis"),
    BUDGET(Icons.Rounded.AccountBalanceWallet, "tabs.budgets"),
    CATEGORIES(Icons.Rounded.Category, "tabs.categories"),
}

private enum class PendingDriveAction {
    BACKUP,
    RESTORE,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MoneyPalViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            MoneyPalTheme(themeMode = state.settings.themeMode) {
                MoneyPalRoot(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoneyPalRoot(
    viewModel: MoneyPalViewModel,
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val t: (String) -> String = remember(state.settings.languageCode) {
        { key -> viewModel.t(key) }
    }

    var currentTab by remember { mutableStateOf(MainTab.RECORDS) }
    var activeDrawerScreen by remember { mutableStateOf<DrawerDestination?>(null) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Add/Edit transaction bottom sheet state
    var showAddTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var pendingPickedImageUri by remember { mutableStateOf<String?>(null) }

    // Signal for CategoriesScreen FAB
    var addCategorySignal by remember { mutableIntStateOf(0) }

    // Pending date range for CSV export
    var pendingCsvRange by remember { mutableStateOf<Pair<String?, String?>>(null to null) }

    // Pending reminder schedule if waiting on POST_NOTIFICATIONS permission
    var pendingReminder by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    // Pending Google Drive action when launching OAuth consent intent
    var pendingDriveAction by remember { mutableStateOf<PendingDriveAction?>(null) }

    // Show status messages in Snackbar
    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // 1. Receipt photo picker
    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pendingPickedImageUri = uri.toString()
        }
    }

    // 2. CSV export CreateDocument
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val (start, end) = pendingCsvRange
                val result = runCatching {
                    val csv = viewModel.generateCsv(start, end)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                if (result.isSuccess) {
                    viewModel.showStatusMessage(t("export.success_title"))
                } else {
                    viewModel.showStatusMessage(t("export.failed_message"))
                }
            }
        }
    }

    // 3. Local JSON backup CreateDocument
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val result = runCatching {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                if (result.isSuccess) {
                    viewModel.showStatusMessage(t("backup.success_title"))
                } else {
                    viewModel.showStatusMessage(t("backup.failed_message"))
                }
            }
        }
    }

    // 4. Local JSON restore OpenDocument
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (content != null) {
                    viewModel.loadLocalBackupJson(content)
                } else {
                    viewModel.showStatusMessage(t("restore.error_desc"))
                }
            }
        }
    }

    // 5. POST_NOTIFICATIONS runtime permission (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val pending = pendingReminder
        pendingReminder = null
        if (granted && pending != null) {
            viewModel.setReminder(true, pending.first, pending.second)
        } else if (!granted) {
            viewModel.showStatusMessage("Notification permission denied")
        }
    }

    // 6. Google Drive OAuth Authorization IntentSender
    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { activityResult ->
        val action = pendingDriveAction
        pendingDriveAction = null
        val intent = activityResult.data
        if (activity != null && intent != null && action != null) {
            runCatching {
                val authResult = Identity.getAuthorizationClient(activity)
                    .getAuthorizationResultFromIntent(intent)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    when (action) {
                        PendingDriveAction.BACKUP -> viewModel.backupToDrive(token)
                        PendingDriveAction.RESTORE -> viewModel.restoreFromDrive(token)
                    }
                } else {
                    viewModel.showStatusMessage("Google Drive authorization failed")
                }
            }.onFailure { err ->
                viewModel.showStatusMessage(err.message ?: "Google Drive authorization failed")
            }
        }
    }

    fun requestDriveAction(action: PendingDriveAction) {
        if (activity == null) return
        val authRequest = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DriveSyncManager.DRIVE_APPDATA_SCOPE)))
            .build()

        Identity.getAuthorizationClient(activity)
            .authorize(authRequest)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val intentSender = result.pendingIntent?.intentSender
                    if (intentSender != null) {
                        pendingDriveAction = action
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    } else {
                        viewModel.showStatusMessage("Unable to launch Google Drive consent")
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        when (action) {
                            PendingDriveAction.BACKUP -> viewModel.backupToDrive(token)
                            PendingDriveAction.RESTORE -> viewModel.restoreFromDrive(token)
                        }
                    } else {
                        viewModel.showStatusMessage("Google Drive token unavailable")
                    }
                }
            }
            .addOnFailureListener { err ->
                viewModel.showStatusMessage(err.message ?: "Google Drive sign-in failed")
            }
    }

    fun handleToggleReminder(enabled: Boolean, hour: Int, minute: Int) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingReminder = hour to minute
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        viewModel.setReminder(enabled, hour, minute)
    }

    BackHandler(enabled = drawerState.isOpen || activeDrawerScreen != null) {
        when {
            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
            activeDrawerScreen != null -> activeDrawerScreen = null
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = activeDrawerScreen == null,
        drawerContent = {
            MoneyPalDrawerContent(
                t = t,
                onSelectDestination = { dest ->
                    coroutineScope.launch { drawerState.close() }
                    activeDrawerScreen = dest
                },
                onResetRecords = {
                    coroutineScope.launch { drawerState.close() }
                    showResetConfirmDialog = true
                },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val screen = activeDrawerScreen) {
            DrawerDestination.ALL_TRANSACTIONS -> {
                AllTransactionsScreen(
                    transactions = state.transactions,
                    customCategories = state.customCategories,
                    settings = state.settings,
                    t = t,
                    onBack = { activeDrawerScreen = null },
                    onEditTransaction = { tx ->
                        editingTransaction = tx
                        showAddTransactionSheet = true
                    },
                )
            }

            DrawerDestination.EXPORT_RECORD -> {
                ExportRecordScreen(
                    transactions = state.transactions,
                    customCategories = state.customCategories,
                    settings = state.settings,
                    t = t,
                    onBack = { activeDrawerScreen = null },
                    onExportCsv = { startDate, endDate ->
                        pendingCsvRange = startDate to endDate
                        val fileName = "MoneyPal_Export_${LocalDate.now()}.csv"
                        createCsvLauncher.launch(fileName)
                    },
                )
            }

            DrawerDestination.BACKUP, DrawerDestination.RESTORE -> {
                BackupRestoreScreen(
                    initialTab = if (screen == DrawerDestination.RESTORE) 1 else 0,
                    isSyncing = state.isSyncing,
                    lastSyncMillis = state.settings.lastDriveSyncMillis,
                    pendingRestoreSummary = state.pendingRestoreSummary,
                    t = t,
                    onBack = { activeDrawerScreen = null },
                    onBackupToDrive = { requestDriveAction(PendingDriveAction.BACKUP) },
                    onRestoreFromDrive = { requestDriveAction(PendingDriveAction.RESTORE) },
                    onExportLocalBackup = {
                        val fileName = "MoneyPal_Backup_${LocalDate.now()}.json"
                        createBackupLauncher.launch(fileName)
                    },
                    onPickLocalBackup = {
                        openBackupLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onConfirmLocalRestore = { viewModel.confirmLocalRestore() },
                    onCancelLocalRestore = { viewModel.cancelLocalRestore() },
                )
            }

            DrawerDestination.PREFERENCES -> {
                PreferencesScreen(
                    settings = state.settings,
                    t = t,
                    onBack = { activeDrawerScreen = null },
                    onSelectTheme = { viewModel.setThemeMode(it) },
                    onSelectCurrency = { viewModel.setCurrencySymbol(it) },
                    onSelectLanguage = { viewModel.setLanguageCode(it) },
                    onToggleReminder = { enabled, hour, minute ->
                        handleToggleReminder(enabled, hour, minute)
                    },
                )
            }

            null -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = when (currentTab) {
                                        MainTab.RECORDS -> "MoneyPal"
                                        MainTab.ANALYSIS -> t("tabs.analysis")
                                        MainTab.BUDGET -> t("tabs.budgets")
                                        MainTab.CATEGORIES -> t("tabs.categories")
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { coroutineScope.launch { drawerState.open() } },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Menu",
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                    },
                    bottomBar = {
                        NavigationBar {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = t(tab.labelKey)) },
                                    label = { Text(t(tab.labelKey), maxLines = 1) },
                                )
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentTab == MainTab.RECORDS || currentTab == MainTab.CATEGORIES) {
                            FloatingActionButton(
                                onClick = {
                                    if (currentTab == MainTab.RECORDS) {
                                        editingTransaction = null
                                        showAddTransactionSheet = true
                                    } else {
                                        addCategorySignal += 1
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = if (currentTab == MainTab.RECORDS) {
                                        t("add_transaction.add_title")
                                    } else {
                                        t("categories.add_category")
                                    },
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        when (currentTab) {
                            MainTab.RECORDS -> RecordsScreen(
                                transactions = state.transactions,
                                customCategories = state.customCategories,
                                settings = state.settings,
                                t = t,
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    showAddTransactionSheet = true
                                },
                            )

                            MainTab.ANALYSIS -> AnalysisScreen(
                                transactions = state.transactions,
                                customCategories = state.customCategories,
                                settings = state.settings,
                                t = t,
                            )

                            MainTab.BUDGET -> BudgetScreen(
                                transactions = state.transactions,
                                customCategories = state.customCategories,
                                budgets = state.budgets,
                                settings = state.settings,
                                t = t,
                                onSetBudget = { monthKey, categoryId, amount, setAsDefault ->
                                    viewModel.setBudget(monthKey, categoryId, amount, setAsDefault)
                                },
                            )

                            MainTab.CATEGORIES -> CategoriesScreen(
                                customCategories = state.customCategories,
                                settings = state.settings,
                                openAddDialogSignal = addCategorySignal,
                                onConsumeAddDialogSignal = { addCategorySignal = 0 },
                                t = t,
                                onSaveCategory = { existing, name, icon, colorHex, type ->
                                    viewModel.saveCategory(existing, name, icon, colorHex, type)
                                },
                                onDeleteCategory = { id ->
                                    viewModel.deleteCategory(id)
                                },
                            )
                        }
                    }
                }
            }
            }
            if (activeDrawerScreen != null) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding(),
                )
            }
        }
    }

    if (showAddTransactionSheet) {
        AddTransactionSheet(
            initialTransaction = editingTransaction,
            customCategories = state.customCategories,
            settings = state.settings,
            pendingImageUri = pendingPickedImageUri,
            onClearPendingImage = { pendingPickedImageUri = null },
            t = t,
            onPickImage = {
                pickMediaLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onDismiss = {
                showAddTransactionSheet = false
                editingTransaction = null
                pendingPickedImageUri = null
            },
            onSave = { title, amount, type, date, description, categoryId, imageUri, isRecurring, interval, endType, count ->
                viewModel.saveTransaction(
                    existing = editingTransaction,
                    title = title,
                    amount = amount,
                    type = type,
                    date = date,
                    description = description,
                    categoryId = categoryId,
                    imageUri = imageUri,
                    isRecurring = isRecurring,
                    recurrenceInterval = interval,
                    recurrenceEndType = endType,
                    recurrenceCount = count,
                )
                showAddTransactionSheet = false
                editingTransaction = null
                pendingPickedImageUri = null
            },
            onDelete = if (editingTransaction != null) {
                { id ->
                    viewModel.deleteTransaction(id)
                    showAddTransactionSheet = false
                    editingTransaction = null
                }
            } else {
                null
            },
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text(t("reset_expenses.title")) },
            text = { Text(t("reset_expenses.message")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetAllTransactions()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(t("reset_expenses.reset"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text(t("reset_expenses.cancel"))
                }
            },
        )
    }
}
