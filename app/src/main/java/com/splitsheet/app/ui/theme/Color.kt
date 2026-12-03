package com.splitsheet.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.splitsheet.app.engine.ExpenseCategory
import com.splitsheet.app.engine.ExpenseStatus
import com.splitsheet.app.engine.SplitRule

@Immutable
data class PillColors(val bg: Color, val fg: Color)

@Immutable
data class SplitSheetColors(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgSecondary: Color,
    val bgElevated: Color,
    val labelPrimary: Color,
    val labelSecondary: Color,
    val labelTertiary: Color,
    val separatorOpaque: Color,
    val accentBlue: Color,
    val semanticGreen: Color,
    val semanticRed: Color,
    val semanticOrange: Color,
    val positiveText: Color,
    val negativeText: Color,
    val warningText: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val rowSelectedBg: Color,
    val floatingBarBg: Color,
    val floatingBarFg: Color,
    val scrimOverlay: Color,
    val onScrim: Color,
    val qrForeground: Color,
    val qrBackground: Color,
    val transparent: Color = Color.Transparent
) {
    fun statusPill(status: ExpenseStatus): PillColors = if (!isDark) {
        when (status) {
            ExpenseStatus.SETTLED -> PillColors(Color(0x1F34C759), Color(0xFF146C2E))
            ExpenseStatus.PENDING -> PillColors(Color(0x21FF9500), Color(0xFF9A5000))
            ExpenseStatus.PARTIAL -> PillColors(Color(0x1F007AFF), Color(0xFF0051B3))
            ExpenseStatus.FLAGGED -> PillColors(Color(0x1FFF3B30), Color(0xFFB71C1C))
            ExpenseStatus.REIMBURSABLE -> PillColors(Color(0x1F30B0C7), Color(0xFF005F73))
            ExpenseStatus.WAIVED -> PillColors(Color(0xFFE5E5EA), Color(0xFF3A3A3C))
        }
    } else {
        when (status) {
            ExpenseStatus.SETTLED -> PillColors(Color(0x2930D158), Color(0xFF5EE07E))
            ExpenseStatus.PENDING -> PillColors(Color(0x29FF9F0A), Color(0xFFFFBD45))
            ExpenseStatus.PARTIAL -> PillColors(Color(0x290A84FF), Color(0xFF66B2FF))
            ExpenseStatus.FLAGGED -> PillColors(Color(0x29FF453A), Color(0xFFFF7A70))
            ExpenseStatus.REIMBURSABLE -> PillColors(Color(0x2940C8E0), Color(0xFF6CDCEB))
            ExpenseStatus.WAIVED -> PillColors(Color(0xFF3A3A3C), Color(0xFFD1D1D6))
        }
    }

    fun splitRulePill(rule: SplitRule): PillColors = if (!isDark) {
        when (rule) {
            SplitRule.EQUAL -> PillColors(Color(0x1F007AFF), Color(0xFF0051B3))
            SplitRule.EXACT, SplitRule.PERCENTAGE, SplitRule.RATIO -> PillColors(Color(0x1F5856D6), Color(0xFF3E3CA8))
            SplitRule.IOU -> PillColors(Color(0x1FFF2D55), Color(0xFFB01336))
        }
    } else {
        when (rule) {
            SplitRule.EQUAL -> PillColors(Color(0x290A84FF), Color(0xFF66B2FF))
            SplitRule.EXACT, SplitRule.PERCENTAGE, SplitRule.RATIO -> PillColors(Color(0x295E5CE6), Color(0xFFA7A6FF))
            SplitRule.IOU -> PillColors(Color(0x29FF375F), Color(0xFFFF7A96))
        }
    }

    fun categoryPill(category: ExpenseCategory): PillColors = if (!isDark) {
        when (category) {
            ExpenseCategory.GROCERIES -> PillColors(Color(0x1F34C759), Color(0xFF146C2E))
            ExpenseCategory.DINING -> PillColors(Color(0x1FFF9500), Color(0xFF9A5000))
            ExpenseCategory.RENT -> PillColors(Color(0x1F007AFF), Color(0xFF0051B3))
            ExpenseCategory.TRAVEL -> PillColors(Color(0x1F32ADE6), Color(0xFF005C8A))
            ExpenseCategory.UTILITIES -> PillColors(Color(0x24FFCC00), Color(0xFF7D5A00))
            ExpenseCategory.SUBSCRIPTIONS -> PillColors(Color(0x1F5856D6), Color(0xFF3E3CA8))
            ExpenseCategory.HOME -> PillColors(Color(0x1FA2845E), Color(0xFF5D462B))
            ExpenseCategory.FUN -> PillColors(Color(0x1FFF2D55), Color(0xFFB01336))
        }
    } else {
        when (category) {
            ExpenseCategory.GROCERIES -> PillColors(Color(0x2930D158), Color(0xFF5EE07E))
            ExpenseCategory.DINING -> PillColors(Color(0x29FF9F0A), Color(0xFFFFBD45))
            ExpenseCategory.RENT -> PillColors(Color(0x290A84FF), Color(0xFF66B2FF))
            ExpenseCategory.TRAVEL -> PillColors(Color(0x2964D2FF), Color(0xFF85DCFF))
            ExpenseCategory.UTILITIES -> PillColors(Color(0x29FFD60A), Color(0xFFFFE159))
            ExpenseCategory.SUBSCRIPTIONS -> PillColors(Color(0x295E5CE6), Color(0xFFA7A6FF))
            ExpenseCategory.HOME -> PillColors(Color(0x29AC8E68), Color(0xFFD9C09E))
            ExpenseCategory.FUN -> PillColors(Color(0x29FF375F), Color(0xFFFF7A96))
        }
    }

    fun monogramTint(index: Int): PillColors {
        val lightPalette = listOf(
            PillColors(Color(0x1F007AFF), Color(0xFF0051B3)),
            PillColors(Color(0x1F34C759), Color(0xFF146C2E)),
            PillColors(Color(0x1FFF9500), Color(0xFF9A5000)),
            PillColors(Color(0x1FFF3B30), Color(0xFFB71C1C)),
            PillColors(Color(0x1F30B0C7), Color(0xFF005F73)),
            PillColors(Color(0x1FA2845E), Color(0xFF5D462B))
        )
        val darkPalette = listOf(
            PillColors(Color(0x1F0A84FF), Color(0xFF66B2FF)),
            PillColors(Color(0x1F30D158), Color(0xFF5EE07E)),
            PillColors(Color(0x1FFF9F0A), Color(0xFFFFBD45)),
            PillColors(Color(0x1FFF453A), Color(0xFFFF7A70)),
            PillColors(Color(0x1F40C8E0), Color(0xFF6CDCEB)),
            PillColors(Color(0x1FAC8E68), Color(0xFFD9C09E))
        )
        val palette = if (isDark) darkPalette else lightPalette
        return palette[Math.floorMod(index, palette.size)]
    }
}

val LightSplitColors = SplitSheetColors(
    isDark = false,
    bgPrimary = Color(0xFFFFFFFF),
    bgSecondary = Color(0xFFF2F2F7),
    bgElevated = Color(0xFFFFFFFF),
    labelPrimary = Color(0xFF000000),
    labelSecondary = Color(0x993C3C43),
    labelTertiary = Color(0x4D3C3C43),
    separatorOpaque = Color(0xFFC6C6C8),
    accentBlue = Color(0xFF007AFF),
    semanticGreen = Color(0xFF34C759),
    semanticRed = Color(0xFFFF3B30),
    semanticOrange = Color(0xFFFF9500),
    positiveText = Color(0xFF146C2E),
    negativeText = Color(0xFFC41E16),
    warningText = Color(0xFF9A5000),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x1F007AFF),
    rowSelectedBg = Color(0x14007AFF),
    floatingBarBg = Color(0xFF1C1C1E),
    floatingBarFg = Color(0xFFFFFFFF),
    scrimOverlay = Color(0xE6000000),
    onScrim = Color(0xFFFFFFFF),
    qrForeground = Color(0xFF000000),
    qrBackground = Color(0xFFFFFFFF)
)

val DarkSplitColors = SplitSheetColors(
    isDark = true,
    bgPrimary = Color(0xFF000000),
    bgSecondary = Color(0xFF1C1C1E),
    bgElevated = Color(0xFF2C2C2E),
    labelPrimary = Color(0xFFFFFFFF),
    labelSecondary = Color(0x99EBEBF5),
    labelTertiary = Color(0x4DEBEBF5),
    separatorOpaque = Color(0xFF38383A),
    accentBlue = Color(0xFF0A84FF),
    semanticGreen = Color(0xFF30D158),
    semanticRed = Color(0xFFFF453A),
    semanticOrange = Color(0xFFFF9F0A),
    positiveText = Color(0xFF30D158),
    negativeText = Color(0xFFFF453A),
    warningText = Color(0xFFFF9F0A),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x290A84FF),
    rowSelectedBg = Color(0x240A84FF),
    floatingBarBg = Color(0xFF2C2C2E),
    floatingBarFg = Color(0xFFFFFFFF),
    scrimOverlay = Color(0xF0000000),
    onScrim = Color(0xFFFFFFFF),
    qrForeground = Color(0xFF000000),
    qrBackground = Color(0xFFFFFFFF)
)
