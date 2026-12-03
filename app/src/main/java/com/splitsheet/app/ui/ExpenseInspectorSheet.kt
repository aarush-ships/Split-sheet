package com.splitsheet.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.splitsheet.app.data.ExpenseFull
import com.splitsheet.app.data.MemberEntity
import com.splitsheet.app.data.PartialPaymentEntity
import com.splitsheet.app.data.SplitPayloadCodec
import com.splitsheet.app.data.SubItemEntity
import com.splitsheet.app.engine.CodecEngine
import com.splitsheet.app.engine.CurrencyCode
import com.splitsheet.app.engine.ExpenseCalcInput
import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.ItemizedLine
import com.splitsheet.app.engine.MemberAvatarStyle
import com.splitsheet.app.engine.PaymentMethod
import com.splitsheet.app.engine.RecurrenceInterval
import com.splitsheet.app.engine.SplitEngine
import com.splitsheet.app.engine.SplitRule
import com.splitsheet.app.ui.theme.SplitTheme
import com.splitsheet.app.ui.theme.TabularAmountStyle
import com.splitsheet.app.ui.theme.TabularDateStyle
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseInspectorSheet(
    row: ExpenseFull,
    members: List<MemberEntity>,
    currency: CurrencyCode,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amountMinor: Long,
        dateEpochDay: Long,
        category: ExpenseCategory,
        payerId: Long,
        rule: SplitRule,
        status: ExpenseStatus,
        recurrence: RecurrenceInterval,
        method: PaymentMethod,
        notes: String,
        taxMinor: Long,
        tipMinor: Long,
        participantIds: List<Long>,
        weights: Map<Long, Long>,
        iouDebtorId: Long?
    ) -> Unit,
    onDelete: () -> Unit,
    onGenerateNextCycle: () -> Unit,
    onAddSubItem: (title: String, amountMinor: Long, rule: SplitRule, participants: List<Long>, iouDebtorId: Long?) -> Unit,
    onDeleteSubItem: (SubItemEntity) -> Unit,
    onLogPartial: (fromMemberId: Long, amountMinor: Long, note: String) -> Unit,
    onDeletePartial: (PartialPaymentEntity) -> Unit,
    onAttachReceipt: (Uri) -> Unit,
    onRemoveReceipt: () -> Unit
) {
    val c = SplitTheme.colors
    val memberStyle = SplitTheme.memberStyle
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allMemberIds = remember(members) { members.map { it.id } }

    var title by remember(row.expense.id) { mutableStateOf(row.expense.title) }
    var amountText by remember(row.expense.id, row.expense.amountMinor) {
        mutableStateOf(formatMinorForField(row.expense.amountMinor))
    }
    var dateEpochDay by remember(row.expense.id) { mutableLongStateOf(row.expense.dateEpochDay) }
    var category by remember(row.expense.id) { mutableStateOf(row.categoryEnum) }
    var payerId by remember(row.expense.id) { mutableLongStateOf(row.expense.payerId) }
    var splitRule by remember(row.expense.id) { mutableStateOf(row.ruleEnum) }
    var status by remember(row.expense.id) { mutableStateOf(row.statusEnum) }
    var recurrence by remember(row.expense.id) { mutableStateOf(row.recurrenceEnum) }
    var paymentMethod by remember(row.expense.id) { mutableStateOf(row.methodEnum) }
    var notes by remember(row.expense.id) { mutableStateOf(row.expense.notes) }
    var taxText by remember(row.expense.id) { mutableStateOf(if (row.expense.taxMinor > 0) formatMinorForField(row.expense.taxMinor) else "") }
    var tipText by remember(row.expense.id) { mutableStateOf(if (row.expense.tipMinor > 0) formatMinorForField(row.expense.tipMinor) else "") }

    var participants by remember(row.expense.id) {
        mutableStateOf(SplitPayloadCodec.unpackIds(row.expense.participantIdsPacked).ifEmpty { allMemberIds })
    }
    var iouDebtorId by remember(row.expense.id) {
        mutableStateOf(row.expense.iouDebtorId ?: members.firstOrNull { it.id != row.expense.payerId }?.id)
    }
    val weightInputs = remember(row.expense.id) {
        mutableStateMapOf<Long, String>().apply {
            val saved = SplitPayloadCodec.unpackWeights(row.expense.weightsPacked)
            members.forEach { m ->
                val v = saved[m.id]
                put(
                    m.id,
                    when {
                        v == null -> if (row.ruleEnum == SplitRule.RATIO) "1" else ""
                        row.ruleEnum == SplitRule.EXACT -> formatMinorForField(v)
                        row.ruleEnum == SplitRule.PERCENTAGE -> (v / 100L).toString()
                        else -> v.toString()
                    }
                )
            }
        }
    }

    var subTitle by remember { mutableStateOf("") }
    var subAmount by remember { mutableStateOf("") }
    var subRule by remember { mutableStateOf(SplitRule.EQUAL) }
    var subIouDebtor by remember { mutableStateOf(members.firstOrNull { !it.isSelf }?.id ?: members.firstOrNull()?.id) }

    var partialFromId by remember(row.expense.id) {
        mutableLongStateOf(members.firstOrNull { it.id != row.expense.payerId }?.id ?: payerId)
    }
    var partialAmount by remember { mutableStateOf("") }
    var partialNote by remember { mutableStateOf("") }

    var showReceiptFullscreen by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachReceipt(uri)
    }

    val parsedAmount = CurrencyCode.parseToMinorUnits(amountText) ?: 0L
    val parsedTax = CurrencyCode.parseToMinorUnits(taxText) ?: 0L
    val parsedTip = CurrencyCode.parseToMinorUnits(tipText) ?: 0L
    val computedWeights = remember(splitRule, weightInputs.toMap(), participants) {
        participants.associateWith { id ->
            val raw = weightInputs[id].orEmpty().trim()
            when (splitRule) {
                SplitRule.EXACT -> CurrencyCode.parseToMinorUnits(raw) ?: 0L
                SplitRule.PERCENTAGE -> (raw.toLongOrNull() ?: 0L) * 100L
                SplitRule.RATIO -> (raw.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                else -> 0L
            }
        }
    }

    val liveShares = remember(
        parsedAmount, parsedTax, parsedTip, splitRule, participants, computedWeights, iouDebtorId, row.subItems
    ) {
        val itemizedLines = row.subItems.map { s ->
            ItemizedLine(
                title = s.title,
                amountMinor = s.amountMinor,
                rule = runCatching { SplitRule.valueOf(s.splitRule) }.getOrDefault(SplitRule.EQUAL),
                participantIds = SplitPayloadCodec.unpackIds(s.participantIdsPacked).ifEmpty { participants },
                iouDebtorId = s.iouDebtorId
            )
        }
        SplitEngine.computeExpenseShares(
            ExpenseCalcInput(
                id = row.expense.id,
                payerId = payerId,
                totalMinor = parsedAmount,
                status = status,
                rule = splitRule,
                participantIds = participants,
                weights = computedWeights,
                iouDebtorId = iouDebtorId,
                itemizedLines = itemizedLines,
                taxMinor = parsedTax,
                tipMinor = parsedTip
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = c.bgElevated,
        contentColor = c.labelPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Expense details",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.labelPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("inspector_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete expense",
                            tint = c.negativeText
                        )
                    }
                    Button(
                        onClick = {
                            onSave(
                                title, parsedAmount, dateEpochDay, category, payerId,
                                splitRule, status, recurrence, paymentMethod, notes,
                                parsedTax, parsedTip, participants, computedWeights, iouDebtorId
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("inspector_save_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accentBlue, contentColor = c.onAccent),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        elevation = null
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspector_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = if (row.subItems.isNotEmpty()) {
                        formatMinorForField(row.subItems.sumOf { it.amountMinor } + parsedTax + parsedTip)
                    } else amountText,
                    onValueChange = { amountText = it },
                    enabled = row.subItems.isEmpty(),
                    label = { Text("Amount (${currency.symbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TabularAmountStyle.copy(color = c.labelPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inspector_amount_input")
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = c.bgSecondary,
                    border = BorderStroke(1.dp, c.separatorOpaque)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { dateEpochDay -= 1 }) { Text("-1d", color = c.accentBlue) }
                        Text(
                            text = CodecEngine.formatShortDate(dateEpochDay),
                            style = TabularDateStyle,
                            color = c.labelPrimary
                        )
                        TextButton(onClick = { dateEpochDay += 1 }) { Text("+1d", color = c.accentBlue) }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InspectorSectionLabel("Status")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseStatus.entries.forEach { st ->
                        val active = st == status
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = c.transparent,
                            border = BorderStroke(if (active) 1.5.dp else 0.dp, if (active) c.accentBlue else c.transparent)
                        ) {
                            StatusPill(
                                status = st,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                onClick = { status = st }
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InspectorSectionLabel("Category")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        val active = cat == category
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = c.transparent,
                            border = BorderStroke(if (active) 1.5.dp else 0.dp, if (active) c.accentBlue else c.transparent)
                        ) {
                            CategoryPill(
                                category = cat,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                onClick = { category = cat }
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InspectorSectionLabel("Paid by")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    members.forEach { m ->
                        val active = m.id == payerId
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { payerId = m.id },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) c.accentSoft else c.bgSecondary,
                            border = BorderStroke(1.dp, if (active) c.accentBlue else c.separatorOpaque)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MemberAvatar(
                                    name = m.name,
                                    colorIndex = m.colorIndex,
                                    avatarPath = m.avatarPath,
                                    compact = true,
                                    isHighlighted = active
                                )
                                if (memberStyle != MemberAvatarStyle.NAME_PILL) {
                                    Text(m.name, style = MaterialTheme.typography.labelMedium, color = c.labelPrimary)
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InspectorSectionLabel("Split rule")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SplitRule.entries.forEach { r ->
                        val active = r == splitRule
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { splitRule = r },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) c.labelPrimary else c.bgSecondary,
                            border = BorderStroke(0.5.dp, if (active) c.labelPrimary else c.separatorOpaque)
                        ) {
                            Text(
                                text = r.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.bgPrimary else c.labelSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = c.bgSecondary,
                    border = BorderStroke(0.5.dp, c.separatorOpaque)
                ) {
                    Column {
                        members.forEachIndexed { idx, m ->
                            val included = m.id in participants
                            val share = liveShares[m.id] ?: 0L
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (splitRule == SplitRule.IOU) {
                                                iouDebtorId = m.id
                                                if (m.id !in participants) participants = participants + m.id
                                            } else {
                                                participants = if (included && participants.size > 1) {
                                                    participants - m.id
                                                } else if (!included) {
                                                    participants + m.id
                                                } else participants
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MemberAvatar(
                                        name = m.name,
                                        colorIndex = m.colorIndex,
                                        avatarPath = m.avatarPath,
                                        compact = true,
                                        isHighlighted = m.id == payerId
                                    )
                                    if (memberStyle != MemberAvatarStyle.NAME_PILL) {
                                        Text(
                                            text = m.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (included || (splitRule == SplitRule.IOU && iouDebtorId == m.id)) c.labelPrimary else c.labelSecondary
                                        )
                                    }
                                    if (splitRule == SplitRule.IOU && iouDebtorId == m.id) {
                                        SemanticPill(text = "Owes 100%", colors = c.splitRulePill(SplitRule.IOU))
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (included && row.subItems.isEmpty() &&
                                        (splitRule == SplitRule.EXACT || splitRule == SplitRule.PERCENTAGE || splitRule == SplitRule.RATIO)
                                    ) {
                                        val suffix = when (splitRule) {
                                            SplitRule.PERCENTAGE -> "%"
                                            SplitRule.RATIO -> "x"
                                            else -> currency.symbol
                                        }
                                        OutlinedTextField(
                                            value = weightInputs[m.id].orEmpty(),
                                            onValueChange = { weightInputs[m.id] = it },
                                            singleLine = true,
                                            placeholder = { Text(suffix) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.width(86.dp)
                                        )
                                    }
                                    Text(
                                        text = currency.format(share),
                                        style = TabularAmountStyle,
                                        color = c.labelPrimary
                                    )
                                }
                            }
                            if (idx < members.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InspectorSectionLabel("Itemized receipt splitter")
                if (row.subItems.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = c.bgSecondary,
                        border = BorderStroke(0.5.dp, c.separatorOpaque)
                    ) {
                        Column {
                            row.subItems.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyMedium, color = c.labelPrimary)
                                        val subRuleEnum = runCatching { SplitRule.valueOf(item.splitRule) }.getOrDefault(SplitRule.EQUAL)
                                        val label = if (subRuleEnum == SplitRule.IOU) {
                                            val who = members.firstOrNull { it.id == item.iouDebtorId }?.name ?: "Member"
                                            "100% $who"
                                        } else "Shared equally"
                                        Text(label, style = MaterialTheme.typography.bodySmall, color = c.labelSecondary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = currency.format(item.amountMinor),
                                            style = TabularAmountStyle,
                                            color = c.labelPrimary
                                        )
                                        IconButton(onClick = { onDeleteSubItem(item) }, modifier = Modifier.size(44.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove line item",
                                                tint = c.labelSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                if (idx < row.subItems.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subTitle,
                        onValueChange = { subTitle = it },
                        label = { Text("Line item") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = subAmount,
                        onValueChange = { subAmount = it },
                        label = { Text(currency.symbol) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.9f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { subRule = SplitRule.EQUAL },
                            shape = RoundedCornerShape(8.dp),
                            color = if (subRule == SplitRule.EQUAL) c.accentSoft else c.bgSecondary,
                            border = BorderStroke(0.5.dp, if (subRule == SplitRule.EQUAL) c.accentBlue else c.separatorOpaque)
                        ) {
                            Text(
                                text = "Split all",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (subRule == SplitRule.EQUAL) c.accentBlue else c.labelSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        members.forEach { m ->
                            val selected = subRule == SplitRule.IOU && subIouDebtor == m.id
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        subRule = SplitRule.IOU
                                        subIouDebtor = m.id
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) c.accentSoft else c.bgSecondary,
                                border = BorderStroke(0.5.dp, if (selected) c.accentBlue else c.separatorOpaque)
                            ) {
                                Text(
                                    text = "100% ${m.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) c.accentBlue else c.labelSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            val amt = CurrencyCode.parseToMinorUnits(subAmount) ?: return@OutlinedButton
                            onAddSubItem(subTitle, amt, subRule, participants, subIouDebtor)
                            subTitle = ""
                            subAmount = ""
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add item", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taxText,
                        onValueChange = { taxText = it },
                        label = { Text("Shared tax (${currency.symbol})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tipText,
                        onValueChange = { tipText = it },
                        label = { Text("Shared tip (${currency.symbol})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InspectorSectionLabel("Receipt photo")
                val receiptPath = row.expense.receiptPath
                if (receiptPath != null && File(receiptPath).exists()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showReceiptFullscreen = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, c.separatorOpaque)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = File(receiptPath),
                                contentDescription = "Attached receipt photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = c.scrimOverlay
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = c.onScrim, modifier = Modifier.size(14.dp))
                                        Text("Zoom", style = MaterialTheme.typography.labelMedium, color = c.onScrim)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.clickable(onClick = onRemoveReceipt),
                                    shape = RoundedCornerShape(8.dp),
                                    color = c.scrimOverlay
                                ) {
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.semanticRed,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("attach_receipt_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Attach receipt photo")
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val paidSoFar = row.partialPayments.sumOf { it.amountMinor }
                val remaining = (row.effectiveAmountMinor - paidSoFar).coerceAtLeast(0L)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InspectorSectionLabel("Partial repayments")
                    if (paidSoFar > 0L) {
                        Text(
                            text = "Remaining ${currency.format(remaining)}",
                            style = TabularDateStyle,
                            color = c.accentBlue
                        )
                    }
                }

                if (row.partialPayments.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = c.bgSecondary,
                        border = BorderStroke(0.5.dp, c.separatorOpaque)
                    ) {
                        Column {
                            row.partialPayments.forEachIndexed { idx, pp ->
                                val who = members.firstOrNull { it.id == pp.fromMemberId }?.name ?: "Member"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("$who repaid ${currency.format(pp.amountMinor)}", style = MaterialTheme.typography.bodyMedium, color = c.labelPrimary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(CodecEngine.formatShortDate(pp.dateEpochDay), style = TabularDateStyle, color = c.labelSecondary)
                                            if (pp.note.isNotBlank()) {
                                                Text(pp.note, style = MaterialTheme.typography.bodySmall, color = c.labelSecondary)
                                            }
                                        }
                                    }
                                    IconButton(onClick = { onDeletePartial(pp) }, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Delete partial", tint = c.labelSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < row.partialPayments.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    members.filter { it.id != payerId }.forEach { m ->
                        val active = m.id == partialFromId
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { partialFromId = m.id },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) c.accentSoft else c.bgSecondary,
                            border = BorderStroke(0.5.dp, if (active) c.accentBlue else c.separatorOpaque)
                        ) {
                            Text(
                                text = "From ${m.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.accentBlue else c.labelSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = partialAmount,
                        onValueChange = { partialAmount = it },
                        label = { Text("Amount (${currency.symbol})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = partialNote,
                        onValueChange = { partialNote = it },
                        label = { Text("Note") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    Button(
                        onClick = {
                            val amt = CurrencyCode.parseToMinorUnits(partialAmount) ?: return@Button
                            onLogPartial(partialFromId, amt, partialNote)
                            partialAmount = ""
                            partialNote = ""
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accentBlue, contentColor = c.onAccent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        elevation = null
                    ) {
                        Text("Log", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InspectorSectionLabel("Recurrence and method")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RecurrenceInterval.entries.forEach { rec ->
                        val active = rec == recurrence
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { recurrence = rec },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) c.labelPrimary else c.bgSecondary,
                            border = BorderStroke(0.5.dp, if (active) c.labelPrimary else c.separatorOpaque)
                        ) {
                            Text(
                                text = rec.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.bgPrimary else c.labelSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (recurrence != RecurrenceInterval.NONE) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onGenerateNextCycle),
                            shape = RoundedCornerShape(8.dp),
                            color = c.accentSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = c.accentBlue, modifier = Modifier.size(14.dp))
                                Text("Generate next cycle", style = MaterialTheme.typography.labelMedium, color = c.accentBlue)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        val active = pm == paymentMethod
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { paymentMethod = pm },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) c.accentSoft else c.bgSecondary,
                            border = BorderStroke(0.5.dp, if (active) c.accentBlue else c.separatorOpaque)
                        ) {
                            Text(
                                text = pm.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.accentBlue else c.labelSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (row.editLogs.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InspectorSectionLabel("Edit history")
                    row.editLogs.sortedByDescending { it.timestampMillis }.take(8).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = log.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.labelPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = CodecEngine.formatTimestamp(log.timestampMillis),
                                style = TabularDateStyle,
                                color = c.labelSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    val fullReceiptPath = row.expense.receiptPath
    if (showReceiptFullscreen && fullReceiptPath != null) {
        PinchZoomReceiptDialog(path = fullReceiptPath, onDismiss = { showReceiptFullscreen = false })
    }
}

@Composable
private fun InspectorSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = SplitTheme.colors.labelSecondary
    )
}

@Composable
private fun PinchZoomReceiptDialog(path: String, onDismiss: () -> Unit) {
    val c = SplitTheme.colors
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.scrimOverlay)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                }
        ) {
            AsyncImage(
                model = File(path),
                contentDescription = "Receipt full preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 40.dp, end = 16.dp)
                    .size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close receipt preview",
                    tint = c.onScrim
                )
            }
        }
    }
}

private fun formatMinorForField(minor: Long): String {
    if (minor <= 0L) return ""
    val major = minor / 100L
    val rem = minor % 100L
    return if (rem == 0L) major.toString() else "$major.${rem.toString().padStart(2, '0')}"
}
