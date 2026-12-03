package com.splitsheet.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.ui.theme.SplitTheme

@Composable
fun FloatingBulkBar(
    selectedCount: Int,
    onMarkSettled: () -> Unit,
    onChangeCategory: (ExpenseCategory) -> Unit,
    onFlag: () -> Unit,
    onExportSelected: () -> Unit,
    onDelete: () -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val reducedMotion = SplitTheme.reducedMotion
    var catMenuOpen by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = selectedCount > 0,
        enter = if (reducedMotion) EnterTransition.None else slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = if (reducedMotion) ExitTransition.None else slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier.navigationBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("floating_bulk_bar"),
            shape = RoundedCornerShape(12.dp),
            color = c.floatingBarBg,
            border = BorderStroke(0.5.dp, c.separatorOpaque)
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onClearSelection,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear selection",
                        tint = c.floatingBarFg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "$selectedCount",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.floatingBarFg
                )
                Spacer(Modifier.width(4.dp))
                BulkPillButton(
                    icon = Icons.Rounded.CheckCircleOutline,
                    label = "Settled",
                    tint = c.semanticGreen,
                    onClick = onMarkSettled,
                    tag = "bulk_mark_settled"
                )
                Box {
                    BulkPillButton(
                        icon = Icons.Rounded.Category,
                        label = "Category",
                        tint = c.floatingBarFg,
                        onClick = { catMenuOpen = true },
                        tag = "bulk_category"
                    )
                    DropdownMenu(
                        expanded = catMenuOpen,
                        onDismissRequest = { catMenuOpen = false },
                        containerColor = c.bgElevated
                    ) {
                        ExpenseCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { CategoryPill(category = cat) },
                                onClick = {
                                    catMenuOpen = false
                                    onChangeCategory(cat)
                                }
                            )
                        }
                    }
                }
                BulkPillButton(
                    icon = Icons.Rounded.Flag,
                    label = "Flag",
                    tint = c.semanticOrange,
                    onClick = onFlag,
                    tag = "bulk_flag"
                )
                BulkPillButton(
                    icon = Icons.Rounded.IosShare,
                    label = "Export",
                    tint = c.floatingBarFg,
                    onClick = onExportSelected,
                    tag = "bulk_export"
                )
                BulkPillButton(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Delete",
                    tint = c.semanticRed,
                    onClick = onDelete,
                    tag = "bulk_delete"
                )
            }
        }
    }
}

@Composable
private fun BulkPillButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}
