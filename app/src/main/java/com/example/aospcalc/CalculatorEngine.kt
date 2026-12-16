package com.example.aospcalc

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sqrt

/**
 * Pure Kotlin calculator state machine. No Android imports, so it is
 * fully unit-testable on the JVM (see CalculatorEngineTest).
 *
 * UI model (like a stock Android calculator):
 *  - [input]   -- the whole expression being typed, e.g. "12+3×4"
 *  - [output]  -- live preview result, e.g. "= 14" ("" when not computable)
 *  - [history] -- last completed calculation, e.g. "12 + 3 =" ("" if none)
 *
 * Internally operators are plain chars '+', '-', '*', '/'; the getters
 * render them as the usual calculator glyphs (×, ÷, −) -- text only.
 * Evaluation respects precedence: × and ÷ before + and −.
 */
/** One journal record: spaced expression as shown, result in internal dot form. */
data class HistoryEntry(val expression: String, val result: String)

class CalculatorEngine {

    private var raw: String = "0"
    private var evaluated: Boolean = false
    private var error: Boolean = false

    var history: String = ""
        private set

    /** Journal buffer, newest first, capped at [MAX_HISTORY] entries. */
    private val buffer = mutableListOf<HistoryEntry>()

    val historyEntries: List<HistoryEntry>
        get() = buffer.toList()

    val input: String
        get() = if (error) "Error" else pretty(raw)

    val output: String
        get() {
            if (error || evaluated) return ""
            if (!hasBinaryOperator(raw)) return ""
            val value = evaluate(stripTrailingOperators(raw)) ?: return ""
            return "= " + displayFormat(value)
        }

    fun inputDigit(digit: Char) {
        if (!digit.isDigit()) return
        if (error) {
            reset()
            raw = digit.toString()
            return
        }
        if (evaluated) {
            startNew(digit.toString())
            return
        }
        val range = lastNumberRange()
        if (range == null) {
            // Right after an operator: begin the next operand.
            if (raw.length < 40) raw += digit
            return
        }
        val token = raw.substring(range)
        raw = when (token) {
            "0" -> raw.substring(0, range.first) + digit
            "-0" -> raw.substring(0, range.first) + "-" + digit
            else -> if (token.length < 16 && raw.length < 40) raw + digit else raw
        }
    }

    fun inputDecimal() {
        if (error) {
            reset()
            raw = "0."
            return
        }
        if (evaluated) {
            startNew("0.")
            return
        }
        val range = lastNumberRange()
        if (range == null) {
            raw += "0."
            return
        }
        val token = raw.substring(range)
        if (!token.contains('.')) {
            raw += "."
        }
    }

    fun inputOperator(op: Char) {
        if (error || op !in "+-*/") return
        if (evaluated) {
            evaluated = false
            if (raw.length < 40) raw += op
            return
        }
        if (raw == "-") return
        // Drop a dangling unary minus, then a trailing operator, so
        // pressing a new operator replaces the previous one: 5 + − 3.
        var s = raw
        if (s.length > 1 && s.last() == '-' && s[s.length - 2] in "+-*/") {
            s = s.dropLast(1)
        }
        if (s.length > 1 && s.last() in "+-*/") {
            s = s.dropLast(1)
        }
        raw = s + op
    }

    fun equals() {
        if (error) return
        val expr = stripTrailingOperators(raw)
        val value = evaluate(expr)
        val spaced = prettySpaced(expr)
        history = spaced + " ="
        if (value == null) {
            error = true
            evaluated = false
            return
        }
        buffer.add(0, HistoryEntry(spaced, format(value)))
        while (buffer.size > MAX_HISTORY) {
            buffer.removeAt(buffer.lastIndex)
        }
        raw = format(value)
        evaluated = true
    }

    /** Loads a journal result as the current input (tap on a history row). */
    fun loadResult(result: String) {
        if (result.toDoubleOrNull() == null) return
        error = false
        raw = result
        evaluated = true
    }

    /** Empties the journal buffer; the current input is left untouched. */
    fun clearHistory() {
        buffer.clear()
    }

    /** Restores a journal buffer (e.g. from SharedPreferences), newest first. */
    fun restoreHistory(entries: List<HistoryEntry>) {
        buffer.clear()
        buffer.addAll(entries.take(MAX_HISTORY))
        if (entries.isNotEmpty()) {
            history = entries.first().expression + " ="
        }
    }

    fun clear() {
        reset()
    }

    fun backspace() {
        if (error) {
            reset()
            return
        }
        if (evaluated) {
            raw = "0"
            evaluated = false
            history = ""
            return
        }
        raw = raw.dropLast(1)
        if (raw.isEmpty() || raw == "-") {
            raw = "0"
        }
    }

    fun percent() {
        if (error) return
        val range = lastNumberRange() ?: return
        val value = raw.substring(range).toDoubleOrNull() ?: return
        replaceLastNumber(range, format(value / 100.0))
    }

    fun negate() {
        if (error) return
        val range = lastNumberRange() ?: return
        val value = raw.substring(range).toDoubleOrNull() ?: return
        replaceLastNumber(range, format(-value))
    }

    /** Square root of the last number token, e.g. "2+9" -> "2+3". */
    fun sqrt() {
        if (error) return
        val range = lastNumberRange() ?: return
        val value = raw.substring(range).toDoubleOrNull() ?: return
        if (value < 0.0) {
            error = true
            evaluated = false
            return
        }
        replaceLastNumber(range, format(sqrt(value)))
    }

    // -- internals -----------------------------------------------------

    private fun startNew(text: String) {
        raw = text
        evaluated = false
        history = ""
    }

    private fun reset() {
        raw = "0"
        evaluated = false
        error = false
        history = ""
    }

    private fun replaceLastNumber(range: IntRange, replacement: String) {
        raw = raw.substring(0, range.first) + replacement + raw.substring(range.last + 1)
    }

    /**
     * Range of the last number token (including its unary minus when the
     * minus is a sign, not a binary operator), or null when the input
     * ends with an operator / has no digits yet.
     */
    private fun lastNumberRange(): IntRange? {
        var i = raw.length - 1
        while (i >= 0 && (raw[i].isDigit() || raw[i] == '.')) {
            i--
        }
        var start = i + 1
        if (start >= raw.length) return null
        // i points at the char before the token: include it when it is a
        // unary minus (start of input, or right after another operator).
        if (i >= 0 && raw[i] == '-' && (i == 0 || raw[i - 1] in "+-*/")) {
            start = i
        }
        return start until raw.length
    }

    private fun hasBinaryOperator(s: String): Boolean {
        for (idx in 1 until s.length) {
            if (s[idx] in "+-*/") return true
        }
        return false
    }

    private fun stripTrailingOperators(s: String): String {
        var out = s
        while (out.length > 1 && out.last() in "+-*/") {
            out = out.dropLast(1)
        }
        return out
    }

    /** Evaluates a complete expression; null on malformed input or ÷0. */
    private fun evaluate(expr: String): Double? {
        val e = stripTrailingOperators(expr)
        if (e.isEmpty() || e == "-") return null

        val nums = mutableListOf<Double>()
        val ops = mutableListOf<Char>()
        var i = 0
        var expectNumber = true
        while (i < e.length) {
            if (expectNumber) {
                val start = i
                if (e[i] == '-') i++
                var seenDigit = false
                var seenDot = false
                while (i < e.length && (e[i].isDigit() || e[i] == '.')) {
                    if (e[i].isDigit()) seenDigit = true
                    if (e[i] == '.') {
                        if (seenDot) return null
                        seenDot = true
                    }
                    i++
                }
                if (!seenDigit) return null
                nums.add(e.substring(start, i).toDoubleOrNull() ?: return null)
                expectNumber = false
            } else {
                val c = e[i]
                if (c !in "+-*/") return null
                ops.add(c)
                i++
                expectNumber = true
            }
        }
        if (expectNumber || nums.isEmpty() || ops.size != nums.size - 1) return null

        // First pass: × and ÷ left to right. Second pass: + and −.
        val terms = mutableListOf(nums[0])
        val addOps = mutableListOf<Char>()
        for (idx in ops.indices) {
            val rhs = nums[idx + 1]
            when (ops[idx]) {
                '*' -> terms[terms.lastIndex] = terms.last() * rhs
                '/' -> {
                    if (rhs == 0.0) return null
                    terms[terms.lastIndex] = terms.last() / rhs
                }
                else -> {
                    terms.add(rhs)
                    addOps.add(ops[idx])
                }
            }
        }
        var result = terms[0]
        for (idx in addOps.indices) {
            result = if (addOps[idx] == '+') result + terms[idx + 1] else result - terms[idx + 1]
        }
        return result
    }

    private fun pretty(s: String): String = s.map { c ->
        when (c) {
            '*' -> '×'
            '/' -> '÷'
            '-' -> '−'
            '.' -> ','
            else -> c
        }
    }.joinToString("")

    /** Internal values use '.', the UI shows the locale decimal comma. */
    private fun displayFormat(value: Double): String = format(value).replace('.', ',')

    /** "12+3" -> "12 + 3" with formatted numbers, for the history line. */
    private fun prettySpaced(expr: String): String {
        val parts = mutableListOf<String>()
        var i = 0
        var expectNumber = true
        while (i < expr.length) {
            if (expectNumber) {
                val start = i
                if (expr[i] == '-') i++
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                val value = expr.substring(start, i).toDoubleOrNull()
                parts.add(if (value != null) displayFormat(value).replace("-", "−") else expr.substring(start, i))
                expectNumber = false
            } else {
                parts.add(symbol(expr[i]))
                i++
                expectNumber = true
            }
        }
        return parts.joinToString(" ")
    }

    private fun symbol(op: Char): String = when (op) {
        '+' -> "+"
        '-' -> "−"
        '*' -> "×"
        '/' -> "÷"
        else -> op.toString()
    }

    companion object {
        const val MAX_HISTORY = 100

        /** Integers print without decimals; fractions round to 10 places. */
        fun format(value: Double): String {
            if (!value.isFinite()) return "Error"
            if (value == 0.0) return "0"
            if (value == floor(value) && abs(value) < 1e15) {
                return value.toLong().toString()
            }
            return String.format(Locale.US, "%.10f", value)
                .trimEnd('0')
                .trimEnd('.')
        }
    }
}
