package com.anonymous.MoneyPal

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.remote.DriveSyncManager
import com.anonymous.MoneyPal.platform.SupportAdManager
import com.anonymous.MoneyPal.ui.MoneyPalViewModel
import com.anonymous.MoneyPal.ui.components.AddTransactionSheet
import com.anonymous.MoneyPal.ui.components.DrawerDestination
import com.anonymous.MoneyPal.ui.components.MoneyPalBottomBar
import com.anonymous.MoneyPal.ui.components.MoneyPalDrawerContent
import com.anonymous.MoneyPal.ui.components.MoneyPalFab
import com.anonymous.MoneyPal.ui.screens.AllTransactionsScreen
import com.anonymous.MoneyPal.ui.screens.AnalysisScreen
import com.anonymous.MoneyPal.ui.screens.BackupRestoreScreen
import com.anonymous.MoneyPal.ui.screens.BudgetScreen
import com.anonymous.MoneyPal.ui.screens.CategoriesScreen
import com.anonymous.MoneyPal.ui.screens.ExportRecordScreen
import com.anonymous.MoneyPal.ui.screens.LockScreen
import com.anonymous.MoneyPal.ui.screens.PreferencesScreen
import com.anonymous.MoneyPal.ui.screens.RecordsScreen
import com.anonymous.MoneyPal.ui.screens.WelcomeScreen
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.MoneyPalTheme
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.util.UUID

private enum class PendingDriveOp { BACKUP, RESTORE }

private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.anonymous.MoneyPal"

class MainActivity : ComponentActivity() {

    private val viewModel: MoneyPalViewModel by viewModels()

    private var pendingDriveOp: PendingDriveOp? = null
    private var pendingCsvRange: Pair<LocalDate?, LocalDate?> = null to null
    private var pendingReminderSchedule: Pair<Int, Int>? = null
    private var pendingCameraFilePath: String? = null
    private var suppressNextBackgroundLock: Boolean = false
    private val pendingPickedImageUri = mutableStateOf<String?>(null)
    private val showThankYouModal = mutableStateOf(false)
    private val isAppLocked = mutableStateOf(true)

    private val pickReceiptLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPickedImageUri.value = uri.toString()
        }
    }

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        if (success && !path.isNullOrBlank()) {
            pendingPickedImageUri.value = path
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            viewModel.showStatusMessage("Camera permission denied")
        }
    }

    private val exportCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                runCatching {
                    val (start, end) = pendingCsvRange
                    val csv = viewModel.generateCsv(start?.toString(), end?.toString())
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.showStatusMessage("Exported CSV successfully")
                }.onFailure { err ->
                    viewModel.showStatusMessage("CSV export failed: ${err.message}")
                }
            }
        }
    }

    private val exportJsonLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                runCatching {
                    val json = viewModel.exportBackupJson()
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.showStatusMessage("Saved local MoneyPal backup")
                }.onFailure { err ->
                    viewModel.showStatusMessage("Local backup failed: ${err.message}")
                }
            }
        }
    }

    private val importJsonLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                runCatching {
                    val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read backup file")
                    viewModel.loadLocalBackupJson(raw)
                }.onFailure { err ->
                    viewModel.showStatusMessage("Failed to read backup: ${err.message}")
                }
            }
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val schedule = pendingReminderSchedule
        pendingReminderSchedule = null
        if (granted && schedule != null) {
            viewModel.setReminder(true, schedule.first, schedule.second)
        } else if (!granted) {
            viewModel.setReminder(false, schedule?.first ?: 20, schedule?.second ?: 0)
            viewModel.showStatusMessage("Notification permission denied")
        }
    }

    private val driveAuthLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            runCatching {
                val auth = Identity.getAuthorizationClient(this)
                    .getAuthorizationResultFromIntent(result.data)
                val token = auth.accessToken
                if (!token.isNullOrBlank()) executeDriveOp(token)
                else viewModel.showStatusMessage("Google Drive returned no access token.")
            }.onFailure { err ->
                viewModel.showStatusMessage(formatDriveAuthError(err))
            }
        } else {
            viewModel.showStatusMessage("Google Drive authorization cancelled.")
        }
    }

    override fun onStop() {
        super.onStop()
        if (suppressNextBackgroundLock) {
            suppressNextBackgroundLock = false
        } else if (!isChangingConfigurations && viewModel.uiState.value.settings.pin.length == 4) {
            isAppLocked.value = true
        }
    }

    private fun launchCameraCapture() {
        runCatching {
            val receiptsDir = File(filesDir, "receipts").apply { mkdirs() }
            val photoFile = File(receiptsDir, "camera_${UUID.randomUUID()}.jpg")
            pendingCameraFilePath = photoFile.absolutePath
            val contentUri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                photoFile
            )
            suppressNextBackgroundLock = true
            takePhotoLauncher.launch(contentUri)
        }.onFailure { err ->
            pendingCameraFilePath = null
            viewModel.showStatusMessage("Could not open camera: ${err.message}")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SupportAdManager.initializeAndPreload(this)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isSupportAdReady by SupportAdManager.isAdReady.collectAsStateWithLifecycle()
            MoneyPalTheme(themeMode = state.settings.themeMode) {
                MoneyPalRootHost(
                    viewModel = viewModel,
                    pendingImageUri = pendingPickedImageUri.value,
                    isSupportAdReady = isSupportAdReady,
                    showThankYou = showThankYouModal.value,
                    isLocked = isAppLocked.value,
                    onUnlock = { isAppLocked.value = false },
                    onDismissThankYou = { showThankYouModal.value = false },
                    onClearPendingImage = { pendingPickedImageUri.value = null },
                    onTakePhoto = {
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            launchCameraCapture()
                        } else {
                            suppressNextBackgroundLock = true
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onPickReceipt = {
                        suppressNextBackgroundLock = true
                        pickReceiptLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onExportCsv = { start, end ->
                        suppressNextBackgroundLock = true
                        pendingCsvRange = start to end
                        exportCsvLauncher.launch("moneypal_${LocalDate.now()}.csv")
                    },
                    onExportLocalJson = {
                        suppressNextBackgroundLock = true
                        exportJsonLauncher.launch("moneypal-backup-${LocalDate.now()}.json")
                    },
                    onPickLocalJson = {
                        suppressNextBackgroundLock = true
                        importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onBackupDrive = {
                        suppressNextBackgroundLock = true
                        startDriveAuth(PendingDriveOp.BACKUP)
                    },
                    onRestoreDrive = {
                        suppressNextBackgroundLock = true
                        startDriveAuth(PendingDriveOp.RESTORE)
                    },
                    onToggleReminder = { enabled, hour, minute ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            suppressNextBackgroundLock = true
                            pendingReminderSchedule = hour to minute
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setReminder(enabled, hour, minute)
                        }
                    },
                    onRateApp = {
                        suppressNextBackgroundLock = true
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URL)))
                        }.onFailure {
                            viewModel.showStatusMessage("Could not open Play Store")
                        }
                    },
                    onSupportAd = {
                        suppressNextBackgroundLock = true
                        SupportAdManager.showSupportAd(
                            activity = this,
                            onRewardEarned = { showThankYouModal.value = true },
                            onNotReady = {
                                suppressNextBackgroundLock = false
                                viewModel.showStatusMessage("Support ad is still loading. Please try again in a moment.")
                            }
                        )
                    }
                )
            }
        }
    }

    private fun formatDriveAuthError(err: Throwable): String {
        Log.e("MoneyPalDrive", "Google Drive authorization error (pkg=$packageName)", err)
        val apiEx = err as? ApiException
        return when (apiEx?.statusCode) {
            CommonStatusCodes.DEVELOPER_ERROR, 28444 -> {
                "Google OAuth not configured for $packageName. Verify Android OAuth Client ID (package + SHA-1), Drive API enabled, and Test User in Google Cloud Console."
            }
            CommonStatusCodes.NETWORK_ERROR -> {
                "Google Drive auth failed: network error. Check your internet connection."
            }
            CommonStatusCodes.CANCELED -> {
                "Google Drive authorization cancelled."
            }
            CommonStatusCodes.SIGN_IN_REQUIRED -> {
                "Please sign in to a Google account on this device first."
            }
            else -> {
                val codeInfo = apiEx?.let { " (code ${it.statusCode})" }.orEmpty()
                "Google Drive auth failed$codeInfo: ${err.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    private fun startDriveAuth(op: PendingDriveOp) {
        pendingDriveOp = op
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DriveSyncManager.DRIVE_APPDATA_SCOPE)))
            .build()

        Identity.getAuthorizationClient(this)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val sender = result.pendingIntent?.intentSender
                    if (sender != null) {
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(sender).build())
                    } else {
                        viewModel.showStatusMessage("Could not open Google Drive consent screen.")
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) executeDriveOp(token)
                    else viewModel.showStatusMessage("Google Drive returned empty token. Check OAuth SHA-1 setup.")
                }
            }
            .addOnFailureListener { err ->
                viewModel.showStatusMessage(formatDriveAuthError(err))
            }
    }

    private fun executeDriveOp(token: String) {
        when (pendingDriveOp) {
            PendingDriveOp.BACKUP -> viewModel.backupToDrive(token)
            PendingDriveOp.RESTORE -> viewModel.restoreFromDrive(token)
            null -> Unit
        }
        pendingDriveOp = null
    }
}

@Composable
private fun MoneyPalRootHost(
    viewModel: MoneyPalViewModel,
    pendingImageUri: String?,
    isSupportAdReady: Boolean,
    showThankYou: Boolean,
    isLocked: Boolean,
    onUnlock: () -> Unit,
    onDismissThankYou: () -> Unit,
    onClearPendingImage: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickReceipt: () -> Unit,
    onExportCsv: (LocalDate?, LocalDate?) -> Unit,
    onExportLocalJson: () -> Unit,
    onPickLocalJson: () -> Unit,
    onBackupDrive: () -> Unit,
    onRestoreDrive: () -> Unit,
    onToggleReminder: (Boolean, Int, Int) -> Unit,
    onRateApp: () -> Unit,
    onSupportAd: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val mp = LocalMoneyPalColors.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

    var activeDrawerScreen by remember { mutableStateOf<DrawerDestination?>(null) }
    var showWelcomeRestore by remember { mutableStateOf(false) }
    var isAddTxOpen by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val showLockOverlay = isLocked && state.isSettingsLoaded && state.settings.hasLaunched && state.settings.pin.length == 4
    val isOnSideOrWelcome = !state.isSettingsLoaded || !state.settings.hasLaunched || activeDrawerScreen != null || isAddTxOpen

    // Dynamically adjust status bar & Android navigation bar icon contrast so they are NEVER invisible!
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (showLockOverlay) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        } else {
            // On light side screens / Welcome, top background is light -> dark status icons.
            // On main tabs, top header is solid #007bff blue -> white status icons.
            controller.isAppearanceLightStatusBars = !mp.isDark && isOnSideOrWelcome
            // Bottom background is light gradient / #f8f9fa in light mode -> dark nav bar icons!
            controller.isAppearanceLightNavigationBars = !mp.isDark
        }
    }

    // Native Android Back button smoothly returns from side screens
    BackHandler(enabled = activeDrawerScreen != null) {
        activeDrawerScreen = null
    }

    var dashboardSelectedDate by remember { mutableStateOf(java.time.LocalDate.now()) }

    val t: (String) -> String = remember(state.settings.languageCode) {
        { key -> viewModel.t(key) }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!state.isSettingsLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(mp.backgroundBrush)
            )
        } else if (!state.settings.hasLaunched) {
            AnimatedContent(
                targetState = showWelcomeRestore,
                transitionSpec = {
                    if (targetState) {
                        (slideInHorizontally(tween(280)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(280)) { -it / 6 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(280)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(280)) { it / 3 } + fadeOut(tween(180)))
                    }
                },
                label = "welcomeTransition"
            ) { showingRestore ->
                if (showingRestore) {
                    Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                        BackupRestoreScreen(
                            settings = state.settings,
                            isSyncing = state.isSyncing,
                            pendingRestoreSummary = state.pendingRestoreSummary,
                            initialTab = 1,
                            t = t,
                            onBack = { showWelcomeRestore = false },
                            onBackupToDrive = onBackupDrive,
                            onRestoreFromDrive = {
                                onRestoreDrive()
                                viewModel.setHasLaunched()
                            },
                            onExportLocalJson = onExportLocalJson,
                            onPickLocalJsonForRestore = onPickLocalJson,
                            onConfirmPendingRestore = {
                                viewModel.confirmLocalRestore()
                                viewModel.setHasLaunched()
                                showWelcomeRestore = false
                            },
                            onDismissPendingRestore = viewModel::cancelLocalRestore
                        )
                    }
                } else {
                    WelcomeScreen(
                        settings = state.settings,
                        t = t,
                        onSelectLanguage = viewModel::setLanguageCode,
                        onSelectCurrency = viewModel::setCurrencySymbol,
                        onSaveReminder = onToggleReminder,
                        onOpenRestore = { showWelcomeRestore = true },
                        onFinish = viewModel::setHasLaunched
                    )
                }
            }
        } else {
            // Smooth native horizontal slide + subtle fade between Main Tabs and Side Pages
            AnimatedContent(
                targetState = activeDrawerScreen,
                transitionSpec = {
                    if (targetState != null) {
                        // Entering a side page from right
                        (slideInHorizontally(tween(280)) { it / 2 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(280)) { -it / 6 } + fadeOut(tween(180)))
                    } else {
                        // Returning to main tabs from left
                        (slideInHorizontally(tween(280)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(280)) { it / 2 } + fadeOut(tween(180)))
                    }
                },
                label = "pageTransition"
            ) { destination ->
                if (destination != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(mp.backgroundBrush)
                            .navigationBarsPadding()
                    ) {
                        when (destination) {
                            DrawerDestination.ALL_TRANSACTIONS -> AllTransactionsScreen(
                                transactions = state.transactions,
                                customCategories = state.customCategories,
                                settings = state.settings,
                                t = t,
                                onBack = { activeDrawerScreen = null },
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    isAddTxOpen = true
                                }
                            )
                            DrawerDestination.EXPORT_RECORD -> ExportRecordScreen(
                                transactions = state.transactions,
                                settings = state.settings,
                                t = t,
                                onBack = { activeDrawerScreen = null },
                                onExportCsv = onExportCsv
                            )
                            DrawerDestination.BACKUP -> BackupRestoreScreen(
                                settings = state.settings,
                                isSyncing = state.isSyncing,
                                pendingRestoreSummary = state.pendingRestoreSummary,
                                initialTab = 0,
                                t = t,
                                onBack = { activeDrawerScreen = null },
                                onBackupToDrive = onBackupDrive,
                                onRestoreFromDrive = onRestoreDrive,
                                onExportLocalJson = onExportLocalJson,
                                onPickLocalJsonForRestore = onPickLocalJson,
                                onConfirmPendingRestore = viewModel::confirmLocalRestore,
                                onDismissPendingRestore = viewModel::cancelLocalRestore
                            )
                            DrawerDestination.RESTORE -> BackupRestoreScreen(
                                settings = state.settings,
                                isSyncing = state.isSyncing,
                                pendingRestoreSummary = state.pendingRestoreSummary,
                                initialTab = 1,
                                t = t,
                                onBack = { activeDrawerScreen = null },
                                onBackupToDrive = onBackupDrive,
                                onRestoreFromDrive = onRestoreDrive,
                                onExportLocalJson = onExportLocalJson,
                                onPickLocalJsonForRestore = onPickLocalJson,
                                onConfirmPendingRestore = viewModel::confirmLocalRestore,
                                onDismissPendingRestore = viewModel::cancelLocalRestore
                            )
                            DrawerDestination.PREFERENCES -> PreferencesScreen(
                                settings = state.settings,
                                t = t,
                                onBack = { activeDrawerScreen = null },
                                onThemeChange = viewModel::setThemeMode,
                                onCurrencyChange = viewModel::setCurrencySymbol,
                                onLanguageChange = viewModel::setLanguageCode,
                                onReminderChange = onToggleReminder,
                                onSetPin = { newPin, hint ->
                                    viewModel.setPin(newPin, hint)
                                    onUnlock()
                                    viewModel.showStatusMessage("PIN lock enabled")
                                },
                                onClearPin = {
                                    viewModel.clearPin()
                                    onUnlock()
                                    viewModel.showStatusMessage("PIN lock disabled")
                                }
                            )
                        }
                    }
                } else {
                    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            MoneyPalDrawerContent(
                                t = t,
                                isSupportAdReady = isSupportAdReady,
                                onSelect = { dest ->
                                    scope.launch { drawerState.close() }
                                    activeDrawerScreen = dest
                                },
                                onResetRecords = {
                                    scope.launch { drawerState.close() }
                                    showResetConfirm = true
                                },
                                onRateApp = {
                                    scope.launch { drawerState.close() }
                                    onRateApp()
                                },
                                onSupportAd = {
                                    scope.launch { drawerState.close() }
                                    onSupportAd()
                                }
                            )
                        }
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f)) {
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    when (page) {
                                        0 -> RecordsScreen(
                                            transactions = state.transactions,
                                            customCategories = state.customCategories,
                                            settings = state.settings,
                                            selectedDate = dashboardSelectedDate,
                                            onSelectedDateChange = { dashboardSelectedDate = it },
                                            t = t,
                                            onOpenDrawer = openDrawer,
                                            onOpenAllTransactions = { activeDrawerScreen = DrawerDestination.ALL_TRANSACTIONS },
                                            onEditTransaction = { tx ->
                                                editingTransaction = tx
                                                isAddTxOpen = true
                                            },
                                            onDeleteTransaction = viewModel::deleteTransaction
                                        )
                                        1 -> AnalysisScreen(
                                            transactions = state.transactions,
                                            customCategories = state.customCategories,
                                            settings = state.settings,
                                            t = t,
                                            onOpenDrawer = openDrawer,
                                            onEditTransaction = { tx ->
                                                editingTransaction = tx
                                                isAddTxOpen = true
                                            },
                                            onDeleteTransaction = viewModel::deleteTransaction
                                        )
                                        2 -> BudgetScreen(
                                            transactions = state.transactions,
                                            customCategories = state.customCategories,
                                            budgets = state.budgets,
                                            settings = state.settings,
                                            t = t,
                                            onOpenDrawer = openDrawer,
                                            onSetBudget = viewModel::setBudget
                                        )
                                        else -> CategoriesScreen(
                                            customCategories = state.customCategories,
                                            settings = state.settings,
                                            t = t,
                                            showAddDialogExternal = showAddCategoryDialog,
                                            onDismissAddDialogExternal = { showAddCategoryDialog = false },
                                            onOpenDrawer = openDrawer,
                                            onSaveCategory = { cat ->
                                                viewModel.saveCategory(
                                                    existing = state.customCategories.firstOrNull { it.id == cat.id },
                                                    name = cat.name,
                                                    icon = cat.icon,
                                                    colorHex = cat.color,
                                                    type = cat.type
                                                )
                                            },
                                            onDeleteCategory = viewModel::deleteCategory
                                        )
                                    }
                                }

                                if (pagerState.currentPage == 0 || pagerState.currentPage == 3) {
                                    MoneyPalFab(
                                        onClick = {
                                            if (pagerState.currentPage == 0) {
                                                editingTransaction = null
                                                isAddTxOpen = true
                                            } else {
                                                showAddCategoryDialog = true
                                            }
                                        },
                                        contentDescription = if (pagerState.currentPage == 0) "Add transaction" else "Add category",
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 22.dp, bottom = 22.dp)
                                    )
                                }
                            }

                            MoneyPalBottomBar(
                                selectedTab = pagerState.currentPage,
                                labels = listOf(
                                    t("tabs.home").takeUnless { it == "tabs.home" } ?: "Home",
                                    t("tabs.analysis").takeUnless { it == "tabs.analysis" } ?: "Analysis",
                                    t("tabs.budgets").takeUnless { it == "tabs.budgets" } ?: "Budgets",
                                    t("tabs.categories").takeUnless { it == "tabs.categories" } ?: "Categories"
                                ),
                                onSelectTab = { idx ->
                                    scope.launch { pagerState.scrollToPage(idx) }
                                }
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 76.dp)
        )

        AnimatedVisibility(
            visible = isAddTxOpen,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(animationSpec = tween(durationMillis = 220)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(animationSpec = tween(durationMillis = 180))
        ) {
            AddTransactionSheet(
                initialTransaction = editingTransaction,
                defaultDate = dashboardSelectedDate,
                transactions = state.transactions,
                budgets = state.budgets,
                customCategories = state.customCategories,
                settings = state.settings,
                pendingImageUri = pendingImageUri,
                onClearPendingImage = onClearPendingImage,
                t = t,
                onTakePhoto = onTakePhoto,
                onPickImage = onPickReceipt,
                onDismiss = {
                    isAddTxOpen = false
                    onClearPendingImage()
                },
                onSave = { title, amount, type, date, description, categoryId, imageUri, isRecurring, recurrenceInterval, recurrenceEndType, recurrenceCount ->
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
                        recurrenceInterval = recurrenceInterval,
                        recurrenceEndType = recurrenceEndType,
                        recurrenceCount = recurrenceCount
                    )
                    isAddTxOpen = false
                    onClearPendingImage()
                },
                onDelete = { id ->
                    viewModel.deleteTransaction(id)
                    isAddTxOpen = false
                    onClearPendingImage()
                }
            )
        }

        if (showLockOverlay) {
            LockScreen(
                expectedPin = state.settings.pin,
                pinHint = state.settings.pinHint,
                t = t,
                onUnlock = onUnlock
            )
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(t("reset_expenses.title").takeUnless { it == "reset_expenses.title" } ?: "Reset Expenses") },
            text = {
                Text(
                    t("reset_expenses.message").takeUnless { it == "reset_expenses.message" }
                        ?: "This will clear all your expenses. Are you sure?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAllTransactions()
                    showResetConfirm = false
                }) {
                    Text(t("reset_expenses.reset").takeUnless { it == "reset_expenses.reset" } ?: "Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(t("reset_expenses.cancel").takeUnless { it == "reset_expenses.cancel" } ?: "Cancel")
                }
            }
        )
    }

    if (showThankYou) {
        AlertDialog(
            onDismissRequest = onDismissThankYou,
            icon = {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFCE4EC)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFFF4081),
                        modifier = Modifier.size(36.dp)
                    )
                }
            },
            title = {
                Text(
                    text = t("drawer.thank_you").takeUnless { it == "drawer.thank_you" } ?: "Thank You!",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = t("drawer.thank_you_desc").takeUnless { it == "drawer.thank_you_desc" }
                            ?: "Thanks for the support! Your contribution helps us improve MoneyPal.",
                        textAlign = TextAlign.Center,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissThankYou) {
                    Text(
                        t("general.close").takeUnless { it == "general.close" } ?: "Close",
                        fontWeight = FontWeight.Bold,
                        color = mp.primary
                    )
                }
            }
        )
    }
}
