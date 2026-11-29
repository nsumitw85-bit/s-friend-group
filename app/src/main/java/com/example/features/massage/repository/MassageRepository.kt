package com.example.features.massage.repository

import com.example.features.massage.models.MassageProviderProfile
import com.example.features.massage.models.MassageReviewItem
import com.example.features.massage.models.MassageVerificationStatus
import com.example.features.massage.safety.MassageSafetyRules
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Isolated Firestore repository for the Massage Services module.
 * Reads/writes strictly to `massage_providers`, `massage_reviews`, and `massage_reports`.
 * Never modifies `premium_entitlements` or `premium_payment_requests`.
 */
class MassageRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeProviders(): Flow<List<MassageProviderProfile>> = callbackFlow {
        val reg = db.collection("massage_providers")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(MassageProviderProfile::class.java) }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeReviewsForProvider(providerId: String): Flow<List<MassageReviewItem>> = callbackFlow {
        val reg = db.collection("massage_reviews")
            .whereEqualTo("providerId", providerId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(MassageReviewItem::class.java) }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitProviderApplication(
        displayName: String,
        providerGender: String,
        district: String,
        city: String,
        bio: String,
        selectedCategories: List<String>,
        supportedClientGenders: List<String>,
        experienceYears: Int,
        startingFeeInr: Int
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        MassageSafetyRules.validateProviderApplicationText(
            displayName = displayName,
            bio = bio,
            district = district,
            state = "Maharashtra"
        ).onFailure { return Result.failure(it) }

        if (selectedCategories.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one official wellness massage category."))
        }
        if (supportedClientGenders.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one client gender preference."))
        }

        val providerId = "mp_${uid.take(8)}_${UUID.randomUUID().toString().take(6)}"
        val payload = hashMapOf(
            "providerId" to providerId,
            "userId" to uid,
            "displayName" to displayName.trim(),
            "providerGender" to providerGender.uppercase(),
            "district" to district.trim(),
            "city" to city.trim(),
            "state" to "Maharashtra",
            "bio" to bio.trim(),
            "serviceCategories" to selectedCategories,
            "supportedClientGenders" to supportedClientGenders.map { it.uppercase() },
            "experienceYears" to experienceYears.coerceIn(0, 50),
            "startingFeeInr" to startingFeeInr.coerceIn(299, 25000),
            // Strict security rule & workflow guard: new applicants always start as PENDING_REVIEW
            "verificationStatus" to MassageVerificationStatus.PENDING_REVIEW.code,
            "ratingAverage" to 0.0,
            "reviewCount" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            db.collection("massage_providers").document(providerId).set(payload).await()
            Result.success(providerId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitProviderSafetyReport(
        providerId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (reason.isBlank()) return Result.failure(IllegalArgumentException("Report reason is required."))
        val reportId = "mr_${UUID.randomUUID().toString().take(12)}"
        val payload = hashMapOf(
            "reportId" to reportId,
            "reporterUid" to uid,
            "providerId" to providerId,
            "reason" to reason.trim(),
            "details" to details.trim(),
            "status" to "OPEN",
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("massage_reports").document(reportId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
