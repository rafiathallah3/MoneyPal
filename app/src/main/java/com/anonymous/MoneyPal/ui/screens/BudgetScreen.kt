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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.LocalizationManager
import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.ui.components.CalculatorDialog
import com.anonymous.MoneyPal.ui.components.MoneyPalMainHeader
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.parseHexColor
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Exact port of MoneyPal's app/(tabs)/budget.tsx:
 * - #007bff HeaderAplikasi ("Monthly Budget")
 * - < Month > navigator
 * - #e3f2fd Overall Limit card with #007bff Edit button & progress bar (#ff3b30 when >= 100%)
 * - Per-Category Limits white 18dp rounded cards with 38dp emoji circle, category-colored progress bar,
 *   and blue Edit icon button opening the Edit Budget modal + Calculator.
 */
@Composable
fun BudgetScreen(
    transactions: List<TransactionEntity>,
    customCategories: List<CategoryEntity>,
    budgets: List<BudgetEntity>,
    settings: UserSettings,
    t: (String) -> String,
    onOpenDrawer: () -> Unit,
    onSetBudget: (monthKey: String, categoryId: String, amount: Double, setAsDefault: Boolean) -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }
    val monthKey = selectedMonth.toString()

    var editingTarget by remember { mutableStateOf<Pair<String, String>?>(null) } // categoryId to displayName
    var editValue by remember { mutableStateOf("") }
    var setAsDefault by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    val allExpenseCategories = remember(customCategories) {
        DefaultCategories.getCategoriesByType("expense", customCategories)
    }

    val spentOverall = remember(transactions, monthKey) {
        transactions.filter { it.type == "expense" && it.date.startsWith(monthKey) }.sumOf { it.amount }
    }

    val spentByCategory = remember(transactions, monthKey) {
        transactions
            .filter { it.type == "expense" && it.date.startsWith(monthKey) }
            .groupBy { it.category ?: "other_expense" }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    val overallLimit = remember(budgets, monthKey) {
        MoneyPalAnalytics.resolveBudgetLimit(budgets, monthKey, "all") ?: 0.0
    }

    val appLocale = remember(settings.languageCode) {
        LocalizationManager.localeForLanguage(settings.languageCode)
    }

    val monthLabel = remember(selectedMonth, appLocale) {
        selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", appLocale))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalMainHeader(
            subtitle = t("Monthly Budget").ifBlank { "Monthly Budget" },
            onOpenDrawer = onOpenDrawer
        )

        // Month Navigator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { selectedMonth = selectedMonth.minusMonths(1) }) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous month",
                    tint = mp.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = monthLabel,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = mp.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { selectedMonth = selectedMonth.plusMonths(1) }) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Next month",
                    tint = mp.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Overall Budget Card (#e3f2fd)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mp.overallBudgetBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = t("Overall Limit").ifBlank { "Overall Limit" },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = mp.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = MoneyPalAnalytics.formatCurrency(overallLimit, settings.currencySymbol),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = mp.text
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(mp.primary)
                                    .clickable {
                                        editingTarget = "all" to (t("Overall Limit").ifBlank { "Overall Limit" })
                                        editValue = if (overallLimit > 0) overallLimit.toString() else ""
                                        setAsDefault = budgets.any { it.isDefault && it.categoryId == "all" }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = t("Edit").ifBlank { "Edit" },
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (overallLimit > 0.0) {
                            val pct = (spentOverall / overallLimit).toFloat()
                            val pctInt = (pct * 100f).roundToInt()
                            val reached = spentOverall >= overallLimit
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${t("Spent").ifBlank { "Spent" }}: ${MoneyPalAnalytics.formatCurrency(spentOverall, settings.currencySymbol)} ($pctInt%)",
                                fontSize = 14.sp,
                                color = mp.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            BudgetProgressBar(
                                fraction = pct.coerceIn(0f, 1f),
                                color = if (reached) Color(0xFFFF3B30) else mp.primary
                            )
                            if (reached) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = t("Amount has reached the limit").ifBlank { "Amount has reached the limit" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFF3B30)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = t("Per-Category Limits").ifBlank { "Per-Category Limits" },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = mp.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(allExpenseCategories, key = { it.id }) { cat ->
                val limit = MoneyPalAnalytics.resolveBudgetLimit(budgets, monthKey, cat.id) ?: 0.0
                val spent = spentByCategory[cat.id] ?: 0.0
                val catName = DefaultCategories.translateCategory(cat.id, settings.languageCode, customCategories)
                val catColor = parseHexColor(cat.color)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mp.card,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(catColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = cat.icon, fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = catName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mp.text
                            )
                            if (limit > 0.0) {
                                val pct = (spent / limit).toFloat()
                                val pctInt = (pct * 100f).roundToInt()
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${t("Spent").ifBlank { "Spent" }}: ${MoneyPalAnalytics.formatCurrency(spent, settings.currencySymbol)} ($pctInt%)",
                                    fontSize = 13.sp,
                                    color = mp.textSecondary
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                BudgetProgressBar(fraction = pct.coerceIn(0f, 1f), color = catColor)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${t("Limit").ifBlank { "Limit" }}: ${MoneyPalAnalytics.formatCurrency(limit, settings.currencySymbol)}",
                                    fontSize = 13.sp,
                                    color = mp.textSecondary
                                )
                                if (spent >= limit) {
                                    Text(
                                        text = t("Amount has reached the limit").ifBlank { "Amount has reached the limit" },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFFF3B30)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(mp.primary)
                                .clickable {
                                    editingTarget = cat.id to catName
                                    editValue = if (limit > 0) limit.toString() else ""
                                    setAsDefault = budgets.any { it.isDefault && it.categoryId == cat.id }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit budget",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    editingTarget?.let { (catId, catName) ->
        AlertDialog(
            onDismissRequest = { editingTarget = null },
            title = {
                Text(
                    text = "${t("Edit Budget").ifBlank { "Edit Budget" }}: $catName",
                    fontWeight = FontWeight.Bold,
                    color = mp.primary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, mp.primary, RoundedCornerShape(12.dp))
                            .clickable { showCalculator = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        val parsed = editValue.toDoubleOrNull()
                        Text(
                            text = if (parsed != null) MoneyPalAnalytics.formatCurrency(parsed, settings.currencySymbol)
                            else t("Tap to enter amount").ifBlank { "Tap to enter amount" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (parsed != null) mp.text else mp.textSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { setAsDefault = !setAsDefault }
                            .padding(end = 8.dp)
                    ) {
                        Checkbox(checked = setAsDefault, onCheckedChange = { setAsDefault = it })
                        Text(
                            text = t("Set as default for future months").ifBlank { "Set as default for future months" },
                            fontSize = 14.sp,
                            color = mp.text
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = (editValue.toDoubleOrNull() ?: -1.0) >= 0.0,
                    onClick = {
                        val amt = editValue.toDoubleOrNull() ?: 0.0
                        onSetBudget(monthKey, catId, amt, setAsDefault)
                        editingTarget = null
                    }
                ) {
                    Text(t("Save").ifBlank { "Save" }, color = mp.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTarget = null }) {
                    Text(t("Cancel").ifBlank { "Cancel" })
                }
            }
        )
    }

    if (showCalculator) {
        CalculatorDialog(
            initialValue = editValue,
            currencySymbol = settings.currencySymbol,
            title = editingTarget?.second ?: t("Monthly Budget").ifBlank { "Budget" },
            clearLabel = t("calculator.clear").takeUnless { it == "calculator.clear" } ?: "Clear",
            confirmLabel = t("calculator.confirm").takeUnless { it == "calculator.confirm" } ?: "Confirm",
            onDismiss = { showCalculator = false },
            onConfirm = { result ->
                editValue = result
                showCalculator = false
            }
        )
    }
}

@Composable
private fun BudgetProgressBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFFE9ECEF))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(9.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(color)
        )
    }
}
