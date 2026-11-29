package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.config.AppConstants
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.ContactShareField
import com.example.data.model.ContactShareStatus
import com.example.data.model.ContactSharingRequest
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.DeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.UserChatSettings
import com.example.data.model.UserDirectoryProfile
import com.example.data.model.UserPresence
import com.example.domain.ChatSecurityHelper
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * Real-time private messaging repository for S Friend Group Phase 4.
 * All conversations use internal Firebase UIDs and S Friend Group display IDs — never mobile numbers.
 */
class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in to access private chat.")

    fun observeConversations(currentUserId: String): Flow<List<Conversation>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_CONVERSATIONS
        emitAll(
            db.collection(COLLECTION_CONVERSATIONS)
                .whereArrayContains("participants", currentUserId)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.lastMessageAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeConversation(conversationId: String, currentUserId: String): Flow<Conversation?> = flow {
        require(conversationId.isNotBlank()) { "conversationId must not be blank" }
        val path = "$COLLECTION_CONVERSATIONS/$conversationId"
        emitAll(
            db.collection(COLLECTION_CONVERSATIONS).document(conversationId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            Conversation::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.GET, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeUserChatSettings(currentUserId: String): Flow<Map<String, UserChatSettings>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_USER_CHAT_SETTINGS
        emitAll(
            db.collection(COLLECTION_USER_CHAT_SETTINGS)
                .whereEqualTo("userId", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserChatSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.conversationId }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    emit(emptyMap())
                }
        )
    }

    fun observeSingleChatSettings(currentUserId: String, conversationId: String): Flow<UserChatSettings?> = flow {
        val docId = ChatSecurityHelper.userChatSettingsId(currentUserId, conversationId)
        val path = "$COLLECTION_USER_CHAT_SETTINGS/$docId"
        emitAll(
            db.collection(COLLECTION_USER_CHAT_SETTINGS).document(docId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserChatSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.GET, path, currentUserId)
                    emit(null)
                }
        )
    }

    fun observeVisiblePresences(currentUserId: String): Flow<Map<String, UserPresence>> = flow {
        val path = COLLECTION_PRESENCE
        emitAll(
            db.collection(COLLECTION_PRESENCE)
                .whereEqualTo("onlineStatusVisible", true)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserPresence::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.userId }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    emit(emptyMap())
                }
        )
    }

    fun observeUserPresence(targetUid: String, currentUserId: String): Flow<UserPresence?> = flow {
        if (targetUid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "$COLLECTION_PRESENCE/$targetUid"
        emitAll(
            db.collection(COLLECTION_PRESENCE).document(targetUid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserPresence::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch {
                    // Expected permission denied when target user disabled onlineStatusVisible
                    emit(null)
                }
        )
    }

    suspend fun updateOwnPresence(online: Boolean, onlineStatusVisible: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "$COLLECTION_PRESENCE/$uid"
        return try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "online" to (online && onlineStatusVisible),
                "onlineStatusVisible" to onlineStatusVisible,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_PRESENCE).document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeTotalUnreadChatCount(currentUserId: String): Flow<Int> =
        observeConversations(currentUserId).map { list ->
            list.sumOf { conv ->
                if (conv.status == ConversationStatus.ACTIVE.code) conv.unreadCountFor(currentUserId)
                else if (conv.status == ConversationStatus.PENDING_REQUEST.code && conv.initiatedBy != currentUserId) 1
                else 0
            }
        }

    fun observeLatestMessages(
        conversationId: String,
        currentUserId: String,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): Flow<List<ChatMessage>> = flow {
        require(conversationId.isNotBlank()) { "conversationId must not be blank" }
        val path = "$COLLECTION_CONVERSATIONS/$conversationId/$SUBCOLLECTION_MESSAGES"
        emitAll(
            db.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .collection(SUBCOLLECTION_MESSAGES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).reversed()
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    suspend fun loadOlderMessages(
        conversationId: String,
        beforeTimestamp: Timestamp,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): Result<List<ChatMessage>> {
        val path = "$COLLECTION_CONVERSATIONS/$conversationId/$SUBCOLLECTION_MESSAGES"
        return try {
            requireUserId()
            val snap = db.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .collection(SUBCOLLECTION_MESSAGES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .whereLessThan("createdAt", beforeTimestamp)
                .limit(pageSize)
                .get()
                .await()
            val older = snap.toObjects(
                ChatMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).reversed()
            Result.success(older)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeContactSharingRequests(
        conversationId: String,
        currentUserId: String
    ): Flow<List<ContactSharingRequest>> = flow {
        val path = COLLECTION_CONTACT_SHARING
        emitAll(
            db.collection(COLLECTION_CONTACT_SHARING)
                .whereArrayContains("participants", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ContactSharingRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { it.conversationId == conversationId }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    emit(emptyList())
                }
        )
    }

    suspend fun fetchMemberPublicProfile(targetUid: String): Result<PublicProfile?> {
        val path = "${SFriendRepository.COLLECTION_PROFILES}/$targetUid"
        return try {
            requireUserId()
            val profileSnap = db.collection(SFriendRepository.COLLECTION_PROFILES)
                .document(targetUid)
                .get()
                .await()
            if (profileSnap.exists()) {
                return Result.success(
                    profileSnap.toObject(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            }
            val userSnap = db.collection(SFriendRepository.COLLECTION_USERS)
                .document(targetUid)
                .get()
                .await()
            if (userSnap.exists()) {
                val userDoc = userSnap.toObject(
                    UserDirectoryProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                return Result.success(userDoc?.toPublicProfile())
            }
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Searches active discoverable Maharashtra members by S Friend Group ID (SFG10482 or SFG-MH-...),
     * strictly obeying privacy rules (never searches by mobile number).
     */
    suspend fun findMemberBySfgId(rawQuery: String): Result<PublicProfile?> {
        val path = SFriendRepository.COLLECTION_PROFILES
        return try {
            val currentUid = requireUserId()
            val normalized = AppConstants.normalizeSfgIdQuery(rawQuery)
            require(AppConstants.isValidSfgIdQuery(normalized)) {
                "Enter a valid S Friend Group ID (e.g. SFG10482 or SFG-MH-XXXXXXXX)."
            }

            val blockedSet = runCatching {
                db.collection(SFriendRepository.COLLECTION_USERS)
                    .document(currentUid)
                    .collection(SFriendRepository.SUBCOLLECTION_BLOCKS)
                    .get()
                    .await()
                    .documents
                    .map { it.id }
                    .toSet()
            }.getOrDefault(emptySet())

            val candidates = db.collection(SFriendRepository.COLLECTION_PROFILES)
                .whereEqualTo("state", AppConstants.TARGET_STATE)
                .whereEqualTo("accountActive", true)
                .whereEqualTo("locationDiscoveryEnabled", true)
                .limit(200)
                .get()
                .await()
                .toObjects(
                    PublicProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )

            val match = candidates.firstOrNull { p ->
                val pUid = p.userId.ifBlank { p.id }
                if (pUid == currentUid || pUid in blockedSet) return@firstOrNull false
                val effectiveDisplayId = p.displayUserId.ifBlank { AppConstants.generateDisplayUserId(pUid) }
                val effectiveInternalId = p.internalUserId.ifBlank { AppConstants.generateInternalUserId(pUid) }
                effectiveDisplayId.equals(normalized, ignoreCase = true) ||
                    effectiveInternalId.equals(normalized, ignoreCase = true)
            }
            Result.success(match)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Opens an existing conversation or creates a new one using deterministic UID pair ID.
     * - If users have an accepted friend request OR mutual dating match -> status = ACTIVE.
     * - Otherwise -> status = PENDING_REQUEST (recipient can accept or decline).
     * - Strictly blocked if either user has blocked the other.
     */
    suspend fun openOrCreateConversation(
        currentProfile: PublicProfile,
        targetProfile: PublicProfile
    ): Result<Conversation> {
        val currentUid = auth.currentUser?.uid
        val targetUid = targetProfile.userId.ifBlank { targetProfile.id }
        val cid = if (!currentUid.isNullOrBlank() && targetUid.isNotBlank() && currentUid != targetUid) {
            ChatSecurityHelper.canonicalConversationId(currentUid, targetUid)
        } else {
            ""
        }
        val path = "$COLLECTION_CONVERSATIONS/$cid"
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != uid) { "Invalid member selected." }

            val convRef = db.collection(COLLECTION_CONVERSATIONS).document(cid)
            val existingSnap = runCatching { convRef.get().await() }.getOrNull()
            if (existingSnap != null && existingSnap.exists()) {
                val existing = existingSnap.toObject(
                    Conversation::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    // Unhide if user had previously deleted it from inbox
                    val settingsId = ChatSecurityHelper.userChatSettingsId(uid, cid)
                    runCatching {
                        db.collection(COLLECTION_USER_CHAT_SETTINGS).document(settingsId)
                            .set(
                                mapOf<String, Any>(
                                    "userId" to uid,
                                    "conversationId" to cid,
                                    "muted" to false,
                                    "hiddenFromInbox" to false,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                    return Result.success(existing)
                }
            }

            // Determine whether friendship or dating match already exists
            val isFriend = hasAcceptedFriendRequest(uid, targetUid)
            val isMatched = hasMutualMatch(cid)
            val initialStatus = if (isFriend || isMatched) {
                ConversationStatus.ACTIVE.code
            } else {
                ConversationStatus.PENDING_REQUEST.code
            }

            val participants = ChatSecurityHelper.sortedParticipants(uid, targetUid)
            val myDisplayId = currentProfile.displayUserId.ifBlank { AppConstants.generateDisplayUserId(uid) }
            val otherDisplayId = targetProfile.displayUserId.ifBlank { AppConstants.generateDisplayUserId(targetUid) }
            val preview = if (initialStatus == ConversationStatus.ACTIVE.code) {
                "Say Namaskar!"
            } else {
                "New conversation request"
            }

            val convPayload = mapOf<String, Any>(
                "conversationId" to cid,
                "participants" to participants,
                "participantNames" to mapOf(
                    uid to currentProfile.displayName.take(40),
                    targetUid to targetProfile.displayName.take(40)
                ),
                "participantAges" to mapOf(
                    uid to currentProfile.age,
                    targetUid to targetProfile.age
                ),
                "participantCities" to mapOf(
                    uid to currentProfile.cityOrVillage.ifBlank { currentProfile.district }.take(60),
                    targetUid to targetProfile.cityOrVillage.ifBlank { targetProfile.district }.take(60)
                ),
                "participantPhotoUris" to mapOf(
                    uid to (if (currentProfile.photoVisible) currentProfile.photoUri.orEmpty() else ""),
                    targetUid to (if (targetProfile.photoVisible) targetProfile.photoUri.orEmpty() else "")
                ),
                "participantDisplayIds" to mapOf(
                    uid to myDisplayId,
                    targetUid to otherDisplayId
                ),
                "status" to initialStatus,
                "initiatedBy" to uid,
                "lastMessagePreview" to preview,
                "lastMessageType" to "NONE",
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to mapOf(uid to 0L, targetUid to (if (initialStatus == ConversationStatus.PENDING_REQUEST.code) 1L else 0L)),
                "typingUsers" to mapOf(uid to false, targetUid to false),
                "reportedForReview" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            convRef.set(convPayload).await()

            if (initialStatus == ConversationStatus.PENDING_REQUEST.code) {
                sendPrivacySafeNotification(
                    recipientUid = targetUid,
                    senderUid = uid,
                    conversationId = cid,
                    title = "Chat request from ${currentProfile.displayName.take(36)}",
                    body = "${currentProfile.displayName.take(36)} wants to start a private conversation with you.",
                    category = "CHAT"
                )
            }

            val created = convRef.get().await().toObject(
                Conversation::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: Conversation(
                id = cid,
                conversationId = cid,
                participants = participants,
                status = initialStatus,
                initiatedBy = uid
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, path)
            val friendly = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                IllegalStateException("Unable to start conversation. This member may have restricted or blocked messaging.", e)
            } else {
                e
            }
            Result.failure(friendly)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptConversationRequest(
        conversationId: String,
        currentProfile: PublicProfile,
        requesterUid: String
    ): Result<Unit> {
        val path = "$COLLECTION_CONVERSATIONS/$conversationId"
        return try {
            val uid = requireUserId()
            db.collection(COLLECTION_CONVERSATIONS).document(conversationId)
                .update(
                    mapOf(
                        "status" to ConversationStatus.ACTIVE.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (requesterUid.isNotBlank() && requesterUid != uid) {
                sendPrivacySafeNotification(
                    recipientUid = requesterUid,
                    senderUid = uid,
                    conversationId = conversationId,
                    title = "${currentProfile.displayName.take(36)} accepted your chat request",
                    body = "You can now exchange private messages securely.",
                    category = "CHAT"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun declineConversationRequest(conversationId: String): Result<Unit> {
        val path = "$COLLECTION_CONVERSATIONS/$conversationId"
        return try {
            requireUserId()
            db.collection(COLLECTION_CONVERSATIONS).document(conversationId)
                .update(
                    mapOf(
                        "status" to ConversationStatus.DECLINED.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendTextOrEmojiMessage(
        conversation: Conversation,
        currentProfile: PublicProfile,
        receiverUid: String,
        rawText: String,
        clientMessageId: String
    ): Result<Unit> {
        val cid = conversation.conversationId.ifBlank { conversation.id }
        val path = "$COLLECTION_CONVERSATIONS/$cid/$SUBCOLLECTION_MESSAGES"
        return try {
            val uid = requireUserId()
            val cleanText = ChatSecurityHelper.sanitizeMessageText(rawText)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }

            val msgType = if (ChatSecurityHelper.isEmojiOnlyMessage(cleanText)) {
                MessageType.EMOJI
            } else {
                MessageType.TEXT
            }
            val safePreview = ChatSecurityHelper.buildSafePreview(cleanText, isImage = false)
            val msgRef = db.collection(COLLECTION_CONVERSATIONS)
                .document(cid)
                .collection(SUBCOLLECTION_MESSAGES)
                .document(clientMessageId.take(64).ifBlank { UUID.randomUUID().toString().replace("-", "") })
            val msgId = msgRef.id

            val msgPayload = mapOf<String, Any>(
                "messageId" to msgId,
                "conversationId" to cid,
                "senderId" to uid,
                "receiverId" to receiverUid,
                "type" to msgType.code,
                "text" to cleanText,
                "status" to DeliveryStatus.SENT.code,
                "deletedBySender" to false,
                "clientMessageId" to clientMessageId.take(64),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val updatedUnread = conversation.unreadCounts.toMutableMap().apply {
                this[uid] = 0L
                this[receiverUid] = (this[receiverUid] ?: 0L) + 1L
            }
            val updatedTyping = conversation.typingUsers.toMutableMap().apply {
                this[uid] = false
            }

            val convUpdate = mapOf<String, Any>(
                "lastMessagePreview" to safePreview,
                "lastMessageType" to msgType.code,
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to updatedUnread,
                "typingUsers" to updatedTyping,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(db.collection(COLLECTION_CONVERSATIONS).document(cid), convUpdate)
            batch.commit().await()

            sendPrivacySafeNotification(
                recipientUid = receiverUid,
                senderUid = uid,
                conversationId = cid,
                title = "New message from ${currentProfile.displayName.take(36)}",
                body = "You have a new private message.",
                category = "CHAT"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Validates, compresses, uploads an image to Firebase Storage (chat_media/{cid}/{mid}.jpg),
     * and commits the IMAGE ChatMessage + conversation summary atomically.
     */
    suspend fun uploadAndSendImageMessage(
        context: Context,
        conversation: Conversation,
        currentProfile: PublicProfile,
        receiverUid: String,
        imageUri: Uri,
        caption: String,
        clientMessageId: String
    ): Result<Unit> {
        val cid = conversation.conversationId.ifBlank { conversation.id }
        val path = "$COLLECTION_CONVERSATIONS/$cid/$SUBCOLLECTION_MESSAGES"
        return try {
            val uid = requireUserId()
            val prepared = prepareCompressedImage(context, imageUri)
                .getOrElse { return Result.failure(it) }

            val msgId = clientMessageId.take(64).ifBlank { UUID.randomUUID().toString().replace("-", "") }
            val storageRef = storage.reference
                .child("chat_media")
                .child(cid)
                .child("$msgId.jpg")

            val metadata = StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .build()
            storageRef.putBytes(prepared.bytes, metadata).await()
            val downloadUrl = storageRef.downloadUrl.await().toString()

            val cleanCaption = ChatSecurityHelper.sanitizeMessageText(caption).take(400)
            val safePreview = ChatSecurityHelper.buildSafePreview(cleanCaption, isImage = true)

            val msgRef = db.collection(COLLECTION_CONVERSATIONS)
                .document(cid)
                .collection(SUBCOLLECTION_MESSAGES)
                .document(msgId)

            val msgPayload = mapOf<String, Any>(
                "messageId" to msgId,
                "conversationId" to cid,
                "senderId" to uid,
                "receiverId" to receiverUid,
                "type" to MessageType.IMAGE.code,
                "text" to cleanCaption,
                "mediaUrl" to downloadUrl,
                "mediaMimeType" to "image/jpeg",
                "mediaSizeBytes" to prepared.bytes.size.toLong(),
                "status" to DeliveryStatus.SENT.code,
                "deletedBySender" to false,
                "clientMessageId" to clientMessageId.take(64),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val updatedUnread = conversation.unreadCounts.toMutableMap().apply {
                this[uid] = 0L
                this[receiverUid] = (this[receiverUid] ?: 0L) + 1L
            }

            val convUpdate = mapOf<String, Any>(
                "lastMessagePreview" to safePreview,
                "lastMessageType" to MessageType.IMAGE.code,
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to updatedUnread,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(db.collection(COLLECTION_CONVERSATIONS).document(cid), convUpdate)
            batch.commit().await()

            sendPrivacySafeNotification(
                recipientUid = receiverUid,
                senderUid = uid,
                conversationId = cid,
                title = "Photo from ${currentProfile.displayName.take(36)}",
                body = "Sent you a private photo.",
                category = "CHAT"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationMessagesRead(
        conversation: Conversation,
        messages: List<ChatMessage>
    ): Result<Unit> {
        val cid = conversation.conversationId.ifBlank { conversation.id }
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (conversation.status != ConversationStatus.ACTIVE.code) return Result.success(Unit)
        val unreadIncoming = messages.filter {
            it.receiverId == uid && it.status != DeliveryStatus.READ.code
        }
        val needsUnreadReset = conversation.unreadCountFor(uid) > 0
        if (unreadIncoming.isEmpty() && !needsUnreadReset) return Result.success(Unit)

        return try {
            val batch = db.batch()
            for (msg in unreadIncoming.take(40)) {
                val docId = msg.messageId.ifBlank { msg.id }
                if (docId.isBlank()) continue
                val ref = db.collection(COLLECTION_CONVERSATIONS)
                    .document(cid)
                    .collection(SUBCOLLECTION_MESSAGES)
                    .document(docId)
                val updateMap = buildMap<String, Any> {
                    put("status", DeliveryStatus.READ.code)
                    if (msg.deliveredAt == null) {
                        put("deliveredAt", FieldValue.serverTimestamp())
                    }
                    put("readAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(ref, updateMap)
            }
            if (needsUnreadReset) {
                val updatedUnread = conversation.unreadCounts.toMutableMap().apply {
                    this[uid] = 0L
                }
                batch.update(
                    db.collection(COLLECTION_CONVERSATIONS).document(cid),
                    mapOf(
                        "unreadCounts" to updatedUnread,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Non-fatal if conversation was blocked or disconnected mid-read
            Result.failure(e)
        }
    }

    suspend fun setTypingState(
        conversation: Conversation,
        isTyping: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (conversation.status != ConversationStatus.ACTIVE.code) return Result.success(Unit)
        if ((conversation.typingUsers[uid] == true) == isTyping) return Result.success(Unit)
        val cid = conversation.conversationId.ifBlank { conversation.id }
        return try {
            val updatedTyping = conversation.typingUsers.toMutableMap().apply {
                this[uid] = isTyping
            }
            db.collection(COLLECTION_CONVERSATIONS).document(cid)
                .update(
                    mapOf(
                        "typingUsers" to updatedTyping,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteOwnMessage(conversationId: String, messageId: String): Result<Unit> {
        val path = "$COLLECTION_CONVERSATIONS/$conversationId/$SUBCOLLECTION_MESSAGES/$messageId"
        return try {
            requireUserId()
            db.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .collection(SUBCOLLECTION_MESSAGES)
                .document(messageId)
                .update(
                    mapOf(
                        "deletedBySender" to true,
                        "text" to "",
                        "mediaUrl" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserChatSettings(
        conversationId: String,
        currentSettings: UserChatSettings?,
        muted: Boolean? = null,
        hiddenFromInbox: Boolean? = null,
        clearHistoryNow: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val settingsId = if (!uid.isNullOrBlank()) ChatSecurityHelper.userChatSettingsId(uid, conversationId) else ""
        val path = "$COLLECTION_USER_CHAT_SETTINGS/$settingsId"
        return try {
            val currentUid = requireUserId()
            val payload = buildMap<String, Any> {
                put("userId", currentUid)
                put("conversationId", conversationId)
                put("muted", muted ?: currentSettings?.muted ?: false)
                put("hiddenFromInbox", hiddenFromInbox ?: currentSettings?.hiddenFromInbox ?: false)
                if (clearHistoryNow) {
                    put("clearedBefore", FieldValue.serverTimestamp())
                } else if (currentSettings?.clearedBefore != null) {
                    put("clearedBefore", currentSettings.clearedBefore)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_USER_CHAT_SETTINGS).document(settingsId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun requestContactSharing(
        conversationId: String,
        currentProfile: PublicProfile,
        recipientUid: String,
        field: ContactShareField,
        requesterSharedContact: String
    ): Result<Unit> {
        val path = COLLECTION_CONTACT_SHARING
        return try {
            val uid = requireUserId()
            require(currentProfile.premiumActive) {
                "Premium Membership is required to send a contact-sharing request."
            }
            val cleanContact = requesterSharedContact.trim().take(120)
            require(cleanContact.isNotEmpty()) {
                "Please enter the contact detail you consent to share."
            }
            val reqRef = db.collection(COLLECTION_CONTACT_SHARING).document()
            val reqId = reqRef.id
            val payload = mapOf<String, Any>(
                "requestId" to reqId,
                "conversationId" to conversationId,
                "requesterUid" to uid,
                "recipientUid" to recipientUid,
                "participants" to ChatSecurityHelper.sortedParticipants(uid, recipientUid),
                "requestedField" to field.code,
                "status" to ContactShareStatus.PENDING.code,
                "requesterApproved" to true,
                "recipientApproved" to false,
                "requesterSharedContact" to cleanContact,
                "recipientSharedContact" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            reqRef.set(payload).await()

            sendPrivacySafeNotification(
                recipientUid = recipientUid,
                senderUid = uid,
                conversationId = conversationId,
                title = "Contact sharing request from ${currentProfile.displayName.take(32)}",
                body = "Open chat to approve or decline. Nothing is shared without your explicit consent.",
                category = "PREMIUM"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveContactSharing(
        request: ContactSharingRequest,
        approverDisplayName: String,
        recipientSharedContact: String
    ): Result<Unit> {
        val reqId = request.requestId.ifBlank { request.id }
        val path = "$COLLECTION_CONTACT_SHARING/$reqId"
        return try {
            val uid = requireUserId()
            val cleanContact = recipientSharedContact.trim().take(120)
            require(cleanContact.isNotEmpty()) {
                "Enter your contact detail to complete mutual sharing."
            }
            db.collection(COLLECTION_CONTACT_SHARING).document(reqId)
                .update(
                    mapOf(
                        "status" to ContactShareStatus.APPROVED.code,
                        "recipientApproved" to true,
                        "recipientSharedContact" to cleanContact,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            sendPrivacySafeNotification(
                recipientUid = request.requesterUid,
                senderUid = uid,
                conversationId = request.conversationId,
                title = "${approverDisplayName.take(32)} approved contact sharing",
                body = "Mutual contact sharing is now active inside your private chat.",
                category = "PREMIUM"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun declineContactSharing(requestId: String): Result<Unit> {
        val path = "$COLLECTION_CONTACT_SHARING/$requestId"
        return try {
            requireUserId()
            db.collection(COLLECTION_CONTACT_SHARING).document(requestId)
                .update(
                    mapOf(
                        "status" to ContactShareStatus.DECLINED.code,
                        "recipientApproved" to false,
                        "recipientSharedContact" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeContactSharing(requestId: String): Result<Unit> {
        val path = "$COLLECTION_CONTACT_SHARING/$requestId"
        return try {
            requireUserId()
            db.collection(COLLECTION_CONTACT_SHARING).document(requestId)
                .update(
                    mapOf(
                        "status" to ContactShareStatus.REVOKED.code,
                        "requesterSharedContact" to "",
                        "recipientSharedContact" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically flags conversation.reportedForReview = true (enabling authorized Admin safety review)
     * and inserts a UserReport document in /reports.
     */
    suspend fun reportConversationOrMessage(
        conversationId: String,
        reportedUid: String,
        reportedDisplayName: String,
        reason: ReportReason,
        details: String,
        reportedMessage: ChatMessage? = null
    ): Result<Unit> {
        val path = SFriendRepository.COLLECTION_REPORTS
        return try {
            val uid = requireUserId()
            val convRef = db.collection(COLLECTION_CONVERSATIONS).document(conversationId)
            val reportRef = db.collection(SFriendRepository.COLLECTION_REPORTS).document()

            val reportPayload = buildMap<String, Any> {
                put("reporterUid", uid)
                put("reportedUid", reportedUid)
                put("reportedDisplayName", reportedDisplayName.take(40).ifBlank { "Member" })
                put("reason", reason.code)
                put("details", details.trim().take(400))
                put("status", "OPEN")
                put("conversationId", conversationId)
                if (reportedMessage != null) {
                    put("reportedMessageId", reportedMessage.messageId.ifBlank { reportedMessage.id })
                    put("reportedMessageSnippet", reportedMessage.text.take(300))
                    if (reportedMessage.mediaUrl.isNotBlank()) {
                        put("reportedMediaUrl", reportedMessage.mediaUrl.take(1000))
                    }
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.update(
                convRef,
                mapOf(
                    "reportedForReview" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(reportRef, reportPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUserFromChat(
        blockedUid: String,
        blockedDisplayName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/blocks/$blockedUid"
        return try {
            val currentUid = requireUserId()
            require(blockedUid.isNotBlank() && blockedUid != currentUid) { "Invalid member." }
            db.collection(SFriendRepository.COLLECTION_USERS)
                .document(currentUid)
                .collection(SFriendRepository.SUBCOLLECTION_BLOCKS)
                .document(blockedUid)
                .set(
                    mapOf<String, Any>(
                        "blockerUid" to currentUid,
                        "blockedUid" to blockedUid,
                        "blockedDisplayName" to blockedDisplayName.take(40).ifBlank { "Member" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun hasAcceptedFriendRequest(uidA: String, uidB: String): Boolean {
        val id1 = "${uidA}__${uidB}"
        val id2 = "${uidB}__${uidA}"
        val s1 = runCatching {
            db.collection(DiscoverRepository.COLLECTION_FRIEND_REQUESTS).document(id1).get().await()
        }.getOrNull()
        if (s1?.getString("status") == "ACCEPTED") return true
        val s2 = runCatching {
            db.collection(DiscoverRepository.COLLECTION_FRIEND_REQUESTS).document(id2).get().await()
        }.getOrNull()
        return s2?.getString("status") == "ACCEPTED"
    }

    private suspend fun hasMutualMatch(canonicalId: String): Boolean {
        val snap = runCatching {
            db.collection(COLLECTION_MATCHES).document(canonicalId).get().await()
        }.getOrNull()
        return snap?.getString("status") == "MATCHED"
    }

    private suspend fun sendPrivacySafeNotification(
        recipientUid: String,
        senderUid: String,
        conversationId: String,
        title: String,
        body: String,
        category: String
    ) {
        if (recipientUid.isBlank() || recipientUid == senderUid) return
        val safeTitle = ChatSecurityHelper.redactMobileNumbers(title).take(120)
        val safeBody = ChatSecurityHelper.redactMobileNumbers(body).take(400)
        runCatching {
            db.collection(SFriendRepository.COLLECTION_USERS)
                .document(recipientUid)
                .collection(SFriendRepository.SUBCOLLECTION_NOTIFICATIONS)
                .document()
                .set(
                    mapOf<String, Any>(
                        "userId" to recipientUid,
                        "senderUid" to senderUid,
                        "conversationId" to conversationId,
                        "title" to safeTitle,
                        "body" to safeBody,
                        "category" to category,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    private data class CompressedImagePayload(val bytes: ByteArray)

    private suspend fun prepareCompressedImage(
        context: Context,
        uri: Uri
    ): Result<CompressedImagePayload> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "image/jpeg"
            var rawSize = 0L
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) rawSize = cursor.getLong(idx)
                }
            }
            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))

            val checkSize = if (rawSize > 0L) rawSize else rawBytes.size.toLong()
            val validationError = ChatSecurityHelper.validateImageAttachment(mimeType, checkSize)
            if (validationError != null) {
                return@withContext Result.failure(IllegalArgumentException(validationError))
            }

            // Decode and downscale to max 1280px & JPEG quality 80 for fast mobile delivery
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > 1280) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@withContext Result.failure(IllegalArgumentException("Unsupported image format."))

            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            bitmap.recycle()
            val compressed = baos.toByteArray()
            if (compressed.size > ChatSecurityHelper.MAX_IMAGE_SIZE_BYTES) {
                return@withContext Result.failure(IllegalArgumentException("Compressed image still exceeds 5 MB limit."))
            }
            Result.success(CompressedImagePayload(compressed))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun logFlowErrorIfAuthenticated(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        const val COLLECTION_CONVERSATIONS = "conversations"
        const val SUBCOLLECTION_MESSAGES = "messages"
        const val COLLECTION_MATCHES = "matches"
        const val COLLECTION_USER_CHAT_SETTINGS = "user_chat_settings"
        const val COLLECTION_PRESENCE = "presence"
        const val COLLECTION_CONTACT_SHARING = "contact_sharing_requests"
        const val DEFAULT_PAGE_SIZE = 30L
    }
}
