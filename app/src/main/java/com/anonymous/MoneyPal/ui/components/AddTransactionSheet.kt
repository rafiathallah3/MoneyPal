package com.anonymous.MoneyPal.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.parseHexColor
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
    initialTransaction: TransactionEntity?,
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    pendingImageUri: String?,
    onClearPendingImage: () -> Unit,
    t: (String) -> String,
    onPickImage: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        type: String,
        date: String,
        description: String?,
        categoryId: String,
        imageUri: String?,
        isRecurring: Boolean,
        recurrenceInterval: String?,
        recurrenceEndType: String?,
        recurrenceCount: Int?,
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extendedColors = LocalMoneyPalColors.current
    val today = remember { LocalDate.now() }
    val yesterday = remember { today.minusDays(1) }

    var type by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.type ?: "expense")
    }
    var amountText by remember(initialTransaction) {
        mutableStateOf(
            initialTransaction?.amount?.let { amt ->
                if (amt == amt.toLong().toDouble()) amt.toLong().toString()
                else String.format(Locale.US, "%.2f", amt)
            } ?: ""
        )
    }
    var title by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.title ?: "")
    }
    var description by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.description ?: "")
    }
    var selectedCategoryId by remember(initialTransaction) {
        mutableStateOf(
            initialTransaction?.category
                ?: DefaultCategories.getCategoriesByType(initialTransaction?.type ?: "expense", customCategories)
                    .firstOrNull()?.id.orEmpty()
        )
    }
    var selectedDate by remember(initialTransaction) {
        mutableStateOf(
            runCatching {
                initialTransaction?.date?.take(10)?.let { LocalDate.parse(it) }
            }.getOrNull() ?: today
        )
    }
    var imageUri by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.imageUri)
    }
    var isRecurring by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.isRecurring ?: false)
    }
    var recurrenceInterval by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.recurrenceInterval ?: "monthly")
    }
    var recurrenceEndType by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.recurrenceEndType ?: "forever")
    }
    var recurrenceCountText by remember(initialTransaction) {
        mutableStateOf((initialTransaction?.recurrenceCount ?: 12).toString())
    }

    var showCalculator by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingImageUri) {
        if (!pendingImageUri.isNullOrBlank()) {
            imageUri = pendingImageUri
            onClearPendingImage()
        }
    }

    val categoriesForType = remember(type, customCategories) {
        DefaultCategories.getCategoriesByType(type, customCategories)
    }

    LaunchedEffect(type, categoriesForType) {
        if (categoriesForType.none { it.id == selectedCategoryId }) {
            selectedCategoryId = categoriesForType.firstOrNull()?.id.orEmpty()
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (initialTransaction != null) {
                        t("add_transaction.edit_title")
                    } else {
                        t("add_transaction.add_title")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = t("general.close"))
                }
            }

            // Expense / Income segmented toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val isExpense = type == "expense"
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { type = "expense" },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isExpense) extendedColors.expense.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isExpense) 1.5.dp else 1.dp,
                        color = if (isExpense) extendedColors.expense
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("add_transaction.expense"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isExpense) extendedColors.expense
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val isIncome = type == "income"
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { type = "income" },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isIncome) extendedColors.income.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isIncome) 1.5.dp else 1.dp,
                        color = if (isIncome) extendedColors.income
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("add_transaction.income"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isIncome) extendedColors.income
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Amount card (direct input + CalculatorDialog button)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1) {
                                amountText = filtered
                                validationError = null
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text(t("add_transaction.amount_label")) },
                        placeholder = { Text(t("add_transaction.amount_placeholder")) },
                        prefix = {
                            Text(
                                text = "${settings.currencySymbol} ",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showCalculator = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = "Calculator",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // Category picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = t("add_transaction.category_label"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categoriesForType.forEach { cat ->
                        val selected = cat.id == selectedCategoryId
                        val catColor = parseHexColor(cat.color)
                        val label = DefaultCategories.translateCategory(
                            cat.id,
                            settings.languageCode,
                            customCategories,
                        ).ifBlank { cat.name }

                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedCategoryId = cat.id
                                validationError = null
                            },
                            label = {
                                Text(
                                    text = "${cat.icon} $label",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = catColor.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = catColor,
                                selectedBorderWidth = 1.5.dp,
                            ),
                        )
                    }
                }
            }

            // Title & Description
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(t("add_transaction.title_label")) },
                placeholder = { Text(t("add_transaction.title_placeholder")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(t("add_transaction.description_label")) },
                placeholder = { Text(t("add_transaction.description_placeholder")) },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
            )

            // Date selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = t("add_transaction.date_label"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = selectedDate == today,
                        onClick = { selectedDate = today },
                        label = { Text("Today") },
                    )
                    FilterChip(
                        selected = selectedDate == yesterday,
                        onClick = { selectedDate = yesterday },
                        label = { Text("Yesterday") },
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedDate.format(dateFormatter),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            // Receipt image attachment
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = t("add_transaction.image_label"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (imageUri != null) {
                    val model: Any = if (imageUri!!.startsWith("/")) File(imageUri!!) else imageUri!!
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = model,
                            contentDescription = "Receipt",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow),
                            contentScale = ContentScale.Crop,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onPickImage,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(t("add_transaction.add_photo"))
                            }
                            TextButton(
                                onClick = { imageUri = null },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                            ) {
                                Text(t("add_transaction.remove_image"))
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onPickImage,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(t("add_transaction.add_photo"))
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Recurring transaction section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = t("add_transaction.recurring_label"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Switch(
                        checked = isRecurring,
                        onCheckedChange = { isRecurring = it },
                    )
                }

                if (isRecurring) {
                    Text(
                        text = t("add_transaction.interval_label"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val intervals = listOf(
                        "daily" to t("add_transaction.daily"),
                        "weekly" to t("add_transaction.weekly"),
                        "monthly" to t("add_transaction.monthly"),
                        "yearly" to t("add_transaction.yearly"),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        intervals.forEach { (key, label) ->
                            FilterChip(
                                selected = recurrenceInterval == key,
                                onClick = { recurrenceInterval = key },
                                label = { Text(label) },
                            )
                        }
                    }

                    Text(
                        text = t("add_transaction.occurrences_label"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = recurrenceEndType == "forever",
                            onClick = { recurrenceEndType = "forever" },
                            label = { Text(t("add_transaction.forever")) },
                        )
                        FilterChip(
                            selected = recurrenceEndType == "count",
                            onClick = { recurrenceEndType = "count" },
                            label = { Text(t("add_transaction.times")) },
                        )
                        if (recurrenceEndType == "count") {
                            OutlinedTextField(
                                value = recurrenceCountText,
                                onValueChange = { v ->
                                    recurrenceCountText = v.filter { it.isDigit() }.take(3)
                                },
                                modifier = Modifier.width(100.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Save & Delete buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (initialTransaction != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = t("categories.delete"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Button(
                    onClick = {
                        val parsedAmount = amountText.replace(",", "").toDoubleOrNull()
                        if (parsedAmount == null || parsedAmount <= 0.0) {
                            validationError = t("add_transaction.error_amount")
                            return@Button
                        }
                        if (selectedCategoryId.isBlank()) {
                            validationError = t("add_transaction.error_category")
                            return@Button
                        }
                        val fallbackTitle = DefaultCategories.translateCategory(
                            selectedCategoryId,
                            settings.languageCode,
                            customCategories,
                        )
                        onSave(
                            title.ifBlank { fallbackTitle },
                            parsedAmount,
                            type,
                            selectedDate.toString(),
                            description.ifBlank { null },
                            selectedCategoryId,
                            imageUri,
                            isRecurring,
                            if (isRecurring) recurrenceInterval else null,
                            if (isRecurring) recurrenceEndType else null,
                            if (isRecurring && recurrenceEndType == "count") {
                                recurrenceCountText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            } else {
                                null
                            },
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = t("add_transaction.save"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showCalculator) {
        CalculatorDialog(
            initialValue = amountText,
            currencySymbol = settings.currencySymbol,
            title = t("add_transaction.amount_label"),
            onDismiss = { showCalculator = false },
            onConfirm = { result ->
                amountText = result
                validationError = null
                showCalculator = false
            },
        )
    }

    if (showDatePicker) {
        val initialMillis = remember(selectedDate) {
            selectedDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(t("Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(t("Cancel"))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && initialTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(t("categories.delete")) },
            text = { Text(t("categories.delete_message")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialTransaction.id)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(t("categories.delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(t("Cancel"))
                }
            },
        )
    }
}
