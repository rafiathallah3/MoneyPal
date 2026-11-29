package com.anonymous.MoneyPal.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.anonymous.MoneyPal.data.LocalizationManager
import com.anonymous.MoneyPal.data.local.UserSettings
import com.anonymous.MoneyPal.ui.components.MoneyPalSideHeader
import com.anonymous.MoneyPal.ui.theme.BackupGreen
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.RestoreBlue
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Exact port of MoneyPal's app/backup.tsx & app/restore.tsx aesthetic:
 * - Centered white 22dp rounded card with #e3f2fd border
 * - 70dp circular icon badge (#e3fcec green for Backup, #e3f0fc blue for Restore)
 * - #00b894 green Backup pill buttons & #0984e3 blue Restore pill buttons
 * - Integrates Google Drive Cloud Sync alongside MoneyPal v1 Local JSON Backup/Restore.
 */
@Composable
fun BackupRestoreScreen(
    settings: UserSettings,
    isSyncing: Boolean,
    pendingRestoreSummary: String?,
    initialTab: Int = 0,
    t: (String) -> String,
    onBack: () -> Unit,
    onBackupToDrive: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onExportLocalJson: () -> Unit,
    onPickLocalJsonForRestore: () -> Unit,
    onConfirmPendingRestore: () -> Unit,
    onDismissPendingRestore: () -> Unit
) {
    val mp = LocalMoneyPalColors.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    val appLocale = remember(settings.languageCode) {
        LocalizationManager.localeForLanguage(settings.languageCode)
    }
    val notSyncedLabel = t("backup.not_synced_yet").takeUnless { it == "backup.not_synced_yet" } ?: "Not synced yet"
    val lastSyncText = remember(settings.lastDriveSyncMillis, appLocale, notSyncedLabel) {
        if (settings.lastDriveSyncMillis <= 0L) notSyncedLabel
        else Instant.ofEpochMilli(settings.lastDriveSyncMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM dd, yyyy • HH:mm", appLocale))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(mp.backgroundBrush)
    ) {
        MoneyPalSideHeader(
            title = if (activeTab == 0) t("backup.backup_data").ifBlank { "Backup Data" }
            else t("restore.restore_data").ifBlank { "Restore Data" },
            icon = if (activeTab == 0) Icons.Rounded.CloudUpload else Icons.Rounded.CloudDownload,
            onBack = onBack
        )

        // Clean Backup / Restore pill switcher
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = mp.card,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0 to (t("drawer.backup").ifBlank { "Backup" } to BackupGreen),
                    1 to (t("drawer.restore").ifBlank { "Restore" } to RestoreBlue)
                ).forEach { (idx, pair) ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) pair.second else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pair.first,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else mp.textSecondary
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (activeTab == 0) {
                // Backup Card (matches backup.tsx)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = mp.card,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, mp.bar, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE3FCEC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = BackupGreen,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = t("backup.backup_your_data").ifBlank { "Backup Your Data" },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = mp.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = t("backup.backup_desc").ifBlank {
                                "Save all transactions, custom categories, budgets, and receipt photos to Google Drive or a local MoneyPal v1 JSON file."
                            },
                            fontSize = 14.sp,
                            color = mp.textSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(mp.bar.copy(alpha = 0.6f))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${t("backup.last_drive_sync").takeUnless { it == "backup.last_drive_sync" } ?: "Last Drive Sync"}: $lastSyncText",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = mp.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))

                        if (isSyncing) {
                            CircularProgressIndicator(color = BackupGreen)
                        } else {
                            Button(
                                onClick = onBackupToDrive,
                                colors = ButtonDefaults.buttonColors(containerColor = BackupGreen),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = t("backup.backup_to_drive").takeUnless { it == "backup.backup_to_drive" } ?: "Backup to Google Drive",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onExportLocalJson,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, tint = BackupGreen)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = t("backup.backup_now").ifBlank { "Save Local JSON Backup" },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BackupGreen
                                )
                            }
                        }
                    }
                }
            } else {
                // Restore Card (matches restore.tsx)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = mp.card,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, mp.bar, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE3F0FC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = RestoreBlue,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = t("restore.restore_your_data").ifBlank { "Restore Your Data" },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = RestoreBlue,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = t("restore.restore_desc").ifBlank {
                                "Restore from Google Drive or pick any MoneyPal v1 JSON backup file."
                            },
                            fontSize = 14.sp,
                            color = mp.textSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        if (isSyncing) {
                            CircularProgressIndicator(color = RestoreBlue)
                        } else {
                            Button(
                                onClick = onRestoreFromDrive,
                                colors = ButtonDefaults.buttonColors(containerColor = RestoreBlue),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = t("restore.restore_from_drive").takeUnless { it == "restore.restore_from_drive" } ?: "Restore from Google Drive",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onPickLocalJsonForRestore,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = RestoreBlue)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = t("restore.choose_backup_file").ifBlank { "Choose Backup File" },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RestoreBlue
                                )
                            }
                        }

                        if (!pendingRestoreSummary.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(mp.bar.copy(alpha = 0.5f))
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = t("restore.backup_summary").ifBlank { "Backup Summary" },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RestoreBlue
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = pendingRestoreSummary,
                                    fontSize = 14.sp,
                                    color = mp.text,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDismissPendingRestore,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(t("Cancel").takeUnless { it == "Cancel" } ?: "Cancel")
                                    }
                                    Button(
                                        onClick = onConfirmPendingRestore,
                                        colors = ButtonDefaults.buttonColors(containerColor = RestoreBlue),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(t("restore.restore_now").ifBlank { "Restore Now" }, color = Color.White)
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
