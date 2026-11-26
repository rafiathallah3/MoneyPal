package com.anonymous.MoneyPal.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.domain.SummaryMode
import com.anonymous.MoneyPal.ui.components.BalanceCalendar
import com.anonymous.MoneyPal.ui.components.CalendarDayData
import com.anonymous.MoneyPal.ui.components.CategoryDonutChart
import com.anonymous.MoneyPal.ui.components.DonutSliceUi
import com.anonymous.MoneyPal.ui.components.IncomeExpenseBarChart
import com.anonymous.MoneyPal.ui.components.TrendBarUi
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AnalysisScreen(
    transactions: List<TransactionEntity>,
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    t: (String) -> String,
) {
    val extendedColors = LocalMoneyPalColors.current
    var mode by remember { mutableStateOf(SummaryMode.MONTH) }
    var referenceDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedType by remember { mutableStateOf("expense") }
    var selectedCalendarDay by remember(referenceDate) { mutableStateOf<Int?>(null) }

    val periodTransactions = remember(transactions, mode, referenceDate) {
        MoneyPalAnalytics.filterByPeriod(transactions, mode, referenceDate)
    }
    val typeTransactions = remember(periodTransactions, selectedType) {
        periodTransactions.filter { it.type == selectedType }
    }
    val totalForType = remember(typeTransactions) {
        typeTransactions.sumOf { it.amount }
    }
    val averagePerTx = remember(typeTransactions, totalForType) {
        if (typeTransactions.isEmpty()) 0.0 else totalForType / typeTransactions.size
    }

    val slices = remember(periodTransactions, selectedType, customCategories, settings.languageCode, settings.currencySymbol) {
        MoneyPalAnalytics.categoryBreakdown(
            transactions = periodTransactions,
            type = selectedType,
            customCategories = customCategories,
            lang = settings.languageCode,
        ).map { slice ->
            DonutSliceUi(
                id = slice.categoryId,
                label = slice.name,
                icon = slice.icon,
                colorHex = slice.colorHex,
                amountText = MoneyPalAnalytics.formatCurrency(slice.amount, settings.currencySymbol),
                percentage = slice.percentage,
            )
        }
    }

    val trendBars = remember(transactions, mode, referenceDate) {
        val raw = MoneyPalAnalytics.trendSeries(transactions, mode, referenceDate)
        if (mode == SummaryMode.MONTH && raw.size > 12) {
            // Group days into 5 clean buckets so X-axis labels remain legible
            val bucketSize = 6
            raw.chunked(bucketSize).map { chunk ->
                val startDay = chunk.first().label
                val endDay = chunk.last().label
                val label = if (startDay == endDay) startDay else "$startDay-$endDay"
                TrendBarUi(
                    label = label,
                    income = chunk.sumOf { it.income },
                    expense = chunk.sumOf { it.expense },
                )
            }
        } else {
            raw.map { TrendBarUi(label = it.label, income = it.income, expense = it.expense) }
        }
    }

    val currentYearMonth = remember(referenceDate) { YearMonth.from(referenceDate) }
    val calendarDaysData = remember(periodTransactions, mode, currentYearMonth) {
        if (mode != SummaryMode.MONTH) {
            emptyMap()
        } else {
            val map = mutableMapOf<Int, CalendarDayData>()
            periodTransactions.forEach { tx ->
                val day = tx.date.take(10).takeLast(2).toIntOrNull() ?: return@forEach
                val existing = map[day] ?: CalendarDayData(day, 0.0, 0.0)
                map[day] = if (tx.type == "income") {
                    existing.copy(income = existing.income + tx.amount)
                } else {
                    existing.copy(expense = existing.expense + tx.amount)
                }
            }
            map
        }
    }

    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val periodLabel = remember(mode, referenceDate) {
        when (mode) {
            SummaryMode.MONTH -> referenceDate.format(monthFmt)
            SummaryMode.YEAR -> referenceDate.year.toString()
            SummaryMode.ALL -> t("all_time")
            SummaryMode.DAY -> referenceDate.toString()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Month / Year / All-Time switcher
        item(key = "period_switcher") {
            val modes = listOf(
                SummaryMode.MONTH to t("month"),
                SummaryMode.YEAR to t("year"),
                SummaryMode.ALL to t("all_time"),
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                modes.forEachIndexed { index, (m, label) ->
                    SegmentedButton(
                        selected = mode == m,
                        onClick = { mode = m },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                    ) {
                        Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Date navigation (Month / Year modes)
        if (mode != SummaryMode.ALL) {
            item(key = "date_nav") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = {
                                referenceDate = if (mode == SummaryMode.MONTH) {
                                    referenceDate.minusMonths(1)
                                } else {
                                    referenceDate.minusYears(1)
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous")
                        }

                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { referenceDate = LocalDate.now() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )

                        IconButton(
                            onClick = {
                                referenceDate = if (mode == SummaryMode.MONTH) {
                                    referenceDate.plusMonths(1)
                                } else {
                                    referenceDate.plusYears(1)
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next")
                        }
                    }
                }
            }
        }

        // Expense / Income toggle
        item(key = "type_toggle") {
            val types = listOf(
                "expense" to t("add_transaction.expense"),
                "income" to t("add_transaction.income"),
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                types.forEachIndexed { index, (typeKey, label) ->
                    SegmentedButton(
                        selected = selectedType == typeKey,
                        onClick = { selectedType = typeKey },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = types.size),
                    ) {
                        Text(text = label)
                    }
                }
            }
        }

        // Quick metrics row
        item(key = "metrics_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = t("total_for_period"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = MoneyPalAnalytics.formatCurrency(totalForType, settings.currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedType == "income") extendedColors.income else extendedColors.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = t("average_per_transaction"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = MoneyPalAnalytics.formatCurrency(averagePerTx, settings.currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Category Donut Chart Card
        item(key = "donut_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("by_category"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (slices.isEmpty()) {
                        Text(
                            text = if (selectedType == "income") {
                                t("no_income_data_for_pie_chart")
                            } else {
                                t("no_expense_data_for_pie_chart")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                        )
                    } else {
                        CategoryDonutChart(
                            slices = slices,
                            centerTitle = if (selectedType == "income") {
                                t("summary.income")
                            } else {
                                t("summary.expenses")
                            },
                            centerValue = MoneyPalAnalytics.formatCurrency(
                                totalForType,
                                settings.currencySymbol,
                            ),
                        )
                    }
                }
            }
        }

        // Income vs Expense Trend Bar Chart Card
        item(key = "trend_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (selectedType == "income") {
                            t("income_over_time")
                        } else {
                            t("spending_over_time")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    IncomeExpenseBarChart(
                        points = trendBars,
                        incomeLabel = t("summary.income"),
                        expenseLabel = t("summary.expenses"),
                    )
                }
            }
        }

        // Balance Calendar Card (Month mode only)
        if (mode == SummaryMode.MONTH) {
            item(key = "calendar_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = t("monthly_balance_calendar"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        BalanceCalendar(
                            yearMonth = currentYearMonth,
                            daysData = calendarDaysData,
                            selectedDay = selectedCalendarDay,
                            onDayClick = { day ->
                                selectedCalendarDay = if (selectedCalendarDay == day) null else day
                            },
                            currencySymbol = settings.currencySymbol,
                        )
                    }
                }
            }
        }
    }
}
