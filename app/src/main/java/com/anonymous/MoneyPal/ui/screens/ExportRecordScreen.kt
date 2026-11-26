package com.anonymous.MoneyPal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import java.time.LocalDate

private enum class ExportQuickRange {
    ALL,
    LAST_7_DAYS,
    THIS_MONTH,
    LAST_30_DAYS
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportRecordScreen(
    transactions: List<TransactionEntity>,
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    t: (String) -> String,
    onBack: () -> Unit,
    onExportCsv: (startDate: String?, endDate: String?) -> Unit
) {
    val mpColors = LocalMoneyPalColors.current
    var selectedRange by rememberSaveable { mutableStateOf(ExportQuickRange.ALL) }

    val today = remember { LocalDate.now() }
    val dateBounds: Pair<String?, String?> = remember(selectedRange, today) {
        when (selectedRange) {
            ExportQuickRange.ALL -> null to null
            ExportQuickRange.LAST_7_DAYS -> today.minusDays(6).toString() to today.toString()
            ExportQuickRange.THIS_MONTH -> today.withDayOfMonth(1).toString() to today.toString()
            ExportQuickRange.LAST_30_DAYS -> today.minusDays(29).toString() to today.toString()
        }
    }
    val (startDate, endDate) = dateBounds

    val filteredTransactions = remember(transactions, startDate, endDate) {
        if (startDate == null && endDate == null) {
            transactions
        } else {
            transactions.filter { tx ->
                val txDate = tx.date.take(10)
                val afterStart = startDate == null || txDate >= startDate
                val beforeEnd = endDate == null || txDate <= endDate
                afterStart && beforeEnd
            }
        }
    }

    val summary = remember(filteredTransactions) {
        MoneyPalAnalytics.summarizeList(filteredTransactions)
    }

    val rangeDescription = if (startDate != null && endDate != null) {
        "$startDate  –  $endDate"
    } else {
        t("export.quick_range.all")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = t("export.export_records"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = t("export.date_range"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedRange == ExportQuickRange.ALL,
                            onClick = { selectedRange = ExportQuickRange.ALL },
                            label = { Text("All") }
                        )
                        FilterChip(
                            selected = selectedRange == ExportQuickRange.LAST_7_DAYS,
                            onClick = { selectedRange = ExportQuickRange.LAST_7_DAYS },
                            label = { Text(t("export.quick_range.7days")) }
                        )
                        FilterChip(
                            selected = selectedRange == ExportQuickRange.THIS_MONTH,
                            onClick = { selectedRange = ExportQuickRange.THIS_MONTH },
                            label = { Text("This Month") }
                        )
                        FilterChip(
                            selected = selectedRange == ExportQuickRange.LAST_30_DAYS,
                            onClick = { selectedRange = ExportQuickRange.LAST_30_DAYS },
                            label = { Text("Last 30 Days") }
                        )
                    }

                    Text(
                        text = rangeDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Stats Summary Cards
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = t("export.total_transactions"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = filteredTransactions.size.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ElevatedCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = t("export.total_income"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = MoneyPalAnalytics.formatCurrency(
                                summary.totalIncome,
                                settings.currencySymbol
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = mpColors.income,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                ElevatedCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = t("export.total_expenses"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = MoneyPalAnalytics.formatCurrency(
                                summary.totalExpenses,
                                settings.currencySymbol
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = mpColors.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (filteredTransactions.isEmpty()) {
                            t("export.no_data_message")
                        } else {
                            val customCountNote = if (customCategories.isNotEmpty()) {
                                " Includes ${customCategories.size} custom categories."
                            } else {
                                ""
                            }
                            "CSV includes Date, Type, Title, Category, Amount, and Description.$customCountNote"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = { onExportCsv(startDate, endDate) },
                enabled = filteredTransactions.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = t("export.export_to_csv"),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
