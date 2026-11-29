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
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminSettings
import com.example.data.model.AppNotification
import com.example.data.model.ChatMessage
import com.example.data.model.DateInvitation
import com.example.data.model.DatingMatch
import com.example.data.model.DatingProfile
import com.example.data.model.PrivateUserData
import com.example.data.model.ProfileEditInput
import com.example.data.model.ProfileVerificationRequest
import com.example.data.model.PublicProfile
import com.example.data.model.RegistrationFormInput
import com.example.data.model.UserDirectoryProfile
import com.example.data.model.UserReport
import com.example.data.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.abs

class SFriendRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observeUserDocument(userId: String): Flow<UserDirectoryProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection(COLLECTION_USERS).document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserDirectoryProfile::class.java,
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

    fun observeOwnProfile(userId: String): Flow<PublicProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "profiles/$userId"
        val publicFlow = db.collection(COLLECTION_PROFILES).document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        PublicProfile::class.java,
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
        val userDocFlow = observeUserDocument(userId)
        emitAll(
            combine(publicFlow, userDocFlow) { publicProfile, userDoc ->
                publicProfile ?: userDoc?.toPublicProfile()
            }
        )
    }

    fun observePrivateUserData(userId: String): Flow<PrivateUserData?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "private_user_data/$userId"
        emitAll(
            db.collection(COLLECTION_PRIVATE_DATA).document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PrivateUserData::class.java,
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

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/notifications"
        emitAll(
            db.collection(COLLECTION_USERS).document(userId)
                .collection(SUBCOLLECTION_NOTIFICATIONS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAdminSettings(currentUserId: String): Flow<AdminSettings> = flow {
        require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
        val path = "admin_settings/$DOC_APP_CONFIG"
        emitAll(
            db.collection(COLLECTION_ADMIN_SETTINGS).document(DOC_APP_CONFIG)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AdminSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AdminSettings()
                    } else {
                        AdminSettings()
                    }
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.GET, path, currentUserId)
                    throw error
                }
        )
    }

    fun observeAdminAuditLogs(adminUserId: String): Flow<List<AdminAuditLog>> = flow {
        require(adminUserId.isNotBlank()) { "adminUserId must not be blank" }
        val path = COLLECTION_ADMIN_AUDIT_LOGS
        emitAll(
            db.collection(COLLECTION_ADMIN_AUDIT_LOGS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminAuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, adminUserId)
                    throw error
                }
        )
    }

    fun observeAllProfilesForAdmin(adminUserId: String): Flow<List<PublicProfile>> = flow {
        require(adminUserId.isNotBlank()) { "adminUserId must not be blank" }
        val path = COLLECTION_PROFILES
        emitAll(
            db.collection(COLLECTION_PROFILES)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, adminUserId)
                    throw error
                }
        )
    }

    suspend fun createMemberProfile(input: RegistrationFormInput): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "profiles/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            require(input.age >= AppConstants.MIN_ADULT_AGE && input.age <= 100) {
                "Only adults aged 18+ can register."
            }
            require(input.termsAccepted && input.privacyAccepted) {
                "Terms & Privacy Policy acceptance is required."
            }
            require(AppConstants.isValidIndianMobile(input.mobileNumber)) {
                "A valid 10-digit Indian (+91) mobile number is required."
            }

            val cleanFullName = input.fullName.trim().take(80)
            val cleanDisplayName = input.displayName.trim().ifBlank { cleanFullName }.take(40)
            val formattedPhone = AppConstants.formatIndianE164(input.mobileNumber)
            val phoneHash = AppConstants.hashPhoneNumber(formattedPhone)
            val internalUserId = AppConstants.generateInternalUserId(currentUid)
            val displayUserId = AppConstants.generateDisplayUserId(currentUid)
            val isPhoneVerifiedByFirebase = auth.currentUser?.phoneNumber == formattedPhone

            val cleanDistrict = input.district.trim().take(50)
            val cleanCity = input.city.trim().take(60)
            val cleanVillage = input.village.trim().take(60)
            val cleanCityOrVillage = buildLocationLabel(cleanCity, cleanVillage).ifBlank { cleanDistrict }
            val cleanOccupation = input.occupation.trim().ifBlank { "Member" }.take(80)
            val cleanBio = input.bio.trim().take(300)
            val cleanPhotoUri = input.photoUri?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val cleanDob = input.dateOfBirth.trim()
                .takeIf { AppConstants.calculateAgeFromIsoDate(it) != null }
                ?: AppConstants.estimateIsoDobFromAge(input.age)

            require(cleanFullName.length >= 2) { "Full name must be at least 2 characters." }
            require(cleanDisplayName.length >= 2) { "Display name must be at least 2 characters." }
            require(cleanDistrict.isNotEmpty() && cleanDistrict in AppConstants.MAHARASHTRA_DISTRICTS) {
                "Please select a valid Maharashtra district."
            }
            require(cleanCityOrVillage.isNotEmpty()) { "City or village is required." }

            val colorIndex = (abs(currentUid.hashCode()) % 8).toLong()
            val districtApprox = MaharashtraGeoHelper.districtCenter(cleanDistrict)

            val userDirectoryPayload = buildMap<String, Any> {
                put("userId", currentUid)
                put("internalUserId", internalUserId)
                put("displayUserId", displayUserId)
                put("fullName", cleanFullName)
                put("displayName", cleanDisplayName)
                put("age", input.age.toLong())
                put("gender", input.gender.code)
                put("district", cleanDistrict)
                put("cityOrVillage", cleanCityOrVillage)
                put("state", AppConstants.TARGET_STATE)
                put("bio", cleanBio)
                if (cleanPhotoUri != null) {
                    put("photoUri", cleanPhotoUri)
                }
                put("photoVisible", input.photoVisible)
                put("avatarColorIndex", colorIndex)
                put("verified18Plus", true)
                put("accountActive", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val publicPayload = buildMap<String, Any> {
                put("userId", currentUid)
                put("internalUserId", internalUserId)
                put("displayUserId", displayUserId)
                put("displayName", cleanDisplayName)
                put("age", input.age.toLong())
                put("city", cleanCity.ifBlank { cleanDistrict })
                put("village", cleanVillage)
                put("cityOrVillage", cleanCityOrVillage)
                put("district", cleanDistrict)
                put("state", AppConstants.TARGET_STATE)
                put("gender", input.gender.code)
                put("bio", cleanBio)
                put("friendshipPreference", input.friendshipPreference.code)
                put("photoVisible", input.photoVisible)
                if (cleanPhotoUri != null) {
                    put("photoUri", cleanPhotoUri)
                }
                put("avatarColorIndex", colorIndex)
                put("locationDiscoveryEnabled", true)
                if (districtApprox != null) {
                    put("approxLat", districtApprox.lat)
                    put("approxLng", districtApprox.lng)
                    put("locationSource", "DISTRICT_MANUAL")
                } else {
                    put("locationSource", "NONE")
                }
                put("onlineStatusVisible", true)
                put("premiumActive", false)
                put("accountActive", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val privatePayload = mapOf<String, Any>(
                "userId" to currentUid,
                "internalUserId" to internalUserId,
                "fullName" to cleanFullName,
                "mobileNumber" to formattedPhone,
                "mobileHash" to phoneHash,
                "mobileVerified" to isPhoneVerifiedByFirebase,
                "dateOfBirth" to cleanDob,
                "occupation" to cleanOccupation,
                "state" to AppConstants.TARGET_STATE,
                "district" to cleanDistrict,
                "city" to cleanCity.ifBlank { cleanDistrict },
                "village" to cleanVillage,
                "cityOrVillage" to cleanCityOrVillage,
                "termsAccepted" to true,
                "privacyAccepted" to true,
                "gpsConsentGranted" to input.gpsConsentGranted,
                "languageCode" to input.languageCode.takeIf { it in listOf("en", "mr", "hi") }.orEmpty().ifEmpty { "en" },
                "themeMode" to "SYSTEM",
                "notificationsEnabled" to true,
                "accountStatus" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val phoneRegistryPayload = mapOf<String, Any>(
                "userId" to currentUid,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val welcomeNotification = mapOf<String, Any>(
                "userId" to currentUid,
                "title" to "S Friend Group मध्ये स्वागत आहे!",
                "body" to "तुमचा युनिक सदस्य ID: $internalUserId ($cleanDistrict, महाराष्ट्र). तुमचा मोबाईल नंबर आणि खाजगी माहिती पूर्णपणे सुरक्षित आहे.",
                "category" to "SYSTEM",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            val userDocRef = db.collection(COLLECTION_USERS).document(currentUid)
            val profileRef = db.collection(COLLECTION_PROFILES).document(currentUid)
            val privateRef = db.collection(COLLECTION_PRIVATE_DATA).document(currentUid)
            val phoneRegRef = db.collection(COLLECTION_PHONE_REGISTRY).document(phoneHash)
            val notifRef = db.collection(COLLECTION_USERS).document(currentUid)
                .collection(SUBCOLLECTION_NOTIFICATIONS).document()

            batch.set(userDocRef, userDirectoryPayload)
            batch.set(profileRef, publicPayload)
            batch.set(privateRef, privatePayload)
            batch.set(phoneRegRef, phoneRegistryPayload)
            batch.set(notifRef, welcomeNotification)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, path)
            val friendly = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                IllegalStateException(
                    "Registration blocked: this mobile number may already belong to another account, or a required field failed validation.",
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

    suspend fun updateMemberProfile(input: ProfileEditInput): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "profiles/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            require(input.age >= AppConstants.MIN_ADULT_AGE && input.age <= 100) {
                "Age must be 18 years or older."
            }
            val cleanFullName = input.fullName.trim().take(80)
            val cleanDisplayName = input.displayName.trim().ifBlank { cleanFullName }.take(40)
            val cleanDistrict = input.district.trim().take(50)
            val cleanCity = input.city.trim().take(60)
            val cleanVillage = input.village.trim().take(60)
            val cleanCityOrVillage = buildLocationLabel(cleanCity, cleanVillage).ifBlank { cleanDistrict }
            val cleanBio = input.bio.trim().take(300)
            val cleanOccupation = input.occupation.trim().ifBlank { "Member" }.take(80)
            val cleanPhotoUri = input.photoUri?.trim()?.take(500)
            val cleanDob = input.dateOfBirth.trim()
                .takeIf { AppConstants.calculateAgeFromIsoDate(it) != null }
                ?: AppConstants.estimateIsoDobFromAge(input.age)

            require(cleanFullName.length >= 2) { "Full name must be at least 2 characters." }
            require(cleanDisplayName.length >= 2) { "Display name must be at least 2 characters." }
            require(cleanDistrict.isNotEmpty() && cleanDistrict in AppConstants.MAHARASHTRA_DISTRICTS) {
                "Please select a valid Maharashtra district."
            }
            require(cleanCityOrVillage.isNotEmpty()) { "City or village is required." }

            val districtApprox = MaharashtraGeoHelper.districtCenter(cleanDistrict)
            val displayUserId = AppConstants.generateDisplayUserId(currentUid)
            val publicUpdate = buildMap<String, Any> {
                put("displayUserId", displayUserId)
                put("displayName", cleanDisplayName)
                put("age", input.age.toLong())
                put("gender", input.gender.code)
                put("city", cleanCity.ifBlank { cleanDistrict })
                put("village", cleanVillage)
                put("cityOrVillage", cleanCityOrVillage)
                put("district", cleanDistrict)
                put("bio", cleanBio)
                put("friendshipPreference", input.friendshipPreference.code)
                put("photoVisible", input.photoVisible)
                if (!cleanPhotoUri.isNullOrEmpty()) {
                    put("photoUri", cleanPhotoUri)
                }
                put("locationDiscoveryEnabled", input.locationDiscoveryEnabled)
                if (input.locationDiscoveryEnabled && districtApprox != null) {
                    put("approxLat", districtApprox.lat)
                    put("approxLng", districtApprox.lng)
                    put("locationSource", "DISTRICT_MANUAL")
                } else if (!input.locationDiscoveryEnabled) {
                    put("locationSource", "NONE")
                }
                put("onlineStatusVisible", input.onlineStatusVisible)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val privateUpdate = mapOf<String, Any>(
                "fullName" to cleanFullName,
                "dateOfBirth" to cleanDob,
                "city" to cleanCity.ifBlank { cleanDistrict },
                "village" to cleanVillage,
                "cityOrVillage" to cleanCityOrVillage,
                "district" to cleanDistrict,
                "occupation" to cleanOccupation,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val userDocRef = db.collection(COLLECTION_USERS).document(currentUid)
            val userDocExists = runCatching { userDocRef.get().await().exists() }.getOrDefault(false)
            val privateRef = db.collection(COLLECTION_PRIVATE_DATA).document(currentUid)
            val privateExists = runCatching { privateRef.get().await().exists() }.getOrDefault(true)
            val profileRef = db.collection(COLLECTION_PROFILES).document(currentUid)
            val profileExists = runCatching { profileRef.get().await().exists() }.getOrDefault(true)

            val batch = db.batch()
            if (profileExists) {
                batch.update(profileRef, publicUpdate)
            }
            if (privateExists) {
                batch.update(privateRef, privateUpdate)
            }
            if (userDocExists) {
                val userDirUpdate = buildMap<String, Any> {
                    put("fullName", cleanFullName)
                    put("displayName", cleanDisplayName)
                    put("age", input.age.toLong())
                    put("gender", input.gender.code)
                    put("district", cleanDistrict)
                    put("cityOrVillage", cleanCityOrVillage)
                    put("bio", cleanBio)
                    if (!cleanPhotoUri.isNullOrEmpty()) {
                        put("photoUri", cleanPhotoUri)
                    }
                    put("photoVisible", input.photoVisible)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(userDocRef, userDirUpdate)
            } else {
                val colorIndex = (abs(currentUid.hashCode()) % 8).toLong()
                val userDirCreate = buildMap<String, Any> {
                    put("userId", currentUid)
                    put("internalUserId", AppConstants.generateInternalUserId(currentUid))
                    put("fullName", cleanFullName)
                    put("displayName", cleanDisplayName)
                    put("age", input.age.toLong())
                    put("gender", input.gender.code)
                    put("district", cleanDistrict)
                    put("cityOrVillage", cleanCityOrVillage)
                    put("state", AppConstants.TARGET_STATE)
                    put("bio", cleanBio)
                    if (!cleanPhotoUri.isNullOrEmpty()) {
                        put("photoUri", cleanPhotoUri)
                    }
                    put("photoVisible", input.photoVisible)
                    put("avatarColorIndex", colorIndex)
                    put("verified18Plus", true)
                    put("accountActive", true)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(userDocRef, userDirCreate)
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

    suspend fun updateUserPreferences(
        languageCode: String? = null,
        themeMode: String? = null,
        notificationsEnabled: Boolean? = null,
        hideNotificationPreviews: Boolean? = null,
        datingNotificationsEnabled: Boolean? = null,
        allowIncomingLikesVisibility: Boolean? = null,
        gpsConsentGranted: Boolean? = null,
        locationDiscoveryEnabled: Boolean? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "private_user_data/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val privateMap = buildMap<String, Any> {
                if (languageCode != null && languageCode in listOf("mr", "hi", "en")) {
                    put("languageCode", languageCode)
                }
                if (themeMode != null && themeMode in listOf("SYSTEM", "LIGHT", "DARK")) {
                    put("themeMode", themeMode)
                }
                if (notificationsEnabled != null) {
                    put("notificationsEnabled", notificationsEnabled)
                }
                if (hideNotificationPreviews != null) {
                    put("hideNotificationPreviews", hideNotificationPreviews)
                }
                if (datingNotificationsEnabled != null) {
                    put("datingNotificationsEnabled", datingNotificationsEnabled)
                }
                if (allowIncomingLikesVisibility != null) {
                    put("allowIncomingLikesVisibility", allowIncomingLikesVisibility)
                }
                if (gpsConsentGranted != null) {
                    put("gpsConsentGranted", gpsConsentGranted)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.update(db.collection(COLLECTION_PRIVATE_DATA).document(currentUid), privateMap)
            if (locationDiscoveryEnabled != null) {
                batch.update(
                    db.collection(COLLECTION_PROFILES).document(currentUid),
                    mapOf(
                        "locationDiscoveryEnabled" to locationDiscoveryEnabled,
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

    suspend fun updateUserDistrict(district: String): Result<Unit> {
        val cleanDistrict = district.trim().take(50)
        val uid = auth.currentUser?.uid
        val path = "profiles/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            require(cleanDistrict in AppConstants.MAHARASHTRA_DISTRICTS) {
                "Please select a valid Maharashtra district."
            }
            val approx = MaharashtraGeoHelper.districtCenter(cleanDistrict)
            val batch = db.batch()
            val profileRef = db.collection(COLLECTION_PROFILES).document(currentUid)
            val profileUpdate = buildMap<String, Any> {
                put("district", cleanDistrict)
                if (approx != null) {
                    put("approxLat", approx.lat)
                    put("approxLng", approx.lng)
                    put("locationSource", "DISTRICT_MANUAL")
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(profileRef, profileUpdate)
            batch.update(
                db.collection(COLLECTION_PRIVATE_DATA).document(currentUid),
                mapOf(
                    "district" to cleanDistrict,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val userDocRef = db.collection(COLLECTION_USERS).document(currentUid)
            if (runCatching { userDocRef.get().await().exists() }.getOrDefault(false)) {
                batch.update(
                    userDocRef,
                    mapOf(
                        "district" to cleanDistrict,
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/notifications/$notificationId"
        return try {
            val currentUid = requireUserId()
            require(notificationId.isNotBlank()) { "Notification ID must not be blank" }
            db.collection(COLLECTION_USERS).document(currentUid)
                .collection(SUBCOLLECTION_NOTIFICATIONS).document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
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

    suspend fun deactivateAccount(): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "private_user_data/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val userDocRef = db.collection(COLLECTION_USERS).document(currentUid)
            val userDocExists = runCatching { userDocRef.get().await().exists() }.getOrDefault(false)
            val datingRef = db.collection(DatingRepository.COLLECTION_DATING_PROFILES).document(currentUid)
            val datingExists = runCatching { datingRef.get().await().exists() }.getOrDefault(false)
            val batch = db.batch()
            batch.update(
                db.collection(COLLECTION_PROFILES).document(currentUid),
                mapOf(
                    "accountActive" to false,
                    "locationDiscoveryEnabled" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection(COLLECTION_PRIVATE_DATA).document(currentUid),
                mapOf(
                    "accountStatus" to "DEACTIVATED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (userDocExists) {
                batch.update(
                    userDocRef,
                    mapOf(
                        "accountActive" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (datingExists) {
                batch.update(
                    datingRef,
                    mapOf(
                        "datingActive" to false,
                        "discoveryEnabled" to false,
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

    suspend fun deleteAccountRecords(mobileHashHint: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "profiles/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val resolvedHash = mobileHashHint?.takeIf { it.isNotBlank() } ?: run {
                val snap = db.collection(COLLECTION_PRIVATE_DATA).document(currentUid).get().await()
                val storedHash = snap.getString("mobileHash")
                if (!storedHash.isNullOrBlank()) storedHash
                else snap.getString("mobileNumber")
                    ?.takeIf { AppConstants.isValidIndianMobile(it) }
                    ?.let { AppConstants.hashPhoneNumber(it) }
            }

            val notifDocs = db.collection(COLLECTION_USERS).document(currentUid)
                .collection(SUBCOLLECTION_NOTIFICATIONS).get().await()
            val blockDocs = db.collection(COLLECTION_USERS).document(currentUid)
                .collection(SUBCOLLECTION_BLOCKS).get().await()

            val shouldDeletePhoneRegistry = if (!resolvedHash.isNullOrBlank()) {
                try {
                    db.collection(COLLECTION_PHONE_REGISTRY).document(resolvedHash)
                        .get().await().exists()
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }

            val batch = db.batch()
            for (doc in notifDocs.documents) {
                batch.delete(doc.reference)
            }
            for (doc in blockDocs.documents) {
                batch.delete(doc.reference)
            }
            if (shouldDeletePhoneRegistry && !resolvedHash.isNullOrBlank()) {
                batch.delete(db.collection(COLLECTION_PHONE_REGISTRY).document(resolvedHash))
            }
            val datingRef = db.collection(DatingRepository.COLLECTION_DATING_PROFILES).document(currentUid)
            if (runCatching { datingRef.get().await().exists() }.getOrDefault(false)) {
                batch.delete(datingRef)
            }
            batch.delete(db.collection(COLLECTION_USERS).document(currentUid))
            batch.delete(db.collection(COLLECTION_PROFILES).document(currentUid))
            batch.delete(db.collection(COLLECTION_PRIVATE_DATA).document(currentUid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadAdminPhonePeQr(context: Context, imageUri: Uri): String {
        requireUserId()
        val (bytes, ext, mime) = withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(imageUri)
                ?: throw IllegalStateException("Could not read selected QR image.")
            val original = input.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalStateException("Invalid QR image file. Please select a PNG or JPG image.")
            val maxDim = 1280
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
            val pngOut = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 100, pngOut)
            var outBytes = pngOut.toByteArray()
            var fileExt = "png"
            var mimeType = "image/png"
            if (outBytes.size > 4_500_000) {
                val jpgOut = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, jpgOut)
                outBytes = jpgOut.toByteArray()
                fileExt = "jpg"
                mimeType = "image/jpeg"
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()
            require(outBytes.size <= 5 * 1024 * 1024) {
                "QR image must be 5 MB or smaller."
            }
            Triple(outBytes, fileExt, mimeType)
        }
        val ref = storage.reference.child("admin_payment/phonepe_qr_${System.currentTimeMillis()}.$ext")
        val metadata = StorageMetadata.Builder()
            .setContentType(mime)
            .build()
        ref.putBytes(bytes, metadata).await()
        return ref.downloadUrl.await().toString()
    }

    suspend fun saveAdminSettings(
        premiumPriceInr: Int,
        premiumDurationDays: Int,
        paymentRequestsEnabled: Boolean,
        maharashtraOnlyEnforced: Boolean,
        phonePeDisplayLabel: String,
        phonePeQrNote: String,
        phonePeUpiId: String = "",
        phonePeQrImageUrl: String = "",
        newQrImageUri: Uri? = null,
        context: Context? = null
    ): Result<Unit> {
        val path = "admin_settings/$DOC_APP_CONFIG"
        return try {
            val adminUid = requireUserId()
            require(premiumPriceInr in 1..10000) { "Premium price must be between ₹1 and ₹10,000" }
            require(premiumDurationDays in 1..365) { "Duration must be between 1 and 365 days" }

            val resolvedQrUrl = if (newQrImageUri != null && context != null) {
                uploadAdminPhonePeQr(context, newQrImageUri)
            } else {
                phonePeQrImageUrl.trim().take(1000)
            }

            val settingsPayload = mapOf<String, Any>(
                "appName" to AppConstants.APP_NAME,
                "premiumPriceInr" to premiumPriceInr.toLong(),
                "premiumDurationDays" to premiumDurationDays.toLong(),
                "paymentRequestsEnabled" to paymentRequestsEnabled,
                "maharashtraOnlyEnforced" to maharashtraOnlyEnforced,
                "phonePeDisplayLabel" to phonePeDisplayLabel.trim().take(120),
                "phonePeQrNote" to phonePeQrNote.trim().take(300),
                "phonePeUpiId" to phonePeUpiId.trim().take(100),
                "phonePeQrImageUrl" to resolvedQrUrl,
                "updatedByUid" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val auditPayload = mapOf<String, Any>(
                "adminUid" to adminUid,
                "action" to "UPDATE_APP_CONFIG",
                "targetUserId" to "",
                "summary" to "Updated payment & app config: ₹$premiumPriceInr / $premiumDurationDays days, UPI=${phonePeUpiId.trim().ifBlank { "none" }}, QR=${if (resolvedQrUrl.isNotBlank()) "uploaded" else "default"}, Payments=${if (paymentRequestsEnabled) "ON" else "OFF"}",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(db.collection(COLLECTION_ADMIN_SETTINGS).document(DOC_APP_CONFIG), settingsPayload)
            batch.set(db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document(), auditPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSafetyReportsForAdmin(adminUserId: String): Flow<List<UserReport>> = flow {
        require(adminUserId.isNotBlank()) { "adminUserId must not be blank" }
        val path = COLLECTION_REPORTS
        emitAll(
            db.collection(COLLECTION_REPORTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, adminUserId)
                    throw error
                }
        )
    }

    /**
     * Admin moderation read: strictly permitted by Firestore rules ONLY when conversation.reportedForReview == true.
     * Records an immutable AdminAuditLog entry for every inspection.
     */
    suspend fun fetchReportedConversationMessages(conversationId: String): Result<List<ChatMessage>> {
        val path = "conversations/$conversationId/messages"
        return try {
            val adminUid = requireUserId()
            require(conversationId.isNotBlank()) { "Conversation ID is required." }

            val convSnap = db.collection(COLLECTION_CONVERSATIONS).document(conversationId).get().await()
            val isReported = convSnap.getBoolean("reportedForReview") == true
            require(isReported) { "Conversation is not flagged for moderation review." }

            val messagesSnap = db.collection(COLLECTION_CONVERSATIONS)
                .document(conversationId)
                .collection(SUBCOLLECTION_MESSAGES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()

            val messages = messagesSnap.toObjects(
                ChatMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).reversed()

            val auditPayload = mapOf<String, Any>(
                "adminUid" to adminUid,
                "action" to "ADMIN_VIEW_REPORTED_CHAT",
                "targetUserId" to conversationId.take(128),
                "summary" to "Inspected reported conversation ($conversationId) for safety moderation (${messages.size} messages).",
                "createdAt" to FieldValue.serverTimestamp()
            )
            runCatching {
                db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document().set(auditPayload).await()
            }

            Result.success(messages)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun updateSafetyReportStatus(
        reportId: String,
        newStatus: String,
        adminNotes: String = ""
    ): Result<Unit> {
        val path = "$COLLECTION_REPORTS/$reportId"
        return try {
            val adminUid = requireUserId()
            require(reportId.isNotBlank()) { "Report ID is required." }
            require(newStatus in listOf("OPEN", "REVIEWED", "RESOLVED")) { "Invalid report status." }
            val cleanNotes = adminNotes.trim().take(400)

            val batch = db.batch()
            val reportRef = db.collection(COLLECTION_REPORTS).document(reportId)
            batch.update(
                reportRef,
                mapOf(
                    "status" to newStatus,
                    "adminNotes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document(),
                mapOf<String, Any>(
                    "adminUid" to adminUid,
                    "action" to "MODERATE_REPORT_$newStatus",
                    "targetUserId" to reportId.take(128),
                    "summary" to "Marked report $reportId as $newStatus${if (cleanNotes.isNotBlank()) ": $cleanNotes" else ""}".take(300),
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

    suspend fun suspendMemberAccount(
        targetUid: String,
        targetDisplayName: String,
        reason: String
    ): Result<Unit> {
        val path = "$COLLECTION_PRIVATE_DATA/$targetUid"
        return try {
            val adminUid = requireUserId()
            require(targetUid.isNotBlank()) { "Target UID is required." }

            val profileRef = db.collection(COLLECTION_PROFILES).document(targetUid)
            val userRef = db.collection(COLLECTION_USERS).document(targetUid)
            val privateRef = db.collection(COLLECTION_PRIVATE_DATA).document(targetUid)

            val profileExists = runCatching { profileRef.get().await().exists() }.getOrDefault(false)
            val userExists = runCatching { userRef.get().await().exists() }.getOrDefault(false)
            val privateExists = runCatching { privateRef.get().await().exists() }.getOrDefault(false)

            val batch = db.batch()
            if (profileExists) {
                batch.update(
                    profileRef,
                    mapOf(
                        "accountActive" to false,
                        "locationDiscoveryEnabled" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (userExists) {
                batch.update(
                    userRef,
                    mapOf(
                        "accountActive" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (privateExists) {
                batch.update(
                    privateRef,
                    mapOf(
                        "accountStatus" to "SUSPENDED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document(),
                mapOf<String, Any>(
                    "adminUid" to adminUid,
                    "action" to "ADMIN_SUSPEND_ACCOUNT",
                    "targetUserId" to targetUid.take(128),
                    "summary" to "Suspended account ${targetDisplayName.take(40)} ($targetUid): ${reason.trim().take(160)}".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val datingRef = db.collection(DatingRepository.COLLECTION_DATING_PROFILES).document(targetUid)
            if (runCatching { datingRef.get().await().exists() }.getOrDefault(false)) {
                batch.update(
                    datingRef,
                    mapOf(
                        "datingActive" to false,
                        "discoveryEnabled" to false,
                        "verified" to false,
                        "accountSuspended" to true,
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

    // --- Phase 5 Admin Dating Management & Selfie Verification Review ---

    fun observeAllDatingProfilesForAdmin(adminUserId: String): Flow<List<DatingProfile>> = flow {
        require(adminUserId.isNotBlank()) { "adminUserId must not be blank" }
        val path = DatingRepository.COLLECTION_DATING_PROFILES
        emitAll(
            db.collection(DatingRepository.COLLECTION_DATING_PROFILES)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DatingProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, adminUserId)
                    throw error
                }
        )
    }

    fun observeAllMatchesForAdmin(adminUserId: String): Flow<List<DatingMatch>> = flow {
        require(adminUserId.isNotBlank()) { "adminUserId must not be blank" }
        val path = DatingRepository.COLLECTION_MATCHES
        emitAll(
            db.collection(DatingRepository.COLLECTION_MATCHES)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DatingMatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, adminUserId)
                    throw error
                }
        )
    }

    fun observeAllDateInvitationsForAdmin(adminUserId: String): Flow<List<DateInvitation>> = flow {
        require(adminUserId.isNotBlank()) { "adminUserId must not be blank" }
        val path = DatingRepository.COLLECTION_DATING_INVITATIONS
        emitAll(
            db.collection(DatingRepository.COLLECTION_DATING_INVITATIONS)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DateInvitation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, adminUserId)
                    throw error
                }
        )
    }

    fun observePendingVerificationRequestsForAdmin(adminUserId: String): Flow<List<ProfileVerificationRequest>> = flow {
        require(adminUserId.isNotBlank()) { "adminUserId must not be blank" }
        val path = DatingRepository.COLLECTION_VERIFICATION_REQUESTS
        emitAll(
            db.collection(DatingRepository.COLLECTION_VERIFICATION_REQUESTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ProfileVerificationRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfAuthenticated(error, OperationType.LIST, path, adminUserId)
                    throw error
                }
        )
    }

    /**
     * Authorized Admin review of a user's private selfie verification request.
     * Grants `dating_profiles.verified = true` ONLY when explicitly approved,
     * deletes the private selfie photo per the retention policy, and records an AdminAuditLog.
     */
    suspend fun reviewVerificationRequest(
        request: ProfileVerificationRequest,
        approve: Boolean,
        adminNotes: String = ""
    ): Result<Unit> {
        val reqId = request.requestId.ifBlank { request.id }
        val path = "${DatingRepository.COLLECTION_VERIFICATION_REQUESTS}/$reqId"
        return try {
            val adminUid = requireUserId()
            require(reqId.isNotBlank() && request.userId.isNotBlank()) { "Invalid verification request." }
            val nextStatus = if (approve) VerificationStatus.APPROVED.code else VerificationStatus.REJECTED.code
            val cleanNotes = adminNotes.trim().take(300)

            // Best-effort purge of private selfie from Firebase Storage per retention policy
            if (request.selfiePhotoUrl.isNotBlank()) {
                runCatching {
                    FirebaseStorage.getInstance().getReferenceFromUrl(request.selfiePhotoUrl).delete().await()
                }
            }

            val reqRef = db.collection(DatingRepository.COLLECTION_VERIFICATION_REQUESTS).document(reqId)
            val datingRef = db.collection(DatingRepository.COLLECTION_DATING_PROFILES).document(request.userId)
            val datingExists = runCatching { datingRef.get().await().exists() }.getOrDefault(false)

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to nextStatus,
                    "reviewedByAdminUid" to adminUid,
                    "adminReviewNotes" to cleanNotes,
                    "selfiePhotoUrl" to "",
                    "selfieDeletedAfterReview" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (datingExists) {
                batch.update(
                    datingRef,
                    mapOf(
                        "verified" to approve,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection(COLLECTION_ADMIN_AUDIT_LOGS).document(),
                mapOf<String, Any>(
                    "adminUid" to adminUid,
                    "action" to if (approve) "ADMIN_APPROVE_DATING_VERIFICATION" else "ADMIN_REJECT_DATING_VERIFICATION",
                    "targetUserId" to request.userId.take(128),
                    "summary" to "Verification $nextStatus for ${request.displayName.take(40)} (selfie purged). ${cleanNotes.take(120)}".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection(COLLECTION_USERS).document(request.userId)
                    .collection(SUBCOLLECTION_NOTIFICATIONS).document(),
                mapOf<String, Any>(
                    "userId" to request.userId,
                    "senderUid" to adminUid,
                    "title" to if (approve) "Dating Profile Verified!" else "Verification Update",
                    "body" to if (approve) {
                        "Your S Friend Group dating profile is now Verified. Your verification selfie has been deleted per our privacy policy."
                    } else {
                        "Your selfie verification could not be approved${if (cleanNotes.isNotBlank()) ": $cleanNotes" else ""}. Your selfie was deleted; you may submit a clear photo again."
                    },
                    "category" to "DATING",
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
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun buildLocationLabel(city: String, village: String): String {
        val parts = listOf(village, city).filter { it.isNotBlank() }
        return parts.joinToString(", ").take(80)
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
        const val COLLECTION_PROFILES = "profiles"
        const val COLLECTION_PRIVATE_DATA = "private_user_data"
        const val COLLECTION_PHONE_REGISTRY = "phone_registry"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_REPORTS = "reports"
        const val COLLECTION_CONVERSATIONS = "conversations"
        const val SUBCOLLECTION_MESSAGES = "messages"
        const val SUBCOLLECTION_NOTIFICATIONS = "notifications"
        const val SUBCOLLECTION_BLOCKS = "blocks"
        const val COLLECTION_ADMIN_SETTINGS = "admin_settings"
        const val COLLECTION_ADMIN_AUDIT_LOGS = "admin_audit_logs"
        const val DOC_APP_CONFIG = "app_config"
    }
}
