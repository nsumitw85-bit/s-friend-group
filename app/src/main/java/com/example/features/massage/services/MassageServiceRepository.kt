package com.example.features.massage.services

import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.models.ServiceModerationStatus
import com.example.features.massage.safety.MassageSafetyRules
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Firestore repository for `massage_services`.
 * Public customer queries always enforce `active == true` and `moderatedStatus == APPROVED` to satisfy Firestore security rules.
 */
class MassageServiceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeApprovedServices(): Flow<List<MassageServiceModel>> =
        db.collection(COLLECTION_SERVICES)
            .whereEqualTo("active", true)
            .whereEqualTo("moderatedStatus", ServiceModerationStatus.APPROVED.code)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassageServiceModel::class.java)
                    .sortedWith(
                        compareByDescending<MassageServiceModel> { it.featured }
                            .thenByDescending { it.popularScore }
                            .thenByDescending { it.ratingAverage }
                    )
            }
            .catch { emit(emptyList()) }

    fun observeProviderOwnServices(providerUid: String): Flow<List<MassageServiceModel>> {
        if (providerUid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection(COLLECTION_SERVICES)
            .whereEqualTo("providerUserId", providerUid)
            .snapshots()
            .map { snap -> snap.toObjects(MassageServiceModel::class.java).sortedBy { it.title } }
            .catch { emit(emptyList()) }
    }

    suspend fun saveProviderService(
        existingServiceId: String?,
        providerId: String,
        providerName: String,
        categoryId: String,
        categoryName: String,
        title: String,
        description: String,
        durationMinutes: Int,
        priceInr: Int,
        serviceArea: String,
        district: String,
        city: String,
        serviceLocationTypes: List<String>,
        cancellationPolicy: String,
        active: Boolean = true
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))

        MassageSafetyRules.validateServiceListing(
            title = title,
            description = description,
            priceInr = priceInr,
            durationMinutes = durationMinutes,
            serviceArea = serviceArea
        ).onFailure { return Result.failure(it) }

        val serviceId = existingServiceId?.takeIf { it.isNotBlank() }
            ?: "ms_${uid.take(6)}_${UUID.randomUUID().toString().take(8)}"

        return try {
            val docRef = db.collection(COLLECTION_SERVICES).document(serviceId)
            val baseMap = hashMapOf<String, Any>(
                "serviceId" to serviceId,
                "providerId" to providerId,
                "providerUserId" to uid,
                "providerName" to providerName.trim(),
                "providerVerified" to true,
                "categoryId" to categoryId.trim(),
                "categoryName" to categoryName.trim(),
                "title" to title.trim(),
                "description" to description.trim(),
                "durationMinutes" to durationMinutes,
                "priceInr" to priceInr,
                "serviceArea" to serviceArea.trim(),
                "district" to district.trim(),
                "city" to city.trim(),
                "serviceLocationTypes" to serviceLocationTypes.ifEmpty { listOf("PROVIDER_BUSINESS_VENUE") },
                "cancellationPolicy" to cancellationPolicy.trim().ifBlank {
                    "Free cancellation at least 6 hours before session. Refunds subject to Admin review."
                },
                "safetyInfo" to "Strictly lawful, non-sexual wellness therapy. Private contact numbers are never shown publicly.",
                "active" to active,
                "moderatedStatus" to ServiceModerationStatus.APPROVED.code,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingServiceId.isNullOrBlank()) {
                baseMap["featured"] = false
                baseMap["popularScore"] = 0
                baseMap["ratingAverage"] = 0.0
                baseMap["reviewCount"] = 0
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap).await()
            } else {
                docRef.update(baseMap).await()
            }
            Result.success(serviceId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: String): Result<Unit> {
        return try {
            db.collection(COLLECTION_SERVICES).document(serviceId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_SERVICES = "massage_services"
    }
}
