package com.example.aospcalc

/**
 * Serialises the history buffer into one plain string for
 * SharedPreferences: one entry per line, "expression<TAB>result".
 * Expressions/results never contain tabs or newlines by construction.
 * Pure Kotlin -- unit-tested without Android.
 */
object HistoryCodec {

    const val PREFS_NAME = "aosp_calc_history"
    const val PREFS_KEY = "entries_v1"

    fun encode(entries: List<HistoryEntry>): String =
        entries.joinToString("\n") { "${it.expression}\t${it.result}" }

    fun decode(data: String?): List<HistoryEntry> {
        if (data.isNullOrEmpty()) return emptyList()
        return data.lines()
            .mapNotNull { line ->
                val parts = line.split("\t")
                if (parts.size == 2) HistoryEntry(parts[0], parts[1]) else null
            }
            .take(CalculatorEngine.MAX_HISTORY)
    }
}
