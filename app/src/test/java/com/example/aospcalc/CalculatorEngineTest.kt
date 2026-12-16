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

    @Test
    fun equalsAddsEntriesToBufferNewestFirst() {
        val c = CalculatorEngine()
        type(c, "12")
        c.inputOperator('+')
        type(c, "3")
        c.equals()
        type(c, "5")
        c.inputOperator('+')
        type(c, "5")
        c.equals()
        assertEquals(2, c.historyEntries.size)
        assertEquals("5 + 5", c.historyEntries[0].expression)
        assertEquals("10", c.historyEntries[0].result)
        assertEquals("12 + 3", c.historyEntries[1].expression)
        assertEquals("15", c.historyEntries[1].result)
    }

    @Test
    fun errorDoesNotAddHistoryEntry() {
        val c = CalculatorEngine()
        type(c, "5")
        c.inputOperator('/')
        type(c, "0")
        c.equals()
        assertEquals(0, c.historyEntries.size)
    }

    @Test
    fun loadResultSetsInputAndAllowsContinuing() {
        val c = CalculatorEngine()
        c.loadResult("42")
        assertEquals("42", c.input)
        c.inputOperator('+')
        type(c, "8")
        c.equals()
        assertEquals("50", c.input)
        assertEquals("42 + 8", c.historyEntries[0].expression)
    }

    @Test
    fun clearHistoryEmptiesBufferButKeepsCurrentInput() {
        val c = CalculatorEngine()
        type(c, "9")
        c.inputOperator('+')
        type(c, "1")
        c.equals()
        c.clearHistory()
        assertEquals(0, c.historyEntries.size)
        assertEquals("10", c.input)
    }

    @Test
    fun restoreHistoryCapsAtHundredAndRestoresLastLine() {
        val c = CalculatorEngine()
        val entries = listOf(HistoryEntry("12 + 3", "15")) +
            List(149) { HistoryEntry("1 + 1", "2") }
        c.restoreHistory(entries)
        assertEquals(100, c.historyEntries.size)
        assertEquals("12 + 3 =", c.history)
    }

    @Test
    fun historyCodecRoundTrips() {
        val entries = listOf(
            HistoryEntry("1,5 + 2,5", "4"),
            HistoryEntry("1 ÷ 3", "0.3333333333")
        )
        assertEquals(entries, HistoryCodec.decode(HistoryCodec.encode(entries)))
        assertEquals(0, HistoryCodec.decode(null).size)
        assertEquals(0, HistoryCodec.decode("").size)
    }

    @Test
    fun parenthesesWithImplicitMultiplication() {
        val c = CalculatorEngine()
        c.inputLeftParen()
        type(c, "2")
        c.inputOperator('+')
        type(c, "1")
        c.inputRightParen()
        type(c, "3")
        assertEquals("(2+1)3", c.input)
        c.equals()
        assertEquals("9", c.input)
        assertEquals("(2 + 1)×3 =", c.history)
    }

    @Test
    fun trigUsesDegrees() {
        val c = CalculatorEngine()
        c.inputFunction("sin")
        type(c, "30")
        c.inputRightParen()
        assertEquals("sin(30)", c.input)
        assertEquals("= 0,5", c.output)
        c.equals()
        assertEquals("0,5", c.input)
        assertEquals("sin(30) =", c.history)
    }

    @Test
    fun powerIsRightAssociative() {
        val c = CalculatorEngine()
        type(c, "2")
        c.inputOperator('^')
        type(c, "3")
        c.inputOperator('^')
        type(c, "2")
        c.equals()
        assertEquals("512", c.input)
    }

    @Test
    fun factorial() {
        val c = CalculatorEngine()
        type(c, "5")
        c.inputFactorial()
        assertEquals("5!", c.input)
        c.equals()
        assertEquals("120", c.input)
    }

    @Test
    fun constantsPiAndE() {
        val c = CalculatorEngine()
        c.inputConstant("π")
        type(c, "2")
        assertEquals("π2", c.input)
        c.equals()
        assertEquals("6,2831853072", c.input)

        val d = CalculatorEngine()
        d.inputConstant("e")
        d.inputOperator('+')
        type(d, "1")
        d.equals()
        assertEquals("3,7182818285", d.input)
    }

    @Test
    fun lnAndLog() {
        val c = CalculatorEngine()
        c.inputFunction("ln")
        c.inputConstant("e")
        c.inputRightParen()
        c.equals()
        assertEquals("1", c.input)

        val d = CalculatorEngine()
        d.inputFunction("log")
        type(d, "100")
        d.inputRightParen()
        d.equals()
        assertEquals("2", d.input)
    }

    @Test
    fun sqrtFunction() {
        val c = CalculatorEngine()
        c.inputFunction("sqrt")
        type(c, "9")
        c.inputRightParen()
        assertEquals("√(9)", c.input)
        c.equals()
        assertEquals("3", c.input)
    }

    @Test
    fun absFunction() {
        val c = CalculatorEngine()
        c.inputFunction("abs")
        type(c, "5")
        c.negate()
        c.inputRightParen()
        assertEquals("abs(−5)", c.input)
        c.equals()
        assertEquals("5", c.input)
    }

    @Test
    fun inverseTrigReturnsDegrees() {
        val c = CalculatorEngine()
        c.inputFunction("asin")
        type(c, "1")
        c.inputRightParen()
        c.equals()
        assertEquals("90", c.input)
    }

    @Test
    fun unclosedParenthesisAutoClosesForPreviewAndEquals() {
        val c = CalculatorEngine()
        c.inputLeftParen()
        type(c, "2")
        c.inputOperator('+')
        type(c, "3")
        assertEquals("= 5", c.output)
        c.equals()
        assertEquals("5", c.input)
        assertEquals("(2 + 3) =", c.history)
    }

    @Test
    fun tanOfNinetyDegreesShowsError() {
        val c = CalculatorEngine()
        c.inputFunction("tan")
        type(c, "90")
        c.inputRightParen()
        c.equals()
        assertEquals("Error", c.input)
    }

    @Test
    fun backspaceRemovesWholeFunctionToken() {
        val c = CalculatorEngine()
        c.inputFunction("sin")
        type(c, "3")
        c.backspace()
        assertEquals("sin(", c.input)
        c.backspace()
        assertEquals("0", c.input)
    }
}
