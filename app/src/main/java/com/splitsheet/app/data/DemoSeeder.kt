package com.splitsheet.app.data

import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.PaymentMethod
import com.splitsheet.app.engine.RecurrenceInterval
import com.splitsheet.app.engine.SplitRule
import java.time.LocalDate

object DemoSeeder {

    suspend fun seedIfEmpty(dao: SplitSheetDao, prefs: PreferencesStore) {
        if (dao.countLedgers() > 0) return
        val today = LocalDate.now().toEpochDay()

        val aptId = dao.insertLedger(
            LedgerEntity(name = "Apartment", currencyCode = "INR", isSample = true)
        )
        val youApt = dao.insertMember(
            MemberEntity(ledgerId = aptId, name = "You", isSelf = true, colorIndex = 0, upiId = "you@okaxis")
        )
        val riyaApt = dao.insertMember(
            MemberEntity(ledgerId = aptId, name = "Riya", isSelf = false, colorIndex = 1, upiId = "riya.sharma@okhdfcbank")
        )
        val alexApt = dao.insertMember(
            MemberEntity(ledgerId = aptId, name = "Alex", isSelf = false, colorIndex = 2, upiId = "alex.v@okicici")
        )
        val aptAll = SplitPayloadCodec.packIds(listOf(youApt, riyaApt, alexApt))
        val youRiya = SplitPayloadCodec.packIds(listOf(youApt, riyaApt))

        val rentId = dao.insertExpense(
            ExpenseEntity(
                ledgerId = aptId,
                title = "Monthly Apartment Rent",
                amountMinor = 36000_00L,
                dateEpochDay = today - 2,
                category = ExpenseCategory.RENT.name,
                payerId = youApt,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.SETTLED.name,
                recurrence = RecurrenceInterval.MONTHLY.name,
                isPinned = true,
                paymentMethod = PaymentMethod.BANK.name,
                notes = "Paid to landlord via NEFT",
                participantIdsPacked = aptAll
            )
        )
        dao.insertEditLog(EditLogEntity(expenseId = rentId, summary = "Created monthly rent entry"))

        val groceryId = dao.insertExpense(
            ExpenseEntity(
                ledgerId = aptId,
                title = "Blinkit Weekly Groceries",
                amountMinor = 2140_00L,
                dateEpochDay = today - 1,
                category = ExpenseCategory.GROCERIES.name,
                payerId = youApt,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.PENDING.name,
                paymentMethod = PaymentMethod.UPI.name,
                notes = "Includes pantry staples & snacks",
                taxMinor = 90_00L,
                tipMinor = 50_00L,
                participantIdsPacked = youRiya
            )
        )
        dao.insertSubItem(
            SubItemEntity(
                expenseId = groceryId,
                title = "Shared produce, milk & bread",
                amountMinor = 1600_00L,
                splitRule = SplitRule.EQUAL.name,
                participantIdsPacked = youRiya
            )
        )
        dao.insertSubItem(
            SubItemEntity(
                expenseId = groceryId,
                title = "Matcha & almond milk (Riya)",
                amountMinor = 400_00L,
                splitRule = SplitRule.IOU.name,
                participantIdsPacked = youRiya,
                iouDebtorId = riyaApt
            )
        )
        dao.insertEditLog(EditLogEntity(expenseId = groceryId, summary = "Itemized 2 line items + ₹140 tax/tip"))

        val wifiId = dao.insertExpense(
            ExpenseEntity(
                ledgerId = aptId,
                title = "ACT Fibernet Wi-Fi",
                amountMinor = 1499_00L,
                dateEpochDay = today - 3,
                category = ExpenseCategory.UTILITIES.name,
                payerId = alexApt,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.PENDING.name,
                recurrence = RecurrenceInterval.MONTHLY.name,
                paymentMethod = PaymentMethod.CARD.name,
                notes = "300 Mbps plan",
                participantIdsPacked = aptAll
            )
        )
        dao.insertEditLog(EditLogEntity(expenseId = wifiId, summary = "Created recurring Wi-Fi bill"))

        val dinnerId = dao.insertExpense(
            ExpenseEntity(
                ledgerId = aptId,
                title = "Burma Burma Dinner",
                amountMinor = 3200_00L,
                dateEpochDay = today - 4,
                category = ExpenseCategory.DINING.name,
                payerId = youApt,
                splitRule = SplitRule.RATIO.name,
                status = ExpenseStatus.PARTIAL.name,
                paymentMethod = PaymentMethod.CARD.name,
                notes = "Riya transferred half already",
                participantIdsPacked = youRiya,
                weightsPacked = SplitPayloadCodec.packWeights(mapOf(youApt to 1L, riyaApt to 1L))
            )
        )
        dao.insertPartialPayment(
            PartialPaymentEntity(
                expenseId = dinnerId,
                fromMemberId = riyaApt,
                toMemberId = youApt,
                amountMinor = 800_00L,
                dateEpochDay = today - 2,
                note = "UPI partial payment"
            )
        )
        dao.insertEditLog(EditLogEntity(expenseId = dinnerId, summary = "Logged ₹800 partial repayment from Riya"))

        dao.insertExpense(
            ExpenseEntity(
                ledgerId = aptId,
                title = "BESCOM Electricity Bill",
                amountMinor = 2850_00L,
                dateEpochDay = today - 5,
                category = ExpenseCategory.UTILITIES.name,
                payerId = riyaApt,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.FLAGGED.name,
                recurrence = RecurrenceInterval.MONTHLY.name,
                paymentMethod = PaymentMethod.UPI.name,
                notes = "Check meter reading — seems high this cycle",
                participantIdsPacked = aptAll
            )
        )

        dao.insertExpense(
            ExpenseEntity(
                ledgerId = aptId,
                title = "Netflix & Spotify Duo",
                amountMinor = 828_00L,
                dateEpochDay = today - 6,
                category = ExpenseCategory.SUBSCRIPTIONS.name,
                payerId = youApt,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.PENDING.name,
                recurrence = RecurrenceInterval.MONTHLY.name,
                paymentMethod = PaymentMethod.CARD.name,
                notes = "Auto-renewed on 1st",
                participantIdsPacked = aptAll
            )
        )

        dao.insertExpense(
            ExpenseEntity(
                ledgerId = aptId,
                title = "Housewarming Coffee Beans",
                amountMinor = 650_00L,
                dateEpochDay = today - 7,
                category = ExpenseCategory.HOME.name,
                payerId = alexApt,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.WAIVED.name,
                paymentMethod = PaymentMethod.UPI.name,
                notes = "On Alex — gift for the flat",
                participantIdsPacked = aptAll
            )
        )

        dao.insertExpense(
            ExpenseEntity(
                ledgerId = aptId,
                title = "Router Surge Protector",
                amountMinor = 990_00L,
                dateEpochDay = today - 8,
                category = ExpenseCategory.HOME.name,
                payerId = youApt,
                splitRule = SplitRule.IOU.name,
                status = ExpenseStatus.REIMBURSABLE.name,
                paymentMethod = PaymentMethod.CARD.name,
                notes = "Claiming from office WFH stipend",
                participantIdsPacked = aptAll,
                iouDebtorId = youApt
            )
        )

        dao.insertSettlement(
            SettlementEntity(
                ledgerId = aptId,
                fromMemberId = riyaApt,
                toMemberId = youApt,
                amountMinor = 12000_00L,
                dateEpochDay = today - 2,
                note = "Monthly Rent share",
                appliesToBalance = false
            )
        )
        dao.insertSettlement(
            SettlementEntity(
                ledgerId = aptId,
                fromMemberId = alexApt,
                toMemberId = youApt,
                amountMinor = 12000_00L,
                dateEpochDay = today - 2,
                note = "Monthly Rent share",
                appliesToBalance = false
            )
        )

        dao.insertPreset(
            ExpensePresetEntity(
                ledgerId = aptId,
                title = "Monthly Rent",
                amountMinor = 36000_00L,
                category = ExpenseCategory.RENT.name,
                splitRule = SplitRule.EQUAL.name,
                recurrence = RecurrenceInterval.MONTHLY.name
            )
        )
        dao.insertPreset(
            ExpensePresetEntity(
                ledgerId = aptId,
                title = "Wi-Fi Bill",
                amountMinor = 1499_00L,
                category = ExpenseCategory.UTILITIES.name,
                splitRule = SplitRule.EQUAL.name,
                recurrence = RecurrenceInterval.MONTHLY.name
            )
        )
        dao.insertPreset(
            ExpensePresetEntity(
                ledgerId = aptId,
                title = "Groceries",
                amountMinor = 1500_00L,
                category = ExpenseCategory.GROCERIES.name,
                splitRule = SplitRule.EQUAL.name,
                recurrence = RecurrenceInterval.WEEKLY.name
            )
        )

        val goaId = dao.insertLedger(
            LedgerEntity(name = "Goa Trip", currencyCode = "INR", isSample = true)
        )
        val youGoa = dao.insertMember(
            MemberEntity(ledgerId = goaId, name = "You", isSelf = true, colorIndex = 0, upiId = "you@okaxis")
        )
        val samGoa = dao.insertMember(
            MemberEntity(ledgerId = goaId, name = "Sam", isSelf = false, colorIndex = 3, upiId = "sam.k@okicici")
        )
        val miraGoa = dao.insertMember(
            MemberEntity(ledgerId = goaId, name = "Mira", isSelf = false, colorIndex = 4, upiId = "mira.n@oksbi")
        )
        val devGoa = dao.insertMember(
            MemberEntity(ledgerId = goaId, name = "Dev", isSelf = false, colorIndex = 5, upiId = "dev.p@okhdfcbank")
        )
        val goaAll = SplitPayloadCodec.packIds(listOf(youGoa, samGoa, miraGoa, devGoa))

        dao.insertExpense(
            ExpenseEntity(
                ledgerId = goaId,
                title = "Assagao Villa Booking",
                amountMinor = 24000_00L,
                dateEpochDay = today - 5,
                category = ExpenseCategory.TRAVEL.name,
                payerId = youGoa,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.PENDING.name,
                isPinned = true,
                paymentMethod = PaymentMethod.CARD.name,
                notes = "3 nights with pool",
                participantIdsPacked = goaAll
            )
        )
        dao.insertExpense(
            ExpenseEntity(
                ledgerId = goaId,
                title = "Scooter Rentals (2 bikes)",
                amountMinor = 2400_00L,
                dateEpochDay = today - 4,
                category = ExpenseCategory.TRAVEL.name,
                payerId = samGoa,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.PENDING.name,
                paymentMethod = PaymentMethod.CASH.name,
                notes = "Helmet deposit returned",
                participantIdsPacked = goaAll
            )
        )
        dao.insertExpense(
            ExpenseEntity(
                ledgerId = goaId,
                title = "Thalassa Sunset Table",
                amountMinor = 6840_00L,
                dateEpochDay = today - 3,
                category = ExpenseCategory.DINING.name,
                payerId = miraGoa,
                splitRule = SplitRule.EQUAL.name,
                status = ExpenseStatus.PENDING.name,
                paymentMethod = PaymentMethod.CARD.name,
                notes = "Includes service charge",
                participantIdsPacked = goaAll
            )
        )
        dao.insertExpense(
            ExpenseEntity(
                ledgerId = goaId,
                title = "Kayaking & Snorkel Pass",
                amountMinor = 3600_00L,
                dateEpochDay = today - 2,
                category = ExpenseCategory.FUN.name,
                payerId = devGoa,
                splitRule = SplitRule.RATIO.name,
                status = ExpenseStatus.FLAGGED.name,
                paymentMethod = PaymentMethod.UPI.name,
                notes = "Verify if Dev joined kayak or only snorkel",
                participantIdsPacked = goaAll,
                weightsPacked = SplitPayloadCodec.packWeights(
                    mapOf(youGoa to 2L, samGoa to 2L, miraGoa to 2L, devGoa to 1L)
                )
            )
        )

        dao.insertPreset(
            ExpensePresetEntity(
                ledgerId = goaId,
                title = "Cab / Fuel",
                amountMinor = 800_00L,
                category = ExpenseCategory.TRAVEL.name,
                splitRule = SplitRule.EQUAL.name,
                recurrence = RecurrenceInterval.NONE.name
            )
        )
        dao.insertPreset(
            ExpensePresetEntity(
                ledgerId = goaId,
                title = "Beach Shack Lunch",
                amountMinor = 2400_00L,
                category = ExpenseCategory.DINING.name,
                splitRule = SplitRule.EQUAL.name,
                recurrence = RecurrenceInterval.NONE.name
            )
        )

        prefs.setActiveLedger(aptId)
        prefs.markSeeded()
    }
}
