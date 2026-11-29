package com.anonymous.MoneyPal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.ui.components.MoneyPalMainHeader
import com.anonymous.MoneyPal.ui.theme.COLOR_PALETTE
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.parseHexColor
import java.util.UUID

/**
 * Polished 1:1 port of MoneyPal's app/(tabs)/categories.tsx:
 * - Clean Custom Categories card with stacked name + tonal Expense/Income tag and crisp 34dp
 *   circular tonal Edit/Delete buttons (never clunky or cramped)
 * - Default Expense Categories & Default Income Categories white cards.
 */
@Composable
fun CategoriesScreen(
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    t: (String) -> String,
    showAddDialogExternal: Boolean = false,
    onDismissAddDialogExternal: () -> Unit = {},
    onOpenDrawer: () -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var showLocalAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalMainHeader(
            subtitle = t("categories.manage_categories").takeUnless { it == "categories.manage_categories" } ?: "Manage Categories",
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Custom Categories Card (always visible, polished & balanced)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mp.card,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = t("categories.custom_categories").takeUnless { it == "categories.custom_categories" } ?: "Custom Categories",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = mp.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(mp.bar)
                                    .clickable { showLocalAddDialog = true }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add custom category",
                                    tint = mp.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = t("general.add").takeUnless { it == "general.add" } ?: "Add",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mp.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (customCategories.isEmpty()) {
                            Text(
                                text = t("categories.no_custom_categories_hint").takeUnless { it == "categories.no_custom_categories_hint" }
                                    ?: "No custom categories yet. Tap Add or + to create one.",
                                fontSize = 14.sp,
                                color = mp.textSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            customCategories.forEachIndexed { index, cat ->
                                CustomCategoryRow(
                                    cat = cat,
                                    t = t,
                                    onEdit = { editingCategory = cat },
                                    onDelete = { pendingDelete = cat }
                                )
                                if (index < customCategories.lastIndex) {
                                    HorizontalDivider(color = mp.divider, thickness = 0.8.dp)
                                }
                            }
                        }
                    }
                }
            }

            // Default Expense Categories Card
            item {
                DefaultCategorySectionCard(
                    title = t("categories.default_expense_categories").takeUnless { it == "categories.default_expense_categories" }
                        ?: "Default Expense Categories",
                    categories = DefaultCategories.expenseCategories,
                    languageCode = settings.languageCode,
                    customCategories = customCategories
                )
            }

            // Default Income Categories Card
            item {
                DefaultCategorySectionCard(
                    title = t("categories.default_income_categories").takeUnless { it == "categories.default_income_categories" }
                        ?: "Default Income Categories",
                    categories = DefaultCategories.incomeCategories,
                    languageCode = settings.languageCode,
                    customCategories = customCategories
                )
            }
        }
    }

    if (showAddDialogExternal || showLocalAddDialog || editingCategory != null) {
        CategoryEditDialog(
            initial = editingCategory,
            t = t,
            onDismiss = {
                editingCategory = null
                showLocalAddDialog = false
                onDismissAddDialogExternal()
            },
            onSave = { saved ->
                onSaveCategory(saved)
                editingCategory = null
                showLocalAddDialog = false
                onDismissAddDialogExternal()
            }
        )
    }

    pendingDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(t("categories.delete_title").takeUnless { it == "categories.delete_title" } ?: "Delete Category") },
            text = {
                Text(
                    "${t("categories.delete_message").takeUnless { it == "categories.delete_message" } ?: "Are you sure?"} (${cat.name})"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCategory(cat.id)
                    pendingDelete = null
                }) {
                    Text(
                        t("categories.delete").takeUnless { it == "categories.delete" } ?: "Delete",
                        color = mp.expense,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(t("categories.cancel").takeUnless { it == "categories.cancel" } ?: "Cancel")
                }
            }
        )
    }
}

@Composable
private fun CustomCategoryRow(
    cat: CategoryEntity,
    t: (String) -> String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val mp = LocalMoneyPalColors.current
    val isIncome = cat.type == "income"
    val tagColor = if (isIncome) mp.income else mp.expense

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(parseHexColor(cat.color)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = cat.icon, fontSize = 18.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cat.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = mp.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(tagColor.copy(alpha = 0.14f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isIncome) (t("add_transaction.income").takeUnless { it == "add_transaction.income" } ?: "Income")
                    else (t("add_transaction.expense").takeUnless { it == "add_transaction.expense" } ?: "Expense"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tagColor
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(mp.bar)
                    .clickable(onClick = onEdit),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit",
                    tint = mp.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(mp.expense.copy(alpha = 0.13f))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = mp.expense,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun DefaultCategorySectionCard(
    title: String,
    categories: List<CategoryEntity>,
    languageCode: String,
    customCategories: List<CategoryEntity>
) {
    val mp = LocalMoneyPalColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = mp.card,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = mp.primary
            )
            Spacer(modifier = Modifier.height(10.dp))
            categories.forEachIndexed { index, cat ->
                val displayName = DefaultCategories.translateCategory(cat.id, languageCode, customCategories)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(cat.color)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = cat.icon, fontSize = 17.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = displayName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = mp.text,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (index < categories.lastIndex) {
                    HorizontalDivider(color = mp.divider, thickness = 0.8.dp)
                }
            }
        }
    }
}

@Composable
private fun CategoryEditDialog(
    initial: CategoryEntity?,
    t: (String) -> String,
    onDismiss: () -> Unit,
    onSave: (CategoryEntity) -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var icon by remember(initial) { mutableStateOf(initial?.icon ?: "🏷️") }
    var colorHex by remember(initial) { mutableStateOf(initial?.color ?: "#007bff") }
    var type by remember(initial) { mutableStateOf(initial?.type ?: "expense") }

    val colorRows = remember { COLOR_PALETTE.chunked(12) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial != null) {
                    t("categories.edit_category").takeUnless { it == "categories.edit_category" } ?: "Edit Category"
                } else {
                    t("categories.add_category").takeUnless { it == "categories.add_category" } ?: "Add Category"
                },
                fontWeight = FontWeight.Bold,
                color = mp.primary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 35) name = it },
                    label = {
                        Text(t("categories.name_placeholder").takeUnless { it == "categories.name_placeholder" } ?: "Name")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = icon,
                    onValueChange = { icon = it },
                    label = {
                        Text(t("categories.icon_placeholder").takeUnless { it == "categories.icon_placeholder" } ?: "Icon (emoji)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "expense" to (t("add_transaction.expense").takeUnless { it == "add_transaction.expense" } ?: "Expense"),
                        "income" to (t("add_transaction.income").takeUnless { it == "add_transaction.income" } ?: "Income")
                    ).forEach { (key, label) ->
                        val active = type == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) mp.primary else Color(0xFFF1F3F4))
                                .clickable { type = key }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else Color(0xFF222222),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    colorRows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { hex ->
                                val selected = colorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(hex))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color(0xFF222222) else Color.White,
                                            shape = CircleShape
                                        )
                                        .clickable { colorHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && icon.isNotBlank(),
                onClick = {
                    onSave(
                        CategoryEntity(
                            id = initial?.id ?: "custom_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            icon = icon.trim(),
                            color = colorHex,
                            type = type
                        )
                    )
                }
            ) {
                Text(t("Save").takeUnless { it == "Save" } ?: "Save", color = mp.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("categories.cancel").takeUnless { it == "categories.cancel" } ?: "Cancel")
            }
        }
    )
}
