package com.example.aospcalc

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/**
 * Pure Kotlin calculator state machine. No Android imports, so it is
 * fully unit-testable on the JVM (see CalculatorEngineTest).
 *
 * Operators are plain chars: '+', '-', '*', '/'. Display symbols are
 * the usual calculator glyphs (×, ÷, −) -- text only, no drawables.
 */
class CalculatorEngine {

    private var entry: String = "0"
    private var accumulator: Double? = null
    private var pendingOp: Char? = null

    /** True right after an operator key, before the next operand is typed. */
    private var awaitingOperand: Boolean = false

    /** True right after '=', before the next digit starts a new calculation. */
    private var evaluated: Boolean = false

    private var error: Boolean = false

    /** Small upper line, e.g. "12 + 3 =". Empty when nothing is pending. */
    var expression: String = ""
        private set

    val display: String
        get() = when {
            error -> "Error"
            awaitingOperand && accumulator != null -> format(accumulator!!)
            else -> entry
        }

    fun inputDigit(digit: Char) {
        if (!digit.isDigit()) return
        if (error) {
            reset()
            entry = digit.toString()
            return
        }
        if (evaluated) {
            accumulator = null
            pendingOp = null
            expression = ""
            evaluated = false
            awaitingOperand = false
            entry = digit.toString()
            return
        }
        if (awaitingOperand) {
            entry = digit.toString()
            awaitingOperand = false
            return
        }
        entry = when (entry) {
            "0" -> digit.toString()
            "-0" -> "-" + digit
            else -> if (entry.length < 16) entry + digit else entry
        }
    }

    fun inputDecimal() {
        if (error) {
            reset()
            entry = "0."
            return
        }
        if (evaluated) {
            accumulator = null
            pendingOp = null
            expression = ""
            evaluated = false
            awaitingOperand = false
            entry = "0."
            return
        }
        if (awaitingOperand) {
            entry = "0."
            awaitingOperand = false
            return
        }
        if (!entry.contains('.')) {
            entry += "."
        }
    }

    fun inputOperator(op: Char) {
        if (error || op !in "+-*/") return
        val value = entry.toDoubleOrNull() ?: return

        when {
            pendingOp != null && accumulator != null && !awaitingOperand -> {
                // Chained operation: 2 + 3 + ... computes 2+3 first.
                val result = apply(pendingOp!!, accumulator!!, value)
                if (result == null) {
                    enterError()
                    return
                }
                accumulator = result
                entry = format(result)
            }
            pendingOp == null -> {
                accumulator = value
            }
            else -> {
                // Operator pressed twice in a row (or right after '='):
                // just replace the pending operator below.
                if (evaluated) accumulator = value
            }
        }

        pendingOp = op
        awaitingOperand = true
        evaluated = false
        val acc = accumulator ?: return
        expression = "${format(acc)} ${symbol(op)}"
    }

    fun equals() {
        if (error) return
        val op = pendingOp ?: return
        val acc = accumulator ?: return
        val second = if (awaitingOperand) acc else entry.toDoubleOrNull() ?: return

        val result = apply(op, acc, second)
        if (result == null) {
            enterError()
            return
        }

        expression = "${format(acc)} ${symbol(op)} ${format(second)} ="
        entry = format(result)
        accumulator = result
        pendingOp = null
        awaitingOperand = false
        evaluated = true
    }

    fun clear() {
        reset()
    }

    fun backspace() {
        if (error) {
            reset()
            return
        }
        if (evaluated || awaitingOperand) return
        entry = entry.dropLast(1)
        if (entry.isEmpty() || entry == "-") {
            entry = "0"
        }
    }

    fun percent() {
        if (error) return
        val value = entry.toDoubleOrNull() ?: return
        val result = value / 100.0
        entry = format(result)
        if (evaluated) accumulator = result
        awaitingOperand = false
    }

    fun negate() {
        if (error) return
        val value = entry.toDoubleOrNull() ?: return
        val result = -value
        entry = format(result)
        if (evaluated) accumulator = result
    }

    private fun reset() {
        entry = "0"
        accumulator = null
        pendingOp = null
        awaitingOperand = false
        evaluated = false
        error = false
        expression = ""
    }

    private fun enterError() {
        error = true
        accumulator = null
        pendingOp = null
        awaitingOperand = false
        evaluated = false
        expression = ""
    }

    private fun apply(op: Char, a: Double, b: Double): Double? = when (op) {
        '+' -> a + b
        '-' -> a - b
        '*' -> a * b
        '/' -> if (b == 0.0) null else a / b
        else -> null
    }

    private fun symbol(op: Char): String = when (op) {
        '+' -> "+"
        '-' -> "−"
        '*' -> "×"
        '/' -> "÷"
        else -> op.toString()
    }

    companion object {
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
