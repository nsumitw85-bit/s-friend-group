package com.example.core.config

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.ThemeModePreference

/**
 * Local persistent store for instant, restart-free UI preference restoration
 * (English primary default language, Theme mode, and local Chat UX controls).
 */
class SettingsPrefsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage =
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE_CODE, AppLanguage.ENGLISH.code))

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE_CODE, language.code).apply()
    }

    fun getThemeMode(): ThemeModePreference =
        ThemeModePreference.fromCode(prefs.getString(KEY_THEME_MODE, ThemeModePreference.SYSTEM.code))

    fun setThemeMode(mode: ThemeModePreference) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
    }

    fun isReadReceiptsEnabled(): Boolean =
        prefs.getBoolean(KEY_READ_RECEIPTS, true)

    fun setReadReceiptsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_READ_RECEIPTS, enabled).apply()
    }

    fun isTypingIndicatorsEnabled(): Boolean =
        prefs.getBoolean(KEY_TYPING_INDICATORS, true)

    fun setTypingIndicatorsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TYPING_INDICATORS, enabled).apply()
    }

    fun isMediaAutoDownloadWifiOnly(): Boolean =
        prefs.getBoolean(KEY_MEDIA_AUTO_DOWNLOAD_WIFI, true)

    fun setMediaAutoDownloadWifiOnly(wifiOnly: Boolean) {
        prefs.edit().putBoolean(KEY_MEDIA_AUTO_DOWNLOAD_WIFI, wifiOnly).apply()
    }

    fun getLastExpiryReminderDayKey(): String =
        prefs.getString(KEY_LAST_EXPIRY_REMINDER_DAY, "").orEmpty()

    fun setLastExpiryReminderDayKey(dayKey: String) {
        prefs.edit().putString(KEY_LAST_EXPIRY_REMINDER_DAY, dayKey).apply()
    }

    companion object {
        private const val PREFS_NAME = "s_friend_group_prefs"
        private const val KEY_LANGUAGE_CODE = "language_code"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_READ_RECEIPTS = "chat_read_receipts"
        private const val KEY_TYPING_INDICATORS = "chat_typing_indicators"
        private const val KEY_MEDIA_AUTO_DOWNLOAD_WIFI = "chat_media_wifi_only"
        private const val KEY_LAST_EXPIRY_REMINDER_DAY = "last_expiry_reminder_day"
    }
}
