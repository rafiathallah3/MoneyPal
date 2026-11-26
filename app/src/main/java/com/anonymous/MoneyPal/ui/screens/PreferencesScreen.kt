package com.anonymous.MoneyPal.ui.screens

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
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.local.CURRENCIES
import com.anonymous.MoneyPal.data.local.LANGUAGES
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.ui.components.MoneyPalSideHeader
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors

/**
 * Exact port of MoneyPal's app/preferences.tsx:
 * - Side header over gradient background
 * - Clean white 16dp cards with 44dp #e3f2fd circular icon badges + chevron / Switch
 * - Modal pickers for Theme, Currency (7), Language (8 with flags), and Daily Reminder time.
 */
@Composable
fun PreferencesScreen(
    settings: UserSettings,
    t: (String) -> String,
    onBack: () -> Unit,
    onThemeChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onReminderChange: (Boolean, Int, Int) -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var showThemeModal by remember { mutableStateOf(false) }
    var showCurrencyModal by remember { mutableStateOf(false) }
    var showLanguageModal by remember { mutableStateOf(false) }
    var showTimeModal by remember { mutableStateOf(false) }
    var editHour by remember(settings.reminderHour) { mutableIntStateOf(settings.reminderHour) }
    var editMinute by remember(settings.reminderMinute) { mutableIntStateOf(settings.reminderMinute) }

    val currentLangLabel = LANGUAGES.find { it.code == settings.languageCode }?.label ?: "English"
    val currentThemeLabel = when (settings.themeMode) {
        "dark" -> "Dark"
        "light" -> "Light"
        else -> "System"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalSideHeader(
            title = t("preferences.title").ifBlank { "Preferences" },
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
                title = "Theme",
                subtitle = "Choose app appearance",
                trailingValue = currentThemeLabel,
                onClick = { showThemeModal = true }
            )

            PreferenceRowCard(
                icon = Icons.Rounded.AttachMoney,
                title = t("preferences.currency").ifBlank { "Currency" },
                subtitle = t("preferences.currency_sub").ifBlank { "Choose your currency" },
                trailingValue = settings.currencySymbol,
                onClick = { showCurrencyModal = true }
            )

            PreferenceRowCard(
                icon = Icons.Rounded.Language,
                title = t("preferences.translation").ifBlank { "Language" },
                subtitle = t("preferences.translation_sub").ifBlank { "Select app language" },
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
                                text = t("preferences.notification").ifBlank { "Daily Reminder" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mp.text
                            )
                            Text(
                                text = t("preferences.notification_sub").ifBlank { "Remind to track daily expenses" },
                                fontSize = 13.sp,
                                color = mp.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.reminderEnabled,
                            onCheckedChange = { enabled ->
                                onReminderChange(enabled, settings.reminderHour, settings.reminderMinute)
                            }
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
                                text = "Notification Time: %02d:%02d".format(settings.reminderHour, settings.reminderMinute),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mp.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showThemeModal) {
        AlertDialog(
            onDismissRequest = { showThemeModal = false },
            title = { Text("Theme", fontWeight = FontWeight.Bold, color = mp.primary) },
            text = {
                Column {
                    listOf("sistem" to "System Default", "light" to "Light", "dark" to "Dark").forEach { (key, label) ->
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
            confirmButton = { TextButton(onClick = { showThemeModal = false }) { Text("Close") } }
        )
    }

    if (showCurrencyModal) {
        AlertDialog(
            onDismissRequest = { showCurrencyModal = false },
            title = { Text(t("preferences.select_currency").ifBlank { "Select Currency" }, fontWeight = FontWeight.Bold, color = mp.primary) },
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
            confirmButton = { TextButton(onClick = { showCurrencyModal = false }) { Text("Close") } }
        )
    }

    if (showLanguageModal) {
        AlertDialog(
            onDismissRequest = { showLanguageModal = false },
            title = { Text(t("preferences.translation").ifBlank { "Select Language" }, fontWeight = FontWeight.Bold, color = mp.primary) },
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
            confirmButton = { TextButton(onClick = { showLanguageModal = false }) { Text("Close") } }
        )
    }

    if (showTimeModal) {
        AlertDialog(
            onDismissRequest = { showTimeModal = false },
            title = { Text("Reminder Time", fontWeight = FontWeight.Bold, color = mp.primary) },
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
                }) { Text("Save", color = mp.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showTimeModal = false }) { Text("Cancel") } }
        )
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
        shape = RoundedCornerShape(16.dp),
        color = mp.card,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
            Text(
                text = trailingValue,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = mp.primary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = mp.textSecondary.copy(alpha = 0.5f)
            )
        }
    }
}
