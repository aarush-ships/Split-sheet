package com.splitsheet.app.engine

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.min

data class MemberRef(
    val id: Long,
    val name: String,
    val isSelf: Boolean = false,
    val upiId: String? = null
)

data class ItemizedLine(
    val title: String,
    val amountMinor: Long,
    val rule: SplitRule = SplitRule.EQUAL,
    val participantIds: List<Long>,
    val weights: Map<Long, Long> = emptyMap(),
    val iouDebtorId: Long? = null
)

data class PartialRepayment(
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long
)

data class ExpenseCalcInput(
    val id: Long,
    val payerId: Long,
    val totalMinor: Long,
    val status: ExpenseStatus,
    val rule: SplitRule,
    val participantIds: List<Long>,
    val weights: Map<Long, Long> = emptyMap(),
    val iouDebtorId: Long? = null,
    val itemizedLines: List<ItemizedLine> = emptyList(),
    val taxMinor: Long = 0L,
    val tipMinor: Long = 0L,
    val partialRepayments: List<PartialRepayment> = emptyList()
)

data class SettlementCalcInput(
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val appliesToBalance: Boolean = true
)

data class DebtTransfer(
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long
)

data class BalanceReport(
    val netByMember: Map<Long, Long>,
    val simplifiedTransfers: List<DebtTransfer>,
    val selfNetMinor: Long
)

object SplitEngine {

    fun allocateSplit(
        totalMinor: Long,
        rule: SplitRule,
        memberIds: List<Long>,
        weights: Map<Long, Long> = emptyMap(),
        iouDebtorId: Long? = null
    ): Map<Long, Long> {
        val sorted = memberIds.distinct().sorted()
        if (sorted.isEmpty() || totalMinor <= 0L) {
            return sorted.associateWith { 0L }
        }

        return when (rule) {
            SplitRule.EQUAL -> distributeEqual(totalMinor, sorted)
            SplitRule.IOU -> {
                val debtor = iouDebtorId?.takeIf { it in sorted } ?: sorted.first()
                sorted.associateWith { if (it == debtor) totalMinor else 0L }
            }
            SplitRule.EXACT -> distributeExact(totalMinor, sorted, weights)
            SplitRule.PERCENTAGE, SplitRule.RATIO -> distributeWeighted(totalMinor, sorted, weights)
        }
    }

    fun computeExpenseShares(input: ExpenseCalcInput): Map<Long, Long> {
        if (input.itemizedLines.isNotEmpty()) {
            return computeItemizedAllocations(
                items = input.itemizedLines,
                taxMinor = input.taxMinor,
                tipMinor = input.tipMinor,
                fallbackMemberIds = input.participantIds
            )
        }
        return allocateSplit(
            totalMinor = input.totalMinor,
            rule = input.rule,
            memberIds = input.participantIds,
            weights = input.weights,
            iouDebtorId = input.iouDebtorId
        )
    }

    fun computeItemizedAllocations(
        items: List<ItemizedLine>,
        taxMinor: Long,
        tipMinor: Long,
        fallbackMemberIds: List<Long>
    ): Map<Long, Long> {
        val subtotals = mutableMapOf<Long, Long>()
        for (id in fallbackMemberIds) subtotals[id] = 0L

        for (line in items) {
            if (line.amountMinor <= 0L) continue
            val ids = line.participantIds.ifEmpty { fallbackMemberIds }
            val lineShares = allocateSplit(
                totalMinor = line.amountMinor,
                rule = line.rule,
                memberIds = ids,
                weights = line.weights,
                iouDebtorId = line.iouDebtorId
            )
            for ((memberId, share) in lineShares) {
                subtotals[memberId] = (subtotals[memberId] ?: 0L) + share
            }
        }

        val extras = taxMinor + tipMinor
        if (extras <= 0L) return subtotals.toSortedMap()

        val activeMembers = subtotals.keys.sorted()
        val weightSum = subtotals.values.sum()
        val extraShares = if (weightSum > 0L) {
            distributeWeighted(extras, activeMembers, subtotals)
        } else {
            distributeEqual(extras, activeMembers)
        }

        val result = sortedMapOf<Long, Long>()
        for (id in activeMembers) {
            result[id] = (subtotals[id] ?: 0L) + (extraShares[id] ?: 0L)
        }
        return result
    }

    fun computeBalances(
        members: List<MemberRef>,
        expenses: List<ExpenseCalcInput>,
        settlements: List<SettlementCalcInput>
    ): BalanceReport {
        val net = members.associate { it.id to 0L }.toMutableMap()

        for (exp in expenses) {
            if (!exp.status.countsInDebt) continue
            val effectiveTotal = if (exp.itemizedLines.isNotEmpty()) {
                exp.itemizedLines.sumOf { it.amountMinor } + exp.taxMinor + exp.tipMinor
            } else {
                exp.totalMinor
            }
            if (effectiveTotal <= 0L) continue

            val shares = computeExpenseShares(exp)
            net[exp.payerId] = (net[exp.payerId] ?: 0L) + effectiveTotal
            for ((memberId, share) in shares) {
                net[memberId] = (net[memberId] ?: 0L) - share
            }

            if (exp.status == ExpenseStatus.PARTIAL) {
                for (rep in exp.partialRepayments) {
                    if (rep.amountMinor <= 0L) continue
                    net[rep.fromMemberId] = (net[rep.fromMemberId] ?: 0L) + rep.amountMinor
                    net[rep.toMemberId] = (net[rep.toMemberId] ?: 0L) - rep.amountMinor
                }
            }
        }

        for (tx in settlements) {
            if (!tx.appliesToBalance || tx.amountMinor <= 0L) continue
            net[tx.fromMemberId] = (net[tx.fromMemberId] ?: 0L) + tx.amountMinor
            net[tx.toMemberId] = (net[tx.toMemberId] ?: 0L) - tx.amountMinor
        }

        val selfId = members.firstOrNull { it.isSelf }?.id
        val transfers = simplifyDebts(net)
        return BalanceReport(
            netByMember = net,
            simplifiedTransfers = transfers,
            selfNetMinor = selfId?.let { net[it] } ?: 0L
        )
    }

    fun selfNetImpact(exp: ExpenseCalcInput, selfId: Long): Long {
        if (!exp.status.countsInDebt) return 0L
        val effectiveTotal = if (exp.itemizedLines.isNotEmpty()) {
            exp.itemizedLines.sumOf { it.amountMinor } + exp.taxMinor + exp.tipMinor
        } else {
            exp.totalMinor
        }
        val shares = computeExpenseShares(exp)
        var delta = (if (exp.payerId == selfId) effectiveTotal else 0L) - (shares[selfId] ?: 0L)
        if (exp.status == ExpenseStatus.PARTIAL) {
            for (rep in exp.partialRepayments) {
                if (rep.fromMemberId == selfId) delta += rep.amountMinor
                if (rep.toMemberId == selfId) delta -= rep.amountMinor
            }
        }
        return delta
    }

    fun simplifyDebts(netBalances: Map<Long, Long>): List<DebtTransfer> {
        val creditors = mutableListOf<Pair<Long, Long>>()
        val debtors = mutableListOf<Pair<Long, Long>>()

        for ((id, bal) in netBalances.toSortedMap()) {
            when {
                bal > 0L -> creditors.add(id to bal)
                bal < 0L -> debtors.add(id to -bal)
            }
        }

        val transfers = mutableListOf<DebtTransfer>()
        while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
            creditors.sortWith(compareByDescending<Pair<Long, Long>> { it.second }.thenBy { it.first })
            debtors.sortWith(compareByDescending<Pair<Long, Long>> { it.second }.thenBy { it.first })

            val (credId, credAmt) = creditors.removeAt(0)
            val (debtId, debtAmt) = debtors.removeAt(0)
            val settled = min(credAmt, debtAmt)
            if (settled > 0L) {
                transfers.add(DebtTransfer(fromMemberId = debtId, toMemberId = credId, amountMinor = settled))
            }
            if (credAmt > settled) creditors.add(credId to (credAmt - settled))
            if (debtAmt > settled) debtors.add(debtId to (debtAmt - settled))
        }
        return transfers
    }

    fun buildPlainEnglishBalance(
        members: List<MemberRef>,
        report: BalanceReport,
        currency: CurrencyCode
    ): String {
        val self = members.firstOrNull { it.isSelf } ?: return "All settled up"
        if (report.selfNetMinor == 0L) return "All settled up"

        val byId = members.associateBy { it.id }
        val involvingSelf = report.simplifiedTransfers.filter {
            it.fromMemberId == self.id || it.toMemberId == self.id
        }
        if (involvingSelf.size == 1) {
            val tx = involvingSelf.first()
            return if (tx.toMemberId == self.id) {
                val other = byId[tx.fromMemberId]?.name ?: "Someone"
                "$other owes you ${currency.format(tx.amountMinor)}"
            } else {
                val other = byId[tx.toMemberId]?.name ?: "Someone"
                "You owe $other ${currency.format(tx.amountMinor)}"
            }
        }
        return if (report.selfNetMinor > 0L) {
            "You are owed ${currency.format(report.selfNetMinor)}"
        } else {
            "You owe ${currency.format(-report.selfNetMinor)} overall"
        }
    }

    fun buildWhatsAppSummary(
        ledgerName: String,
        members: List<MemberRef>,
        transfers: List<DebtTransfer>,
        currency: CurrencyCode
    ): String {
        val byId = members.associateBy { it.id }
        val sb = StringBuilder()
        sb.append("SplitSheet — $ledgerName\n")
        if (transfers.isEmpty()) {
            sb.append("Everyone is settled up.")
            return sb.toString()
        }
        sb.append("Simplified transfers:\n")
        for (tx in transfers) {
            val from = byId[tx.fromMemberId]?.name ?: "Member"
            val to = byId[tx.toMemberId]?.name ?: "Member"
            val upi = byId[tx.toMemberId]?.upiId?.takeIf { it.isNotBlank() }?.let { " (UPI: $it)" } ?: ""
            sb.append("- $from -> $to: ${currency.format(tx.amountMinor)}$upi\n")
        }
        return sb.toString().trimEnd()
    }

    fun buildUpiUri(
        upiId: String,
        payeeName: String,
        amountMinor: Long,
        note: String
    ): String {
        val major = amountMinor / 100L
        val minor = amountMinor % 100L
        val amountStr = "$major.${minor.toString().padStart(2, '0')}"
        val encPa = URLEncoder.encode(upiId.trim(), StandardCharsets.UTF_8.name())
        val encPn = URLEncoder.encode(payeeName.trim(), StandardCharsets.UTF_8.name())
        val encTn = URLEncoder.encode(note.trim(), StandardCharsets.UTF_8.name())
        return "upi://pay?pa=$encPa&pn=$encPn&am=$amountStr&cu=INR&tn=$encTn"
    }

    // Distribute remainder minor units by sorted member ID so split totals always equal totalMinor.
    private fun distributeEqual(totalMinor: Long, sortedIds: List<Long>): Map<Long, Long> {
        val n = sortedIds.size.toLong()
        val base = totalMinor / n
        val rem = (totalMinor % n).toInt()
        val out = LinkedHashMap<Long, Long>(sortedIds.size)
        sortedIds.forEachIndexed { idx, id ->
            out[id] = base + if (idx < rem) 1L else 0L
        }
        return out
    }

    private fun distributeExact(
        totalMinor: Long,
        sortedIds: List<Long>,
        weights: Map<Long, Long>
    ): Map<Long, Long> {
        val out = sortedIds.associateWith { (weights[it] ?: 0L).coerceAtLeast(0L) }.toMutableMap()
        val currentSum = out.values.sum()
        if (currentSum == totalMinor) return out
        if (currentSum == 0L) return distributeEqual(totalMinor, sortedIds)
        // Adjust largest share (or first member) if exact entries drift from totalMinor.
        val diff = totalMinor - currentSum
        val target = out.entries.maxByOrNull { it.value }?.key ?: sortedIds.first()
        val adjusted = (out[target] ?: 0L) + diff
        if (adjusted >= 0L) {
            out[target] = adjusted
            return out
        }
        return distributeWeighted(totalMinor, sortedIds, out)
    }

    private fun distributeWeighted(
        totalMinor: Long,
        sortedIds: List<Long>,
        weights: Map<Long, Long>
    ): Map<Long, Long> {
        val cleanWeights = sortedIds.associateWith { (weights[it] ?: 0L).coerceAtLeast(0L) }
        val sumWeights = cleanWeights.values.sum()
        if (sumWeights <= 0L) return distributeEqual(totalMinor, sortedIds)

        val floors = LinkedHashMap<Long, Long>(sortedIds.size)
        val remainders = ArrayList<Pair<Long, Long>>(sortedIds.size)
        var allocated = 0L

        for (id in sortedIds) {
            val w = cleanWeights[id] ?: 0L
            val num = totalMinor * w
            val share = num / sumWeights
            val rem = num % sumWeights
            floors[id] = share
            remainders.add(id to rem)
            allocated += share
        }

        var leftover = totalMinor - allocated
        remainders.sortWith(compareByDescending<Pair<Long, Long>> { it.second }.thenBy { it.first })
        var idx = 0
        while (leftover > 0L && idx < remainders.size) {
            val id = remainders[idx].first
            floors[id] = (floors[id] ?: 0L) + 1L
            leftover--
            idx++
        }
        return floors
    }
}
