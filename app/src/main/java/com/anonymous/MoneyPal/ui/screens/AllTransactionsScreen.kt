package com.anonymous.MoneyPal.ui.screens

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.ui.components.MoneyPalSideHeader
import com.anonymous.MoneyPal.ui.components.MoneyPalTransactionCard
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors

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

    val filtered = remember(transactions, query, filterType, customCategories, settings.languageCode) {
        val q = query.trim().lowercase()
        transactions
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
            .sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.createdAt })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalSideHeader(
            title = t("transactions").ifBlank { "All Transactions" },
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            onBack = onBack
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search title, category, or note...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = mp.primary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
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
                listOf("all" to "All", "expense" to "Expenses", "income" to "Income").forEach { (key, label) ->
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

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = t("no_transactions_for_this_summary_mode").ifBlank { "No matching transactions" },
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
                items(filtered, key = { it.id }) { tx ->
                    MoneyPalTransactionCard(
                        transaction = tx,
                        customCategories = customCategories,
                        currencySymbol = settings.currencySymbol,
                        languageCode = settings.languageCode,
                        onEdit = { onEditTransaction(tx) }
                    )
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}
