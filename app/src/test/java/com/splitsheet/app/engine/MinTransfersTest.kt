package com.splitsheet.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MinTransfersTest {

    private fun settlesEverything(bal: Map<String, Long>, plan: List<MinTransfers.Transfer<String>>) {
        val rem = bal.toMutableMap()
        plan.forEach {
            assertTrue(it.amountMinor > 0)
            rem[it.from] = rem.getValue(it.from) + it.amountMinor
            rem[it.to] = rem.getValue(it.to) - it.amountMinor
        }
        assertTrue("not settled: $rem", rem.values.all { it == 0L })
    }

    /** Independent brute force: most disjoint zero-sum groups the non-zero balances split into. */
    private fun maxZeroGroups(values: List<Long>): Int {
        if (values.isEmpty()) return 0
        val first = values[0]
        val rest = values.drop(1)
        var best = 0
        // Choose which of the rest join `first`'s group; that group must sum to zero.
        for (mask in 0 until (1 shl rest.size)) {
            var s = first
            val others = mutableListOf<Long>()
            for (i in rest.indices) if (mask and (1 shl i) != 0) s += rest[i] else others += rest[i]
            if (s == 0L) best = maxOf(best, 1 + maxZeroGroups(others))
        }
        return best
    }

    @Test
    fun auditCounterexampleNeedsThreeTransfersNotFour() {
        val bal = mapOf("a" to 700L, "b" to 500L, "c" to -500L, "d" to -400L, "e" to -300L)
        assertEquals(4, MinTransfers.greedy(bal.toList()).size)
        val plan = MinTransfers.plan(bal)
        assertEquals(3, plan.size)
        settlesEverything(bal, plan)
    }

    @Test
    fun matchesBruteForceOnRandomGroups() {
        val rnd = Random(42)
        repeat(400) {
            val n = rnd.nextInt(2, 9)
            val vals = MutableList(n - 1) { (rnd.nextInt(-8, 9) * 100).toLong() }
            vals += -vals.sum()
            val bal = vals.mapIndexed { i, v -> "m$i" to v }.toMap()
            val plan = MinTransfers.plan(bal)
            settlesEverything(bal, plan)
            val nonZero = vals.filter { it != 0L }
            assertEquals("balances $vals", nonZero.size - maxZeroGroups(nonZero), plan.size)
            assertTrue(plan.size <= MinTransfers.greedy(bal.toList()).size)
        }
    }

    @Test
    fun largeGroupsFallBackToGreedyAndStillSettle() {
        val vals = (1..20).map { (it * 37L) % 11 - 5 }.toMutableList()
        vals[0] -= vals.sum()
        val bal = vals.mapIndexed { i, v -> "m$i" to v }.toMap()
        settlesEverything(bal, MinTransfers.plan(bal))
    }

    @Test
    fun emptyAndAlreadySettled() {
        assertTrue(MinTransfers.plan(emptyMap<String, Long>()).isEmpty())
        assertTrue(MinTransfers.plan(mapOf("a" to 0L, "b" to 0L)).isEmpty())
    }
}
