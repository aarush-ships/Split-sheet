package com.splitsheet.app.engine

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@JsonClass(generateAdapter = true)
data class ExportBundle(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val ledgers: List<ExportLedger>
)

@JsonClass(generateAdapter = true)
data class ExportLedger(
    val name: String,
    val currencyCode: String,
    val members: List<ExportMember>,
    val expenses: List<ExportExpense>,
    val settlements: List<ExportSettlement>
)

@JsonClass(generateAdapter = true)
data class ExportMember(
    val key: String,
    val name: String,
    val isSelf: Boolean,
    val colorIndex: Int,
    val upiId: String?
)

@JsonClass(generateAdapter = true)
data class ExportExpense(
    val title: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val category: String,
    val payerKey: String,
    val splitRule: String,
    val status: String,
    val recurrence: String,
    val isPinned: Boolean,
    val paymentMethod: String,
    val notes: String,
    val taxMinor: Long,
    val tipMinor: Long,
    val participantKeys: List<String>,
    val weightsByKey: Map<String, Long>,
    val iouDebtorKey: String?,
    val subItems: List<ExportSubItem>,
    val partialPayments: List<ExportPartialPayment>
)

@JsonClass(generateAdapter = true)
data class ExportSubItem(
    val title: String,
    val amountMinor: Long,
    val splitRule: String,
    val participantKeys: List<String>,
    val weightsByKey: Map<String, Long>,
    val iouDebtorKey: String?
)

@JsonClass(generateAdapter = true)
data class ExportPartialPayment(
    val fromKey: String,
    val toKey: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String
)

@JsonClass(generateAdapter = true)
data class ExportSettlement(
    val fromKey: String,
    val toKey: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String,
    val appliesToBalance: Boolean
)

data class TabularExportRow(
    val title: String,
    val dateEpochDay: Long,
    val category: ExpenseCategory,
    val payerName: String,
    val splitLabel: String,
    val amountMinor: Long,
    val status: ExpenseStatus,
    val paymentMethod: PaymentMethod,
    val notes: String
)

object CodecEngine {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val bundleAdapter = moshi.adapter(ExportBundle::class.java).indent("  ")
    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE

    fun encodeJson(bundle: ExportBundle): String = bundleAdapter.toJson(bundle)

    fun decodeJson(json: String): ExportBundle? = runCatching {
        bundleAdapter.fromJson(json)
    }.getOrNull()

    fun encodeCsv(rows: List<TabularExportRow>, currency: CurrencyCode): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Title,Category,Paid By,Split,Amount (${currency.code}),Status,Method,Notes")
        for (r in rows) {
            val date = LocalDate.ofEpochDay(r.dateEpochDay).format(isoDate)
            val amt = formatDecimalPlain(r.amountMinor)
            val cells = listOf(
                date,
                r.title,
                r.category.label,
                r.payerName,
                r.splitLabel,
                amt,
                r.status.label,
                r.paymentMethod.label,
                r.notes
            )
            sb.appendLine(cells.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    fun encodeMarkdown(
        ledgerName: String,
        rows: List<TabularExportRow>,
        currency: CurrencyCode
    ): String {
        val sb = StringBuilder()
        sb.appendLine("# $ledgerName")
        sb.appendLine()
        sb.appendLine("| Date | Expense | Category | Paid By | Split | Amount | Status | Notes |")
        sb.appendLine("| --- | --- | --- | --- | --- | ---: | --- | --- |")
        var total = 0L
        for (r in rows) {
            total += r.amountMinor
            val date = LocalDate.ofEpochDay(r.dateEpochDay).format(isoDate)
            val amt = currency.format(r.amountMinor)
            sb.appendLine(
                "| $date | ${escapeMd(r.title)} | ${r.category.label} | ${escapeMd(r.payerName)} | " +
                    "${escapeMd(r.splitLabel)} | $amt | ${r.status.label} | ${escapeMd(r.notes)} |"
            )
        }
        sb.appendLine()
        sb.appendLine("**Total:** ${currency.format(total)} (${rows.size} rows)")
        return sb.toString()
    }

    fun formatShortDate(epochDay: Long): String {
        val date = LocalDate.ofEpochDay(epochDay)
        val month = date.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        return "$month ${date.dayOfMonth}"
    }

    fun formatTimestamp(epochMillis: Long): String {
        val dt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
        val month = dt.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        val hr = dt.hour.toString().padStart(2, '0')
        val min = dt.minute.toString().padStart(2, '0')
        return "$month ${dt.dayOfMonth}, $hr:$min"
    }

    private fun formatDecimalPlain(minorUnits: Long): String {
        val neg = if (minorUnits < 0L) "-" else ""
        val absVal = kotlin.math.abs(minorUnits)
        val major = absVal / 100L
        val minor = (absVal % 100L).toString().padStart(2, '0')
        return "$neg$major.$minor"
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun escapeMd(value: String): String =
        value.replace("|", "\\|").replace("\n", " ").trim()
}
