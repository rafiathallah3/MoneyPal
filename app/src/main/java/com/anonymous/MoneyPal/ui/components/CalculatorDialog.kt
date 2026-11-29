package com.anonymous.MoneyPal.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private const val MAX_CALC_DIGITS = 10

private val CalcCoralRed = Color(0xFFFF6B6B)
private val CalcEmeraldGreen = Color(0xFF28A745)
private val CalcSlateGreyLight = Color(0xFF6C757D)
private val CalcSlateGreyDark = Color(0xFF4B5563)

private data class CalcDialogState(
    val display: String = "0",
    val accumulator: Double? = null,
    val pendingOp: String? = null,
    val resetOnNextDigit: Boolean = false,
    val overLimit: Boolean = false,
)

private fun initialCalcState(initialValue: String): CalcDialogState {
    val sanitized = initialValue
        .trim()
        .replace(",", "")
        .filter { it.isDigit() || it == '.' }
    val parsed = sanitized.toDoubleOrNull()
    val startDisplay = if (parsed != null && parsed > 0.0) {
        formatPlainNumber(parsed)
    } else {
        "0"
    }
    return CalcDialogState(display = startDisplay)
}

private fun countDigits(text: String): Int = text.count { it.isDigit() }

private fun formatPlainNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "0"
    val rounded = BigDecimal.valueOf(value)
        .setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros()
    val plain = rounded.toPlainString()
    return if (plain == "-0") "0" else plain
}

private fun formatDisplayWithGrouping(raw: String): String {
    if (raw.isBlank()) return "0"
    val isNegative = raw.startsWith("-")
    val unsigned = if (isNegative) raw.drop(1) else raw
    val parts = unsigned.split(".", limit = 2)
    val intPart = parts[0].ifEmpty { "0" }
    val formattedInt = try {
        val symbols = DecimalFormatSymbols(Locale.US)
        DecimalFormat("#,###", symbols).format(BigDecimal(intPart))
    } catch (_: Exception) {
        intPart
    }
    val prefix = if (isNegative) "-" else ""
    return if (parts.size == 2) {
        "$prefix$formattedInt.${parts[1]}"
    } else {
        "$prefix$formattedInt"
    }
}

private fun computeBinary(lhs: Double, rhs: Double, op: String): Double {
    val result = when (op) {
        "+" -> lhs + rhs
        "-" -> lhs - rhs
        "×" -> lhs * rhs
        "÷" -> if (rhs == 0.0) 0.0 else lhs / rhs
        else -> rhs
    }
    return if (result.isNaN() || result.isInfinite()) 0.0 else result
}

private fun CalcDialogState.inputDigit(digit: String): CalcDialogState {
    if (digit == ".") {
        if (resetOnNextDigit) {
            return copy(display = "0.", resetOnNextDigit = false, overLimit = false)
        }
        if (display.contains(".")) return this
        return copy(display = "$display.", overLimit = false)
    }

    val nextDisplay = if (resetOnNextDigit || display == "0") {
        digit
    } else {
        display + digit
    }

    if (countDigits(nextDisplay) > MAX_CALC_DIGITS) {
        return copy(overLimit = true)
    }

    return copy(
        display = nextDisplay,
        resetOnNextDigit = false,
        overLimit = false,
    )
}

private fun CalcDialogState.inputOperator(op: String): CalcDialogState {
    val currentVal = display.toDoubleOrNull() ?: 0.0
    if (accumulator != null && pendingOp != null && !resetOnNextDigit) {
        val evaluated = computeBinary(accumulator, currentVal, pendingOp)
        val formatted = formatPlainNumber(evaluated)
        return copy(
            display = formatted,
            accumulator = evaluated,
            pendingOp = op,
            resetOnNextDigit = true,
            overLimit = false,
        )
    }
    return copy(
        accumulator = currentVal,
        pendingOp = op,
        resetOnNextDigit = true,
        overLimit = false,
    )
}

private fun CalcDialogState.evaluate(): CalcDialogState {
    val acc = accumulator ?: return copy(resetOnNextDigit = false, overLimit = false)
    val op = pendingOp ?: return copy(resetOnNextDigit = false, overLimit = false)
    val currentVal = display.toDoubleOrNull() ?: 0.0
    val evaluated = computeBinary(acc, currentVal, op)
    return CalcDialogState(
        display = formatPlainNumber(evaluated),
        accumulator = null,
        pendingOp = null,
        resetOnNextDigit = true,
        overLimit = false,
    )
}

private fun CalcDialogState.backspace(): CalcDialogState {
    if (resetOnNextDigit) {
        return copy(display = "0", resetOnNextDigit = false, overLimit = false)
    }
    val next = if (display.length <= 1 || (display.length == 2 && display.startsWith("-"))) {
        "0"
    } else {
        display.dropLast(1)
    }
    return copy(display = next, overLimit = false)
}

private fun CalcDialogState.clear(): CalcDialogState = CalcDialogState()

/**
 * Bottom-anchored Calculator matching the original MoneyPal Calculator.tsx:
 * - Elevated display card with right-aligned blue currency label, bold 34sp amount,
 *   expression preview, and blinking red feedback on the 10-digit limit.
 * - Left vertical operator column (÷, ×, -, +) turning bright blue when active.
 * - Right 3x4 number keypad with coral-red backspace (⌫).
 * - Full-width emerald green equals (=) button.
 * - Bottom slate-grey Clear and bright blue Confirm action buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorDialog(
    initialValue: String,
    currencySymbol: String,
    title: String,
    clearLabel: String = "Clear",
    confirmLabel: String = "Confirm",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val mp = LocalMoneyPalColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var state by remember(initialValue) { mutableStateOf(initialCalcState(initialValue)) }
    var overLimitPulse by remember { mutableIntStateOf(0) }
    val blinkAlpha = remember { Animatable(1f) }

    LaunchedEffect(overLimitPulse) {
        if (overLimitPulse > 0) {
            repeat(2) {
                blinkAlpha.animateTo(0.25f, animationSpec = tween(90))
                blinkAlpha.animateTo(1f, animationSpec = tween(90))
            }
        }
    }

    val expressionPreview = remember(state.accumulator, state.pendingOp) {
        if (state.accumulator != null && state.pendingOp != null) {
            "${formatDisplayWithGrouping(formatPlainNumber(state.accumulator!!))} ${state.pendingOp}"
        } else {
            ""
        }
    }

    val sheetBg = if (mp.isDark) Color(0xFF1A202C) else Color(0xFFF8F9FA)
    val cardBg = if (mp.isDark) Color(0xFF2B3447) else Color.White
    val keyBg = if (mp.isDark) Color(0xFF2D3748) else Color.White
    val clearBtnBg = if (mp.isDark) CalcSlateGreyDark else CalcSlateGreyLight

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            // Elevated Display Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                shadowElevation = 4.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = mp.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = currencySymbol,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = mp.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatDisplayWithGrouping(state.display),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.overLimit) mp.expense else mp.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(blinkAlpha.value),
                    )
                    if (expressionPreview.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = expressionPreview,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = mp.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Calculator Body: Left Operator Column + Right 3x4 Number Pad
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Left vertical operations column
                Column(
                    modifier = Modifier.width(72.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf("÷", "×", "-", "+").forEach { op ->
                        val isActive = state.pendingOp == op
                        Surface(
                            onClick = { state = state.inputOperator(op) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(15.dp),
                            color = if (isActive) mp.primary else keyBg,
                            shadowElevation = 3.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = op,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isActive) Color.White else mp.textSecondary,
                                )
                            }
                        }
                    }
                }

                // Right 3x4 Number Keypad
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val rows = listOf(
                        listOf("7", "8", "9"),
                        listOf("4", "5", "6"),
                        listOf("1", "2", "3"),
                        listOf(".", "0", "⌫"),
                    )
                    rows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowKeys.forEach { key ->
                                val isDelete = key == "⌫"
                                Surface(
                                    onClick = {
                                        if (isDelete) {
                                            state = state.backspace()
                                        } else {
                                            val next = state.inputDigit(key)
                                            if (next.overLimit) overLimitPulse++
                                            state = next
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp),
                                    shape = RoundedCornerShape(15.dp),
                                    color = if (isDelete) CalcCoralRed else keyBg,
                                    shadowElevation = 3.dp,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isDelete) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                contentDescription = "Backspace",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = mp.text,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Full-width Emerald Green Equals Button
            Surface(
                onClick = { state = state.evaluate() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(15.dp),
                color = CalcEmeraldGreen,
                shadowElevation = 3.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "=",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Action Row: Clear (Slate Grey) & Confirm (Vibrant Blue)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = { state = state.clear() },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = clearBtnBg,
                    shadowElevation = 2.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = clearLabel,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    onClick = {
                        val finalState = state.evaluate()
                        val numeric = (finalState.display.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        onConfirm(formatPlainNumber(numeric))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = mp.primary,
                    shadowElevation = 2.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = confirmLabel,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
