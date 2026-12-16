package com.example.aospcalc

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

/**
 * Pure framework activity: android.app.Activity (NOT ComponentActivity),
 * android.widget.* only. All arithmetic lives in CalculatorEngine
 * (pure Kotlin, unit-tested); this class only wires buttons to it.
 */
class MainActivity : Activity() {

    private val engine = CalculatorEngine()
    private lateinit var displayText: TextView
    private lateinit var expressionText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        displayText = findViewById(R.id.displayText)
        expressionText = findViewById(R.id.expressionText)

        val digits = mapOf(
            R.id.btn0 to '0',
            R.id.btn1 to '1',
            R.id.btn2 to '2',
            R.id.btn3 to '3',
            R.id.btn4 to '4',
            R.id.btn5 to '5',
            R.id.btn6 to '6',
            R.id.btn7 to '7',
            R.id.btn8 to '8',
            R.id.btn9 to '9'
        )
        for ((id, digit) in digits) {
            findViewById<Button>(id).setOnClickListener {
                engine.inputDigit(digit)
                update()
            }
        }

        findViewById<Button>(R.id.btnDot).setOnClickListener {
            engine.inputDecimal()
            update()
        }
        findViewById<Button>(R.id.btnPlus).setOnClickListener {
            engine.inputOperator('+')
            update()
        }
        findViewById<Button>(R.id.btnMinus).setOnClickListener {
            engine.inputOperator('-')
            update()
        }
        findViewById<Button>(R.id.btnMultiply).setOnClickListener {
            engine.inputOperator('*')
            update()
        }
        findViewById<Button>(R.id.btnDivide).setOnClickListener {
            engine.inputOperator('/')
            update()
        }
        findViewById<Button>(R.id.btnEquals).setOnClickListener {
            engine.equals()
            update()
        }
        findViewById<Button>(R.id.btnClear).setOnClickListener {
            engine.clear()
            update()
        }
        findViewById<Button>(R.id.btnDelete).setOnClickListener {
            engine.backspace()
            update()
        }
        findViewById<Button>(R.id.btnPercent).setOnClickListener {
            engine.percent()
            update()
        }
        findViewById<Button>(R.id.btnNegate).setOnClickListener {
            engine.negate()
            update()
        }

        update()
    }

    private fun update() {
        displayText.text = engine.display
        expressionText.text = engine.expression
    }
}
