package com.example.features.massage.reviews

import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageReviewModel
import com.example.features.massage.safety.MassageSafetyRules
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for verified completed-booking Massage Reviews.
 * Uses deterministic ID `rev_{bookingId}` so one review per completed booking is strictly enforced.
 */
class MassageReviewRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeReviewsForProvider(providerId: String): Flow<List<MassageReviewModel>> =
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("providerId", providerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassageReviewModel::class.java)
                    .filter { it.moderatedStatus.equals("VISIBLE", ignoreCase = true) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    fun observeReviewsForService(serviceId: String): Flow<List<MassageReviewModel>> =
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("serviceId", serviceId)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassageReviewModel::class.java)
                    .filter { it.moderatedStatus.equals("VISIBLE", ignoreCase = true) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun submitReview(
        booking: MassageBookingModel,
        reviewerName: String,
        rating: Int,
        reviewText: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))

        MassageSafetyRules.validateReviewText(rating, reviewText).onFailure { return Result.failure(it) }

        val existing = runCatching {
            db.collection(COLLECTION_REVIEWS)
                .whereEqualTo("bookingId", booking.bookingId)
                .get()
                .await()
                .toObjects(MassageReviewModel::class.java)
        }.getOrDefault(emptyList())

        if (!MassageRatingManager.isEligibleForReview(booking, uid, existing)) {
            return Result.failure(IllegalStateException("Only completed Massage bookings without an existing review can be rated."))
        }

        val reviewId = "rev_${booking.bookingId}"
        val payload = hashMapOf<String, Any>(
            "reviewId" to reviewId,
            "bookingId" to booking.bookingId,
            "providerId" to booking.providerId,
            "serviceId" to booking.serviceId,
            "reviewerUid" to uid,
            "reviewerName" to reviewerName.ifBlank { "Member" }.take(60),
            "rating" to rating,
            "reviewText" to reviewText.trim().take(500),
            "moderatedStatus" to "VISIBLE",
            "moderationNotes" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection(COLLECTION_REVIEWS).document(reviewId).set(payload).await()
            recomputeProviderRating(booking.providerId)
            Result.success(reviewId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOwnReview(review: MassageReviewModel, newRating: Int, newText: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))
        if (review.reviewerUid != uid) {
            return Result.failure(SecurityException("You can only edit your own review."))
        }
        MassageSafetyRules.validateReviewText(newRating, newText).onFailure { return Result.failure(it) }
        return try {
            db.collection(COLLECTION_REVIEWS).document(review.reviewId.ifBlank { review.id })
                .update(
                    mapOf(
                        "rating" to newRating,
                        "reviewText" to newText.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            recomputeProviderRating(review.providerId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteOwnReview(review: MassageReviewModel): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))
        if (review.reviewerUid != uid) {
            return Result.failure(SecurityException("You can only delete your own review."))
        }
        return try {
            db.collection(COLLECTION_REVIEWS).document(review.reviewId.ifBlank { review.id }).delete().await()
            recomputeProviderRating(review.providerId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun recomputeProviderRating(providerId: String) {
        if (providerId.isBlank()) return
        runCatching {
            val all = db.collection(COLLECTION_REVIEWS)
                .whereEqualTo("providerId", providerId)
                .get()
                .await()
                .toObjects(MassageReviewModel::class.java)
            val (avg, count) = MassageRatingManager.calculateAverageRating(all)
            // Provider profile aggregates are updated by Cloud Function or Admin; ignore permission denied for customer callers.
            db.collection("massage_providers").document(providerId)
                .update(mapOf("ratingAverage" to avg, "reviewCount" to count))
                .await()
        }
    }

    companion object {
        const val COLLECTION_REVIEWS = "massage_reviews"
    }
}
