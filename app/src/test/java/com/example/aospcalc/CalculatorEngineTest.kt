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
    fun digitsBuildInputWithoutOutput() {
        val c = CalculatorEngine()
        type(c, "12")
        assertEquals("12", c.input)
        assertEquals("", c.output)
        assertEquals("", c.history)
    }

    @Test
    fun livePreviewWhileTypingAndEqualsMovesToHistory() {
        val c = CalculatorEngine()
        type(c, "12")
        c.inputOperator('+')
        type(c, "3")
        assertEquals("12+3", c.input)
        assertEquals("= 15", c.output)
        c.equals()
        assertEquals("15", c.input)
        assertEquals("", c.output)
        assertEquals("12 + 3 =", c.history)
    }

    @Test
    fun multiplicationHasPrecedenceOverAddition() {
        val c = CalculatorEngine()
        type(c, "2")
        c.inputOperator('+')
        type(c, "3")
        c.inputOperator('*')
        type(c, "4")
        assertEquals("2+3×4", c.input)
        assertEquals("= 14", c.output)
        c.equals()
        assertEquals("14", c.input)
    }

    @Test
    fun chainedAddition() {
        val c = CalculatorEngine()
        type(c, "2")
        c.inputOperator('+')
        type(c, "3")
        c.inputOperator('+')
        type(c, "4")
        c.equals()
        assertEquals("9", c.input)
    }

    @Test
    fun divisionByZeroHasNoPreviewAndEqualsShowsError() {
        val c = CalculatorEngine()
        type(c, "5")
        c.inputOperator('/')
        type(c, "0")
        assertEquals("", c.output)
        c.equals()
        assertEquals("Error", c.input)
        c.inputDigit('7')
        assertEquals("7", c.input)
        assertEquals("", c.history)
    }

    @Test
    fun decimalPointIsShownAsComma() {
        val c = CalculatorEngine()
        type(c, "1.5")
        assertEquals("1,5", c.input)
        c.inputOperator('+')
        type(c, "2.5")
        assertEquals("1,5+2,5", c.input)
        c.equals()
        assertEquals("4", c.input)
        assertEquals("1,5 + 2,5 =", c.history)
    }

    @Test
    fun percentAppliesToLastNumber() {
        val c = CalculatorEngine()
        type(c, "200")
        c.inputOperator('+')
        type(c, "10")
        c.percent()
        assertEquals("200+0,1", c.input)
        c.equals()
        assertEquals("200,1", c.input)
    }

    @Test
    fun negateAppliesToLastNumber() {
        val c = CalculatorEngine()
        type(c, "12")
        c.inputOperator('+')
        type(c, "3")
        c.negate()
        assertEquals("12+−3", c.input)
        assertEquals("= 9", c.output)
    }

    @Test
    fun backspaceDeletesLastCharacterOfWholeInput() {
        val c = CalculatorEngine()
        type(c, "12")
        c.inputOperator('+')
        type(c, "3")
        c.backspace()
        assertEquals("12+", c.input)
        assertEquals("= 12", c.output)
        c.backspace()
        assertEquals("12", c.input)
        assertEquals("", c.output)
    }

    @Test
    fun clearResetsEverything() {
        val c = CalculatorEngine()
        type(c, "9")
        c.inputOperator('+')
        type(c, "9")
        c.clear()
        assertEquals("0", c.input)
        assertEquals("", c.output)
        assertEquals("", c.history)
    }

    @Test
    fun replacingOperatorBeforeTypingSecondNumber() {
        val c = CalculatorEngine()
        type(c, "5")
        c.inputOperator('+')
        c.inputOperator('-')
        assertEquals("5−", c.input)
        type(c, "3")
        c.equals()
        assertEquals("2", c.input)
    }

    @Test
    fun fractionPreviewIsRoundedToTenDecimalPlaces() {
        val c = CalculatorEngine()
        type(c, "1")
        c.inputOperator('/')
        type(c, "3")
        assertEquals("= 0,3333333333", c.output)
        c.equals()
        assertEquals("0,3333333333", c.input)
    }

    @Test
    fun operatorAfterEqualsContinuesFromResult() {
        val c = CalculatorEngine()
        type(c, "2")
        c.inputOperator('+')
        type(c, "3")
        c.equals()
        c.inputOperator('*')
        type(c, "4")
        assertEquals("5×4", c.input)
        c.equals()
        assertEquals("20", c.input)
        assertEquals("5 × 4 =", c.history)
    }

    @Test
    fun sqrtAppliesToLastNumber() {
        val c = CalculatorEngine()
        type(c, "9")
        c.sqrt()
        assertEquals("3", c.input)
    }

    @Test
    fun sqrtInExpressionAppliesToLastNumberOnly() {
        val c = CalculatorEngine()
        type(c, "2")
        c.inputOperator('+')
        type(c, "9")
        c.sqrt()
        assertEquals("2+3", c.input)
        assertEquals("= 5", c.output)
    }

    @Test
    fun sqrtOfNegativeShowsError() {
        val c = CalculatorEngine()
        type(c, "9")
        c.negate()
        c.sqrt()
        assertEquals("Error", c.input)
    }
}
