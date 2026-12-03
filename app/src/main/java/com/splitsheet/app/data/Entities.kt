package com.splitsheet.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.splitsheet.app.engine.ExpenseCalcInput
import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.ItemizedLine
import com.splitsheet.app.engine.MemberRef
import com.splitsheet.app.engine.PartialRepayment
import com.splitsheet.app.engine.PaymentMethod
import com.splitsheet.app.engine.RecurrenceInterval
import com.splitsheet.app.engine.SplitRule

@Entity(tableName = "ledgers")
data class LedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val currencyCode: String = "INR",
    val createdAt: Long = System.currentTimeMillis(),
    val isSample: Boolean = false
)

@Entity(
    tableName = "members",
    foreignKeys = [
        ForeignKey(
            entity = LedgerEntity::class,
            parentColumns = ["id"],
            childColumns = ["ledgerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ledgerId")]
)
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ledgerId: Long,
    val name: String,
    val isSelf: Boolean = false,
    val colorIndex: Int = 0,
    val upiId: String? = null,
    val avatarPath: String? = null
) {
    fun toRef(): MemberRef = MemberRef(id = id, name = name, isSelf = isSelf, upiId = upiId)
}

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = LedgerEntity::class,
            parentColumns = ["id"],
            childColumns = ["ledgerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ledgerId"), Index("dateEpochDay")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ledgerId: Long,
    val title: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val category: String = ExpenseCategory.DINING.name,
    val payerId: Long,
    val splitRule: String = SplitRule.EQUAL.name,
    val status: String = ExpenseStatus.PENDING.name,
    val recurrence: String = RecurrenceInterval.NONE.name,
    val isPinned: Boolean = false,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val notes: String = "",
    val receiptPath: String? = null,
    val taxMinor: Long = 0L,
    val tipMinor: Long = 0L,
    val participantIdsPacked: String = "",
    val weightsPacked: String = "",
    val iouDebtorId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sub_items",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId")]
)
data class SubItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val expenseId: Long,
    val title: String,
    val amountMinor: Long,
    val splitRule: String = SplitRule.EQUAL.name,
    val participantIdsPacked: String = "",
    val weightsPacked: String = "",
    val iouDebtorId: Long? = null
)

@Entity(
    tableName = "partial_payments",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId")]
)
data class PartialPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val expenseId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = ""
)

@Entity(
    tableName = "edit_logs",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId")]
)
data class EditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val expenseId: Long,
    val summary: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "settlements",
    foreignKeys = [
        ForeignKey(
            entity = LedgerEntity::class,
            parentColumns = ["id"],
            childColumns = ["ledgerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ledgerId")]
)
data class SettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ledgerId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = "",
    val appliesToBalance: Boolean = true
)

@Entity(
    tableName = "presets",
    foreignKeys = [
        ForeignKey(
            entity = LedgerEntity::class,
            parentColumns = ["id"],
            childColumns = ["ledgerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ledgerId")]
)
data class ExpensePresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ledgerId: Long,
    val title: String,
    val amountMinor: Long,
    val category: String,
    val splitRule: String = SplitRule.EQUAL.name,
    val recurrence: String = RecurrenceInterval.MONTHLY.name
)

data class ExpenseFull(
    @Embedded val expense: ExpenseEntity,
    @Relation(parentColumn = "id", entityColumn = "expenseId")
    val subItems: List<SubItemEntity>,
    @Relation(parentColumn = "id", entityColumn = "expenseId")
    val partialPayments: List<PartialPaymentEntity>,
    @Relation(parentColumn = "id", entityColumn = "expenseId")
    val editLogs: List<EditLogEntity>
) {
    val categoryEnum: ExpenseCategory
        get() = runCatching { ExpenseCategory.valueOf(expense.category) }.getOrDefault(ExpenseCategory.DINING)

    val statusEnum: ExpenseStatus
        get() = runCatching { ExpenseStatus.valueOf(expense.status) }.getOrDefault(ExpenseStatus.PENDING)

    val ruleEnum: SplitRule
        get() = runCatching { SplitRule.valueOf(expense.splitRule) }.getOrDefault(SplitRule.EQUAL)

    val recurrenceEnum: RecurrenceInterval
        get() = runCatching { RecurrenceInterval.valueOf(expense.recurrence) }.getOrDefault(RecurrenceInterval.NONE)

    val methodEnum: PaymentMethod
        get() = runCatching { PaymentMethod.valueOf(expense.paymentMethod) }.getOrDefault(PaymentMethod.UPI)

    val effectiveAmountMinor: Long
        get() = if (subItems.isNotEmpty()) {
            subItems.sumOf { it.amountMinor } + expense.taxMinor + expense.tipMinor
        } else {
            expense.amountMinor
        }

    fun toCalcInput(allMemberIds: List<Long>): ExpenseCalcInput {
        val participants = SplitPayloadCodec.unpackIds(expense.participantIdsPacked).ifEmpty { allMemberIds }
        val weights = SplitPayloadCodec.unpackWeights(expense.weightsPacked)
        val lines = subItems.map { item ->
            ItemizedLine(
                title = item.title,
                amountMinor = item.amountMinor,
                rule = runCatching { SplitRule.valueOf(item.splitRule) }.getOrDefault(SplitRule.EQUAL),
                participantIds = SplitPayloadCodec.unpackIds(item.participantIdsPacked).ifEmpty { participants },
                weights = SplitPayloadCodec.unpackWeights(item.weightsPacked),
                iouDebtorId = item.iouDebtorId
            )
        }
        val partials = partialPayments.map {
            PartialRepayment(
                fromMemberId = it.fromMemberId,
                toMemberId = it.toMemberId,
                amountMinor = it.amountMinor
            )
        }
        return ExpenseCalcInput(
            id = expense.id,
            payerId = expense.payerId,
            totalMinor = expense.amountMinor,
            status = statusEnum,
            rule = ruleEnum,
            participantIds = participants,
            weights = weights,
            iouDebtorId = expense.iouDebtorId,
            itemizedLines = lines,
            taxMinor = expense.taxMinor,
            tipMinor = expense.tipMinor,
            partialRepayments = partials
        )
    }
}

object SplitPayloadCodec {
    fun packIds(ids: List<Long>): String = ids.distinct().joinToString(",")

    fun unpackIds(raw: String): List<Long> =
        raw.split(",").mapNotNull { it.trim().toLongOrNull() }

    fun packWeights(map: Map<Long, Long>): String =
        map.entries.joinToString(",") { "${it.key}:${it.value}" }

    fun unpackWeights(raw: String): Map<Long, Long> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<Long, Long>()
        for (pair in raw.split(",")) {
            val parts = pair.split(":")
            if (parts.size == 2) {
                val k = parts[0].trim().toLongOrNull()
                val v = parts[1].trim().toLongOrNull()
                if (k != null && v != null) out[k] = v
            }
        }
        return out
    }
}
