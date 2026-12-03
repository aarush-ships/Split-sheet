package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MemberEntity
import com.example.engine.BalanceReport
import com.example.engine.CurrencyCode
import com.example.engine.DebtTransfer
import com.example.engine.ExpenseStatus
import com.example.engine.SplitEngine
import com.example.ui.theme.SplitTheme
import com.example.ui.theme.TabularAmountStyle
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettleUpSheet(
    ledgerName: String,
    members: List<MemberEntity>,
    report: BalanceReport,
    currency: CurrencyCode,
    selectedRowCount: Int,
    onDismiss: () -> Unit,
    onSettleAllPending: () -> Unit,
    onSettleSelected: () -> Unit,
    onRecordCustomTransfer: (fromId: Long, toId: Long, amountMinor: Long, note: String) -> Unit,
    onCopiedFeedback: (String) -> Unit
) {
    val c = SplitTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val byId = remember(members) { members.associateBy { it.id } }

    var qrTransfer by remember { mutableStateOf<DebtTransfer?>(null) }
    var fromId by remember(members) { mutableLongStateOf(members.firstOrNull()?.id ?: 0L) }
    var toId by remember(members) { mutableLongStateOf(members.getOrNull(1)?.id ?: members.firstOrNull()?.id ?: 0L) }
    var customAmt by remember { mutableStateOf("") }
    var customNote by remember { mutableStateOf("") }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Smart Settle-Up", style = MaterialTheme.typography.titleLarge, color = c.primaryInk)
                    Text(
                        text = "Minimum transfers for $ledgerName",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.secondaryInk
                    )
                }
                OutlinedButton(
                    onClick = {
                        val summary = SplitEngine.buildWhatsAppSummary(
                            ledgerName = ledgerName,
                            members = members.map { it.toRef() },
                            transfers = report.simplifiedTransfers,
                            currency = currency
                        )
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("SplitSheet Summary", summary))
                        onCopiedFeedback("Copied summary for WhatsApp/SMS")
                    },
                    modifier = Modifier.testTag("copy_summary_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Copy Summary", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (report.simplifiedTransfers.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = c.statusPill(ExpenseStatus.SETTLED).bg
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = c.statusPill(ExpenseStatus.SETTLED).fg
                        )
                        Text(
                            text = "Everyone in $ledgerName is all settled up.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = c.statusPill(ExpenseStatus.SETTLED).fg
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    report.simplifiedTransfers.forEach { tx ->
                        val from = byId[tx.fromMemberId]
                        val to = byId[tx.toMemberId]
                        val upi = to?.upiId?.takeIf { it.isNotBlank() }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = c.elevatedCard,
                            border = BorderStroke(1.dp, c.divider)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MemberAvatar(name = from?.name ?: "?", colorIndex = from?.colorIndex ?: 0, size = 28.dp)
                                        Text(from?.name ?: "Member", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Icon(Icons.Rounded.ArrowForward, contentDescription = "pays", tint = c.secondaryInk, modifier = Modifier.size(16.dp))
                                        MemberAvatar(name = to?.name ?: "?", colorIndex = to?.colorIndex ?: 1, size = 28.dp)
                                        Text(to?.name ?: "Member", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(
                                        text = currency.format(tx.amountMinor),
                                        style = TabularAmountStyle,
                                        color = c.primaryInk
                                    )
                                }

                                if (upi != null) {
                                    val upiUri = remember(upi, to.name, tx.amountMinor, ledgerName) {
                                        SplitEngine.buildUpiUri(
                                            upiId = upi,
                                            payeeName = to.name,
                                            amountMinor = tx.amountMinor,
                                            note = "SplitSheet $ledgerName"
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
                                                runCatching { context.startActivity(intent) }
                                                    .onFailure { onCopiedFeedback("No UPI app found on device") }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Pay via UPI", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { qrTransfer = if (qrTransfer == tx) null else tx },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(if (qrTransfer == tx) "Hide QR" else "Show QR", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    if (qrTransfer == tx) {
                                        val qrBitmap = remember(upiUri) { generateQrImageBitmap(upiUri, 512) }
                                        if (qrBitmap != null) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(1.dp, c.divider)
                                                ) {
                                                    Image(
                                                        bitmap = qrBitmap,
                                                        contentDescription = "UPI QR code for ${to.name}",
                                                        modifier = Modifier
                                                            .padding(12.dp)
                                                            .size(180.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "UPI ID: $upi",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.secondaryInk
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        onSettleAllPending()
                        onDismiss()
                    },
                    enabled = report.simplifiedTransfers.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settle_all_pending_button"),
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                    elevation = null
                ) {
                    Text("Settle All Pending", fontWeight = FontWeight.SemiBold)
                }
                if (selectedRowCount > 0) {
                    OutlinedButton(
                        onClick = {
                            onSettleSelected()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp)
                    ) {
                        Text("Settle Selected ($selectedRowCount)")
                    }
                }
            }

            HorizontalDivider(color = c.divider)

            Text(
                text = "Record Custom Partial Transfer",
                style = MaterialTheme.typography.titleMedium,
                color = c.primaryInk
            )

            Text(text = "From", style = MaterialTheme.typography.labelSmall, color = c.secondaryInk)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                members.forEach { m ->
                    val active = m.id == fromId
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { fromId = m.id },
                        shape = RoundedCornerShape(9.dp),
                        color = if (active) c.accentSoft else c.elevatedCard,
                        border = BorderStroke(0.75.dp, if (active) c.accent else c.divider)
                    ) {
                        Text(
                            text = m.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) c.accent else c.primaryInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Text(text = "To", style = MaterialTheme.typography.labelSmall, color = c.secondaryInk)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                members.forEach { m ->
                    val active = m.id == toId
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { toId = m.id },
                        shape = RoundedCornerShape(9.dp),
                        color = if (active) c.accentSoft else c.elevatedCard,
                        border = BorderStroke(0.75.dp, if (active) c.accent else c.divider)
                    ) {
                        Text(
                            text = m.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) c.accent else c.primaryInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customAmt,
                    onValueChange = { customAmt = it },
                    label = { Text("Amount (${currency.symbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customNote,
                    onValueChange = { customNote = it },
                    label = { Text("Note") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
            }

            Button(
                onClick = {
                    val amt = CurrencyCode.parseToMinorUnits(customAmt) ?: return@Button
                    onRecordCustomTransfer(fromId, toId, amt, customNote)
                    customAmt = ""
                    customNote = ""
                },
                enabled = fromId != toId && (CurrencyCode.parseToMinorUnits(customAmt) ?: 0L) > 0L,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.primaryInk, contentColor = c.canvas),
                elevation = null
            ) {
                Text("Record Transfer")
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

private fun generateQrImageBitmap(payload: String, sizePx: Int): ImageBitmap? = runCatching {
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bmp.setPixel(x, y, if (matrix[x, y]) 0xFF1D1D1F.toInt() else 0xFFFFFFFF.toInt())
        }
    }
    bmp.asImageBitmap()
}.getOrNull()
