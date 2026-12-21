package com.splitsheet.app.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.splitsheet.app.data.MemberEntity
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.LedgerTab
import com.splitsheet.app.engine.MemberAvatarStyle
import com.splitsheet.app.engine.ThemeMode
import com.splitsheet.app.ui.theme.SplitSheetTheme
import com.splitsheet.app.ui.theme.SplitTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SplitSheetApp(viewModel: LedgerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSettleSheet by remember { mutableStateOf(false) }
    var showLedgerSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var exportSelectedOnly by remember { mutableStateOf(false) }

    BackHandler(enabled = state.selectedIds.isNotEmpty()) {
        viewModel.clearSelection()
    }

    LaunchedEffect(state.notice?.id) {
        val notice = state.notice ?: return@LaunchedEffect
        val res = snackbarHostState.showSnackbar(
            message = notice.message,
            actionLabel = if (notice.canUndo) "Undo" else null,
            duration = SnackbarDuration.Short
        )
        if (res == SnackbarResult.ActionPerformed && notice.canUndo) {
            viewModel.undoLastAction()
        }
        viewModel.clearNotice()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.buildFullJsonBackup()
                val ok = writeTextToUri(context, uri, payload)
                snackbarHostState.showSnackbar(if (ok) "Exported JSON backup" else "Export failed")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = readTextFromUri(context, uri)
                if (text != null) {
                    viewModel.importJsonBackup(text)
                } else {
                    snackbarHostState.showSnackbar("Could not read selected file")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.buildCsvForRows(onlySelected = exportSelectedOnly)
                val ok = writeTextToUri(context, uri, payload)
                if (exportSelectedOnly) viewModel.clearSelection()
                exportSelectedOnly = false
                snackbarHostState.showSnackbar(if (ok) "Exported CSV spreadsheet" else "Export failed")
            }
        }
    }

    val exportMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.buildMarkdownForRows(onlySelected = false)
                val ok = writeTextToUri(context, uri, payload)
                snackbarHostState.showSnackbar(if (ok) "Exported Notion Markdown" else "Export failed")
            }
        }
    }

    SplitSheetTheme(
        themeMode = state.prefs.themeMode,
        memberStyle = state.prefs.memberStyle
    ) {
        val c = SplitTheme.colors

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bgPrimary),
            containerColor = c.bgPrimary,
            contentColor = c.labelPrimary,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        ) { _ ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.bgPrimary)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val horizontalPadding = if (maxWidth >= 600.dp) 24.dp else 16.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1040.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        TopLedgerBar(
                            ledgerName = state.activeLedger?.name ?: "SplitSheet",
                            members = state.members,
                            themeMode = state.prefs.themeMode,
                            horizontalPadding = horizontalPadding,
                            onOpenSwitcher = { showLedgerSheet = true },
                            onCycleTheme = viewModel::cycleThemeMode,
                            onOpenSettings = { showSettingsSheet = true }
                        )

                        Spacer(Modifier.height(16.dp))

                        BentoHeader(
                            plainBalance = state.plainBalance,
                            selfNetMinor = state.balanceReport.selfNetMinor,
                            monthlyTotalMinor = state.monthlyTotalMinor,
                            monthlySelfShareMinor = state.monthlySelfShareMinor,
                            pendingCount = state.pendingCount,
                            flaggedCount = state.flaggedCount,
                            currency = state.currency,
                            horizontalPadding = horizontalPadding,
                            onSettleUpClick = { showSettleSheet = true },
                            onFilterPendingClick = { viewModel.selectTab(LedgerTab.UNSETTLED) },
                            onFilterFlaggedClick = { viewModel.selectTab(LedgerTab.FLAGGED) }
                        )

                        Spacer(Modifier.height(24.dp))

                        QuickAddSection(
                            input = state.quickInput,
                            members = state.members,
                            presets = state.presets,
                            currency = state.currency,
                            horizontalPadding = horizontalPadding,
                            onInputChange = viewModel::setQuickInput,
                            onSubmit = viewModel::submitQuickAdd,
                            onPresetClick = viewModel::addFromPreset
                        )

                        Spacer(Modifier.height(24.dp))

                        DatabaseViewToolbar(
                            activeTab = state.prefs.activeTab,
                            visibleColumns = state.prefs.visibleColumns,
                            horizontalPadding = horizontalPadding,
                            onSelectTab = viewModel::selectTab,
                            onToggleColumn = viewModel::toggleOptionalColumn,
                            searchQuery = state.searchQuery,
                            onSearchQueryChange = viewModel::setSearchQuery
                        )

                        if (state.prefs.activeTab == LedgerTab.BY_PERSON) {
                            PersonFilterStrip(
                                members = state.members,
                                selectedPersonId = state.personFilterId,
                                netByMember = state.balanceReport.netByMember,
                                currency = state.currency,
                                horizontalPadding = horizontalPadding,
                                onSelectPerson = viewModel::setPersonFilter
                            )
                        } else {
                            Spacer(Modifier.height(12.dp))
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            if (state.prefs.activeTab == LedgerTab.SETTLEMENTS) {
                                SettlementsHistoryList(
                                    settlements = state.settlements,
                                    members = state.members,
                                    currency = state.currency,
                                    horizontalPadding = horizontalPadding,
                                    onDeleteSettlement = viewModel::deleteSettlement
                                )
                            } else {
                                NotionExpenseTable(
                                    rows = state.filteredExpenses,
                                    members = state.members,
                                    selfId = state.selfMember?.id ?: 0L,
                                    currency = state.currency,
                                    activeTab = state.prefs.activeTab,
                                    visibleColumns = state.prefs.visibleColumns,
                                    selectedIds = state.selectedIds,
                                    viewTotalMinor = state.viewTotalMinor,
                                    viewSelfShareMinor = state.viewSelfShareMinor,
                                    viewUnsettledMinor = state.viewUnsettledMinor,
                                    horizontalPadding = horizontalPadding,
                                    onRowInspect = { viewModel.openInspector(it.expense.id) },
                                    onRowToggleSelect = viewModel::toggleSelectRow,
                                    onTogglePin = viewModel::togglePin,
                                    onInlineStatus = viewModel::updateInlineStatus,
                                    onInlineCategory = viewModel::updateInlineCategory,
                                    onInlinePayer = viewModel::updateInlinePayer,
                                    onInlineSplit = viewModel::updateInlineSplit,
                                    onGenerateNextCycle = viewModel::generateNextCycle,
                                    onNewExpenseClick = viewModel::addNewBlankExpenseAndInspect
                                )
                            }
                        }
                    }

                    FloatingBulkBar(
                        selectedCount = state.selectedIds.size,
                        onMarkSettled = { viewModel.bulkMarkStatus(ExpenseStatus.SETTLED) },
                        onChangeCategory = viewModel::bulkChangeCategory,
                        onFlag = { viewModel.bulkMarkStatus(ExpenseStatus.FLAGGED) },
                        onExportSelected = {
                            exportSelectedOnly = true
                            val slug = (state.activeLedger?.name ?: "splitsheet").lowercase().replace(" ", "_")
                            exportCsvLauncher.launch("${slug}_selected_${LocalDate.now()}.csv")
                        },
                        onDelete = viewModel::bulkDeleteSelected,
                        onClearSelection = viewModel::clearSelection,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        state.inspectedExpense?.let { inspected ->
            ExpenseInspectorSheet(
                row = inspected,
                members = state.members,
                currency = state.currency,
                onDismiss = { viewModel.openInspector(null) },
                onSave = { title, amt, day, cat, payer, rule, st, rec, pm, notes, tax, tip, parts, weights, iou ->
                    viewModel.updateExpenseDetails(
                        inspected, title, amt, day, cat, payer, rule, st, rec, pm, notes, tax, tip, parts, weights, iou
                    )
                },
                onDelete = { viewModel.deleteExpenseSingle(inspected) },
                onGenerateNextCycle = { viewModel.generateNextCycle(inspected) },
                onAddSubItem = { t, a, r, p, iou -> viewModel.addSubItem(inspected, t, a, r, p, iou) },
                onDeleteSubItem = { viewModel.deleteSubItem(inspected, it) },
                onLogPartial = { fromId, amt, note -> viewModel.logPartialRepayment(inspected, fromId, amt, note) },
                onDeletePartial = { viewModel.deletePartialRepayment(inspected, it) },
                onAttachReceipt = { uri -> viewModel.attachReceipt(inspected, uri) },
                onRemoveReceipt = { viewModel.removeReceipt(inspected) }
            )
        }

        if (showSettleSheet) {
            SettleUpSheet(
                ledgerName = state.activeLedger?.name ?: "Ledger",
                members = state.members,
                report = state.balanceReport,
                currency = state.currency,
                selectedRowCount = state.selectedIds.size,
                onDismiss = { showSettleSheet = false },
                onSettleAllPending = viewModel::settleAllPending,
                onSettleSelected = viewModel::settleSelectedRows,
                onRecordCustomTransfer = viewModel::recordCustomTransfer,
                onCopiedFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
            )
        }

        if (showLedgerSheet) {
            LedgerSwitcherSheet(
                ledgers = state.ledgers,
                activeLedgerId = state.activeLedger?.id,
                members = state.members,
                onDismiss = { showLedgerSheet = false },
                onSelectLedger = viewModel::selectLedger,
                onCreateLedger = viewModel::createLedger,
                onAddMember = viewModel::addMemberToActiveLedger,
                onUpdateMember = viewModel::updateMember,
                onAttachMemberAvatar = viewModel::attachMemberAvatar,
                onRemoveMemberAvatar = viewModel::removeMemberAvatar,
                onDeleteMember = viewModel::deleteMember
            )
        }

        if (showSettingsSheet) {
            SettingsAndExportSheet(
                themeMode = state.prefs.themeMode,
                memberStyle = state.prefs.memberStyle,
                sampleMembers = state.members,
                currency = state.currency,
                hasSampleLedgers = state.ledgers.any { it.isSample },
                onDismiss = { showSettingsSheet = false },
                onSelectTheme = viewModel::setThemeMode,
                onSelectMemberStyle = viewModel::setMemberStyle,
                onSelectCurrency = viewModel::setDefaultCurrency,
                onExportJson = { exportJsonLauncher.launch("splitsheet_backup_${LocalDate.now()}.json") },
                onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
                onExportCsv = {
                    exportSelectedOnly = false
                    val slug = (state.activeLedger?.name ?: "splitsheet").lowercase().replace(" ", "_")
                    exportCsvLauncher.launch("${slug}_${LocalDate.now()}.csv")
                },
                onExportMarkdown = {
                    val slug = (state.activeLedger?.name ?: "splitsheet").lowercase().replace(" ", "_")
                    exportMdLauncher.launch("${slug}_${LocalDate.now()}.md")
                },
                onClearSampleData = viewModel::clearSampleData
            )
        }
    }
}

@Composable
private fun TopLedgerBar(
    ledgerName: String,
    members: List<MemberEntity>,
    themeMode: ThemeMode,
    horizontalPadding: Dp,
    onOpenSwitcher: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = SplitTheme.colors
    val memberStyle = SplitTheme.memberStyle
    val themeIcon = when (themeMode) {
        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Outlined.LightMode
        ThemeMode.DARK -> Icons.Outlined.DarkMode
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = (horizontalPadding - 8.dp).coerceAtLeast(8.dp), top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .defaultMinSize(minHeight = 44.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenSwitcher)
                .padding(end = 8.dp)
                .testTag("ledger_switcher_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = ledgerName,
                style = MaterialTheme.typography.headlineMedium,
                color = c.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = "Switch ledger",
                tint = c.labelSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenSwitcher)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (memberStyle == MemberAvatarStyle.NAME_PILL) 4.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val maxVisible = if (memberStyle == MemberAvatarStyle.NAME_PILL) 2 else 3
                members.take(maxVisible).forEach { m ->
                    MemberAvatar(
                        name = m.name,
                        colorIndex = m.colorIndex,
                        avatarPath = m.avatarPath,
                        compact = true,
                        isHighlighted = m.isSelf
                    )
                }
                if (members.size > maxVisible) {
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "+${members.size - maxVisible}",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.labelSecondary
                    )
                }
            }
            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("theme_quick_toggle_button")
            ) {
                Icon(
                    imageVector = themeIcon,
                    contentDescription = "Appearance: ${themeMode.label}",
                    tint = c.labelSecondary
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = c.labelSecondary
                )
            }
        }
    }
}

private suspend fun writeTextToUri(context: Context, uri: Uri, text: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
            } != null
        }.getOrDefault(false)
    }

private suspend fun readTextFromUri(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }
        }.getOrNull()
    }
