package com.example.aospcalc

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast

/**
 * Pure framework activity: android.app.Activity (NOT ComponentActivity),
 * android.widget.* only. All arithmetic lives in CalculatorEngine
 * (pure Kotlin, unit-tested); this class only wires buttons to it and
 * mirrors its three lines: history / input / output.
 */
class MainActivity : Activity() {

    private val engine = CalculatorEngine()
    private lateinit var historyText: TextView
    private lateinit var inputText: TextView
    private lateinit var outputText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        historyText = findViewById(R.id.historyText)
        inputText = findViewById(R.id.inputText)
        outputText = findViewById(R.id.outputText)
        applySystemBarInsets(findViewById(R.id.rootLayout))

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
        findViewById<Button>(R.id.btnSqrt).setOnClickListener {
            engine.sqrt()
            update()
        }
        findViewById<ImageButton>(R.id.btnHistory).setOnClickListener {
            val text = engine.history.ifEmpty { getString(R.string.history_empty) }
            Toast.makeText(this, text, Toast.LENGTH_LONG).show()
        }

        update()
    }

    /**
     * Edge-to-edge fix (targetSdk 35): pad the root layout by the system
     * bar insets on top of its XML padding, so the keypad never slides
     * under the firmware navigation bar and the top row never slides
     * under the status bar / notification shade. Pure framework API.
     */
    private fun applySystemBarInsets(root: View) {
        val baseLeft = root.paddingLeft
        val baseTop = root.paddingTop
        val baseRight = root.paddingRight
        val baseBottom = root.paddingBottom
        root.setOnApplyWindowInsetsListener { view, insets ->
            var left = 0
            var top = 0
            var right = 0
            var bottom = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                left = bars.left
                top = bars.top
                right = bars.right
                bottom = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                val bars = insets.systemWindowInsets
                left = bars.left
                top = bars.top
                right = bars.right
                bottom = bars.bottom
            }
            view.setPadding(
                baseLeft + left,
                baseTop + top,
                baseRight + right,
                baseBottom + bottom
            )
            insets
        }
        root.requestApplyInsets()
    }

    private fun update() {
        historyText.text = engine.history
        inputText.text = engine.input
        outputText.text = engine.output
    }
}
