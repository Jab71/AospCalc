package com.example.aospcalc

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** One journal record: spaced expression as shown, result in internal dot form. */
data class HistoryEntry(val expression: String, val result: String)

/**
 * Pure Kotlin calculator state machine. No Android imports, so it is
 * fully unit-testable on the JVM (see CalculatorEngineTest).
 *
 * UI model (like a stock Android calculator):
 *  - [input]   -- the whole expression being typed, e.g. "12+3×4"
 *  - [output]  -- live preview result, e.g. "= 14" ("" when not computable)
 *  - [history] -- last completed calculation, e.g. "12 + 3 =" ("" if none)
 *  - [historyEntries] -- journal buffer, newest first (max 100)
 *
 * Internally operators are plain chars '+', '-', '*', '/', '^'; the
 * getters render them as calculator glyphs (×, ÷, −) -- text only.
 * Evaluation is a recursive-descent parser with parentheses, implicit
 * multiplication (2π, 3(2+1)), exponentiation (right-associative),
 * postfix factorial and functions. Trigonometric functions work in
 * degrees, like the stock calculator.
 */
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
            if (isPlainNumber(raw)) return ""
            val value = evaluate(raw) ?: return ""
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
            // Right after an operator / '(' / ')' / constant: begin the
            // next operand (implicit multiplication in the parser).
            if (raw.length < 48) raw += digit
            return
        }
        val token = raw.substring(range)
        raw = when (token) {
            "0" -> raw.substring(0, range.first) + digit
            "-0" -> raw.substring(0, range.first) + "-" + digit
            else -> if (token.length < 16 && raw.length < 48) raw + digit else raw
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
        if (error || op !in "+-*/^") return
        if (evaluated) {
            evaluated = false
            if (raw.length < 48) raw += op
            return
        }
        if (raw == "-") return
        // Drop a dangling unary minus, then a trailing operator, so
        // pressing a new operator replaces the previous one: 5 + − 3.
        var s = raw
        if (s.length > 1 && s.last() == '-' && s[s.length - 2] in "+-*/^") {
            s = s.dropLast(1)
        }
        if (s.length > 1 && s.last() in "+-*/^") {
            s = s.dropLast(1)
        }
        raw = s + op
    }

    fun inputLeftParen() = insertText("(")

    fun inputRightParen() {
        if (error || evaluated) return
        val unmatched = raw.count { it == '(' } - raw.count { it == ')' }
        val last = raw.lastOrNull() ?: return
        val canClose = last.isDigit() || last == ')' || last == '!' || last == 'π' || last == 'e'
        if (unmatched > 0 && canClose) {
            raw += ")"
        }
    }

    fun inputConstant(symbol: String) = insertText(symbol)

    /** Inserts a function call opener, e.g. inputFunction("sin") -> "sin(". */
    fun inputFunction(name: String) {
        insertText(if (name == "sqrt") "√(" else "$name(")
    }

    fun inputTenPower() = insertText("10^(")

    fun inputFactorial() {
        if (error) return
        if (evaluated) {
            if (raw.length < 48) {
                raw += "!"
                evaluated = false
            }
            return
        }
        val last = raw.lastOrNull() ?: return
        if (last.isDigit() || last == ')' || last == '!' || last == 'π' || last == 'e') {
            if (raw.length < 48) raw += "!"
        }
    }

    fun equals() {
        if (error) return
        val expr = normalize(raw)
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
        var s = raw
        val funcParen = Regex("(asin|acos|atan|sin|cos|tan|ln|log|abs|√)\\($").find(s)
        s = when {
            funcParen != null -> s.dropLast(funcParen.value.length)
            s.isNotEmpty() && s.last() in 'a'..'z' -> s.dropLastWhile { it in 'a'..'z' }
            s.isNotEmpty() -> s.dropLast(1)
            else -> s
        }
        raw = if (s.isEmpty() || s == "-") "0" else s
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

    private fun insertText(text: String) {
        if (error) return
        if (evaluated) {
            startNew(text)
            return
        }
        if (raw == "0") {
            raw = text
            return
        }
        if (raw.length + text.length <= 48) {
            raw += text
        }
    }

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
        if (i >= 0 && raw[i] == '-' && (i == 0 || raw[i - 1] in "+-*/^(")) {
            start = i
        }
        return start until raw.length
    }

    private fun isPlainNumber(s: String): Boolean {
        val body = s.removePrefix("-")
        return body.isNotEmpty() && body.all { it.isDigit() || it == '.' }
    }

    /**
     * Drops trailing operators / openers / function names and closes any
     * unclosed parentheses, so partial input previews like "sin(30".
     */
    private fun normalize(expr: String): String {
        var e = expr
        while (e.isNotEmpty()) {
            val last = e.last()
            when {
                last in "+-*/^(" -> e = e.dropLast(1)
                last in 'a'..'z' -> {
                    val word = e.takeLastWhile { it in 'a'..'z' }
                    if (word in FUNCTION_NAMES) e = e.dropLast(word.length) else return e
                }
                else -> break
            }
        }
        if (e.isEmpty()) return e
        val diff = e.count { it == '(' } - e.count { it == ')' }
        if (diff > 0) e += ")".repeat(diff)
        return e
    }

    // -- tokeniser + recursive-descent parser ---------------------------

    private sealed interface Token {
        data class Num(val value: Double) : Token
        data class Op(val c: Char) : Token
        data class Func(val name: String) : Token
        object LParen : Token
        object RParen : Token
        object Factorial : Token
    }

    private fun tokenize(e: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < e.length) {
            val c = e[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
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
                    tokens.add(Token.Num(e.substring(start, i).toDoubleOrNull() ?: return null))
                }
                c == 'π' -> {
                    tokens.add(Token.Num(PI))
                    i++
                }
                c == '√' -> {
                    tokens.add(Token.Func("sqrt"))
                    i++
                }
                c in 'a'..'z' -> {
                    val func = FUNCTION_NAMES.firstOrNull { e.startsWith(it, i) }
                    when {
                        func != null -> {
                            tokens.add(Token.Func(func))
                            i += func.length
                        }
                        c == 'e' -> {
                            tokens.add(Token.Num(Math.E))
                            i++
                        }
                        else -> return null
                    }
                }
                c in "+-*/^" -> {
                    tokens.add(Token.Op(c))
                    i++
                }
                c == '(' -> {
                    tokens.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                c == '!' -> {
                    tokens.add(Token.Factorial)
                    i++
                }
                else -> return null
            }
        }
        return tokens
    }

    private inner class Parser(private val tokens: List<Token>) {
        private var pos = 0

        private fun peek(): Token? = tokens.getOrNull(pos)

        fun atEnd(): Boolean = pos >= tokens.size

        fun parseExpression(): Double? {
            var value = parseTerm() ?: return null
            while (true) {
                val t = peek() as? Token.Op ?: return value
                if (t.c != '+' && t.c != '-') return value
                pos++
                val rhs = parseTerm() ?: return null
                value = if (t.c == '+') value + rhs else value - rhs
            }
        }

        fun parseTerm(): Double? {
            var value = parsePower() ?: return null
            while (true) {
                val t = peek()
                when {
                    t is Token.Op && (t.c == '*' || t.c == '/') -> {
                        pos++
                        val rhs = parsePower() ?: return null
                        if (t.c == '/' && rhs == 0.0) return null
                        value = if (t.c == '*') value * rhs else value / rhs
                    }
                    // Implicit multiplication: 2π, 3(2+1), (2)(3), 3sin(0)
                    t is Token.Num || t is Token.Func || t is Token.LParen -> {
                        val rhs = parsePower() ?: return null
                        value *= rhs
                    }
                    else -> return value
                }
            }
        }

        fun parsePower(): Double? {
            val base = parsePostfix() ?: return null
            val t = peek() as? Token.Op ?: return base
            if (t.c != '^') return base
            pos++
            val exponent = parsePower() ?: return null
            val result = base.pow(exponent)
            return if (result.isFinite()) result else null
        }

        fun parsePostfix(): Double? {
            var value = parseUnary() ?: return null
            while (peek() == Token.Factorial) {
                pos++
                value = factorial(value) ?: return null
            }
            return value
        }

        fun parseUnary(): Double? {
            val t = peek() as? Token.Op
            if (t != null && (t.c == '-' || t.c == '+')) {
                pos++
                val value = parseUnary() ?: return null
                return if (t.c == '-') -value else value
            }
            return parsePrimary()
        }

        fun parsePrimary(): Double? {
            return when (val t = peek()) {
                is Token.Num -> {
                    pos++
                    t.value
                }
                is Token.Func -> {
                    pos++
                    if (peek() !is Token.LParen) return null
                    pos++
                    val arg = parseExpression() ?: return null
                    consumeClosingParen()
                    applyFunction(t.name, arg)
                }
                is Token.LParen -> {
                    pos++
                    val value = parseExpression() ?: return null
                    consumeClosingParen()
                    value
                }
                else -> null
            }
        }

        private fun consumeClosingParen() {
            if (peek() is Token.RParen) pos++
        }
    }

    private fun applyFunction(name: String, arg: Double): Double? {
        val result = when (name) {
            "sin" -> sin(Math.toRadians(arg))
            "cos" -> cos(Math.toRadians(arg))
            "tan" -> {
                val normalized = ((arg % 180.0) + 180.0) % 180.0
                if (abs(normalized - 90.0) < 1e-9) return null
                tan(Math.toRadians(arg))
            }
            "asin" -> if (arg in -1.0..1.0) Math.toDegrees(asin(arg)) else return null
            "acos" -> if (arg in -1.0..1.0) Math.toDegrees(acos(arg)) else return null
            "atan" -> Math.toDegrees(atan(arg))
            "ln" -> if (arg > 0.0) ln(arg) else return null
            "log" -> if (arg > 0.0) log10(arg) else return null
            "sqrt" -> if (arg >= 0.0) sqrt(arg) else return null
            "abs" -> abs(arg)
            else -> return null
        }
        return if (result.isFinite()) result else null
    }

    private fun factorial(v: Double): Double? {
        if (v < 0.0 || v > 170.0 || v != floor(v)) return null
        var result = 1.0
        var i = 2.0
        while (i <= v) {
            result *= i
            i++
        }
        return result
    }

    /** Evaluates a complete expression; null on malformed input, ÷0 or domain errors. */
    private fun evaluate(expr: String): Double? {
        val e = normalize(expr)
        if (e.isEmpty()) return null
        val tokens = tokenize(e) ?: return null
        if (tokens.isEmpty()) return null
        val parser = Parser(tokens)
        val value = parser.parseExpression() ?: return null
        if (!parser.atEnd()) return null
        return if (value.isFinite()) value else null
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
        val tokens = tokenize(expr) ?: return pretty(expr)
        val sb = StringBuilder()
        var expectOperand = true
        for (token in tokens) {
            when (token) {
                is Token.Num -> {
                    if (!expectOperand) sb.append("×")
                    sb.append(displayFormat(token.value).replace("-", "−"))
                    expectOperand = false
                }
                is Token.Func -> {
                    if (!expectOperand) sb.append("×")
                    sb.append(if (token.name == "sqrt") "√" else token.name)
                    expectOperand = true
                }
                is Token.LParen -> {
                    if (!expectOperand) sb.append("×")
                    sb.append("(")
                    expectOperand = true
                }
                is Token.RParen -> {
                    sb.append(")")
                    expectOperand = false
                }
                is Token.Factorial -> sb.append("!")
                is Token.Op -> {
                    if (expectOperand) {
                        if (token.c == '-') sb.append("−")
                    } else {
                        sb.append(" ").append(symbol(token.c)).append(" ")
                        expectOperand = true
                    }
                }
            }
        }
        return sb.toString().trim()
    }

    private fun symbol(op: Char): String = when (op) {
        '+' -> "+"
        '-' -> "−"
        '*' -> "×"
        '/' -> "÷"
        '^' -> "^"
        else -> op.toString()
    }

    companion object {
        const val MAX_HISTORY = 100

        private val FUNCTION_NAMES = listOf(
            "asin", "acos", "atan", "sin", "cos", "tan", "abs", "log", "ln"
        )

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
