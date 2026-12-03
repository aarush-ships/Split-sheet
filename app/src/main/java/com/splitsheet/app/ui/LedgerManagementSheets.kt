package com.splitsheet.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.PhotoCamera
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.splitsheet.app.data.LedgerEntity
import com.splitsheet.app.data.MemberEntity
import com.splitsheet.app.engine.CurrencyCode
import com.splitsheet.app.engine.MemberAvatarStyle
import com.splitsheet.app.engine.ThemeMode
import com.splitsheet.app.ui.theme.SplitTheme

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
    onAttachMemberAvatar: (MemberEntity, Uri) -> Unit,
    onRemoveMemberAvatar: (MemberEntity) -> Unit,
    onDeleteMember: (MemberEntity) -> Unit
) {
    val c = SplitTheme.colors
    val memberStyle = SplitTheme.memberStyle
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var newLedgerName by remember { mutableStateOf("") }
    var newLedgerMembers by remember { mutableStateOf("You, Partner") }
    var newLedgerCurrency by remember { mutableStateOf(CurrencyCode.INR) }

    var newMemberName by remember { mutableStateOf("") }
    var newMemberUpi by remember { mutableStateOf("") }
    var editingMemberId by remember { mutableStateOf<Long?>(null) }
    var editName by remember { mutableStateOf("") }
    var editUpi by remember { mutableStateOf("") }

    val editingMember = remember(members, editingMemberId) {
        editingMemberId?.let { id -> members.firstOrNull { it.id == id } }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = editingMember
        if (uri != null && target != null) {
            onAttachMemberAvatar(target, uri)
        }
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
            Text(text = "Ledgers and members", style = MaterialTheme.typography.titleLarge, color = c.labelPrimary)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = c.bgSecondary,
                border = BorderStroke(0.5.dp, c.separatorOpaque)
            ) {
                Column {
                    ledgers.forEachIndexed { idx, ledger ->
                        val selected = ledger.id == activeLedgerId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clickable {
                                    onSelectLedger(ledger.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("switch_ledger_${ledger.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = ledger.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) c.accentBlue else c.labelPrimary
                                )
                                Text(
                                    text = CurrencyCode.fromCode(ledger.currencyCode).label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.labelSecondary
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active", tint = c.accentBlue)
                            }
                        }
                        if (idx < ledgers.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Active ledger members (${members.size}/8)",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.labelPrimary
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = c.bgSecondary,
                    border = BorderStroke(0.5.dp, c.separatorOpaque)
                ) {
                    Column {
                        members.forEachIndexed { idx, m ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clickable {
                                        editingMemberId = m.id
                                        editName = m.name
                                        editUpi = m.upiId.orEmpty()
                                    }
                                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MemberAvatar(
                                        name = m.name,
                                        colorIndex = m.colorIndex,
                                        avatarPath = m.avatarPath,
                                        isHighlighted = m.id == editingMemberId
                                    )
                                    Column {
                                        if (memberStyle != MemberAvatarStyle.NAME_PILL || m.isSelf) {
                                            Text(
                                                text = if (m.isSelf) "${m.name} (You)" else m.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = c.labelPrimary
                                            )
                                        }
                                        Text(
                                            text = m.upiId?.takeIf { it.isNotBlank() } ?: "Tap to edit profile or photo",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.labelSecondary
                                        )
                                    }
                                }
                                if (!m.isSelf && members.size > 2) {
                                    IconButton(onClick = { onDeleteMember(m) }, modifier = Modifier.size(44.dp)) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove member",
                                            tint = c.labelSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < members.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                            }
                        }
                    }
                }

                editingMember?.let { target ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.bgSecondary)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MemberAvatar(
                                name = target.name,
                                colorIndex = target.colorIndex,
                                avatarPath = target.avatarPath,
                                styleOverride = MemberAvatarStyle.PHOTO
                            )
                            Text(
                                text = "Edit ${target.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.labelPrimary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("member_choose_photo_button"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (target.avatarPath != null) "Change photo" else "Choose photo", style = MaterialTheme.typography.labelMedium)
                            }
                            if (target.avatarPath != null) {
                                OutlinedButton(
                                    onClick = { onRemoveMemberAvatar(target) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 44.dp)
                                        .testTag("member_remove_photo_button"),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Remove photo", style = MaterialTheme.typography.labelMedium, color = c.negativeText)
                                }
                            }
                        }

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
                            label = { Text("UPI ID (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdateMember(target, editName, editUpi)
                                    editingMemberId = null
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.accentBlue, contentColor = c.onAccent),
                                elevation = null
                            ) { Text("Update") }
                            OutlinedButton(
                                onClick = { editingMemberId = null },
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) { Text("Cancel") }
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
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accentBlue, contentColor = c.onAccent),
                            contentPadding = PaddingValues(12.dp),
                            elevation = null
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add member", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "New ledger", style = MaterialTheme.typography.titleMedium, color = c.labelPrimary)
                OutlinedTextField(
                    value = newLedgerName,
                    onValueChange = { newLedgerName = it },
                    label = { Text("Ledger name") },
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyCode.entries.forEach { code ->
                        val active = code == newLedgerCurrency
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { newLedgerCurrency = code },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) c.labelPrimary else c.bgSecondary,
                            border = BorderStroke(0.5.dp, if (active) c.labelPrimary else c.separatorOpaque)
                        ) {
                            Text(
                                text = "${code.code} (${code.symbol})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.bgPrimary else c.labelSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("create_ledger_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accentBlue, contentColor = c.onAccent),
                    elevation = null
                ) {
                    Text("Create ledger", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndExportSheet(
    themeMode: ThemeMode,
    memberStyle: MemberAvatarStyle,
    sampleMembers: List<MemberEntity>,
    currency: CurrencyCode,
    hasSampleLedgers: Boolean,
    onDismiss: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectMemberStyle: (MemberAvatarStyle) -> Unit,
    onSelectCurrency: (CurrencyCode) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onExportMarkdown: () -> Unit,
    onClearSampleData: () -> Unit
) {
    val c = SplitTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val previewMembers = remember(sampleMembers) {
        if (sampleMembers.size >= 3) {
            sampleMembers.take(3).map { Triple(it.name, it.colorIndex, it.avatarPath) }
        } else {
            listOf(
                Triple("You", 0, sampleMembers.getOrNull(0)?.avatarPath),
                Triple("Riya", 1, sampleMembers.getOrNull(1)?.avatarPath),
                Triple("Alex", 2, null)
            )
        }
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
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(text = "Settings", style = MaterialTheme.typography.titleLarge, color = c.labelPrimary)

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Appearance", style = MaterialTheme.typography.titleMedium, color = c.labelPrimary)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.bgSecondary)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val active = mode == themeMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) c.bgElevated else c.transparent)
                                .clickable { onSelectTheme(mode) }
                                .padding(vertical = 8.dp, horizontal = 8.dp)
                                .testTag("theme_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) c.labelPrimary else c.labelSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Member style", style = MaterialTheme.typography.titleMedium, color = c.labelPrimary)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.bgSecondary)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.labelSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        previewMembers.forEachIndexed { idx, (name, colorIdx, avatarPath) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MemberAvatar(
                                    name = name,
                                    colorIndex = colorIdx,
                                    avatarPath = avatarPath,
                                    isHighlighted = idx == 0,
                                    styleOverride = memberStyle
                                )
                                if (memberStyle != MemberAvatarStyle.NAME_PILL) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.labelPrimary
                                    )
                                }
                            }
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
                        MemberAvatarStyle.entries.forEachIndexed { idx, style ->
                            val selected = style == memberStyle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clickable { onSelectMemberStyle(style) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("member_style_${style.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) c.accentBlue else c.labelPrimary
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.labelSecondary
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = c.accentBlue
                                    )
                                }
                            }
                            if (idx < MemberAvatarStyle.entries.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "Ledger currency", style = MaterialTheme.typography.titleMedium, color = c.labelPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyCode.entries.forEach { code ->
                        val active = code == currency
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectCurrency(code) }
                                .testTag("currency_${code.code.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) c.accentSoft else c.bgSecondary,
                            border = BorderStroke(1.dp, if (active) c.accentBlue else c.separatorOpaque)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = "${code.symbol} ${code.code}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) c.accentBlue else c.labelPrimary
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "Offline backup and export", style = MaterialTheme.typography.titleMedium, color = c.labelPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onExportJson()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Backup JSON")
                    }
                    OutlinedButton(
                        onClick = {
                            onImportJson()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore JSON")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onExportCsv()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                    OutlinedButton(
                        onClick = {
                            onExportMarkdown()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Notion MD")
                    }
                }
            }

            if (hasSampleLedgers) {
                HorizontalDivider(thickness = 1.dp, color = c.separatorOpaque)
                OutlinedButton(
                    onClick = {
                        onClearSampleData()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("clear_sample_data_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, c.semanticRed)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = c.negativeText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Clear sample data",
                        color = c.negativeText
                    )
                }
            }

            Text(
                text = "All ledgers stay locally on your device. No accounts or telemetry.",
                style = MaterialTheme.typography.bodySmall,
                color = c.labelSecondary
            )
        }
    }
}
