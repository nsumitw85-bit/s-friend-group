package com.example.ui.dating

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.PremiumAccessManager
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.CounterProposalInput
import com.example.data.model.DateInvitation
import com.example.data.model.DateInvitationInput
import com.example.data.model.DateInvitationStatus
import com.example.data.model.DatingDiscoveryCardItem
import com.example.data.model.DatingFilterState
import com.example.data.model.DatingMatch
import com.example.data.model.DatingPass
import com.example.data.model.DatingProfile
import com.example.data.model.DatingProfileFormInput
import com.example.data.model.DatingRequest
import com.example.data.model.DatingSection
import com.example.data.model.DistanceFilterOption
import com.example.data.model.PreferredGenderOption
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PrivateUserData
import com.example.data.model.ProfileLike
import com.example.data.model.ProfileVerificationRequest
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.UserBlock
import com.example.data.repository.DatingRepository
import com.example.domain.DatingFilterAndValidationEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DatingUiState(
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val currentUid: String = "",
    val selectedSection: DatingSection = DatingSection.DISCOVER,
    val ownDatingProfile: DatingProfile? = null,
    val allActiveProfiles: List<DatingProfile> = emptyList(),
    val outgoingLikes: List<ProfileLike> = emptyList(),
    val incomingLikes: List<ProfileLike> = emptyList(),
    val ownPasses: List<DatingPass> = emptyList(),
    val matches: List<DatingMatch> = emptyList(),
    val datingRequests: List<DatingRequest> = emptyList(),
    val dateInvitations: List<DateInvitation> = emptyList(),
    val verificationRequests: List<ProfileVerificationRequest> = emptyList(),
    val blockedUsers: List<UserBlock> = emptyList(),
    val premiumUids: Set<String> = emptySet(),
    val filters: DatingFilterState = DatingFilterState(),
    val filtersInitializedFromProfile: Boolean = false,
    val discoveryCards: List<DatingDiscoveryCardItem> = emptyList(),
    val celebrationMatch: DatingMatch? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val blockedUidSet: Set<String>
        get() = blockedUsers.map { it.blockedUid.ifBlank { it.id } }.toSet()

    val activeMatches: List<DatingMatch>
        get() = matches.filter { m ->
            m.status == "MATCHED" && m.otherParticipantId(currentUid) !in blockedUidSet
        }

    val matchedUidSet: Set<String>
        get() = activeMatches.map { it.otherParticipantId(currentUid) }.toSet()

    val myLikedProfiles: List<DatingProfile>
        get() {
            val byUid = allActiveProfiles.associateBy { it.userId.ifBlank { it.id } }
            return outgoingLikes
                .mapNotNull { like -> byUid[like.targetUid] }
                .filter { (it.userId.ifBlank { it.id }) !in blockedUidSet }
        }

    val likedMeProfiles: List<DatingProfile>
        get() {
            val byUid = allActiveProfiles.associateBy { it.userId.ifBlank { it.id } }
            return incomingLikes
                .mapNotNull { like -> byUid[like.likerUid] }
                .filter { profile ->
                    val uid = profile.userId.ifBlank { profile.id }
                    uid !in blockedUidSet && uid !in matchedUidSet
                }
        }

    val incomingPendingRequests: List<DatingRequest>
        get() = datingRequests.filter {
            it.receiverUid == currentUid && it.status == "PENDING" && it.senderUid !in blockedUidSet
        }

    val sentRequests: List<DatingRequest>
        get() = datingRequests.filter { it.senderUid == currentUid }

    val pendingInvitationsCount: Int
        get() = dateInvitations.count { it.isAwaitingMyResponse(currentUid) }

    val latestVerification: ProfileVerificationRequest?
        get() = verificationRequests.firstOrNull()
}

class DatingViewModel(
    private val repository: DatingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DatingUiState())
    val uiState: StateFlow<DatingUiState> = _uiState.asStateFlow()

    private var boundUid: String? = null
    private var baseProfileRef: PublicProfile? = null
    private var privateDataRef: PrivateUserData? = null
    private val observerJobs = mutableListOf<Job>()

    fun bindUser(
        uid: String,
        baseProfile: PublicProfile?,
        privateData: PrivateUserData?
    ) {
        baseProfileRef = baseProfile
        privateDataRef = privateData
        if (uid.isBlank()) {
            clearObservers()
            boundUid = null
            _uiState.value = DatingUiState(isLoading = false)
            return
        }
        if (boundUid == uid && observerJobs.isNotEmpty()) {
            recomputeDiscovery()
            return
        }
        clearObservers()
        boundUid = uid
        _uiState.update { it.copy(currentUid = uid, isLoading = true) }

        observerJobs += viewModelScope.launch {
            repository.observeOwnDatingProfile(uid)
                .catch { e -> setError(e.message) }
                .collect { own ->
                    _uiState.update { state ->
                        val nextFilters = if (!state.filtersInitializedFromProfile && own != null) {
                            state.filters.copy(
                                preferredGender = PreferredGenderOption.fromCode(own.preferredGender),
                                minAge = own.minimumAge.toInt().coerceIn(18, 95),
                                maxAge = own.maximumAge.toInt().coerceIn(18, 100),
                                distanceFilter = DistanceFilterOption.fromRadiusKm(own.maximumDistance.toInt())
                            )
                        } else {
                            state.filters
                        }
                        state.copy(
                            isLoading = false,
                            ownDatingProfile = own,
                            filters = nextFilters,
                            filtersInitializedFromProfile = state.filtersInitializedFromProfile || own != null
                        )
                    }
                    recomputeDiscovery()
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observeDiscoverDatingProfiles(uid)
                .catch { e -> setError(e.message) }
                .collect { profiles ->
                    _uiState.update { it.copy(allActiveProfiles = profiles, isLoading = false) }
                    recomputeDiscovery()
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observeOutgoingLikes(uid)
                .catch { /* non-fatal */ }
                .collect { likes ->
                    _uiState.update { it.copy(outgoingLikes = likes) }
                    recomputeDiscovery()
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observePremiumUserIds(uid)
                .catch { /* non-fatal */ }
                .collect { uids ->
                    _uiState.update { it.copy(premiumUids = uids) }
                    recomputeDiscovery()
                }
        }

        observerJobs += viewModelScope.launch {
            @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
            PremiumAccessManager.isPremiumFlow
                .flatMapLatest { isPremium ->
                    if (isPremium && PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.WHO_LIKED_ME.id)) {
                        repository.observeIncomingLikes(uid)
                    } else {
                        flowOf(emptyList())
                    }
                }
                .catch { emit(emptyList()) }
                .collect { likes ->
                    _uiState.update { it.copy(incomingLikes = likes) }
                    recomputeDiscovery()
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observeOwnPasses(uid)
                .catch { /* non-fatal */ }
                .collect { passes ->
                    _uiState.update { it.copy(ownPasses = passes) }
                    recomputeDiscovery()
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observeMatches(uid)
                .catch { /* non-fatal */ }
                .collect { matches ->
                    _uiState.update { it.copy(matches = matches) }
                    recomputeDiscovery()
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observeDatingRequests(uid)
                .catch { /* non-fatal */ }
                .collect { requests ->
                    _uiState.update { it.copy(datingRequests = requests) }
                    recomputeDiscovery()
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observeDateInvitations(uid)
                .catch { /* non-fatal */ }
                .collect { invitations ->
                    _uiState.update { it.copy(dateInvitations = invitations) }
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observeOwnVerificationRequests(uid)
                .catch { /* non-fatal */ }
                .collect { list ->
                    _uiState.update { it.copy(verificationRequests = list) }
                }
        }

        observerJobs += viewModelScope.launch {
            repository.observeBlockedUsers(uid)
                .catch { /* non-fatal */ }
                .collect { blocks ->
                    _uiState.update { it.copy(blockedUsers = blocks) }
                    recomputeDiscovery()
                }
        }
    }

    fun selectSection(section: DatingSection) {
        _uiState.update { it.copy(selectedSection = section) }
    }

    fun updateFilters(filters: DatingFilterState) {
        _uiState.update { it.copy(filters = filters) }
        recomputeDiscovery()
    }

    fun resetFilters() {
        _uiState.update { it.copy(filters = DatingFilterState()) }
        recomputeDiscovery()
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun dismissMatchCelebration() {
        _uiState.update { it.copy(celebrationMatch = null) }
    }

    fun saveDatingProfile(
        input: DatingProfileFormInput,
        localPhotoUri: Uri? = null,
        context: Context? = null,
        onSaved: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = repository.saveDatingProfile(
                input = input,
                baseProfile = baseProfileRef,
                localPhotoUri = localPhotoUri,
                context = context
            )
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Dating profile & preferences saved."
                        )
                    }
                    onSaved?.invoke()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Failed to save dating profile."
                        )
                    }
                }
            )
        }
    }

    fun updateSafetySettings(
        datingActive: Boolean? = null,
        discoveryEnabled: Boolean? = null,
        allowDatingRequests: Boolean? = null,
        showIncomingLikesConsent: Boolean? = null,
        datingNotificationsEnabled: Boolean? = null,
        allowIncomingLikesVisibility: Boolean? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.updateDatingSafetySettings(
                datingActive = datingActive,
                discoveryEnabled = discoveryEnabled,
                allowDatingRequests = allowDatingRequests,
                showIncomingLikesConsent = showIncomingLikesConsent,
                datingNotificationsEnabled = datingNotificationsEnabled,
                allowIncomingLikesVisibility = allowIncomingLikesVisibility
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isBusy = false, feedbackMessage = "Dating safety settings updated.")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = err.message ?: "Failed to update settings.")
                    }
                }
            )
        }
    }

    fun likeProfile(targetProfile: DatingProfile) {
        val own = _uiState.value.ownDatingProfile
        if (own == null) {
            setError("Please activate your Dating Profile first to like members.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.likeDatingProfile(targetProfile, own).fold(
                onSuccess = { outcome ->
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            celebrationMatch = if (outcome.matched) outcome.match else state.celebrationMatch,
                            feedbackMessage = when {
                                outcome.matched -> "Mutual Match with ${targetProfile.displayName}!"
                                outcome.alreadyLiked -> "Already in your Likes."
                                else -> "Liked ${targetProfile.displayName}."
                            }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = err.message ?: "Could not send like.")
                    }
                }
            )
        }
    }

    fun unlikeProfile(targetUid: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.unlikeProfile(targetUid).fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, feedbackMessage = "Removed from Likes.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun passProfile(targetUid: String) {
        viewModelScope.launch {
            repository.passProfile(targetUid).onFailure { err ->
                setError(err.message ?: "Could not skip profile.")
            }
        }
    }

    fun clearPassedProfiles() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.clearPassedProfiles().fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isBusy = false, feedbackMessage = "Skipped profiles restored.")
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun sendDatingRequest(targetProfile: DatingProfile, introMessage: String) {
        val own = _uiState.value.ownDatingProfile
        if (own == null) {
            setError("Please activate your Dating Profile before sending requests.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.sendDatingRequest(targetProfile, own, introMessage).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isBusy = false, feedbackMessage = "Dating request sent to ${targetProfile.displayName}.")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = err.message ?: "Could not send dating request.")
                    }
                }
            )
        }
    }

    fun respondToDatingRequest(request: DatingRequest, accept: Boolean) {
        val own = _uiState.value.ownDatingProfile
        if (own == null) {
            setError("Please activate your Dating Profile first.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.respondToDatingRequest(request, accept, own).fold(
                onSuccess = { newMatch ->
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            celebrationMatch = if (accept && newMatch != null) newMatch else state.celebrationMatch,
                            feedbackMessage = if (accept) {
                                "Matched with ${request.senderDisplayName}!"
                            } else {
                                "Dating request declined."
                            }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun cancelDatingRequest(requestId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.cancelDatingRequest(requestId).fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, feedbackMessage = "Dating request cancelled.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun unmatchUser(match: DatingMatch) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.unmatchUser(match).fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, feedbackMessage = "Unmatched successfully.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun createDateInvitation(input: DateInvitationInput, onSuccess: () -> Unit = {}) {
        val ownName = _uiState.value.ownDatingProfile?.displayName
            ?: baseProfileRef?.displayName
            ?: "Member"
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.createDateInvitation(input, ownName).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Public-venue Date Invitation sent! Waiting for explicit acceptance."
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = err.message ?: "Failed to send invitation.")
                    }
                }
            )
        }
    }

    fun acceptDateInvitation(invitation: DateInvitation) {
        val ownName = _uiState.value.ownDatingProfile?.displayName ?: baseProfileRef?.displayName ?: "Member"
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.acceptDateInvitation(invitation, ownName).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isBusy = false, feedbackMessage = "Date invitation accepted! Stay safe in public venues.")
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun rejectDateInvitation(invitation: DateInvitation) {
        val ownName = _uiState.value.ownDatingProfile?.displayName ?: baseProfileRef?.displayName ?: "Member"
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.rejectDateInvitation(invitation, ownName).fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, feedbackMessage = "Date invitation declined.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun proposeAlternativeDate(invitation: DateInvitation, input: CounterProposalInput, onSuccess: () -> Unit = {}) {
        val ownName = _uiState.value.ownDatingProfile?.displayName ?: baseProfileRef?.displayName ?: "Member"
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.proposeAlternativeDate(invitation, input, ownName).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isBusy = false, feedbackMessage = "Alternative date/time/venue suggestion sent.")
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun cancelDateInvitation(invitation: DateInvitation) {
        val ownName = _uiState.value.ownDatingProfile?.displayName ?: baseProfileRef?.displayName ?: "Member"
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.cancelDateInvitation(invitation, ownName).fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, feedbackMessage = "Date invitation cancelled.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun markDateCompleted(invitation: DateInvitation) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.markDateCompleted(invitation).fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, feedbackMessage = "Date marked as completed.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun submitSelfieVerification(context: Context, selfieUri: Uri, onSuccess: () -> Unit = {}) {
        val own = _uiState.value.ownDatingProfile
        if (own == null) {
            setError("Activate your Dating Profile before submitting verification.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.submitProfileVerificationRequest(context, selfieUri, own).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Verification selfie submitted securely for Admin review."
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = err.message ?: "Verification upload failed.")
                    }
                }
            )
        }
    }

    fun reportDatingEntity(
        reportedUid: String,
        reportedDisplayName: String,
        reason: ReportReason,
        details: String,
        reportSource: String = "DATING_PROFILE",
        datingInvitationId: String = ""
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.reportDatingProfileOrInvitation(
                reportedUid = reportedUid,
                reportedDisplayName = reportedDisplayName,
                reason = reason,
                details = details,
                reportSource = reportSource,
                datingInvitationId = datingInvitationId
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Safety report submitted to Admin for review."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun blockUser(targetUid: String, targetDisplayName: String) {
        val activeMatch = _uiState.value.activeMatches.firstOrNull {
            it.otherParticipantId(_uiState.value.currentUid) == targetUid
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.blockUserFromDating(
                targetUid = targetUid,
                targetDisplayName = targetDisplayName,
                activeMatchId = activeMatch?.matchId?.ifBlank { activeMatch.id }
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isBusy = false, feedbackMessage = "$targetDisplayName has been blocked.")
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.unblockUser(targetUid).fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, feedbackMessage = "Member unblocked.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    private fun recomputeDiscovery() {
        val state = _uiState.value
        val uid = state.currentUid
        if (uid.isBlank()) return
        val refPoint = state.ownDatingProfile?.let { DatingFilterAndValidationEngine.resolveDatingApproxPoint(it) }
            ?: baseProfileRef?.let { MaharashtraGeoHelper.resolveProfileApproxPoint(it) }

        val likedUids = state.outgoingLikes.map { it.targetUid }.toSet()
        val likedMeUids = state.incomingLikes.map { it.likerUid }.toSet()
        val passedUids = state.ownPasses.map { it.targetUid }.toSet()
        val pendingReqUids = state.datingRequests
            .filter { it.status == "PENDING" && it.senderUid == uid }
            .map { it.receiverUid }
            .toSet()

        val cards = DatingFilterAndValidationEngine.buildDiscoveryFeed(
            candidates = state.allActiveProfiles,
            currentUid = uid,
            ownDatingProfile = state.ownDatingProfile,
            referencePoint = refPoint,
            filters = state.filters,
            blockedUids = state.blockedUidSet,
            passedUids = passedUids,
            likedUids = likedUids,
            likedMeUids = likedMeUids,
            matchedUids = state.matchedUidSet,
            pendingRequestUids = pendingReqUids,
            premiumUids = state.premiumUids
        )
        _uiState.update { it.copy(discoveryCards = cards) }
    }

    private fun setError(message: String?) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun clearObservers() {
        observerJobs.forEach { it.cancel() }
        observerJobs.clear()
    }

    override fun onCleared() {
        super.onCleared()
        clearObservers()
    }

    class Factory(private val repository: DatingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DatingViewModel(repository) as T
        }
    }
}
