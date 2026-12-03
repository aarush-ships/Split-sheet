package com.splitsheet.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.splitsheet.app.engine.CurrencyCode
import com.splitsheet.app.engine.LedgerTab
import com.splitsheet.app.engine.MemberAvatarStyle
import com.splitsheet.app.engine.OptionalColumn
import com.splitsheet.app.engine.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.splitSheetPrefs by preferencesDataStore(name = "splitsheet_prefs")

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val memberStyle: MemberAvatarStyle = MemberAvatarStyle.MONOGRAM,
    val defaultCurrency: CurrencyCode = CurrencyCode.INR,
    val activeLedgerId: Long? = null,
    val activeTab: LedgerTab = LedgerTab.ALL,
    val visibleColumns: Set<OptionalColumn> = emptySet(),
    val seededOnce: Boolean = false
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val memberStyle = stringPreferencesKey("member_avatar_style")
        val currency = stringPreferencesKey("default_currency")
        val activeLedgerId = longPreferencesKey("active_ledger_id")
        val activeTab = stringPreferencesKey("active_tab")
        val visibleCols = stringSetPreferencesKey("visible_optional_cols")
        val seededOnce = booleanPreferencesKey("seeded_once")
    }

    val prefs: Flow<UserPrefs> = context.splitSheetPrefs.data.map { p ->
        val cols = (p[Keys.visibleCols] ?: emptySet()).mapNotNull { name ->
            runCatching { OptionalColumn.valueOf(name) }.getOrNull()
        }.toSet()
        UserPrefs(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.theme] ?: "") }.getOrDefault(ThemeMode.SYSTEM),
            memberStyle = runCatching { MemberAvatarStyle.valueOf(p[Keys.memberStyle] ?: "") }.getOrDefault(MemberAvatarStyle.MONOGRAM),
            defaultCurrency = CurrencyCode.fromCode(p[Keys.currency]),
            activeLedgerId = p[Keys.activeLedgerId],
            activeTab = runCatching { LedgerTab.valueOf(p[Keys.activeTab] ?: "") }.getOrDefault(LedgerTab.ALL),
            visibleColumns = cols,
            seededOnce = p[Keys.seededOnce] ?: false
        )
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.splitSheetPrefs.edit { it[Keys.theme] = mode.name }
    }

    suspend fun setMemberStyle(style: MemberAvatarStyle) {
        context.splitSheetPrefs.edit { it[Keys.memberStyle] = style.name }
    }

    suspend fun setDefaultCurrency(code: CurrencyCode) {
        context.splitSheetPrefs.edit { it[Keys.currency] = code.code }
    }

    suspend fun setActiveLedger(ledgerId: Long) {
        context.splitSheetPrefs.edit { it[Keys.activeLedgerId] = ledgerId }
    }

    suspend fun setActiveTab(tab: LedgerTab) {
        context.splitSheetPrefs.edit { it[Keys.activeTab] = tab.name }
    }

    suspend fun toggleOptionalColumn(col: OptionalColumn) {
        context.splitSheetPrefs.edit { p ->
            val current = (p[Keys.visibleCols] ?: emptySet()).toMutableSet()
            if (!current.add(col.name)) current.remove(col.name)
            p[Keys.visibleCols] = current
        }
    }

    suspend fun markSeeded() {
        context.splitSheetPrefs.edit { it[Keys.seededOnce] = true }
    }
}
