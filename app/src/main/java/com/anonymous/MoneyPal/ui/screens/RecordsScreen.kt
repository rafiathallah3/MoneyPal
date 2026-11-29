package com.anonymous.MoneyPal.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.LocalizationManager
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.DailySummary
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.domain.SummaryMode
import com.anonymous.MoneyPal.ui.components.MoneyPalMainHeader
import com.anonymous.MoneyPal.ui.components.MoneyPalTransactionCard
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    transactions: List<TransactionEntity>,
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    selectedDate: LocalDate = LocalDate.now(),
    onSelectedDateChange: (LocalDate) -> Unit = {},
    t: (String) -> String,
    onOpenDrawer: () -> Unit,
    onOpenAllTransactions: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val mp = LocalMoneyPalColors.current
    val scope = rememberCoroutineScope()
    var summaryMode by remember { mutableStateOf(SummaryMode.DAY) }
    // 0f = collapsed (below summary card), 1f = expanded (flush below blue header)
    val expandProgress = remember { Animatable(0f) }
    var collapsedOffsetPx by remember { mutableFloatStateOf(1f) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val filtered = remember(transactions, summaryMode, selectedDate) {
        MoneyPalAnalytics.filterByPeriod(transactions, summaryMode, selectedDate)
            .sortedByDescending { it.createdAt }
    }
    val summary = remember(filtered) { MoneyPalAnalytics.summarizeList(filtered) }

    val appLocale = remember(settings.languageCode) {
        LocalizationManager.localeForLanguage(settings.languageCode)
    }

    val grouped = remember(filtered, summaryMode, appLocale) {
        when (summaryMode) {
            SummaryMode.DAY -> emptyList()
            SummaryMode.MONTH -> filtered.groupBy { it.date }.entries
                .sortedByDescending { it.key }
                .map { (dateStr, list) ->
                    val label = runCatching {
                        LocalDate.parse(dateStr).format(DateTimeFormatter.ofPattern("MMMM d", appLocale))
                    }.getOrDefault(dateStr)
                    label to list
                }
            SummaryMode.YEAR -> filtered.groupBy { it.date.take(7) }.entries
                .sortedByDescending { it.key }
                .map { (ym, list) ->
                    val label = runCatching {
                        LocalDate.parse("$ym-01").format(DateTimeFormatter.ofPattern("MMMM yyyy", appLocale))
                    }.getOrDefault(ym)
                    label to list
                }
            SummaryMode.ALL -> emptyList()
        }
    }

    val dateLabel = remember(selectedDate, summaryMode, appLocale) {
        when (summaryMode) {
            SummaryMode.DAY -> selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", appLocale))
            SummaryMode.MONTH -> selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", appLocale))
            SummaryMode.YEAR -> selectedDate.year.toString()
            SummaryMode.ALL -> t("all_time").takeUnless { it == "all_time" } ?: "All Time"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalMainHeader(
            subtitle = t("daily_expense_tracker").ifBlank { "Daily Expense Tracker" },
            onOpenDrawer = onOpenDrawer
        )

        // Top summary section + manually draggable white Transactions sheet
        Layout(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            content = {
                // Child 0: Top summary section (Date bar + Day/Month/Year switcher + Summary card)
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Date Navigation Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            onSelectedDateChange(when (summaryMode) {
                                SummaryMode.DAY -> selectedDate.minusDays(1)
                                SummaryMode.MONTH -> selectedDate.minusMonths(1)
                                SummaryMode.YEAR -> selectedDate.minusYears(1)
                                SummaryMode.ALL -> selectedDate
                            })
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous",
                                tint = mp.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = dateLabel,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = mp.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = summaryMode == SummaryMode.DAY) {
                                    showDatePicker = true
                                }
                                .padding(vertical = 6.dp)
                        )
                        IconButton(onClick = {
                            onSelectedDateChange(when (summaryMode) {
                                SummaryMode.DAY -> selectedDate.plusDays(1)
                                SummaryMode.MONTH -> selectedDate.plusMonths(1)
                                SummaryMode.YEAR -> selectedDate.plusYears(1)
                                SummaryMode.ALL -> selectedDate
                            })
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next",
                                tint = mp.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    // Spring-animated Day / Month / Year Mode Switcher
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = mp.card,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                SummaryMode.DAY to t("summary.Day").ifBlank { "Day" },
                                SummaryMode.MONTH to t("summary.Month").ifBlank { "Month" },
                                SummaryMode.YEAR to t("summary.Year").ifBlank { "Year" }
                            ).forEach { (mode, label) ->
                                val isActive = summaryMode == mode
                                val scale by animateFloatAsState(
                                    targetValue = if (isActive) 1.04f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "modeScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .scale(scale)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (isActive) mp.primary else Color.Transparent)
                                        .clickable { summaryMode = mode }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 14.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActive) Color.White else mp.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Exact Summary.tsx Card
                    MoneyPalSummaryCard(
                        summary = summary,
                        currencySymbol = settings.currencySymbol,
                        t = t
                    )
                }

                // Child 1: Manually Draggable White Transactions Sheet (24dp top corners)
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = mp.card,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Drag zone: handle bar + Transactions header row (drag only, no tap-to-expand)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    var velocityTracker = VelocityTracker()
                                    var cumulativeDragY = 0f
                                    var dragProgress = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            velocityTracker = VelocityTracker()
                                            cumulativeDragY = 0f
                                            dragProgress = expandProgress.value
                                            scope.launch { expandProgress.stop() }
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            cumulativeDragY += dragAmount
                                            velocityTracker.addPosition(
                                                change.uptimeMillis,
                                                Offset(0f, cumulativeDragY)
                                            )
                                            val travel = collapsedOffsetPx.coerceAtLeast(1f)
                                            dragProgress = (dragProgress - dragAmount / travel)
                                                .coerceIn(0f, 1f)
                                            val targetSnap = dragProgress
                                            scope.launch {
                                                expandProgress.snapTo(targetSnap)
                                            }
                                        },
                                        onDragEnd = {
                                            val velocityY = velocityTracker.calculateVelocity().y
                                            val target = when {
                                                velocityY < -500f -> 1f
                                                velocityY > 500f -> 0f
                                                dragProgress >= 0.5f -> 1f
                                                else -> 0f
                                            }
                                            scope.launch {
                                                expandProgress.animateTo(
                                                    targetValue = target,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                            }
                                        },
                                        onDragCancel = {
                                            val target = if (dragProgress >= 0.5f) 1f else 0f
                                            scope.launch {
                                                expandProgress.animateTo(
                                                    targetValue = target,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                            }
                                        }
                                    )
                                }
                        ) {
                            // Drag handle bar (visual affordance only; dragging handled by parent)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(48.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(mp.bar)
                                )
                            }

                            // Transactions header + View All >
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = t("transactions").ifBlank { "Transactions" },
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mp.primary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onOpenAllTransactions)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = t("view_all").ifBlank { "View All" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = mp.primary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = mp.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = t("no_transactions_for_this_summary_mode").ifBlank {
                                            "No transactions for this period"
                                        },
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = mp.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = t("tap_add_button_to_add_first_transaction").ifBlank {
                                            "Tap the + button to add your first transaction"
                                        },
                                        fontSize = 14.sp,
                                        color = mp.textSecondary.copy(alpha = 0.75f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (summaryMode == SummaryMode.DAY) {
                                    items(filtered, key = { it.id }) { tx ->
                                        MoneyPalTransactionCard(
                                            transaction = tx,
                                            customCategories = customCategories,
                                            currencySymbol = settings.currencySymbol,
                                            languageCode = settings.languageCode,
                                            onEdit = { onEditTransaction(tx) },
                                            onDelete = { pendingDelete = tx }
                                        )
                                    }
                                } else {
                                    grouped.forEach { (sectionTitle, list) ->
                                        item(key = "hdr_$sectionTitle") {
                                            Text(
                                                text = sectionTitle,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = mp.primary,
                                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                                            )
                                        }
                                        items(list, key = { it.id }) { tx ->
                                            MoneyPalTransactionCard(
                                                transaction = tx,
                                                customCategories = customCategories,
                                                currencySymbol = settings.currencySymbol,
                                                languageCode = settings.languageCode,
                                                onEdit = { onEditTransaction(tx) },
                                                onDelete = { pendingDelete = tx }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { measurables, constraints ->
            val topPlaceable = measurables[0].measure(
                constraints.copy(minHeight = 0)
            )
            val gapPx = 8.dp.roundToPx()
            val expandedTop = gapPx
            val collapsedTop = topPlaceable.height + gapPx
            val travelPx = (collapsedTop - expandedTop).coerceAtLeast(1)
            collapsedOffsetPx = travelPx.toFloat()

            val sheetTop = (expandedTop + (1f - expandProgress.value) * travelPx)
                .roundToInt()
                .coerceIn(expandedTop, collapsedTop)
            val sheetHeight = (constraints.maxHeight - sheetTop).coerceAtLeast(0)
            val sheetPlaceable = measurables[1].measure(
                constraints.copy(minHeight = sheetHeight, maxHeight = sheetHeight)
            )

            layout(constraints.maxWidth, constraints.maxHeight) {
                if (sheetTop > expandedTop) {
                    topPlaceable.placeRelative(0, 0)
                }
                sheetPlaceable.placeRelative(0, sheetTop)
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onSelectedDateChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDatePicker = false
                }) { Text(t("general.ok").takeUnless { it == "general.ok" } ?: "OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(t("Cancel").takeUnless { it == "Cancel" } ?: "Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    pendingDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(t("transaction.delete_title").takeUnless { it == "transaction.delete_title" } ?: "Delete Transaction") },
            text = { Text(t("transaction.delete_message").takeUnless { it == "transaction.delete_message" } ?: "Are you sure you want to delete this transaction?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTransaction(tx.id)
                    pendingDelete = null
                }) {
                    Text(
                        t("categories.delete").takeUnless { it == "categories.delete" } ?: "Delete",
                        color = mp.expense,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(t("Cancel").takeUnless { it == "Cancel" } ?: "Cancel")
                }
            }
        )
    }
}

@Composable
private fun MoneyPalSummaryCard(
    summary: DailySummary,
    currencySymbol: String,
    t: (String) -> String
) {
    val mp = LocalMoneyPalColors.current
    val balanceColor = when {
        summary.netBalance > 0 -> mp.income
        summary.netBalance < 0 -> mp.expense
        else -> mp.textSecondary
    }

    Surface(
        shape = RoundedCornerShape(15.dp),
        color = mp.card,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = t("summary.income").ifBlank { "Income" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = mp.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = MoneyPalAnalytics.formatCurrency(summary.totalIncome, currencySymbol),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.income
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = t("summary.expenses").ifBlank { "Expenses" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = mp.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = MoneyPalAnalytics.formatCurrency(summary.totalExpenses, currencySymbol),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.expense
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = mp.divider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = t("summary.balance").ifBlank { "Balance" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = mp.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = MoneyPalAnalytics.formatCurrency(summary.netBalance, currencySymbol),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = balanceColor
                )
            }
        }
    }
}
