package com.suzhang.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "suzhang_prefs")

enum class AppFontStyle(val key: String, val title: String, val desc: String) {
    SANS("SANS", "现代黑体（默认）", "干净利落的无衬线字体，适合高频快速扫读"),
    SERIF("SERIF", "人文书宋", "微信读书式衬线阅读质感，温润耐看"),
    ROUND_MONO("MONO", "等宽几何体", "数字与字母严格等宽对齐，理性账本感");

    companion object {
        fun fromKey(key: String?): AppFontStyle = entries.firstOrNull { it.key == key } ?: SANS
    }
}

enum class AppFontScale(val level: Int, val title: String, val scaleFactor: Float) {
    COMPACT(0, "紧凑小字", 0.93f),
    STANDARD(1, "标准舒适", 1.00f),
    LARGE(2, "清晰大字", 1.08f);

    companion object {
        fun fromLevel(level: Int?): AppFontScale = entries.firstOrNull { it.level == level } ?: STANDARD
    }
}

data class UserPrefs(
    val selectedLedgerId: Long = 0L,
    val lastUsedAccountId: Long = 0L,
    val hideAmounts: Boolean = false,
    val autoOpenQuickAddOnLaunch: Boolean = false,
    val userNickname: String = "轻记生活家",
    val userBio: String = "认真生活，心中有数",
    val avatarSpec: String = "PRESET:1",
    val fontStyle: AppFontStyle = AppFontStyle.SANS,
    val fontScale: AppFontScale = AppFontScale.STANDARD,
    val hapticEnabled: Boolean = true,
    val currencySymbol: String = "¥",
    val budgetAlertPercent: Int = 80,
    val dailySilentUpdateCheck: Boolean = true,
    val enableUpdateMirrorFallback: Boolean = true,
    val lastSilentCheckEpochDay: Long = 0L,
    val discoveredRemoteVersion: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    companion object {
        const val ALL_LEDGERS_ID = -1L

        private val KEY_SELECTED_LEDGER = longPreferencesKey("selected_ledger_id")
        private val KEY_LAST_USED_ACCOUNT = longPreferencesKey("last_used_account_id")
        private val KEY_HIDE_AMOUNTS = booleanPreferencesKey("hide_amounts")
        private val KEY_AUTO_OPEN_QUICK_ADD = booleanPreferencesKey("auto_open_quick_add")

        private val KEY_NICKNAME = stringPreferencesKey("user_nickname")
        private val KEY_BIO = stringPreferencesKey("user_bio")
        private val KEY_AVATAR_SPEC = stringPreferencesKey("user_avatar_spec")
        private val KEY_FONT_STYLE = stringPreferencesKey("app_font_style")
        private val KEY_FONT_SCALE = intPreferencesKey("app_font_scale")
        private val KEY_HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        private val KEY_CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        private val KEY_BUDGET_ALERT_PERCENT = intPreferencesKey("budget_alert_percent")

        private val KEY_DAILY_SILENT_CHECK = booleanPreferencesKey("daily_silent_update_check")
        private val KEY_UPDATE_MIRROR_FALLBACK = booleanPreferencesKey("enable_update_mirror_fallback")
        private val KEY_LAST_SILENT_CHECK_DAY = longPreferencesKey("last_silent_check_epoch_day")
        private val KEY_DISCOVERED_REMOTE_VER = stringPreferencesKey("discovered_remote_version")
    }

    val userPrefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            selectedLedgerId = prefs[KEY_SELECTED_LEDGER] ?: 0L,
            lastUsedAccountId = prefs[KEY_LAST_USED_ACCOUNT] ?: 0L,
            hideAmounts = prefs[KEY_HIDE_AMOUNTS] ?: false,
            autoOpenQuickAddOnLaunch = prefs[KEY_AUTO_OPEN_QUICK_ADD] ?: false,
            userNickname = prefs[KEY_NICKNAME] ?: "轻记生活家",
            userBio = prefs[KEY_BIO] ?: "认真生活，心中有数",
            avatarSpec = prefs[KEY_AVATAR_SPEC] ?: "PRESET:1",
            fontStyle = AppFontStyle.fromKey(prefs[KEY_FONT_STYLE]),
            fontScale = AppFontScale.fromLevel(prefs[KEY_FONT_SCALE]),
            hapticEnabled = prefs[KEY_HAPTIC_ENABLED] ?: true,
            currencySymbol = prefs[KEY_CURRENCY_SYMBOL] ?: "¥",
            budgetAlertPercent = prefs[KEY_BUDGET_ALERT_PERCENT] ?: 80,
            dailySilentUpdateCheck = prefs[KEY_DAILY_SILENT_CHECK] ?: true,
            enableUpdateMirrorFallback = prefs[KEY_UPDATE_MIRROR_FALLBACK] ?: true,
            lastSilentCheckEpochDay = prefs[KEY_LAST_SILENT_CHECK_DAY] ?: 0L,
            discoveredRemoteVersion = prefs[KEY_DISCOVERED_REMOTE_VER] ?: ""
        )
    }

    suspend fun setSelectedLedgerId(ledgerId: Long) {
        context.dataStore.edit { it[KEY_SELECTED_LEDGER] = ledgerId }
    }

    suspend fun setLastUsedAccountId(accountId: Long) {
        context.dataStore.edit { it[KEY_LAST_USED_ACCOUNT] = accountId }
    }

    suspend fun setHideAmounts(hide: Boolean) {
        context.dataStore.edit { it[KEY_HIDE_AMOUNTS] = hide }
    }

    suspend fun setAutoOpenQuickAddOnLaunch(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_OPEN_QUICK_ADD] = enabled }
    }

    suspend fun updateProfile(nickname: String, bio: String) {
        context.dataStore.edit {
            it[KEY_NICKNAME] = nickname.trim().ifEmpty { "轻记生活家" }
            it[KEY_BIO] = bio.trim()
        }
    }

    suspend fun setAvatarSpec(spec: String) {
        context.dataStore.edit { it[KEY_AVATAR_SPEC] = spec }
    }

    suspend fun setFontStyle(style: AppFontStyle) {
        context.dataStore.edit { it[KEY_FONT_STYLE] = style.key }
    }

    suspend fun setFontScale(scale: AppFontScale) {
        context.dataStore.edit { it[KEY_FONT_SCALE] = scale.level }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTIC_ENABLED] = enabled }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.dataStore.edit { it[KEY_CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setBudgetAlertPercent(percent: Int) {
        context.dataStore.edit { it[KEY_BUDGET_ALERT_PERCENT] = percent.coerceIn(50, 100) }
    }

    suspend fun setDailySilentUpdateCheck(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DAILY_SILENT_CHECK] = enabled }
    }

    suspend fun setEnableUpdateMirrorFallback(enabled: Boolean) {
        context.dataStore.edit { it[KEY_UPDATE_MIRROR_FALLBACK] = enabled }
    }

    suspend fun recordUpdateCheckResult(epochDay: Long, latestRemoteVersion: String?) {
        context.dataStore.edit {
            it[KEY_LAST_SILENT_CHECK_DAY] = epochDay
            if (!latestRemoteVersion.isNullOrBlank()) {
                it[KEY_DISCOVERED_REMOTE_VER] = latestRemoteVersion
            }
        }
    }
}
