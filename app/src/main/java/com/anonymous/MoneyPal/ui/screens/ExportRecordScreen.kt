package com.anonymous.MoneyPal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.ui.components.MoneyPalSideHeader
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import java.time.LocalDate

/**
 * Exact port of MoneyPal's app/exportRecord.tsx:
 * - Side header over light blue gradient
 * - 3 white top stat cards (Total Transactions, Total Income, Total Expenses)
 * - Quick date range selector card (All, 7 Days, This Month, 30 Days)
 * - Prominent #007bff "Export to CSV" button.
 */
@Composable
fun ExportRecordScreen(
    transactions: List<TransactionEntity>,
    settings: UserSettings,
    t: (String) -> String,
    onBack: () -> Unit,
    onExportCsv: (startDate: LocalDate?, endDate: LocalDate?) -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var rangeKey by remember { mutableStateOf("all") }

    val today = remember { LocalDate.now() }
    val (startDate, endDate) = remember(rangeKey, today) {
        when (rangeKey) {
            "7days" -> today.minusDays(7) to today
            "month" -> today.withDayOfMonth(1) to today
            "30days" -> today.minusDays(30) to today
            else -> null to null
        }
    }

    val filtered = remember(transactions, startDate, endDate) {
        if (startDate == null || endDate == null) transactions
        else {
            val s = startDate.toString()
            val e = endDate.toString()
            transactions.filter { it.date in s..e }
        }
    }
    val summary = remember(filtered) { MoneyPalAnalytics.summarizeList(filtered) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalSideHeader(
            title = t("export.export_records").ifBlank { "Export Records" },
            icon = Icons.Rounded.Download,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 3 Stat Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExportStatCard(
                    icon = Icons.Rounded.Description,
                    iconBg = Color(0xFFF0F8FF),
                    iconTint = mp.primary,
                    value = filtered.size.toString(),
                    valueColor = mp.text,
                    label = t("export.total_transactions").ifBlank { "Transactions" },
                    modifier = Modifier.weight(1f)
                )
                ExportStatCard(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    iconBg = Color(0xFFE8F5E8),
                    iconTint = mp.income,
                    value = MoneyPalAnalytics.formatCurrency(summary.totalIncome, settings.currencySymbol),
                    valueColor = mp.income,
                    label = t("export.total_income").ifBlank { "Income" },
                    modifier = Modifier.weight(1f)
                )
                ExportStatCard(
                    icon = Icons.AutoMirrored.Rounded.TrendingDown,
                    iconBg = Color(0xFFFFEAEA),
                    iconTint = mp.expense,
                    value = MoneyPalAnalytics.formatCurrency(summary.totalExpenses, settings.currencySymbol),
                    valueColor = mp.expense,
                    label = t("export.total_expenses").ifBlank { "Expenses" },
                    modifier = Modifier.weight(1f)
                )
            }

            // Date Range Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mp.card,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = t("export.date_range").ifBlank { "Date Range" },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = mp.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to (t("export.quick_range.all").takeUnless { it == "export.quick_range.all" } ?: "All"),
                            "7days" to (t("export.quick_range.7days").takeUnless { it == "export.quick_range.7days" } ?: "7 Days"),
                            "month" to (t("export.quick_range.month").takeUnless { it == "export.quick_range.month" } ?: "Month"),
                            "30days" to (t("export.quick_range.30days").takeUnless { it == "export.quick_range.30days" } ?: "30 Days")
                        ).forEach { (key, label) ->
                            val active = rangeKey == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) mp.primary else mp.bar)
                                    .clickable { rangeKey = key }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else mp.primary
                                )
                            }
                        }
                    }
                }
            }

            // Export to CSV Button
            Button(
                onClick = { onExportCsv(startDate, endDate) },
                enabled = filtered.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = mp.primary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = t("export.export_to_csv").ifBlank { "Export to CSV" },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ExportStatCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    value: String,
    valueColor: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    val mp = LocalMoneyPalColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = mp.card,
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = mp.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
