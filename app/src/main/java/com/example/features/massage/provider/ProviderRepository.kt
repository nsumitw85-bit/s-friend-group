package com.example.features.massage.provider

import android.content.Context
import android.net.Uri
import com.example.features.massage.models.MassageProviderApplication
import com.example.features.massage.models.MassageProviderAvailability
import com.example.features.massage.models.MassageProviderDocument
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageVerificationStatus
import com.example.features.massage.models.ProviderApplicationStatus
import com.example.features.massage.safety.MassageSafetyRules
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
 * Complete Provider Registration, Document Upload, Profile Editing, and Availability repository.
 * Enforces Firestore & Storage security rules: verified-only public directory, Maharashtra 18+,
 * and zero public exposure of private phone numbers or residential addresses.
 */
class ProviderRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    fun observeVerifiedProviders(): Flow<List<MassageProviderModel>> =
        db.collection(COLLECTION_PROVIDERS)
            .whereIn("verificationStatus", listOf(MassageVerificationStatus.VERIFIED.code, "APPROVED"))
            .whereEqualTo("accountActive", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassageProviderModel::class.java)
                    .sortedWith(
                        compareByDescending<MassageProviderModel> { it.ratingAverage }
                            .thenByDescending { it.reviewCount }
                    )
            }
            .catch { emit(emptyList()) }

    fun observeOwnProviderProfile(uid: String): Flow<MassageProviderModel?> {
        if (uid.isBlank()) return flowOf(null)
        return db.collection(COLLECTION_PROVIDERS)
            .whereEqualTo("userId", uid)
            .limit(1)
            .snapshots()
            .map { snap -> snap.toObjects(MassageProviderModel::class.java).firstOrNull() }
            .catch { emit(null) }
    }

    fun observeOwnApplication(uid: String): Flow<MassageProviderApplication?> {
        if (uid.isBlank()) return flowOf(null)
        return db.collection(COLLECTION_APPLICATIONS)
            .whereEqualTo("userId", uid)
            .limit(1)
            .snapshots()
            .map { snap -> snap.toObjects(MassageProviderApplication::class.java).firstOrNull() }
            .catch { emit(null) }
    }

    fun observeOwnDocuments(uid: String): Flow<List<MassageProviderDocument>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection(COLLECTION_DOCUMENTS)
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(MassageProviderDocument::class.java) }
            .catch { emit(emptyList()) }
    }

    fun observeAvailability(providerId: String): Flow<MassageProviderAvailability?> {
        if (providerId.isBlank()) return flowOf(null)
        return db.collection(COLLECTION_AVAILABILITY)
            .document(providerId)
            .snapshots()
            .map { snap -> snap.toObject(MassageProviderAvailability::class.java) }
            .catch { emit(null) }
    }

    suspend fun uploadProviderPhoto(context: Context, uri: Uri): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val bytes = readValidImageBytes(context, uri)
            val fileName = "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val ref = storage.reference.child("massage_provider_photos/$uid/$fileName")
            val metadata = StorageMetadata.Builder().setContentType("image/jpeg").build()
            ref.putBytes(bytes, metadata).await()
            val url = ref.downloadUrl.await().toString()
            Result.success(url)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadQualificationDocument(
        context: Context,
        uri: Uri,
        applicationId: String,
        providerId: String,
        docType: String,
        title: String
    ): Result<MassageProviderDocument> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val bytes = readValidImageBytes(context, uri)
            val fileName = "doc_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val ref = storage.reference.child("massage_provider_docs/$uid/$fileName")
            val metadata = StorageMetadata.Builder().setContentType("image/jpeg").build()
            ref.putBytes(bytes, metadata).await()
            val url = ref.downloadUrl.await().toString()

            val docId = "mpd_${uid.take(6)}_${UUID.randomUUID().toString().take(8)}"
            val payload = hashMapOf<String, Any>(
                "docId" to docId,
                "applicationId" to applicationId,
                "providerId" to providerId,
                "userId" to uid,
                "docType" to docType.trim().ifBlank { "TRAINING_CERTIFICATE" },
                "title" to title.trim().ifBlank { "Qualification Certificate" }.take(100),
                "storageUrl" to url.take(1000),
                "verificationStatus" to "PENDING",
                "adminNotes" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_DOCUMENTS).document(docId).set(payload).await()
            Result.success(
                MassageProviderDocument(
                    id = docId,
                    docId = docId,
                    applicationId = applicationId,
                    providerId = providerId,
                    userId = uid,
                    docType = docType,
                    title = title,
                    storageUrl = url,
                    verificationStatus = "PENDING"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveOrSubmitApplication(
        existingApplication: MassageProviderApplication?,
        fullName: String,
        displayName: String,
        photoUrl: String,
        mobileVerified: Boolean,
        email: String,
        city: String,
        district: String,
        serviceArea: String,
        providerGender: String,
        supportedClientGenders: List<String>,
        experienceYears: Int,
        qualifications: String,
        description: String,
        servicesOffered: List<String>,
        startingPriceInr: Int,
        availabilitySummary: String,
        documentUrls: List<String>,
        submitForReview: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))

        if (submitForReview) {
            MassageSafetyRules.validateProviderApplicationText(
                displayName = displayName,
                bio = description,
                district = district,
                state = "Maharashtra"
            ).onFailure { return Result.failure(it) }

            if (fullName.trim().length < 2) {
                return Result.failure(IllegalArgumentException("Full legal name is required."))
            }
            if (city.isBlank() || serviceArea.isBlank()) {
                return Result.failure(IllegalArgumentException("City and service area / locality are required."))
            }
            if (MassageSafetyRules.containsPersonalPhoneNumber(serviceArea) ||
                MassageSafetyRules.containsPrivateAddressHint(serviceArea)
            ) {
                return Result.failure(IllegalArgumentException("Use only commercial locality/area; never expose home address or mobile number."))
            }
            if (servicesOffered.isEmpty()) {
                return Result.failure(IllegalArgumentException("Select at least one lawful wellness service category."))
            }
            if (supportedClientGenders.isEmpty()) {
                return Result.failure(IllegalArgumentException("Select supported client gender preferences."))
            }
            if (startingPriceInr !in 199..50000) {
                return Result.failure(IllegalArgumentException("Pricing must be between ₹199 and ₹50,000."))
            }
        }

        val appId = existingApplication?.applicationId?.takeIf { it.isNotBlank() } ?: "mpa_$uid"
        val providerId = existingApplication?.providerId?.takeIf { it.isNotBlank() } ?: "mp_$uid"
        val targetAppStatus = if (submitForReview) ProviderApplicationStatus.SUBMITTED.code else ProviderApplicationStatus.DRAFT.code
        val targetProvStatus = if (submitForReview) MassageVerificationStatus.PENDING_REVIEW.code else "DRAFT"

        val appPayload = hashMapOf<String, Any>(
            "applicationId" to appId,
            "userId" to uid,
            "providerId" to providerId,
            "fullName" to fullName.trim().take(100),
            "displayName" to displayName.trim().take(80),
            "photoUrl" to photoUrl.trim().take(1000),
            "mobileVerified" to mobileVerified,
            "email" to email.trim().take(120),
            "city" to city.trim().take(60),
            "district" to district.trim().take(60),
            "serviceArea" to serviceArea.trim().take(120),
            "state" to "Maharashtra",
            "providerGender" to providerGender.uppercase(),
            "supportedClientGenders" to supportedClientGenders.map { it.uppercase() },
            "experienceYears" to experienceYears.coerceIn(0, 50),
            "qualifications" to qualifications.trim().take(300),
            "description" to description.trim().take(600),
            "servicesOffered" to servicesOffered,
            "servicePricingSummary" to "Starting ₹$startingPriceInr",
            "startingPriceInr" to startingPriceInr.coerceIn(199, 50000),
            "availabilitySummary" to availabilitySummary.trim().take(160),
            "documentUrls" to documentUrls,
            "status" to targetAppStatus,
            "rejectionReason" to "",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingApplication == null) {
            appPayload["createdAt"] = FieldValue.serverTimestamp()
        }

        return try {
            val appRef = db.collection(COLLECTION_APPLICATIONS).document(appId)
            val existingAppDoc = appRef.get().await()
            if (existingAppDoc.exists()) {
                appRef.update(appPayload).await()
            } else {
                appPayload["createdAt"] = FieldValue.serverTimestamp()
                appRef.set(appPayload).await()
            }

            if (submitForReview) {
                val provRef = db.collection(COLLECTION_PROVIDERS).document(providerId)
                val existingProv = provRef.get().await()
                if (!existingProv.exists()) {
                    val provPayload = hashMapOf<String, Any>(
                        "providerId" to providerId,
                        "userId" to uid,
                        "displayName" to displayName.trim().take(80),
                        "photoUrl" to photoUrl.trim().take(1000),
                        "mobileVerified" to mobileVerified,
                        "providerGender" to providerGender.uppercase(),
                        "district" to district.trim().take(60),
                        "city" to city.trim().take(60),
                        "serviceArea" to serviceArea.trim().take(120),
                        "state" to "Maharashtra",
                        "experienceYears" to experienceYears.coerceIn(0, 50),
                        "qualifications" to qualifications.trim().take(300),
                        "bio" to description.trim().take(600),
                        "serviceCategories" to servicesOffered,
                        "supportedClientGenders" to supportedClientGenders.map { it.uppercase() },
                        "businessLocationLabel" to "${serviceArea.trim()}, ${city.trim()}".take(120),
                        "startingFeeInr" to startingPriceInr.coerceIn(199, 50000),
                        "verificationStatus" to targetProvStatus,
                        "accountActive" to true,
                        "ratingAverage" to 0.0,
                        "reviewCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    provRef.set(provPayload).await()
                } else {
                    provRef.update(
                        mapOf(
                            "displayName" to displayName.trim().take(80),
                            "photoUrl" to photoUrl.trim().take(1000),
                            "district" to district.trim().take(60),
                            "city" to city.trim().take(60),
                            "serviceArea" to serviceArea.trim().take(120),
                            "experienceYears" to experienceYears.coerceIn(0, 50),
                            "qualifications" to qualifications.trim().take(300),
                            "bio" to description.trim().take(600),
                            "serviceCategories" to servicesOffered,
                            "supportedClientGenders" to supportedClientGenders.map { it.uppercase() },
                            "startingFeeInr" to startingPriceInr.coerceIn(199, 50000),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(appId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateVerifiedProviderProfile(
        provider: MassageProviderModel,
        displayName: String,
        city: String,
        district: String,
        serviceArea: String,
        qualifications: String,
        bio: String,
        businessLocationLabel: String,
        startingFeeInr: Int,
        photoUrl: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (provider.userId != uid) return Result.failure(SecurityException("Unauthorized profile edit."))

        MassageSafetyRules.validateProviderApplicationText(
            displayName = displayName,
            bio = bio,
            district = district,
            state = "Maharashtra"
        ).onFailure { return Result.failure(it) }

        if (MassageSafetyRules.containsPersonalPhoneNumber(serviceArea) ||
            MassageSafetyRules.containsPersonalPhoneNumber(businessLocationLabel) ||
            MassageSafetyRules.containsPrivateAddressHint(serviceArea)
        ) {
            return Result.failure(IllegalArgumentException("Do not expose private mobile numbers or residential flat/house addresses."))
        }

        return try {
            db.collection(COLLECTION_PROVIDERS).document(provider.providerId)
                .update(
                    mapOf(
                        "displayName" to displayName.trim().take(80),
                        "city" to city.trim().take(60),
                        "district" to district.trim().take(60),
                        "serviceArea" to serviceArea.trim().take(120),
                        "qualifications" to qualifications.trim().take(300),
                        "bio" to bio.trim().take(600),
                        "businessLocationLabel" to businessLocationLabel.trim().take(140),
                        "startingFeeInr" to startingFeeInr.coerceIn(199, 50000),
                        "photoUrl" to photoUrl.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveAvailability(
        providerId: String,
        workingDays: List<String>,
        timeSlots: List<String>,
        blockedDates: List<String>,
        slotDurationMinutes: Int,
        active: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val payload = hashMapOf<String, Any>(
            "availabilityId" to providerId,
            "providerId" to providerId,
            "userId" to uid,
            "workingDays" to workingDays.ifEmpty { listOf("MON", "TUE", "WED", "THU", "FRI", "SAT") },
            "timeSlots" to timeSlots.ifEmpty { listOf("09:00 AM", "10:30 AM", "12:00 PM", "02:00 PM", "04:00 PM", "06:00 PM") },
            "blockedDates" to blockedDates,
            "slotDurationMinutes" to slotDurationMinutes.coerceIn(15, 240),
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection(COLLECTION_AVAILABILITY).document(providerId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun readValidImageBytes(context: Context, uri: Uri): ByteArray {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read selected image.")
        require(raw.size <= 5 * 1024 * 1024) { "Image must be 5 MB or smaller." }
        return raw
    }

    companion object {
        const val COLLECTION_PROVIDERS = "massage_providers"
        const val COLLECTION_APPLICATIONS = "massage_provider_applications"
        const val COLLECTION_DOCUMENTS = "massage_provider_documents"
        const val COLLECTION_AVAILABILITY = "massage_availability"
    }
}
