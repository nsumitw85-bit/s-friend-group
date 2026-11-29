package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.config.AppLanguage
import com.example.core.config.SettingsPrefsStore
import com.example.data.model.NotificationPreferencesDoc
import com.example.data.model.PrivacyPreferencesDoc
import com.example.data.model.ThemeModePreference
import com.example.data.model.UserBlock
import com.example.data.model.UserSettingsDoc
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val prefsStore: SettingsPrefsStore,
    private val uid: String
) : ViewModel() {

    val userSettingsState: StateFlow<UserSettingsDoc> =
        repository.observeUserSettings(uid)
            .catch { emit(UserSettingsDoc(userId = uid)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettingsDoc(userId = uid))

    val privacyPreferencesState: StateFlow<PrivacyPreferencesDoc> =
        repository.observePrivacyPreferences(uid)
            .catch { emit(PrivacyPreferencesDoc(userId = uid)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrivacyPreferencesDoc(userId = uid))

    val notificationPreferencesState: StateFlow<NotificationPreferencesDoc> =
        repository.observeNotificationPreferences(uid)
            .catch { emit(NotificationPreferencesDoc(userId = uid)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationPreferencesDoc(userId = uid))

    val blockedUsersState: StateFlow<List<UserBlock>> =
        repository.observeBlockedUsers(uid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    private val _dataExportSummary = MutableStateFlow<String?>(null)
    val dataExportSummary: StateFlow<String?> = _dataExportSummary.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun clearDataExportSummary() {
        _dataExportSummary.value = null
    }

    fun saveLanguage(language: AppLanguage) {
        prefsStore.setLanguage(language)
        val currentTheme = prefsStore.getThemeMode()
        viewModelScope.launch {
            repository.saveLanguagePreference(language, fallbackTheme = currentTheme).onFailure { err ->
                _banner.value = err.message ?: "Unable to sync language setting."
            }
        }
    }

    fun saveTheme(theme: ThemeModePreference) {
        prefsStore.setThemeMode(theme)
        val currentLang = prefsStore.getLanguage()
        viewModelScope.launch {
            repository.saveThemePreference(theme, fallbackLanguage = currentLang).onFailure { err ->
                _banner.value = err.message ?: "Unable to sync theme setting."
            }
        }
    }

    fun saveLocationSettings(
        district: String,
        city: String,
        village: String,
        preferredDistanceKm: Int,
        locationDiscoveryEnabled: Boolean,
        gpsConsentGranted: Boolean? = null
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.saveLocationSettings(
                district = district,
                city = city,
                village = village,
                preferredDistanceKm = preferredDistanceKm,
                locationDiscoveryEnabled = locationDiscoveryEnabled,
                gpsConsentGranted = gpsConsentGranted
            )
            _busy.value = false
            res.onSuccess {
                _banner.value = "Location settings updated ($district, Maharashtra)."
            }.onFailure { err ->
                _banner.value = err.message ?: "Failed to update location settings."
            }
        }
    }

    fun savePrivacy(
        prefs: PrivacyPreferencesDoc,
        gpsConsentGranted: Boolean? = null
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.savePrivacyPreferences(prefs, gpsConsentGranted)
            _busy.value = false
            res.onSuccess {
                _banner.value = "Privacy preferences updated."
            }.onFailure { err ->
                _banner.value = err.message ?: "Failed to save privacy settings."
            }
        }
    }

    fun saveNotifications(prefs: NotificationPreferencesDoc) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.saveNotificationPreferences(prefs)
            _busy.value = false
            res.onSuccess {
                _banner.value = "Notification preferences saved."
            }.onFailure { err ->
                _banner.value = err.message ?: "Failed to save notification settings."
            }
        }
    }

    fun saveChatAndSecuritySettings(
        languageCode: String,
        themeMode: String,
        readReceiptsEnabled: Boolean,
        typingIndicatorsEnabled: Boolean,
        mediaAutoDownloadWifiOnly: Boolean,
        securityAlertsEnabled: Boolean
    ) {
        prefsStore.setReadReceiptsEnabled(readReceiptsEnabled)
        prefsStore.setTypingIndicatorsEnabled(typingIndicatorsEnabled)
        prefsStore.setMediaAutoDownloadWifiOnly(mediaAutoDownloadWifiOnly)
        viewModelScope.launch {
            val res = repository.saveChatAndSecuritySettings(
                languageCode = languageCode,
                themeMode = themeMode,
                readReceiptsEnabled = readReceiptsEnabled,
                typingIndicatorsEnabled = typingIndicatorsEnabled,
                mediaAutoDownloadWifiOnly = mediaAutoDownloadWifiOnly,
                securityAlertsEnabled = securityAlertsEnabled
            )
            res.onSuccess {
                _banner.value = "Chat & security settings saved."
            }.onFailure { err ->
                _banner.value = err.message ?: "Failed to update settings."
            }
        }
    }

    fun unblockUser(blockedUid: String, displayName: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.unblockUser(blockedUid)
            _busy.value = false
            res.onSuccess {
                _banner.value = "Unblocked ${displayName.ifBlank { "member" }}."
            }.onFailure { err ->
                _banner.value = err.message ?: "Unable to unblock user."
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.changeEmailPassword(currentPassword, newPassword)
            _busy.value = false
            res.onSuccess {
                _banner.value = "Password updated successfully."
                onSuccess()
            }.onFailure { err ->
                _banner.value = err.message ?: "Password change failed. Please check your current password."
            }
        }
    }

    fun generateAccountDataSummary() {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.buildAccountDataExportSummary(uid)
            _busy.value = false
            res.onSuccess { summary ->
                _dataExportSummary.value = summary
            }.onFailure { err ->
                _banner.value = err.message ?: "Unable to prepare account data summary."
            }
        }
    }

    class Factory(
        private val repository: SettingsRepository,
        private val prefsStore: SettingsPrefsStore,
        private val uid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, prefsStore, uid) as T
        }
    }
}
