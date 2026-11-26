package com.anonymous.MoneyPal.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.R
import com.anonymous.MoneyPal.ui.theme.BackupGreen
import com.anonymous.MoneyPal.ui.theme.ExpenseRed
import com.anonymous.MoneyPal.ui.theme.IncomeGreen
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.RestoreBlue

enum class DrawerDestination {
    ALL_TRANSACTIONS,
    EXPORT_RECORD,
    BACKUP,
    RESTORE,
    PREFERENCES
}

/**
 * Exact port of MoneyPal's app/components/DrawerContent.tsx:
 * - Solid #007bff top header with 60dp white circle logo, "MoneyPal", "Smart Expense Tracker"
 * - "MAIN MENU" uppercase section header
 * - Clean menu rows with 36dp pastel circular icon badges and right chevrons.
 */
@Composable
fun MoneyPalDrawerContent(
    t: (String) -> String,
    onSelect: (DrawerDestination) -> Unit,
    onResetRecords: () -> Unit
) {
    val mp = LocalMoneyPalColors.current

    ModalDrawerSheet(
        drawerContainerColor = mp.card,
        modifier = Modifier
            .width(300.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Blue Branded Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(mp.brandHeader)
                    .statusBarsPadding()
                    .padding(top = 24.dp, bottom = 26.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 5.dp,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_moneypal_logo),
                            contentDescription = "MoneyPal",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "MoneyPal",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = t("drawer.smart_expense_tracker").ifBlank { "Smart Expense Tracker" },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFE3F2FD)
                )
            }

            HorizontalDivider(color = mp.divider, thickness = 1.dp)

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = t("drawer.main_menu").ifBlank { "MAIN MENU" }.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = mp.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            DrawerMenuRow(
                icon = Icons.Rounded.Settings,
                iconBg = Color(0xFFE3F2FD),
                iconTint = mp.primary,
                label = t("drawer.preference").ifBlank { "Preferences" },
                onClick = { onSelect(DrawerDestination.PREFERENCES) }
            )
            DrawerMenuRow(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                iconBg = Color(0xFFF3E5F5),
                iconTint = Color(0xFF7B1FA2),
                label = t("view_all").ifBlank { "All Transactions" },
                onClick = { onSelect(DrawerDestination.ALL_TRANSACTIONS) }
            )
            DrawerMenuRow(
                icon = Icons.Rounded.Download,
                iconBg = Color(0xFFE8F5E8),
                iconTint = IncomeGreen,
                label = t("drawer.export_records").ifBlank { "Export Records" },
                onClick = { onSelect(DrawerDestination.EXPORT_RECORD) }
            )
            DrawerMenuRow(
                icon = Icons.Rounded.CloudUpload,
                iconBg = Color(0xFFE3FCEC),
                iconTint = BackupGreen,
                label = t("drawer.backup").ifBlank { "Backup & Drive" },
                onClick = { onSelect(DrawerDestination.BACKUP) }
            )
            DrawerMenuRow(
                icon = Icons.Rounded.CloudDownload,
                iconBg = Color(0xFFE3F0FC),
                iconTint = RestoreBlue,
                label = t("drawer.restore").ifBlank { "Restore" },
                onClick = { onSelect(DrawerDestination.RESTORE) }
            )

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = mp.divider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            DrawerMenuRow(
                icon = Icons.Rounded.DeleteOutline,
                iconBg = Color(0xFFFFEBEE),
                iconTint = ExpenseRed,
                label = t("drawer.reset_records").ifBlank { "Reset Records" },
                onClick = onResetRecords
            )
        }
    }
}

@Composable
private fun DrawerMenuRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    onClick: () -> Unit
) {
    val mp = LocalMoneyPalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = mp.text,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = mp.textSecondary.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
        )
    }
}
