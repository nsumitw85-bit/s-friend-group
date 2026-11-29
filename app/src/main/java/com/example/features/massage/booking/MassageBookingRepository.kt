package com.example.features.massage.booking

import com.example.data.model.PublicProfile
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingPaymentPurpose
import com.example.features.massage.models.MassageBookingPaymentStatus
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.safety.MassageConsentManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Firestore transactional repository for Massage Bookings & Slot Locks.
 * Uses `massage_slot_locks/{lockId}` inside `runTransaction` to strictly prevent double-booking
 * and enforces BookingStatusManager + Firestore security rules on every status change.
 */
class MassageBookingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeCustomerBookings(customerUid: String): Flow<List<MassageBookingModel>> {
        if (customerUid.isBlank()) return flowOf(emptyList())
        return db.collection(COLLECTION_BOOKINGS)
            .whereEqualTo("customerUid", customerUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassageBookingModel::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }
    }

    fun observeProviderBookings(providerUid: String): Flow<List<MassageBookingModel>> {
        if (providerUid.isBlank()) return flowOf(emptyList())
        return db.collection(COLLECTION_BOOKINGS)
            .whereEqualTo("providerUid", providerUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassageBookingModel::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }
    }

    fun observeProviderBookedSlots(providerId: String): Flow<List<MassageBookingModel>> {
        if (providerId.isBlank()) return flowOf(emptyList())
        return db.collection(COLLECTION_SLOT_LOCKS)
            .whereEqualTo("providerId", providerId)
            .whereEqualTo("status", "LOCKED")
            .snapshots()
            .map { snap ->
                snap.documents.map { doc ->
                    MassageBookingModel(
                        bookingId = doc.getString("bookingId").orEmpty(),
                        providerId = doc.getString("providerId").orEmpty(),
                        bookingDate = doc.getString("bookingDate").orEmpty(),
                        bookingTime = doc.getString("bookingTime").orEmpty(),
                        bookingStatus = MassageBookingStatus.CONFIRMED.code
                    )
                }
            }
            .catch { emit(emptyList()) }
    }

    suspend fun createBooking(
        customer: PublicProfile,
        service: MassageServiceModel,
        provider: MassageProviderModel,
        bookingDate: String,
        bookingTime: String,
        serviceLocationType: String,
        consentAccepted: Boolean
    ): Result<MassageBookingModel> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))

        if (provider.userId == uid) {
            return Result.failure(IllegalArgumentException("You cannot book your own Massage service."))
        }
        if (!provider.accountActive ||
            (provider.verificationStatus != "VERIFIED" && provider.verificationStatus != "APPROVED")
        ) {
            return Result.failure(IllegalStateException("This provider is not currently verified for bookings."))
        }
        val isAdult = customer.age >= 18L
        val isMh = customer.state.equals("Maharashtra", ignoreCase = true)
        MassageConsentManager.validateBookingConsent(consentAccepted, isAdult, isMh)
            .onFailure { return Result.failure(it) }

        if (bookingDate.isBlank() || bookingTime.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select both booking date and time slot."))
        }

        val bookingId = "mb_${uid.take(6)}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val lockId = BookingAvailabilityManager.buildSlotLockId(provider.providerId, bookingDate, bookingTime)
        val initialStatus = MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION.code
        val confirmedLocation = "${provider.businessLocationLabel.ifBlank { service.serviceArea }}, ${service.city}, ${service.district}"

        val bookingPayload = hashMapOf<String, Any>(
            "bookingId" to bookingId,
            "customerUid" to uid,
            "customerName" to customer.displayName.ifBlank { "Member" }.take(60),
            "customerInternalId" to customer.displayUserId.ifBlank { customer.internalUserId }.take(24),
            "providerId" to provider.providerId,
            "providerUid" to provider.userId,
            "providerName" to provider.displayName.trim().take(80),
            "serviceId" to service.serviceId.ifBlank { service.id },
            "serviceName" to service.title.trim().take(100),
            "categoryName" to service.categoryName.trim().take(80),
            "bookingDate" to bookingDate.trim(),
            "bookingTime" to bookingTime.trim(),
            "durationMinutes" to service.durationMinutes,
            "serviceLocationType" to serviceLocationType,
            "serviceArea" to service.serviceArea.ifBlank { provider.serviceArea }.take(120),
            "confirmedLocationDetails" to confirmedLocation.take(200),
            "servicePriceInr" to service.priceInr,
            "paymentPurpose" to MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
            "paymentStatus" to MassageBookingPaymentStatus.UNPAID.code,
            "bookingStatus" to initialStatus,
            "slotLockId" to lockId,
            "suggestedDate" to "",
            "suggestedTime" to "",
            "cancellationPolicy" to service.cancellationPolicy.take(300),
            "cancellationReason" to "",
            "rescheduleNote" to "",
            "consentAccepted" to true,
            "reviewSubmitted" to false,
            "lastPaymentRequestId" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val lockPayload = hashMapOf<String, Any>(
            "lockId" to lockId,
            "bookingId" to bookingId,
            "customerUid" to uid,
            "providerUid" to provider.userId,
            "providerId" to provider.providerId,
            "bookingDate" to bookingDate.trim(),
            "bookingTime" to bookingTime.trim(),
            "status" to "LOCKED",
            "createdAt" to FieldValue.serverTimestamp()
        )

        return try {
            db.runTransaction { tx ->
                val lockRef = db.collection(COLLECTION_SLOT_LOCKS).document(lockId)
                val lockSnap = tx.get(lockRef)
                if (lockSnap.exists() && lockSnap.getString("status") == "LOCKED") {
                    throw IllegalStateException("This time slot is already reserved. Please select another available slot.")
                }
                val bookingRef = db.collection(COLLECTION_BOOKINGS).document(bookingId)
                tx.set(lockRef, lockPayload)
                tx.set(bookingRef, bookingPayload)
            }.await()

            Result.success(
                MassageBookingModel(
                    id = bookingId,
                    bookingId = bookingId,
                    customerUid = uid,
                    customerName = customer.displayName,
                    customerInternalId = customer.displayUserId,
                    providerId = provider.providerId,
                    providerUid = provider.userId,
                    providerName = provider.displayName,
                    serviceId = service.serviceId,
                    serviceName = service.title,
                    categoryName = service.categoryName,
                    bookingDate = bookingDate,
                    bookingTime = bookingTime,
                    durationMinutes = service.durationMinutes,
                    serviceLocationType = serviceLocationType,
                    serviceArea = service.serviceArea,
                    confirmedLocationDetails = confirmedLocation,
                    servicePriceInr = service.priceInr,
                    paymentPurpose = MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
                    paymentStatus = MassageBookingPaymentStatus.UNPAID.code,
                    bookingStatus = initialStatus,
                    slotLockId = lockId,
                    cancellationPolicy = service.cancellationPolicy,
                    consentAccepted = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelBookingByCustomer(booking: MassageBookingModel, reason: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (booking.customerUid != uid) return Result.failure(SecurityException("Unauthorized cancellation."))

        val current = MassageBookingStatus.fromCode(booking.bookingStatus)
        BookingStatusManager.canTransition(
            currentStatus = current,
            targetStatus = MassageBookingStatus.CANCELLED,
            actor = BookingActorRole.CUSTOMER,
            paymentStatus = booking.paymentStatus
        ).onFailure { return Result.failure(it) }

        return try {
            db.runTransaction { tx ->
                val bookingRef = db.collection(COLLECTION_BOOKINGS).document(booking.bookingId)
                tx.update(
                    bookingRef,
                    mapOf(
                        "bookingStatus" to MassageBookingStatus.CANCELLED.code,
                        "cancellationReason" to reason.trim().ifBlank { "Cancelled by customer" }.take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (booking.slotLockId.isNotBlank()) {
                    tx.update(db.collection(COLLECTION_SLOT_LOCKS).document(booking.slotLockId), "status", "RELEASED")
                }
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun requestRescheduleByCustomer(
        booking: MassageBookingModel,
        newDate: String,
        newTime: String,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (booking.customerUid != uid) return Result.failure(SecurityException("Unauthorized."))
        if (booking.paymentStatus == MassageBookingPaymentStatus.PAID.code) {
            return Result.failure(IllegalStateException("Contact support or provider for paid booking reschedules."))
        }
        val newLockId = BookingAvailabilityManager.buildSlotLockId(booking.providerId, newDate, newTime)
        return try {
            db.runTransaction { tx ->
                val newLockRef = db.collection(COLLECTION_SLOT_LOCKS).document(newLockId)
                val newLockSnap = tx.get(newLockRef)
                if (newLockSnap.exists() && newLockSnap.getString("status") == "LOCKED") {
                    throw IllegalStateException("Requested new slot is already occupied.")
                }
                if (booking.slotLockId.isNotBlank() && booking.slotLockId != newLockId) {
                    tx.update(db.collection(COLLECTION_SLOT_LOCKS).document(booking.slotLockId), "status", "RELEASED")
                }
                tx.set(
                    newLockRef,
                    mapOf(
                        "lockId" to newLockId,
                        "bookingId" to booking.bookingId,
                        "customerUid" to uid,
                        "providerUid" to booking.providerUid,
                        "providerId" to booking.providerId,
                        "bookingDate" to newDate,
                        "bookingTime" to newTime,
                        "status" to "LOCKED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    db.collection(COLLECTION_BOOKINGS).document(booking.bookingId),
                    mapOf(
                        "bookingDate" to newDate,
                        "bookingTime" to newTime,
                        "slotLockId" to newLockId,
                        "bookingStatus" to MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION.code,
                        "rescheduleNote" to note.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun providerAcceptBooking(booking: MassageBookingModel): Result<Unit> =
        providerTransition(booking, MassageBookingStatus.CONFIRMED, "")

    suspend fun providerRejectBooking(booking: MassageBookingModel, reason: String): Result<Unit> =
        providerTransition(booking, MassageBookingStatus.REJECTED, reason.ifBlank { "Slot unavailable" })

    suspend fun providerSuggestAlternativeTime(
        booking: MassageBookingModel,
        suggestedDate: String,
        suggestedTime: String,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (booking.providerUid != uid) return Result.failure(SecurityException("Unauthorized."))
        return try {
            db.collection(COLLECTION_BOOKINGS).document(booking.bookingId)
                .update(
                    mapOf(
                        "bookingStatus" to MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION.code,
                        "suggestedDate" to suggestedDate.trim(),
                        "suggestedTime" to suggestedTime.trim(),
                        "rescheduleNote" to note.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun providerMarkStarted(booking: MassageBookingModel): Result<Unit> =
        providerTransition(booking, MassageBookingStatus.IN_PROGRESS, "")

    suspend fun providerMarkCompleted(booking: MassageBookingModel): Result<Unit> =
        providerTransition(booking, MassageBookingStatus.COMPLETED, "")

    private suspend fun providerTransition(
        booking: MassageBookingModel,
        target: MassageBookingStatus,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (booking.providerUid != uid) return Result.failure(SecurityException("Unauthorized provider action."))

        BookingStatusManager.canTransition(
            currentStatus = MassageBookingStatus.fromCode(booking.bookingStatus),
            targetStatus = target,
            actor = BookingActorRole.PROVIDER,
            paymentStatus = booking.paymentStatus
        ).onFailure { return Result.failure(it) }

        return try {
            db.runTransaction { tx ->
                val updates = mutableMapOf<String, Any>(
                    "bookingStatus" to target.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (reason.isNotBlank()) {
                    updates["cancellationReason"] = reason.trim().take(240)
                }
                tx.update(db.collection(COLLECTION_BOOKINGS).document(booking.bookingId), updates)
                if (target in setOf(MassageBookingStatus.REJECTED, MassageBookingStatus.CANCELLED) &&
                    booking.slotLockId.isNotBlank()
                ) {
                    tx.update(db.collection(COLLECTION_SLOT_LOCKS).document(booking.slotLockId), "status", "RELEASED")
                }
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_BOOKINGS = "massage_bookings"
        const val COLLECTION_SLOT_LOCKS = "massage_slot_locks"
    }
}
