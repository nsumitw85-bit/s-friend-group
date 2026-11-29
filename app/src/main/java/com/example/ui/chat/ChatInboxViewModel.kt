package com.example.ui.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.AppConstants
import com.example.data.model.ChatInboxItem
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.repository.ChatRepository
import com.example.ui.viewmodel.ActionBanner
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatInboxViewModel(
    private val repository: ChatRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _unreadOnly = MutableStateFlow(false)
    val unreadOnly: StateFlow<Boolean> = _unreadOnly.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<ActionBanner?>(null)
    val banner: StateFlow<ActionBanner?> = _banner.asStateFlow()

    private val _foundMemberById = MutableStateFlow<PublicProfile?>(null)
    val foundMemberById: StateFlow<PublicProfile?> = _foundMemberById.asStateFlow()

    private val _idLookupError = MutableStateFlow<String?>(null)
    val idLookupError: StateFlow<String?> = _idLookupError.asStateFlow()

    private val _isLookingUpId = MutableStateFlow(false)
    val isLookingUpId: StateFlow<Boolean> = _isLookingUpId.asStateFlow()

    val inboxState: StateFlow<UiState<List<ChatInboxItem>>> = combine(
        repository.observeConversations(currentUserId),
        repository.observeUserChatSettings(currentUserId),
        repository.observeVisiblePresences(currentUserId),
        _searchQuery,
        _unreadOnly
    ) { conversations, settingsMap, presenceMap, query, onlyUnread ->
        val normalizedQuery = query.trim().lowercase()
        conversations
            .filter { conv ->
                val cid = conv.conversationId.ifBlank { conv.id }
                val setting = settingsMap[cid]
                if (setting?.hiddenFromInbox == true) return@filter false
                if (conv.status == ConversationStatus.DECLINED.code) return@filter false
                true
            }
            .map { conv ->
                val cid = conv.conversationId.ifBlank { conv.id }
                val otherUid = conv.otherParticipantId(currentUserId)
                val setting = settingsMap[cid]
                val presence = presenceMap[otherUid]
                val isOnline = presence != null && presence.online && presence.onlineStatusVisible
                val isPending = conv.status == ConversationStatus.PENDING_REQUEST.code
                val isIncomingReq = isPending && conv.initiatedBy != currentUserId
                val isOutgoingReq = isPending && conv.initiatedBy == currentUserId
                val displayId = conv.otherDisplayId(currentUserId).ifBlank {
                    if (otherUid.isNotBlank()) AppConstants.generateDisplayUserId(otherUid) else ""
                }
                ChatInboxItem(
                    conversation = conv,
                    otherUid = otherUid,
                    otherName = conv.otherDisplayName(currentUserId),
                    otherAge = conv.otherAge(currentUserId).toInt(),
                    otherCity = conv.otherCity(currentUserId),
                    otherPhotoUri = conv.otherPhotoUri(currentUserId),
                    otherDisplayId = displayId,
                    unreadCount = if (isIncomingReq) maxOf(1, conv.unreadCountFor(currentUserId)) else conv.unreadCountFor(currentUserId),
                    isMuted = setting?.muted == true,
                    isOnline = isOnline,
                    isIncomingRequest = isIncomingReq,
                    isOutgoingRequest = isOutgoingReq
                )
            }
            .filter { item ->
                if (onlyUnread && item.unreadCount <= 0 && !item.isIncomingRequest) return@filter false
                if (normalizedQuery.isEmpty()) return@filter true
                item.otherName.lowercase().contains(normalizedQuery) ||
                    item.otherCity.lowercase().contains(normalizedQuery) ||
                    item.otherDisplayId.lowercase().contains(normalizedQuery) ||
                    item.conversation.lastMessagePreview.lowercase().contains(normalizedQuery)
            }
            .sortedWith(
                compareByDescending<ChatInboxItem> { it.isIncomingRequest }
                    .thenByDescending { it.conversation.lastMessageAt?.toDate()?.time ?: it.conversation.updatedAt?.toDate()?.time ?: 0L }
            )
            .let { UiState.Success(it) as UiState<List<ChatInboxItem>> }
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Failed to load chat inbox", firestoreError ?: error)
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load chats"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query.take(60)
    }

    fun setUnreadOnly(onlyUnread: Boolean) {
        _unreadOnly.value = onlyUnread
    }

    fun clearBanner() {
        _banner.value = null
    }

    fun clearIdLookup() {
        _foundMemberById.value = null
        _idLookupError.value = null
    }

    fun searchBySfgId(query: String) {
        viewModelScope.launch {
            _isLookingUpId.value = true
            _foundMemberById.value = null
            _idLookupError.value = null
            val result = repository.findMemberBySfgId(query)
            _isLookingUpId.value = false
            result.fold(
                onSuccess = { profile ->
                    if (profile == null) {
                        _idLookupError.value = "No active discoverable Maharashtra member found for ID \"${query.trim()}\"."
                    } else {
                        _foundMemberById.value = profile
                    }
                },
                onFailure = { error ->
                    _idLookupError.value = error.localizedMessage ?: "Invalid S Friend Group ID."
                }
            )
        }
    }

    fun openConversationWithMember(
        currentProfile: PublicProfile,
        targetProfile: PublicProfile,
        onOpened: (Conversation) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.openOrCreateConversation(currentProfile, targetProfile)
            _busy.value = false
            result.fold(
                onSuccess = { conv ->
                    _foundMemberById.value = null
                    onOpened(conv)
                },
                onFailure = { error ->
                    _banner.value = ActionBanner(
                        error.localizedMessage ?: "Unable to start private conversation.",
                        isError = true
                    )
                }
            )
        }
    }

    fun acceptRequest(
        item: ChatInboxItem,
        currentProfile: PublicProfile,
        onAccepted: (String) -> Unit
    ) {
        val cid = item.conversation.conversationId.ifBlank { item.conversation.id }
        viewModelScope.launch {
            _busy.value = true
            val result = repository.acceptConversationRequest(cid, currentProfile, item.otherUid)
            _busy.value = false
            result.fold(
                onSuccess = {
                    _banner.value = ActionBanner("Conversation request accepted")
                    onAccepted(cid)
                },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Unable to accept request", isError = true)
                }
            )
        }
    }

    fun declineRequest(item: ChatInboxItem) {
        val cid = item.conversation.conversationId.ifBlank { item.conversation.id }
        viewModelScope.launch {
            _busy.value = true
            val result = repository.declineConversationRequest(cid)
            _busy.value = false
            result.fold(
                onSuccess = { _banner.value = ActionBanner("Conversation request declined") },
                onFailure = { error ->
                    _banner.value = ActionBanner(error.localizedMessage ?: "Unable to decline request", isError = true)
                }
            )
        }
    }

    companion object {
        private const val TAG = "ChatInboxViewModel"
    }
}
