package com.splitsheet.app.engine

data class ParsedQuickExpense(
    val title: String,
    val amountMinor: Long?,
    val payerId: Long?,
    val payerName: String?,
    val splitRule: SplitRule,
    val ratioWeights: List<Long> = emptyList(),
    val iouTargetId: Long? = null,
    val category: ExpenseCategory,
    val rawText: String
)

object QuickAddParser {

    private val hashtagRegex = Regex("#([A-Za-z0-9_]+)")
    private val paidByRegex = Regex("""(?i)\b(?:paid\s+by|by)\s+([A-Za-z][A-Za-z0-9_-]*)\b""")
    private val iouRegex = Regex("""(?i)\b(?:100%\s*iou|iou|for)\s+([A-Za-z][A-Za-z0-9_-]*)\b""")
    private val ratioRegex = Regex("""\b(\d{1,2})\s*:\s*(\d{1,2})(?:\s*:\s*(\d{1,2}))?\b""")
    private val percentPairRegex = Regex("""\b(\d{1,2})\s*/\s*(\d{1,2})\b""")
    private val amountRegex = Regex("""(?:^|\s)([₹$€£]?\d[\d,]*(?:\.\d{1,2})?)(?=\s|$)""")

    fun parse(input: String, members: List<MemberRef>): ParsedQuickExpense {
        var working = input.trim()
        if (working.isEmpty()) {
            return ParsedQuickExpense(
                title = "",
                amountMinor = null,
                payerId = members.firstOrNull { it.isSelf }?.id ?: members.firstOrNull()?.id,
                payerName = members.firstOrNull { it.isSelf }?.name ?: members.firstOrNull()?.name,
                splitRule = SplitRule.EQUAL,
                category = ExpenseCategory.DINING,
                rawText = input
            )
        }

        var category: ExpenseCategory? = null
        val tagMatch = hashtagRegex.find(working)
        if (tagMatch != null) {
            category = ExpenseCategory.fromTagOrKeyword(tagMatch.groupValues[1])
            working = working.removeRange(tagMatch.range).trim()
        }

        var payer: MemberRef? = null
        val paidByMatch = paidByRegex.find(working)
        if (paidByMatch != null) {
            val token = paidByMatch.groupValues[1]
            payer = matchMember(token, members)
            working = working.removeRange(paidByMatch.range).trim()
        }

        var splitRule = SplitRule.EQUAL
        var ratios = emptyList<Long>()
        var iouTarget: MemberRef? = null

        val iouMatch = iouRegex.find(working)
        if (iouMatch != null) {
            val candidate = matchMember(iouMatch.groupValues[1], members)
            if (candidate != null || iouMatch.value.lowercase().contains("iou")) {
                splitRule = SplitRule.IOU
                iouTarget = candidate
                working = working.removeRange(iouMatch.range).trim()
            }
        }

        if (splitRule == SplitRule.EQUAL) {
            val ratioMatch = ratioRegex.find(working)
            if (ratioMatch != null) {
                val parsed = listOfNotNull(
                    ratioMatch.groupValues[1].toLongOrNull(),
                    ratioMatch.groupValues[2].toLongOrNull(),
                    ratioMatch.groupValues[3].takeIf { it.isNotEmpty() }?.toLongOrNull()
                )
                if (parsed.size >= 2 && parsed.all { it > 0L }) {
                    splitRule = SplitRule.RATIO
                    ratios = parsed
                    working = working.removeRange(ratioMatch.range).trim()
                }
            }
        }

        if (splitRule == SplitRule.EQUAL) {
            val pctMatch = percentPairRegex.find(working)
            if (pctMatch != null) {
                val a = pctMatch.groupValues[1].toLongOrNull() ?: 0L
                val b = pctMatch.groupValues[2].toLongOrNull() ?: 0L
                if (a == 50L && b == 50L) {
                    splitRule = SplitRule.EQUAL
                    working = working.removeRange(pctMatch.range).trim()
                } else if (a + b == 100L && a > 0L && b > 0L) {
                    splitRule = SplitRule.PERCENTAGE
                    ratios = listOf(a * 100L, b * 100L)
                    working = working.removeRange(pctMatch.range).trim()
                }
            }
        }

        val standaloneSplitKeywords = Regex("""(?i)\b(50/50|equal|100%\s*iou|iou|custom)\b""")
        val kwMatch = standaloneSplitKeywords.find(working)
        if (kwMatch != null) {
            val kw = kwMatch.groupValues[1].lowercase()
            when {
                kw.contains("iou") -> splitRule = SplitRule.IOU
                kw == "custom" -> splitRule = SplitRule.EXACT
                else -> splitRule = SplitRule.EQUAL
            }
            working = working.removeRange(kwMatch.range).trim()
        }

        var amountMinor: Long? = null
        val amtMatch = amountRegex.find(working)
        if (amtMatch != null) {
            amountMinor = CurrencyCode.parseToMinorUnits(amtMatch.groupValues[1])
            working = working.removeRange(amtMatch.range).trim()
        }

        val cleanTitle = working.replace(Regex("\\s{2,}"), " ").trim()
        if (category == null) {
            category = cleanTitle
                .split(Regex("\\s+"))
                .firstNotNullOfOrNull { ExpenseCategory.fromTagOrKeyword(it) }
                ?: ExpenseCategory.DINING
        }

        val resolvedPayer = payer
            ?: members.firstOrNull { it.isSelf }
            ?: members.firstOrNull()

        return ParsedQuickExpense(
            title = cleanTitle.ifEmpty { category.label },
            amountMinor = amountMinor,
            payerId = resolvedPayer?.id,
            payerName = resolvedPayer?.name,
            splitRule = splitRule,
            ratioWeights = ratios,
            iouTargetId = iouTarget?.id,
            category = category,
            rawText = input
        )
    }

    private fun matchMember(token: String, members: List<MemberRef>): MemberRef? {
        val norm = token.trim().lowercase()
        if (norm == "me" || norm == "self" || norm == "you") {
            return members.firstOrNull { it.isSelf }
        }
        return members.firstOrNull { it.name.equals(norm, ignoreCase = true) }
            ?: members.firstOrNull { it.name.lowercase().startsWith(norm) }
    }
}
