package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminSettings
import com.example.data.model.AppNotification
import com.example.data.model.ChatMessage
import com.example.data.model.DateInvitation
import com.example.data.model.DatingMatch
import com.example.data.model.DatingProfile
import com.example.data.model.PrivateUserData
import com.example.data.model.ProfileEditInput
import com.example.data.model.ProfileVerificationRequest
import com.example.data.model.PublicProfile
import com.example.data.model.RegistrationFormInput
import com.example.data.model.UiState
import com.example.data.model.UserReport
import com.example.data.repository.ChatRepository
import com.example.data.repository.SFriendRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActionBanner(
    val message: String,
    val isError: Boolean = false
)

class MainViewModel(
    private val repository: SFriendRepository,
    private val chatRepository: ChatRepository? = null,
    val currentUserId: String,
    val isAdmin: Boolean
) : ViewModel() {

    val unreadChatCountState: StateFlow<Int> =
        if (chatRepository != null) {
            chatRepository.observeTotalUnreadChatCount(currentUserId)
                .catch { emit(0) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)
        } else {
            flowOf(0).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)
        }

    val ownProfileState: StateFlow<UiState<PublicProfile?>> =
        repository.observeOwnProfile(currentUserId)
            .toUiStateFlow("Failed to observe profile")

    val privateDataState: StateFlow<UiState<PrivateUserData?>> =
        repository.observePrivateUserData(currentUserId)
            .toUiStateFlow("Failed to observe private user data")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .toUiStateFlow("Failed to observe notifications")

    val adminSettingsState: StateFlow<UiState<AdminSettings>> =
        repository.observeAdminSettings(currentUserId)
            .toUiStateFlow("Failed to load app settings")

    val adminAuditLogsState: StateFlow<UiState<List<AdminAuditLog>>> =
        if (isAdmin) {
            repository.observeAdminAuditLogs(currentUserId)
                .toUiStateFlow("Failed to observe admin audit logs")
        } else {
            flowOf<UiState<List<AdminAuditLog>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))
        }

    val adminAllProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        if (isAdmin) {
            repository.observeAllProfilesForAdmin(currentUserId)
                .toUiStateFlow("Failed to observe registered members")
        } else {
            flowOf<UiState<List<PublicProfile>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))
        }

    val adminSafetyReportsState: StateFlow<UiState<List<UserReport>>> =
        if (isAdmin) {
            repository.observeSafetyReportsForAdmin(currentUserId)
                .toUiStateFlow("Failed to observe safety reports")
        } else {
            flowOf<UiState<List<UserReport>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))
        }

    val adminDatingProfilesState: StateFlow<UiState<List<DatingProfile>>> =
        if (isAdmin) {
            repository.observeAllDatingProfilesForAdmin(currentUserId)
                .toUiStateFlow("Failed to observe dating profiles")
        } else {
            flowOf<UiState<List<DatingProfile>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))
        }

    val adminDatingMatchesState: StateFlow<UiState<List<DatingMatch>>> =
        if (isAdmin) {
            repository.observeAllMatchesForAdmin(currentUserId)
                .toUiStateFlow("Failed to observe dating matches")
        } else {
            flowOf<UiState<List<DatingMatch>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))
        }

    val adminDateInvitationsState: StateFlow<UiState<List<DateInvitation>>> =
        if (isAdmin) {
            repository.observeAllDateInvitationsForAdmin(currentUserId)
                .toUiStateFlow("Failed to observe date invitations")
        } else {
            flowOf<UiState<List<DateInvitation>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))
        }

    val adminVerificationRequestsState: StateFlow<UiState<List<ProfileVerificationRequest>>> =
        if (isAdmin) {
            repository.observePendingVerificationRequestsForAdmin(currentUserId)
                .toUiStateFlow("Failed to observe verification requests")
        } else {
            flowOf<UiState<List<ProfileVerificationRequest>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))
        }

    private val _inspectedReportChatMessages = MutableStateFlow<Pair<String, List<ChatMessage>>?>(null)
    val inspectedReportChatMessages: StateFlow<Pair<String, List<ChatMessage>>?> = _inspectedReportChatMessages.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<ActionBanner?>(null)
    val banner: StateFlow<ActionBanner?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun clearInspectedReportChat() {
        _inspectedReportChatMessages.value = null
    }

    fun registerProfile(input: RegistrationFormInput) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.createMemberProfile(input)
            _busy.value = false
            result.fold(
                onSuccess = {
                    _banner.value = ActionBanner("Profile created successfully")
                },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Registration failed", isError = true)
                }
            )
        }
    }

    fun updateProfile(
        input: ProfileEditInput,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updateMemberProfile(input)
            _busy.value = false
            result.fold(
                onSuccess = {
                    _banner.value = ActionBanner("Profile updated successfully")
                    onSaved()
                },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Failed to update profile", isError = true)
                }
            )
        }
    }

    fun updatePreferences(
        languageCode: String? = null,
        themeMode: String? = null,
        notificationsEnabled: Boolean? = null,
        hideNotificationPreviews: Boolean? = null,
        datingNotificationsEnabled: Boolean? = null,
        allowIncomingLikesVisibility: Boolean? = null,
        gpsConsentGranted: Boolean? = null,
        locationDiscoveryEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            val result = repository.updateUserPreferences(
                languageCode = languageCode,
                themeMode = themeMode,
                notificationsEnabled = notificationsEnabled,
                hideNotificationPreviews = hideNotificationPreviews,
                datingNotificationsEnabled = datingNotificationsEnabled,
                allowIncomingLikesVisibility = allowIncomingLikesVisibility,
                gpsConsentGranted = gpsConsentGranted,
                locationDiscoveryEnabled = locationDiscoveryEnabled
            )
            result.onFailure { error ->
                _banner.value = ActionBanner(error.localizedMessage ?: "Preference update failed", isError = true)
            }
        }
    }

    fun updateDistrict(district: String) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updateUserDistrict(district)
            _busy.value = false
            result.fold(
                onSuccess = { _banner.value = ActionBanner("District updated to $district, Maharashtra") },
                onFailure = { err ->
                    _banner.value = ActionBanner(err.localizedMessage ?: "Failed to update district", isError = true)
                }
            )
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead(notifications: List<AppNotification>) {
        viewModelScope.launch {
            notifications.filter { !it.read && it.id.isNotBlank() }.forEach {
                repository.markNotificationRead(it.id)
            }
        }
    }

    fun deactivateAccount(onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.deactivateAccount()
            _busy.value = false
            result.fold(
                onSuccess = {
                    _banner.value = ActionBanner("Account deactivated")
                    onDone()
                },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Failed to deactivate", isError = true)
                }
            )
        }
    }

    fun deleteAccount(mobileHashHint: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.deleteAccountRecords(mobileHashHint)
            _busy.value = false
            result.fold(
                onSuccess = { onDone() },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Failed to delete account", isError = true)
                }
            )
        }
    }

    fun saveAdminSettings(
        premiumPriceInr: Int,
        premiumDurationDays: Int,
        paymentRequestsEnabled: Boolean,
        maharashtraOnlyEnforced: Boolean,
        phonePeDisplayLabel: String,
        phonePeQrNote: String,
        phonePeUpiId: String = "",
        phonePeQrImageUrl: String = "",
        newQrImageUri: Uri? = null,
        context: Context? = null,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.saveAdminSettings(
                premiumPriceInr = premiumPriceInr,
                premiumDurationDays = premiumDurationDays,
                paymentRequestsEnabled = paymentRequestsEnabled,
                maharashtraOnlyEnforced = maharashtraOnlyEnforced,
                phonePeDisplayLabel = phonePeDisplayLabel,
                phonePeQrNote = phonePeQrNote,
                phonePeUpiId = phonePeUpiId,
                phonePeQrImageUrl = phonePeQrImageUrl,
                newQrImageUri = newQrImageUri,
                context = context
            )
            _busy.value = false
            result.fold(
                onSuccess = {
                    _banner.value = ActionBanner("Admin Payment Settings saved & synced")
                    onSaved()
                },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Failed to save settings", isError = true)
                }
            )
        }
    }

    fun inspectReportedConversation(conversationId: String) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.fetchReportedConversationMessages(conversationId)
            _busy.value = false
            result.fold(
                onSuccess = { messages ->
                    _inspectedReportChatMessages.value = conversationId to messages
                },
                onFailure = { error ->
                    _banner.value = ActionBanner(
                        error.localizedMessage ?: "Unable to inspect conversation (must be flagged reported).",
                        isError = true
                    )
                }
            )
        }
    }

    fun moderateReportStatus(reportId: String, newStatus: String, notes: String = "") {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updateSafetyReportStatus(reportId, newStatus, notes)
            _busy.value = false
            result.fold(
                onSuccess = { _banner.value = ActionBanner("Report updated to $newStatus & logged") },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Failed to update report", isError = true)
                }
            )
        }
    }

    fun suspendReportedUser(targetUid: String, targetDisplayName: String, reason: String) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.suspendMemberAccount(targetUid, targetDisplayName, reason)
            _busy.value = false
            result.fold(
                onSuccess = { _banner.value = ActionBanner("$targetDisplayName suspended & audit logged") },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Failed to suspend account", isError = true)
                }
            )
        }
    }

    fun reviewVerificationRequest(
        request: ProfileVerificationRequest,
        approve: Boolean,
        adminNotes: String = ""
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.reviewVerificationRequest(request, approve, adminNotes)
            _busy.value = false
            result.fold(
                onSuccess = {
                    val label = if (approve) "approved (Verified)" else "rejected"
                    _banner.value = ActionBanner("Verification for ${request.displayName} $label & selfie purged")
                },
                onFailure = { error ->
                    _banner.value = ActionBanner(
                        error.localizedMessage ?: "Failed to review verification request",
                        isError = true
                    )
                }
            )
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMessage, rootError)
                emit(UiState.Error(rootError.message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
