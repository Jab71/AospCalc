package com.example.aospcalc

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorEngineTest {

    private fun type(c: CalculatorEngine, digits: String) {
        for (ch in digits) {
            if (ch == '.') c.inputDecimal() else c.inputDigit(ch)
        }
    }

    @Test
    fun digitsBuildNumber() {
        val c = CalculatorEngine()
        type(c, "12")
        assertEquals("12", c.display)
    }

    @Test
    fun additionShowsExpressionAndResult() {
        val c = CalculatorEngine()
        type(c, "12")
        c.inputOperator('+')
        type(c, "3")
        c.equals()
        assertEquals("15", c.display)
        assertEquals("12 + 3 =", c.expression)
    }

    @Test
    fun chainedOperatorsComputeIntermediate() {
        val c = CalculatorEngine()
        type(c, "2")
        c.inputOperator('+')
        type(c, "3")
        c.inputOperator('+')
        type(c, "4")
        c.equals()
        assertEquals("9", c.display)
    }

    @Test
    fun divisionByZeroShowsErrorAndDigitResets() {
        val c = CalculatorEngine()
        type(c, "5")
        c.inputOperator('/')
        type(c, "0")
        c.equals()
        assertEquals("Error", c.display)
        c.inputDigit('7')
        assertEquals("7", c.display)
    }

    @Test
    fun decimalAdditionFormatsIntegerWithoutTrailingZeros() {
        val c = CalculatorEngine()
        type(c, "1.5")
        c.inputOperator('+')
        type(c, "2.5")
        c.equals()
        assertEquals("4", c.display)
    }

    @Test
    fun percentDividesCurrentNumberBy100() {
        val c = CalculatorEngine()
        type(c, "50")
        c.percent()
        assertEquals("0.5", c.display)
    }

    @Test
    fun negateTogglesSign() {
        val c = CalculatorEngine()
        type(c, "5")
        c.negate()
        assertEquals("-5", c.display)
        c.negate()
        assertEquals("5", c.display)
    }

    @Test
    fun backspaceRemovesLastDigitAndStopsAtZero() {
        val c = CalculatorEngine()
        type(c, "123")
        c.backspace()
        assertEquals("12", c.display)
        c.backspace()
        c.backspace()
        c.backspace()
        assertEquals("0", c.display)
    }

    @Test
    fun clearResetsEverything() {
        val c = CalculatorEngine()
        type(c, "9")
        c.inputOperator('+')
        type(c, "9")
        c.clear()
        assertEquals("0", c.display)
        assertEquals("", c.expression)
    }

    @Test
    fun replacingOperatorBeforeTypingSecondNumber() {
        val c = CalculatorEngine()
        type(c, "5")
        c.inputOperator('+')
        c.inputOperator('-')
        type(c, "3")
        c.equals()
        assertEquals("2", c.display)
    }

    @Test
    fun fractionIsRoundedToTenDecimalPlaces() {
        val c = CalculatorEngine()
        type(c, "1")
        c.inputOperator('/')
        type(c, "3")
        c.equals()
        assertEquals("0.3333333333", c.display)
    }
}
