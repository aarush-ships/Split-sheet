package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.TableChart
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LedgerEntity
import com.example.data.MemberEntity
import com.example.engine.CurrencyCode
import com.example.engine.ExpenseStatus
import com.example.engine.ThemeMode
import com.example.ui.theme.SplitTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerSwitcherSheet(
    ledgers: List<LedgerEntity>,
    activeLedgerId: Long?,
    members: List<MemberEntity>,
    onDismiss: () -> Unit,
    onSelectLedger: (Long) -> Unit,
    onCreateLedger: (name: String, currency: CurrencyCode, memberNames: List<String>) -> Unit,
    onAddMember: (name: String, upiId: String?) -> Unit,
    onUpdateMember: (MemberEntity, String, String?) -> Unit,
    onDeleteMember: (MemberEntity) -> Unit
) {
    val c = SplitTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var newLedgerName by remember { mutableStateOf("") }
    var newLedgerMembers by remember { mutableStateOf("You, Partner") }
    var newLedgerCurrency by remember { mutableStateOf(CurrencyCode.INR) }

    var newMemberName by remember { mutableStateOf("") }
    var newMemberUpi by remember { mutableStateOf("") }
    var editingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var editName by remember { mutableStateOf("") }
    var editUpi by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.canvas,
        contentColor = c.primaryInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = "Ledgers & Members", style = MaterialTheme.typography.titleLarge, color = c.primaryInk)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ledgers.forEach { ledger ->
                    val selected = ledger.id == activeLedgerId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectLedger(ledger.id)
                                onDismiss()
                            }
                            .testTag("switch_ledger_${ledger.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) c.accentSoft else c.elevatedCard,
                        border = BorderStroke(1.dp, if (selected) c.accent else c.divider)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = ledger.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.primaryInk
                                )
                                Text(
                                    text = CurrencyCode.fromCode(ledger.currencyCode).label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.secondaryInk
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active", tint = c.accent)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = c.divider)
            Text(text = "Active Ledger Members (${members.size}/8)", style = MaterialTheme.typography.titleMedium, color = c.primaryInk)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                members.forEach { m ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                editingMember = m
                                editName = m.name
                                editUpi = m.upiId.orEmpty()
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = c.elevatedCard,
                        border = BorderStroke(0.75.dp, c.divider)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MemberAvatar(name = m.name, colorIndex = m.colorIndex, size = 28.dp)
                                Column {
                                    Text(
                                        text = if (m.isSelf) "${m.name} (You)" else m.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = c.primaryInk
                                    )
                                    Text(
                                        text = m.upiId?.takeIf { it.isNotBlank() } ?: "Tap to add UPI ID",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.secondaryInk
                                    )
                                }
                            }
                            if (!m.isSelf && members.size > 2) {
                                IconButton(onClick = { onDeleteMember(m) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove member", tint = c.secondaryInk, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            editingMember?.let { target ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = c.elevatedCard,
                    border = BorderStroke(1.dp, c.accent.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Edit ${target.name}", style = MaterialTheme.typography.labelLarge, color = c.primaryInk)
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editUpi,
                            onValueChange = { editUpi = it },
                            label = { Text("UPI ID (optional, e.g. name@okaxis)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdateMember(target, editName, editUpi)
                                    editingMember = null
                                },
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                                elevation = null
                            ) { Text("Update") }
                            OutlinedButton(
                                onClick = { editingMember = null },
                                shape = RoundedCornerShape(9.dp)
                            ) { Text("Cancel") }
                        }
                    }
                }
            }

            if (members.size < 8) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newMemberName,
                        onValueChange = { newMemberName = it },
                        label = { Text("New member") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newMemberUpi,
                        onValueChange = { newMemberUpi = it },
                        label = { Text("UPI ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1.1f)
                    )
                    Button(
                        onClick = {
                            onAddMember(newMemberName, newMemberUpi)
                            newMemberName = ""
                            newMemberUpi = ""
                        },
                        enabled = newMemberName.isNotBlank(),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        elevation = null
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add member", modifier = Modifier.size(18.dp))
                    }
                }
            }

            HorizontalDivider(color = c.divider)
            Text(text = "+ New Ledger", style = MaterialTheme.typography.titleMedium, color = c.primaryInk)

            OutlinedTextField(
                value = newLedgerName,
                onValueChange = { newLedgerName = it },
                label = { Text("Ledger name (e.g., Tokyo Trip)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_ledger_name_input")
            )
            OutlinedTextField(
                value = newLedgerMembers,
                onValueChange = { newLedgerMembers = it },
                label = { Text("Members (comma-separated, first is you)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CurrencyCode.entries.forEach { code ->
                    val active = code == newLedgerCurrency
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { newLedgerCurrency = code },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) c.primaryInk else c.elevatedCard
                    ) {
                        Text(
                            text = "${code.code} (${code.symbol})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) c.canvas else c.secondaryInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Button(
                onClick = {
                    val names = newLedgerMembers.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onCreateLedger(newLedgerName, newLedgerCurrency, names)
                    newLedgerName = ""
                    onDismiss()
                },
                enabled = newLedgerName.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_ledger_button"),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                elevation = null
            ) {
                Text("Create Ledger", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndExportSheet(
    themeMode: ThemeMode,
    currency: CurrencyCode,
    hasSampleLedgers: Boolean,
    onDismiss: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectCurrency: (CurrencyCode) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onExportMarkdown: () -> Unit,
    onClearSampleData: () -> Unit
) {
    val c = SplitTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.canvas,
        contentColor = c.primaryInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "Settings & Data", style = MaterialTheme.typography.titleLarge, color = c.primaryInk)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Appearance", style = MaterialTheme.typography.labelMedium, color = c.secondaryInk)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val active = mode == themeMode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectTheme(mode) }
                                .testTag("theme_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) c.primaryInk else c.elevatedCard,
                            border = BorderStroke(0.75.dp, if (active) c.primaryInk else c.divider)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) c.canvas else c.primaryInk,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Ledger Currency", style = MaterialTheme.typography.labelMedium, color = c.secondaryInk)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyCode.entries.forEach { code ->
                        val active = code == currency
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectCurrency(code) }
                                .testTag("currency_${code.code.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) c.accentSoft else c.elevatedCard,
                            border = BorderStroke(1.dp, if (active) c.accent else c.divider)
                        ) {
                            Text(
                                text = "${code.symbol} ${code.code}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) c.accent else c.primaryInk,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = c.divider)
            Text(text = "Offline Backup & Export (SAF)", style = MaterialTheme.typography.titleMedium, color = c.primaryInk)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onExportJson()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Backup .JSON")
                }
                OutlinedButton(
                    onClick = {
                        onImportJson()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore .JSON")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onExportCsv()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export .CSV")
                }
                OutlinedButton(
                    onClick = {
                        onExportMarkdown()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Notion .MD")
                }
            }

            if (hasSampleLedgers) {
                HorizontalDivider(color = c.divider)
                OutlinedButton(
                    onClick = {
                        onClearSampleData()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_sample_data_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, c.statusPill(ExpenseStatus.FLAGGED).fg.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = c.statusPill(ExpenseStatus.FLAGGED).fg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Clear Sample Data",
                        color = c.statusPill(ExpenseStatus.FLAGGED).fg
                    )
                }
            }

            Text(
                text = "100% offline • Zero accounts • Zero telemetry • All data stays on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = c.secondaryInk
            )
        }
    }
}
