package com.anonymous.MoneyPal.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.LocalizationManager
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.domain.SummaryMode
import com.anonymous.MoneyPal.ui.components.BalanceCalendar
import com.anonymous.MoneyPal.ui.components.CalendarDayData
import com.anonymous.MoneyPal.ui.components.CategoryDonutChart
import com.anonymous.MoneyPal.ui.components.DonutSliceUi
import com.anonymous.MoneyPal.ui.components.MoneyPalMainHeader
import com.anonymous.MoneyPal.ui.components.MoneyPalTransactionCard
import com.anonymous.MoneyPal.ui.components.SpendingOverTimeLineChart
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.parseHexColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class LineSeriesModel(
    val title: String,
    val labels: List<String>,
    val tooltipTitles: List<String>,
    val actualData: List<Double>,
    val predictionData: List<Double>?,
    val actualLastIndex: Int,
    val projectedMonthTotal: Double?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    transactions: List<TransactionEntity>,
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    t: (String) -> String,
    onOpenDrawer: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit = {},
    onDeleteTransaction: (String) -> Unit = {}
) {
    val mp = LocalMoneyPalColors.current
    var summaryMode by remember { mutableStateOf(SummaryMode.MONTH) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var transactionType by remember { mutableStateOf("expense") }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    var selectedSlice by remember { mutableStateOf<DonutSliceUi?>(null) }
    var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val periodTransactions = remember(transactions, summaryMode, selectedDate) {
        MoneyPalAnalytics.filterByPeriod(transactions, summaryMode, selectedDate)
    }

    fun tr(key: String, fallback: String): String = t(key).takeUnless { it == key } ?: fallback

    val appLocale = remember(settings.languageCode) {
        LocalizationManager.localeForLanguage(settings.languageCode)
    }

    val slices = remember(periodTransactions, transactionType, customCategories, settings) {
        val avgWord = tr("analysis.avg_short", "Avg")
        val txSingle = tr("analysis.tx_singular", "tx")
        val txPlural = tr("analysis.tx_plural", "txs")
        MoneyPalAnalytics.categoryBreakdown(
            transactions = periodTransactions,
            type = transactionType,
            customCategories = customCategories,
            lang = settings.languageCode
        ).map { slice ->
            val avg = if (slice.count > 0) slice.amount / slice.count else 0.0
            val avgFormatted = MoneyPalAnalytics.formatCurrency(avg, settings.currencySymbol)
            val txCountLabel = if (slice.count == 1) "1 $txSingle" else "${slice.count} $txPlural"
            DonutSliceUi(
                id = slice.categoryId,
                label = slice.name,
                icon = slice.icon,
                colorHex = slice.colorHex,
                amountText = MoneyPalAnalytics.formatCurrency(slice.amount, settings.currencySymbol),
                percentage = slice.percentage,
                averageText = "$avgWord: $avgFormatted • $txCountLabel",
                count = slice.count
            )
        }
    }

    val totalForType = remember(periodTransactions, transactionType) {
        periodTransactions.filter { it.type == transactionType }.sumOf { it.amount }
    }

    // Spending Over Time (in Days / Months) + Prediction Chart (matching main:analysis.tsx)
    val lineSeries = remember(transactions, summaryMode, selectedDate, transactionType, appLocale, settings.languageCode) {
        val today = LocalDate.now()
        val isExpense = transactionType == "expense"
        val overTimeTitle = if (isExpense) {
            tr("spending_over_time", "Spending Over Time")
        } else {
            tr("income_over_time", "Income Over Time")
        }

        when (summaryMode) {
            SummaryMode.MONTH -> {
                val ym = YearMonth.from(selectedDate)
                val daysInMonth = ym.lengthOfMonth()
                val monthPrefix = ym.toString()
                val isCurrentMonth = ym == YearMonth.from(today)
                val currentDay = today.dayOfMonth

                val dailyTotals = DoubleArray(daysInMonth)
                for (tx in transactions) {
                    if (tx.type == transactionType && tx.date.startsWith(monthPrefix)) {
                        val day = tx.date.substring(8, 10).toIntOrNull()
                        if (day != null && day in 1..daysInMonth) {
                            dailyTotals[day - 1] += tx.amount
                        }
                    }
                }

                val labels = (1..daysInMonth).map { it.toString() }
                val dayTitleFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", appLocale)
                val tooltipTitles = (1..daysInMonth).map { day -> ym.atDay(day).format(dayTitleFmt) }
                val actualList = dailyTotals.toList()

                var predictionList: List<Double>? = null
                var projectedMonthTotal: Double? = null
                val actualEndIdx = if (isCurrentMonth) (currentDay - 1).coerceIn(0, daysInMonth - 1) else daysInMonth - 1

                if (isCurrentMonth && currentDay > 0) {
                    val spentSoFar = (0 until currentDay).sumOf { dailyTotals[it] }
                    if (spentSoFar > 0.0) {
                        val avgPerDay = spentSoFar / currentDay.toDouble()
                        predictionList = (0 until daysInMonth).map { idx ->
                            if (idx < currentDay) dailyTotals[idx] else avgPerDay
                        }
                        projectedMonthTotal = spentSoFar + avgPerDay * (daysInMonth - currentDay)
                    }
                }

                LineSeriesModel(
                    title = overTimeTitle,
                    labels = labels,
                    tooltipTitles = tooltipTitles,
                    actualData = actualList,
                    predictionData = predictionList,
                    actualLastIndex = actualEndIdx,
                    projectedMonthTotal = projectedMonthTotal
                )
            }

            SummaryMode.YEAR -> {
                val points = MoneyPalAnalytics.trendSeries(transactions, SummaryMode.YEAR, selectedDate)
                LineSeriesModel(
                    title = "$overTimeTitle (${tr("summary.Month", "Month")})",
                    labels = points.map { it.label },
                    tooltipTitles = points.map { "${it.label} ${selectedDate.year}" },
                    actualData = points.map { if (isExpense) it.expense else it.income },
                    predictionData = null,
                    actualLastIndex = points.lastIndex.coerceAtLeast(0),
                    projectedMonthTotal = null
                )
            }

            else -> {
                val points = MoneyPalAnalytics.trendSeries(transactions, SummaryMode.ALL, selectedDate)
                LineSeriesModel(
                    title = "$overTimeTitle (${tr("last_12_months", "Last 12 Months")})",
                    labels = points.map { it.label },
                    tooltipTitles = points.map { it.label },
                    actualData = points.map { if (isExpense) it.expense else it.income },
                    predictionData = null,
                    actualLastIndex = points.lastIndex.coerceAtLeast(0),
                    projectedMonthTotal = null
                )
            }
        }
    }

    val yearMonth = YearMonth.from(selectedDate)
    val calendarDays = remember(transactions, yearMonth) {
        val monthPrefix = yearMonth.toString()
        val map = mutableMapOf<Int, Pair<Double, Double>>()
        for (tx in transactions) {
            if (tx.date.startsWith(monthPrefix)) {
                val day = tx.date.substring(8, 10).toIntOrNull() ?: continue
                val cur = map[day] ?: (0.0 to 0.0)
                map[day] = if (tx.type == "income") (cur.first + tx.amount) to cur.second
                else cur.first to (cur.second + tx.amount)
            }
        }
        map.mapValues { (day, pair) -> CalendarDayData(day, pair.first, pair.second) }
    }

    val periodLabel = remember(selectedDate, summaryMode, appLocale, settings.languageCode) {
        when (summaryMode) {
            SummaryMode.MONTH -> selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", appLocale))
            SummaryMode.YEAR -> selectedDate.year.toString()
            else -> t("all_time").takeUnless { it == "all_time" } ?: "All Time"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalMainHeader(
            subtitle = t("tabs.analysis").takeUnless { it == "tabs.analysis" } ?: "Analysis",
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Period Navigator
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        enabled = summaryMode != SummaryMode.ALL,
                        onClick = {
                            selectedDate = if (summaryMode == SummaryMode.MONTH) selectedDate.minusMonths(1)
                            else selectedDate.minusYears(1)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous",
                            tint = if (summaryMode != SummaryMode.ALL) mp.primary else mp.divider,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = periodLabel,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = mp.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = summaryMode != SummaryMode.ALL,
                        onClick = {
                            selectedDate = if (summaryMode == SummaryMode.MONTH) selectedDate.plusMonths(1)
                            else selectedDate.plusYears(1)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next",
                            tint = if (summaryMode != SummaryMode.ALL) mp.primary else mp.divider,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            // Month / Year / All Time pill bar
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = mp.card,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            SummaryMode.MONTH to (t("summary.Month").takeUnless { it == "summary.Month" } ?: "Month"),
                            SummaryMode.YEAR to (t("summary.Year").takeUnless { it == "summary.Year" } ?: "Year"),
                            SummaryMode.ALL to (t("all_time").takeUnless { it == "all_time" } ?: "All Time")
                        ).forEach { (mode, label) ->
                            val isActive = summaryMode == mode
                            val scale by animateFloatAsState(
                                targetValue = if (isActive) 1.04f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "analysisModeScale"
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
            }

            // Expense / Income Toggle
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = mp.card,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "expense" to ((t("summary.expenses").takeUnless { it == "summary.expenses" } ?: "Expenses") to mp.expense),
                            "income" to ((t("summary.income").takeUnless { it == "summary.income" } ?: "Income") to mp.income)
                        ).forEach { (typeKey, pair) ->
                            val active = transactionType == typeKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) pair.second else Color.Transparent)
                                    .clickable { transactionType = typeKey }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pair.first,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else mp.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Donut Chart + Full-width Category Bars + Average Spending Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mp.card,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = if (transactionType == "expense") {
                                tr("analysis.spending_breakdown", "Spending Breakdown")
                            } else {
                                tr("analysis.income_breakdown", "Income Breakdown")
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = mp.primary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        CategoryDonutChart(
                            slices = slices,
                            centerTitle = if (transactionType == "expense") {
                                tr("summary.expenses", "Expenses")
                            } else {
                                tr("summary.income", "Income")
                            },
                            centerValue = MoneyPalAnalytics.formatCurrency(totalForType, settings.currencySymbol),
                            onSliceClick = { slice -> selectedSlice = slice }
                        )
                    }
                }
            }

            // Spending Over Time (in Days) + Prediction Chart Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mp.card,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = lineSeries.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = mp.primary
                        )
                        if (lineSeries.projectedMonthTotal != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${tr("analysis.predicted_month_total", "Predicted month total")}: ${MoneyPalAnalytics.formatCurrency(lineSeries.projectedMonthTotal, settings.currencySymbol)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE67E22)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        SpendingOverTimeLineChart(
                            labels = lineSeries.labels,
                            actualData = lineSeries.actualData,
                            predictionData = lineSeries.predictionData,
                            actualLastIndex = lineSeries.actualLastIndex,
                            lineColor = if (transactionType == "expense") mp.expense else mp.income,
                            actualLabel = if (transactionType == "expense") {
                                tr("analysis.daily_spending", "Daily Spending")
                            } else {
                                tr("analysis.daily_income", "Daily Income")
                            },
                            predictionLabel = tr("analysis.prediction", "Prediction"),
                            noDataLabel = tr("analysis.no_data_yet", "No data yet"),
                            inspectHintLabel = tr("analysis.chart_inspect_hint", "Tap or hold & drag on chart to inspect values"),
                            tooltipTitles = lineSeries.tooltipTitles,
                            formatValue = { v -> MoneyPalAnalytics.formatCurrency(v, settings.currencySymbol) }
                        )
                    }
                }
            }

            // Balance Calendar (Month mode)
            if (summaryMode == SummaryMode.MONTH) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = mp.card,
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = tr("monthly_balance_calendar", "Balance Calendar"),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = mp.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            BalanceCalendar(
                                yearMonth = yearMonth,
                                daysData = calendarDays,
                                selectedDay = selectedDay,
                                onDayClick = { day -> selectedDay = if (selectedDay == day) null else day },
                                currencySymbol = settings.currencySymbol,
                                weekdayLabels = listOf(
                                    tr("week_days.Sun", "Sun"),
                                    tr("week_days.Mon", "Mon"),
                                    tr("week_days.Tue", "Tue"),
                                    tr("week_days.Wed", "Wed"),
                                    tr("week_days.Thu", "Thu"),
                                    tr("week_days.Fri", "Fri"),
                                    tr("week_days.Sat", "Sat"),
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    selectedSlice?.let { slice ->
        val catTxs = remember(periodTransactions, transactionType, slice.id) {
            periodTransactions.filter {
                it.type == transactionType && (it.category ?: if (transactionType == "income") "other_income" else "other_expense") == slice.id
            }
        }
        LaunchedEffect(catTxs.size) {
            if (catTxs.isEmpty()) selectedSlice = null
        }

        if (catTxs.isNotEmpty()) {
            var sortByHighest by remember(slice.id) { mutableStateOf(false) }
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp * 0.85f
            val accentColor = remember(slice.colorHex) { parseHexColor(slice.colorHex) }
            val liveTotal = remember(catTxs) { catTxs.sumOf { it.amount } }
            val livePct = if (totalForType > 0.0) (liveTotal / totalForType * 100.0) else slice.percentage
            val isIncome = transactionType == "income"
            val amountColor = if (isIncome) mp.income else mp.expense
            val countTemplate = tr("transactions_count_label", "{{count}} transaction(s)")
            val countText = countTemplate.replace("{{count}}", catTxs.size.toString())
            val todayLbl = tr("general.today", "Today")
            val yesterdayLbl = tr("general.yesterday", "Yesterday")

            val groupedByDate = remember(catTxs, appLocale, todayLbl, yesterdayLbl) {
                catTxs.groupBy { it.date }
                    .entries
                    .sortedByDescending { it.key }
                    .map { (dateStr, list) ->
                        Triple(
                            dateStr,
                            formatCategorySheetDate(dateStr, appLocale, todayLbl, yesterdayLbl),
                            list.sortedByDescending { it.createdAt }
                        )
                    }
            }
            val sortedByHighest = remember(catTxs) {
                catTxs.sortedWith(
                    compareByDescending<TransactionEntity> { it.amount }
                        .thenByDescending { it.date }
                        .thenByDescending { it.createdAt }
                )
            }

            ModalBottomSheet(
                onDismissRequest = { selectedSlice = null },
                sheetState = sheetState,
                containerColor = mp.card,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(mp.bar)
                        )
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .navigationBarsPadding()
                ) {
                    // Header: Category badge + Title + Subtitle + Close button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = slice.icon, fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slice.label,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = mp.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$countText · ${String.format(Locale.US, "%.1f%%", livePct)} ${if (isIncome) tr("analysis.of_income", "of income") else tr("analysis.of_spending", "of spending")}",
                                fontSize = 13.sp,
                                color = mp.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = { selectedSlice = null },
                            shape = CircleShape,
                            color = mp.bar,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = mp.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Summary Total + Sort Toggle (Newest / Highest)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = MoneyPalAnalytics.formatCurrency(liveTotal, settings.currencySymbol),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = amountColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = mp.bar
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                listOf(
                                    false to tr("analysis.newest", "Newest"),
                                    true to tr("analysis.highest", "Highest")
                                ).forEach { (highest, label) ->
                                    val active = sortByHighest == highest
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(if (active) mp.primary else Color.Transparent)
                                            .clickable { sortByHighest = highest }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) Color.White else mp.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = mp.divider)

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        if (!sortByHighest) {
                            groupedByDate.forEach { (dateKey, dateTitle, dayTxs) ->
                                val daySum = dayTxs.sumOf { it.amount }
                                val prefix = if (isIncome) "+" else "-"
                                item(key = "cat_hdr_$dateKey") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = dateTitle,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = mp.primary
                                        )
                                        Text(
                                            text = "$prefix${MoneyPalAnalytics.formatCurrency(daySum, settings.currencySymbol)}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = amountColor
                                        )
                                    }
                                }
                                items(dayTxs, key = { it.id }) { tx ->
                                    MoneyPalTransactionCard(
                                        transaction = tx,
                                        customCategories = customCategories,
                                        currencySymbol = settings.currencySymbol,
                                        languageCode = settings.languageCode,
                                        onEdit = {
                                            selectedSlice = null
                                            onEditTransaction(tx)
                                        },
                                        onDelete = { pendingDelete = tx }
                                    )
                                }
                            }
                        } else {
                            items(sortedByHighest, key = { it.id }) { tx ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = formatCategorySheetDate(tx.date, appLocale, todayLbl, yesterdayLbl),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = mp.textSecondary,
                                        modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
                                    )
                                    MoneyPalTransactionCard(
                                        transaction = tx,
                                        customCategories = customCategories,
                                        currencySymbol = settings.currencySymbol,
                                        languageCode = settings.languageCode,
                                        onEdit = {
                                            selectedSlice = null
                                            onEditTransaction(tx)
                                        },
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

    pendingDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(tr("transaction.delete_title", "Delete Transaction")) },
            text = { Text(tr("transaction.delete_message", "Are you sure you want to delete this transaction?")) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTransaction(tx.id)
                    pendingDelete = null
                }) {
                    Text(tr("categories.delete", "Delete"), color = mp.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(tr("Cancel", "Cancel")) }
            }
        )
    }
}

private fun formatCategorySheetDate(
    dateStr: String,
    locale: Locale,
    todayLabel: String,
    yesterdayLabel: String
): String {
    val parsed = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return dateStr
    val today = LocalDate.now()
    val formatted = parsed.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", locale))
    return when (parsed) {
        today -> "$todayLabel · $formatted"
        today.minusDays(1) -> "$yesterdayLabel · $formatted"
        else -> formatted
    }
}
