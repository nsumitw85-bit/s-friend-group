package com.example.ui.chat

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.ContactShareField
import com.example.data.model.ContactSharingRequest
import com.example.data.model.Conversation
import com.example.data.model.MessageType
import com.example.data.model.PendingOutgoingMessage
import com.example.data.model.PendingSendState
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.UiState
import com.example.data.model.UserChatSettings
import com.example.data.model.UserPresence
import com.example.data.repository.ChatRepository
import com.example.domain.ChatRateLimiter
import com.example.domain.ChatSecurityHelper
import com.example.domain.RateLimitDecision
import com.example.ui.viewmodel.ActionBanner
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class ChatRoomViewModel(
    private val repository: ChatRepository,
    val conversationId: String,
    val currentUserId: String,
    val otherUserId: String
) : ViewModel() {

    private val rateLimiter = ChatRateLimiter()
    private var typingDebounceJob: Job? = null

    private val _olderMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _hasMoreOlder = MutableStateFlow(true)
    val hasMoreOlder: StateFlow<Boolean> = _hasMoreOlder.asStateFlow()

    private val _loadingOlder = MutableStateFlow(false)
    val loadingOlder: StateFlow<Boolean> = _loadingOlder.asStateFlow()

    private val _pendingMessages = MutableStateFlow<List<PendingOutgoingMessage>>(emptyList())
    val pendingMessages: StateFlow<List<PendingOutgoingMessage>> = _pendingMessages.asStateFlow()

    private val _otherProfile = MutableStateFlow<PublicProfile?>(null)
    val otherProfile: StateFlow<PublicProfile?> = _otherProfile.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<ActionBanner?>(null)
    val banner: StateFlow<ActionBanner?> = _banner.asStateFlow()

    val conversationState: StateFlow<UiState<Conversation?>> =
        repository.observeConversation(conversationId, currentUserId)
            .combine(MutableStateFlow(Unit)) { conv, _ -> UiState.Success(conv) as UiState<Conversation?> }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Failed to observe conversation", fsError ?: error)
                emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load chat"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chatSettingsState: StateFlow<UserChatSettings?> =
        repository.observeSingleChatSettings(currentUserId, conversationId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val otherPresenceState: StateFlow<UserPresence?> =
        repository.observeUserPresence(otherUserId, currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val contactSharingRequests: StateFlow<List<ContactSharingRequest>> =
        repository.observeContactSharingRequests(conversationId, currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = combine(
        repository.observeLatestMessages(conversationId, currentUserId, ChatRepository.DEFAULT_PAGE_SIZE),
        _olderMessages,
        chatSettingsState
    ) { latest, older, settings ->
        val clearedMillis = settings?.clearedBefore?.toDate()?.time ?: 0L
        val mergedById = LinkedHashMap<String, ChatMessage>()
        (older + latest).forEach { msg ->
            val key = msg.messageId.ifBlank { msg.id }
            val createdMs = msg.createdAt?.toDate()?.time ?: Long.MAX_VALUE
            if (clearedMillis == 0L || createdMs > clearedMillis) {
                mergedById[key] = msg
            }
        }
        val sorted = mergedById.values.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        // Remove any optimistic pending items once confirmed in Firestore snapshot
        val confirmedClientIds = sorted.map { it.clientMessageId }.toSet()
        if (confirmedClientIds.isNotEmpty()) {
            _pendingMessages.update { list -> list.filterNot { it.clientMessageId in confirmedClientIds } }
        }
        UiState.Success(sorted) as UiState<List<ChatMessage>>
    }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Failed to observe messages", fsError ?: error)
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load messages"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        if (otherUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.fetchMemberPublicProfile(otherUserId).onSuccess {
                    _otherProfile.value = it
                }
            }
        }
    }

    fun clearBanner() {
        _banner.value = null
    }

    fun markMessagesAsRead(conversation: Conversation, messages: List<ChatMessage>) {
        viewModelScope.launch {
            repository.markConversationMessagesRead(conversation, messages)
        }
    }

    fun onTypingChanged(conversation: Conversation?, hasText: Boolean) {
        if (conversation == null) return
        typingDebounceJob?.cancel()
        if (!hasText) {
            viewModelScope.launch { repository.setTypingState(conversation, false) }
            return
        }
        viewModelScope.launch { repository.setTypingState(conversation, true) }
        typingDebounceJob = viewModelScope.launch {
            delay(3500L)
            repository.setTypingState(conversation, false)
        }
    }

    fun stopTyping(conversation: Conversation?) {
        typingDebounceJob?.cancel()
        if (conversation != null) {
            viewModelScope.launch { repository.setTypingState(conversation, false) }
        }
    }

    fun loadOlderMessages(currentMessages: List<ChatMessage>) {
        if (_loadingOlder.value || !_hasMoreOlder.value) return
        val oldestTs = currentMessages.firstOrNull()?.createdAt ?: return
        viewModelScope.launch {
            _loadingOlder.value = true
            val result = repository.loadOlderMessages(conversationId, oldestTs, ChatRepository.DEFAULT_PAGE_SIZE)
            _loadingOlder.value = false
            result.fold(
                onSuccess = { older ->
                    if (older.size < ChatRepository.DEFAULT_PAGE_SIZE) {
                        _hasMoreOlder.value = false
                    }
                    if (older.isNotEmpty()) {
                        _olderMessages.update { prev -> older + prev }
                    }
                },
                onFailure = { err ->
                    _banner.value = ActionBanner(err.localizedMessage ?: "Unable to load older messages", isError = true)
                }
            )
        }
    }

    fun sendTextMessage(
        conversation: Conversation,
        currentProfile: PublicProfile,
        rawText: String,
        retryClientId: String? = null
    ) {
        val cleanText = ChatSecurityHelper.sanitizeMessageText(rawText)
        if (cleanText.isEmpty()) return

        if (retryClientId == null) {
            when (val decision = rateLimiter.checkAndRecord(cleanText)) {
                is RateLimitDecision.Blocked -> {
                    _banner.value = ActionBanner(decision.reason, isError = true)
                    return
                }
                RateLimitDecision.Allowed -> Unit
            }
        }

        val clientId = retryClientId ?: "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val msgType = if (ChatSecurityHelper.isEmojiOnlyMessage(cleanText)) MessageType.EMOJI else MessageType.TEXT
        val pending = PendingOutgoingMessage(
            clientMessageId = clientId,
            text = cleanText,
            type = msgType,
            state = PendingSendState.SENDING
        )

        _pendingMessages.update { list ->
            list.filterNot { it.clientMessageId == clientId } + pending
        }

        viewModelScope.launch {
            val receiverUid = conversation.otherParticipantId(currentUserId).ifBlank { otherUserId }
            val result = repository.sendTextOrEmojiMessage(
                conversation = conversation,
                currentProfile = currentProfile,
                receiverUid = receiverUid,
                rawText = cleanText,
                clientMessageId = clientId
            )
            result.onFailure { error ->
                _pendingMessages.update { list ->
                    list.map {
                        if (it.clientMessageId == clientId) {
                            it.copy(
                                state = PendingSendState.FAILED,
                                errorMessage = error.localizedMessage ?: "Failed to send"
                            )
                        } else it
                    }
                }
                _banner.value = ActionBanner(error.localizedMessage ?: "Failed to send message", isError = true)
            }
        }
    }

    fun sendImageMessage(
        context: Context,
        conversation: Conversation,
        currentProfile: PublicProfile,
        imageUri: Uri,
        caption: String = "",
        retryClientId: String? = null
    ) {
        val clientId = retryClientId ?: "img_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val pending = PendingOutgoingMessage(
            clientMessageId = clientId,
            text = caption.trim(),
            type = MessageType.IMAGE,
            localImageUri = imageUri.toString(),
            state = PendingSendState.SENDING
        )
        _pendingMessages.update { list ->
            list.filterNot { it.clientMessageId == clientId } + pending
        }

        viewModelScope.launch {
            val receiverUid = conversation.otherParticipantId(currentUserId).ifBlank { otherUserId }
            val result = repository.uploadAndSendImageMessage(
                context = context,
                conversation = conversation,
                currentProfile = currentProfile,
                receiverUid = receiverUid,
                imageUri = imageUri,
                caption = caption,
                clientMessageId = clientId
            )
            result.onFailure { error ->
                _pendingMessages.update { list ->
                    list.map {
                        if (it.clientMessageId == clientId) {
                            it.copy(
                                state = PendingSendState.FAILED,
                                errorMessage = error.localizedMessage ?: "Image upload failed"
                            )
                        } else it
                    }
                }
                _banner.value = ActionBanner(error.localizedMessage ?: "Failed to send image", isError = true)
            }
        }
    }

    fun dismissFailedPendingMessage(clientMessageId: String) {
        _pendingMessages.update { list -> list.filterNot { it.clientMessageId == clientMessageId } }
    }

    fun acceptPendingConversation(currentProfile: PublicProfile) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.acceptConversationRequest(conversationId, currentProfile, otherUserId)
            _busy.value = false
            result.fold(
                onSuccess = { _banner.value = ActionBanner("Chat request accepted — you can message now!") },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Unable to accept", isError = true) }
            )
        }
    }

    fun declinePendingConversation(onDeclined: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.declineConversationRequest(conversationId)
            _busy.value = false
            result.fold(
                onSuccess = {
                    _banner.value = ActionBanner("Chat request declined")
                    onDeclined()
                },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Unable to decline", isError = true) }
            )
        }
    }

    fun deleteOwnMessage(messageId: String) {
        viewModelScope.launch {
            val result = repository.deleteOwnMessage(conversationId, messageId)
            result.fold(
                onSuccess = { _banner.value = ActionBanner("Message deleted") },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Unable to delete message", isError = true) }
            )
        }
    }

    fun toggleMute() {
        val current = chatSettingsState.value
        val nextMuted = !(current?.muted ?: false)
        viewModelScope.launch {
            repository.updateUserChatSettings(
                conversationId = conversationId,
                currentSettings = current,
                muted = nextMuted
            ).fold(
                onSuccess = {
                    _banner.value = ActionBanner(if (nextMuted) "Conversation muted" else "Conversation unmuted")
                },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Failed to update mute", isError = true) }
            )
        }
    }

    fun clearChatHistory() {
        val current = chatSettingsState.value
        viewModelScope.launch {
            repository.updateUserChatSettings(
                conversationId = conversationId,
                currentSettings = current,
                clearHistoryNow = true
            ).fold(
                onSuccess = {
                    _olderMessages.value = emptyList()
                    _banner.value = ActionBanner("Chat history cleared on your view")
                },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Failed to clear history", isError = true) }
            )
        }
    }

    fun deleteChatFromInbox(onDeleted: () -> Unit) {
        val current = chatSettingsState.value
        viewModelScope.launch {
            repository.updateUserChatSettings(
                conversationId = conversationId,
                currentSettings = current,
                hiddenFromInbox = true,
                clearHistoryNow = true
            ).fold(
                onSuccess = { onDeleted() },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Failed to delete chat", isError = true) }
            )
        }
    }

    fun requestContactSharing(
        currentProfile: PublicProfile,
        field: ContactShareField,
        ownContactValue: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.requestContactSharing(
                conversationId = conversationId,
                currentProfile = currentProfile,
                recipientUid = otherUserId,
                field = field,
                requesterSharedContact = ownContactValue
            )
            _busy.value = false
            result.fold(
                onSuccess = { _banner.value = ActionBanner("Mutual-consent contact request sent") },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Unable to request contact sharing", isError = true) }
            )
        }
    }

    fun approveContactSharing(
        request: ContactSharingRequest,
        approverName: String,
        ownContactValue: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.approveContactSharing(request, approverName, ownContactValue)
            _busy.value = false
            result.fold(
                onSuccess = { _banner.value = ActionBanner("Contact sharing approved by both members") },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Approval failed", isError = true) }
            )
        }
    }

    fun declineContactSharing(requestId: String) {
        viewModelScope.launch {
            repository.declineContactSharing(requestId).fold(
                onSuccess = { _banner.value = ActionBanner("Contact sharing request declined") },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Action failed", isError = true) }
            )
        }
    }

    fun revokeContactSharing(requestId: String) {
        viewModelScope.launch {
            repository.revokeContactSharing(requestId).fold(
                onSuccess = { _banner.value = ActionBanner("Contact sharing revoked & cleared") },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Unable to revoke", isError = true) }
            )
        }
    }

    fun reportChatOrMessage(
        reportedDisplayName: String,
        reason: ReportReason,
        details: String,
        reportedMessage: ChatMessage? = null
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.reportConversationOrMessage(
                conversationId = conversationId,
                reportedUid = otherUserId,
                reportedDisplayName = reportedDisplayName,
                reason = reason,
                details = details,
                reportedMessage = reportedMessage
            )
            _busy.value = false
            result.fold(
                onSuccess = { _banner.value = ActionBanner("Report submitted for safety moderation review") },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Unable to submit report", isError = true) }
            )
        }
    }

    fun blockUser(otherDisplayName: String, onBlocked: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.blockUserFromChat(otherUserId, otherDisplayName)
            _busy.value = false
            result.fold(
                onSuccess = {
                    _banner.value = ActionBanner("$otherDisplayName has been blocked")
                    onBlocked()
                },
                onFailure = { _banner.value = ActionBanner(it.localizedMessage ?: "Unable to block user", isError = true) }
            )
        }
    }

    override fun onCleared() {
        typingDebounceJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val TAG = "ChatRoomViewModel"
    }
}
