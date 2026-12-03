package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ExpenseCategory
import com.example.engine.ExpenseStatus
import com.example.engine.SplitRule
import com.example.ui.theme.PillColors
import com.example.ui.theme.SplitTheme

@Composable
fun SemanticPill(
    text: String,
    colors: PillColors,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(8.dp)
    val baseMod = modifier
        .clip(shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Surface(
        modifier = baseMod,
        shape = shape,
        color = colors.bg,
        border = BorderStroke(0.5.dp, SplitTheme.colors.pillBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = text,
                color = colors.fg,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    status: ExpenseStatus,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val palette = SplitTheme.colors.statusPill(status)
    SemanticPill(
        text = status.label,
        colors = palette,
        dotColor = palette.fg,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
fun CategoryPill(
    category: ExpenseCategory,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    SemanticPill(
        text = category.label,
        colors = SplitTheme.colors.categoryPill(category),
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
fun SplitRulePill(
    rule: SplitRule,
    memberCount: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    SemanticPill(
        text = rule.pillLabel(memberCount),
        colors = SplitTheme.colors.splitRulePill(rule),
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
fun MemberAvatar(
    name: String,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    val ring = SplitTheme.colors.avatarRing(colorIndex)
    val initials = name
        .trim()
        .split(Regex("\\s+"))
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifEmpty { "?" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(ring.bg)
            .border(1.25.dp, ring.fg.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = ring.fg,
            fontSize = if (size <= 24.dp) 10.sp else 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
