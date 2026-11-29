package com.example.data.repository

import com.example.core.config.AppConstants
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.location.ApproxPoint
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.FriendRequest
import com.example.data.model.ProfileLike
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.UserBlock
import com.example.data.model.UserDirectoryProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DiscoverRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Discover Friends.")

    /**
     * Real-time stream of discoverable verified 18+ Maharashtra members,
     * merging /profiles (rich discovery fields) and /users (Phase 4 directory) strictly matching Firestore Security Rules.
     */
    fun observeDiscoverableProfiles(currentUserId: String): Flow<List<PublicProfile>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val profilesPath = SFriendRepository.COLLECTION_PROFILES
        val usersPath = SFriendRepository.COLLECTION_USERS

        val profilesFlow = db.collection(SFriendRepository.COLLECTION_PROFILES)
            .whereEqualTo("state", AppConstants.TARGET_STATE)
            .whereEqualTo("accountActive", true)
            .whereEqualTo("locationDiscoveryEnabled", true)
            .limit(200)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PublicProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowErrorIfAuthenticated(error, OperationType.LIST, profilesPath, currentUserId)
                throw error
            }

        val usersDirectoryFlow = db.collection(SFriendRepository.COLLECTION_USERS)
            .whereEqualTo("state", AppConstants.TARGET_STATE)
            .whereEqualTo("accountActive", true)
            .whereEqualTo("verified18Plus", true)
            .limit(200)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserDirectoryProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.toPublicProfile() }
            }
            .catch { error ->
                logFlowErrorIfAuthenticated(error, OperationType.LIST, usersPath, currentUserId)
                emit(emptyList())
            }

        emitAll(
            combine(profilesFlow, usersDirectoryFlow) { richProfiles, userDirProfiles ->
                mergeDiscoveredProfiles(richProfiles, userDirProfiles)
            }
        )
    }

    /**
     * One-shot refresh fetch for the Discover Friends manual Refresh button.
     */
    suspend fun fetchDiscoverableProfilesOnce(): Result<List<PublicProfile>> {
        val path = SFriendRepository.COLLECTION_PROFILES
        return try {
            requireUserId()
            val profilesSnap = db.collection(SFriendRepository.COLLECTION_PROFILES)
                .whereEqualTo("state", AppConstants.TARGET_STATE)
                .whereEqualTo("accountActive", true)
                .whereEqualTo("locationDiscoveryEnabled", true)
                .limit(200)
                .get()
                .await()
            val richList = profilesSnap.toObjects(
                PublicProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val usersDirList = runCatching {
                db.collection(SFriendRepository.COLLECTION_USERS)
                    .whereEqualTo("state", AppConstants.TARGET_STATE)
                    .whereEqualTo("accountActive", true)
                    .whereEqualTo("verified18Plus", true)
                    .limit(200)
                    .get()
                    .await()
                    .toObjects(
                        UserDirectoryProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    .map { it.toPublicProfile() }
            }.getOrDefault(emptyList())

            Result.success(mergeDiscoveredProfiles(richList, usersDirList))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    private fun mergeDiscoveredProfiles(
        richProfiles: List<PublicProfile>,
        userDirProfiles: List<PublicProfile>
    ): List<PublicProfile> {
        val byUid = LinkedHashMap<String, PublicProfile>()
        richProfiles.forEach { p ->
            if (p.userId.isNotBlank()) byUid[p.userId] = p
        }
        userDirProfiles.forEach { u ->
            if (u.userId.isNotBlank() && !byUid.containsKey(u.userId)) {
                byUid[u.userId] = u
            }
        }
        return byUid.values.toList()
    }

    fun observeBlockedUserIds(currentUserId: String): Flow<Set<String>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = "users/$currentUserId/blocks"
        emitAll(
            db.collection(SFriendRepository.COLLECTION_USERS)
                .document(currentUserId)
                .collection(SFriendRepository.SUBCOLLECTION_BLOCKS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserBlock::class.java).map { it.blockedUid }.toSet()
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeLikedTargetIds(currentUserId: String): Flow<Set<String>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_PROFILE_LIKES
        emitAll(
            db.collection(COLLECTION_PROFILE_LIKES)
                .whereEqualTo("likerUid", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProfileLike::class.java).map { it.targetUid }.toSet()
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeFriendRequests(currentUserId: String): Flow<List<FriendRequest>> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = COLLECTION_FRIEND_REQUESTS

        val outgoing = db.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("senderUid", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

        val incoming = db.collection(COLLECTION_FRIEND_REQUESTS)
            .whereEqualTo("receiverUid", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

        emitAll(
            combine(outgoing, incoming) { sent, received ->
                (sent + received).distinctBy { it.id }
            }.catch { error ->
                logFlowErrorIfAuthenticated(error, OperationType.LIST, path, currentUserId)
                throw error
            }
        )
    }

    /**
     * Stores privacy-quantized (~2.2 km grid) Maharashtra coordinates only when discovery is enabled.
     * Never stores exact GPS coordinates or continuous location history.
     */
    suspend fun saveApproxLocation(
        point: ApproxPoint?,
        locationSource: String,
        discoveryEnabled: Boolean,
        gpsConsentGranted: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "profiles/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val safeSource = locationSource.takeIf { it in listOf("GPS_APPROX", "DISTRICT_MANUAL", "NONE") } ?: "NONE"
            val profileUpdate = buildMap<String, Any?> {
                put("locationDiscoveryEnabled", discoveryEnabled)
                put("locationSource", if (discoveryEnabled) safeSource else "NONE")
                if (discoveryEnabled && point != null && MaharashtraGeoHelper.isWithinMaharashtra(point.lat, point.lng)) {
                    put("approxLat", point.lat)
                    put("approxLng", point.lng)
                } else {
                    put("approxLat", null)
                    put("approxLng", null)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val privateUpdate = mapOf<String, Any>(
                "gpsConsentGranted" to gpsConsentGranted,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.update(db.collection(SFriendRepository.COLLECTION_PROFILES).document(currentUid), profileUpdate)
            batch.update(db.collection(SFriendRepository.COLLECTION_PRIVATE_DATA).document(currentUid), privateUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Updates the member's manually selected Maharashtra district & city/village.
     */
    suspend fun updateManualMaharashtraLocation(
        district: String,
        city: String,
        village: String,
        discoveryEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "profiles/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val cleanDistrict = district.trim()
            require(cleanDistrict in AppConstants.MAHARASHTRA_DISTRICTS) {
                "Only the 36 official districts of Maharashtra are supported."
            }
            val cleanCity = city.trim().take(60)
            val cleanVillage = village.trim().take(60)
            val combined = listOf(cleanVillage, cleanCity).filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { cleanDistrict }
                .take(80)
            val approxCenter = MaharashtraGeoHelper.districtCenter(cleanDistrict)

            val profileUpdate = buildMap<String, Any?> {
                put("district", cleanDistrict)
                put("city", cleanCity)
                put("village", cleanVillage)
                put("cityOrVillage", combined)
                put("locationDiscoveryEnabled", discoveryEnabled)
                if (discoveryEnabled && approxCenter != null) {
                    put("approxLat", approxCenter.lat)
                    put("approxLng", approxCenter.lng)
                    put("locationSource", "DISTRICT_MANUAL")
                } else {
                    put("approxLat", null)
                    put("approxLng", null)
                    put("locationSource", "NONE")
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val privateUpdate = mapOf<String, Any>(
                "district" to cleanDistrict,
                "city" to cleanCity,
                "village" to cleanVillage,
                "cityOrVillage" to combined,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val userDocRef = db.collection(SFriendRepository.COLLECTION_USERS).document(currentUid)
            val userDocExists = runCatching { userDocRef.get().await().exists() }.getOrDefault(false)

            val batch = db.batch()
            batch.update(db.collection(SFriendRepository.COLLECTION_PROFILES).document(currentUid), profileUpdate)
            batch.update(db.collection(SFriendRepository.COLLECTION_PRIVATE_DATA).document(currentUid), privateUpdate)
            if (userDocExists) {
                batch.update(
                    userDocRef,
                    mapOf(
                        "district" to cleanDistrict,
                        "cityOrVillage" to combined,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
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

    suspend fun savePreferredDistanceKm(distanceKm: Int): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "private_user_data/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            require(distanceKm in listOf(0, 5, 10, 25, 50, 100)) { "Invalid distance preference." }
            db.collection(SFriendRepository.COLLECTION_PRIVATE_DATA)
                .document(currentUid)
                .update(
                    mapOf(
                        "preferredDistanceKm" to distanceKm.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Sends a friend request using deterministic ID `{senderUid}__{receiverUid}` to prevent duplicates.
     */
    suspend fun sendFriendRequest(
        senderDisplayName: String,
        targetProfile: PublicProfile
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val targetUid = targetProfile.userId
        val reqId = "${uid ?: "unauth"}__$targetUid"
        val path = "$COLLECTION_FRIEND_REQUESTS/$reqId"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Cannot send request to yourself." }

            val forwardId = "${currentUid}__$targetUid"
            val reverseId = "${targetUid}__$currentUid"

            // Check if a reverse pending/accepted request already exists
            val reverseSnap = runCatching {
                db.collection(COLLECTION_FRIEND_REQUESTS).document(reverseId).get().await()
            }.getOrNull()
            if (reverseSnap != null && reverseSnap.exists()) {
                val existingStatus = reverseSnap.getString("status")
                if (existingStatus == "PENDING") {
                    return Result.failure(IllegalStateException("This member has already sent you a friend request. You can accept it directly."))
                }
                if (existingStatus == "ACCEPTED") {
                    return Result.failure(IllegalStateException("You are already connected as friends."))
                }
            }

            // Check if forward request already exists
            val forwardRef = db.collection(COLLECTION_FRIEND_REQUESTS).document(forwardId)
            val forwardSnap = runCatching { forwardRef.get().await() }.getOrNull()
            if (forwardSnap != null && forwardSnap.exists()) {
                val existingStatus = forwardSnap.getString("status")
                if (existingStatus == "PENDING") {
                    return Result.failure(IllegalStateException("Friend request already sent."))
                }
                if (existingStatus == "ACCEPTED") {
                    return Result.failure(IllegalStateException("You are already connected as friends."))
                }
                // Remove old rejected/cancelled doc before creating a fresh request
                forwardRef.delete().await()
            }

            val payload = mapOf<String, Any>(
                "senderUid" to currentUid,
                "receiverUid" to targetUid,
                "senderDisplayName" to senderDisplayName.trim().take(40).ifBlank { "Member" },
                "receiverDisplayName" to targetProfile.displayName.trim().take(40).ifBlank { "Member" },
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            forwardRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(requestId: String): Result<Unit> {
        val path = "$COLLECTION_FRIEND_REQUESTS/$requestId"
        return try {
            requireUserId()
            db.collection(COLLECTION_FRIEND_REQUESTS).document(requestId)
                .update(
                    mapOf(
                        "status" to "ACCEPTED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelFriendRequest(requestId: String): Result<Unit> {
        val path = "$COLLECTION_FRIEND_REQUESTS/$requestId"
        return try {
            requireUserId()
            db.collection(COLLECTION_FRIEND_REQUESTS).document(requestId)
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

    suspend fun toggleProfileLike(targetUid: String, currentlyLiked: Boolean): Result<Boolean> {
        val uid = auth.currentUser?.uid
        val likeId = "${uid ?: "unauth"}__$targetUid"
        val path = "$COLLECTION_PROFILE_LIKES/$likeId"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Invalid profile target." }
            val ref = db.collection(COLLECTION_PROFILE_LIKES).document("${currentUid}__$targetUid")
            if (currentlyLiked) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf<String, Any>(
                    "likerUid" to currentUid,
                    "targetUid" to targetUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (currentlyLiked) OperationType.DELETE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetProfile: PublicProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
        val targetUid = targetProfile.userId
        val path = "users/${uid ?: "unauth"}/blocks/$targetUid"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Invalid block target." }

            val blockRef = db.collection(SFriendRepository.COLLECTION_USERS)
                .document(currentUid)
                .collection(SFriendRepository.SUBCOLLECTION_BLOCKS)
                .document(targetUid)

            val blockPayload = mapOf<String, Any>(
                "blockerUid" to currentUid,
                "blockedUid" to targetUid,
                "blockedDisplayName" to targetProfile.displayName.trim().take(40).ifBlank { "Member" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            blockRef.set(blockPayload).await()

            // Best-effort cleanup of outgoing like so blocked profiles stay cleanly decoupled
            runCatching {
                db.collection(COLLECTION_PROFILE_LIKES).document("${currentUid}__$targetUid").delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportUser(
        targetProfile: PublicProfile,
        reason: ReportReason,
        details: String
    ): Result<Unit> {
        val path = COLLECTION_REPORTS
        return try {
            val currentUid = requireUserId()
            val targetUid = targetProfile.userId
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Invalid report target." }

            val payload = mapOf<String, Any>(
                "reporterUid" to currentUid,
                "reportedUid" to targetUid,
                "reportedDisplayName" to targetProfile.displayName.trim().take(40).ifBlank { "Member" },
                "reason" to reason.code,
                "details" to details.trim().take(400),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_REPORTS).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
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
        const val COLLECTION_FRIEND_REQUESTS = "friend_requests"
        const val COLLECTION_PROFILE_LIKES = "profile_likes"
        const val COLLECTION_REPORTS = "reports"
    }
}
