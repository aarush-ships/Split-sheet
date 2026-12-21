package com.splitsheet.app.ui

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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.splitsheet.app.R
import com.splitsheet.app.data.ExpenseFull
import com.splitsheet.app.data.MemberEntity
import com.splitsheet.app.data.SettlementEntity
import com.splitsheet.app.data.SplitPayloadCodec
import com.splitsheet.app.engine.CodecEngine
import com.splitsheet.app.engine.CurrencyCode
import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.LedgerTab
import com.splitsheet.app.engine.MemberAvatarStyle
import com.splitsheet.app.engine.OptionalColumn
import com.splitsheet.app.engine.RecurrenceInterval
import com.splitsheet.app.engine.SplitEngine
import com.splitsheet.app.engine.SplitRule
import com.splitsheet.app.ui.theme.SplitTheme
import com.splitsheet.app.ui.theme.TabularAmountStyle
import com.splitsheet.app.ui.theme.TabularDateStyle

private val STICKY_TITLE_WIDTH = 188.dp
private val COL_DATE_WIDTH = 96.dp
private val COL_CATEGORY_WIDTH = 132.dp
private val COL_PAYER_WIDTH = 132.dp
private val COL_SPLIT_WIDTH = 108.dp
private val COL_AMOUNT_WIDTH = 124.dp
private val COL_STATUS_WIDTH = 136.dp
private val COL_NET_WIDTH = 116.dp
private val COL_METHOD_WIDTH = 96.dp
private val COL_NOTES_WIDTH = 180.dp
private val COL_CYCLE_WIDTH = 124.dp
private val ROW_HEIGHT = 58.dp

@Composable
fun DatabaseViewToolbar(
    activeTab: LedgerTab,
    visibleColumns: Set<OptionalColumn>,
    horizontalPadding: Dp,
    onSelectTab: (LedgerTab) -> Unit,
    onToggleColumn: (OptionalColumn) -> Unit,
    modifier: Modifier = Modifier,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {}
) {
    val c = SplitTheme.colors
    var colMenuExpanded by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }

    Column(modifier = modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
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
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) c.labelPrimary else c.bgSecondary,
                    border = BorderStroke(0.5.dp, if (selected) c.labelPrimary else c.separatorOpaque)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) c.bgPrimary else c.labelSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (activeTab != LedgerTab.SETTLEMENTS) {
            IconButton(
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) onSearchQueryChange("")
                },
                modifier = Modifier.testTag("search_toggle_button")
            ) {
                Icon(
                    imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (searchOpen) "Close search" else "Search expenses",
                    tint = if (searchQuery.isNotEmpty()) c.accentBlue else c.labelSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { colMenuExpanded = true }
                        .testTag("columns_toggle_button"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (visibleColumns.isNotEmpty()) c.accentSoft else c.bgSecondary,
                    border = BorderStroke(0.5.dp, if (visibleColumns.isNotEmpty()) c.accentBlue else c.separatorOpaque)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewColumn,
                            contentDescription = "Toggle columns",
                            tint = if (visibleColumns.isNotEmpty()) c.accentBlue else c.labelSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_columns),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (visibleColumns.isNotEmpty()) c.accentBlue else c.labelPrimary
                        )
                    }
                }
                DropdownMenu(
                    expanded = colMenuExpanded,
                    onDismissRequest = { colMenuExpanded = false },
                    containerColor = c.bgElevated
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
                                    Text(col.label, style = MaterialTheme.typography.bodyMedium, color = c.labelPrimary)
                                }
                            },
                            onClick = { onToggleColumn(col) }
                        )
                    }
                }
            }
        }
    }

    if (searchOpen && activeTab != LedgerTab.SETTLEMENTS) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = horizontalPadding, end = horizontalPadding, top = 8.dp),
            shape = RoundedCornerShape(8.dp),
            color = c.bgSecondary,
            border = BorderStroke(0.5.dp, c.separatorOpaque)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = c.labelSecondary, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search title, person, category or note",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.labelPrimary),
                        cursorBrush = SolidColor(c.accentBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_field")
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
    horizontalPadding: Dp,
    onSelectPerson: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val memberStyle = SplitTheme.memberStyle
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        members.forEach { member ->
            val selected = member.id == selectedPersonId
            val net = netByMember[member.id] ?: 0L
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectPerson(member.id) }
                    .testTag("person_filter_${member.id}"),
                shape = RoundedCornerShape(8.dp),
                color = if (selected) c.accentSoft else c.bgSecondary,
                border = BorderStroke(1.dp, if (selected) c.accentBlue else c.separatorOpaque)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MemberAvatar(
                        name = member.name,
                        colorIndex = member.colorIndex,
                        avatarPath = member.avatarPath,
                        compact = true,
                        isHighlighted = selected
                    )
                    Column {
                        if (memberStyle != MemberAvatarStyle.NAME_PILL) {
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.labelPrimary
                            )
                        }
                        Text(
                            text = currency.format(net, showPlus = true),
                            style = TabularDateStyle,
                            color = when {
                                net > 0L -> c.positiveText
                                net < 0L -> c.negativeText
                                else -> c.labelSecondary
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
    horizontalPadding: Dp,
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
        HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)

        TableHeaderRow(
            scrollState = sharedHScroll,
            visibleColumns = visibleColumns,
            showCycleCol = activeTab == LedgerTab.RECURRING
        )
        HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("ledger_table_list"),
            contentPadding = PaddingValues(bottom = if (selectionMode) 96.dp else 16.dp)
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
                            tint = c.labelSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.empty_ledger_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.labelPrimary
                        )
                        Text(
                            text = stringResource(R.string.empty_ledger_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary,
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
                    HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                }
            }

            item(key = "new_expense_ghost_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clickable(onClick = onNewExpenseClick)
                        .padding(horizontal = horizontalPadding, vertical = 12.dp)
                        .testTag("new_expense_ghost_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = c.accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_new_expense),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = c.accentBlue
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
            }
        }

        SummaryFooterBar(
            rowCount = rows.size,
            totalMinor = viewTotalMinor,
            selfShareMinor = viewSelfShareMinor,
            unsettledMinor = viewUnsettledMinor,
            currency = currency,
            horizontalPadding = horizontalPadding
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
            .height(44.dp)
            .background(c.bgSecondary),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(STICKY_TITLE_WIDTH)
                .fillMaxHeight()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "Expense",
                style = MaterialTheme.typography.labelMedium,
                color = c.labelSecondary
            )
        }
        VerticalDivider(thickness = 1.dp, color = c.separatorOpaque)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderCell("Date", COL_DATE_WIDTH)
            HeaderCell("Category", COL_CATEGORY_WIDTH)
            HeaderCell("Paid by", COL_PAYER_WIDTH)
            HeaderCell("Split", COL_SPLIT_WIDTH)
            HeaderCell("Amount", COL_AMOUNT_WIDTH, alignEnd = true)
            HeaderCell("Status", COL_STATUS_WIDTH)
            if (OptionalColumn.NET_IMPACT in visibleColumns) {
                HeaderCell("Your net", COL_NET_WIDTH, alignEnd = true)
            }
            if (OptionalColumn.PAYMENT_METHOD in visibleColumns) {
                HeaderCell("Method", COL_METHOD_WIDTH)
            }
            if (OptionalColumn.NOTES in visibleColumns) {
                HeaderCell("Notes", COL_NOTES_WIDTH)
            }
            if (showCycleCol) {
                HeaderCell("Cycle", COL_CYCLE_WIDTH)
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
            .padding(horizontal = 16.dp),
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = c.labelSecondary,
            maxLines = 1
        )
    }
    VerticalDivider(thickness = 0.5.dp, color = c.separatorOpaque)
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
    val memberStyle = SplitTheme.memberStyle
    val rowBg = if (isSelected) c.rowSelectedBg else c.bgPrimary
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
                .padding(start = 6.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = { if (selectionMode) onToggleSelect() else onTogglePin() },
                modifier = Modifier.size(44.dp)
            ) {
                when {
                    isSelected -> Icon(
                        imageVector = Icons.Rounded.CheckBox,
                        contentDescription = "Selected",
                        tint = c.accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    selectionMode -> Icon(
                        imageVector = Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = "Select row",
                        tint = c.labelSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    row.expense.isPinned -> Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Unpin expense",
                        tint = c.accentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pin expense",
                        tint = c.labelTertiary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.expense.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.labelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val hasMeta = row.expense.receiptPath != null ||
                    row.subItems.isNotEmpty() ||
                    row.recurrenceEnum != RecurrenceInterval.NONE
                if (hasMeta) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (row.expense.receiptPath != null) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Has receipt",
                                tint = c.labelSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        if (row.subItems.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Splitscreen,
                                contentDescription = "Itemized receipt",
                                tint = c.accentBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${row.subItems.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.labelSecondary
                            )
                        }
                        if (row.recurrenceEnum != RecurrenceInterval.NONE) {
                            Icon(
                                imageVector = Icons.Rounded.Autorenew,
                                contentDescription = "Recurring",
                                tint = c.labelSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        VerticalDivider(thickness = 1.dp, color = c.separatorOpaque)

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
                    color = c.labelSecondary,
                    maxLines = 1
                )
            }

            TableCell(COL_CATEGORY_WIDTH) {
                Box {
                    CategoryPill(
                        category = row.categoryEnum,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        onClick = { catMenu = true }
                    )
                    DropdownMenu(
                        expanded = catMenu,
                        onDismissRequest = { catMenu = false },
                        containerColor = c.bgElevated
                    ) {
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
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { payerMenu = true }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MemberAvatar(
                            name = payer?.name ?: "?",
                            colorIndex = payer?.colorIndex ?: 0,
                            avatarPath = payer?.avatarPath,
                            compact = true,
                            isHighlighted = true
                        )
                        if (memberStyle != MemberAvatarStyle.NAME_PILL) {
                            Text(
                                text = payer?.name ?: "Member",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.labelPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = payerMenu,
                        onDismissRequest = { payerMenu = false },
                        containerColor = c.bgElevated
                    ) {
                        members.forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MemberAvatar(
                                            name = m.name,
                                            colorIndex = m.colorIndex,
                                            avatarPath = m.avatarPath,
                                            compact = true,
                                            isHighlighted = m.id == row.expense.payerId
                                        )
                                        if (memberStyle != MemberAvatarStyle.NAME_PILL) {
                                            Text(m.name, style = MaterialTheme.typography.bodyMedium, color = c.labelPrimary)
                                        }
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
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        onClick = { splitMenu = true }
                    )
                    DropdownMenu(
                        expanded = splitMenu,
                        onDismissRequest = { splitMenu = false },
                        containerColor = c.bgElevated
                    ) {
                        SplitRule.entries.forEach { rule ->
                            DropdownMenuItem(
                                text = { Text(rule.label, style = MaterialTheme.typography.bodyMedium, color = c.labelPrimary) },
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
                    color = if (row.statusEnum == ExpenseStatus.WAIVED) c.labelSecondary else c.labelPrimary,
                    maxLines = 1
                )
            }

            TableCell(COL_STATUS_WIDTH) {
                Box {
                    StatusPill(
                        status = row.statusEnum,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        onClick = { statusMenu = true }
                    )
                    DropdownMenu(
                        expanded = statusMenu,
                        onDismissRequest = { statusMenu = false },
                        containerColor = c.bgElevated
                    ) {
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
                            net > 0L -> c.positiveText
                            net < 0L -> c.negativeText
                            else -> c.labelSecondary
                        },
                        maxLines = 1
                    )
                }
            }

            if (OptionalColumn.PAYMENT_METHOD in visibleColumns) {
                TableCell(COL_METHOD_WIDTH) {
                    Text(
                        text = row.methodEnum.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary,
                        maxLines = 1
                    )
                }
            }

            if (OptionalColumn.NOTES in visibleColumns) {
                TableCell(COL_NOTES_WIDTH) {
                    Text(
                        text = row.expense.notes.ifBlank { "—" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (showCycleCol) {
                TableCell(COL_CYCLE_WIDTH) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onGenerateNextCycle),
                        shape = RoundedCornerShape(8.dp),
                        color = c.accentSoft
                    ) {
                        Text(
                            text = "Next cycle",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accentBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        content()
    }
    VerticalDivider(thickness = 0.5.dp, color = c.separatorOpaque)
}

@Composable
private fun SummaryFooterBar(
    rowCount: Int,
    totalMinor: Long,
    selfShareMinor: Long,
    unsettledMinor: Long,
    currency: CurrencyCode,
    horizontalPadding: Dp
) {
    val c = SplitTheme.colors
    Column(modifier = Modifier.fillMaxWidth().background(c.bgSecondary).testTag("summary_footer_bar")) {
        HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FooterMetric(label = "Total ($rowCount)", value = currency.format(totalMinor), valueColor = c.labelPrimary)
            FooterMetric(label = "Your share", value = currency.format(selfShareMinor), valueColor = c.labelPrimary)
            FooterMetric(
                label = "Unsettled",
                value = currency.format(unsettledMinor),
                valueColor = if (unsettledMinor > 0L) c.warningText else c.positiveText
            )
        }
    }
}

@Composable
private fun FooterMetric(label: String, value: String, valueColor: Color) {
    val c = SplitTheme.colors
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = c.labelSecondary)
        Text(text = value, style = TabularAmountStyle, color = valueColor)
    }
}

@Composable
fun SettlementsHistoryList(
    settlements: List<SettlementEntity>,
    members: List<MemberEntity>,
    currency: CurrencyCode,
    horizontalPadding: Dp,
    onDeleteSettlement: (SettlementEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val memberStyle = SplitTheme.memberStyle
    val byId = remember(members) { members.associateBy { it.id } }

    Column(modifier = modifier.fillMaxSize()) {
        HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
        if (settlements.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No settlements recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.labelSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(settlements, key = { it.id }) { tx ->
                    val from = byId[tx.fromMemberId]
                    val to = byId[tx.toMemberId]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .padding(horizontal = horizontalPadding, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MemberAvatar(
                            name = from?.name ?: "?",
                            colorIndex = from?.colorIndex ?: 0,
                            avatarPath = from?.avatarPath,
                            isHighlighted = true
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (memberStyle != MemberAvatarStyle.NAME_PILL) {
                                    Text(
                                        text = from?.name ?: "Member",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = c.labelPrimary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "paid",
                                    tint = c.labelSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = to?.name ?: "Member",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.labelPrimary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = CodecEngine.formatShortDate(tx.dateEpochDay),
                                    style = TabularDateStyle,
                                    color = c.labelSecondary
                                )
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        text = tx.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.labelSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Text(
                            text = currency.format(tx.amountMinor),
                            style = TabularAmountStyle,
                            color = c.positiveText
                        )
                        IconButton(
                            onClick = { onDeleteSettlement(tx) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete settlement",
                                tint = c.labelSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                }
            }
        }
    }
}
