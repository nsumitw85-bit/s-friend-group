package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.R
import com.example.core.config.AppConstants
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.CounterProposalInput
import com.example.data.model.DateInvitation
import com.example.data.model.DateInvitationInput
import com.example.data.model.DateInvitationStatus
import com.example.data.model.DatingMatch
import com.example.data.model.DatingPass
import com.example.data.model.DatingProfile
import com.example.data.model.DatingProfileFormInput
import com.example.data.model.DatingRequest
import com.example.data.model.LikeOutcome
import com.example.data.model.ProfileLike
import com.example.data.model.ProfileVerificationRequest
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.UserBlock
import com.example.data.model.VerificationStatus
import com.example.domain.ChatSecurityHelper
import com.example.domain.DatingActionRateLimiter
import com.example.domain.DatingFilterAndValidationEngine
import com.example.domain.DatingValidationResult
import com.example.domain.RateLimitDecision
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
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
import kotlin.math.abs

/**
 * Phase 5 Dating, Matching, Date Invitation & Selfie Verification repository for S Friend Group.
 * Reuses `profile_likes`, `matches`, `users/{uid}/blocks`, `users/{uid}/notifications`, and `reports`
 * while adding `dating_profiles`, `dating_passes`, `dating_requests`, `dating_invitations`,
 * and `profile_verification_requests`. Never reveals mobile numbers or exact GPS coordinates.
 */
class DatingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val rateLimiter = DatingActionRateLimiter()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in to access Dating.")

    fun observeOwnDatingProfile(userId: String): Flow<DatingProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "$COLLECTION_DATING_PROFILES/$userId"
        emitAll(
            db.collection(COLLECTION_DATING_PROFILES).document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            DatingProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeDiscoverDatingProfiles(currentUserId: String): Flow<List<DatingProfile>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_DATING_PROFILES
        emitAll(
            db.collection(COLLECTION_DATING_PROFILES)
                .whereEqualTo("datingActive", true)
                .whereEqualTo("state", AppConstants.TARGET_STATE)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DatingProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observePremiumUserIds(currentUserId: String): Flow<Set<String>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        emitAll(
            db.collection("profiles")
                .whereEqualTo("premiumActive", true)
                .limit(200)
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { emit(emptySet()) }
        )
    }

    fun observeOutgoingLikes(currentUserId: String): Flow<List<ProfileLike>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_PROFILE_LIKES
        emitAll(
            db.collection(COLLECTION_PROFILE_LIKES)
                .whereEqualTo("likerUid", currentUserId)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ProfileLike::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeIncomingLikes(currentUserId: String): Flow<List<ProfileLike>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_PROFILE_LIKES
        emitAll(
            db.collection(COLLECTION_PROFILE_LIKES)
                .whereEqualTo("targetUid", currentUserId)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ProfileLike::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeOwnPasses(currentUserId: String): Flow<List<DatingPass>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_DATING_PASSES
        emitAll(
            db.collection(COLLECTION_DATING_PASSES)
                .whereEqualTo("userId", currentUserId)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DatingPass::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeMatches(currentUserId: String): Flow<List<DatingMatch>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_MATCHES
        emitAll(
            db.collection(COLLECTION_MATCHES)
                .whereArrayContains("participants", currentUserId)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DatingMatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeDatingRequests(currentUserId: String): Flow<List<DatingRequest>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_DATING_REQUESTS
        emitAll(
            db.collection(COLLECTION_DATING_REQUESTS)
                .whereArrayContains("participants", currentUserId)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DatingRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeDateInvitations(currentUserId: String): Flow<List<DateInvitation>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_DATING_INVITATIONS
        emitAll(
            db.collection(COLLECTION_DATING_INVITATIONS)
                .whereArrayContains("participants", currentUserId)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DateInvitation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeOwnVerificationRequests(currentUserId: String): Flow<List<ProfileVerificationRequest>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_VERIFICATION_REQUESTS
        emitAll(
            db.collection(COLLECTION_VERIFICATION_REQUESTS)
                .whereEqualTo("userId", currentUserId)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ProfileVerificationRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeBlockedUsers(currentUserId: String): Flow<List<UserBlock>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = "users/$currentUserId/blocks"
        emitAll(
            db.collection(SFriendRepository.COLLECTION_USERS)
                .document(currentUserId)
                .collection(SFriendRepository.SUBCOLLECTION_BLOCKS)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserBlock::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    suspend fun saveDatingProfile(
        input: DatingProfileFormInput,
        baseProfile: PublicProfile?,
        localPhotoUri: Uri? = null,
        context: Context? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_DATING_PROFILES/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            when (val validation = DatingFilterAndValidationEngine.validateDatingProfileInput(input)) {
                is DatingValidationResult.Invalid -> return Result.failure(IllegalArgumentException(validation.message))
                DatingValidationResult.Valid -> Unit
            }

            val uploadedUrl = if (localPhotoUri != null && context != null) {
                uploadCompressedJpeg(
                    context = context,
                    uri = localPhotoUri,
                    storagePath = "dating_photos/$currentUid/${UUID.randomUUID()}.jpg"
                )
            } else {
                input.profilePhotoUrl?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }
            }

            val cleanDistrict = input.district.trim().take(50)
            val cleanCity = input.city.trim().take(60)
            val districtApprox = baseProfile?.let { MaharashtraGeoHelper.resolveProfileApproxPoint(it) }
                ?: MaharashtraGeoHelper.districtCenter(cleanDistrict)
            val docRef = db.collection(COLLECTION_DATING_PROFILES).document(currentUid)
            val exists = runCatching { docRef.get().await().exists() }.getOrDefault(false)

            val cleanInterests = input.interests
                .map { it.trim().take(32) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(DatingFilterAndValidationEngine.MAX_INTERESTS)

            if (exists) {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", input.displayName.trim().take(40))
                    put("age", input.age.toLong())
                    put("gender", input.gender.code)
                    put("city", cleanCity)
                    put("district", cleanDistrict)
                    put("bio", input.bio.trim().take(400))
                    put("occupation", input.occupation.trim().take(80))
                    put("interests", cleanInterests)
                    put("relationshipPreference", input.relationshipPreference.code)
                    put("preferredGender", input.preferredGender.code)
                    put("minimumAge", input.minimumAge.toLong())
                    put("maximumAge", input.maximumAge.toLong())
                    put("maximumDistance", input.maximumDistanceKm.toLong())
                    if (uploadedUrl != null) {
                        put("profilePhotoUrl", uploadedUrl)
                    }
                    put("photoVisible", input.photoVisible)
                    if (districtApprox != null) {
                        put("approxLat", districtApprox.lat)
                        put("approxLng", districtApprox.lng)
                    }
                    put("datingActive", input.datingActive)
                    put("discoveryEnabled", input.discoveryEnabled)
                    put("allowDatingRequests", input.allowDatingRequests)
                    put("showIncomingLikesConsent", input.showIncomingLikesConsent)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val displayUserId = baseProfile?.displayUserId?.takeIf { it.isNotBlank() }
                    ?: AppConstants.generateDisplayUserId(currentUid)
                val colorIndex = baseProfile?.avatarColorIndex ?: (abs(currentUid.hashCode()) % 8).toLong()
                val createPayload = buildMap<String, Any> {
                    put("userId", currentUid)
                    put("displayUserId", displayUserId)
                    put("displayName", input.displayName.trim().take(40))
                    put("age", input.age.toLong())
                    put("gender", input.gender.code)
                    put("city", cleanCity)
                    put("district", cleanDistrict)
                    put("state", AppConstants.TARGET_STATE)
                    put("bio", input.bio.trim().take(400))
                    put("occupation", input.occupation.trim().take(80))
                    put("interests", cleanInterests)
                    put("relationshipPreference", input.relationshipPreference.code)
                    put("preferredGender", input.preferredGender.code)
                    put("minimumAge", input.minimumAge.toLong())
                    put("maximumAge", input.maximumAge.toLong())
                    put("maximumDistance", input.maximumDistanceKm.toLong())
                    if (uploadedUrl != null) {
                        put("profilePhotoUrl", uploadedUrl)
                    }
                    put("photoVisible", input.photoVisible)
                    put("avatarColorIndex", colorIndex)
                    if (districtApprox != null) {
                        put("approxLat", districtApprox.lat)
                        put("approxLng", districtApprox.lng)
                    }
                    put("datingActive", input.datingActive)
                    put("discoveryEnabled", input.discoveryEnabled)
                    put("allowDatingRequests", input.allowDatingRequests)
                    put("showIncomingLikesConsent", input.showIncomingLikesConsent)
                    put("verified", false)
                    put("accountSuspended", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDatingSafetySettings(
        datingActive: Boolean? = null,
        discoveryEnabled: Boolean? = null,
        allowDatingRequests: Boolean? = null,
        showIncomingLikesConsent: Boolean? = null,
        datingNotificationsEnabled: Boolean? = null,
        allowIncomingLikesVisibility: Boolean? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_DATING_PROFILES/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val datingUpdate = buildMap<String, Any> {
                if (datingActive != null) put("datingActive", datingActive)
                if (discoveryEnabled != null) put("discoveryEnabled", discoveryEnabled)
                if (allowDatingRequests != null) put("allowDatingRequests", allowDatingRequests)
                if (showIncomingLikesConsent != null) put("showIncomingLikesConsent", showIncomingLikesConsent)
                if (isNotEmpty()) put("updatedAt", FieldValue.serverTimestamp())
            }
            val privateUpdate = buildMap<String, Any> {
                if (datingNotificationsEnabled != null) put("datingNotificationsEnabled", datingNotificationsEnabled)
                if (allowIncomingLikesVisibility != null) put("allowIncomingLikesVisibility", allowIncomingLikesVisibility)
                if (isNotEmpty()) put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            if (datingUpdate.isNotEmpty()) {
                val datingRef = db.collection(COLLECTION_DATING_PROFILES).document(currentUid)
                if (runCatching { datingRef.get().await().exists() }.getOrDefault(false)) {
                    batch.update(datingRef, datingUpdate)
                }
            }
            if (privateUpdate.isNotEmpty()) {
                val privateRef = db.collection(SFriendRepository.COLLECTION_PRIVATE_DATA).document(currentUid)
                if (runCatching { privateRef.get().await().exists() }.getOrDefault(false)) {
                    batch.update(privateRef, privateUpdate)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDatingProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_DATING_PROFILES/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            db.collection(COLLECTION_DATING_PROFILES).document(currentUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically records a like in `profile_likes/{uid}__{targetUid}` using a Firestore Transaction.
     * Prevents duplicate likes and race conditions. When a reciprocal like already exists,
     * atomically creates `matches/{canonicalPairId}` linked to the Phase 4 private chat conversation ID.
     */
    suspend fun likeDatingProfile(
        targetProfile: DatingProfile,
        ownProfile: DatingProfile
    ): Result<LikeOutcome> {
        val targetUid = targetProfile.userId.ifBlank { targetProfile.id }
        val path = "$COLLECTION_PROFILE_LIKES/${auth.currentUser?.uid}_$targetUid"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Invalid profile to like." }
            when (val decision = rateLimiter.checkAndRecord()) {
                is RateLimitDecision.Blocked -> return Result.failure(IllegalStateException(decision.reason))
                RateLimitDecision.Allowed -> Unit
            }

            val myLikeRef = db.collection(COLLECTION_PROFILE_LIKES).document("${currentUid}__${targetUid}")
            val reverseLikeRef = db.collection(COLLECTION_PROFILE_LIKES).document("${targetUid}__${currentUid}")
            val matchId = ChatSecurityHelper.canonicalConversationId(currentUid, targetUid)
            val matchRef = db.collection(COLLECTION_MATCHES).document(matchId)
            val participants = ChatSecurityHelper.sortedParticipants(currentUid, targetUid)

            val outcome = db.runTransaction { tx ->
                val myLikeSnap = tx.get(myLikeRef)
                val reverseLikeSnap = tx.get(reverseLikeRef)
                val existingMatchSnap = tx.get(matchRef)

                if (myLikeSnap.exists()) {
                    val alreadyMatched = existingMatchSnap.exists() &&
                        existingMatchSnap.getString("status") == "MATCHED"
                    return@runTransaction LikeOutcome(
                        matched = alreadyMatched,
                        match = if (alreadyMatched) existingMatchSnap.toObject(DatingMatch::class.java) else null,
                        alreadyLiked = true
                    )
                }

                tx.set(
                    myLikeRef,
                    mapOf<String, Any>(
                        "likerUid" to currentUid,
                        "targetUid" to targetUid,
                        "source" to "DATING",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (reverseLikeSnap.exists()) {
                    val namesMap = mapOf(
                        currentUid to ownProfile.displayName.take(40),
                        targetUid to targetProfile.displayName.take(40)
                    )
                    val photosMap = mapOf(
                        currentUid to (if (ownProfile.photoVisible) ownProfile.profilePhotoUrl.orEmpty() else ""),
                        targetUid to (if (targetProfile.photoVisible) targetProfile.profilePhotoUrl.orEmpty() else "")
                    )
                    val citiesMap = mapOf(
                        currentUid to ownProfile.city.ifBlank { ownProfile.district }.take(60),
                        targetUid to targetProfile.city.ifBlank { targetProfile.district }.take(60)
                    )
                    val agesMap = mapOf(
                        currentUid to ownProfile.age,
                        targetUid to targetProfile.age
                    )

                    val matchPayload = mapOf<String, Any>(
                        "matchId" to matchId,
                        "participants" to participants,
                        "status" to "MATCHED",
                        "conversationId" to matchId,
                        "participantNames" to namesMap,
                        "participantPhotos" to photosMap,
                        "participantCities" to citiesMap,
                        "participantAges" to agesMap,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    if (existingMatchSnap.exists()) {
                        tx.update(
                            matchRef,
                            mapOf(
                                "status" to "MATCHED",
                                "unmatchedByUid" to "",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.set(matchRef, matchPayload)
                    }

                    LikeOutcome(
                        matched = true,
                        match = DatingMatch(
                            id = matchId,
                            matchId = matchId,
                            participants = participants,
                            status = "MATCHED",
                            conversationId = matchId,
                            participantNames = namesMap,
                            participantPhotos = photosMap,
                            participantCities = citiesMap,
                            participantAges = agesMap
                        ),
                        alreadyLiked = false
                    )
                } else {
                    LikeOutcome(matched = false, match = null, alreadyLiked = false)
                }
            }.await()

            if (!outcome.alreadyLiked) {
                if (outcome.matched) {
                    sendDatingNotification(
                        recipientUid = targetUid,
                        senderUid = currentUid,
                        title = "New Mutual Match with ${ownProfile.displayName.take(32)}!",
                        body = "You both liked each other on S Friend Group Dating. Start a private chat or propose a safe public date."
                    )
                    sendDatingNotification(
                        recipientUid = currentUid,
                        senderUid = targetUid,
                        title = "It's a Match with ${targetProfile.displayName.take(32)}!",
                        body = "Mutual interest confirmed. Open Private Chat or send a public-venue Date Invitation."
                    )
                } else {
                    sendDatingNotification(
                        recipientUid = targetUid,
                        senderUid = currentUid,
                        title = "New Dating Profile Like",
                        body = "${ownProfile.displayName.take(32)} (${ownProfile.district}) liked your dating profile."
                    )
                }
            }

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unlikeProfile(targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_PROFILE_LIKES/${uid}__$targetUid"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank()) { "Target UID is required." }
            db.collection(COLLECTION_PROFILE_LIKES).document("${currentUid}__${targetUid}").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun passProfile(targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_DATING_PASSES/${uid}__$targetUid"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Invalid profile to pass." }
            db.collection(COLLECTION_DATING_PASSES)
                .document("${currentUid}__${targetUid}")
                .set(
                    mapOf<String, Any>(
                        "userId" to currentUid,
                        "targetUid" to targetUid,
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

    suspend fun clearPassedProfiles(): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = COLLECTION_DATING_PASSES
        return try {
            val currentUid = requireUserId()
            val snap = db.collection(COLLECTION_DATING_PASSES)
                .whereEqualTo("userId", currentUid)
                .limit(200)
                .get()
                .await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                for (doc in snap.documents) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDatingRequest(
        targetProfile: DatingProfile,
        ownProfile: DatingProfile,
        introMessage: String
    ): Result<Unit> {
        val targetUid = targetProfile.userId.ifBlank { targetProfile.id }
        val path = "$COLLECTION_DATING_REQUESTS/${auth.currentUser?.uid}__$targetUid"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Invalid recipient." }
            require(targetProfile.allowDatingRequests) {
                "This member is currently not accepting direct dating requests."
            }
            when (val validation = DatingFilterAndValidationEngine.validateDatingIntroMessage(introMessage)) {
                is DatingValidationResult.Invalid -> return Result.failure(IllegalArgumentException(validation.message))
                DatingValidationResult.Valid -> Unit
            }
            when (val decision = rateLimiter.checkAndRecord()) {
                is RateLimitDecision.Blocked -> return Result.failure(IllegalStateException(decision.reason))
                RateLimitDecision.Allowed -> Unit
            }

            val reqId = "${currentUid}__${targetUid}"
            val reqRef = db.collection(COLLECTION_DATING_REQUESTS).document(reqId)
            val existing = runCatching { reqRef.get().await() }.getOrNull()
            if (existing != null && existing.exists() && existing.getString("status") == "PENDING") {
                return Result.failure(IllegalStateException("You have already sent a pending dating request to this member."))
            }

            val payload = mapOf<String, Any>(
                "requestId" to reqId,
                "senderUid" to currentUid,
                "receiverUid" to targetUid,
                "participants" to ChatSecurityHelper.sortedParticipants(currentUid, targetUid),
                "senderDisplayName" to ownProfile.displayName.take(40),
                "receiverDisplayName" to targetProfile.displayName.take(40),
                "senderPhotoUrl" to (if (ownProfile.photoVisible) ownProfile.profilePhotoUrl.orEmpty().take(1000) else ""),
                "receiverPhotoUrl" to (if (targetProfile.photoVisible) targetProfile.profilePhotoUrl.orEmpty().take(1000) else ""),
                "senderCity" to ownProfile.city.ifBlank { ownProfile.district }.take(60),
                "receiverCity" to targetProfile.city.ifBlank { targetProfile.district }.take(60),
                "senderAge" to ownProfile.age,
                "receiverAge" to targetProfile.age,
                "introMessage" to introMessage.trim().take(240),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            reqRef.set(payload).await()

            sendDatingNotification(
                recipientUid = targetUid,
                senderUid = currentUid,
                title = "New Dating Request from ${ownProfile.displayName.take(32)}",
                body = "${ownProfile.displayName.take(32)} (${ownProfile.city.ifBlank { ownProfile.district }}) sent you a dating request."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToDatingRequest(
        request: DatingRequest,
        accept: Boolean,
        ownProfile: DatingProfile
    ): Result<DatingMatch?> {
        val reqId = request.requestId.ifBlank { request.id }
        val path = "$COLLECTION_DATING_REQUESTS/$reqId"
        return try {
            val currentUid = requireUserId()
            require(request.receiverUid == currentUid) { "Only the recipient can respond to this request." }

            val reqRef = db.collection(COLLECTION_DATING_REQUESTS).document(reqId)
            if (!accept) {
                reqRef.update(
                    mapOf(
                        "status" to "REJECTED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(null)
            }

            val senderUid = request.senderUid
            val matchId = ChatSecurityHelper.canonicalConversationId(currentUid, senderUid)
            val matchRef = db.collection(COLLECTION_MATCHES).document(matchId)
            val existingMatchSnap = runCatching { matchRef.get().await() }.getOrNull()
            val participants = ChatSecurityHelper.sortedParticipants(currentUid, senderUid)

            val namesMap = mapOf(
                currentUid to ownProfile.displayName.take(40),
                senderUid to request.senderDisplayName.ifBlank { "Member" }.take(40)
            )
            val photosMap = mapOf(
                currentUid to (if (ownProfile.photoVisible) ownProfile.profilePhotoUrl.orEmpty() else ""),
                senderUid to request.senderPhotoUrl
            )
            val citiesMap = mapOf(
                currentUid to ownProfile.city.ifBlank { ownProfile.district }.take(60),
                senderUid to request.senderCity
            )
            val agesMap = mapOf(
                currentUid to ownProfile.age,
                senderUid to request.senderAge
            )

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to "ACCEPTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (existingMatchSnap != null && existingMatchSnap.exists()) {
                batch.update(
                    matchRef,
                    mapOf(
                        "status" to "MATCHED",
                        "unmatchedByUid" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    matchRef,
                    mapOf<String, Any>(
                        "matchId" to matchId,
                        "participants" to participants,
                        "status" to "MATCHED",
                        "conversationId" to matchId,
                        "participantNames" to namesMap,
                        "participantPhotos" to photosMap,
                        "participantCities" to citiesMap,
                        "participantAges" to agesMap,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            sendDatingNotification(
                recipientUid = senderUid,
                senderUid = currentUid,
                title = "${ownProfile.displayName.take(32)} accepted your Dating Request!",
                body = "You are now matched. Start a private chat or propose a public-venue Date Invitation."
            )

            Result.success(
                DatingMatch(
                    id = matchId,
                    matchId = matchId,
                    participants = participants,
                    status = "MATCHED",
                    conversationId = matchId,
                    participantNames = namesMap,
                    participantPhotos = photosMap,
                    participantCities = citiesMap,
                    participantAges = agesMap
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelDatingRequest(requestId: String): Result<Unit> {
        val path = "$COLLECTION_DATING_REQUESTS/$requestId"
        return try {
            requireUserId()
            db.collection(COLLECTION_DATING_REQUESTS).document(requestId)
                .update(
                    mapOf(
                        "status" to "CANCELLED",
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

    suspend fun unmatchUser(match: DatingMatch): Result<Unit> {
        val matchId = match.matchId.ifBlank { match.id }
        val path = "$COLLECTION_MATCHES/$matchId"
        return try {
            val currentUid = requireUserId()
            db.collection(COLLECTION_MATCHES).document(matchId)
                .update(
                    mapOf(
                        "status" to "UNMATCHED",
                        "unmatchedByUid" to currentUid,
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

    suspend fun createDateInvitation(
        input: DateInvitationInput,
        ownDisplayName: String
    ): Result<Unit> {
        val invId = "inv_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "$COLLECTION_DATING_INVITATIONS/$invId"
        return try {
            val currentUid = requireUserId()
            val receiverUid = input.match.otherParticipantId(currentUid)
            require(receiverUid.isNotBlank() && receiverUid != currentUid) { "Invalid matched recipient." }
            when (val validation = DatingFilterAndValidationEngine.validateDateInvitationInput(input)) {
                is DatingValidationResult.Invalid -> return Result.failure(IllegalArgumentException(validation.message))
                DatingValidationResult.Valid -> Unit
            }
            when (val decision = rateLimiter.checkAndRecord()) {
                is RateLimitDecision.Blocked -> return Result.failure(IllegalStateException(decision.reason))
                RateLimitDecision.Allowed -> Unit
            }

            val canonicalMatchId = ChatSecurityHelper.canonicalConversationId(currentUid, receiverUid)
            val payload = mapOf<String, Any>(
                "invitationId" to invId,
                "matchId" to canonicalMatchId,
                "senderUid" to currentUid,
                "receiverUid" to receiverUid,
                "participants" to ChatSecurityHelper.sortedParticipants(currentUid, receiverUid),
                "senderDisplayName" to ownDisplayName.trim().ifBlank { "Member" }.take(40),
                "receiverDisplayName" to input.match.otherName(currentUid).take(40),
                "proposedDate" to input.proposedDate.trim(),
                "proposedTime" to input.proposedTime.trim().take(32),
                "venueCategory" to input.venueCategory.code,
                "meetingPlace" to input.meetingPlace.trim().take(120),
                "city" to input.city.trim().take(60),
                "district" to input.district.trim(),
                "message" to input.message.trim().take(300),
                "status" to DateInvitationStatus.PENDING.code,
                "safetyReminderAcknowledged" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_DATING_INVITATIONS).document(invId).set(payload).await()

            sendDatingNotification(
                recipientUid = receiverUid,
                senderUid = currentUid,
                title = "Date Invitation from ${ownDisplayName.take(32)}",
                body = "Proposed public venue: ${input.meetingPlace.trim().take(60)} on ${input.proposedDate.trim()} (${input.proposedTime.trim()}). Explicit consent required."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptDateInvitation(
        invitation: DateInvitation,
        ownDisplayName: String
    ): Result<Unit> {
        val invId = invitation.invitationId.ifBlank { invitation.id }
        val path = "$COLLECTION_DATING_INVITATIONS/$invId"
        return try {
            val currentUid = requireUserId()
            val otherUid = invitation.otherParticipantId(currentUid)
            val updateMap = if (invitation.status == DateInvitationStatus.COUNTER_PROPOSED.code) {
                mapOf<String, Any>(
                    "status" to DateInvitationStatus.ACCEPTED.code,
                    "proposedDate" to invitation.counterDate.ifBlank { invitation.proposedDate },
                    "proposedTime" to invitation.counterTime.ifBlank { invitation.proposedTime },
                    "meetingPlace" to invitation.counterPlace.ifBlank { invitation.meetingPlace },
                    "safetyReminderAcknowledged" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf<String, Any>(
                    "status" to DateInvitationStatus.ACCEPTED.code,
                    "safetyReminderAcknowledged" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection(COLLECTION_DATING_INVITATIONS).document(invId).update(updateMap).await()
            sendDatingNotification(
                recipientUid = otherUid,
                senderUid = currentUid,
                title = "Date Invitation Accepted!",
                body = "${ownDisplayName.take(32)} confirmed your public-venue date invitation. Please follow public safety guidelines."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectDateInvitation(
        invitation: DateInvitation,
        ownDisplayName: String
    ): Result<Unit> {
        val invId = invitation.invitationId.ifBlank { invitation.id }
        val path = "$COLLECTION_DATING_INVITATIONS/$invId"
        return try {
            val currentUid = requireUserId()
            val otherUid = invitation.otherParticipantId(currentUid)
            db.collection(COLLECTION_DATING_INVITATIONS).document(invId)
                .update(
                    mapOf(
                        "status" to DateInvitationStatus.REJECTED.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            sendDatingNotification(
                recipientUid = otherUid,
                senderUid = currentUid,
                title = "Date Invitation Declined",
                body = "${ownDisplayName.take(32)} declined the proposed date invitation."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun proposeAlternativeDate(
        invitation: DateInvitation,
        input: CounterProposalInput,
        ownDisplayName: String
    ): Result<Unit> {
        val invId = invitation.invitationId.ifBlank { invitation.id }
        val path = "$COLLECTION_DATING_INVITATIONS/$invId"
        return try {
            val currentUid = requireUserId()
            when (
                val validation = DatingFilterAndValidationEngine.validateCounterProposal(
                    date = input.counterDate,
                    time = input.counterTime,
                    place = input.counterPlace,
                    note = input.counterNote
                )
            ) {
                is DatingValidationResult.Invalid -> return Result.failure(IllegalArgumentException(validation.message))
                DatingValidationResult.Valid -> Unit
            }

            db.collection(COLLECTION_DATING_INVITATIONS).document(invId)
                .update(
                    mapOf(
                        "status" to DateInvitationStatus.COUNTER_PROPOSED.code,
                        "counterProposedByUid" to currentUid,
                        "counterDate" to input.counterDate.trim(),
                        "counterTime" to input.counterTime.trim().take(32),
                        "counterPlace" to input.counterPlace.trim().take(120),
                        "counterNote" to input.counterNote.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            val otherUid = invitation.otherParticipantId(currentUid)
            sendDatingNotification(
                recipientUid = otherUid,
                senderUid = currentUid,
                title = "Alternative Date Suggestion from ${ownDisplayName.take(32)}",
                body = "Suggested ${input.counterPlace.trim().take(60)} on ${input.counterDate.trim()} (${input.counterTime.trim()})."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelDateInvitation(
        invitation: DateInvitation,
        ownDisplayName: String
    ): Result<Unit> {
        val invId = invitation.invitationId.ifBlank { invitation.id }
        val path = "$COLLECTION_DATING_INVITATIONS/$invId"
        return try {
            val currentUid = requireUserId()
            val otherUid = invitation.otherParticipantId(currentUid)
            db.collection(COLLECTION_DATING_INVITATIONS).document(invId)
                .update(
                    mapOf(
                        "status" to DateInvitationStatus.CANCELLED.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            sendDatingNotification(
                recipientUid = otherUid,
                senderUid = currentUid,
                title = "Date Invitation Cancelled",
                body = "${ownDisplayName.take(32)} cancelled the date invitation."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markDateCompleted(invitation: DateInvitation): Result<Unit> {
        val invId = invitation.invitationId.ifBlank { invitation.id }
        val path = "$COLLECTION_DATING_INVITATIONS/$invId"
        return try {
            requireUserId()
            db.collection(COLLECTION_DATING_INVITATIONS).document(invId)
                .update(
                    mapOf(
                        "status" to DateInvitationStatus.COMPLETED.code,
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
     * Uploads a private verification selfie to `verification_selfies/{uid}/...` and submits
     * a PENDING verification request for authorized Admin review ONLY. Never auto-verifies.
     */
    suspend fun submitProfileVerificationRequest(
        context: Context,
        selfieUri: Uri,
        ownProfile: DatingProfile
    ): Result<Unit> {
        val reqId = "ver_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "$COLLECTION_VERIFICATION_REQUESTS/$reqId"
        return try {
            val currentUid = requireUserId()
            val selfieUrl = uploadCompressedJpeg(
                context = context,
                uri = selfieUri,
                storagePath = "verification_selfies/$currentUid/$reqId.jpg"
            )
            val payload = mapOf<String, Any>(
                "requestId" to reqId,
                "userId" to currentUid,
                "displayName" to ownProfile.displayName.take(40),
                "city" to ownProfile.city.ifBlank { ownProfile.district }.take(60),
                "district" to ownProfile.district,
                "selfiePhotoUrl" to selfieUrl,
                "retentionNoticeAccepted" to true,
                "status" to VerificationStatus.PENDING.code,
                "selfieDeletedAfterReview" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_VERIFICATION_REQUESTS).document(reqId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportDatingProfileOrInvitation(
        reportedUid: String,
        reportedDisplayName: String,
        reason: ReportReason,
        details: String,
        reportSource: String = "DATING_PROFILE",
        datingInvitationId: String = ""
    ): Result<Unit> {
        val path = SFriendRepository.COLLECTION_REPORTS
        return try {
            val currentUid = requireUserId()
            require(reportedUid.isNotBlank() && reportedUid != currentUid) { "Invalid report target." }
            val payload = buildMap<String, Any> {
                put("reporterUid", currentUid)
                put("reportedUid", reportedUid)
                put("reportedDisplayName", reportedDisplayName.trim().ifBlank { "Member" }.take(40))
                put("reason", reason.code)
                put("details", ChatSecurityHelper.redactMobileNumbers(details.trim()).take(500))
                put("status", "OPEN")
                put("reportSource", reportSource)
                if (datingInvitationId.isNotBlank()) {
                    put("datingInvitationId", datingInvitationId.take(128))
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(SFriendRepository.COLLECTION_REPORTS).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUserFromDating(
        targetUid: String,
        targetDisplayName: String,
        activeMatchId: String? = null
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}/blocks/$targetUid"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Invalid block target." }

            val batch = db.batch()
            val blockRef = db.collection(SFriendRepository.COLLECTION_USERS)
                .document(currentUid)
                .collection(SFriendRepository.SUBCOLLECTION_BLOCKS)
                .document(targetUid)
            batch.set(
                blockRef,
                mapOf<String, Any>(
                    "blockerUid" to currentUid,
                    "blockedUid" to targetUid,
                    "blockedDisplayName" to targetDisplayName.trim().ifBlank { "Member" }.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (!activeMatchId.isNullOrBlank()) {
                val matchRef = db.collection(COLLECTION_MATCHES).document(activeMatchId)
                if (runCatching { matchRef.get().await().exists() }.getOrDefault(false)) {
                    batch.update(
                        matchRef,
                        mapOf(
                            "status" to "UNMATCHED",
                            "unmatchedByUid" to currentUid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}/blocks/$targetUid"
        return try {
            val currentUid = requireUserId()
            db.collection(SFriendRepository.COLLECTION_USERS)
                .document(currentUid)
                .collection(SFriendRepository.SUBCOLLECTION_BLOCKS)
                .document(targetUid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun uploadCompressedJpeg(
        context: Context,
        uri: Uri,
        storagePath: String
    ): String {
        val jpegBytes = withContext(Dispatchers.IO) {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Could not read selected image.")
            val original = inputStream.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalStateException("Invalid image format.")
            val maxDim = 1080
            val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height).toFloat())
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            if (scaled !== original) scaled.recycle()
            original.recycle()
            val bytes = out.toByteArray()
            require(bytes.size <= ChatSecurityHelper.MAX_IMAGE_SIZE_BYTES) {
                "Compressed photo exceeds 5 MB limit."
            }
            bytes
        }

        val ref = storage.reference.child(storagePath)
        val metadata = StorageMetadata.Builder()
            .setContentType("image/jpeg")
            .build()
        ref.putBytes(jpegBytes, metadata).await()
        return ref.downloadUrl.await().toString()
    }

    private suspend fun sendDatingNotification(
        recipientUid: String,
        senderUid: String,
        title: String,
        body: String
    ) {
        runCatching {
            val safeTitle = ChatSecurityHelper.redactMobileNumbers(title).take(120)
            val safeBody = ChatSecurityHelper.redactMobileNumbers(body).take(400)
            db.collection(SFriendRepository.COLLECTION_USERS)
                .document(recipientUid)
                .collection(SFriendRepository.SUBCOLLECTION_NOTIFICATIONS)
                .document()
                .set(
                    mapOf<String, Any>(
                        "userId" to recipientUid,
                        "senderUid" to senderUid,
                        "title" to safeTitle,
                        "body" to safeBody,
                        "category" to "DATING",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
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
        const val COLLECTION_DATING_PROFILES = "dating_profiles"
        const val COLLECTION_DATING_PASSES = "dating_passes"
        const val COLLECTION_DATING_REQUESTS = "dating_requests"
        const val COLLECTION_DATING_INVITATIONS = "dating_invitations"
        const val COLLECTION_VERIFICATION_REQUESTS = "profile_verification_requests"
        const val COLLECTION_PROFILE_LIKES = "profile_likes"
        const val COLLECTION_MATCHES = "matches"
    }
}
