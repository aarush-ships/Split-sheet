package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpenseFull
import com.example.data.MemberEntity
import com.example.data.SettlementEntity
import com.example.data.SplitPayloadCodec
import com.example.engine.CodecEngine
import com.example.engine.CurrencyCode
import com.example.engine.ExpenseCategory
import com.example.engine.ExpenseStatus
import com.example.engine.LedgerTab
import com.example.engine.OptionalColumn
import com.example.engine.RecurrenceInterval
import com.example.engine.SplitEngine
import com.example.engine.SplitRule
import com.example.ui.theme.SplitTheme
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.TabularDateStyle

private val STICKY_TITLE_WIDTH = 178.dp
private val COL_DATE_WIDTH = 86.dp
private val COL_CATEGORY_WIDTH = 126.dp
private val COL_PAYER_WIDTH = 118.dp
private val COL_SPLIT_WIDTH = 104.dp
private val COL_AMOUNT_WIDTH = 112.dp
private val COL_STATUS_WIDTH = 132.dp
private val COL_NET_WIDTH = 106.dp
private val COL_METHOD_WIDTH = 92.dp
private val COL_NOTES_WIDTH = 168.dp
private val COL_CYCLE_WIDTH = 118.dp
private val ROW_HEIGHT = 56.dp

@Composable
fun DatabaseViewToolbar(
    activeTab: LedgerTab,
    visibleColumns: Set<OptionalColumn>,
    onSelectTab: (LedgerTab) -> Unit,
    onToggleColumn: (OptionalColumn) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    var colMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LedgerTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}"),
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) c.primaryInk else c.elevatedCard,
                    border = BorderStroke(0.75.dp, if (selected) c.primaryInk else c.divider)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) c.canvas else c.secondaryInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (activeTab != LedgerTab.SETTLEMENTS) {
            Box {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { colMenuExpanded = true }
                        .testTag("columns_toggle_button"),
                    shape = RoundedCornerShape(9.dp),
                    color = if (visibleColumns.isNotEmpty()) c.accentSoft else c.elevatedCard,
                    border = BorderStroke(0.75.dp, if (visibleColumns.isNotEmpty()) c.accent.copy(alpha = 0.4f) else c.divider)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewColumn,
                            contentDescription = "Toggle columns",
                            tint = if (visibleColumns.isNotEmpty()) c.accent else c.secondaryInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_columns),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (visibleColumns.isNotEmpty()) c.accent else c.primaryInk
                        )
                    }
                }
                DropdownMenu(
                    expanded = colMenuExpanded,
                    onDismissRequest = { colMenuExpanded = false }
                ) {
                    OptionalColumn.entries.forEach { col ->
                        val checked = col in visibleColumns
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Text(col.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            },
                            onClick = { onToggleColumn(col) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PersonFilterStrip(
    members: List<MemberEntity>,
    selectedPersonId: Long?,
    netByMember: Map<Long, Long>,
    currency: CurrencyCode,
    onSelectPerson: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        members.forEach { member ->
            val selected = member.id == selectedPersonId
            val net = netByMember[member.id] ?: 0L
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectPerson(member.id) }
                    .testTag("person_filter_${member.id}"),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) c.accentSoft else c.elevatedCard,
                border = BorderStroke(1.dp, if (selected) c.accent else c.divider)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MemberAvatar(name = member.name, colorIndex = member.colorIndex, size = 24.dp)
                    Column {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.primaryInk
                        )
                        Text(
                            text = currency.format(net, showPlus = true),
                            style = TabularDateStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                            color = when {
                                net > 0L -> c.statusPill(ExpenseStatus.SETTLED).fg
                                net < 0L -> c.statusPill(ExpenseStatus.FLAGGED).fg
                                else -> c.secondaryInk
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotionExpenseTable(
    rows: List<ExpenseFull>,
    members: List<MemberEntity>,
    selfId: Long,
    currency: CurrencyCode,
    activeTab: LedgerTab,
    visibleColumns: Set<OptionalColumn>,
    selectedIds: Set<Long>,
    viewTotalMinor: Long,
    viewSelfShareMinor: Long,
    viewUnsettledMinor: Long,
    onRowInspect: (ExpenseFull) -> Unit,
    onRowToggleSelect: (Long) -> Unit,
    onTogglePin: (ExpenseFull) -> Unit,
    onInlineStatus: (ExpenseFull, ExpenseStatus) -> Unit,
    onInlineCategory: (ExpenseFull, ExpenseCategory) -> Unit,
    onInlinePayer: (ExpenseFull, Long) -> Unit,
    onInlineSplit: (ExpenseFull, SplitRule, List<Long>, Map<Long, Long>, Long?) -> Unit,
    onGenerateNextCycle: (ExpenseFull) -> Unit,
    onNewExpenseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val sharedHScroll = rememberScrollState()
    val memberById = remember(members) { members.associateBy { it.id } }
    val allMemberIds = remember(members) { members.map { it.id } }
    val selectionMode = selectedIds.isNotEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        HorizontalDivider(thickness = 1.dp, color = c.divider)

        TableHeaderRow(
            scrollState = sharedHScroll,
            visibleColumns = visibleColumns,
            showCycleCol = activeTab == LedgerTab.RECURRING
        )
        HorizontalDivider(thickness = 1.dp, color = c.divider)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("ledger_table_list"),
            contentPadding = PaddingValues(bottom = if (selectionMode) 88.dp else 16.dp)
        ) {
            if (rows.isEmpty()) {
                item(key = "empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = c.secondaryInk.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.empty_ledger_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.primaryInk
                        )
                        Text(
                            text = stringResource(R.string.empty_ledger_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.secondaryInk,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(rows, key = { it.expense.id }) { row ->
                    val isSelected = row.expense.id in selectedIds
                    NotionExpenseRow(
                        row = row,
                        members = members,
                        memberById = memberById,
                        allMemberIds = allMemberIds,
                        selfId = selfId,
                        currency = currency,
                        scrollState = sharedHScroll,
                        visibleColumns = visibleColumns,
                        showCycleCol = activeTab == LedgerTab.RECURRING,
                        isSelected = isSelected,
                        selectionMode = selectionMode,
                        onInspect = { onRowInspect(row) },
                        onToggleSelect = { onRowToggleSelect(row.expense.id) },
                        onTogglePin = { onTogglePin(row) },
                        onInlineStatus = { onInlineStatus(row, it) },
                        onInlineCategory = { onInlineCategory(row, it) },
                        onInlinePayer = { onInlinePayer(row, it) },
                        onInlineSplit = { rule, ids, weights, iou ->
                            onInlineSplit(row, rule, ids, weights, iou)
                        },
                        onGenerateNextCycle = { onGenerateNextCycle(row) }
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = c.divider)
                }
            }

            item(key = "new_expense_ghost_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clickable(onClick = onNewExpenseClick)
                        .padding(horizontal = 16.dp)
                        .testTag("new_expense_ghost_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "+ ${stringResource(R.string.action_new_expense)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = c.accent
                    )
                }
                HorizontalDivider(thickness = 0.75.dp, color = c.divider)
            }
        }

        SummaryFooterBar(
            rowCount = rows.size,
            totalMinor = viewTotalMinor,
            selfShareMinor = viewSelfShareMinor,
            unsettledMinor = viewUnsettledMinor,
            currency = currency
        )
    }
}

@Composable
private fun TableHeaderRow(
    scrollState: ScrollState,
    visibleColumns: Set<OptionalColumn>,
    showCycleCol: Boolean
) {
    val c = SplitTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(c.tableHeader),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(STICKY_TITLE_WIDTH)
                .fillMaxHeight()
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "EXPENSE",
                style = MaterialTheme.typography.labelSmall,
                color = c.secondaryInk
            )
        }
        VerticalDivider(thickness = 1.dp, color = c.divider)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderCell("DATE", COL_DATE_WIDTH)
            HeaderCell("CATEGORY", COL_CATEGORY_WIDTH)
            HeaderCell("PAID BY", COL_PAYER_WIDTH)
            HeaderCell("SPLIT", COL_SPLIT_WIDTH)
            HeaderCell("AMOUNT", COL_AMOUNT_WIDTH, alignEnd = true)
            HeaderCell("STATUS", COL_STATUS_WIDTH)
            if (OptionalColumn.NET_IMPACT in visibleColumns) {
                HeaderCell("YOUR NET", COL_NET_WIDTH, alignEnd = true)
            }
            if (OptionalColumn.PAYMENT_METHOD in visibleColumns) {
                HeaderCell("METHOD", COL_METHOD_WIDTH)
            }
            if (OptionalColumn.NOTES in visibleColumns) {
                HeaderCell("NOTES", COL_NOTES_WIDTH)
            }
            if (showCycleCol) {
                HeaderCell("CYCLE", COL_CYCLE_WIDTH)
            }
        }
    }
}

@Composable
private fun HeaderCell(label: String, width: Dp, alignEnd: Boolean = false) {
    val c = SplitTheme.colors
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .padding(horizontal = 14.dp),
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.secondaryInk,
            maxLines = 1
        )
    }
    VerticalDivider(thickness = 0.5.dp, color = c.divider)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotionExpenseRow(
    row: ExpenseFull,
    members: List<MemberEntity>,
    memberById: Map<Long, MemberEntity>,
    allMemberIds: List<Long>,
    selfId: Long,
    currency: CurrencyCode,
    scrollState: ScrollState,
    visibleColumns: Set<OptionalColumn>,
    showCycleCol: Boolean,
    isSelected: Boolean,
    selectionMode: Boolean,
    onInspect: () -> Unit,
    onToggleSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onInlineStatus: (ExpenseStatus) -> Unit,
    onInlineCategory: (ExpenseCategory) -> Unit,
    onInlinePayer: (Long) -> Unit,
    onInlineSplit: (SplitRule, List<Long>, Map<Long, Long>, Long?) -> Unit,
    onGenerateNextCycle: () -> Unit
) {
    val c = SplitTheme.colors
    val rowBg = if (isSelected) c.rowSelectedBg else c.canvas
    val payer = memberById[row.expense.payerId]
    val participants = remember(row.expense.participantIdsPacked, allMemberIds) {
        SplitPayloadCodec.unpackIds(row.expense.participantIdsPacked).ifEmpty { allMemberIds }
    }

    var catMenu by remember { mutableStateOf(false) }
    var payerMenu by remember { mutableStateOf(false) }
    var splitMenu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .background(rowBg)
            .testTag("expense_row_${row.expense.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .width(STICKY_TITLE_WIDTH)
                .fillMaxHeight()
                .combinedClickable(
                    onClick = { if (selectionMode) onToggleSelect() else onInspect() },
                    onLongClick = onToggleSelect
                )
                .padding(start = 8.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = { if (selectionMode) onToggleSelect() else onTogglePin() },
                modifier = Modifier.size(30.dp)
            ) {
                when {
                    isSelected -> Icon(
                        imageVector = Icons.Rounded.CheckBox,
                        contentDescription = "Selected",
                        tint = c.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    selectionMode -> Icon(
                        imageVector = Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = "Select row",
                        tint = c.secondaryInk,
                        modifier = Modifier.size(18.dp)
                    )
                    row.expense.isPinned -> Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Unpin expense",
                        tint = c.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pin expense",
                        tint = c.secondaryInk.copy(alpha = 0.28f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.expense.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = c.primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val hasMeta = row.expense.receiptPath != null ||
                    row.subItems.isNotEmpty() ||
                    row.recurrenceEnum != RecurrenceInterval.NONE
                if (hasMeta) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (row.expense.receiptPath != null) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Has receipt",
                                tint = c.secondaryInk,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        if (row.subItems.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Splitscreen,
                                contentDescription = "Itemized receipt",
                                tint = c.accent,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${row.subItems.size} items",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.secondaryInk
                            )
                        }
                        if (row.recurrenceEnum != RecurrenceInterval.NONE) {
                            Icon(
                                imageVector = Icons.Rounded.Autorenew,
                                contentDescription = "Recurring",
                                tint = c.secondaryInk,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }

        VerticalDivider(thickness = 1.dp, color = c.divider)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TableCell(COL_DATE_WIDTH) {
                Text(
                    text = CodecEngine.formatShortDate(row.expense.dateEpochDay),
                    style = TabularDateStyle,
                    color = c.secondaryInk,
                    maxLines = 1
                )
            }

            TableCell(COL_CATEGORY_WIDTH) {
                Box {
                    CategoryPill(
                        category = row.categoryEnum,
                        onClick = { catMenu = true }
                    )
                    DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                        ExpenseCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { CategoryPill(category = cat) },
                                onClick = {
                                    catMenu = false
                                    onInlineCategory(cat)
                                }
                            )
                        }
                    }
                }
            }

            TableCell(COL_PAYER_WIDTH) {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { payerMenu = true }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        MemberAvatar(
                            name = payer?.name ?: "?",
                            colorIndex = payer?.colorIndex ?: 0,
                            size = 24.dp
                        )
                        Text(
                            text = payer?.name ?: "Member",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = c.primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = payerMenu, onDismissRequest = { payerMenu = false }) {
                        members.forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MemberAvatar(name = m.name, colorIndex = m.colorIndex, size = 22.dp)
                                        Text(m.name, style = MaterialTheme.typography.bodyMedium)
                                    }
                                },
                                onClick = {
                                    payerMenu = false
                                    onInlinePayer(m.id)
                                }
                            )
                        }
                    }
                }
            }

            TableCell(COL_SPLIT_WIDTH) {
                Box {
                    SplitRulePill(
                        rule = row.ruleEnum,
                        memberCount = participants.size,
                        onClick = { splitMenu = true }
                    )
                    DropdownMenu(expanded = splitMenu, onDismissRequest = { splitMenu = false }) {
                        SplitRule.entries.forEach { rule ->
                            DropdownMenuItem(
                                text = { Text(rule.label, style = MaterialTheme.typography.bodyMedium) },
                                onClick = {
                                    splitMenu = false
                                    val debtor = if (rule == SplitRule.IOU) {
                                        members.firstOrNull { it.id != row.expense.payerId }?.id ?: row.expense.payerId
                                    } else null
                                    onInlineSplit(rule, allMemberIds, emptyMap(), debtor)
                                }
                            )
                        }
                    }
                }
            }

            TableCell(COL_AMOUNT_WIDTH, alignEnd = true) {
                Text(
                    text = currency.format(row.effectiveAmountMinor),
                    style = TabularAmountStyle,
                    color = if (row.statusEnum == ExpenseStatus.WAIVED) c.secondaryInk else c.primaryInk,
                    maxLines = 1
                )
            }

            TableCell(COL_STATUS_WIDTH) {
                Box {
                    StatusPill(
                        status = row.statusEnum,
                        onClick = { statusMenu = true }
                    )
                    DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                        ExpenseStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { StatusPill(status = st) },
                                onClick = {
                                    statusMenu = false
                                    onInlineStatus(st)
                                }
                            )
                        }
                    }
                }
            }

            if (OptionalColumn.NET_IMPACT in visibleColumns) {
                val net = remember(row, allMemberIds, selfId) {
                    SplitEngine.selfNetImpact(row.toCalcInput(allMemberIds), selfId)
                }
                TableCell(COL_NET_WIDTH, alignEnd = true) {
                    Text(
                        text = if (net == 0L) "—" else currency.format(net, showPlus = true),
                        style = TabularAmountStyle,
                        color = when {
                            net > 0L -> c.statusPill(ExpenseStatus.SETTLED).fg
                            net < 0L -> c.statusPill(ExpenseStatus.FLAGGED).fg
                            else -> c.secondaryInk
                        },
                        maxLines = 1
                    )
                }
            }

            if (OptionalColumn.PAYMENT_METHOD in visibleColumns) {
                TableCell(COL_METHOD_WIDTH) {
                    Text(
                        text = row.methodEnum.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.secondaryInk,
                        maxLines = 1
                    )
                }
            }

            if (OptionalColumn.NOTES in visibleColumns) {
                TableCell(COL_NOTES_WIDTH) {
                    Text(
                        text = row.expense.notes.ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (showCycleCol) {
                TableCell(COL_CYCLE_WIDTH) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onGenerateNextCycle),
                        shape = RoundedCornerShape(8.dp),
                        color = c.accentSoft
                    ) {
                        Text(
                            text = "Next Cycle",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCell(
    width: Dp,
    alignEnd: Boolean = false,
    content: @Composable () -> Unit
) {
    val c = SplitTheme.colors
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .padding(horizontal = 14.dp),
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        content()
    }
    VerticalDivider(thickness = 0.5.dp, color = c.divider)
}

@Composable
private fun SummaryFooterBar(
    rowCount: Int,
    totalMinor: Long,
    selfShareMinor: Long,
    unsettledMinor: Long,
    currency: CurrencyCode
) {
    val c = SplitTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("summary_footer_bar"),
        color = c.tableHeader,
        border = BorderStroke(1.dp, c.divider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FooterMetric(label = "TOTAL ($rowCount)", value = currency.format(totalMinor), valueColor = c.primaryInk)
            FooterMetric(label = "YOUR SHARE", value = currency.format(selfShareMinor), valueColor = c.primaryInk)
            FooterMetric(
                label = "UNSETTLED",
                value = currency.format(unsettledMinor),
                valueColor = if (unsettledMinor > 0L) c.statusPill(ExpenseStatus.PENDING).fg else c.statusPill(ExpenseStatus.SETTLED).fg
            )
        }
    }
}

@Composable
private fun FooterMetric(label: String, value: String, valueColor: Color) {
    val c = SplitTheme.colors
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = c.secondaryInk)
        Text(text = value, style = TabularAmountStyle, color = valueColor)
    }
}

@Composable
fun SettlementsHistoryList(
    settlements: List<SettlementEntity>,
    members: List<MemberEntity>,
    currency: CurrencyCode,
    onDeleteSettlement: (SettlementEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val byId = remember(members) { members.associateBy { it.id } }

    Column(modifier = modifier.fillMaxSize()) {
        HorizontalDivider(thickness = 1.dp, color = c.divider)
        if (settlements.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No settlements recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.secondaryInk
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(settlements, key = { it.id }) { tx ->
                    val from = byId[tx.fromMemberId]
                    val to = byId[tx.toMemberId]
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = c.elevatedCard,
                        border = BorderStroke(1.dp, c.divider)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MemberAvatar(name = from?.name ?: "?", colorIndex = from?.colorIndex ?: 0, size = 28.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = from?.name ?: "Member",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.primaryInk
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowForward,
                                        contentDescription = "paid",
                                        tint = c.secondaryInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = to?.name ?: "Member",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.primaryInk
                                    )
                                }
                                Text(
                                    text = "${CodecEngine.formatShortDate(tx.dateEpochDay)} • ${tx.note.ifBlank { "Settlement" }}",
                                    style = TabularDateStyle,
                                    color = c.secondaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = currency.format(tx.amountMinor),
                                style = TabularAmountStyle,
                                color = c.statusPill(ExpenseStatus.SETTLED).fg
                            )
                            IconButton(
                                onClick = { onDeleteSettlement(tx) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete settlement",
                                    tint = c.secondaryInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
