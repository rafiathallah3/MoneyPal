package com.anonymous.MoneyPal.domain

import kotlin.math.abs

data class CalculatorState(
    val display: String = "0",
    val expression: String = "",
    val pendingOperator: Char? = null,
    val accumulator: Double? = null,
    val resetOnNextDigit: Boolean = false,
    val hasError: Boolean = false
)

object CalculatorLogic {

    const val MAX_DIGITS = 10

    fun fromInitialValue(initial: String): CalculatorState {
        val cleaned = initial.trim()
        val parsed = cleaned.toDoubleOrNull()
        return if (parsed != null && parsed > 0.0) {
            CalculatorState(display = formatResult(parsed))
        } else {
            CalculatorState()
        }
    }

    fun onDigit(state: CalculatorState, digit: Char): CalculatorState {
        if (!digit.isDigit()) return state
        if (state.hasError) {
            return CalculatorState(display = digit.toString())
        }
        if (state.resetOnNextDigit) {
            return state.copy(display = digit.toString(), resetOnNextDigit = false)
        }
        val currentDigits = state.display.count { it.isDigit() }
        if (state.display != "0" && currentDigits >= MAX_DIGITS) {
            return state
        }
        val nextDisplay = if (state.display == "0") {
            digit.toString()
        } else {
            state.display + digit
        }
        return state.copy(display = nextDisplay)
    }

    fun onDecimal(state: CalculatorState): CalculatorState {
        if (state.hasError) {
            return CalculatorState(display = "0.")
        }
        if (state.resetOnNextDigit) {
            return state.copy(display = "0.", resetOnNextDigit = false)
        }
        if (state.display.contains('.')) return state
        val currentDigits = state.display.count { it.isDigit() }
        if (currentDigits >= MAX_DIGITS) return state
        return state.copy(display = state.display + ".")
    }

    fun onOperator(state: CalculatorState, rawOperator: Char): CalculatorState {
        val op = normalizeOperator(rawOperator) ?: return state
        if (state.hasError) return CalculatorState()

        val currentVal = state.display.toDoubleOrNull() ?: 0.0

        // If user presses another operator immediately after an operator, just replace it
        if (state.pendingOperator != null && state.resetOnNextDigit) {
            val baseStr = formatResult(state.accumulator ?: currentVal)
            return state.copy(
                pendingOperator = op,
                expression = "$baseStr $op"
            )
        }

        if (state.pendingOperator != null && state.accumulator != null) {
            val computed = evaluate(state.accumulator, currentVal, state.pendingOperator)
                ?: return CalculatorState(display = "Error", hasError = true)
            val formatted = formatResult(computed)
            return CalculatorState(
                display = formatted,
                expression = "$formatted $op",
                pendingOperator = op,
                accumulator = computed,
                resetOnNextDigit = true
            )
        }

        val formatted = formatResult(currentVal)
        return CalculatorState(
            display = formatted,
            expression = "$formatted $op",
            pendingOperator = op,
            accumulator = currentVal,
            resetOnNextDigit = true
        )
    }

    fun onEquals(state: CalculatorState): CalculatorState {
        if (state.hasError) return CalculatorState()
        val op = state.pendingOperator ?: return state.copy(expression = "")
        val acc = state.accumulator ?: return state.copy(expression = "")
        val right = state.display.toDoubleOrNull() ?: 0.0
        val computed = evaluate(acc, right, op)
            ?: return CalculatorState(display = "Error", hasError = true)

        return CalculatorState(
            display = formatResult(computed),
            expression = "",
            pendingOperator = null,
            accumulator = null,
            resetOnNextDigit = true
        )
    }

    fun onBackspace(state: CalculatorState): CalculatorState {
        if (state.hasError) return CalculatorState()
        if (state.resetOnNextDigit) return state
        if (state.display.length <= 1 || (state.display.length == 2 && state.display.startsWith("-"))) {
            return state.copy(display = "0")
        }
        return state.copy(display = state.display.dropLast(1))
    }

    fun onClear(): CalculatorState = CalculatorState()

    fun currentNumericValue(state: CalculatorState): Double {
        if (state.hasError) return 0.0
        return state.display.toDoubleOrNull() ?: 0.0
    }

    private fun normalizeOperator(op: Char): Char? = when (op) {
        '+', '-', '×', '÷' -> op
        '*' -> '×'
        '/' -> '÷'
        else -> null
    }

    private fun evaluate(left: Double, right: Double, op: Char): Double? = when (op) {
        '+' -> left + right
        '-' -> left - right
        '×' -> left * right
        '÷' -> if (right == 0.0) null else left / right
        else -> right
    }

    internal fun formatResult(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "0"
        val clean = if (abs(value) < 1e-9) 0.0 else value
        val roundedLong = clean.toLong()
        if (abs(clean - roundedLong.toDouble()) < 1e-9) {
            return roundedLong.toString().take(MAX_DIGITS + if (roundedLong < 0) 1 else 0)
        }
        val formatted = String.format(java.util.Locale.US, "%.2f", clean)
            .trimEnd('0')
            .trimEnd('.')
        return formatted.ifEmpty { "0" }
    }
}
