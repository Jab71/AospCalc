package com.example.aospcalc

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ListView
import android.widget.SimpleAdapter
import android.widget.TextView

/**
 * History journal: every completed calculation, newest first.
 * Tap a row to send its result back to the calculator as the new
 * input; the bottom button clears the whole journal (persisted storage
 * included). Framework widgets only, no custom drawables/styles.
 */
class HistoryActivity : Activity() {

    private lateinit var entries: MutableList<HistoryEntry>
    private lateinit var rows: MutableList<Map<String, String>>
    private lateinit var adapter: SimpleAdapter
    private lateinit var emptyText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        applySystemBarInsets(findViewById(R.id.rootLayout))

        val prefs = getSharedPreferences(HistoryCodec.PREFS_NAME, MODE_PRIVATE)
        entries = HistoryCodec.decode(prefs.getString(HistoryCodec.PREFS_KEY, null))
            .toMutableList()
        rows = entries.map { entry ->
            mapOf(
                "expr" to entry.expression,
                "result" to "= " + entry.result.replace('.', ',')
            )
        }.toMutableList()

        emptyText = findViewById(R.id.emptyText)
        val listView = findViewById<ListView>(R.id.historyList)
        adapter = SimpleAdapter(
            this,
            rows,
            R.layout.item_history,
            arrayOf("expr", "result"),
            intArrayOf(R.id.exprText, R.id.resultText)
        )
        listView.adapter = adapter
        updateEmptyState()

        listView.setOnItemClickListener { _, _, position, _ ->
            val result = Intent().putExtra(EXTRA_RESULT, entries[position].result)
            setResult(RESULT_OK, result)
            finish()
        }

        findViewById<Button>(R.id.btnClearHistory).setOnClickListener {
            entries.clear()
            rows.clear()
            adapter.notifyDataSetChanged()
            prefs.edit().remove(HistoryCodec.PREFS_KEY).apply()
            updateEmptyState()
        }
    }

    private fun updateEmptyState() {
        emptyText.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        findViewById<ListView>(R.id.historyList).visibility =
            if (entries.isEmpty()) View.GONE else View.VISIBLE
    }

    companion object {
        const val EXTRA_RESULT = "result"
    }
}
