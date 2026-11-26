package com.anonymous.MoneyPal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val BrandBlue = Color(0xFF007BFF)
val BrandHeaderBlue = Color(0xFF007BFF)
val BrandLogoBlue = Color(0xFF2480E8)
val PrimaryBlueLight = Color(0xFF007BFF)
val PrimaryBlueDark = Color(0xFF339CFF)
val BackupGreen = Color(0xFF00B894)
val RestoreBlue = Color(0xFF0984E3)
val EditYellow = Color(0xFFFFC107)

val IncomeGreen = Color(0xFF28A745)
val IncomeGreenDark = Color(0xFF3DDC97)
val ExpenseRed = Color(0xFFDC3545)
val ExpenseRedDark = Color(0xFFFF6B81)
val WarningAmber = Color(0xFFF59E0B)

val COLOR_PALETTE: List<String> = listOf(
    "#007bff", "#6f42c1", "#e83e8c", "#fd7e14", "#ffc107", "#28a745",
    "#20c997", "#17a2b8", "#6610f2", "#dc3545", "#01c326", "#343a40",
    "#adb5bd", "#f8f9fa", "#f1c40f", "#e67e22", "#2ecc71", "#1abc9c",
    "#3498db", "#9b59b6", "#e74c3c", "#1f479b", "#ffb6b9", "#fae3d9",
    "#bbded6", "#8ac6d1", "#ff6f69", "#ffcc5c", "#88d8b0", "#d5f01c",
    "#9058c6", "#fdcb6e", "#00b894", "#00cec9", "#0984e3", "#6c5ce7"
)

@Immutable
data class MoneyPalColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val brandHeader: Color,
    val primary: Color,
    val card: Color,
    val bar: Color,
    val text: Color,
    val textSecondary: Color,
    val lightTextSecondary: Color,
    val divider: Color,
    val gradientColors: List<Color>,
    val txIncomeTint: Color,
    val txExpenseTint: Color,
    val overallBudgetBg: Color,
    val tabBarBg: Color,
    val isDark: Boolean
) {
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(gradientColors)
}

private val LightMoneyPalColors = MoneyPalColors(
    income = IncomeGreen,
    expense = ExpenseRed,
    warning = WarningAmber,
    brandHeader = Color(0xFF007BFF),
    primary = Color(0xFF007BFF),
    card = Color(0xFFFFFFFF),
    bar = Color(0xFFE3F2FD),
    text = Color(0xFF232B3B),
    textSecondary = Color(0xFF6C757D),
    lightTextSecondary = Color(0xFFBBDEFB),
    divider = Color(0xFFE9ECEF),
    gradientColors = listOf(Color(0xFFF8F9FA), Color(0xFFE3F2FD), Color(0xFFF8F9FA)),
    txIncomeTint = Color(0xFFC6F7E2),
    txExpenseTint = Color(0xFFFFE0E0),
    overallBudgetBg = Color(0xFFE3F2FD),
    tabBarBg = Color(0xFFF8F9FA),
    isDark = false
)

private val DarkMoneyPalColors = MoneyPalColors(
    income = IncomeGreenDark,
    expense = ExpenseRedDark,
    warning = WarningAmber,
    brandHeader = Color(0xFF1A65C2),
    primary = Color(0xFF339CFF),
    card = Color(0xFF2D3648),
    bar = Color(0xFF3A465C),
    text = Color(0xFFF1F3F4),
    textSecondary = Color(0xFFB0B8C1),
    lightTextSecondary = Color(0xFFB0B8C1),
    divider = Color(0xFF3A4458),
    gradientColors = listOf(Color(0xFF181C24), Color(0xFF232B3B), Color(0xFF181C24)),
    txIncomeTint = Color(0xFF1D3B31),
    txExpenseTint = Color(0xFF3F2329),
    overallBudgetBg = Color(0xFF1E324D),
    tabBarBg = Color(0xFF181C24),
    isDark = true
)

val LocalMoneyPalColors = staticCompositionLocalOf { LightMoneyPalColors }

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F2FD),
    onPrimaryContainer = Color(0xFF0D2B4E),
    secondary = BackupGreen,
    onSecondary = Color.White,
    background = Color(0xFFF8F9FA),
    onBackground = Color(0xFF232B3B),
    surface = Color.White,
    onSurface = Color(0xFF232B3B),
    surfaceVariant = Color(0xFFE3F2FD),
    onSurfaceVariant = Color(0xFF6C757D),
    outline = Color(0xFFE9ECEF),
    error = ExpenseRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlueDark,
    onPrimary = Color(0xFF0B1C30),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = IncomeGreenDark,
    onSecondary = Color(0xFF0A241B),
    background = Color(0xFF181C24),
    onBackground = Color(0xFFF1F3F4),
    surface = Color(0xFF2D3648),
    onSurface = Color(0xFFF1F3F4),
    surfaceVariant = Color(0xFF232B3B),
    onSurfaceVariant = Color(0xFFB0B8C1),
    outline = Color(0xFF3A4458),
    error = ExpenseRedDark,
    onError = Color(0xFF2C0B10)
)

fun parseHexColor(hex: String, fallback: Color = BrandBlue): Color {
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        when (cleaned.length) {
            6 -> Color((0xFF000000L or cleaned.toLong(16)).toInt())
            8 -> Color(cleaned.toLong(16).toInt())
            else -> fallback
        }
    }.getOrDefault(fallback)
}

@Composable
fun MoneyPalTheme(
    themeMode: String = "sistem",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode.lowercase()) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val customColors = if (useDark) DarkMoneyPalColors else LightMoneyPalColors
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalMoneyPalColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
