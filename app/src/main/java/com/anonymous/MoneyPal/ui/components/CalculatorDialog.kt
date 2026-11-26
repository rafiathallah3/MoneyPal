package com.anonymous.MoneyPal.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private const val MAX_CALC_DIGITS = 10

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

@Composable
fun CalculatorDialog(
    initialValue: String,
    currencySymbol: String,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var state by remember(initialValue) { mutableStateOf(initialCalcState(initialValue)) }

    val expressionPreview = remember(state.accumulator, state.pendingOp) {
        if (state.accumulator != null && state.pendingOp != null) {
            "${formatDisplayWithGrouping(formatPlainNumber(state.accumulator!!))} ${state.pendingOp}"
        } else {
            ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Display panel
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = expressionPreview.ifEmpty { " " },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = currencySymbol,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatDisplayWithGrouping(state.display),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (state.overLimit) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Utility row: C and =
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { state = state.clear() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(
                            text = "C",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    FilledTonalButton(
                        onClick = { state = state.evaluate() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(
                            text = "=",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 4x4 Calculator Keypad
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalcRow(
                        keys = listOf("7", "8", "9", "÷"),
                        activeOp = state.pendingOp,
                        onDigit = { state = state.inputDigit(it) },
                        onOperator = { state = state.inputOperator(it) },
                        onBackspace = { state = state.backspace() },
                    )
                    CalcRow(
                        keys = listOf("4", "5", "6", "×"),
                        activeOp = state.pendingOp,
                        onDigit = { state = state.inputDigit(it) },
                        onOperator = { state = state.inputOperator(it) },
                        onBackspace = { state = state.backspace() },
                    )
                    CalcRow(
                        keys = listOf("1", "2", "3", "-"),
                        activeOp = state.pendingOp,
                        onDigit = { state = state.inputDigit(it) },
                        onOperator = { state = state.inputOperator(it) },
                        onBackspace = { state = state.backspace() },
                    )
                    CalcRow(
                        keys = listOf(".", "0", "⌫", "+"),
                        activeOp = state.pendingOp,
                        onDigit = { state = state.inputDigit(it) },
                        onOperator = { state = state.inputOperator(it) },
                        onBackspace = { state = state.backspace() },
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Footer actions: Cancel / OK
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Button(
                        onClick = {
                            val finalState = state.evaluate()
                            val numeric = (finalState.display.toDoubleOrNull() ?: 0.0)
                                .coerceAtLeast(0.0)
                            onConfirm(formatPlainNumber(numeric))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = "OK",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcRow(
    keys: List<String>,
    activeOp: String?,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        keys.forEach { key ->
            val isOperator = key in setOf("÷", "×", "-", "+")
            val isSelectedOp = isOperator && key == activeOp

            val containerColor = when {
                isSelectedOp -> MaterialTheme.colorScheme.primary
                isOperator -> MaterialTheme.colorScheme.primaryContainer
                key == "⌫" -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            val contentColor = when {
                isSelectedOp -> MaterialTheme.colorScheme.onPrimary
                isOperator -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            FilledTonalButton(
                onClick = {
                    when {
                        key == "⌫" -> onBackspace()
                        isOperator -> onOperator(key)
                        else -> onDigit(key)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                ),
                contentPadding = PaddingValues(0.dp),
            ) {
                if (key == "⌫") {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace",
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = key,
                        fontSize = if (isOperator) 22.sp else 20.sp,
                        fontWeight = if (isOperator) FontWeight.Bold else FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
