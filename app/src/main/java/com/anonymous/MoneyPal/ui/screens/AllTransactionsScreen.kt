package com.anonymous.MoneyPal.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.LocalizationManager
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.ui.components.MoneyPalSideHeader
import com.anonymous.MoneyPal.ui.components.MoneyPalTransactionCard
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private data class DateTransactionGroup(
    val dateKey: String,
    val headerLabel: String,
    val netTotal: Double,
    val transactions: List<TransactionEntity>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllTransactionsScreen(
    transactions: List<TransactionEntity>,
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    t: (String) -> String,
    onBack: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("all") }
    val today = remember { LocalDate.now() }
    val appLocale = remember(settings.languageCode) {
        LocalizationManager.localeForLanguage(settings.languageCode)
    }
    val dateFormatter = remember(appLocale) {
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", appLocale)
    }
    val todayLabel = t("general.today").takeUnless { it == "general.today" } ?: "Today"
    val yesterdayLabel = t("general.yesterday").takeUnless { it == "general.yesterday" } ?: "Yesterday"

    val groupedByDate = remember(transactions, query, filterType, customCategories, settings.languageCode, today, todayLabel, yesterdayLabel, dateFormatter) {
        val q = query.trim().lowercase()
        val filtered = transactions
            .filter { tx ->
                val matchesType = filterType == "all" || tx.type == filterType
                val catName = tx.category?.let {
                    DefaultCategories.translateCategory(it, settings.languageCode, customCategories).lowercase()
                }.orEmpty()
                val matchesQuery = q.isEmpty() ||
                    tx.title.lowercase().contains(q) ||
                    tx.description.orEmpty().lowercase().contains(q) ||
                    catName.contains(q)
                matchesType && matchesQuery
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.date.take(10) }.thenByDescending { it.createdAt })

        filtered
            .groupBy { it.date.take(10) }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, dayTxs) ->
                val parsedDate = runCatching { LocalDate.parse(dateKey) }.getOrNull()
                val label = when (parsedDate) {
                    null -> dateKey
                    today -> "$todayLabel · ${parsedDate.format(dateFormatter)}"
                    today.minusDays(1) -> "$yesterdayLabel · ${parsedDate.format(dateFormatter)}"
                    else -> parsedDate.format(dateFormatter)
                }
                val net = dayTxs.sumOf { if (it.type == "income") it.amount else -it.amount }
                DateTransactionGroup(
                    dateKey = dateKey,
                    headerLabel = label,
                    netTotal = net,
                    transactions = dayTxs
                )
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalSideHeader(
            title = t("transactions").takeUnless { it == "transactions" } ?: "All Transactions",
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            onBack = onBack
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(
                    t("transaction.search_placeholder").takeUnless { it == "transaction.search_placeholder" }
                        ?: "Search title, category, or note...",
                    color = mp.textSecondary
                )
            },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = mp.primary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = mp.card,
                unfocusedContainerColor = mp.card,
                focusedBorderColor = mp.primary,
                unfocusedBorderColor = mp.divider,
                focusedTextColor = mp.text,
                unfocusedTextColor = mp.text
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = mp.card,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "all" to (t("general.all").takeUnless { it == "general.all" } ?: "All"),
                    "expense" to (t("summary.expenses").takeUnless { it == "summary.expenses" } ?: "Expenses"),
                    "income" to (t("summary.income").takeUnless { it == "summary.income" } ?: "Income")
                ).forEach { (key, label) ->
                    val active = filterType == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) mp.primary else Color.Transparent)
                            .clickable { filterType = key }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else mp.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (groupedByDate.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = t("no_transactions_for_this_summary_mode")
                        .takeUnless { it == "no_transactions_for_this_summary_mode" }
                        ?: "No matching transactions",
                    color = mp.textSecondary,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                groupedByDate.forEach { group ->
                    stickyHeader(key = "header_${group.dateKey}") {
                        val isPositive = group.netTotal >= 0.0
                        val netColor = if (isPositive) mp.income else mp.expense
                        val netPrefix = if (isPositive) "+" else "-"
                        val netFormatted = "$netPrefix${MoneyPalAnalytics.formatCurrency(abs(group.netTotal), settings.currencySymbol)}"

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (mp.isDark) mp.bar else Color(0xFFEAF3FE),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = group.headerLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = mp.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = netFormatted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = netColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    items(group.transactions, key = { it.id }) { tx ->
                        MoneyPalTransactionCard(
                            transaction = tx,
                            customCategories = customCategories,
                            currencySymbol = settings.currencySymbol,
                            languageCode = settings.languageCode,
                            onEdit = { onEditTransaction(tx) }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}
