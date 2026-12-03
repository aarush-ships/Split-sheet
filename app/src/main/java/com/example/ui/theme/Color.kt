package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.engine.ExpenseCategory
import com.example.engine.ExpenseStatus
import com.example.engine.SplitRule

@Immutable
data class PillColors(val bg: Color, val fg: Color)

@Immutable
data class SplitSheetColors(
    val isDark: Boolean,
    val canvas: Color,
    val elevatedCard: Color,
    val tableHeader: Color,
    val divider: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val accent: Color,
    val accentSoft: Color,
    val rowSelectedBg: Color,
    val pillBorder: Color
) {
    fun statusPill(status: ExpenseStatus): PillColors = if (!isDark) {
        when (status) {
            ExpenseStatus.SETTLED -> PillColors(Color(0xFFE8F8EE), Color(0xFF137333))
            ExpenseStatus.PENDING -> PillColors(Color(0xFFFEF3E2), Color(0xFFB25E09))
            ExpenseStatus.PARTIAL -> PillColors(Color(0xFFE6F2FF), Color(0xFF0055B3))
            ExpenseStatus.FLAGGED -> PillColors(Color(0xFFFDECEB), Color(0xFFC62828))
            ExpenseStatus.REIMBURSABLE -> PillColors(Color(0xFFE6F7F7), Color(0xFF006B6B))
            ExpenseStatus.WAIVED -> PillColors(Color(0xFFF2F2F7), Color(0xFF48484A))
        }
    } else {
        when (status) {
            ExpenseStatus.SETTLED -> PillColors(Color(0xFF163322), Color(0xFF5CE08B))
            ExpenseStatus.PENDING -> PillColors(Color(0xFF362611), Color(0xFFFFB340))
            ExpenseStatus.PARTIAL -> PillColors(Color(0xFF122742), Color(0xFF5AC8FA))
            ExpenseStatus.FLAGGED -> PillColors(Color(0xFF3B1818), Color(0xFFFF6961))
            ExpenseStatus.REIMBURSABLE -> PillColors(Color(0xFF112F30), Color(0xFF5AC8C8))
            ExpenseStatus.WAIVED -> PillColors(Color(0xFF2C2C2E), Color(0xFFAEAEB2))
        }
    }

    fun splitRulePill(rule: SplitRule): PillColors = if (!isDark) {
        when (rule) {
            SplitRule.EQUAL -> PillColors(Color(0xFFEEF0FF), Color(0xFF3B49DF))
            SplitRule.EXACT, SplitRule.PERCENTAGE, SplitRule.RATIO -> PillColors(Color(0xFFF3ECFF), Color(0xFF6B21A8))
            SplitRule.IOU -> PillColors(Color(0xFFFCECF2), Color(0xFFB81D5B))
        }
    } else {
        when (rule) {
            SplitRule.EQUAL -> PillColors(Color(0xFF1E2245), Color(0xFF9EA8FF))
            SplitRule.EXACT, SplitRule.PERCENTAGE, SplitRule.RATIO -> PillColors(Color(0xFF2B1C42), Color(0xFFCBA3FF))
            SplitRule.IOU -> PillColors(Color(0xFF3B1929), Color(0xFFFF85B3))
        }
    }

    fun categoryPill(category: ExpenseCategory): PillColors = if (!isDark) {
        when (category) {
            ExpenseCategory.GROCERIES -> PillColors(Color(0xFFEAF6EC), Color(0xFF1E6F3D))
            ExpenseCategory.DINING -> PillColors(Color(0xFFFFF1E6), Color(0xFFB34700))
            ExpenseCategory.RENT -> PillColors(Color(0xFFEBF1FA), Color(0xFF234E8C))
            ExpenseCategory.TRAVEL -> PillColors(Color(0xFFE6F5FB), Color(0xFF0B608A))
            ExpenseCategory.UTILITIES -> PillColors(Color(0xFFFCF5E3), Color(0xFF8C6200))
            ExpenseCategory.SUBSCRIPTIONS -> PillColors(Color(0xFFF2EEFD), Color(0xFF5B35B5))
            ExpenseCategory.HOME -> PillColors(Color(0xFFF3F0EC), Color(0xFF5C4B3B))
            ExpenseCategory.FUN -> PillColors(Color(0xFFFDECF6), Color(0xFFA61E69))
        }
    } else {
        when (category) {
            ExpenseCategory.GROCERIES -> PillColors(Color(0xFF172E1E), Color(0xFF6EE08E))
            ExpenseCategory.DINING -> PillColors(Color(0xFF362214), Color(0xFFFFA966))
            ExpenseCategory.RENT -> PillColors(Color(0xFF19263B), Color(0xFF8AB8FF))
            ExpenseCategory.TRAVEL -> PillColors(Color(0xFF132D3B), Color(0xFF6CD3FF))
            ExpenseCategory.UTILITIES -> PillColors(Color(0xFF332911), Color(0xFFF5C95B))
            ExpenseCategory.SUBSCRIPTIONS -> PillColors(Color(0xFF251E3D), Color(0xFFB8A2FF))
            ExpenseCategory.HOME -> PillColors(Color(0xFF2B2622), Color(0xFFD1BFA8))
            ExpenseCategory.FUN -> PillColors(Color(0xFF38192E), Color(0xFFFF88CC))
        }
    }

    fun avatarRing(index: Int): PillColors {
        val lightPalette = listOf(
            PillColors(Color(0xFFE6F2FF), Color(0xFF0055B3)),
            PillColors(Color(0xFFFCECF2), Color(0xFFB81D5B)),
            PillColors(Color(0xFFE8F8EE), Color(0xFF137333)),
            PillColors(Color(0xFFFEF3E2), Color(0xFFB25E09)),
            PillColors(Color(0xFFF3ECFF), Color(0xFF6B21A8)),
            PillColors(Color(0xFFE6F7F7), Color(0xFF006B6B))
        )
        val darkPalette = listOf(
            PillColors(Color(0xFF142A45), Color(0xFF6BB5FF)),
            PillColors(Color(0xFF3B1929), Color(0xFFFF85B3)),
            PillColors(Color(0xFF163322), Color(0xFF5CE08B)),
            PillColors(Color(0xFF362611), Color(0xFFFFB340)),
            PillColors(Color(0xFF2B1C42), Color(0xFFCBA3FF)),
            PillColors(Color(0xFF112F30), Color(0xFF5AC8C8))
        )
        val palette = if (isDark) darkPalette else lightPalette
        return palette[Math.floorMod(index, palette.size)]
    }
}

val LightSplitColors = SplitSheetColors(
    isDark = false,
    canvas = Color(0xFFFFFFFF),
    elevatedCard = Color(0xFFF7F7F8),
    tableHeader = Color(0xFFFAFAFB),
    divider = Color(0x12000000),
    primaryInk = Color(0xFF1D1D1F),
    secondaryInk = Color(0xFF6E6E73),
    accent = Color(0xFF007AFF),
    accentSoft = Color(0xFFE8F2FF),
    rowSelectedBg = Color(0xFFF0F7FF),
    pillBorder = Color(0x0D000000)
)

val DarkSplitColors = SplitSheetColors(
    isDark = true,
    canvas = Color(0xFF141416),
    elevatedCard = Color(0xFF1C1C1F),
    tableHeader = Color(0xFF1A1A1D),
    divider = Color(0x14FFFFFF),
    primaryInk = Color(0xFFF5F5F7),
    secondaryInk = Color(0xFF98989D),
    accent = Color(0xFF0A84FF),
    accentSoft = Color(0xFF142A45),
    rowSelectedBg = Color(0xFF182638),
    pillBorder = Color(0x14FFFFFF)
)
