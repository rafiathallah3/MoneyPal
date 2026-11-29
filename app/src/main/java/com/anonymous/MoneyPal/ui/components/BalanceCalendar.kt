package com.anonymous.MoneyPal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

data class CalendarDayData(
    val dayOfMonth: Int,
    val income: Double,
    val expense: Double,
)

@Composable
fun BalanceCalendar(
    yearMonth: YearMonth,
    daysData: Map<Int, CalendarDayData>,
    selectedDay: Int?,
    onDayClick: (Int) -> Unit,
    currencySymbol: String,
    weekdayLabels: List<String>? = null,
    modifier: Modifier = Modifier,
) {
    val extendedColors = LocalMoneyPalColors.current
    val today = remember { LocalDate.now() }
    val isCurrentMonth = today.year == yearMonth.year && today.monthValue == yearMonth.monthValue

    val weekdayHeaders = remember(weekdayLabels) {
        if (weekdayLabels != null && weekdayLabels.size == 7) {
            weekdayLabels
        } else {
            val locale = Locale.getDefault()
            val orderedDays = listOf(
                DayOfWeek.SUNDAY,
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
            )
            orderedDays.map { it.getDisplayName(TextStyle.SHORT, locale) }
        }
    }

    val calendarCells = remember(yearMonth) {
        val firstDayOfMonth = yearMonth.atDay(1)
        // Sunday = 0, Monday = 1, ..., Saturday = 6
        val leadingBlanks = firstDayOfMonth.dayOfWeek.value % 7
        val daysInMonth = yearMonth.lengthOfMonth()
        val totalSlots = leadingBlanks + daysInMonth
        val trailingBlanks = (7 - (totalSlots % 7)) % 7

        buildList<Int?> {
            repeat(leadingBlanks) { add(null) }
            for (day in 1..daysInMonth) add(day)
            repeat(trailingBlanks) { add(null) }
        }
    }

    val weeks = remember(calendarCells) { calendarCells.chunked(7) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Weekday header row
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayHeaders.forEachIndexed { index, label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (index == 0) {
                        extendedColors.expense.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 7-column weeks grid
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            weeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                            )
                        } else {
                            val data = daysData[day]
                            val isToday = isCurrentMonth && day == today.dayOfMonth
                            val isSelected = selectedDay == day
                            CalendarDayCell(
                                day = day,
                                data = data,
                                isToday = isToday,
                                isSelected = isSelected,
                                incomeColor = extendedColors.income,
                                expenseColor = extendedColors.expense,
                                onClick = { onDayClick(day) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Compact selected-day breakdown strip when a day with activity is selected
        val selectedData = selectedDay?.let { daysData[it] }
        if (selectedDay != null && selectedData != null && (selectedData.income > 0.0 || selectedData.expense > 0.0)) {
            Spacer(modifier = Modifier.height(10.dp))
            val net = selectedData.income - selectedData.expense
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = yearMonth.atDay(selectedDay).toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selectedData.income > 0.0) {
                            Text(
                                text = "+$currencySymbol${formatCompactCalendarAmount(selectedData.income)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.income,
                            )
                        }
                        if (selectedData.expense > 0.0) {
                            Text(
                                text = "-$currencySymbol${formatCompactCalendarAmount(selectedData.expense)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.expense,
                            )
                        }
                        val netSign = if (net >= 0.0) "+" else "-"
                        Text(
                            text = "$netSign$currencySymbol${formatCompactCalendarAmount(abs(net))}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (net >= 0.0) extendedColors.income else extendedColors.expense,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    data: CalendarDayData?,
    isToday: Boolean,
    isSelected: Boolean,
    incomeColor: Color,
    expenseColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasIncome = (data?.income ?: 0.0) > 0.0
    val hasExpense = (data?.expense ?: 0.0) > 0.0
    val hasActivity = hasIncome || hasExpense
    val net = (data?.income ?: 0.0) - (data?.expense ?: 0.0)

    val cellBg = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        hasActivity -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> Color.Transparent
    }

    val borderModifier = when {
        isSelected -> Modifier.border(
            width = 1.5.dp,
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(10.dp),
        )
        isToday -> Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            shape = RoundedCornerShape(10.dp),
        )
        else -> Modifier
    }

    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(cellBg)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = day.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
        )

        if (hasActivity) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasIncome) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(incomeColor),
                    )
                }
                if (hasExpense) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(expenseColor),
                    )
                }
            }

            val netText = if (abs(net) < 0.005) {
                "0"
            } else {
                val sign = if (net > 0.0) "+" else "-"
                "$sign${formatCompactCalendarAmount(abs(net))}"
            }

            Text(
                text = netText,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    net > 0.0 -> incomeColor
                    net < 0.0 -> expenseColor
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private fun formatCompactCalendarAmount(absValue: Double): String {
    return when {
        absValue < 1_000.0 -> String.format(Locale.US, "%.0f", absValue)
        absValue < 1_000_000.0 -> {
            val k = absValue / 1_000.0
            if (k >= 100.0) String.format(Locale.US, "%.0fK", k)
            else String.format(Locale.US, "%.1fK", k).replace(".0K", "K")
        }
        absValue < 1_000_000_000.0 -> {
            val m = absValue / 1_000_000.0
            String.format(Locale.US, "%.1fM", m).replace(".0M", "M")
        }
        else -> {
            val b = absValue / 1_000_000_000.0
            String.format(Locale.US, "%.1fB", b).replace(".0B", "B")
        }
    }
}
