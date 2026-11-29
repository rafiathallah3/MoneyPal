package com.anonymous.MoneyPal.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.data.local.CURRENCIES
import com.anonymous.MoneyPal.data.local.LANGUAGES
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.RestoreBlue

/**
 * Exact port of MoneyPal's app/welcome.tsx (3 steps: Language -> Currency -> Daily Reminders;
 * PIN step omitted per user request). Includes "Restore from Backup" shortcut on Step 1.
 */
@Composable
fun WelcomeScreen(
    settings: UserSettings,
    t: (String) -> String,
    onSelectLanguage: (String) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onSaveReminder: (Boolean, Int, Int) -> Unit,
    onOpenRestore: () -> Unit,
    onFinish: () -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var currentStep by remember { mutableIntStateOf(0) }
    var reminderHour by remember { mutableIntStateOf(settings.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(settings.reminderMinute) }
    var showTimeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        // Header + progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (currentStep > 0) {
                    IconButton(onClick = { currentStep-- }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = RestoreBlue
                        )
                    }
                }
            }
            val stepTemplate = t("welcome.step").takeUnless { it == "welcome.step" } ?: "Step {{step}} of {{total}}"
            Text(
                text = stepTemplate
                    .replace("{{step}}", "${currentStep + 1}")
                    .replace("{{total}}", "3"),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = mp.textSecondary,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                TextButton(onClick = onFinish) {
                    Text(
                        text = t("welcome.skip").ifBlank { "Skip" },
                        color = RestoreBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFFDEE2E6))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((currentStep + 1) / 3f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(RestoreBlue)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        AnimatedContent(
            targetState = currentStep,
            modifier = Modifier.weight(1f),
            label = "welcomeStep"
        ) { step ->
            when (step) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = t("welcome.select_language").ifBlank { "Select Language" },
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = RestoreBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = t("welcome.select_language_desc").ifBlank { "Choose your preferred language for the app." },
                            fontSize = 15.sp,
                            color = mp.textSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(LANGUAGES, key = { it.code }) { lang ->
                                val selected = settings.languageCode == lang.code
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) Color(0xFFF1F9FF) else mp.card)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) RestoreBlue else mp.divider,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onSelectLanguage(lang.code) }
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${lang.flag}  ${lang.label}",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color(0xFF2D3436) else mp.text
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = RestoreBlue,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = onOpenRestore,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = RestoreBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = t("welcome.restore_data").ifBlank { "Restore from Backup" },
                                color = RestoreBlue,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = t("welcome.select_currency").ifBlank { "Select Currency" },
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = RestoreBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = t("welcome.select_currency_desc").ifBlank { "Choose the currency you use for transactions." },
                            fontSize = 15.sp,
                            color = mp.textSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(CURRENCIES, key = { it.symbol }) { cur ->
                                val selected = settings.currencySymbol == cur.symbol
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) Color(0xFFF1F9FF) else mp.card)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) RestoreBlue else mp.divider,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onSelectCurrency(cur.symbol) }
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${cur.symbol}   ${cur.name}",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color(0xFF2D3436) else mp.text
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = RestoreBlue,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = mp.card,
                            shadowElevation = 5.dp,
                            modifier = Modifier.size(84.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = RestoreBlue,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = t("welcome.notifications").ifBlank { "Daily Reminders" },
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = RestoreBlue
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = t("welcome.notifications_desc").ifBlank {
                                "Stay on track! Enable daily reminders to record your expenses every day."
                            },
                            fontSize = 15.sp,
                            color = mp.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF1F9FF))
                                .border(1.dp, RestoreBlue, RoundedCornerShape(12.dp))
                                .clickable { showTimeDialog = true }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = null,
                                tint = RestoreBlue,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "%02d:%02d".format(reminderHour, reminderMinute),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = RestoreBlue
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = {
                                onSaveReminder(true, reminderHour, reminderMinute)
                                onFinish()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RestoreBlue),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Text(
                                text = t("welcome.enable_notifications").ifBlank { "Enable Notifications" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                onSaveReminder(false, reminderHour, reminderMinute)
                                onFinish()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = t("welcome.skip").ifBlank { "Skip" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mp.textSecondary
                            )
                        }
                    }
                }
            }
        }

        if (currentStep < 2) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { currentStep++ },
                colors = ButtonDefaults.buttonColors(containerColor = RestoreBlue),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = t("welcome.next").ifBlank { "Next" },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color.White
                )
            }
        }
    }

    if (showTimeDialog) {
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            title = { Text(t("preferences.reminder_time").takeUnless { it == "preferences.reminder_time" } ?: "Reminder Time") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedButton(onClick = { reminderHour = (reminderHour + 1) % 24 }) { Text("+") }
                        Text("%02d".format(reminderHour), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { reminderHour = (reminderHour + 23) % 24 }) { Text("-") }
                    }
                    Text(":", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedButton(onClick = { reminderMinute = (reminderMinute + 5) % 60 }) { Text("+") }
                        Text("%02d".format(reminderMinute), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { reminderMinute = (reminderMinute + 55) % 60 }) { Text("-") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimeDialog = false }) {
                    Text(t("general.ok").takeUnless { it == "general.ok" } ?: "OK")
                }
            }
        )
    }
}
