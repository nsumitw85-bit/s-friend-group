package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.core.config.AppConstants
import com.example.core.firebase.OperationType
import com.example.core.firebase.PremiumAccessManager
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.AdminSettings
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumPaymentHistory
import com.example.data.model.PremiumPaymentRequest
import com.example.data.model.PremiumSubscription
import com.example.data.model.ProfileLike
import com.example.data.model.ProfileVisitorRecord
import com.example.data.model.PublicProfile
import com.example.data.model.SupportTicket
import com.example.data.model.UserBlock
import com.example.data.model.WhoLikedMeItem
import com.example.features.payment.models.AdminPaymentAction
import com.example.features.payment.models.PaymentAuditLog
import com.example.features.payment.models.PaymentPurpose
import com.example.features.payment.models.Phase7PaymentStatus
import com.example.features.payment.verification.PaymentValidationResult
import com.example.features.payment.verification.PaymentValidator
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID
import java.util.concurrent.TimeUnit

class PremiumRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in.")

    fun observePaymentRequests(uid: String): Flow<List<PremiumPaymentRequest>> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        val path = COLLECTION_PAYMENT_REQUESTS
        emitAll(
            db.collection(COLLECTION_PAYMENT_REQUESTS)
                .whereEqualTo("userId", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PremiumPaymentRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, path, uid)
                    throw e
                }
        )
    }

    fun observePaymentHistory(uid: String): Flow<List<PremiumPaymentHistory>> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        val path = COLLECTION_PAYMENT_HISTORY
        emitAll(
            db.collection(COLLECTION_PAYMENT_HISTORY)
                .whereEqualTo("userId", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PremiumPaymentHistory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, path, uid)
                    throw e
                }
        )
    }

    fun observeSubscriptions(uid: String): Flow<List<PremiumSubscription>> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        val path = COLLECTION_SUBSCRIPTIONS
        emitAll(
            db.collection(COLLECTION_SUBSCRIPTIONS)
                .whereEqualTo("userId", uid)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PremiumSubscription::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, path, uid)
                    throw e
                }
        )
    }

    /**
     * Strictly gated behind WHO_LIKED_ME entitlement. Free/expired users receive empty list without querying denied paths.
     */
    fun observeWhoLikedMe(uid: String, isPremium: Boolean): Flow<List<WhoLikedMeItem>> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        if (!isPremium || !PremiumAccessManager.checkFeatureAccess(AppConstants.PremiumFeatureIds.WHO_LIKED_ME)) {
            emit(emptyList())
            return@flow
        }
        val likesFlow = db.collection("profile_likes")
            .whereEqualTo("targetUid", uid)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ProfileLike::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { e ->
                if (isPermissionDenied(e)) emit(emptyList()) else {
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, "profile_likes", uid)
                    throw e
                }
            }

        val blocksFlow = db.collection("users").document(uid)
            .collection("blocks")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserBlock::class.java).map { it.blockedUid }.toSet()
            }
            .catch { emit(emptySet()) }

        emitAll(
            combine(likesFlow, blocksFlow) { likes, blockedSet ->
                val result = mutableListOf<WhoLikedMeItem>()
                for (like in likes.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }) {
                    if (like.likerUid in blockedSet || like.likerUid == uid) continue
                    val profileSnap = runCatching {
                        db.collection("profiles").document(like.likerUid).get().await()
                    }.getOrNull()
                    val profile = profileSnap?.toObject(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: continue
                    if (!profile.accountActive || profile.profileVisibility == "HIDDEN") continue
                    result.add(
                        WhoLikedMeItem(
                            likeId = like.id,
                            likerProfile = profile,
                            source = like.source,
                            likedAt = like.createdAt
                        )
                    )
                }
                result
            }
        )
    }

    /**
     * Strictly gated behind PROFILE_VISITORS entitlement. Respects blocks.
     */
    fun observeProfileVisitors(uid: String, isPremium: Boolean): Flow<List<ProfileVisitorRecord>> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        if (!isPremium || !PremiumAccessManager.checkFeatureAccess(AppConstants.PremiumFeatureIds.PROFILE_VISITORS)) {
            emit(emptyList())
            return@flow
        }
        val visitorsFlow = db.collection(COLLECTION_PROFILE_VISITORS)
            .whereEqualTo("targetUid", uid)
            .limit(80)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ProfileVisitorRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.visitedAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                if (isPermissionDenied(e)) emit(emptyList()) else {
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, COLLECTION_PROFILE_VISITORS, uid)
                    throw e
                }
            }

        val blocksFlow = db.collection("users").document(uid)
            .collection("blocks")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserBlock::class.java).map { it.blockedUid }.toSet()
            }
            .catch { emit(emptySet()) }

        emitAll(
            combine(visitorsFlow, blocksFlow) { visitors, blockedSet ->
                visitors.filter { it.visitorUid !in blockedSet }
            }
        )
    }

    fun observeOwnSupportTickets(uid: String, isPremium: Boolean): Flow<List<SupportTicket>> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        val standardFlow = db.collection(COLLECTION_SUPPORT_TICKETS)
            .whereEqualTo("userId", uid)
            .limit(40)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { emit(emptyList()) }

        val premiumFlow = if (isPremium && PremiumAccessManager.checkFeatureAccess(AppConstants.PremiumFeatureIds.PREMIUM_SUPPORT)) {
            db.collection(COLLECTION_PREMIUM_SUPPORT)
                .whereEqualTo("userId", uid)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        } else {
            flowOf(emptyList())
        }

        emitAll(
            combine(standardFlow, premiumFlow) { stdList, premList ->
                (premList + stdList).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    // --- Admin Observers ---

    fun observeAllPaymentRequestsForAdmin(adminUid: String): Flow<List<PremiumPaymentRequest>> = flow {
        require(adminUid.isNotBlank()) { "adminUid must not be blank" }
        emitAll(
            db.collection(COLLECTION_PAYMENT_REQUESTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(120)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PremiumPaymentRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, COLLECTION_PAYMENT_REQUESTS, adminUid)
                    throw e
                }
        )
    }

    fun observeAllSupportTicketsForAdmin(adminUid: String): Flow<List<SupportTicket>> = flow {
        require(adminUid.isNotBlank()) { "adminUid must not be blank" }
        val stdFlow = db.collection(COLLECTION_SUPPORT_TICKETS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { snap -> snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

        val premFlow = db.collection(COLLECTION_PREMIUM_SUPPORT)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { snap -> snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

        emitAll(
            combine(premFlow, stdFlow) { prem, std ->
                (prem + std).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }

    fun observeAllSubscriptionsForAdmin(adminUid: String): Flow<List<PremiumSubscription>> = flow {
        require(adminUid.isNotBlank()) { "adminUid must not be blank" }
        emitAll(
            db.collection(COLLECTION_SUBSCRIPTIONS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PremiumSubscription::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, COLLECTION_SUBSCRIPTIONS, adminUid)
                    emit(emptyList())
                }
        )
    }

    fun observePaymentAuditLogsForAdmin(adminUid: String): Flow<List<PaymentAuditLog>> = flow {
        require(adminUid.isNotBlank()) { "adminUid must not be blank" }
        emitAll(
            db.collection(COLLECTION_PAYMENT_AUDIT_LOGS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PaymentAuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, COLLECTION_PAYMENT_AUDIT_LOGS, adminUid)
                    emit(emptyList())
                }
        )
    }

    fun observeAdminPaymentActions(adminUid: String): Flow<List<AdminPaymentAction>> = flow {
        require(adminUid.isNotBlank()) { "adminUid must not be blank" }
        emitAll(
            db.collection(COLLECTION_ADMIN_PAYMENT_ACTIONS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminPaymentAction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, COLLECTION_ADMIN_PAYMENT_ACTIONS, adminUid)
                    emit(emptyList())
                }
        )
    }

    /**
     * Strictly Admin-only observer reading registered user mobile numbers from `private_user_data`.
     * Regular users are blocked by firestore.rules from listing this collection.
     */
    fun observeUserMobileMapForAdmin(adminUid: String): Flow<Map<String, String>> = flow {
        require(adminUid.isNotBlank()) { "adminUid must not be blank" }
        emitAll(
            db.collection("private_user_data")
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val uid = doc.getString("userId") ?: doc.id
                        val mobile = doc.getString("mobileNumber").orEmpty()
                        if (uid.isNotBlank() && mobile.isNotBlank()) uid to mobile else null
                    }.toMap()
                }
                .catch { emit(emptyMap()) }
        )
    }

    // --- Manual PhonePe QR Payment Workflow ---

    suspend fun submitPhonePePaymentRequest(
        context: Context,
        currentProfile: PublicProfile,
        adminSettings: AdminSettings,
        utrNumberRaw: String,
        payerName: String,
        userNotes: String,
        receiptImageUri: Uri?,
        paymentPurpose: PaymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION
    ): Result<String> {
        val path = COLLECTION_PAYMENT_REQUESTS
        return try {
            val uid = requireUserId()
            require(adminSettings.paymentRequestsEnabled) {
                "Premium payment submissions are temporarily paused by Administrator."
            }
            val expectedPriceInr = adminSettings.premiumPriceInr.takeIf { it > 0L }
                ?: AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong()
            val durationDays = adminSettings.premiumDurationDays.takeIf { it > 0L }
                ?: AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong()

            val normalizedUtr = AppConstants.normalizeUtrNumber(utrNumberRaw)
            val utrHash = AppConstants.hashUtrNumber(normalizedUtr)

            val existingUserRequests = runCatching {
                db.collection(COLLECTION_PAYMENT_REQUESTS)
                    .whereEqualTo("userId", uid)
                    .limit(30)
                    .get()
                    .await()
                    .toObjects(PremiumPaymentRequest::class.java)
            }.getOrDefault(emptyList())

            val existingUtrDoc = runCatching {
                db.collection(COLLECTION_UTR_REGISTRY).document(utrHash).get().await()
            }.getOrNull()
            val utrAlreadyRegistered = existingUtrDoc != null && existingUtrDoc.exists()

            val validation = PaymentValidator.validatePremiumSubmission(
                utrNumberRaw = utrNumberRaw,
                hasReceiptImage = receiptImageUri != null,
                submittedAmountInr = expectedPriceInr,
                expectedPlanAmountInr = expectedPriceInr,
                paymentPurpose = paymentPurpose,
                userNotes = userNotes,
                existingUserRequests = existingUserRequests,
                isUtrAlreadyRegistered = utrAlreadyRegistered
            )
            if (validation is PaymentValidationResult.Invalid) {
                throw IllegalArgumentException(validation.message)
            }

            val bytes = readCompressedImageBytes(context, requireNotNull(receiptImageUri))
            val fileName = "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val ref = storage.reference.child("payment_receipts/$uid/$fileName")
            ref.putBytes(bytes).await()
            val uploadedReceiptUrl = ref.downloadUrl.await().toString()

            val reqId = "pay_${uid.take(12)}_${System.currentTimeMillis()}"
            val initialStatus = PaymentRequestStatus.PENDING_VERIFICATION.code

            val requestPayload = buildMap<String, Any> {
                put("requestId", reqId)
                put("userId", uid)
                if (currentProfile.displayUserId.isNotBlank()) {
                    put("displayUserId", currentProfile.displayUserId.take(16))
                }
                put("displayName", currentProfile.displayName.ifBlank { "Member" }.take(60))
                put("planName", AppConstants.PREMIUM_PLAN_NAME)
                put("amountInr", expectedPriceInr)
                put("durationDays", durationDays)
                put("utrNumber", normalizedUtr)
                put("utrHash", utrHash)
                if (payerName.isNotBlank()) {
                    put("payerName", payerName.trim().take(80))
                }
                put("receiptImageUrl", uploadedReceiptUrl.take(1000))
                put("paymentMethod", "PHONEPE_QR")
                put("paymentPurpose", paymentPurpose.code)
                put("status", initialStatus)
                if (userNotes.isNotBlank()) {
                    put("userNotes", userNotes.trim().take(300))
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val historyPayload = mapOf<String, Any>(
                "historyId" to reqId,
                "userId" to uid,
                "planName" to AppConstants.PREMIUM_PLAN_NAME,
                "amountInr" to expectedPriceInr,
                "utrNumber" to normalizedUtr,
                "paymentMethod" to "PHONEPE_QR",
                "paymentPurpose" to paymentPurpose.code,
                "receiptImageUrl" to uploadedReceiptUrl.take(1000),
                "status" to initialStatus,
                "adminNotes" to "Submitted • Pending Admin Verification",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val utrRegistryPayload = mapOf<String, Any>(
                "userId" to uid,
                "utrHash" to utrHash,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val auditLogId = "log_sub_$reqId"
            val auditPayload = mapOf<String, Any>(
                "logId" to auditLogId,
                "requestId" to reqId,
                "userId" to uid,
                "actorUid" to uid,
                "actorRole" to "USER",
                "eventType" to "PAYMENT_SUBMITTED",
                "paymentPurpose" to paymentPurpose.code,
                "utrNumber" to normalizedUtr,
                "amountInr" to expectedPriceInr,
                "previousStatus" to Phase7PaymentStatus.NOT_SUBMITTED.code,
                "newStatus" to initialStatus,
                "summary" to "Submitted ₹$expectedPriceInr PhonePe UTR $normalizedUtr for verification",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val shouldNotify = isPremiumNotificationAllowed(uid)
            val batch = db.batch()
            batch.set(db.collection(COLLECTION_UTR_REGISTRY).document(utrHash), utrRegistryPayload)
            batch.set(db.collection(COLLECTION_PAYMENT_REQUESTS).document(reqId), requestPayload)
            batch.set(db.collection(COLLECTION_PAYMENT_HISTORY).document(reqId), historyPayload)
            batch.set(db.collection(COLLECTION_PAYMENT_AUDIT_LOGS).document(auditLogId), auditPayload)
            if (shouldNotify) {
                batch.set(
                    db.collection("users").document(uid).collection("notifications").document(),
                    mapOf(
                        "userId" to uid,
                        "title" to "Premium Payment Submitted",
                        "body" to "UTR $normalizedUtr (₹$expectedPriceInr / $durationDays Days) is Pending Admin Verification.",
                        "category" to "PREMIUM",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(reqId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, path)
            val friendly = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                IllegalStateException(
                    "Unable to submit payment request: UTR may already be registered or input failed validation.",
                    e
                )
            } else {
                e
            }
            Result.failure(friendly)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingPaymentRequest(request: PremiumPaymentRequest): Result<Unit> {
        val reqId = request.requestId.ifBlank { request.id }
        val path = "$COLLECTION_PAYMENT_REQUESTS/$reqId"
        return try {
            val uid = requireUserId()
            require(reqId.isNotBlank() && request.userId == uid) {
                "Only the request owner can cancel their own pending request."
            }
            val currentPhase7 = Phase7PaymentStatus.fromLegacy(request.status)
            require(currentPhase7.isCancellableByUser()) {
                "This request is already under review or finalized and cannot be cancelled."
            }
            val batch = db.batch()
            batch.update(
                db.collection(COLLECTION_PAYMENT_REQUESTS).document(reqId),
                mapOf(
                    "status" to PaymentRequestStatus.CANCELLED.code,
                    "cancelledAt" to FieldValue.serverTimestamp(),
                    "cancelledByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection(COLLECTION_PAYMENT_HISTORY).document(reqId),
                mapOf(
                    "status" to PaymentRequestStatus.CANCELLED.code,
                    "adminNotes" to "Cancelled by user",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val auditId = "log_can_${reqId}_${System.currentTimeMillis()}"
            batch.set(
                db.collection(COLLECTION_PAYMENT_AUDIT_LOGS).document(auditId),
                mapOf(
                    "logId" to auditId,
                    "requestId" to reqId,
                    "userId" to uid,
                    "actorUid" to uid,
                    "actorRole" to "USER",
                    "eventType" to "PAYMENT_CANCELLED",
                    "paymentPurpose" to request.paymentPurpose.ifBlank { PaymentPurpose.PREMIUM_SUBSCRIPTION.code },
                    "utrNumber" to request.utrNumber,
                    "amountInr" to request.amountInr,
                    "previousStatus" to request.status,
                    "newStatus" to PaymentRequestStatus.CANCELLED.code,
                    "summary" to "Cancelled payment request $reqId",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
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
     * Transactional Admin payment verification decision.
     * Prevents duplicate approvals, enforces rejection reasons, validates PREMIUM_SUBSCRIPTION purpose,
     * grants exact 30-day Premium entitlement (`premium_entitlements/{uid}`), creates `premium_subscriptions`,
     * writes `payment_audit_logs` & `admin_payment_actions`, updates public profile badge, & notifies user.
     */
    suspend fun adminUpdatePaymentRequest(
        request: PremiumPaymentRequest,
        newStatus: PaymentRequestStatus,
        adminNotes: String = ""
    ): Result<Unit> {
        val reqId = request.requestId.ifBlank { request.id }
        val path = "$COLLECTION_PAYMENT_REQUESTS/$reqId"
        return try {
            val adminUid = requireUserId()
            require(reqId.isNotBlank() && request.userId.isNotBlank()) { "Invalid payment request." }
            val cleanNotes = adminNotes.trim().take(400)
            val preValidation = PaymentValidator.validateAdminDecision(
                request = request,
                newStatus = newStatus,
                rejectionReasonOrNotes = cleanNotes,
                isCallerAdmin = true
            )
            if (preValidation is PaymentValidationResult.Invalid) {
                throw IllegalArgumentException(preValidation.message)
            }

            val reqRef = db.collection(COLLECTION_PAYMENT_REQUESTS).document(reqId)
            val histRef = db.collection(COLLECTION_PAYMENT_HISTORY).document(reqId)
            val entRef = db.collection(PremiumAccessManager.COLLECTION_PREMIUM_ENTITLEMENTS)
                .document(request.userId)
            val profileRef = db.collection("profiles").document(request.userId)
            val profileExists = runCatching { profileRef.get().await().exists() }.getOrDefault(false)
            val shouldNotify = isPremiumNotificationAllowed(request.userId)

            db.runTransaction { tx ->
                val freshSnap = tx.get(reqRef)
                if (!freshSnap.exists()) {
                    throw IllegalStateException("Payment request not found.")
                }
                val liveStatus = freshSnap.getString("status") ?: request.status
                val livePurpose = freshSnap.getString("paymentPurpose")
                    ?: request.paymentPurpose.ifBlank { PaymentPurpose.PREMIUM_SUBSCRIPTION.code }
                if (livePurpose != PaymentPurpose.PREMIUM_SUBSCRIPTION.code) {
                    throw SecurityException("Invalid payment purpose for Premium activation: $livePurpose")
                }
                if (Phase7PaymentStatus.fromLegacy(liveStatus) == Phase7PaymentStatus.APPROVED) {
                    throw IllegalStateException("This payment request has already been approved.")
                }
                if (Phase7PaymentStatus.fromLegacy(liveStatus) == Phase7PaymentStatus.CANCELLED) {
                    throw IllegalStateException("Cancelled payment requests cannot be modified.")
                }

                val durationDays = (freshSnap.get("durationDays") as? Number)?.toLong()
                    ?.takeIf { it in 1L..365L }
                    ?: request.durationDays.takeIf { it in 1L..365L }
                    ?: AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong()
                val amountInr = (freshSnap.get("amountInr") as? Number)?.toLong()
                    ?.takeIf { it > 0L }
                    ?: request.amountInr.takeIf { it > 0L }
                    ?: AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong()

                val nowTs = Timestamp.now()
                val nowMillis = nowTs.toDate().time

                if (newStatus == PaymentRequestStatus.APPROVED) {
                    val expiryTs = Timestamp(Date(nowMillis + TimeUnit.DAYS.toMillis(durationDays)))
                    val subId = "sub_${request.userId.take(12)}_$nowMillis"
                    val approvedNote = cleanNotes.ifBlank { "Verified PhonePe transaction" }

                    tx.update(
                        reqRef,
                        mapOf(
                            "status" to PaymentRequestStatus.APPROVED.code,
                            "adminNotes" to approvedNote,
                            "rejectionReason" to "",
                            "reviewedByAdminUid" to adminUid,
                            "subscriptionId" to subId,
                            "verifiedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    tx.set(
                        entRef,
                        mapOf(
                            "userId" to request.userId,
                            "isPremium" to true,
                            "approved" to true,
                            "active" to true,
                            "suspended" to false,
                            "planName" to AppConstants.PREMIUM_PLAN_NAME,
                            "amountInr" to amountInr,
                            "durationDays" to durationDays,
                            "startTimestamp" to nowTs,
                            "expiryTimestamp" to expiryTs,
                            "subscriptionId" to subId,
                            "lastPaymentRequestId" to reqId,
                            "reminder3dSent" to false,
                            "reminder1dSent" to false,
                            "expiredNotified" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    tx.set(
                        db.collection(COLLECTION_SUBSCRIPTIONS).document(subId),
                        mapOf(
                            "subscriptionId" to subId,
                            "userId" to request.userId,
                            "planName" to AppConstants.PREMIUM_PLAN_NAME,
                            "amountInr" to amountInr,
                            "durationDays" to durationDays,
                            "paymentRequestId" to reqId,
                            "utrNumber" to request.utrNumber,
                            "status" to "ACTIVE",
                            "startTimestamp" to nowTs,
                            "expiryTimestamp" to expiryTs,
                            "approvedByAdminUid" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    if (profileExists) {
                        tx.update(
                            profileRef,
                            mapOf(
                                "premiumActive" to true,
                                "premiumExpiryAt" to expiryTs,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    tx.set(
                        histRef,
                        mapOf(
                            "historyId" to reqId,
                            "userId" to request.userId,
                            "planName" to AppConstants.PREMIUM_PLAN_NAME,
                            "amountInr" to amountInr,
                            "utrNumber" to request.utrNumber,
                            "status" to PaymentRequestStatus.APPROVED.code,
                            "adminNotes" to approvedNote,
                            "verifiedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )

                    if (shouldNotify) {
                        tx.set(
                            db.collection("users").document(request.userId)
                                .collection("notifications").document(),
                            mapOf(
                                "userId" to request.userId,
                                "senderUid" to adminUid,
                                "title" to "S Friend Group Premium Activated!",
                                "body" to "Your ₹$amountInr / $durationDays Days Premium plan is active. All Premium features are now unlocked!",
                                "category" to "PREMIUM",
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                } else {
                    val isRejected = newStatus == PaymentRequestStatus.REJECTED
                    val reqUpdate = buildMap<String, Any> {
                        put("status", newStatus.code)
                        put("adminNotes", cleanNotes)
                        if (isRejected) {
                            put("rejectionReason", cleanNotes)
                            put("verifiedAt", FieldValue.serverTimestamp())
                        }
                        put("reviewedByAdminUid", adminUid)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    tx.update(reqRef, reqUpdate)

                    val histUpdate = buildMap<String, Any> {
                        put("historyId", reqId)
                        put("userId", request.userId)
                        put("status", newStatus.code)
                        put("adminNotes", cleanNotes)
                        if (isRejected) {
                            put("verifiedAt", FieldValue.serverTimestamp())
                        }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    tx.set(histRef, histUpdate, SetOptions.merge())

                    if (shouldNotify) {
                        val statusMsg = when (newStatus) {
                            PaymentRequestStatus.UNDER_REVIEW ->
                                "Your PhonePe payment (UTR ${request.utrNumber}) is Under Review by Admin."
                            PaymentRequestStatus.REJECTED ->
                                "Your PhonePe payment request was Rejected: $cleanNotes"
                            PaymentRequestStatus.EXPIRED ->
                                "Your payment request has expired. Please submit a fresh UTR if needed."
                            else -> "Your payment status updated to ${newStatus.code}."
                        }
                        tx.set(
                            db.collection("users").document(request.userId)
                                .collection("notifications").document(),
                            mapOf(
                                "userId" to request.userId,
                                "senderUid" to adminUid,
                                "title" to "Premium Payment Update",
                                "body" to statusMsg.take(380),
                                "category" to "PREMIUM",
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                val auditLogId = "log_adm_${reqId}_${newStatus.code}_$nowMillis"
                tx.set(
                    db.collection(COLLECTION_PAYMENT_AUDIT_LOGS).document(auditLogId),
                    mapOf(
                        "logId" to auditLogId,
                        "requestId" to reqId,
                        "userId" to request.userId,
                        "actorUid" to adminUid,
                        "actorRole" to "ADMIN",
                        "eventType" to "ADMIN_PAYMENT_${newStatus.code}",
                        "paymentPurpose" to livePurpose,
                        "utrNumber" to request.utrNumber,
                        "amountInr" to amountInr,
                        "previousStatus" to liveStatus,
                        "newStatus" to newStatus.code,
                        "summary" to "Admin marked $reqId (${request.utrNumber}) -> ${newStatus.code}".take(280),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val actionId = "act_${reqId}_${newStatus.code}_$nowMillis"
                tx.set(
                    db.collection(COLLECTION_ADMIN_PAYMENT_ACTIONS).document(actionId),
                    mapOf(
                        "actionId" to actionId,
                        "adminUid" to adminUid,
                        "requestId" to reqId,
                        "targetUserId" to request.userId,
                        "decision" to newStatus.code,
                        "rejectionReason" to if (newStatus == PaymentRequestStatus.REJECTED) cleanNotes else "",
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    db.collection("admin_audit_logs").document(),
                    mapOf(
                        "adminUid" to adminUid,
                        "action" to "ADMIN_PREMIUM_PAYMENT_${newStatus.code}",
                        "targetUserId" to request.userId.take(128),
                        "summary" to "Payment $reqId (${request.utrNumber}) -> ${newStatus.code} for ${request.displayName}".take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun isPremiumNotificationAllowed(uid: String): Boolean {
        return runCatching {
            val priv = db.collection("private_user_data").document(uid).get().await()
            val prefs = db.collection("notification_preferences").document(uid).get().await()
            val globalEnabled = priv.getBoolean("notificationsEnabled") ?: true
            val premEnabled = prefs.getBoolean("premiumAlerts") ?: true
            globalEnabled && premEnabled
        }.getOrDefault(true)
    }

    /**
     * Checks approaching 3-day / 1-day expiry or expired membership on client foreground
     * and creates in-app reminder notifications cleanly without duplicating within the same day.
     */
    suspend fun checkExpiryReminders(
        uid: String,
        entitlement: PremiumEntitlement?,
        notificationsEnabled: Boolean
    ) {
        if (uid.isBlank() || entitlement == null || !notificationsEnabled) return
        val expiryMillis = entitlement.expiryTimestamp?.toDate()?.time ?: return
        val nowMillis = System.currentTimeMillis()
        val remainingMillis = expiryMillis - nowMillis
        val oneDayMs = TimeUnit.DAYS.toMillis(1)
        val threeDaysMs = TimeUnit.DAYS.toMillis(3)

        val reminderTitleBody: Pair<String, String>? = when {
            remainingMillis <= 0L && entitlement.approved && !entitlement.expiredNotified -> {
                "Premium Membership Expired" to
                    "Your S Friend Group Premium membership has expired. Renew for ₹199 / 30 Days to continue using Premium features."
            }
            entitlement.isPremium && entitlement.active && remainingMillis in 1L..oneDayMs && !entitlement.reminder1dSent -> {
                "Premium Expires Tomorrow" to
                    "Your S Friend Group Premium plan expires in less than 1 day. Renew for ₹199 / 30 Days via PhonePe QR."
            }
            entitlement.isPremium && entitlement.active && remainingMillis in (oneDayMs + 1L)..threeDaysMs && !entitlement.reminder3dSent -> {
                "Premium Expiring in 3 Days" to
                    "Your S Friend Group Premium plan expires in 3 days or less. Renew anytime for ₹199 / 30 Days."
            }
            else -> null
        }

        if (reminderTitleBody != null) {
            runCatching {
                db.collection("users").document(uid).collection("notifications").document().set(
                    mapOf(
                        "userId" to uid,
                        "title" to reminderTitleBody.first,
                        "body" to reminderTitleBody.second,
                        "category" to "PREMIUM",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    // --- Profile Visitors Tracking ---

    suspend fun recordProfileVisit(
        visitorProfile: PublicProfile,
        targetUid: String,
        visitorAllowsVisitorTracking: Boolean
    ) {
        if (!visitorAllowsVisitorTracking) return
        val visitorUid = auth.currentUser?.uid ?: return
        if (targetUid.isBlank() || targetUid == visitorUid) return
        val visitId = "${targetUid}__${visitorUid}"
        runCatching {
            val payload = buildMap<String, Any> {
                put("visitId", visitId)
                put("targetUid", targetUid)
                put("visitorUid", visitorUid)
                put("visitorDisplayName", visitorProfile.displayName.ifBlank { "Member" }.take(40))
                put("visitorAge", visitorProfile.age.coerceIn(18L, 100L))
                put("visitorCity", visitorProfile.cityOrVillage.ifBlank { visitorProfile.district }.take(60))
                put("visitorDistrict", visitorProfile.district.take(60))
                if (!visitorProfile.photoUri.isNullOrBlank()) {
                    put("visitorPhotoUrl", visitorProfile.photoUri.take(500))
                }
                put("visitorVerified", false)
                put("visitorPremium", PremiumAccessManager.isPremium())
                put("visitedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_PROFILE_VISITORS).document(visitId).set(payload).await()
        }.onFailure {
            Log.d(TAG, "Skipped profile visit log: ${it.message}")
        }
    }

    // --- Premium Profile Customization & Additional Photos ---

    suspend fun savePremiumProfileEnhancements(
        context: Context,
        themeId: String,
        tags: List<String>,
        existingPhotoUrls: List<String>,
        newPhotoUris: List<Uri>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "profiles/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            if (!PremiumAccessManager.checkFeatureAccess(AppConstants.PremiumFeatureIds.PROFILE_CUSTOMIZATION)) {
                throw SecurityException("S Friend Group Premium is required for profile customization.")
            }
            if (newPhotoUris.isNotEmpty() &&
                !PremiumAccessManager.checkFeatureAccess(AppConstants.PremiumFeatureIds.ADDITIONAL_PHOTOS)
            ) {
                throw SecurityException("S Friend Group Premium is required for additional gallery photos.")
            }

            val finalUrls = existingPhotoUrls.take(5).toMutableList()
            for (uri in newPhotoUris) {
                if (finalUrls.size >= 5) break
                val bytes = readCompressedImageBytes(context, uri)
                val fileName = "gallery_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
                val ref = storage.reference.child("profile_gallery/$currentUid/$fileName")
                ref.putBytes(bytes).await()
                finalUrls.add(ref.downloadUrl.await().toString())
            }

            val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotBlank() }.distinct().take(8)
            db.collection("profiles").document(currentUid).update(
                mapOf(
                    "profileThemeId" to themeId,
                    "profileTags" to cleanTags,
                    "additionalPhotoUrls" to finalUrls,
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

    // --- Support Tickets (Standard + Priority Premium) ---

    suspend fun submitSupportTicket(
        currentProfile: PublicProfile,
        isPremiumTicket: Boolean,
        category: String,
        subject: String,
        message: String
    ): Result<Unit> {
        val collection = if (isPremiumTicket) COLLECTION_PREMIUM_SUPPORT else COLLECTION_SUPPORT_TICKETS
        return try {
            val uid = requireUserId()
            if (isPremiumTicket && !PremiumAccessManager.checkFeatureAccess(AppConstants.PremiumFeatureIds.PREMIUM_SUPPORT)) {
                throw SecurityException("Priority Premium Support requires an active S Friend Group Premium membership.")
            }
            val cleanSubject = subject.trim().take(120)
            val cleanMessage = message.trim().take(1000)
            require(cleanSubject.length >= 3) { "Subject must be at least 3 characters." }
            require(cleanMessage.length >= 5) { "Message must be at least 5 characters." }

            val ticketId = "sup_${uid.take(10)}_${System.currentTimeMillis()}"
            val payload = if (isPremiumTicket) {
                mapOf<String, Any>(
                    "ticketId" to ticketId,
                    "userId" to uid,
                    "displayName" to currentProfile.displayName.ifBlank { "Member" }.take(60),
                    "category" to category.take(40),
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "priority" to "HIGH",
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf<String, Any>(
                    "ticketId" to ticketId,
                    "userId" to uid,
                    "displayName" to currentProfile.displayName.ifBlank { "Member" }.take(60),
                    "ticketType" to category.take(40),
                    "category" to category.take(40),
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "priority" to "NORMAL",
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection(collection).document(ticketId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, collection)
            Result.failure(e)
        }
    }

    suspend fun adminRespondToSupportTicket(
        ticket: SupportTicket,
        newStatus: String,
        reply: String
    ): Result<Unit> {
        val isPremium = ticket.priority == "HIGH"
        val collection = if (isPremium) COLLECTION_PREMIUM_SUPPORT else COLLECTION_SUPPORT_TICKETS
        val ticketId = ticket.ticketId.ifBlank { ticket.id }
        return try {
            val adminUid = requireUserId()
            require(ticketId.isNotBlank() && ticket.userId.isNotBlank()) { "Invalid ticket." }
            val cleanReply = reply.trim().take(500)
            val batch = db.batch()
            batch.update(
                db.collection(collection).document(ticketId),
                mapOf(
                    "status" to newStatus,
                    "adminReply" to cleanReply,
                    "respondedByAdminUid" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(ticket.userId).collection("notifications").document(),
                mapOf(
                    "userId" to ticket.userId,
                    "senderUid" to adminUid,
                    "title" to if (isPremium) "Priority Support Reply" else "Support Ticket Updated",
                    "body" to "${ticket.subject}: ${cleanReply.ifBlank { "Status updated to $newStatus" }}".take(360),
                    "category" to if (isPremium) "PREMIUM" else "SYSTEM",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$collection/$ticketId")
            Result.failure(e)
        }
    }

    private fun readCompressedImageBytes(context: Context, uri: Uri): ByteArray {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read selected image.")
        require(raw.size <= 5 * 1024 * 1024) { "Image must be 5 MB or smaller." }
        return raw
    }

    private fun isPermissionDenied(error: Throwable): Boolean {
        val ffe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return ffe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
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
        private const val TAG = "PremiumRepository"
        const val COLLECTION_SUBSCRIPTIONS = "premium_subscriptions"
        const val COLLECTION_PAYMENT_REQUESTS = "premium_payment_requests"
        const val COLLECTION_PAYMENT_HISTORY = "premium_payment_history"
        const val COLLECTION_UTR_REGISTRY = "utr_registry"
        const val COLLECTION_PROFILE_VISITORS = "profile_visitors"
        const val COLLECTION_PREMIUM_SUPPORT = "premium_support_requests"
        const val COLLECTION_SUPPORT_TICKETS = "support_tickets"
        const val COLLECTION_PAYMENT_AUDIT_LOGS = "payment_audit_logs"
        const val COLLECTION_ADMIN_PAYMENT_ACTIONS = "admin_payment_actions"
    }
}
