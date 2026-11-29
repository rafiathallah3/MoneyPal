package com.anonymous.MoneyPal.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.anonymous.MoneyPal.data.DefaultCategories
import com.anonymous.MoneyPal.data.LocalizationManager
import com.anonymous.MoneyPal.data.local.BudgetEntity
import com.anonymous.MoneyPal.data.local.CategoryEntity
import com.anonymous.MoneyPal.data.local.TransactionEntity
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.domain.MoneyPalAnalytics
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.parseHexColor
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * Full-screen Add / Edit Transaction modal matching old MoneyPal's AddTransactionModal.tsx:
 * - Header: "Add Transaction" + circular grey × button
 * - Title input
 * - Amount box -> opens Calculator directly + live "Remaining Budget" below
 * - Type segmented buttons (Expense solid blue / Income outlined)
 * - Category picker button -> opens 2-column CategoryPicker modal
 * - Description (Optional) multiline box
 * - Subscription & Recurring card with Switch + interval & Forever/Times
 * - Image (Optional) using new Material AddPhotoAlternate icon + Take Photo / Pick from Gallery chooser
 * - Date full-width outlined box ("Thursday, November 26, 2026")
 * - Sticky bottom Cancel | Save footer (plus Delete when editing)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
    initialTransaction: TransactionEntity?,
    defaultDate: LocalDate = LocalDate.now(),
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    customCategories: List<CategoryEntity>,
    settings: UserSettings,
    pendingImageUri: String?,
    onClearPendingImage: () -> Unit,
    t: (String) -> String,
    onTakePhoto: () -> Unit,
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
    val mp = LocalMoneyPalColors.current
    val today = remember { LocalDate.now() }
    val isEditMode = initialTransaction != null

    fun tr(key: String, fallback: String): String = t(key).takeUnless { it == key } ?: fallback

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
        mutableStateOf(initialTransaction?.category ?: "")
    }
    var selectedDate by remember(initialTransaction, defaultDate) {
        mutableStateOf(
            runCatching {
                initialTransaction?.date?.take(10)?.let { LocalDate.parse(it) }
            }.getOrNull() ?: defaultDate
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
        mutableStateOf((initialTransaction?.recurrenceCount ?: 1).toString())
    }

    var showCalculator by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showPhotoChooser by remember { mutableStateOf(false) }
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
        DefaultCategories.getCategoriesByType(type, customCategories).sortedWith(
            compareBy<CategoryEntity> { it.name.equals("other", ignoreCase = true) }
        )
    }

    val selectedCategory = remember(selectedCategoryId, type, customCategories) {
        if (selectedCategoryId.isBlank()) null
        else DefaultCategories.getCategoryById(selectedCategoryId, type, customCategories)
    }

    // Live Remaining Budget calculation matching AddTransactionModal.tsx
    val remainingBudget: Double? = remember(type, amountText, selectedDate, transactions, budgets, initialTransaction) {
        if (type != "expense") return@remember null
        val inputAmt = amountText.replace(",", "").toDoubleOrNull() ?: return@remember null
        if (inputAmt <= 0.0) return@remember null
        val monthStr = "%04d-%02d".format(selectedDate.year, selectedDate.monthValue)
        val monthBudget = budgets.firstOrNull { !it.isDefault && it.monthKey == monthStr && it.categoryId == "all" }?.amount
            ?: budgets.firstOrNull { it.isDefault && it.categoryId == "all" }?.amount
            ?: 0.0
        if (monthBudget <= 0.0) return@remember null
        val spentThisMonth = transactions
            .filter { it.type == "expense" && it.date.startsWith(monthStr) }
            .sumOf { it.amount }
        var rem = monthBudget - spentThisMonth - inputAmt
        if (initialTransaction != null && initialTransaction.type == "expense") {
            rem += initialTransaction.amount
        }
        rem
    }

    val appLocale = remember(settings.languageCode) {
        LocalizationManager.localeForLanguage(settings.languageCode)
    }
    val fullDateFormatter = remember(appLocale) {
        DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", appLocale)
    }
    val bodyBg = if (mp.isDark) mp.bar.copy(alpha = 0.35f) else Color(0xFFF2F4F7)
    val fieldBorderColor = if (mp.isDark) mp.divider else Color(0xFFD0D7DE)
    val placeholderColor = if (mp.isDark) mp.textSecondary else Color(0xFF5A6577)

    BackHandler(enabled = !showCategoryPicker && !showCalculator && !showDatePicker && !showPhotoChooser && !showDeleteConfirm) {
        onDismiss()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(mp.card)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Header matching screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEditMode) {
                        tr("add_transaction.edit_title", "Edit Transaction")
                    } else {
                        tr("add_transaction.add_title", "Add Transaction")
                    },
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = mp.text
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF6C757D))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("general.close", "Close"),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(color = mp.divider.copy(alpha = 0.7f))

            // Scrollable form body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(bodyBg)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Title
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("add_transaction.title_label", "Title"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 50) title = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                tr("add_transaction.title_placeholder", "Enter title..."),
                                color = placeholderColor
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = mp.primary,
                            unfocusedBorderColor = fieldBorderColor,
                            focusedTextColor = mp.text,
                            unfocusedTextColor = mp.text,
                            focusedContainerColor = mp.card,
                            unfocusedContainerColor = mp.card
                        )
                    )
                }

                // 2. Amount (tappable box -> opens Calculator directly) + live Remaining Budget
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("add_transaction.amount_label", "Amount"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = mp.card,
                        border = BorderStroke(1.dp, fieldBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showCalculator = true
                                validationError = null
                            }
                    ) {
                        val parsed = amountText.replace(",", "").toDoubleOrNull()
                        Text(
                            text = if (parsed != null && parsed > 0.0) {
                                MoneyPalAnalytics.formatCurrency(parsed, settings.currencySymbol)
                            } else {
                                tr("add_transaction.amount_placeholder", "Tap to enter amount")
                            },
                            fontSize = 16.sp,
                            fontWeight = if (parsed != null && parsed > 0.0) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (parsed != null && parsed > 0.0) mp.text else mp.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 15.dp)
                        )
                    }
                    if (remainingBudget != null) {
                        val isOver = remainingBudget < 0.0
                        val remStr = (if (isOver) "-" else "") +
                            MoneyPalAnalytics.formatCurrency(abs(remainingBudget), settings.currencySymbol)
                        Text(
                            text = "${tr("add_transaction.remaining_budget", "Remaining Budget")}: $remStr",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isOver) mp.expense else mp.income
                        )
                    }
                }

                // 3. Type (Expense / Income solid-blue toggle matching screenshot)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("add_transaction.type_label", "Type"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val isExpense = type == "expense"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isExpense) mp.primary else mp.card,
                            border = BorderStroke(1.dp, if (isExpense) mp.primary else fieldBorderColor),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (type != "expense") {
                                        type = "expense"
                                        selectedCategoryId = ""
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tr("add_transaction.expense", "Expense"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isExpense) Color.White else mp.textSecondary
                                )
                            }
                        }

                        val isIncome = type == "income"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isIncome) mp.primary else mp.card,
                            border = BorderStroke(1.dp, if (isIncome) mp.primary else fieldBorderColor),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (type != "income") {
                                        type = "income"
                                        selectedCategoryId = ""
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tr("add_transaction.income", "Income"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isIncome) Color.White else mp.textSecondary
                                )
                            }
                        }
                    }
                }

                // 4. Category (picker box -> opens CategoryPickerDialog)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("add_transaction.category_label", "Category"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = mp.card,
                        border = BorderStroke(1.dp, fieldBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showCategoryPicker = true
                                validationError = null
                            }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedCategory != null) {
                                val catName = DefaultCategories.translateCategory(
                                    selectedCategory.id,
                                    settings.languageCode,
                                    customCategories
                                ).ifBlank { selectedCategory.name }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(selectedCategory.color)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(selectedCategory.icon, fontSize = 15.sp)
                                    }
                                    Text(
                                        text = catName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = mp.text
                                    )
                                }
                            } else {
                                Text(
                                    text = tr("add_transaction.category_placeholder", "Select a category"),
                                    fontSize = 15.sp,
                                    color = mp.textSecondary
                                )
                            }
                        }
                    }
                }

                // 5. Description (Optional)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("add_transaction.description_label", "Description (Optional)"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                        placeholder = {
                            Text(
                                tr("add_transaction.description_placeholder", "Add a description..."),
                                color = placeholderColor
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = mp.primary,
                            unfocusedBorderColor = fieldBorderColor,
                            focusedTextColor = mp.text,
                            unfocusedTextColor = mp.text,
                            focusedContainerColor = mp.card,
                            unfocusedContainerColor = mp.card
                        )
                    )
                }

                // 6. Subscription & Recurring
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr("add_transaction.recurring_section_title", "Subscription & Recurring"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = mp.card,
                        border = BorderStroke(1.dp, fieldBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr("add_transaction.recurring_label", "Recurring Transaction"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = mp.text
                                )
                                Switch(
                                    checked = isRecurring,
                                    onCheckedChange = { isRecurring = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = mp.primary,
                                        checkedTrackColor = mp.bar
                                    )
                                )
                            }

                            if (isRecurring) {
                                Text(
                                    text = tr("add_transaction.interval_label", "Repeat every"),
                                    fontSize = 13.sp,
                                    color = mp.textSecondary
                                )
                                val intervals = listOf(
                                    "daily" to tr("add_transaction.daily", "Daily"),
                                    "weekly" to tr("add_transaction.weekly", "Weekly"),
                                    "monthly" to tr("add_transaction.monthly", "Monthly"),
                                    "yearly" to tr("add_transaction.yearly", "Yearly"),
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    intervals.forEach { (key, label) ->
                                        val active = recurrenceInterval == key
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) mp.primary else mp.bar,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { recurrenceInterval = key }
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) Color.White else mp.text,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = tr("add_transaction.occurrences_label", "End"),
                                    fontSize = 13.sp,
                                    color = mp.textSecondary
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        "forever" to tr("add_transaction.forever", "Forever"),
                                        "count" to tr("add_transaction.times", "Times")
                                    ).forEach { (key, label) ->
                                        val active = recurrenceEndType == key
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) mp.primary else mp.bar,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { recurrenceEndType = key }
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) Color.White else mp.text,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                    if (recurrenceEndType == "count") {
                                        OutlinedTextField(
                                            value = recurrenceCountText,
                                            onValueChange = { v ->
                                                recurrenceCountText = v.filter { it.isDigit() }.take(3)
                                            },
                                            modifier = Modifier.width(86.dp),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = mp.primary,
                                                unfocusedBorderColor = fieldBorderColor,
                                                focusedTextColor = mp.text,
                                                unfocusedTextColor = mp.text,
                                                focusedContainerColor = mp.card,
                                                unfocusedContainerColor = mp.card
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                }

                // 7. Image (Optional) — keep new Material AddPhotoAlternate icon + Camera/Gallery chooser!
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("add_transaction.image_label", "Image (Optional)"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text
                    )
                    if (imageUri != null) {
                        val model: Any = if (imageUri!!.startsWith("/")) File(imageUri!!) else imageUri!!
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = model,
                                contentDescription = "Receipt",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(mp.bar),
                                contentScale = ContentScale.Crop
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { showPhotoChooser = true },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("add_transaction.add_photo", "Add Photo"))
                                }
                                TextButton(
                                    onClick = { imageUri = null },
                                    colors = ButtonDefaults.textButtonColors(contentColor = mp.expense)
                                ) {
                                    Text(tr("add_transaction.remove_image", "Remove Image"), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = mp.card,
                            border = BorderStroke(1.dp, fieldBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showPhotoChooser = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = mp.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr("add_transaction.add_photo", "Add Photo"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = mp.text
                                )
                            }
                        }
                    }
                }

                // 8. Date (full-width outlined box showing "Thursday, November 26, 2026")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("add_transaction.date_label", "Date"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = mp.card,
                        border = BorderStroke(1.dp, fieldBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showDatePicker = true }
                    ) {
                        Text(
                            text = selectedDate.format(fullDateFormatter),
                            fontSize = 15.sp,
                            color = mp.text,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        fontSize = 13.sp,
                        color = mp.expense,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Sticky Bottom Bar: Cancel | Save (plus Delete if editing)
            HorizontalDivider(color = mp.divider.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(mp.card)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEditMode && onDelete != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = mp.expense),
                        border = BorderStroke(1.dp, mp.expense.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = tr("categories.delete", "Delete"),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, fieldBorderColor)
                ) {
                    Text(
                        text = tr("add_transaction.cancel", "Cancel"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.textSecondary
                    )
                }

                Button(
                    onClick = {
                        val parsedAmount = amountText.replace(",", "").toDoubleOrNull()
                        if (parsedAmount == null || parsedAmount <= 0.0) {
                            validationError = tr("add_transaction.error_amount", "Please enter a valid amount")
                            return@Button
                        }
                        if (selectedCategoryId.isBlank()) {
                            validationError = tr("add_transaction.error_category", "Please select a category")
                            return@Button
                        }
                        val fallbackTitle = DefaultCategories.translateCategory(
                            selectedCategoryId,
                            settings.languageCode,
                            customCategories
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
                            }
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mp.primary)
                ) {
                    Text(
                        text = tr("add_transaction.save", "Save"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        if (showCategoryPicker) {
            CategoryPickerOverlay(
                categories = categoriesForType,
                selectedCategoryId = selectedCategoryId,
                languageCode = settings.languageCode,
                customCategories = customCategories,
                title = tr("category_picker.select_category", "Select Category"),
                onDismiss = { showCategoryPicker = false },
                onSelect = { cat ->
                    selectedCategoryId = cat.id
                    validationError = null
                    showCategoryPicker = false
                }
            )
        }
    }

    if (showCalculator) {
        CalculatorDialog(
            initialValue = amountText,
            currencySymbol = settings.currencySymbol,
            title = tr("add_transaction.amount_label", "Amount"),
            clearLabel = tr("calculator.clear", "Clear"),
            confirmLabel = tr("calculator.confirm", "Confirm"),
            onDismiss = { showCalculator = false },
            onConfirm = { result ->
                amountText = result
                validationError = null
                showCalculator = false
            }
        )
    }

    if (showPhotoChooser) {
        AlertDialog(
            onDismissRequest = { showPhotoChooser = false },
            title = {
                Text(
                    text = tr("add_transaction.upload_photo", "Upload Photo"),
                    fontWeight = FontWeight.Bold,
                    color = mp.primary
                )
            },
            text = {
                Text(
                    text = tr("add_transaction.choose_option", "Choose an option"),
                    color = mp.textSecondary
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            showPhotoChooser = false
                            onTakePhoto()
                        }
                    ) {
                        Text(tr("add_transaction.take_photo", "Take Photo"), fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            showPhotoChooser = false
                            onPickImage()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = mp.primary)
                    ) {
                        Text(tr("add_transaction.pick_from_gallery", "Pick from Gallery"), color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhotoChooser = false }) {
                    Text(tr("add_transaction.cancel", "Cancel"))
                }
            }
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
                    }
                ) {
                    Text(tr("add_transaction.save", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(tr("add_transaction.cancel", "Cancel"))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && initialTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr("categories.delete", "Delete")) },
            text = { Text(tr("categories.delete_message", "Delete this transaction?")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialTransaction.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(tr("categories.delete", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(tr("add_transaction.cancel", "Cancel"))
                }
            }
        )
    }
}

/**
 * 2-column animated Category Picker bottom sheet (~80% of screen height)
 * with dimmed scrim, drag-handle swipe-to-dismiss, and spring press-scale cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryPickerOverlay(
    categories: List<CategoryEntity>,
    selectedCategoryId: String,
    languageCode: String,
    customCategories: List<CategoryEntity>,
    title: String,
    onDismiss: () -> Unit,
    onSelect: (CategoryEntity) -> Unit
) {
    val mp = LocalMoneyPalColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetHeight = LocalConfiguration.current.screenHeightDp.dp * 0.80f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = mp.card,
        scrimColor = Color.Black.copy(alpha = 0.48f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(mp.divider)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(sheetHeight)
                .background(mp.backgroundBrush)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(mp.card.copy(alpha = 0.96f))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = mp.text
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF6C757D))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(color = mp.divider.copy(alpha = 0.7f))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(categories, key = { it.id }) { cat ->
                    val isSelected = cat.id == selectedCategoryId
                    val catColor = parseHexColor(cat.color)
                    val label = DefaultCategories.translateCategory(
                        cat.id,
                        languageCode,
                        customCategories
                    ).ifBlank { cat.name }
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val cardScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.95f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.55f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "catCardScale"
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) mp.bar else mp.card,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) mp.primary else mp.divider.copy(alpha = 0.6f)
                        ),
                        shadowElevation = if (isSelected) 4.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(cardScale)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelect(cat) }
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) {
                                        Brush.linearGradient(listOf(mp.bar, mp.card))
                                    } else {
                                        Brush.linearGradient(listOf(mp.card, mp.card))
                                    }
                                )
                                .padding(vertical = 18.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(catColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(cat.icon, fontSize = 24.sp)
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(mp.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) mp.primary else mp.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
