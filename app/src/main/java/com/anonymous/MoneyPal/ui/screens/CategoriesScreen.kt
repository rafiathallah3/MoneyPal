package com.anonymous.MoneyPal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.anonymous.MoneyPal.ui.theme.COLOR_PALETTE
import com.anonymous.MoneyPal.ui.theme.parseHexColor

private val QUICK_EMOJIS = listOf(
    "☕", "🍕", "🎮", "✈️", "🐾", "🏋️", "🎵", "📱", "⛽", "🧾", "💎", "🎓",
)

@Composable
fun CategoriesScreen(
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    openAddDialogSignal: Int,
    onConsumeAddDialogSignal: () -> Unit,
    t: (String) -> String,
    onSaveCategory: (existing: CategoryEntity?, name: String, icon: String, colorHex: String, type: String) -> Unit,
    onDeleteCategory: (String) -> Unit,
) {
    var selectedType by remember { mutableStateOf("expense") }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    LaunchedEffect(openAddDialogSignal) {
        if (openAddDialogSignal > 0) {
            editingCategory = null
            showEditorDialog = true
            onConsumeAddDialogSignal()
        }
    }

    val defaultCats = remember(selectedType) {
        if (selectedType == "income") DefaultCategories.incomeCategories
        else DefaultCategories.expenseCategories
    }
    val customCatsForType = remember(customCategories, selectedType) {
        customCategories.filter { it.type == selectedType }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Expense / Income tab toggle
        item(key = "type_tabs") {
            val types = listOf(
                "expense" to t("add_transaction.expense"),
                "income" to t("add_transaction.income"),
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                types.forEachIndexed { index, (typeKey, label) ->
                    SegmentedButton(
                        selected = selectedType == typeKey,
                        onClick = { selectedType = typeKey },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = types.size),
                    ) {
                        Text(label)
                    }
                }
            }
        }

        // Custom Categories header + Add button
        item(key = "custom_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = t("categories.custom_categories"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                FilledTonalButton(
                    onClick = {
                        editingCategory = null
                        showEditorDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(t("categories.add_category"))
                }
            }
        }

        if (customCatsForType.isEmpty()) {
            item(key = "no_custom") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = t("categories.no_custom_categories"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(customCatsForType, key = { it.id }) { cat ->
                CategoryListItem(
                    icon = cat.icon,
                    name = cat.name,
                    colorHex = cat.color,
                    isCustom = true,
                    onEdit = {
                        editingCategory = cat
                        showEditorDialog = true
                    },
                    onDelete = { deletingCategory = cat },
                )
            }
        }

        // Built-in Categories header
        item(key = "default_header") {
            Text(
                text = if (selectedType == "income") {
                    t("categories.default_income_categories")
                } else {
                    t("categories.default_expense_categories")
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp),
            )
        }

        items(defaultCats, key = { it.id }) { cat ->
            val translated = DefaultCategories.translateCategory(
                cat.id,
                settings.languageCode,
                customCategories,
            ).ifBlank { cat.name }
            CategoryListItem(
                icon = cat.icon,
                name = translated,
                colorHex = cat.color,
                isCustom = false,
                onEdit = null,
                onDelete = null,
            )
        }
    }

    if (showEditorDialog) {
        CategoryEditorDialog(
            existing = editingCategory,
            type = editingCategory?.type ?: selectedType,
            t = t,
            onDismiss = { showEditorDialog = false },
            onSave = { name, icon, colorHex ->
                onSaveCategory(
                    editingCategory,
                    name,
                    icon,
                    colorHex,
                    editingCategory?.type ?: selectedType,
                )
                showEditorDialog = false
            },
        )
    }

    deletingCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text(t("categories.delete_title")) },
            text = { Text("${t("categories.delete_message")} (${cat.icon} ${cat.name})") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(cat.id)
                        deletingCategory = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(t("categories.delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) {
                    Text(t("categories.cancel"))
                }
            },
        )
    }
}

@Composable
private fun CategoryListItem(
    icon: String,
    name: String,
    colorHex: String,
    isCustom: Boolean,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val badgeColor = remember(colorHex) { parseHexColor(colorHex) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = icon, fontSize = 20.sp)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
            )

            if (isCustom && onEdit != null && onDelete != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    existing: CategoryEntity?,
    type: String,
    t: (String) -> String,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, colorHex: String) -> Unit,
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var icon by remember(existing) { mutableStateOf(existing?.icon ?: "🏷️") }
    var selectedColor by remember(existing) {
        mutableStateOf(existing?.color ?: COLOR_PALETTE.first())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing != null) {
                    t("categories.edit_category")
                } else {
                    t("categories.add_category")
                },
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Live preview
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val previewColor = parseHexColor(selectedColor)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(previewColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = icon.ifBlank { "🏷️" }, fontSize = 24.sp)
                    }
                    Column {
                        Text(
                            text = name.ifBlank { t("categories.name_placeholder") },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (type == "income") t("add_transaction.income") else t("add_transaction.expense"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("categories.name_placeholder")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )

                OutlinedTextField(
                    value = icon,
                    onValueChange = {
                        icon = it.take(4)
                        errorText = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("categories.icon_placeholder")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )

                // Quick emoji suggestions
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QUICK_EMOJIS.forEach { emoji ->
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { icon = emoji },
                            shape = RoundedCornerShape(10.dp),
                            color = if (icon == emoji) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                // 36-color palette picker
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    COLOR_PALETTE.forEach { hex ->
                        val isSelected = selectedColor.equals(hex, ignoreCase = true)
                        val swatchColor = parseHexColor(hex)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 2.5.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedIcon = icon.trim()
                    when {
                        trimmedName.isEmpty() || trimmedIcon.isEmpty() -> {
                            errorText = t("categories.error_name_icon")
                        }
                        trimmedName.length > 35 -> {
                            errorText = t("categories.error_name_length")
                        }
                        else -> onSave(trimmedName, trimmedIcon, selectedColor)
                    }
                },
            ) {
                Text(t("Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("categories.cancel"))
            }
        },
    )
}
