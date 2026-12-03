package com.splitsheet.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.splitsheet.app.R
import com.splitsheet.app.data.ExpensePresetEntity
import com.splitsheet.app.data.MemberEntity
import com.splitsheet.app.engine.CurrencyCode
import com.splitsheet.app.engine.QuickAddParser
import com.splitsheet.app.ui.theme.SplitTheme
import com.splitsheet.app.ui.theme.TabularAmountStyle

@Composable
fun QuickAddSection(
    input: String,
    members: List<MemberEntity>,
    presets: List<ExpensePresetEntity>,
    currency: CurrencyCode,
    horizontalPadding: Dp,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onPresetClick: (ExpensePresetEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val reducedMotion = SplitTheme.reducedMotion
    val memberRefs = remember(members) { members.map { it.toRef() } }
    val parsed = remember(input, memberRefs) {
        if (input.isBlank()) null else QuickAddParser.parse(input, memberRefs)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = c.bgSecondary,
            border = BorderStroke(
                width = 1.dp,
                color = if (input.isNotBlank()) c.accentBlue else c.separatorOpaque
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (input.isEmpty()) {
                        Text(
                            text = stringResource(R.string.quick_add_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.labelSecondary,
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
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.labelPrimary),
                        cursorBrush = SolidColor(c.accentBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (parsed?.amountMinor != null && parsed.amountMinor > 0L) onSubmit()
                        })
                    )
                }
                if (input.isNotEmpty()) {
                    IconButton(
                        onClick = { onInputChange("") },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear input",
                            tint = c.labelSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                val canSave = parsed?.amountMinor != null && parsed.amountMinor > 0L
                Button(
                    onClick = onSubmit,
                    enabled = canSave,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("quick_add_submit_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBlue,
                        contentColor = c.onAccent,
                        disabledContainerColor = c.separatorOpaque,
                        disabledContentColor = c.labelSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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

        AnimatedVisibility(
            visible = parsed != null,
            enter = if (reducedMotion) EnterTransition.None else fadeIn(),
            exit = if (reducedMotion) ExitTransition.None else fadeOut()
        ) {
            parsed?.let { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = c.bgSecondary,
                        border = BorderStroke(0.5.dp, c.separatorOpaque)
                    ) {
                        Text(
                            text = p.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.labelPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (p.amountMinor != null) c.accentSoft else c.bgSecondary,
                        border = BorderStroke(0.5.dp, if (p.amountMinor != null) c.accentBlue else c.separatorOpaque)
                    ) {
                        Text(
                            text = p.amountMinor?.let { currency.format(it) } ?: "Add amount",
                            style = TabularAmountStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                            color = if (p.amountMinor != null) c.accentBlue else c.labelSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    p.payerName?.let { payer ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = c.bgSecondary,
                            border = BorderStroke(0.5.dp, c.separatorOpaque)
                        ) {
                            Text(
                                text = "Paid by $payer",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.labelSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.labelSecondary
                )
                presets.forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPresetClick(preset) }
                            .testTag("preset_chip_${preset.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = c.bgSecondary,
                        border = BorderStroke(0.5.dp, c.separatorOpaque)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = c.accentBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.labelPrimary
                            )
                            Text(
                                text = currency.format(preset.amountMinor),
                                style = TabularAmountStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                                color = c.labelSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
