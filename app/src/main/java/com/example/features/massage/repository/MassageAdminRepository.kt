package com.example.features.massage.repository

import android.content.Context
import android.net.Uri
import com.example.features.massage.models.MassageAdminAuditLogModel
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingPaymentStatus
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassagePaymentRequestModel
import com.example.features.massage.models.MassagePaymentStatus
import com.example.features.massage.models.MassageProviderApplication
import com.example.features.massage.models.MassageProviderDocument
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageRefundRequestModel
import com.example.features.massage.models.MassageRefundStatus
import com.example.features.massage.models.MassageReviewModel
import com.example.features.massage.models.MassageSafetyReportModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.models.MassageSettingsModel
import com.example.features.massage.models.MassageVerificationStatus
import com.example.features.massage.models.ProviderApplicationStatus
import com.example.features.massage.models.ServiceModerationStatus
import com.example.features.massage.payment.MassagePaymentValidationResult
import com.example.features.massage.payment.MassagePaymentVerification
import com.example.features.massage.payment.MassageRefundManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Authorized Administrator repository powering all 16 Admin Massage Management features.
 * Every admin action records an immutable record in `massage_admin_audit_logs`.
 */
class MassageAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    fun observeAllApplications(): Flow<List<MassageProviderApplication>> =
        db.collection("massage_provider_applications").snapshots()
            .map { it.toObjects(MassageProviderApplication::class.java).sortedByDescending { a -> a.updatedAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    fun observeAllProviders(): Flow<List<MassageProviderModel>> =
        db.collection("massage_providers").snapshots()
            .map { it.toObjects(MassageProviderModel::class.java).sortedByDescending { p -> p.updatedAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    fun observeAllDocuments(): Flow<List<MassageProviderDocument>> =
        db.collection("massage_provider_documents").snapshots()
            .map { it.toObjects(MassageProviderDocument::class.java) }
            .catch { emit(emptyList()) }

    fun observeAllServices(): Flow<List<MassageServiceModel>> =
        db.collection("massage_services").snapshots()
            .map { it.toObjects(MassageServiceModel::class.java).sortedByDescending { s -> s.updatedAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    fun observeAllBookings(): Flow<List<MassageBookingModel>> =
        db.collection("massage_bookings").snapshots()
            .map { it.toObjects(MassageBookingModel::class.java).sortedByDescending { b -> b.createdAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    fun observeAllPayments(): Flow<List<MassagePaymentRequestModel>> =
        db.collection("massage_payment_requests").snapshots()
            .map { it.toObjects(MassagePaymentRequestModel::class.java).sortedByDescending { p -> p.createdAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    fun observeAllRefunds(): Flow<List<MassageRefundRequestModel>> =
        db.collection("massage_refund_requests").snapshots()
            .map { it.toObjects(MassageRefundRequestModel::class.java).sortedByDescending { r -> r.createdAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    fun observeAllReports(): Flow<List<MassageSafetyReportModel>> =
        db.collection("massage_reports").snapshots()
            .map { it.toObjects(MassageSafetyReportModel::class.java).sortedByDescending { r -> r.createdAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    fun observeAllReviews(): Flow<List<MassageReviewModel>> =
        db.collection("massage_reviews").snapshots()
            .map { it.toObjects(MassageReviewModel::class.java).sortedByDescending { r -> r.createdAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    fun observeAuditLogs(): Flow<List<MassageAdminAuditLogModel>> =
        db.collection("massage_admin_audit_logs").snapshots()
            .map { it.toObjects(MassageAdminAuditLogModel::class.java).sortedByDescending { l -> l.createdAt?.seconds ?: 0L } }
            .catch { emit(emptyList()) }

    suspend fun reviewProviderApplication(
        app: MassageProviderApplication,
        decision: ProviderApplicationStatus,
        reason: String,
        isCallerAdmin: Boolean
    ): Result<Unit> {
        if (!isCallerAdmin) return Result.failure(SecurityException("Admin access required."))
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if ((decision == ProviderApplicationStatus.REJECTED || decision == ProviderApplicationStatus.SUSPENDED) &&
            reason.trim().length < 4
        ) {
            return Result.failure(IllegalArgumentException("Enter a clear rejection or suspension reason."))
        }

        val provStatus = when (decision) {
            ProviderApplicationStatus.APPROVED -> MassageVerificationStatus.VERIFIED.code
            ProviderApplicationStatus.REJECTED -> MassageVerificationStatus.REJECTED.code
            ProviderApplicationStatus.SUSPENDED -> MassageVerificationStatus.SUSPENDED.code
            else -> MassageVerificationStatus.PENDING_REVIEW.code
        }
        val activeFlag = decision != ProviderApplicationStatus.SUSPENDED && decision != ProviderApplicationStatus.REJECTED
        val providerId = app.providerId.ifBlank { "mp_${app.userId}" }

        return try {
            val batch = db.batch()
            batch.update(
                db.collection("massage_provider_applications").document(app.applicationId.ifBlank { app.id }),
                mapOf(
                    "status" to decision.code,
                    "rejectionReason" to reason.trim(),
                    "reviewedByAdminUid" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val provRef = db.collection("massage_providers").document(providerId)
            val provSnap = provRef.get().await()
            if (provSnap.exists()) {
                batch.update(
                    provRef,
                    mapOf(
                        "verificationStatus" to provStatus,
                        "accountActive" to activeFlag,
                        "rejectionReason" to reason.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    provRef,
                    mapOf(
                        "providerId" to providerId,
                        "userId" to app.userId,
                        "displayName" to app.displayName.ifBlank { app.fullName },
                        "photoUrl" to app.photoUrl,
                        "mobileVerified" to app.mobileVerified,
                        "providerGender" to app.providerGender,
                        "district" to app.district,
                        "city" to app.city,
                        "serviceArea" to app.serviceArea,
                        "state" to "Maharashtra",
                        "experienceYears" to app.experienceYears,
                        "qualifications" to app.qualifications,
                        "bio" to app.description,
                        "serviceCategories" to app.servicesOffered,
                        "supportedClientGenders" to app.supportedClientGenders,
                        "businessLocationLabel" to "${app.serviceArea}, ${app.city}",
                        "startingFeeInr" to app.startingPriceInr,
                        "verificationStatus" to provStatus,
                        "accountActive" to activeFlag,
                        "rejectionReason" to reason.trim(),
                        "ratingAverage" to 0.0,
                        "reviewCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            addAudit(batch, adminUid, "REVIEW_PROVIDER_${decision.code}", "PROVIDER", providerId, "${app.displayName}: $reason")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reviewProviderDocument(doc: MassageProviderDocument, verified: Boolean, notes: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("massage_provider_documents").document(doc.docId.ifBlank { doc.id }),
                mapOf(
                    "verificationStatus" to if (verified) "VERIFIED" else "REJECTED",
                    "adminNotes" to notes.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, adminUid, if (verified) "VERIFY_DOC" else "REJECT_DOC", "DOCUMENT", doc.docId, "${doc.title}: $notes")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleProviderSuspension(provider: MassageProviderModel, suspend: Boolean, reason: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("massage_providers").document(provider.providerId.ifBlank { provider.id }),
                mapOf(
                    "verificationStatus" to if (suspend) MassageVerificationStatus.SUSPENDED.code else MassageVerificationStatus.VERIFIED.code,
                    "accountActive" to !suspend,
                    "rejectionReason" to reason.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, adminUid, if (suspend) "SUSPEND_PROVIDER" else "REINSTATE_PROVIDER", "PROVIDER", provider.providerId, reason)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveCategory(category: MassageCategoryModel): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val catId = category.categoryId.ifBlank { "cat_${UUID.randomUUID().toString().take(8)}" }
        val payload = hashMapOf<String, Any>(
            "categoryId" to catId,
            "name" to category.name.trim().take(80),
            "description" to category.description.trim().take(300),
            "imageUrl" to category.imageUrl.trim(),
            "active" to category.active,
            "safetyInfo" to category.safetyInfo.trim().take(300),
            "defaultDurationMinutes" to category.defaultDurationMinutes,
            "guideStartingPriceInr" to category.guideStartingPriceInr,
            "requiresQualificationNote" to category.requiresQualificationNote,
            "displayOrder" to category.displayOrder,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.set(db.collection("massage_categories").document(catId), payload)
            addAudit(batch, adminUid, "UPSERT_CATEGORY", "CATEGORY", catId, "${category.name} (active=${category.active})")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun moderateService(service: MassageServiceModel, status: ServiceModerationStatus, featured: Boolean, reason: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("massage_services").document(service.serviceId.ifBlank { service.id }),
                mapOf(
                    "moderatedStatus" to status.code,
                    "active" to (status == ServiceModerationStatus.APPROVED),
                    "featured" to featured,
                    "moderationReason" to reason.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, adminUid, "MODERATE_SERVICE_${status.code}", "SERVICE", service.serviceId, reason)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyBookingPayment(
        request: MassagePaymentRequestModel,
        decision: MassagePaymentStatus,
        notes: String,
        isCallerAdmin: Boolean
    ): Result<Unit> {
        val validation = MassagePaymentVerification.validateAdminDecision(request, decision, notes, isCallerAdmin)
        if (validation is MassagePaymentValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.message))
        }
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            db.runTransaction { tx ->
                val reqRef = db.collection("massage_payment_requests").document(request.requestId.ifBlank { request.id })
                val histRef = db.collection("massage_payment_history").document(request.requestId.ifBlank { request.id })
                val bookRef = db.collection("massage_bookings").document(request.bookingId)

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to decision.code,
                        "adminNotes" to notes.trim(),
                        "rejectionReason" to if (decision == MassagePaymentStatus.REJECTED) notes.trim() else "",
                        "reviewedByAdminUid" to adminUid,
                        "verifiedAt" to if (decision == MassagePaymentStatus.APPROVED) FieldValue.serverTimestamp() else null,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    histRef,
                    mapOf(
                        "status" to decision.code,
                        "adminNotes" to notes.trim(),
                        "verifiedAt" to if (decision == MassagePaymentStatus.APPROVED) FieldValue.serverTimestamp() else null,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (decision == MassagePaymentStatus.APPROVED) {
                    tx.update(
                        bookRef,
                        mapOf(
                            "paymentStatus" to MassageBookingPaymentStatus.PAID.code,
                            "bookingStatus" to MassageBookingStatus.PAID.code,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (decision == MassagePaymentStatus.REJECTED) {
                    tx.update(
                        bookRef,
                        mapOf(
                            "paymentStatus" to MassageBookingPaymentStatus.REJECTED.code,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            val auditBatch = db.batch()
            addAudit(auditBatch, adminUid, "PAYMENT_${decision.code}", "PAYMENT", request.requestId, "Booking ${request.bookingId} ₹${request.amountInr}: $notes")
            auditBatch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun processRefundRequest(
        refund: MassageRefundRequestModel,
        targetStatus: MassageRefundStatus,
        providerReference: String,
        adminNotes: String,
        isCallerAdmin: Boolean
    ): Result<Unit> {
        MassageRefundManager.validateAdminRefundTransition(targetStatus, providerReference, adminNotes, isCallerAdmin)
            .onFailure { return Result.failure(it) }
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("massage_refund_requests").document(refund.refundId.ifBlank { refund.id }),
                mapOf(
                    "status" to targetStatus.code,
                    "providerReference" to providerReference.trim(),
                    "adminNotes" to adminNotes.trim(),
                    "reviewedByAdminUid" to adminUid,
                    "processedAt" to if (targetStatus == MassageRefundStatus.REFUNDED) FieldValue.serverTimestamp() else null,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (targetStatus == MassageRefundStatus.REFUNDED) {
                batch.update(
                    db.collection("massage_bookings").document(refund.bookingId),
                    mapOf(
                        "bookingStatus" to MassageBookingStatus.REFUNDED.code,
                        "paymentStatus" to MassageBookingPaymentStatus.REFUNDED.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            addAudit(batch, adminUid, "REFUND_${targetStatus.code}", "REFUND", refund.refundId, "Ref=$providerReference | $adminNotes")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun moderateReport(report: MassageSafetyReportModel, status: String, notes: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("massage_reports").document(report.reportId.ifBlank { report.id }),
                mapOf(
                    "status" to status,
                    "adminNotes" to notes.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, adminUid, "MODERATE_REPORT_$status", "REPORT", report.reportId, notes)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun moderateReview(review: MassageReviewModel, visible: Boolean, notes: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("massage_reviews").document(review.reviewId.ifBlank { review.id }),
                mapOf(
                    "moderatedStatus" to if (visible) "VISIBLE" else "HIDDEN",
                    "moderationNotes" to notes.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, adminUid, if (visible) "SHOW_REVIEW" else "HIDE_REVIEW", "REVIEW", review.reviewId, notes)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminCancelOrUpdateBooking(booking: MassageBookingModel, newStatus: MassageBookingStatus, reason: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("massage_bookings").document(booking.bookingId),
                mapOf(
                    "bookingStatus" to newStatus.code,
                    "cancellationReason" to reason.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (newStatus in setOf(MassageBookingStatus.CANCELLED, MassageBookingStatus.REJECTED) && booking.slotLockId.isNotBlank()) {
                batch.update(db.collection("massage_slot_locks").document(booking.slotLockId), "status", "RELEASED")
            }
            addAudit(batch, adminUid, "ADMIN_BOOKING_${newStatus.code}", "BOOKING", booking.bookingId, reason)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveMassageSettings(
        settings: MassageSettingsModel,
        newQrImageUri: Uri?,
        context: Context?
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val resolvedQr = if (newQrImageUri != null && context != null) {
                val raw = context.contentResolver.openInputStream(newQrImageUri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Could not read QR image.")
                val fileName = "massage_qr_${System.currentTimeMillis()}.jpg"
                val ref = storage.reference.child("massage_admin/$fileName")
                ref.putBytes(raw, StorageMetadata.Builder().setContentType("image/jpeg").build()).await()
                ref.downloadUrl.await().toString()
            } else {
                settings.phonePeQrImageUrl
            }
            val payload = hashMapOf<String, Any>(
                "bookingsEnabled" to settings.bookingsEnabled,
                "phonePeUpiId" to settings.phonePeUpiId.trim(),
                "phonePeQrImageUrl" to resolvedQr.trim(),
                "phonePeReceiverLabel" to settings.phonePeReceiverLabel.trim(),
                "paymentInstructions" to settings.paymentInstructions.trim(),
                "cancellationPolicyText" to settings.cancellationPolicyText.trim(),
                "refundPolicyText" to settings.refundPolicyText.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(db.collection("massage_settings").document("config"), payload)
            addAudit(batch, adminUid, "UPDATE_MASSAGE_SETTINGS", "SETTINGS", "config", "bookingsEnabled=${settings.bookingsEnabled}, upi=${settings.phonePeUpiId}")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun addAudit(
        batch: com.google.firebase.firestore.WriteBatch,
        adminUid: String,
        actionType: String,
        targetType: String,
        targetId: String,
        summary: String
    ) {
        val logId = "mal_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        batch.set(
            db.collection("massage_admin_audit_logs").document(logId),
            mapOf(
                "logId" to logId,
                "adminUid" to adminUid,
                "actionType" to actionType,
                "targetType" to targetType,
                "targetId" to targetId,
                "summary" to summary.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }
}
