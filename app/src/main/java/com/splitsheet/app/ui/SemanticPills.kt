package com.splitsheet.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.MemberAvatarStyle
import com.splitsheet.app.engine.SplitRule
import com.splitsheet.app.ui.theme.PillColors
import com.splitsheet.app.ui.theme.SplitTheme
import java.io.File

@Composable
fun SemanticPill(
    text: String,
    colors: PillColors,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = colors.bg
    ) {
        Text(
            text = text,
            color = colors.fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun StatusPill(
    status: ExpenseStatus,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    SemanticPill(
        text = status.label,
        colors = SplitTheme.colors.statusPill(status),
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
    avatarPath: String? = null,
    compact: Boolean = false,
    isHighlighted: Boolean = false,
    styleOverride: MemberAvatarStyle? = null
) {
    val c = SplitTheme.colors
    val style = styleOverride ?: SplitTheme.memberStyle

    when (style) {
        MemberAvatarStyle.MONOGRAM -> {
            FlatMonogramCircle(
                name = name,
                colorIndex = colorIndex,
                compact = compact,
                modifier = modifier
            )
        }

        MemberAvatarStyle.NAME_PILL -> {
            val firstName = name.trim().substringBefore(" ").ifEmpty { "?" }
            Surface(
                modifier = modifier.defaultMinSize(minHeight = 28.dp),
                shape = RoundedCornerShape(8.dp),
                color = if (isHighlighted) c.labelPrimary else c.bgSecondary,
                border = BorderStroke(1.dp, if (isHighlighted) c.labelPrimary else c.separatorOpaque)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = firstName,
                        color = if (isHighlighted) c.bgPrimary else c.labelPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        MemberAvatarStyle.PHOTO -> {
            val photoFile = avatarPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
            if (photoFile != null) {
                val diameter = if (compact) 24.dp else 32.dp
                AsyncImage(
                    model = photoFile,
                    contentDescription = "$name photo",
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                        .size(diameter)
                        .clip(CircleShape)
                )
            } else {
                FlatMonogramCircle(
                    name = name,
                    colorIndex = colorIndex,
                    compact = compact,
                    modifier = modifier
                )
            }
        }

        MemberAvatarStyle.MINIMAL_RING -> {
            val diameter = if (compact) 24.dp else 30.dp
            val initials = extractInitials(name)
            Box(
                modifier = modifier
                    .size(diameter)
                    .clip(CircleShape)
                    .background(if (isHighlighted) c.labelPrimary else c.transparent)
                    .border(
                        width = 1.dp,
                        color = if (isHighlighted) c.labelPrimary else c.separatorOpaque,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    color = if (isHighlighted) c.bgPrimary else c.labelPrimary,
                    fontSize = if (compact) 11.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FlatMonogramCircle(
    name: String,
    colorIndex: Int,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val tint = SplitTheme.colors.monogramTint(colorIndex)
    val diameter = if (compact) 24.dp else 32.dp
    Box(
        modifier = modifier
            .size(diameter)
            .clip(CircleShape)
            .background(tint.bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = extractInitials(name),
            color = tint.fg,
            fontSize = if (compact) 11.sp else 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private fun extractInitials(name: String): String =
    name.trim()
        .split(Regex("\\s+"))
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifEmpty { "?" }
