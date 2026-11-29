package com.example.features.massage.payment

import android.content.Context
import android.net.Uri
import com.example.core.config.AppConstants
import com.example.data.model.PublicProfile
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingPaymentPurpose
import com.example.features.massage.models.MassageBookingPaymentStatus
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.models.MassagePaymentHistoryModel
import com.example.features.massage.models.MassagePaymentRequestModel
import com.example.features.massage.models.MassagePaymentStatus
import com.example.features.massage.models.MassageRefundRequestModel
import com.example.features.massage.models.MassageRefundStatus
import com.example.features.massage.models.MassageSettingsModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Isolated Massage Booking Payment repository.
 * Completely independent from `premium_payment_requests` & `premium_entitlements`.
 * Uses `paymentPurpose = MASSAGE_BOOKING`, checks BOTH `utr_registry` and `massage_utr_registry`,
 * uploads receipt screenshots to `/massage_receipts/{uid}/`, and requires Admin verification.
 */
class MassagePaymentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    fun observeMassageSettings(): Flow<MassageSettingsModel> =
        db.collection(COLLECTION_SETTINGS)
            .document(DOC_CONFIG)
            .snapshots()
            .map { snap -> snap.toObject(MassageSettingsModel::class.java) ?: MassageSettingsModel() }
            .catch { emit(MassageSettingsModel()) }

    fun observeCustomerPaymentRequests(uid: String): Flow<List<MassagePaymentRequestModel>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection(COLLECTION_PAYMENT_REQUESTS)
            .whereEqualTo("customerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassagePaymentRequestModel::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }
    }

    fun observeCustomerPaymentHistory(uid: String): Flow<List<MassagePaymentHistoryModel>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection(COLLECTION_PAYMENT_HISTORY)
            .whereEqualTo("customerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassagePaymentHistoryModel::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }
    }

    fun observeProviderPaymentHistory(providerUid: String): Flow<List<MassagePaymentHistoryModel>> {
        if (providerUid.isBlank()) return flowOf(emptyList())
        return db.collection(COLLECTION_PAYMENT_HISTORY)
            .whereEqualTo("providerUid", providerUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassagePaymentHistoryModel::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }
    }

    fun observeCustomerRefundRequests(uid: String): Flow<List<MassageRefundRequestModel>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection(COLLECTION_REFUND_REQUESTS)
            .whereEqualTo("customerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassageRefundRequestModel::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }
    }

    suspend fun submitMassageBookingPayment(
        context: Context,
        customer: PublicProfile,
        booking: MassageBookingModel,
        utrNumberRaw: String,
        payerName: String,
        userNotes: String,
        receiptImageUri: Uri?
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (booking.customerUid != uid) {
            return Result.failure(SecurityException("You can only pay for your own booking."))
        }
        if (booking.paymentStatus == MassageBookingPaymentStatus.PAID.code) {
            return Result.failure(IllegalStateException("This booking is already marked Paid."))
        }

        val normalizedUtr = AppConstants.normalizeUtrNumber(utrNumberRaw)
        val utrHash = AppConstants.hashUtrNumber(normalizedUtr)

        val existingUserRequests = runCatching {
            db.collection(COLLECTION_PAYMENT_REQUESTS)
                .whereEqualTo("customerUid", uid)
                .limit(30)
                .get()
                .await()
                .toObjects(MassagePaymentRequestModel::class.java)
        }.getOrDefault(emptyList())

        val duplicateInPremium = runCatching {
            db.collection("utr_registry").document(utrHash).get().await().exists()
        }.getOrDefault(false)
        val duplicateInMassage = runCatching {
            db.collection(COLLECTION_UTR_REGISTRY).document(utrHash).get().await().exists()
        }.getOrDefault(false)

        val validation = MassagePaymentVerification.validateBookingPaymentSubmission(
            bookingId = booking.bookingId,
            utrNumberRaw = utrNumberRaw,
            hasReceiptImage = receiptImageUri != null,
            submittedAmountInr = booking.servicePriceInr.toLong(),
            expectedServicePriceInr = booking.servicePriceInr.toLong(),
            paymentPurposeCode = MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
            userNotes = userNotes,
            existingBookingPayments = existingUserRequests,
            isUtrAlreadyRegistered = duplicateInPremium || duplicateInMassage
        )
        if (validation is MassagePaymentValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.message))
        }

        return try {
            val rawBytes = context.contentResolver.openInputStream(requireNotNull(receiptImageUri))?.use { it.readBytes() }
                ?: throw IllegalStateException("Could not read receipt screenshot.")
            require(rawBytes.size <= 5 * 1024 * 1024) { "Receipt image must be 5 MB or smaller." }

            val fileName = "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val ref = storage.reference.child("massage_receipts/$uid/$fileName")
            val metadata = StorageMetadata.Builder().setContentType("image/jpeg").build()
            ref.putBytes(rawBytes, metadata).await()
            val receiptUrl = ref.downloadUrl.await().toString()

            val requestId = "mpay_${uid.take(6)}_${System.currentTimeMillis()}"
            val initialStatus = MassagePaymentStatus.PENDING_VERIFICATION.code

            val requestPayload = buildMap<String, Any> {
                put("requestId", requestId)
                put("bookingId", booking.bookingId)
                put("customerUid", uid)
                put("customerName", customer.displayName.ifBlank { "Member" }.take(60))
                put("customerDisplayId", customer.displayUserId.take(24))
                put("providerId", booking.providerId)
                put("providerUid", booking.providerUid)
                put("providerName", booking.providerName.take(80))
                put("serviceId", booking.serviceId)
                put("serviceName", booking.serviceName.take(100))
                put("amountInr", booking.servicePriceInr.toLong())
                put("utrNumber", normalizedUtr)
                put("utrHash", utrHash)
                if (payerName.isNotBlank()) put("payerName", payerName.trim().take(80))
                put("receiptImageUrl", receiptUrl.take(1000))
                put("paymentMethod", "PHONEPE_QR")
                put("paymentPurpose", MassageBookingPaymentPurpose.MASSAGE_BOOKING.code)
                put("status", initialStatus)
                if (userNotes.isNotBlank()) put("userNotes", userNotes.trim().take(300))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val historyPayload = mapOf<String, Any>(
                "historyId" to requestId,
                "requestId" to requestId,
                "bookingId" to booking.bookingId,
                "customerUid" to uid,
                "providerUid" to booking.providerUid,
                "providerId" to booking.providerId,
                "serviceName" to booking.serviceName.take(100),
                "amountInr" to booking.servicePriceInr.toLong(),
                "utrNumber" to normalizedUtr,
                "paymentMethod" to "PHONEPE_QR",
                "paymentPurpose" to MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
                "status" to initialStatus,
                "adminNotes" to "Submitted • Awaiting Admin Verification",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val utrPayload = mapOf<String, Any>(
                "userId" to uid,
                "utrHash" to utrHash,
                "paymentPurpose" to MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(db.collection(COLLECTION_UTR_REGISTRY).document(utrHash), utrPayload)
            batch.set(db.collection(COLLECTION_PAYMENT_REQUESTS).document(requestId), requestPayload)
            batch.set(db.collection(COLLECTION_PAYMENT_HISTORY).document(requestId), historyPayload)
            batch.update(
                db.collection(COLLECTION_BOOKINGS).document(booking.bookingId),
                mapOf(
                    "bookingStatus" to MassageBookingStatus.PAYMENT_PENDING.code,
                    "paymentStatus" to MassageBookingPaymentStatus.SUBMITTED.code,
                    "lastPaymentRequestId" to requestId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(requestId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelPendingPaymentRequest(request: MassagePaymentRequestModel): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (request.customerUid != uid) return Result.failure(SecurityException("Unauthorized."))
        if (!MassagePaymentStatus.fromCode(request.status).isCancellableByCustomer()) {
            return Result.failure(IllegalStateException("Only unreviewed pending payment requests can be cancelled."))
        }
        return try {
            val batch = db.batch()
            batch.update(
                db.collection(COLLECTION_PAYMENT_REQUESTS).document(request.requestId),
                mapOf(
                    "status" to MassagePaymentStatus.CANCELLED.code,
                    "cancelledAt" to FieldValue.serverTimestamp(),
                    "cancelledByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection(COLLECTION_PAYMENT_HISTORY).document(request.requestId),
                mapOf(
                    "status" to MassagePaymentStatus.CANCELLED.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitRefundRequest(booking: MassageBookingModel, reason: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (booking.customerUid != uid) return Result.failure(SecurityException("Unauthorized."))
        if (!MassageRefundManager.isBookingEligibleForRefundRequest(booking)) {
            return Result.failure(IllegalStateException("Only verified Paid bookings can submit a refund request."))
        }
        if (reason.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Please describe the refund reason (at least 5 characters)."))
        }

        val refundId = "mref_${booking.bookingId}"
        val payload = hashMapOf<String, Any>(
            "refundId" to refundId,
            "bookingId" to booking.bookingId,
            "paymentRequestId" to booking.lastPaymentRequestId,
            "customerUid" to uid,
            "providerId" to booking.providerId,
            "providerUid" to booking.providerUid,
            "amountInr" to booking.servicePriceInr.toLong(),
            "reason" to reason.trim().take(300),
            "status" to MassageRefundStatus.REQUESTED.code,
            "adminNotes" to "",
            "providerReference" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.set(db.collection(COLLECTION_REFUND_REQUESTS).document(refundId), payload)
            batch.update(
                db.collection(COLLECTION_BOOKINGS).document(booking.bookingId),
                mapOf(
                    "bookingStatus" to MassageBookingStatus.REFUND_REQUESTED.code,
                    "paymentStatus" to MassageBookingPaymentStatus.REFUND_REQUESTED.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(refundId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_PAYMENT_REQUESTS = "massage_payment_requests"
        const val COLLECTION_PAYMENT_HISTORY = "massage_payment_history"
        const val COLLECTION_UTR_REGISTRY = "massage_utr_registry"
        const val COLLECTION_REFUND_REQUESTS = "massage_refund_requests"
        const val COLLECTION_BOOKINGS = "massage_bookings"
        const val COLLECTION_SETTINGS = "massage_settings"
        const val DOC_CONFIG = "config"
    }
}
