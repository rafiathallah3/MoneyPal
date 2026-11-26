package com.anonymous.MoneyPal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.parseHexColor

private enum class TransactionTypeFilter {
    ALL,
    EXPENSE,
    INCOME
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllTransactionsScreen(
    transactions: List<TransactionEntity>,
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    t: (String) -> String,
    onBack: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    val mpColors = LocalMoneyPalColors.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(TransactionTypeFilter.ALL) }

    val filteredTransactions = remember(
        transactions,
        customCategories,
        settings.languageCode,
        searchQuery,
        selectedFilter
    ) {
        val query = searchQuery.trim().lowercase()
        transactions
            .asSequence()
            .filter { tx ->
                when (selectedFilter) {
                    TransactionTypeFilter.ALL -> true
                    TransactionTypeFilter.EXPENSE -> tx.type == "expense"
                    TransactionTypeFilter.INCOME -> tx.type == "income"
                }
            }
            .filter { tx ->
                if (query.isEmpty()) {
                    true
                } else {
                    val catMeta = DefaultCategories.getCategoryById(tx.category, tx.type, customCategories)
                    val translatedCat = DefaultCategories.translateCategory(
                        tx.category,
                        settings.languageCode,
                        customCategories
                    )
                    tx.title.lowercase().contains(query) ||
                        (tx.description?.lowercase()?.contains(query) == true) ||
                        translatedCat.lowercase().contains(query) ||
                        (catMeta?.name?.lowercase()?.contains(query) == true)
                }
            }
            .sortedWith(
                compareByDescending<TransactionEntity> { it.date }
                    .thenByDescending { it.createdAt }
            )
            .toList()
    }

    val hasActiveFilters = searchQuery.isNotBlank() || selectedFilter != TransactionTypeFilter.ALL

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = t("all_transactions"),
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
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search title, description, or category") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = t("clear")
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedFilter == TransactionTypeFilter.ALL,
                    onClick = { selectedFilter = TransactionTypeFilter.ALL },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = selectedFilter == TransactionTypeFilter.EXPENSE,
                    onClick = { selectedFilter = TransactionTypeFilter.EXPENSE },
                    label = { Text(t("add_transaction.expense")) }
                )
                FilterChip(
                    selected = selectedFilter == TransactionTypeFilter.INCOME,
                    onClick = { selectedFilter = TransactionTypeFilter.INCOME },
                    label = { Text(t("add_transaction.income")) }
                )
                Spacer(modifier = Modifier.weight(1f))
                if (hasActiveFilters) {
                    TextButton(
                        onClick = {
                            searchQuery = ""
                            selectedFilter = TransactionTypeFilter.ALL
                        }
                    ) {
                        Text(t("clear"))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredTransactions.size} ${t("transactions")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (filteredTransactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (hasActiveFilters) {
                                t("no_matching_transactions")
                            } else {
                                t("no_transactions_for_this_summary_mode")
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (hasActiveFilters) {
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedFilter = TransactionTypeFilter.ALL
                                }
                            ) {
                                Text(t("clear_filters"))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredTransactions,
                        key = { it.id }
                    ) { tx ->
                        val catMeta = DefaultCategories.getCategoryById(
                            id = tx.category,
                            type = tx.type,
                            customCategories = customCategories
                        )
                        val categoryLabel = DefaultCategories.translateCategory(
                            categoryId = tx.category,
                            lang = settings.languageCode,
                            customCategories = customCategories
                        ).ifBlank {
                            catMeta?.name ?: if (tx.type == "income") {
                                t("add_transaction.income")
                            } else {
                                t("add_transaction.expense")
                            }
                        }
                        val categoryEmoji = catMeta?.icon ?: if (tx.type == "income") "💵" else "📦"
                        val categoryColor = parseHexColor(catMeta?.color ?: "#BDC3C7")
                        val isIncome = tx.type == "income"
                        val amountColor = if (isIncome) mpColors.income else mpColors.expense
                        val amountPrefix = if (isIncome) "+" else "-"
                        val formattedAmount = "$amountPrefix${
                            MoneyPalAnalytics.formatCurrency(tx.amount, settings.currencySymbol)
                        }"

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditTransaction(tx) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor.copy(alpha = 0.16f))
                                        .border(
                                            width = 1.dp,
                                            color = categoryColor.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = categoryEmoji,
                                        fontSize = 20.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tx.title.ifBlank { categoryLabel },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = categoryColor.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = categoryLabel,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (!tx.imageUri.isNullOrBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Receipt,
                                                        contentDescription = "Receipt attached",
                                                        modifier = Modifier.size(12.dp),
                                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                    Text(
                                                        text = "Receipt",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        }

                                        if (tx.isRecurring) {
                                            Icon(
                                                imageVector = Icons.Default.Repeat,
                                                contentDescription = "Recurring",
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    if (!tx.description.isNullOrBlank()) {
                                        Text(
                                            text = tx.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = formattedAmount,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = amountColor,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = tx.date.take(10),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
