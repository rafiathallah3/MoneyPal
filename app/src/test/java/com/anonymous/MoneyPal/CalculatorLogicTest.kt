package com.anonymous.MoneyPal

import com.anonymous.MoneyPal.domain.CalculatorLogic
import com.anonymous.MoneyPal.domain.CalculatorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorLogicTest {

    @Test
    fun supportsAllFourOperationsAndDecimals() {
        var state = CalculatorState()
        state = CalculatorLogic.onDigit(state, '1')
        state = CalculatorLogic.onDigit(state, '2')
        state = CalculatorLogic.onDecimal(state)
        state = CalculatorLogic.onDigit(state, '5')
        state = CalculatorLogic.onOperator(state, '+')
        state = CalculatorLogic.onDigit(state, '7')
        state = CalculatorLogic.onDecimal(state)
        state = CalculatorLogic.onDigit(state, '5')
        state = CalculatorLogic.onEquals(state)
        assertEquals("20", state.display)

        state = CalculatorLogic.onOperator(state, '×')
        state = CalculatorLogic.onDigit(state, '3')
        state = CalculatorLogic.onEquals(state)
        assertEquals("60", state.display)

        state = CalculatorLogic.onOperator(state, '-')
        state = CalculatorLogic.onDigit(state, '1')
        state = CalculatorLogic.onDigit(state, '5')
        state = CalculatorLogic.onEquals(state)
        assertEquals("45", state.display)

        state = CalculatorLogic.onOperator(state, '÷')
        state = CalculatorLogic.onDigit(state, '2')
        state = CalculatorLogic.onEquals(state)
        assertEquals("22.5", state.display)
        assertEquals(22.5, CalculatorLogic.currentNumericValue(state), 0.001)
    }

    @Test
    fun enforcesTenDigitLimitBackspaceAndClear() {
        var state = CalculatorState()
        repeat(15) {
            state = CalculatorLogic.onDigit(state, '9')
        }
        assertEquals(10, state.display.length)
        assertEquals("9999999999", state.display)

        state = CalculatorLogic.onBackspace(state)
        assertEquals("999999999", state.display)

        state = CalculatorLogic.onClear()
        assertEquals("0", state.display)
    }

    @Test
    fun handlesDivisionByZeroSafely() {
        var state = CalculatorLogic.fromInitialValue("10")
        state = CalculatorLogic.onOperator(state, '÷')
        state = CalculatorLogic.onDigit(state, '0')
        state = CalculatorLogic.onEquals(state)
        assertTrue(state.hasError)
        assertEquals("Error", state.display)
        assertEquals(0.0, CalculatorLogic.currentNumericValue(state), 0.001)

        state = CalculatorLogic.onDigit(state, '5')
        assertEquals("5", state.display)
    }
}
