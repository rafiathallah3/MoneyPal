package com.anonymous.MoneyPal.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.ui.layout.ContentScale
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
 * Exact 1:1 port of MoneyPal's app/components/DrawerContent.tsx:
 * - Zero top drawer inset so the #007bff header extends edge-to-edge behind the status bar
 * - Reverse-colored MoneyPal icon (revert-icon.png) inside the white 64dp circle
 * - MAIN MENU: Preference -> Reset Records -> Export Records -> Backup -> Restore
 * - SUPPORT: Rate App + Support (opt-in Google Rewarded Ad)
 */
@Composable
fun MoneyPalDrawerContent(
    t: (String) -> String,
    isSupportAdReady: Boolean,
    onSelect: (DrawerDestination) -> Unit,
    onResetRecords: () -> Unit,
    onRateApp: () -> Unit,
    onSupportAd: () -> Unit
) {
    val mp = LocalMoneyPalColors.current

    ModalDrawerSheet(
        drawerContainerColor = mp.card,
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .width(300.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            // Full-bleed Blue Branded Header (extends cleanly behind status bar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(mp.brandHeader)
                    .statusBarsPadding()
                    .padding(top = 24.dp, bottom = 28.dp, start = 20.dp, end = 20.dp),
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
                            painter = painterResource(id = R.drawable.ic_moneypal_revert),
                            contentDescription = "MoneyPal",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(42.dp)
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

            // MAIN MENU section (exact 1:1 order)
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
                label = t("drawer.preference").ifBlank { "Preference" },
                onClick = { onSelect(DrawerDestination.PREFERENCES) }
            )
            DrawerMenuRow(
                icon = Icons.Rounded.DeleteOutline,
                iconBg = Color(0xFFFFEBEE),
                iconTint = ExpenseRed,
                label = t("drawer.reset_records").ifBlank { "Reset Records" },
                onClick = onResetRecords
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
                label = t("drawer.backup").ifBlank { "Backup" },
                onClick = { onSelect(DrawerDestination.BACKUP) }
            )
            DrawerMenuRow(
                icon = Icons.Rounded.CloudDownload,
                iconBg = Color(0xFFE3F0FC),
                iconTint = RestoreBlue,
                label = t("drawer.restore").ifBlank { "Restore" },
                onClick = { onSelect(DrawerDestination.RESTORE) }
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = mp.divider, thickness = 1.dp)

            // SUPPORT section (matches DrawerContent.tsx)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = t("drawer.support").ifBlank { "SUPPORT" }.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = mp.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            DrawerMenuRow(
                icon = Icons.Rounded.FavoriteBorder,
                iconBg = Color(0xFFFCE4EC),
                iconTint = Color(0xFFFF4081),
                label = t("drawer.rate_app").ifBlank { "Rate App" },
                onClick = onRateApp
            )
            DrawerMenuRow(
                icon = Icons.Rounded.StarOutline,
                iconBg = Color(0xFFE0F7FA),
                iconTint = Color(0xFF00BCD4),
                label = t("drawer.support").ifBlank { "Support" },
                subtitle = if (!isSupportAdReady) (t("general.loading_ad").takeUnless { it == "general.loading_ad" } ?: "Loading ad...") else null,
                onClick = onSupportAd
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DrawerMenuRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    subtitle: String? = null,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = mp.text
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = mp.textSecondary
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = mp.textSecondary.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
        )
    }
}
