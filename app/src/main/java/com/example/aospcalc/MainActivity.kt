package com.example.aospcalc

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ListView
import android.widget.SimpleAdapter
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
    private lateinit var historyPanel: View
    private lateinit var historyScrim: View
    private lateinit var historyList: ListView
    private lateinit var historyEmpty: TextView
    private var historyPanelOpen = false
    private lateinit var sciencePanel: View
    private var scienceOpen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        historyText = findViewById(R.id.historyText)
        inputText = findViewById(R.id.inputText)
        outputText = findViewById(R.id.outputText)
        applySystemBarInsets(findViewById(R.id.rootLayout))
        historyPanel = findViewById(R.id.historyPanel)
        historyScrim = findViewById(R.id.historyScrim)
        historyList = findViewById(R.id.historyList)
        historyEmpty = findViewById(R.id.historyEmpty)
        sciencePanel = findViewById(R.id.sciencePanel)
        setupHistoryPanel()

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
            toggleSciencePanel()
        }
        findViewById<Button>(R.id.btnParenL).setOnClickListener {
            engine.inputLeftParen()
            update()
        }
        findViewById<Button>(R.id.btnParenR).setOnClickListener {
            engine.inputRightParen()
            update()
        }
        findViewById<Button>(R.id.btnPi).setOnClickListener {
            engine.inputConstant("π")
            update()
        }
        findViewById<Button>(R.id.btnConstE).setOnClickListener {
            engine.inputConstant("e")
            update()
        }
        findViewById<Button>(R.id.btnSquare).setOnClickListener {
            engine.inputOperator('^')
            engine.inputDigit('2')
            update()
        }
        findViewById<Button>(R.id.btnPower).setOnClickListener {
            engine.inputOperator('^')
            update()
        }
        findViewById<Button>(R.id.btnSin).setOnClickListener {
            engine.inputFunction("sin")
            update()
        }
        findViewById<Button>(R.id.btnCos).setOnClickListener {
            engine.inputFunction("cos")
            update()
        }
        findViewById<Button>(R.id.btnTan).setOnClickListener {
            engine.inputFunction("tan")
            update()
        }
        findViewById<Button>(R.id.btnLn).setOnClickListener {
            engine.inputFunction("ln")
            update()
        }
        findViewById<Button>(R.id.btnLog).setOnClickListener {
            engine.inputFunction("log")
            update()
        }
        findViewById<Button>(R.id.btnSqrtFunc).setOnClickListener {
            engine.inputFunction("sqrt")
            update()
        }
        findViewById<Button>(R.id.btnAsin).setOnClickListener {
            engine.inputFunction("asin")
            update()
        }
        findViewById<Button>(R.id.btnAcos).setOnClickListener {
            engine.inputFunction("acos")
            update()
        }
        findViewById<Button>(R.id.btnAtan).setOnClickListener {
            engine.inputFunction("atan")
            update()
        }
        findViewById<Button>(R.id.btnFactorial).setOnClickListener {
            engine.inputFactorial()
            update()
        }
        findViewById<Button>(R.id.btnAbs).setOnClickListener {
            engine.inputFunction("abs")
            update()
        }
        findViewById<Button>(R.id.btnTenPower).setOnClickListener {
            engine.inputTenPower()
            update()
        }
        findViewById<ImageButton>(R.id.btnHistory).setOnClickListener {
            openHistoryPanel()
        }

        update()
    }

    @Deprecated("Framework back handling without AndroidX")
    override fun onBackPressed() {
        if (historyPanelOpen) {
            closeHistoryPanel()
        } else {
            super.onBackPressed()
        }
    }

    private fun toggleSciencePanel() {
        scienceOpen = !scienceOpen
        sciencePanel.visibility = if (scienceOpen) View.VISIBLE else View.GONE
        if (scienceOpen) {
            sciencePanel.translationY = -24f * resources.displayMetrics.density
            sciencePanel.animate().translationY(0f).setDuration(200L).start()
        }
    }

    private fun setupHistoryPanel() {
        historyList.setOnItemClickListener { _, _, position, _ ->
            engine.loadResult(engine.historyEntries[position].result)
            closeHistoryPanel()
            update()
        }
        findViewById<Button>(R.id.btnClearHistory).setOnClickListener {
            engine.clearHistory()
            saveHistory()
            refreshHistoryPanel()
        }
        findViewById<ImageButton>(R.id.btnCloseHistory).setOnClickListener {
            closeHistoryPanel()
        }
        historyScrim.setOnClickListener {
            closeHistoryPanel()
        }
    }

    private fun refreshHistoryPanel() {
        val entries = engine.historyEntries
        val rows = entries.map { entry ->
            mapOf(
                "expr" to entry.expression,
                "result" to "= " + entry.result.replace('.', ',')
            )
        }
        historyList.adapter = SimpleAdapter(
            this,
            rows,
            R.layout.item_history,
            arrayOf("expr", "result"),
            intArrayOf(R.id.exprText, R.id.resultText)
        )
        historyEmpty.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        historyList.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun openHistoryPanel() {
        if (historyPanelOpen) return
        refreshHistoryPanel()
        historyScrim.visibility = View.VISIBLE
        historyPanel.visibility = View.VISIBLE
        historyPanel.translationX = -panelWidthPx()
        historyPanel.animate().translationX(0f).setDuration(250L).start()
        historyPanelOpen = true
    }

    private fun closeHistoryPanel() {
        if (!historyPanelOpen) return
        historyPanelOpen = false
        historyPanel.animate()
            .translationX(-panelWidthPx())
            .setDuration(200L)
            .withEndAction {
                historyPanel.visibility = View.GONE
                historyScrim.visibility = View.GONE
            }
            .start()
    }

    private fun panelWidthPx(): Float {
        val lp = historyPanel.layoutParams as? ViewGroup.MarginLayoutParams
        return (lp?.width ?: 0).toFloat()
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

}
