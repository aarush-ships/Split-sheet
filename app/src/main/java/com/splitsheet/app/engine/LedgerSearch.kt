package com.splitsheet.app.engine

/** Case-insensitive match of a search query against an expense's text fields. */
object LedgerSearch {
    fun matches(
        query: String,
        title: String,
        notes: String,
        categoryLabel: String,
        payerName: String?
    ): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return title.contains(q, ignoreCase = true) ||
            notes.contains(q, ignoreCase = true) ||
            categoryLabel.contains(q, ignoreCase = true) ||
            (payerName?.contains(q, ignoreCase = true) == true)
    }
}
