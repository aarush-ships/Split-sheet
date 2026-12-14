package com.splitsheet.app.engine

/**
 * Plans the fewest transfers that settle a set of net balances.
 *
 * A group of k people whose balances sum to zero can always be settled with k - 1
 * transfers, so the minimum for everyone is (people with a balance) minus (the largest
 * number of disjoint zero-sum groups they can be split into). For up to [MAX_EXACT]
 * people with a balance this finds that split exactly with a subset DP (2^n states);
 * above that it falls back to the largest-first greedy, which is usually but not always
 * minimal.
 *
 * Example the greedy gets wrong: +7, +5, -5, -4, -3. Greedy uses 4 transfers; splitting
 * into {+5, -5} and {+7, -4, -3} needs only 3.
 */
internal object MinTransfers {
    const val MAX_EXACT = 16

    data class Transfer<K>(val from: K, val to: K, val amountMinor: Long)

    fun <K : Comparable<K>> plan(balances: Map<K, Long>): List<Transfer<K>> {
        val entries = balances.entries.filter { it.value != 0L }.sortedBy { it.key }.map { it.key to it.value }
        if (entries.isEmpty()) return emptyList()
        if (entries.size > MAX_EXACT || entries.sumOf { it.second } != 0L) return greedy(entries)

        val n = entries.size
        val full = (1 shl n) - 1
        val sum = LongArray(full + 1)
        val dp = IntArray(full + 1)
        val choice = IntArray(full + 1)
        for (mask in 1..full) {
            val low = Integer.numberOfTrailingZeros(mask)
            sum[mask] = sum[mask and (mask - 1)] + entries[low].second
            var best = -1
            var m = mask
            while (m != 0) {
                val i = Integer.numberOfTrailingZeros(m)
                m = m and (m - 1)
                val v = dp[mask xor (1 shl i)]
                if (v > best) { best = v; choice[mask] = i }
            }
            dp[mask] = best + if (sum[mask] == 0L) 1 else 0
        }

        // Walk back from the full set; every zero-sum mask on the way closes a group.
        val transfers = mutableListOf<Transfer<K>>()
        val group = mutableListOf<Pair<K, Long>>()
        var mask = full
        while (mask != 0) {
            val i = choice[mask]
            group.add(entries[i])
            mask = mask xor (1 shl i)
            if (sum[mask] == 0L) {
                transfers += greedy(group.sortedBy { it.first })
                group.clear()
            }
        }
        return transfers
    }

    /** Largest creditor pays off largest debtor, repeatedly. Ties break on key. */
    fun <K : Comparable<K>> greedy(entries: List<Pair<K, Long>>): List<Transfer<K>> {
        val cmp = compareByDescending<Pair<K, Long>> { it.second }.thenBy { it.first }
        val creditors = java.util.PriorityQueue(cmp)
        val debtors = java.util.PriorityQueue(cmp)
        for ((id, net) in entries) {
            when {
                net > 0L -> creditors.add(id to net)
                net < 0L -> debtors.add(id to -net)
            }
        }
        val out = mutableListOf<Transfer<K>>()
        while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
            val (credId, credit) = creditors.poll()
            val (debtId, debt) = debtors.poll()
            val amt = minOf(credit, debt)
            out.add(Transfer(debtId, credId, amt))
            if (credit > amt) creditors.add(credId to (credit - amt))
            if (debt > amt) debtors.add(debtId to (debt - amt))
        }
        return out
    }
}
