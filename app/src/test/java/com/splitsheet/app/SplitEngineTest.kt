package com.splitsheet.app

import com.splitsheet.app.engine.CodecEngine
import com.splitsheet.app.engine.CurrencyCode
import com.splitsheet.app.engine.ExpenseCalcInput
import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.ExportBundle
import com.splitsheet.app.engine.ExportExpense
import com.splitsheet.app.engine.ExportLedger
import com.splitsheet.app.engine.ExportMember
import com.splitsheet.app.engine.ItemizedLine
import com.splitsheet.app.engine.MemberRef
import com.splitsheet.app.engine.PartialRepayment
import com.splitsheet.app.engine.PaymentMethod
import com.splitsheet.app.engine.QuickAddParser
import com.splitsheet.app.engine.SettlementCalcInput
import com.splitsheet.app.engine.SplitEngine
import com.splitsheet.app.engine.SplitRule
import com.splitsheet.app.engine.TabularExportRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitEngineTest {

    private val members = listOf(
        MemberRef(id = 1L, name = "You", isSelf = true, upiId = "you@okaxis"),
        MemberRef(id = 2L, name = "Riya", isSelf = false, upiId = "riya@okhdfc"),
        MemberRef(id = 3L, name = "Alex", isSelf = false, upiId = "alex@okicici"),
        MemberRef(id = 4L, name = "Sam", isSelf = false)
    )

    @Test
    fun `equal split distributes remainder paise deterministically`() {
        val shares = SplitEngine.allocateSplit(
            totalMinor = 100_00L,
            rule = SplitRule.EQUAL,
            memberIds = listOf(3L, 1L, 2L)
        )
        assertEquals(33_34L, shares[1L])
        assertEquals(33_33L, shares[2L])
        assertEquals(33_33L, shares[3L])
        assertEquals(100_00L, shares.values.sum())
    }

    @Test
    fun `all five split modes allocate exact minor units`() {
        val exact = SplitEngine.allocateSplit(
            totalMinor = 1500_00L,
            rule = SplitRule.EXACT,
            memberIds = listOf(1L, 2L),
            weights = mapOf(1L to 950_00L, 2L to 550_00L)
        )
        assertEquals(950_00L, exact[1L])
        assertEquals(550_00L, exact[2L])

        val pct = SplitEngine.allocateSplit(
            totalMinor = 100_01L,
            rule = SplitRule.PERCENTAGE,
            memberIds = listOf(1L, 2L, 3L),
            weights = mapOf(1L to 5000L, 2L to 3000L, 3L to 2000L)
        )
        assertEquals(100_01L, pct.values.sum())
        assertEquals(50_01L, pct[1L])
        assertEquals(30_00L, pct[2L])
        assertEquals(20_00L, pct[3L])

        val ratio = SplitEngine.allocateSplit(
            totalMinor = 300_00L,
            rule = SplitRule.RATIO,
            memberIds = listOf(1L, 2L),
            weights = mapOf(1L to 2L, 2L to 1L)
        )
        assertEquals(200_00L, ratio[1L])
        assertEquals(100_00L, ratio[2L])

        val iou = SplitEngine.allocateSplit(
            totalMinor = 725_50L,
            rule = SplitRule.IOU,
            memberIds = listOf(1L, 2L),
            iouDebtorId = 2L
        )
        assertEquals(0L, iou[1L])
        assertEquals(725_50L, iou[2L])
    }

    @Test
    fun `itemized receipt splits sub-items and distributes tax and tip proportionally`() {
        val items = listOf(
            ItemizedLine(
                title = "Shared groceries",
                amountMinor = 200_00L,
                rule = SplitRule.EQUAL,
                participantIds = listOf(1L, 2L)
            ),
            ItemizedLine(
                title = "Personal snacks",
                amountMinor = 200_00L,
                rule = SplitRule.IOU,
                participantIds = listOf(1L, 2L),
                iouDebtorId = 2L
            )
        )
        // Subtotal: Member 1 = 100.00 (25%), Member 2 = 300.00 (75%).
        // Tax (30.00) + Tip (10.00) = 40.00 -> Member 1 gets 10.00, Member 2 gets 30.00.
        val shares = SplitEngine.computeItemizedAllocations(
            items = items,
            taxMinor = 30_00L,
            tipMinor = 10_00L,
            fallbackMemberIds = listOf(1L, 2L)
        )
        assertEquals(110_00L, shares[1L])
        assertEquals(330_00L, shares[2L])
        assertEquals(440_00L, shares.values.sum())
    }

    @Test
    fun `partial repayments reduce remaining balance accurately`() {
        val expense = ExpenseCalcInput(
            id = 10L,
            payerId = 1L,
            totalMinor = 2000_00L,
            status = ExpenseStatus.PARTIAL,
            rule = SplitRule.EQUAL,
            participantIds = listOf(1L, 2L),
            partialRepayments = listOf(
                PartialRepayment(fromMemberId = 2L, toMemberId = 1L, amountMinor = 400_00L)
            )
        )
        val report = SplitEngine.computeBalances(
            members = members.take(2),
            expenses = listOf(expense),
            settlements = emptyList()
        )
        assertEquals(600_00L, report.netByMember[1L])
        assertEquals(-600_00L, report.netByMember[2L])
        assertEquals(1, report.simplifiedTransfers.size)
        assertEquals(600_00L, report.simplifiedTransfers.first().amountMinor)
    }

    @Test
    fun `waived, reimbursable, and settled expenses are excluded from debt`() {
        val expenses = listOf(
            ExpenseCalcInput(1L, 1L, 1000_00L, ExpenseStatus.WAIVED, SplitRule.EQUAL, listOf(1L, 2L)),
            ExpenseCalcInput(2L, 1L, 2500_00L, ExpenseStatus.REIMBURSABLE, SplitRule.EQUAL, listOf(1L, 2L)),
            ExpenseCalcInput(3L, 2L, 900_00L, ExpenseStatus.SETTLED, SplitRule.EQUAL, listOf(1L, 2L)),
            ExpenseCalcInput(4L, 1L, 400_00L, ExpenseStatus.PENDING, SplitRule.EQUAL, listOf(1L, 2L))
        )
        val report = SplitEngine.computeBalances(members.take(2), expenses, emptyList())
        assertEquals(200_00L, report.netByMember[1L])
        assertEquals(-200_00L, report.netByMember[2L])
    }

    @Test
    fun `greedy min-cash-flow simplifies multi-party debts cleanly`() {
        // 4 members: 1 paid 4000 for all (net +3000), 2 paid 800 for all (net -200),
        // 3 paid 0 (net -1000), 4 paid 0 (net -1000) -> Wait: sum must be 0.
        val net = mapOf(
            1L to 2400_00L,
            2L to 600_00L,
            3L to -1500_00L,
            4L to -1500_00L
        )
        val transfers = SplitEngine.simplifyDebts(net)
        assertEquals(3, transfers.size)
        assertEquals(3000_00L, transfers.sumOf { it.amountMinor })

        // Verify applying transfers zeros every member's balance.
        val check = net.toMutableMap()
        for (tx in transfers) {
            check[tx.fromMemberId] = (check[tx.fromMemberId] ?: 0L) + tx.amountMinor
            check[tx.toMemberId] = (check[tx.toMemberId] ?: 0L) - tx.amountMinor
        }
        assertTrue(check.values.all { it == 0L })

        // Unlinked custom partial transfer reduces balance directly.
        val reportWithTransfer = SplitEngine.computeBalances(
            members = members.take(2),
            expenses = listOf(
                ExpenseCalcInput(1L, 1L, 1000_00L, ExpenseStatus.PENDING, SplitRule.EQUAL, listOf(1L, 2L))
            ),
            settlements = listOf(
                SettlementCalcInput(fromMemberId = 2L, toMemberId = 1L, amountMinor = 200_00L, appliesToBalance = true)
            )
        )
        assertEquals(300_00L, reportWithTransfer.selfNetMinor)
    }

    @Test
    fun `natural-language quick parser extracts title, amount, payer, split, and category`() {
        val parsed = QuickAddParser.parse("Dinner 1240 paid by Alex 50/50 #dining", members)
        assertEquals("Dinner", parsed.title)
        assertEquals(1240_00L, parsed.amountMinor)
        assertEquals(3L, parsed.payerId)
        assertEquals("Alex", parsed.payerName)
        assertEquals(SplitRule.EQUAL, parsed.splitRule)
        assertEquals(ExpenseCategory.DINING, parsed.category)

        val ratioParsed = QuickAddParser.parse("Uber airport ₹680.50 by Riya 2:1 #travel", members)
        assertEquals("Uber airport", ratioParsed.title)
        assertEquals(680_50L, ratioParsed.amountMinor)
        assertEquals(2L, ratioParsed.payerId)
        assertEquals(SplitRule.RATIO, ratioParsed.splitRule)
        assertEquals(listOf(2L, 1L), ratioParsed.ratioWeights)
        assertEquals(ExpenseCategory.TRAVEL, ratioParsed.category)

        val iouParsed = QuickAddParser.parse("Milk 95 iou Sam #groceries", members)
        assertEquals(95_00L, iouParsed.amountMinor)
        assertEquals(SplitRule.IOU, iouParsed.splitRule)
        assertEquals(4L, iouParsed.iouTargetId)
        assertEquals(ExpenseCategory.GROCERIES, iouParsed.category)
    }

    @Test
    fun `currency formatting, UPI URI, and export codecs are deterministic`() {
        assertEquals("₹1,25,000", CurrencyCode.INR.format(125000_00L))
        assertEquals("$1,250.50", CurrencyCode.USD.format(1250_50L))
        assertEquals(1240_50L, CurrencyCode.parseToMinorUnits("₹1,240.50"))

        val upi = SplitEngine.buildUpiUri("riya@okhdfc", "Riya", 1450_00L, "Apartment")
        assertTrue(upi.startsWith("upi://pay?"))
        assertTrue(upi.contains("am=1450.00"))
        assertTrue(upi.contains("cu=INR"))

        val bundle = ExportBundle(
            exportedAtMillis = 1700000000000L,
            ledgers = listOf(
                ExportLedger(
                    name = "Test Ledger",
                    currencyCode = "INR",
                    members = listOf(ExportMember("m0", "You", true, 0, "you@okaxis")),
                    expenses = listOf(
                        ExportExpense(
                            title = "Coffee",
                            amountMinor = 250_00L,
                            dateEpochDay = 20000L,
                            category = "DINING",
                            payerKey = "m0",
                            splitRule = "EQUAL",
                            status = "PENDING",
                            recurrence = "NONE",
                            isPinned = false,
                            paymentMethod = "UPI",
                            notes = "Morning brew",
                            taxMinor = 0L,
                            tipMinor = 0L,
                            participantKeys = listOf("m0"),
                            weightsByKey = emptyMap(),
                            iouDebtorKey = null,
                            subItems = emptyList(),
                            partialPayments = emptyList()
                        )
                    ),
                    settlements = emptyList()
                )
            )
        )
        val encoded = CodecEngine.encodeJson(bundle)
        val decoded = CodecEngine.decodeJson(encoded)
        assertNotNull(decoded)
        assertEquals("Test Ledger", decoded!!.ledgers.first().name)
        assertEquals(250_00L, decoded.ledgers.first().expenses.first().amountMinor)

        val csv = CodecEngine.encodeCsv(
            listOf(
                TabularExportRow("Dinner, \"Special\"", 20000L, ExpenseCategory.DINING, "You", "50/50", 1240_00L, ExpenseStatus.PENDING, PaymentMethod.UPI, "")
            ),
            CurrencyCode.INR
        )
        assertTrue(csv.contains("\"Dinner, \"\"Special\"\"\""))

        val md = CodecEngine.encodeMarkdown(
            "Apartment",
            listOf(
                TabularExportRow("Rent", 20000L, ExpenseCategory.RENT, "You", "50/50", 36000_00L, ExpenseStatus.SETTLED, PaymentMethod.BANK, "")
            ),
            CurrencyCode.INR
        )
        assertTrue(md.contains("| Date | Expense |"))
        assertTrue(md.contains("₹36,000"))
    }
}
