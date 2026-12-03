package com.splitsheet.app.engine

import kotlin.math.abs

enum class CurrencyCode(val code: String, val symbol: String, val label: String) {
    INR("INR", "₹", "Indian Rupee (₹)"),
    USD("USD", "$", "US Dollar ($)"),
    EUR("EUR", "€", "Euro (€)"),
    GBP("GBP", "£", "British Pound (£)");

    fun format(minorUnits: Long, showPlus: Boolean = false, hideZeroDecimals: Boolean = true): String {
        val sign = when {
            minorUnits < 0 -> "-"
            showPlus && minorUnits > 0 -> "+"
            else -> ""
        }
        val absVal = abs(minorUnits)
        val major = absVal / 100L
        val minor = absVal % 100L
        val majorStr = if (this == INR) formatIndianGrouping(major) else formatWesternGrouping(major)
        return if (hideZeroDecimals && minor == 0L) {
            "$sign$symbol$majorStr"
        } else {
            val minorStr = minor.toString().padStart(2, '0')
            "$sign$symbol$majorStr.$minorStr"
        }
    }

    companion object {
        fun fromCode(code: String?): CurrencyCode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INR

        fun parseToMinorUnits(raw: String): Long? {
            val cleaned = raw.trim()
                .replace("₹", "")
                .replace("$", "")
                .replace("€", "")
                .replace("£", "")
                .replace(",", "")
                .replace(" ", "")
            if (cleaned.isEmpty()) return null
            val neg = cleaned.startsWith("-")
            val body = if (neg) cleaned.substring(1) else cleaned
            if (body.isEmpty()) return null

            val parts = body.split(".")
            if (parts.size > 2) return null
            val majorPart = parts[0].ifEmpty { "0" }
            if (!majorPart.all { it.isDigit() }) return null
            val major = majorPart.toLongOrNull() ?: return null

            val minor = if (parts.size == 2) {
                val dec = parts[1]
                if (!dec.all { it.isDigit() }) return null
                when (dec.length) {
                    0 -> 0L
                    1 -> dec.toLong() * 10L
                    else -> dec.substring(0, 2).toLong()
                }
            } else {
                0L
            }
            val total = major * 100L + minor
            return if (neg) -total else total
        }

        private fun formatWesternGrouping(value: Long): String {
            val s = value.toString()
            if (s.length <= 3) return s
            val sb = StringBuilder()
            val rem = s.length % 3
            if (rem > 0) {
                sb.append(s, 0, rem)
                sb.append(',')
            }
            var i = rem
            while (i < s.length) {
                if (i > rem) sb.append(',')
                sb.append(s, i, i + 3)
                i += 3
            }
            return sb.toString()
        }

        private fun formatIndianGrouping(value: Long): String {
            val s = value.toString()
            if (s.length <= 3) return s
            val last3 = s.substring(s.length - 3)
            val rest = s.substring(0, s.length - 3)
            val sb = StringBuilder()
            val rem = rest.length % 2
            if (rem > 0) {
                sb.append(rest, 0, rem)
                if (rest.length > rem) sb.append(',')
            }
            var i = rem
            while (i < rest.length) {
                if (i > rem) sb.append(',')
                sb.append(rest, i, i + 2)
                i += 2
            }
            sb.append(',').append(last3)
            return sb.toString()
        }
    }
}

enum class ExpenseStatus(val label: String) {
    PENDING("Pending"),
    SETTLED("Settled"),
    PARTIAL("Partial"),
    FLAGGED("Flagged"),
    REIMBURSABLE("Reimbursable"),
    WAIVED("Waived / Gift");

    fun nextCycle(): ExpenseStatus = when (this) {
        PENDING -> SETTLED
        SETTLED -> PARTIAL
        PARTIAL -> FLAGGED
        FLAGGED -> REIMBURSABLE
        REIMBURSABLE -> WAIVED
        WAIVED -> PENDING
    }

    val countsInDebt: Boolean
        get() = this == PENDING || this == PARTIAL || this == FLAGGED
}

enum class ExpenseCategory(val label: String, val tag: String) {
    GROCERIES("Groceries", "groceries"),
    DINING("Dining", "dining"),
    RENT("Rent", "rent"),
    TRAVEL("Travel", "travel"),
    UTILITIES("Utilities", "utilities"),
    SUBSCRIPTIONS("Subscriptions", "subscriptions"),
    HOME("Home", "home"),
    FUN("Fun", "fun");

    companion object {
        fun fromTagOrKeyword(token: String): ExpenseCategory? {
            val t = token.lowercase().removePrefix("#")
            return when (t) {
                "groceries", "grocery", "mart", "blinkit", "zepto", "instamart", "milk", "veggies", "supermarket" -> GROCERIES
                "dining", "dinner", "lunch", "breakfast", "food", "coffee", "cafe", "zomato", "swiggy", "restaurant", "drinks" -> DINING
                "rent", "lease", "deposit", "landlord" -> RENT
                "travel", "uber", "ola", "cab", "taxi", "flight", "train", "fuel", "petrol", "hotel", "airbnb", "trip" -> TRAVEL
                "utilities", "wifi", "internet", "electricity", "power", "water", "gas", "bill", "broadband" -> UTILITIES
                "subscriptions", "subs", "netflix", "spotify", "icloud", "youtube", "prime", "ott" -> SUBSCRIPTIONS
                "home", "house", "cleaning", "maid", "laundry", "furniture", "ikea", "repair", "supplies" -> HOME
                "fun", "movie", "movies", "concert", "tickets", "bowling", "party", "bar", "games" -> FUN
                else -> entries.firstOrNull { it.name.equals(t, ignoreCase = true) || it.label.equals(t, ignoreCase = true) }
            }
        }
    }
}

enum class SplitRule(val label: String, val shortLabel: String) {
    EQUAL("Equal Split", "50/50"),
    EXACT("Exact Amounts", "Custom"),
    PERCENTAGE("Percentages", "Custom"),
    RATIO("Ratio / Shares", "Custom"),
    IOU("100% IOU", "100% IOU");

    fun pillLabel(memberCount: Int): String = when (this) {
        EQUAL -> if (memberCount <= 2) "50/50" else "1/$memberCount"
        EXACT, PERCENTAGE, RATIO -> "Custom"
        IOU -> "100% IOU"
    }
}

enum class RecurrenceInterval(val label: String) {
    NONE("One-time"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class LedgerTab(val label: String) {
    ALL("All"),
    UNSETTLED("Unsettled"),
    RECURRING("Recurring"),
    FLAGGED("Flagged"),
    BY_PERSON("By Person"),
    SETTLEMENTS("Settlements")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class OptionalColumn(val label: String) {
    NOTES("Notes"),
    NET_IMPACT("Your Net"),
    PAYMENT_METHOD("Method")
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CARD("Card"),
    CASH("Cash"),
    BANK("Bank")
}

enum class MemberAvatarStyle(val label: String, val subtitle: String) {
    MONOGRAM("Monogram", "Flat tinted circle with initials"),
    NAME_PILL("Name Pill", "Notion-style label, zero circles"),
    PHOTO("Photo", "Local photo with monogram fallback"),
    MINIMAL_RING("Minimal Ring", "Monochrome outline ring")
}
