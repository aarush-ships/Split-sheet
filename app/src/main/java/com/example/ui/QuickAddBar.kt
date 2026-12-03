package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpensePresetEntity
import com.example.data.MemberEntity
import com.example.engine.CurrencyCode
import com.example.engine.QuickAddParser
import com.example.ui.theme.SplitTheme
import com.example.ui.theme.TabularAmountStyle

@Composable
fun QuickAddSection(
    input: String,
    members: List<MemberEntity>,
    presets: List<ExpensePresetEntity>,
    currency: CurrencyCode,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onPresetClick: (ExpensePresetEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val memberRefs = remember(members) { members.map { it.toRef() } }
    val parsed = remember(input, memberRefs) {
        if (input.isBlank()) null else QuickAddParser.parse(input, memberRefs)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = c.elevatedCard,
            border = BorderStroke(
                width = 1.dp,
                color = if (input.isNotBlank()) c.accent.copy(alpha = 0.45f) else c.divider
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Quick add",
                    tint = if (input.isNotBlank()) c.accent else c.secondaryInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (input.isEmpty()) {
                        Text(
                            text = stringResource(R.string.quick_add_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.secondaryInk.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = onInputChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_add_input"),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.primaryInk),
                        cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (parsed?.amountMinor != null && parsed.amountMinor > 0L) onSubmit()
                        })
                    )
                }
                if (input.isNotEmpty()) {
                    IconButton(
                        onClick = { onInputChange("") },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear input",
                            tint = c.secondaryInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                val canSave = parsed?.amountMinor != null && parsed.amountMinor > 0L
                Button(
                    onClick = onSubmit,
                    enabled = canSave,
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("quick_add_submit_button"),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accent,
                        contentColor = Color.White,
                        disabledContainerColor = c.divider,
                        disabledContentColor = c.secondaryInk
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    elevation = null
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Add",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        AnimatedVisibility(visible = parsed != null) {
            parsed?.let { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = c.elevatedCard,
                        border = BorderStroke(0.5.dp, c.divider)
                    ) {
                        Text(
                            text = p.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primaryInk,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (p.amountMinor != null) c.accentSoft else c.elevatedCard,
                        border = BorderStroke(0.5.dp, c.divider)
                    ) {
                        Text(
                            text = p.amountMinor?.let { currency.format(it) } ?: "Add amount…",
                            style = TabularAmountStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                            color = if (p.amountMinor != null) c.accent else c.secondaryInk,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    p.payerName?.let { payer ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = c.elevatedCard,
                            border = BorderStroke(0.5.dp, c.divider)
                        ) {
                            Text(
                                text = "Paid by $payer",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.secondaryInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    SplitRulePill(rule = p.splitRule, memberCount = members.size.coerceAtLeast(2))
                    CategoryPill(category = p.category)
                }
            }
        }

        if (presets.isNotEmpty() && input.isBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick:",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.secondaryInk
                )
                presets.forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onPresetClick(preset) }
                            .testTag("preset_chip_${preset.id}"),
                        shape = RoundedCornerShape(999.dp),
                        color = c.elevatedCard,
                        border = BorderStroke(0.75.dp, c.divider)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.primaryInk
                            )
                            Text(
                                text = currency.format(preset.amountMinor),
                                style = TabularAmountStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                color = c.secondaryInk
                            )
                        }
                    }
                }
            }
        }
    }
}
