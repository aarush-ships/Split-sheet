package com.splitsheet.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.splitsheet.app.data.DemoSeeder
import com.splitsheet.app.data.EditLogEntity
import com.splitsheet.app.data.ExpenseEntity
import com.splitsheet.app.data.ExpenseFull
import com.splitsheet.app.data.ExpensePresetEntity
import com.splitsheet.app.data.LedgerEntity
import com.splitsheet.app.data.MemberEntity
import com.splitsheet.app.data.PartialPaymentEntity
import com.splitsheet.app.data.PreferencesStore
import com.splitsheet.app.data.ReceiptStorage
import com.splitsheet.app.data.SettlementEntity
import com.splitsheet.app.data.SplitPayloadCodec
import com.splitsheet.app.data.SplitSheetDao
import com.splitsheet.app.data.SplitSheetDatabase
import com.splitsheet.app.data.SubItemEntity
import com.splitsheet.app.data.UserPrefs
import com.splitsheet.app.engine.BalanceReport
import com.splitsheet.app.engine.CodecEngine
import com.splitsheet.app.engine.CurrencyCode
import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.ExportBundle
import com.splitsheet.app.engine.ExportExpense
import com.splitsheet.app.engine.ExportLedger
import com.splitsheet.app.engine.ExportMember
import com.splitsheet.app.engine.ExportPartialPayment
import com.splitsheet.app.engine.ExportSettlement
import com.splitsheet.app.engine.ExportSubItem
import com.splitsheet.app.engine.LedgerSearch
import com.splitsheet.app.engine.LedgerTab
import com.splitsheet.app.engine.MemberAvatarStyle
import com.splitsheet.app.engine.OptionalColumn
import com.splitsheet.app.engine.PaymentMethod
import com.splitsheet.app.engine.QuickAddParser
import com.splitsheet.app.engine.RecurrenceInterval
import com.splitsheet.app.engine.SettlementCalcInput
import com.splitsheet.app.engine.SplitEngine
import com.splitsheet.app.engine.SplitRule
import com.splitsheet.app.engine.TabularExportRow
import com.splitsheet.app.engine.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SnackbarNotice(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val canUndo: Boolean = false
)

sealed interface UndoAction {
    data class RestoreDeleted(val snapshots: List<ExpenseFull>) : UndoAction
    data class RevertStatuses(val previous: List<Pair<Long, String>>) : UndoAction
    data class RevertCategories(val previous: List<Pair<Long, String>>) : UndoAction
}

data class LedgerUiState(
    val prefs: UserPrefs = UserPrefs(),
    val ledgers: List<LedgerEntity> = emptyList(),
    val activeLedger: LedgerEntity? = null,
    val currency: CurrencyCode = CurrencyCode.INR,
    val members: List<MemberEntity> = emptyList(),
    val allExpenses: List<ExpenseFull> = emptyList(),
    val filteredExpenses: List<ExpenseFull> = emptyList(),
    val settlements: List<SettlementEntity> = emptyList(),
    val presets: List<ExpensePresetEntity> = emptyList(),
    val balanceReport: BalanceReport = BalanceReport(emptyMap(), emptyList(), 0L),
    val plainBalance: String = "All settled up",
    val monthlyTotalMinor: Long = 0L,
    val monthlySelfShareMinor: Long = 0L,
    val pendingCount: Int = 0,
    val flaggedCount: Int = 0,
    val viewTotalMinor: Long = 0L,
    val viewSelfShareMinor: Long = 0L,
    val viewUnsettledMinor: Long = 0L,
    val selectedIds: Set<Long> = emptySet(),
    val personFilterId: Long? = null,
    val searchQuery: String = "",
    val quickInput: String = "",
    val inspectedExpenseId: Long? = null,
    val notice: SnackbarNotice? = null
) {
    val inspectedExpense: ExpenseFull?
        get() = inspectedExpenseId?.let { id -> allExpenses.firstOrNull { it.expense.id == id } }

    val selfMember: MemberEntity?
        get() = members.firstOrNull { it.isSelf } ?: members.firstOrNull()
}

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModel(app: Application) : AndroidViewModel(app) {

    private val dao: SplitSheetDao = SplitSheetDatabase.get(app).dao()
    private val prefsStore = PreferencesStore(app)

    private val selectedIdsFlow = MutableStateFlow<Set<Long>>(emptySet())
    private val personFilterFlow = MutableStateFlow<Long?>(null)
    private val quickInputFlow = MutableStateFlow("")
    private val searchQueryFlow = MutableStateFlow("")
    private val inspectedIdFlow = MutableStateFlow<Long?>(null)
    private val noticeFlow = MutableStateFlow<SnackbarNotice?>(null)
    private val undoStack = ArrayDeque<UndoAction>()

    private val ledgersFlow = dao.observeLedgers()
    private val prefsFlow = prefsStore.prefs

    private val activeLedgerFlow = combine(ledgersFlow, prefsFlow) { ledgers, prefs ->
        ledgers.firstOrNull { it.id == prefs.activeLedgerId } ?: ledgers.firstOrNull()
    }

    private val ledgerDataFlow = activeLedgerFlow.flatMapLatest { ledger ->
        if (ledger == null) {
            flowOf(LedgerBundle(null, emptyList(), emptyList(), emptyList(), emptyList()))
        } else {
            combine(
                dao.observeMembers(ledger.id),
                dao.observeExpenses(ledger.id),
                dao.observeSettlements(ledger.id),
                dao.observePresets(ledger.id)
            ) { members, expenses, settlements, presets ->
                LedgerBundle(ledger, members, expenses, settlements, presets)
            }
        }
    }

    private val ephemeralFlow = combine(
        selectedIdsFlow,
        personFilterFlow,
        quickInputFlow,
        inspectedIdFlow,
        combine(noticeFlow, searchQueryFlow) { notice, search -> notice to search }
    ) { sel, person, quick, inspected, noticeAndSearch ->
        EphemeralUi(sel, person, quick, inspected, noticeAndSearch.first, noticeAndSearch.second)
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        prefsFlow,
        ledgersFlow,
        ledgerDataFlow,
        ephemeralFlow
    ) { prefs, ledgers, bundle, eph ->
        buildUiState(prefs, ledgers, bundle, eph)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState()
    )

    init {
        viewModelScope.launch {
            DemoSeeder.seedIfEmpty(dao, prefsStore)
        }
    }

    fun setQuickInput(text: String) {
        quickInputFlow.value = text
    }

    fun setSearchQuery(query: String) {
        selectedIdsFlow.value = emptySet()
        searchQueryFlow.value = query
    }

    fun openInspector(expenseId: Long?) {
        inspectedIdFlow.value = expenseId
    }

    fun clearNotice() {
        noticeFlow.value = null
    }

    fun selectLedger(ledgerId: Long) {
        selectedIdsFlow.value = emptySet()
        personFilterFlow.value = null
        inspectedIdFlow.value = null
        viewModelScope.launch { prefsStore.setActiveLedger(ledgerId) }
    }

    fun selectTab(tab: LedgerTab) {
        selectedIdsFlow.value = emptySet()
        viewModelScope.launch { prefsStore.setActiveTab(tab) }
    }

    fun setPersonFilter(memberId: Long?) {
        personFilterFlow.value = memberId
    }

    fun toggleOptionalColumn(col: OptionalColumn) {
        viewModelScope.launch { prefsStore.toggleOptionalColumn(col) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsStore.setTheme(mode) }
    }

    fun cycleThemeMode() {
        val next = when (uiState.value.prefs.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
    }

    fun setMemberStyle(style: MemberAvatarStyle) {
        viewModelScope.launch { prefsStore.setMemberStyle(style) }
    }

    fun setDefaultCurrency(code: CurrencyCode) {
        viewModelScope.launch {
            prefsStore.setDefaultCurrency(code)
            uiState.value.activeLedger?.let {
                dao.updateLedger(it.copy(currencyCode = code.code))
            }
        }
    }

    fun toggleSelectRow(expenseId: Long) {
        selectedIdsFlow.update { set ->
            if (expenseId in set) set - expenseId else set + expenseId
        }
    }

    fun clearSelection() {
        selectedIdsFlow.value = emptySet()
    }

    fun submitQuickAdd() {
        val state = uiState.value
        val ledger = state.activeLedger ?: return
        val members = state.members
        if (members.isEmpty()) return

        val parsed = QuickAddParser.parse(state.quickInput, members.map { it.toRef() })
        val amount = parsed.amountMinor?.takeIf { it > 0L } ?: return
        val payerId = parsed.payerId ?: state.selfMember?.id ?: members.first().id
        val memberIds = members.map { it.id }

        val weights = if (parsed.ratioWeights.isNotEmpty()) {
            memberIds.zip(parsed.ratioWeights).toMap()
        } else {
            emptyMap()
        }

        val iouTarget = if (parsed.splitRule == SplitRule.IOU) {
            parsed.iouTargetId ?: members.firstOrNull { it.id != payerId }?.id ?: payerId
        } else {
            null
        }

        viewModelScope.launch {
            val id = dao.insertExpense(
                ExpenseEntity(
                    ledgerId = ledger.id,
                    title = parsed.title,
                    amountMinor = amount,
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    category = parsed.category.name,
                    payerId = payerId,
                    splitRule = parsed.splitRule.name,
                    status = ExpenseStatus.PENDING.name,
                    paymentMethod = PaymentMethod.UPI.name,
                    participantIdsPacked = SplitPayloadCodec.packIds(memberIds),
                    weightsPacked = SplitPayloadCodec.packWeights(weights),
                    iouDebtorId = iouTarget
                )
            )
            dao.insertEditLog(EditLogEntity(expenseId = id, summary = "Quick-added \"${parsed.title}\""))
            quickInputFlow.value = ""
            postNotice("Added ${parsed.title}")
        }
    }

    fun addFromPreset(preset: ExpensePresetEntity) {
        val state = uiState.value
        val ledger = state.activeLedger ?: return
        val payerId = state.selfMember?.id ?: state.members.firstOrNull()?.id ?: return
        val memberIds = state.members.map { it.id }

        viewModelScope.launch {
            val id = dao.insertExpense(
                ExpenseEntity(
                    ledgerId = ledger.id,
                    title = preset.title,
                    amountMinor = preset.amountMinor,
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    category = preset.category,
                    payerId = payerId,
                    splitRule = preset.splitRule,
                    status = ExpenseStatus.PENDING.name,
                    recurrence = preset.recurrence,
                    participantIdsPacked = SplitPayloadCodec.packIds(memberIds)
                )
            )
            dao.insertEditLog(EditLogEntity(expenseId = id, summary = "Added from preset ${preset.title}"))
            postNotice("Added ${preset.title}")
        }
    }

    fun addNewBlankExpenseAndInspect() {
        val state = uiState.value
        val ledger = state.activeLedger ?: return
        val payerId = state.selfMember?.id ?: state.members.firstOrNull()?.id ?: return
        val memberIds = state.members.map { it.id }

        viewModelScope.launch {
            val id = dao.insertExpense(
                ExpenseEntity(
                    ledgerId = ledger.id,
                    title = "Untitled Expense",
                    amountMinor = 0L,
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    category = ExpenseCategory.DINING.name,
                    payerId = payerId,
                    splitRule = SplitRule.EQUAL.name,
                    status = ExpenseStatus.PENDING.name,
                    participantIdsPacked = SplitPayloadCodec.packIds(memberIds)
                )
            )
            dao.insertEditLog(EditLogEntity(expenseId = id, summary = "Created expense"))
            inspectedIdFlow.value = id
        }
    }

    fun updateInlineStatus(row: ExpenseFull, newStatus: ExpenseStatus) {
        if (row.statusEnum == newStatus) return
        pushUndo(UndoAction.RevertStatuses(listOf(row.expense.id to row.expense.status)))
        viewModelScope.launch {
            dao.updateExpense(row.expense.copy(status = newStatus.name, updatedAt = System.currentTimeMillis()))
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Status -> ${newStatus.label}"))
        }
    }

    fun updateInlineCategory(row: ExpenseFull, category: ExpenseCategory) {
        if (row.categoryEnum == category) return
        pushUndo(UndoAction.RevertCategories(listOf(row.expense.id to row.expense.category)))
        viewModelScope.launch {
            dao.updateExpense(row.expense.copy(category = category.name, updatedAt = System.currentTimeMillis()))
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Category -> ${category.label}"))
        }
    }

    fun updateInlinePayer(row: ExpenseFull, payerId: Long) {
        if (row.expense.payerId == payerId) return
        val payerName = uiState.value.members.firstOrNull { it.id == payerId }?.name ?: "Member"
        viewModelScope.launch {
            dao.updateExpense(row.expense.copy(payerId = payerId, updatedAt = System.currentTimeMillis()))
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Paid by -> $payerName"))
        }
    }

    fun updateInlineSplit(
        row: ExpenseFull,
        rule: SplitRule,
        participantIds: List<Long>,
        weights: Map<Long, Long>,
        iouDebtorId: Long?
    ) {
        viewModelScope.launch {
            dao.updateExpense(
                row.expense.copy(
                    splitRule = rule.name,
                    participantIdsPacked = SplitPayloadCodec.packIds(participantIds),
                    weightsPacked = SplitPayloadCodec.packWeights(weights),
                    iouDebtorId = iouDebtorId,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Split rule -> ${rule.label}"))
        }
    }

    fun togglePin(row: ExpenseFull) {
        viewModelScope.launch {
            val next = !row.expense.isPinned
            dao.updateExpense(row.expense.copy(isPinned = next, updatedAt = System.currentTimeMillis()))
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = if (next) "Pinned to top" else "Unpinned"))
        }
    }

    fun generateNextCycle(row: ExpenseFull) {
        val interval = row.recurrenceEnum
        if (interval == RecurrenceInterval.NONE) return
        val baseDate = LocalDate.ofEpochDay(row.expense.dateEpochDay)
        val nextDate = when (interval) {
            RecurrenceInterval.WEEKLY -> baseDate.plusWeeks(1)
            RecurrenceInterval.MONTHLY -> baseDate.plusMonths(1)
            RecurrenceInterval.YEARLY -> baseDate.plusYears(1)
            RecurrenceInterval.NONE -> baseDate
        }
        viewModelScope.launch {
            val newId = dao.insertExpense(
                row.expense.copy(
                    id = 0L,
                    dateEpochDay = nextDate.toEpochDay(),
                    status = ExpenseStatus.PENDING.name,
                    receiptPath = null,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.insertEditLog(EditLogEntity(expenseId = newId, summary = "Generated next ${interval.label.lowercase()} cycle"))
            postNotice("Generated ${row.expense.title} for ${CodecEngine.formatShortDate(nextDate.toEpochDay())}")
        }
    }

    fun updateExpenseDetails(
        row: ExpenseFull,
        title: String,
        amountMinor: Long,
        dateEpochDay: Long,
        category: ExpenseCategory,
        payerId: Long,
        rule: SplitRule,
        status: ExpenseStatus,
        recurrence: RecurrenceInterval,
        paymentMethod: PaymentMethod,
        notes: String,
        taxMinor: Long,
        tipMinor: Long,
        participantIds: List<Long>,
        weights: Map<Long, Long>,
        iouDebtorId: Long?
    ) {
        val cleanTitle = title.trim().ifEmpty { "Untitled Expense" }
        val finalAmount = if (row.subItems.isNotEmpty()) {
            row.subItems.sumOf { it.amountMinor } + taxMinor + tipMinor
        } else {
            amountMinor.coerceAtLeast(0L)
        }
        viewModelScope.launch {
            dao.updateExpense(
                row.expense.copy(
                    title = cleanTitle,
                    amountMinor = finalAmount,
                    dateEpochDay = dateEpochDay,
                    category = category.name,
                    payerId = payerId,
                    splitRule = rule.name,
                    status = status.name,
                    recurrence = recurrence.name,
                    paymentMethod = paymentMethod.name,
                    notes = notes.trim(),
                    taxMinor = taxMinor.coerceAtLeast(0L),
                    tipMinor = tipMinor.coerceAtLeast(0L),
                    participantIdsPacked = SplitPayloadCodec.packIds(participantIds),
                    weightsPacked = SplitPayloadCodec.packWeights(weights),
                    iouDebtorId = iouDebtorId,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Updated expense details"))
            postNotice("Saved changes")
        }
    }

    fun addSubItem(
        row: ExpenseFull,
        title: String,
        amountMinor: Long,
        rule: SplitRule,
        participantIds: List<Long>,
        iouDebtorId: Long?
    ) {
        if (title.isBlank() || amountMinor <= 0L) return
        viewModelScope.launch {
            dao.insertSubItem(
                SubItemEntity(
                    expenseId = row.expense.id,
                    title = title.trim(),
                    amountMinor = amountMinor,
                    splitRule = rule.name,
                    participantIdsPacked = SplitPayloadCodec.packIds(participantIds),
                    iouDebtorId = iouDebtorId
                )
            )
            val newSum = row.subItems.sumOf { it.amountMinor } + amountMinor + row.expense.taxMinor + row.expense.tipMinor
            dao.updateExpense(row.expense.copy(amountMinor = newSum, updatedAt = System.currentTimeMillis()))
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Added line item \"$title\""))
        }
    }

    fun deleteSubItem(row: ExpenseFull, item: SubItemEntity) {
        viewModelScope.launch {
            dao.deleteSubItem(item.id)
            val remaining = row.subItems.filter { it.id != item.id }
            val newSum = if (remaining.isEmpty()) row.expense.amountMinor else {
                remaining.sumOf { it.amountMinor } + row.expense.taxMinor + row.expense.tipMinor
            }
            dao.updateExpense(row.expense.copy(amountMinor = newSum, updatedAt = System.currentTimeMillis()))
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Removed line item \"${item.title}\""))
        }
    }

    fun logPartialRepayment(row: ExpenseFull, fromMemberId: Long, amountMinor: Long, note: String) {
        if (amountMinor <= 0L) return
        viewModelScope.launch {
            dao.insertPartialPayment(
                PartialPaymentEntity(
                    expenseId = row.expense.id,
                    fromMemberId = fromMemberId,
                    toMemberId = row.expense.payerId,
                    amountMinor = amountMinor,
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    note = note.trim()
                )
            )
            if (row.statusEnum != ExpenseStatus.PARTIAL) {
                dao.updateExpense(row.expense.copy(status = ExpenseStatus.PARTIAL.name, updatedAt = System.currentTimeMillis()))
            }
            val who = uiState.value.members.firstOrNull { it.id == fromMemberId }?.name ?: "Member"
            val fmt = uiState.value.currency.format(amountMinor)
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Logged $fmt partial payment from $who"))
            postNotice("Logged partial repayment")
        }
    }

    fun deletePartialRepayment(row: ExpenseFull, payment: PartialPaymentEntity) {
        viewModelScope.launch {
            dao.deletePartialPayment(payment.id)
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Removed partial payment"))
        }
    }

    fun attachReceipt(row: ExpenseFull, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ReceiptStorage.saveCompressedWebP(getApplication(), uri) ?: run {
                postNotice("Could not process image")
                return@launch
            }
            ReceiptStorage.deleteIfExists(row.expense.receiptPath)
            dao.updateExpense(row.expense.copy(receiptPath = savedPath, updatedAt = System.currentTimeMillis()))
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Attached receipt photo"))
            postNotice("Receipt attached")
        }
    }

    fun removeReceipt(row: ExpenseFull) {
        viewModelScope.launch {
            ReceiptStorage.deleteIfExists(row.expense.receiptPath)
            dao.updateExpense(row.expense.copy(receiptPath = null, updatedAt = System.currentTimeMillis()))
            dao.insertEditLog(EditLogEntity(expenseId = row.expense.id, summary = "Removed receipt photo"))
        }
    }

    fun bulkMarkStatus(status: ExpenseStatus) {
        val ids = selectedIdsFlow.value.toList()
        if (ids.isEmpty()) return
        val prev = uiState.value.allExpenses
            .filter { it.expense.id in ids }
            .map { it.expense.id to it.expense.status }
        pushUndo(UndoAction.RevertStatuses(prev))
        viewModelScope.launch {
            dao.updateExpenseStatusBulk(ids, status.name)
            ids.forEach { id ->
                dao.insertEditLog(EditLogEntity(expenseId = id, summary = "Bulk status -> ${status.label}"))
            }
            selectedIdsFlow.value = emptySet()
            postNotice("Marked ${ids.size} rows ${status.label}", canUndo = true)
        }
    }

    fun bulkChangeCategory(category: ExpenseCategory) {
        val ids = selectedIdsFlow.value.toList()
        if (ids.isEmpty()) return
        val prev = uiState.value.allExpenses
            .filter { it.expense.id in ids }
            .map { it.expense.id to it.expense.category }
        pushUndo(UndoAction.RevertCategories(prev))
        viewModelScope.launch {
            dao.updateExpenseCategoryBulk(ids, category.name)
            selectedIdsFlow.value = emptySet()
            postNotice("Updated ${ids.size} rows to ${category.label}", canUndo = true)
        }
    }

    fun deleteExpenseSingle(row: ExpenseFull) {
        pushUndo(UndoAction.RestoreDeleted(listOf(row)))
        inspectedIdFlow.value = null
        viewModelScope.launch {
            dao.deleteExpensesBulk(listOf(row.expense.id))
            postNotice("Deleted \"${row.expense.title}\"", canUndo = true)
        }
    }

    fun bulkDeleteSelected() {
        val ids = selectedIdsFlow.value.toList()
        if (ids.isEmpty()) return
        val snapshots = uiState.value.allExpenses.filter { it.expense.id in ids }
        pushUndo(UndoAction.RestoreDeleted(snapshots))
        viewModelScope.launch {
            dao.deleteExpensesBulk(ids)
            selectedIdsFlow.value = emptySet()
            postNotice("Deleted ${ids.size} expenses", canUndo = true)
        }
    }

    fun undoLastAction() {
        val action = undoStack.removeLastOrNull() ?: return
        viewModelScope.launch {
            when (action) {
                is UndoAction.RestoreDeleted -> {
                    action.snapshots.forEach { dao.restoreExpenseSnapshot(it) }
                    postNotice("Restored ${action.snapshots.size} row(s)")
                }
                is UndoAction.RevertStatuses -> {
                    action.previous.forEach { (id, status) ->
                        dao.updateExpenseStatusBulk(listOf(id), status)
                    }
                    postNotice("Reverted status change")
                }
                is UndoAction.RevertCategories -> {
                    action.previous.forEach { (id, cat) ->
                        dao.updateExpenseCategoryBulk(listOf(id), cat)
                    }
                    postNotice("Reverted category change")
                }
            }
        }
    }

    fun settleAllPending() {
        val state = uiState.value
        val ledger = state.activeLedger ?: return
        val transfers = state.balanceReport.simplifiedTransfers
        val unsettledIds = state.allExpenses.filter { it.statusEnum.countsInDebt }.map { it.expense.id }
        if (unsettledIds.isEmpty() && transfers.isEmpty()) return

        viewModelScope.launch {
            if (unsettledIds.isNotEmpty()) {
                dao.updateExpenseStatusBulk(unsettledIds, ExpenseStatus.SETTLED.name)
            }
            val today = LocalDate.now().toEpochDay()
            for (tx in transfers) {
                dao.insertSettlement(
                    SettlementEntity(
                        ledgerId = ledger.id,
                        fromMemberId = tx.fromMemberId,
                        toMemberId = tx.toMemberId,
                        amountMinor = tx.amountMinor,
                        dateEpochDay = today,
                        note = "Settled all pending rows",
                        appliesToBalance = false
                    )
                )
            }
            postNotice("All pending rows settled")
        }
    }

    fun settleSelectedRows() {
        val state = uiState.value
        val ledger = state.activeLedger ?: return
        val ids = state.selectedIds.toList()
        if (ids.isEmpty()) return

        val chosen = state.allExpenses.filter { it.expense.id in ids && it.statusEnum.countsInDebt }
        if (chosen.isEmpty()) {
            selectedIdsFlow.value = emptySet()
            return
        }

        val memberIds = state.members.map { it.id }
        val report = SplitEngine.computeBalances(
            members = state.members.map { it.toRef() },
            expenses = chosen.map { it.toCalcInput(memberIds) },
            settlements = emptyList()
        )
        viewModelScope.launch {
            dao.updateExpenseStatusBulk(chosen.map { it.expense.id }, ExpenseStatus.SETTLED.name)
            val today = LocalDate.now().toEpochDay()
            for (tx in report.simplifiedTransfers) {
                dao.insertSettlement(
                    SettlementEntity(
                        ledgerId = ledger.id,
                        fromMemberId = tx.fromMemberId,
                        toMemberId = tx.toMemberId,
                        amountMinor = tx.amountMinor,
                        dateEpochDay = today,
                        note = "Settled ${chosen.size} selected rows",
                        appliesToBalance = false
                    )
                )
            }
            selectedIdsFlow.value = emptySet()
            postNotice("Settled ${chosen.size} selected rows")
        }
    }

    fun recordCustomTransfer(fromId: Long, toId: Long, amountMinor: Long, note: String) {
        val ledger = uiState.value.activeLedger ?: return
        if (fromId == toId || amountMinor <= 0L) return
        viewModelScope.launch {
            dao.insertSettlement(
                SettlementEntity(
                    ledgerId = ledger.id,
                    fromMemberId = fromId,
                    toMemberId = toId,
                    amountMinor = amountMinor,
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    note = note.trim().ifEmpty { "Partial transfer" },
                    appliesToBalance = true
                )
            )
            postNotice("Recorded transfer of ${uiState.value.currency.format(amountMinor)}")
        }
    }

    fun deleteSettlement(settlement: SettlementEntity) {
        viewModelScope.launch {
            dao.deleteSettlement(settlement.id)
            postNotice("Deleted settlement record")
        }
    }

    fun createLedger(name: String, currency: CurrencyCode, memberNames: List<String>) {
        val cleanName = name.trim().ifEmpty { "New Ledger" }
        val cleanMembers = memberNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(8)
        viewModelScope.launch {
            val ledgerId = dao.insertLedger(
                LedgerEntity(name = cleanName, currencyCode = currency.code, isSample = false)
            )
            val list = if (cleanMembers.isEmpty()) listOf("You", "Partner") else cleanMembers
            list.forEachIndexed { idx, mName ->
                dao.insertMember(
                    MemberEntity(
                        ledgerId = ledgerId,
                        name = mName,
                        isSelf = idx == 0,
                        colorIndex = idx
                    )
                )
            }
            prefsStore.setActiveLedger(ledgerId)
            postNotice("Created ledger \"$cleanName\"")
        }
    }

    fun addMemberToActiveLedger(name: String, upiId: String?) {
        val state = uiState.value
        val ledger = state.activeLedger ?: return
        if (state.members.size >= 8 || name.isBlank()) return
        viewModelScope.launch {
            dao.insertMember(
                MemberEntity(
                    ledgerId = ledger.id,
                    name = name.trim(),
                    isSelf = state.members.isEmpty(),
                    colorIndex = state.members.size,
                    upiId = upiId?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            postNotice("Added ${name.trim()}")
        }
    }

    fun updateMember(member: MemberEntity, name: String, upiId: String?) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.updateMember(
                member.copy(
                    name = name.trim(),
                    upiId = upiId?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            postNotice("Updated ${name.trim()}")
        }
    }

    fun attachMemberAvatar(member: MemberEntity, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ReceiptStorage.saveAvatarWebP(getApplication(), uri) ?: run {
                postNotice("Could not process photo")
                return@launch
            }
            ReceiptStorage.deleteIfExists(member.avatarPath)
            dao.updateMember(member.copy(avatarPath = savedPath))
            postNotice("Updated photo for ${member.name}")
        }
    }

    fun removeMemberAvatar(member: MemberEntity) {
        viewModelScope.launch {
            ReceiptStorage.deleteIfExists(member.avatarPath)
            dao.updateMember(member.copy(avatarPath = null))
            postNotice("Removed photo for ${member.name}")
        }
    }

    fun deleteMember(member: MemberEntity) {
        if (member.isSelf || uiState.value.members.size <= 2) return
        viewModelScope.launch {
            ReceiptStorage.deleteIfExists(member.avatarPath)
            dao.deleteMember(member.id)
            postNotice("Removed ${member.name}")
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            dao.deleteSampleLedgers()
            if (dao.countLedgers() == 0) {
                val freshId = dao.insertLedger(
                    LedgerEntity(
                        name = "Personal Shared",
                        currencyCode = uiState.value.prefs.defaultCurrency.code,
                        isSample = false
                    )
                )
                dao.insertMember(MemberEntity(ledgerId = freshId, name = "You", isSelf = true, colorIndex = 0))
                dao.insertMember(MemberEntity(ledgerId = freshId, name = "Partner", isSelf = false, colorIndex = 1))
                prefsStore.setActiveLedger(freshId)
            } else {
                val first = dao.getAllLedgersOnce().firstOrNull()
                if (first != null) prefsStore.setActiveLedger(first.id)
            }
            postNotice("Sample data cleared")
        }
    }

    fun buildCsvForRows(onlySelected: Boolean): String {
        val state = uiState.value
        val rows = if (onlySelected && state.selectedIds.isNotEmpty()) {
            state.allExpenses.filter { it.expense.id in state.selectedIds }
        } else {
            state.filteredExpenses
        }
        return CodecEngine.encodeCsv(rows.toExportRows(state.members), state.currency)
    }

    fun buildMarkdownForRows(onlySelected: Boolean): String {
        val state = uiState.value
        val rows = if (onlySelected && state.selectedIds.isNotEmpty()) {
            state.allExpenses.filter { it.expense.id in state.selectedIds }
        } else {
            state.filteredExpenses
        }
        return CodecEngine.encodeMarkdown(
            ledgerName = state.activeLedger?.name ?: "SplitSheet",
            rows = rows.toExportRows(state.members),
            currency = state.currency
        )
    }

    suspend fun buildFullJsonBackup(): String {
        val ledgers = dao.getAllLedgersOnce()
        val exportLedgers = ledgers.map { ledger ->
            val members = dao.getMembersOnce(ledger.id)
            val keyById = members.mapIndexed { idx, m -> m.id to "m$idx" }.toMap()
            val expenses = dao.getExpensesOnce(ledger.id)
            val settlements = dao.getSettlementsOnce(ledger.id)

            ExportLedger(
                name = ledger.name,
                currencyCode = ledger.currencyCode,
                members = members.mapIndexed { idx, m ->
                    ExportMember(
                        key = "m$idx",
                        name = m.name,
                        isSelf = m.isSelf,
                        colorIndex = m.colorIndex,
                        upiId = m.upiId
                    )
                },
                expenses = expenses.map { full ->
                    val e = full.expense
                    val participants = SplitPayloadCodec.unpackIds(e.participantIdsPacked)
                        .mapNotNull { keyById[it] }
                    val weights = SplitPayloadCodec.unpackWeights(e.weightsPacked)
                        .mapNotNull { (k, v) -> keyById[k]?.let { it to v } }
                        .toMap()
                    ExportExpense(
                        title = e.title,
                        amountMinor = e.amountMinor,
                        dateEpochDay = e.dateEpochDay,
                        category = e.category,
                        payerKey = keyById[e.payerId] ?: "m0",
                        splitRule = e.splitRule,
                        status = e.status,
                        recurrence = e.recurrence,
                        isPinned = e.isPinned,
                        paymentMethod = e.paymentMethod,
                        notes = e.notes,
                        taxMinor = e.taxMinor,
                        tipMinor = e.tipMinor,
                        participantKeys = participants,
                        weightsByKey = weights,
                        iouDebtorKey = e.iouDebtorId?.let { keyById[it] },
                        subItems = full.subItems.map { s ->
                            ExportSubItem(
                                title = s.title,
                                amountMinor = s.amountMinor,
                                splitRule = s.splitRule,
                                participantKeys = SplitPayloadCodec.unpackIds(s.participantIdsPacked)
                                    .mapNotNull { keyById[it] },
                                weightsByKey = SplitPayloadCodec.unpackWeights(s.weightsPacked)
                                    .mapNotNull { (k, v) -> keyById[k]?.let { it to v } }
                                    .toMap(),
                                iouDebtorKey = s.iouDebtorId?.let { keyById[it] }
                            )
                        },
                        partialPayments = full.partialPayments.map { p ->
                            ExportPartialPayment(
                                fromKey = keyById[p.fromMemberId] ?: "m0",
                                toKey = keyById[p.toMemberId] ?: "m0",
                                amountMinor = p.amountMinor,
                                dateEpochDay = p.dateEpochDay,
                                note = p.note
                            )
                        }
                    )
                },
                settlements = settlements.map { s ->
                    ExportSettlement(
                        fromKey = keyById[s.fromMemberId] ?: "m0",
                        toKey = keyById[s.toMemberId] ?: "m0",
                        amountMinor = s.amountMinor,
                        dateEpochDay = s.dateEpochDay,
                        note = s.note,
                        appliesToBalance = s.appliesToBalance
                    )
                }
            )
        }
        return CodecEngine.encodeJson(
            ExportBundle(exportedAtMillis = System.currentTimeMillis(), ledgers = exportLedgers)
        )
    }

    fun importJsonBackup(jsonText: String) {
        viewModelScope.launch {
            val bundle = CodecEngine.decodeJson(jsonText)
            if (bundle == null || bundle.ledgers.isEmpty()) {
                postNotice("Invalid backup JSON file")
                return@launch
            }
            var firstLedgerId: Long? = null
            for (el in bundle.ledgers) {
                val ledgerId = dao.insertLedger(
                    LedgerEntity(name = el.name, currencyCode = el.currencyCode, isSample = false)
                )
                if (firstLedgerId == null) firstLedgerId = ledgerId
                val idByKey = mutableMapOf<String, Long>()
                for (em in el.members) {
                    val mId = dao.insertMember(
                        MemberEntity(
                            ledgerId = ledgerId,
                            name = em.name,
                            isSelf = em.isSelf,
                            colorIndex = em.colorIndex,
                            upiId = em.upiId
                        )
                    )
                    idByKey[em.key] = mId
                }
                val fallbackId = idByKey.values.firstOrNull() ?: continue
                for (ee in el.expenses) {
                    val pIds = ee.participantKeys.mapNotNull { idByKey[it] }
                    val wMap = ee.weightsByKey.mapNotNull { (k, v) -> idByKey[k]?.let { it to v } }.toMap()
                    val expId = dao.insertExpense(
                        ExpenseEntity(
                            ledgerId = ledgerId,
                            title = ee.title,
                            amountMinor = ee.amountMinor,
                            dateEpochDay = ee.dateEpochDay,
                            category = ee.category,
                            payerId = idByKey[ee.payerKey] ?: fallbackId,
                            splitRule = ee.splitRule,
                            status = ee.status,
                            recurrence = ee.recurrence,
                            isPinned = ee.isPinned,
                            paymentMethod = ee.paymentMethod,
                            notes = ee.notes,
                            taxMinor = ee.taxMinor,
                            tipMinor = ee.tipMinor,
                            participantIdsPacked = SplitPayloadCodec.packIds(pIds),
                            weightsPacked = SplitPayloadCodec.packWeights(wMap),
                            iouDebtorId = ee.iouDebtorKey?.let { idByKey[it] }
                        )
                    )
                    for (sub in ee.subItems) {
                        dao.insertSubItem(
                            SubItemEntity(
                                expenseId = expId,
                                title = sub.title,
                                amountMinor = sub.amountMinor,
                                splitRule = sub.splitRule,
                                participantIdsPacked = SplitPayloadCodec.packIds(sub.participantKeys.mapNotNull { idByKey[it] }),
                                weightsPacked = SplitPayloadCodec.packWeights(
                                    sub.weightsByKey.mapNotNull { (k, v) -> idByKey[k]?.let { it to v } }.toMap()
                                ),
                                iouDebtorId = sub.iouDebtorKey?.let { idByKey[it] }
                            )
                        )
                    }
                    for (pp in ee.partialPayments) {
                        dao.insertPartialPayment(
                            PartialPaymentEntity(
                                expenseId = expId,
                                fromMemberId = idByKey[pp.fromKey] ?: fallbackId,
                                toMemberId = idByKey[pp.toKey] ?: fallbackId,
                                amountMinor = pp.amountMinor,
                                dateEpochDay = pp.dateEpochDay,
                                note = pp.note
                            )
                        )
                    }
                }
                for (es in el.settlements) {
                    dao.insertSettlement(
                        SettlementEntity(
                            ledgerId = ledgerId,
                            fromMemberId = idByKey[es.fromKey] ?: fallbackId,
                            toMemberId = idByKey[es.toKey] ?: fallbackId,
                            amountMinor = es.amountMinor,
                            dateEpochDay = es.dateEpochDay,
                            note = es.note,
                            appliesToBalance = es.appliesToBalance
                        )
                    )
                }
            }
            firstLedgerId?.let { prefsStore.setActiveLedger(it) }
            postNotice("Imported ${bundle.ledgers.size} ledger(s)")
        }
    }

    private fun pushUndo(action: UndoAction) {
        undoStack.addLast(action)
        while (undoStack.size > 15) undoStack.removeFirst()
    }

    private fun postNotice(msg: String, canUndo: Boolean = false) {
        noticeFlow.value = SnackbarNotice(message = msg, canUndo = canUndo)
    }

    private fun buildUiState(
        prefs: UserPrefs,
        ledgers: List<LedgerEntity>,
        bundle: LedgerBundle,
        eph: EphemeralUi
    ): LedgerUiState {
        val ledger = bundle.ledger
        val currency = CurrencyCode.fromCode(ledger?.currencyCode ?: prefs.defaultCurrency.code)
        val members = bundle.members
        val memberRefs = members.map { it.toRef() }
        val memberIds = members.map { it.id }
        val selfId = members.firstOrNull { it.isSelf }?.id ?: memberIds.firstOrNull() ?: 0L

        val calcExpenses = bundle.expenses.map { it.toCalcInput(memberIds) }
        val calcSettlements = bundle.settlements.map {
            SettlementCalcInput(it.fromMemberId, it.toMemberId, it.amountMinor, it.appliesToBalance)
        }
        val report = SplitEngine.computeBalances(memberRefs, calcExpenses, calcSettlements)
        val plainBalance = SplitEngine.buildPlainEnglishBalance(memberRefs, report, currency)

        val now = LocalDate.now()
        var monthlyTotal = 0L
        var monthlySelf = 0L
        var pendingCnt = 0
        var flaggedCnt = 0

        for (row in bundle.expenses) {
            when (row.statusEnum) {
                ExpenseStatus.PENDING, ExpenseStatus.PARTIAL -> pendingCnt++
                ExpenseStatus.FLAGGED -> flaggedCnt++
                else -> {}
            }
            val d = LocalDate.ofEpochDay(row.expense.dateEpochDay)
            if (d.year == now.year && d.month == now.month && row.statusEnum != ExpenseStatus.WAIVED) {
                monthlyTotal += row.effectiveAmountMinor
                val shares = SplitEngine.computeExpenseShares(row.toCalcInput(memberIds))
                monthlySelf += shares[selfId] ?: 0L
            }
        }

        val activePersonFilter = eph.personFilterId ?: members.firstOrNull()?.id
        val filtered = when (prefs.activeTab) {
            LedgerTab.ALL -> bundle.expenses
            LedgerTab.UNSETTLED -> bundle.expenses.filter { it.statusEnum.countsInDebt }
            LedgerTab.RECURRING -> bundle.expenses.filter { it.recurrenceEnum != RecurrenceInterval.NONE }
            LedgerTab.FLAGGED -> bundle.expenses.filter { it.statusEnum == ExpenseStatus.FLAGGED }
            LedgerTab.BY_PERSON -> bundle.expenses.filter { row ->
                activePersonFilter == null ||
                    row.expense.payerId == activePersonFilter ||
                    SplitPayloadCodec.unpackIds(row.expense.participantIdsPacked).contains(activePersonFilter)
            }
            LedgerTab.SETTLEMENTS -> bundle.expenses
        }.let { rows ->
            if (eph.searchQuery.isBlank()) {
                rows
            } else {
                val names = members.associate { it.id to it.name }
                rows.filter { row ->
                    LedgerSearch.matches(
                        query = eph.searchQuery,
                        title = row.expense.title,
                        notes = row.expense.notes,
                        categoryLabel = row.categoryEnum.label,
                        payerName = names[row.expense.payerId]
                    )
                }
            }
        }

        var viewTotal = 0L
        var viewSelf = 0L
        var viewUnsettled = 0L
        for (row in filtered) {
            viewTotal += row.effectiveAmountMinor
            val shares = SplitEngine.computeExpenseShares(row.toCalcInput(memberIds))
            viewSelf += shares[selfId] ?: 0L
            if (row.statusEnum.countsInDebt) {
                viewUnsettled += row.effectiveAmountMinor -
                    if (row.statusEnum == ExpenseStatus.PARTIAL) row.partialPayments.sumOf { it.amountMinor } else 0L
            }
        }

        return LedgerUiState(
            prefs = prefs,
            ledgers = ledgers,
            activeLedger = ledger,
            currency = currency,
            members = members,
            allExpenses = bundle.expenses,
            filteredExpenses = filtered,
            settlements = bundle.settlements,
            presets = bundle.presets,
            balanceReport = report,
            plainBalance = plainBalance,
            monthlyTotalMinor = monthlyTotal,
            monthlySelfShareMinor = monthlySelf,
            pendingCount = pendingCnt,
            flaggedCount = flaggedCnt,
            viewTotalMinor = viewTotal,
            viewSelfShareMinor = viewSelf,
            viewUnsettledMinor = viewUnsettled.coerceAtLeast(0L),
            selectedIds = eph.selectedIds,
            personFilterId = activePersonFilter,
            searchQuery = eph.searchQuery,
            quickInput = eph.quickInput,
            inspectedExpenseId = eph.inspectedId,
            notice = eph.notice
        )
    }

    private fun List<ExpenseFull>.toExportRows(members: List<MemberEntity>): List<TabularExportRow> {
        val byId = members.associateBy { it.id }
        return map { full ->
            val participants = SplitPayloadCodec.unpackIds(full.expense.participantIdsPacked).ifEmpty {
                members.map { it.id }
            }
            TabularExportRow(
                title = full.expense.title,
                dateEpochDay = full.expense.dateEpochDay,
                category = full.categoryEnum,
                payerName = byId[full.expense.payerId]?.name ?: "Member",
                splitLabel = full.ruleEnum.pillLabel(participants.size),
                amountMinor = full.effectiveAmountMinor,
                status = full.statusEnum,
                paymentMethod = full.methodEnum,
                notes = full.expense.notes
            )
        }
    }

    private data class LedgerBundle(
        val ledger: LedgerEntity?,
        val members: List<MemberEntity>,
        val expenses: List<ExpenseFull>,
        val settlements: List<SettlementEntity>,
        val presets: List<ExpensePresetEntity>
    )

    private data class EphemeralUi(
        val selectedIds: Set<Long>,
        val personFilterId: Long?,
        val quickInput: String,
        val inspectedId: Long?,
        val notice: SnackbarNotice?,
        val searchQuery: String
    )
}
