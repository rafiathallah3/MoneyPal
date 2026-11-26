package com.anonymous.MoneyPal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Semantic brand & financial colors
val BrandBlue = Color(0xFF2480E8)
val PrimaryBlueLight = Color(0xFF007BFF)
val PrimaryBlueDark = Color(0xFF339CFF)

val IncomeGreen = Color(0xFF28A745)
val IncomeGreenDark = Color(0xFF3DDC97)

val ExpenseRed = Color(0xFFDC3545)
val ExpenseRedDark = Color(0xFFFF6B81)

val WarningAmber = Color(0xFFF59E0B)

// Light surface & text tokens
private val LightBackground = Color(0xFFF8F9FA)
private val LightSurface = Color(0xFFFFFFFF)
private val LightSurfaceVariant = Color(0xFFE3F2FD)
private val LightSurfaceContainer = Color(0xFFF1F5FA)
private val LightOnSurface = Color(0xFF232B3B)
private val LightOnSurfaceVariant = Color(0xFF6C757D)
private val LightOutline = Color(0xFFDCE3EB)
private val LightOutlineVariant = Color(0xFFE9ECEF)

// Dark surface & text tokens
private val DarkBackground = Color(0xFF181C24)
private val DarkSurface = Color(0xFF232B3B)
private val DarkSurfaceVariant = Color(0xFF2D3648)
private val DarkSurfaceContainer = Color(0xFF232B3B)
private val DarkOnSurface = Color(0xFFF1F3F4)
private val DarkOnSurfaceVariant = Color(0xFFB0B8C1)
private val DarkOutline = Color(0xFF3B465C)
private val DarkOutlineVariant = Color(0xFF2C3442)

/**
 * MoneyPal's 36-color palette for categories and charts.
 */
val COLOR_PALETTE: List<String> = listOf(
    "#007bff", "#6f42c1", "#e83e8c", "#fd7e14", "#ffc107", "#28a745",
    "#20c997", "#17a2b8", "#6610f2", "#dc3545", "#01c326", "#343a40",
    "#adb5bd", "#f1c40f", "#e67e22", "#2ecc71", "#1abc9c", "#3498db",
    "#9b59b6", "#e74c3c", "#1f479b", "#ffb6b9", "#bbded6", "#8ac6d1",
    "#ff6f69", "#ffcc5c", "#88d8b0", "#d5f01c", "#9058c6", "#fdcb6e",
    "#00b894", "#00cec9", "#0984e3", "#6c5ce7", "#fd79a8", "#e17055",
)

@Immutable
data class MoneyPalColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val brandHeader: Color,
    val divider: Color,
    val isDark: Boolean,
)

private val LightMoneyPalColors = MoneyPalColors(
    income = IncomeGreen,
    expense = ExpenseRed,
    warning = WarningAmber,
    brandHeader = BrandBlue,
    divider = LightOutlineVariant,
    isDark = false,
)

private val DarkMoneyPalColors = MoneyPalColors(
    income = IncomeGreenDark,
    expense = ExpenseRedDark,
    warning = WarningAmber,
    brandHeader = BrandBlue,
    divider = DarkOutlineVariant,
    isDark = true,
)

val LocalMoneyPalColors = staticCompositionLocalOf { LightMoneyPalColors }

private val MoneyPalLightColorScheme = lightColorScheme(
    primary = PrimaryBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EAFF),
    onPrimaryContainer = Color(0xFF002B5C),
    secondary = BrandBlue,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = Color(0xFF0D3B66),
    tertiary = IncomeGreen,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD4F5DF),
    onTertiaryContainer = Color(0xFF0B3D1A),
    error = ExpenseRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFE0E3),
    onErrorContainer = Color(0xFF690013),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = Color(0xFFEAF2FC),
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

private val MoneyPalDarkColorScheme = darkColorScheme(
    primary = PrimaryBlueDark,
    onPrimary = Color(0xFF002145),
    primaryContainer = Color(0xFF153B66),
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = BrandBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E324D),
    onSecondaryContainer = Color(0xFFD0E4FF),
    tertiary = IncomeGreenDark,
    onTertiary = Color(0xFF003822),
    tertiaryContainer = Color(0xFF124632),
    onTertiaryContainer = Color(0xFFB9F6DA),
    error = ExpenseRedDark,
    onError = Color(0xFF4F0010),
    errorContainer = Color(0xFF5C1924),
    onErrorContainer = Color(0xFFFFD9DF),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF13171F),
    surfaceContainerLow = DarkBackground,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF354055),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

private val MoneyPalTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

/**
 * Parses a hex color string (`#RRGGBB`, `#AARRGGBB`, `RRGGBB`, or `AARRGGBB`)
 * into a Compose [Color], returning [fallback] if parsing fails.
 */
fun parseHexColor(hex: String, fallback: Color = BrandBlue): Color {
    val cleaned = hex.trim().removePrefix("#")
    return try {
        when (cleaned.length) {
            6 -> Color((0xFF000000L or cleaned.toLong(16)).toInt())
            8 -> Color(cleaned.toLong(16).toInt())
            3 -> {
                val r = cleaned[0]
                val g = cleaned[1]
                val b = cleaned[2]
                val expanded = "$r$r$g$g$b$b"
                Color((0xFF000000L or expanded.toLong(16)).toInt())
            }
            else -> fallback
        }
    } catch (_: IllegalArgumentException) {
        fallback
    }
}

@Composable
fun MoneyPalTheme(
    themeMode: String = "sistem",
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode.trim().lowercase()) {
        "dark", "gelap" -> true
        "light", "terang" -> false
        "sistem", "system" -> systemDark
        else -> systemDark
    }

    val colorScheme = if (useDarkTheme) MoneyPalDarkColorScheme else MoneyPalLightColorScheme
    val extendedColors = if (useDarkTheme) DarkMoneyPalColors else LightMoneyPalColors

    CompositionLocalProvider(LocalMoneyPalColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MoneyPalTypography,
            content = content,
        )
    }
}
