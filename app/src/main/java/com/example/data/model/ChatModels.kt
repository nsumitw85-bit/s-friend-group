package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MessageType(val code: String) {
    TEXT("TEXT"),
    EMOJI("EMOJI"),
    IMAGE("IMAGE"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromCode(raw: String?): MessageType =
            entries.firstOrNull { it.code == raw } ?: TEXT
    }
}

enum class DeliveryStatus(val code: String) {
    SENT("SENT"),
    DELIVERED("DELIVERED"),
    READ("READ");

    companion object {
        fun fromCode(raw: String?): DeliveryStatus =
            entries.firstOrNull { it.code == raw } ?: SENT
    }
}

enum class ConversationStatus(val code: String) {
    ACTIVE("ACTIVE"),
    PENDING_REQUEST("PENDING_REQUEST"),
    DECLINED("DECLINED");

    companion object {
        fun fromCode(raw: String?): ConversationStatus =
            entries.firstOrNull { it.code == raw } ?: ACTIVE
    }
}

enum class ContactShareField(val code: String) {
    MOBILE_NUMBER("MOBILE_NUMBER"),
    SOCIAL_HANDLE("SOCIAL_HANDLE");

    companion object {
        fun fromCode(raw: String?): ContactShareField =
            entries.firstOrNull { it.code == raw } ?: MOBILE_NUMBER
    }
}

enum class ContactShareStatus(val code: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    DECLINED("DECLINED"),
    REVOKED("REVOKED");

    companion object {
        fun fromCode(raw: String?): ContactShareStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participants: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantAges: Map<String, Long> = emptyMap(),
    val participantCities: Map<String, String> = emptyMap(),
    val participantPhotoUris: Map<String, String> = emptyMap(),
    val participantDisplayIds: Map<String, String> = emptyMap(),
    val status: String = ConversationStatus.ACTIVE.code,
    val initiatedBy: String = "",
    val lastMessagePreview: String = "",
    val lastMessageType: String = "NONE",
    val lastMessageSenderId: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val unreadCounts: Map<String, Long> = emptyMap(),
    val typingUsers: Map<String, Boolean> = emptyMap(),
    val reportedForReview: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherParticipantId(currentUid: String): String =
        participants.firstOrNull { it != currentUid }.orEmpty()

    fun otherDisplayName(currentUid: String): String =
        participantNames[otherParticipantId(currentUid)].orEmpty().ifBlank { "Member" }

    fun otherAge(currentUid: String): Long =
        participantAges[otherParticipantId(currentUid)] ?: 18L

    fun otherCity(currentUid: String): String =
        participantCities[otherParticipantId(currentUid)].orEmpty()

    fun otherPhotoUri(currentUid: String): String? =
        participantPhotoUris[otherParticipantId(currentUid)]?.takeIf { it.isNotBlank() }

    fun otherDisplayId(currentUid: String): String =
        participantDisplayIds[otherParticipantId(currentUid)].orEmpty()

    fun unreadCountFor(currentUid: String): Int =
        (unreadCounts[currentUid] ?: 0L).toInt().coerceAtLeast(0)

    fun isOtherTyping(currentUid: String): Boolean =
        typingUsers[otherParticipantId(currentUid)] == true
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val type: String = MessageType.TEXT.code,
    val text: String = "",
    val mediaUrl: String = "",
    val mediaMimeType: String = "",
    val mediaSizeBytes: Long = 0L,
    val status: String = DeliveryStatus.SENT.code,
    val deletedBySender: Boolean = false,
    val clientMessageId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val deliveredAt: Timestamp? = null,
    val readAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DatingMatch(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val participants: List<String> = emptyList(),
    val status: String = "MATCHED",
    val conversationId: String = "",
    val participantNames: Map<String, String> = emptyMap(),
    val participantPhotos: Map<String, String> = emptyMap(),
    val participantCities: Map<String, String> = emptyMap(),
    val participantAges: Map<String, Long> = emptyMap(),
    val unmatchedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherParticipantId(currentUid: String): String =
        participants.firstOrNull { it != currentUid }.orEmpty()

    fun otherName(currentUid: String): String =
        participantNames[otherParticipantId(currentUid)].orEmpty().ifBlank { "Member" }

    fun otherPhoto(currentUid: String): String? =
        participantPhotos[otherParticipantId(currentUid)]?.takeIf { it.isNotBlank() }

    fun otherCity(currentUid: String): String =
        participantCities[otherParticipantId(currentUid)].orEmpty()

    fun otherAge(currentUid: String): Int =
        (participantAges[otherParticipantId(currentUid)] ?: 18L).toInt()
}

@Keep
@IgnoreExtraProperties
data class UserChatSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val muted: Boolean = false,
    val hiddenFromInbox: Boolean = false,
    val clearedBefore: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPresence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val online: Boolean = false,
    val onlineStatusVisible: Boolean = true,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactSharingRequest(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val conversationId: String = "",
    val requesterUid: String = "",
    val recipientUid: String = "",
    val participants: List<String> = emptyList(),
    val requestedField: String = ContactShareField.MOBILE_NUMBER.code,
    val status: String = ContactShareStatus.PENDING.code,
    val requesterApproved: Boolean = true,
    val recipientApproved: Boolean = false,
    val requesterSharedContact: String = "",
    val recipientSharedContact: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ChatInboxItem(
    val conversation: Conversation,
    val otherUid: String,
    val otherName: String,
    val otherAge: Int,
    val otherCity: String,
    val otherPhotoUri: String?,
    val otherDisplayId: String,
    val unreadCount: Int,
    val isMuted: Boolean,
    val isOnline: Boolean,
    val isIncomingRequest: Boolean,
    val isOutgoingRequest: Boolean
)

enum class PendingSendState {
    SENDING,
    FAILED
}

data class PendingOutgoingMessage(
    val clientMessageId: String,
    val text: String,
    val type: MessageType,
    val localImageUri: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val state: PendingSendState = PendingSendState.SENDING,
    val errorMessage: String? = null
)
