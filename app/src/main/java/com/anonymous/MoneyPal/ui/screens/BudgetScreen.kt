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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.domain.SummaryMode
import com.anonymous.MoneyPal.ui.components.CalculatorDialog
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.parseHexColor
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class BudgetEditTarget(
    val categoryId: String,
    val title: String,
    val currentLimit: Double?,
)

@Composable
fun BudgetScreen(
    transactions: List<TransactionEntity>,
    customCategories: List<CategoryEntity>,
    budgets: List<BudgetEntity>,
    settings: UserSettings,
    t: (String) -> String,
    onSetBudget: (monthKey: String, categoryId: String, amount: Double, setAsDefault: Boolean) -> Unit,
) {
    val extendedColors = LocalMoneyPalColors.current
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var editTarget by remember { mutableStateOf<BudgetEditTarget?>(null) }

    val monthKey = remember(currentMonth) {
        currentMonth.format(DateTimeFormatter.ofPattern("yyyy-MM", Locale.US))
    }
    val monthDisplay = remember(currentMonth) {
        currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }

    val monthExpenses = remember(transactions, currentMonth) {
        MoneyPalAnalytics.filterByPeriod(
            transactions = transactions,
            mode = SummaryMode.MONTH,
            referenceDate = currentMonth.atDay(1),
        ).filter { it.type == "expense" }
    }

    val totalSpent = remember(monthExpenses) { monthExpenses.sumOf { it.amount } }
    val spentByCategory = remember(monthExpenses) {
        monthExpenses.groupBy { it.category ?: "other_expense" }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    val overallLimit = remember(budgets, monthKey) {
        MoneyPalAnalytics.resolveBudgetLimit(budgets, monthKey, "all")
    }
    val expenseCategories = remember(customCategories) {
        DefaultCategories.getCategoriesByType("expense", customCategories)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // < Month > navigator
        item(key = "month_nav") {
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
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = monthDisplay,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { currentMonth = YearMonth.now() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                    }
                }
            }
        }

        // Overall Monthly Budget Card
        item(key = "overall_budget") {
            val ratio = if (overallLimit != null && overallLimit > 0.0) {
                (totalSpent / overallLimit).toFloat()
            } else {
                0f
            }
            val progressColor = when {
                overallLimit == null || overallLimit <= 0.0 -> MaterialTheme.colorScheme.primary
                ratio >= 1.0f -> extendedColors.expense
                ratio >= 0.75f -> extendedColors.warning
                else -> extendedColors.income
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Monthly Budget"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = t("Overall Limit"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                editTarget = BudgetEditTarget(
                                    categoryId = "all",
                                    title = t("Overall Limit"),
                                    currentLimit = overallLimit,
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(t("Edit"))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = t("Spent"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = MoneyPalAnalytics.formatCurrency(totalSpent, settings.currencySymbol),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = progressColor,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = t("Limit"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (overallLimit != null && overallLimit > 0.0) {
                                    MoneyPalAnalytics.formatCurrency(overallLimit, settings.currencySymbol)
                                } else {
                                    "—"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { ratio.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = progressColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round,
                    )

                    if (overallLimit != null && overallLimit > 0.0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val remaining = overallLimit - totalSpent
                        val pctText = String.format(Locale.US, "%.0f%%", (ratio * 100f).coerceAtMost(999f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (remaining < 0.0) {
                                    t("Amount has reached the limit")
                                } else {
                                    "${t("add_transaction.remaining_budget")}: ${
                                        MoneyPalAnalytics.formatCurrency(remaining, settings.currencySymbol)
                                    }"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (remaining < 0.0) extendedColors.expense
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = pctText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = progressColor,
                            )
                        }
                    }
                }
            }
        }

        // Per-Category Limits Header
        item(key = "per_category_header") {
            Text(
                text = t("Per-Category Limits"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        // Per-Category Budget Cards
        items(expenseCategories, key = { it.id }) { category ->
            val catLimit = MoneyPalAnalytics.resolveBudgetLimit(budgets, monthKey, category.id)
            val catSpent = spentByCategory[category.id] ?: 0.0
            val catName = DefaultCategories.translateCategory(
                category.id,
                settings.languageCode,
                customCategories,
            ).ifBlank { category.name }

            CategoryBudgetCard(
                category = category,
                displayName = catName,
                spent = catSpent,
                limit = catLimit,
                currencySymbol = settings.currencySymbol,
                t = t,
                onEdit = {
                    editTarget = BudgetEditTarget(
                        categoryId = category.id,
                        title = "${category.icon} $catName",
                        currentLimit = catLimit,
                    )
                },
            )
        }
    }

    editTarget?.let { target ->
        BudgetEditDialog(
            title = target.title,
            initialLimit = target.currentLimit,
            currencySymbol = settings.currencySymbol,
            t = t,
            onDismiss = { editTarget = null },
            onSave = { amount, setAsDefault ->
                onSetBudget(monthKey, target.categoryId, amount, setAsDefault)
                editTarget = null
            },
        )
    }
}

@Composable
private fun CategoryBudgetCard(
    category: CategoryEntity,
    displayName: String,
    spent: Double,
    limit: Double?,
    currencySymbol: String,
    t: (String) -> String,
    onEdit: () -> Unit,
) {
    val extendedColors = LocalMoneyPalColors.current
    val catColor = remember(category.color) { parseHexColor(category.color) }
    val hasLimit = limit != null && limit > 0.0
    val ratio = if (hasLimit) (spent / limit!!).toFloat() else 0f
    val barColor = when {
        !hasLimit -> MaterialTheme.colorScheme.outline
        ratio >= 1.0f -> extendedColors.expense
        ratio >= 0.75f -> extendedColors.warning
        else -> extendedColors.income
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(catColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = category.icon, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (hasLimit) {
                            "${MoneyPalAnalytics.formatCurrency(spent, currencySymbol)} / ${
                                MoneyPalAnalytics.formatCurrency(limit!!, currencySymbol)
                            }"
                        } else {
                            "${t("Spent")}: ${MoneyPalAnalytics.formatCurrency(spent, currencySymbol)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = t("Edit"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (hasLimit) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { ratio.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun BudgetEditDialog(
    title: String,
    initialLimit: Double?,
    currencySymbol: String,
    t: (String) -> String,
    onDismiss: () -> Unit,
    onSave: (amount: Double, setAsDefault: Boolean) -> Unit,
) {
    var amountText by remember(initialLimit) {
        mutableStateOf(
            if (initialLimit != null && initialLimit > 0.0) {
                if (initialLimit == initialLimit.toLong().toDouble()) {
                    initialLimit.toLong().toString()
                } else {
                    String.format(Locale.US, "%.2f", initialLimit)
                }
            } else {
                ""
            }
        )
    }
    var setAsDefault by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${t("Edit Budget")} • $title",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCalculator = true },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Limit"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val numeric = amountText.toDoubleOrNull() ?: 0.0
                            Text(
                                text = if (numeric > 0.0) {
                                    MoneyPalAnalytics.formatCurrency(numeric, currencySymbol)
                                } else {
                                    t("Tap to enter amount")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (numeric > 0.0) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = "Calculator",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { setAsDefault = !setAsDefault }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = setAsDefault,
                        onCheckedChange = { setAsDefault = it },
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = t("Set as default for future months"),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val value = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
                    onSave(value.coerceAtLeast(0.0), setAsDefault)
                },
            ) {
                Text(t("Save"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialLimit != null && initialLimit > 0.0) {
                    TextButton(
                        onClick = { onSave(0.0, setAsDefault) },
                    ) {
                        Text(
                            text = t("clear"),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(t("Cancel"))
                }
            }
        },
    )

    if (showCalculator) {
        CalculatorDialog(
            initialValue = amountText,
            currencySymbol = currencySymbol,
            title = title,
            onDismiss = { showCalculator = false },
            onConfirm = { value ->
                amountText = value
                showCalculator = false
            },
        )
    }
}
