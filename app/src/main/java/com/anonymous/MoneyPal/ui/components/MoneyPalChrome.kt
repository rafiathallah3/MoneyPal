package com.anonymous.MoneyPal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors

/**
 * Exact port of MoneyPal's HeaderAplikasi (pageUtama = true):
 * Solid #007bff top bar, white vertical 3-dots on left, centered bold "MoneyPal" + light blue subtitle.
 */
@Composable
fun MoneyPalMainHeader(
    subtitle: String,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mp = LocalMoneyPalColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(mp.brandHeader)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onOpenDrawer) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Open menu",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "MoneyPal",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFE3F2FD),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(48.dp))
    }
}

/**
 * Exact port of MoneyPal's HeaderAplikasi (pageUtama = false):
 * Transparent over gradient background, circular back button, blue icon + bold blue title.
 */
@Composable
fun MoneyPalSideHeader(
    title: String,
    icon: ImageVector? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mp = LocalMoneyPalColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (mp.isDark) mp.card else Color(0xFFF8F9FA))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = mp.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = mp.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = mp.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Exact port of MoneyPal's SwipeAwareTabBar from app/(tabs)/_layout.tsx:
 * Clean 60dp bar matching the gradient top color, active #007bff, inactive #6c757d, icon 24dp + 11sp label.
 */
@Composable
fun MoneyPalBottomBar(
    selectedTab: Int,
    labels: List<String>,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val mp = LocalMoneyPalColors.current
    val icons = listOf(
        Icons.Rounded.Home,
        Icons.Rounded.PieChart,
        Icons.Rounded.Calculate,
        Icons.AutoMirrored.Rounded.FormatListBulleted
    )

    Surface(
        color = mp.tabBarBg,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icons.forEachIndexed { index, icon ->
                val isSelected = selectedTab == index
                val color = if (isSelected) mp.primary else mp.textSecondary
                val label = labels.getOrElse(index) { "" }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(index) }
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = color,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = color,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Circular #007bff FAB with large white "+" matching MoneyPal's addButton style.
 */
@Composable
fun MoneyPalFab(
    onClick: () -> Unit,
    contentDescription: String = "Add",
    modifier: Modifier = Modifier
) {
    val mp = LocalMoneyPalColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = mp.primary,
        shadowElevation = 6.dp,
        modifier = modifier.size(58.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "+",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 30.sp
            )
        }
    }
}
