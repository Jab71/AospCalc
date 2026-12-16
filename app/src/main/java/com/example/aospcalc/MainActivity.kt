package com.example.aospcalc

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView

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
            startActivityForResult(Intent(this, HistoryActivity::class.java), REQUEST_HISTORY)
        }

        update()
    }

    @Deprecated("Legacy framework result API: no AndroidX in this app")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_HISTORY && resultCode == RESULT_OK) {
            data?.getStringExtra(HistoryActivity.EXTRA_RESULT)?.let { engine.loadResult(it) }
            update()
        }
    }

    override fun onPause() {
        super.onPause()
        saveHistory()
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
        update()
    }

    /** Persists the journal buffer so it survives process death. */
    private fun saveHistory() {
        getSharedPreferences(HistoryCodec.PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putString(HistoryCodec.PREFS_KEY, HistoryCodec.encode(engine.historyEntries))
            .apply()
    }

    private fun loadHistory() {
        val prefs = getSharedPreferences(HistoryCodec.PREFS_NAME, MODE_PRIVATE)
        engine.restoreHistory(HistoryCodec.decode(prefs.getString(HistoryCodec.PREFS_KEY, null)))
    }

    private fun update() {
        historyText.text = engine.history
        inputText.text = engine.input
        outputText.text = engine.output
    }

    companion object {
        private const val REQUEST_HISTORY = 1001
    }
}
