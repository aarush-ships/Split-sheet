package com.example.ui

import androidx.compose.animation.AnimatedVisibility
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
import com.example.engine.ExpenseCategory
import com.example.engine.ExpenseStatus
import com.example.ui.theme.SplitTheme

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
    var catMenuOpen by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = selectedCount > 0,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier.navigationBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("floating_bulk_bar"),
            shape = RoundedCornerShape(18.dp),
            color = c.primaryInk.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, c.divider),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onClearSelection,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear selection",
                        tint = c.canvas,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "$selectedCount",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.canvas
                )
                Spacer(Modifier.width(4.dp))
                BulkPillButton(
                    icon = Icons.Rounded.CheckCircleOutline,
                    label = "Settled",
                    tint = Color(0xFF5CE08B),
                    onClick = onMarkSettled,
                    tag = "bulk_mark_settled"
                )
                Box {
                    BulkPillButton(
                        icon = Icons.Rounded.Category,
                        label = "Category",
                        tint = c.canvas,
                        onClick = { catMenuOpen = true },
                        tag = "bulk_category"
                    )
                    DropdownMenu(expanded = catMenuOpen, onDismissRequest = { catMenuOpen = false }) {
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
                    tint = Color(0xFFFFB340),
                    onClick = onFlag,
                    tag = "bulk_flag"
                )
                BulkPillButton(
                    icon = Icons.Rounded.IosShare,
                    label = "Export",
                    tint = c.canvas,
                    onClick = onExportSelected,
                    tag = "bulk_export"
                )
                BulkPillButton(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Delete",
                    tint = c.statusPill(ExpenseStatus.FLAGGED).fg.let { Color(0xFFFF6961) },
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
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
