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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
 * Exact port of MoneyPal's app/(tabs)/categories.tsx:
 * - #007bff HeaderAplikasi ("Manage Categories")
 * - White rounded cards for Default Expense Categories, Default Income Categories, and Custom Categories
 * - Custom categories display green/red type badge + blue Edit & red Delete buttons
 * - Add/Edit Category dialog with Name, Emoji icon, Expense/Income toggle, and 36-color 3-row palette.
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
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalMainHeader(
            subtitle = t("categories.manage_categories").ifBlank { "Manage Categories" },
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Custom Categories Card (shown at top if any exist)
            if (customCategories.isNotEmpty()) {
                item {
                    CategorySectionCard(
                        title = t("categories.custom_categories").ifBlank { "Custom Categories" },
                        categories = customCategories,
                        editable = true,
                        languageCode = settings.languageCode,
                        customCategories = customCategories,
                        t = t,
                        onEdit = { editingCategory = it },
                        onDelete = { pendingDelete = it }
                    )
                }
            }

            // Default Expense Categories Card
            item {
                CategorySectionCard(
                    title = t("categories.default_expense_categories").ifBlank { "Default Expense Categories" },
                    categories = DefaultCategories.expenseCategories,
                    editable = false,
                    languageCode = settings.languageCode,
                    customCategories = customCategories,
                    t = t
                )
            }

            // Default Income Categories Card
            item {
                CategorySectionCard(
                    title = t("categories.default_income_categories").ifBlank { "Default Income Categories" },
                    categories = DefaultCategories.incomeCategories,
                    editable = false,
                    languageCode = settings.languageCode,
                    customCategories = customCategories,
                    t = t
                )
            }
        }
    }

    if (showAddDialogExternal || editingCategory != null) {
        CategoryEditDialog(
            initial = editingCategory,
            t = t,
            onDismiss = {
                editingCategory = null
                onDismissAddDialogExternal()
            },
            onSave = { saved ->
                onSaveCategory(saved)
                editingCategory = null
                onDismissAddDialogExternal()
            }
        )
    }

    pendingDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(t("categories.delete_title").ifBlank { "Delete Category" }) },
            text = { Text(t("categories.delete_message").ifBlank { "Delete \"${cat.name}\"?" }) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCategory(cat.id)
                    pendingDelete = null
                }) {
                    Text(t("categories.delete").ifBlank { "Delete" }, color = mp.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(t("categories.cancel").ifBlank { "Cancel" })
                }
            }
        )
    }
}

@Composable
private fun CategorySectionCard(
    title: String,
    categories: List<CategoryEntity>,
    editable: Boolean,
    languageCode: String,
    customCategories: List<CategoryEntity>,
    t: (String) -> String,
    onEdit: (CategoryEntity) -> Unit = {},
    onDelete: (CategoryEntity) -> Unit = {}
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
                val displayName = if (editable) cat.name
                else DefaultCategories.translateCategory(cat.id, languageCode, customCategories)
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
                    if (editable) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (cat.type == "income") mp.income else mp.expense)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (cat.type == "income") t("income").ifBlank { "Income" }
                                else t("expenses").ifBlank { "Expense" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        IconButton(onClick = { onEdit(cat) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = mp.primary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDelete(cat) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = mp.expense, modifier = Modifier.size(20.dp))
                        }
                    }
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
                text = if (initial != null) t("categories.edit_category").ifBlank { "Edit Category" }
                else t("categories.add_category").ifBlank { "Add Category" },
                fontWeight = FontWeight.Bold,
                color = mp.primary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 35) name = it },
                    label = { Text(t("categories.name_placeholder").ifBlank { "Category Name" }) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = icon,
                    onValueChange = { icon = it },
                    label = { Text(t("categories.icon_placeholder").ifBlank { "Emoji Icon (e.g. ☕)" }) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("expense" to "Expense", "income" to "Income").forEach { (key, label) ->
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
                Text(t("Save").ifBlank { "Save" }, color = mp.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Cancel").ifBlank { "Cancel" }) }
        }
    )
}
