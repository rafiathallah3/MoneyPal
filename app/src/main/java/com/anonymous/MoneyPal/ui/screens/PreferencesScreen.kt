package com.anonymous.MoneyPal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.anonymous.MoneyPal.BuildConfig
import com.anonymous.MoneyPal.data.local.CURRENCIES
import com.anonymous.MoneyPal.data.local.LANGUAGES
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.ui.components.MoneyPalSideHeader
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors

/**
 * 1:1 port of MoneyPal's app/preferences.tsx + Theme selector:
 * - Theme (System / Light / Dark)
 * - Currency Symbol
 * - Translation (8 languages)
 * - Daily Reminder (Switch + Notification Time pill)
 * - Lock Screen (4-digit PIN setup + optional hint, PIN verify to disable)
 * - Privacy Policy (in-app modal)
 * - Footer: MoneyPal / Version v2.0.0 / Developed by Rafi
 */
@Composable
fun PreferencesScreen(
    settings: UserSettings,
    t: (String) -> String,
    onBack: () -> Unit,
    onThemeChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onReminderChange: (Boolean, Int, Int) -> Unit,
    onSetPin: (pin: String, hint: String) -> Unit,
    onClearPin: () -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var showThemeModal by remember { mutableStateOf(false) }
    var showCurrencyModal by remember { mutableStateOf(false) }
    var showLanguageModal by remember { mutableStateOf(false) }
    var showTimeModal by remember { mutableStateOf(false) }
    var showPrivacyModal by remember { mutableStateOf(false) }
    var pinModalMode by remember { mutableStateOf<String?>(null) } // "setup" or "verify"

    var editHour by remember(settings.reminderHour) { mutableIntStateOf(settings.reminderHour) }
    var editMinute by remember(settings.reminderMinute) { mutableIntStateOf(settings.reminderMinute) }

    fun tr(key: String, fallback: String): String = t(key).takeUnless { it == key } ?: fallback

    val lockScreenEnabled = settings.pin.length == 4
    val currentLangLabel = LANGUAGES.find { it.code == settings.languageCode }?.label ?: "English"
    val currentThemeLabel = when (settings.themeMode) {
        "dark" -> tr("preferences.theme_dark", "Dark")
        "light" -> tr("preferences.theme_light", "Light")
        else -> tr("preferences.theme_system", "System Default")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalSideHeader(
            title = tr("preferences.title", "Preferences"),
            icon = Icons.Rounded.Settings,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PreferenceRowCard(
                icon = Icons.Rounded.Palette,
                title = tr("preferences.theme", "Theme"),
                subtitle = tr("preferences.theme_sub", "Choose app appearance"),
                trailingValue = currentThemeLabel,
                onClick = { showThemeModal = true }
            )

            PreferenceRowCard(
                icon = Icons.Rounded.AttachMoney,
                title = tr("preferences.currency", "Currency Symbol"),
                subtitle = tr("preferences.currency_sub", "Choose your preferred currency"),
                trailingValue = settings.currencySymbol,
                onClick = { showCurrencyModal = true }
            )

            PreferenceRowCard(
                icon = Icons.Rounded.Language,
                title = tr("preferences.translation", "Translation"),
                subtitle = tr("preferences.translation_sub", "Choose your language"),
                trailingValue = currentLangLabel,
                onClick = { showLanguageModal = true }
            )

            // Daily Reminder Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = mp.card,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(mp.bar),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = mp.primary)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("preferences.notification", "Daily Reminder"),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mp.text
                            )
                            Text(
                                text = tr("preferences.notification_sub", "Get notified to track your expenses"),
                                fontSize = 13.sp,
                                color = mp.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.reminderEnabled,
                            onCheckedChange = { enabled ->
                                onReminderChange(enabled, settings.reminderHour, settings.reminderMinute)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = mp.primary,
                                checkedTrackColor = mp.bar
                            )
                        )
                    }
                    if (settings.reminderEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(mp.bar)
                                .clickable { showTimeModal = true }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${tr("preferences.notification_time", "Notification Time")}: %02d:%02d".format(settings.reminderHour, settings.reminderMinute),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mp.primary
                            )
                        }
                    }
                }
            }

            // Lock Screen Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = mp.card,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(mp.bar),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = mp.primary)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("preferences.lock_screen", "Lock Screen"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = mp.text
                        )
                        Text(
                            text = tr("preferences.lock_screen_sub", "Protect your app with a PIN"),
                            fontSize = 13.sp,
                            color = mp.textSecondary
                        )
                    }
                    Switch(
                        checked = lockScreenEnabled,
                        onCheckedChange = { enable ->
                            pinModalMode = if (enable) "setup" else "verify"
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = mp.primary,
                            checkedTrackColor = mp.bar
                        )
                    )
                }
            }

            // Privacy Policy Card
            PreferenceRowCard(
                icon = Icons.Rounded.Description,
                title = tr("preferences.privacy", "Privacy Policy"),
                subtitle = tr("preferences.privacy_sub", "Read our privacy terms"),
                trailingValue = "",
                onClick = { showPrivacyModal = true }
            )

            // Footer matching MoneyPal v1
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MoneyPal",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = mp.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${tr("general.version", "Version")} v${BuildConfig.VERSION_NAME.substringBefore("-")}",
                    fontSize = 14.sp,
                    color = mp.textSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tr("general.developed_by", "Developed by Rafi"),
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    color = mp.textSecondary
                )
            }
        }
    }

    if (showThemeModal) {
        AlertDialog(
            onDismissRequest = { showThemeModal = false },
            title = { Text(tr("preferences.theme", "Theme"), fontWeight = FontWeight.Bold, color = mp.primary) },
            text = {
                Column {
                    listOf(
                        "sistem" to tr("preferences.theme_system", "System Default"),
                        "light" to tr("preferences.theme_light", "Light"),
                        "dark" to tr("preferences.theme_dark", "Dark")
                    ).forEach { (key, label) ->
                        val selected = settings.themeMode == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onThemeChange(key)
                                    showThemeModal = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontSize = 16.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = mp.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeModal = false }) { Text(tr("general.close", "Close")) } }
        )
    }

    if (showCurrencyModal) {
        AlertDialog(
            onDismissRequest = { showCurrencyModal = false },
            title = { Text(tr("preferences.select_currency", "Select Currency"), fontWeight = FontWeight.Bold, color = mp.primary) },
            text = {
                Column {
                    CURRENCIES.forEach { cur ->
                        val selected = settings.currencySymbol == cur.symbol
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onCurrencyChange(cur.symbol)
                                    showCurrencyModal = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${cur.symbol}  ${cur.name}", fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = mp.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCurrencyModal = false }) { Text(tr("general.close", "Close")) } }
        )
    }

    if (showLanguageModal) {
        AlertDialog(
            onDismissRequest = { showLanguageModal = false },
            title = { Text(tr("preferences.select_language", "Select Language"), fontWeight = FontWeight.Bold, color = mp.primary) },
            text = {
                Column {
                    LANGUAGES.forEach { lang ->
                        val selected = settings.languageCode == lang.code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onLanguageChange(lang.code)
                                    showLanguageModal = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${lang.flag}  ${lang.label}", fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = mp.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguageModal = false }) { Text(tr("general.close", "Close")) } }
        )
    }

    if (showTimeModal) {
        AlertDialog(
            onDismissRequest = { showTimeModal = false },
            title = { Text(tr("preferences.reminder_time", "Reminder Time"), fontWeight = FontWeight.Bold, color = mp.primary) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedButton(onClick = { editHour = (editHour + 1) % 24 }) { Text("+") }
                        Text("%02d".format(editHour), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { editHour = (editHour + 23) % 24 }) { Text("-") }
                    }
                    Text(":", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedButton(onClick = { editMinute = (editMinute + 5) % 60 }) { Text("+") }
                        Text("%02d".format(editMinute), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { editMinute = (editMinute + 55) % 60 }) { Text("-") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onReminderChange(true, editHour, editMinute)
                    showTimeModal = false
                }) { Text(tr("Save", "Save"), color = mp.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showTimeModal = false }) { Text(tr("Cancel", "Cancel")) } }
        )
    }

    if (showPrivacyModal) {
        AlertDialog(
            onDismissRequest = { showPrivacyModal = false },
            title = {
                Text(
                    text = tr("preferences.privacy", "Privacy Policy"),
                    fontWeight = FontWeight.Bold,
                    color = mp.primary
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = tr(
                            "preferences.privacy_text",
                            "MoneyPal respects your privacy. All your financial records, categories, budgets, and receipt photos are stored locally on your device. Cloud backups are only uploaded to your own private Google Drive app data folder when you explicitly choose to back up. We do not collect, sell, or share your personal financial data."
                        ),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = mp.text
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyModal = false },
                    colors = ButtonDefaults.buttonColors(containerColor = mp.primary)
                ) {
                    Text(tr("general.close", "Close"), color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (pinModalMode != null) {
        PinSetupVerifyDialog(
            mode = pinModalMode!!,
            existingPin = settings.pin,
            t = t,
            onDismiss = { pinModalMode = null },
            onPinCreated = { newPin, hint ->
                onSetPin(newPin, hint)
                pinModalMode = null
            },
            onPinVerifiedToDisable = {
                onClearPin()
                pinModalMode = null
            }
        )
    }
}

@Composable
private fun PinSetupVerifyDialog(
    mode: String, // "setup" or "verify"
    existingPin: String,
    t: (String) -> String,
    onDismiss: () -> Unit,
    onPinCreated: (pin: String, hint: String) -> Unit,
    onPinVerifiedToDisable: () -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var currentPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }

    val isSetup = mode == "setup"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = mp.card,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSetup) {
                            t("preferences.setup_pin").takeUnless { it == "preferences.setup_pin" } ?: "Set Up PIN"
                        } else {
                            t("preferences.verify_pin").takeUnless { it == "preferences.verify_pin" } ?: "Verify PIN"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = mp.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = mp.textSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isSetup) {
                        t("preferences.setup_pin_desc").takeUnless { it == "preferences.setup_pin_desc" }
                            ?: "Enter a 4-digit PIN to lock your app"
                    } else {
                        t("preferences.verify_pin_desc").takeUnless { it == "preferences.verify_pin_desc" }
                            ?: "Enter your current PIN to disable lock screen"
                    },
                    fontSize = 14.sp,
                    color = mp.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 4 PIN boxes
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(4) { idx ->
                        val filled = currentPin.length > idx
                        val hasError = pinError.isNotEmpty()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                filled && hasError -> Color(0xFFE74C3C)
                                filled -> mp.primary
                                else -> mp.bar
                            },
                            border = BorderStroke(1.dp, if (hasError) Color(0xFFE74C3C) else mp.divider),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (filled) {
                                    Text(
                                        text = currentPin[idx].toString(),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                if (pinError.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = pinError,
                        fontSize = 13.sp,
                        color = Color(0xFFE74C3C),
                        fontWeight = FontWeight.Medium
                    )
                }

                if (isSetup) {
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = hint,
                        onValueChange = { if (it.length <= 30) hint = it },
                        label = {
                            Text(
                                t("welcome.pin_hint").takeUnless { it == "welcome.pin_hint" }
                                    ?: "PIN Hint (Optional)"
                            )
                        },
                        placeholder = {
                            Text(
                                t("welcome.pin_hint_placeholder").takeUnless { it == "welcome.pin_hint_placeholder" }
                                    ?: "e.g., Year of birth"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Compact 3x4 keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { key ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = mp.bar,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            when (key) {
                                                "C" -> {
                                                    currentPin = ""
                                                    pinError = ""
                                                }
                                                "⌫" -> {
                                                    currentPin = currentPin.dropLast(1)
                                                    pinError = ""
                                                }
                                                else -> {
                                                    if (currentPin.length < 4) {
                                                        val updated = currentPin + key
                                                        currentPin = updated
                                                        pinError = ""
                                                        if (updated.length == 4) {
                                                            if (isSetup) {
                                                                onPinCreated(updated, hint)
                                                            } else {
                                                                if (updated == existingPin) {
                                                                    onPinVerifiedToDisable()
                                                                } else {
                                                                    pinError = t("lockscreen.incorrect_pin").takeUnless { it == "lockscreen.incorrect_pin" }
                                                                        ?: "Incorrect PIN. Try again."
                                                                    currentPin = ""
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            fontSize = if (key == "C" || key == "⌫") 17.sp else 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (key == "C" || key == "⌫") mp.textSecondary else mp.text
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingValue: String,
    onClick: () -> Unit
) {
    val mp = LocalMoneyPalColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = mp.card,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(mp.bar),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = mp.primary)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = mp.text)
                Text(text = subtitle, fontSize = 13.sp, color = mp.textSecondary)
            }
            if (trailingValue.isNotEmpty()) {
                Text(
                    text = trailingValue,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = mp.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = mp.textSecondary.copy(alpha = 0.5f)
            )
        }
    }
}
