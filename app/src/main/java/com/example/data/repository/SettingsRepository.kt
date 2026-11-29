package com.example.data.repository

import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.NotificationPreferencesDoc
import com.example.data.model.PrivacyPreferencesDoc
import com.example.data.model.ProfileVisibilityOption
import com.example.data.model.ThemeModePreference
import com.example.data.model.UserBlock
import com.example.data.model.UserSettingsDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SettingsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun observeUserSettings(uid: String): Flow<UserSettingsDoc> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        emitAll(
            db.collection(COLLECTION_USER_SETTINGS).document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserSettingsDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserSettingsDoc(userId = uid)
                    } else {
                        UserSettingsDoc(userId = uid)
                    }
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.GET, "$COLLECTION_USER_SETTINGS/$uid", uid)
                    throw e
                }
        )
    }

    fun observePrivacyPreferences(uid: String): Flow<PrivacyPreferencesDoc> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        emitAll(
            db.collection(COLLECTION_PRIVACY_PREFERENCES).document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            PrivacyPreferencesDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: PrivacyPreferencesDoc(userId = uid)
                    } else {
                        PrivacyPreferencesDoc(userId = uid)
                    }
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.GET, "$COLLECTION_PRIVACY_PREFERENCES/$uid", uid)
                    throw e
                }
        )
    }

    fun observeNotificationPreferences(uid: String): Flow<NotificationPreferencesDoc> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        emitAll(
            db.collection(COLLECTION_NOTIFICATION_PREFERENCES).document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            NotificationPreferencesDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: NotificationPreferencesDoc(userId = uid)
                    } else {
                        NotificationPreferencesDoc(userId = uid)
                    }
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.GET, "$COLLECTION_NOTIFICATION_PREFERENCES/$uid", uid)
                    throw e
                }
        )
    }

    fun observeBlockedUsers(uid: String): Flow<List<UserBlock>> = flow {
        require(uid.isNotBlank()) { "uid must not be blank" }
        emitAll(
            db.collection("users").document(uid).collection("blocks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { e ->
                    logFlowErrorIfAuthenticated(e, OperationType.LIST, "users/$uid/blocks", uid)
                    throw e
                }
        )
    }

    suspend fun saveLanguagePreference(
        language: AppLanguage,
        fallbackTheme: ThemeModePreference = ThemeModePreference.SYSTEM
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_LANGUAGE_PREFS/${uid ?: "anon"}"
        return try {
            val currentUid = requireUserId()
            val settingsRef = db.collection(COLLECTION_USER_SETTINGS).document(currentUid)
            val existingSnap = runCatching { settingsRef.get().await() }.getOrNull()
            val existingTheme = existingSnap?.getString("themeMode")
                ?.takeIf { it in listOf("SYSTEM", "LIGHT", "DARK") }
                ?: fallbackTheme.code

            val batch = db.batch()
            batch.set(
                db.collection(COLLECTION_LANGUAGE_PREFS).document(currentUid),
                mapOf(
                    "userId" to currentUid,
                    "languageCode" to language.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            batch.set(
                settingsRef,
                mapOf(
                    "userId" to currentUid,
                    "languageCode" to language.code,
                    "themeMode" to existingTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            val privateRef = db.collection("private_user_data").document(currentUid)
            if (runCatching { privateRef.get().await().exists() }.getOrDefault(false)) {
                batch.update(
                    privateRef,
                    mapOf(
                        "languageCode" to language.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveThemePreference(
        theme: ThemeModePreference,
        fallbackLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_THEME_PREFS/${uid ?: "anon"}"
        return try {
            val currentUid = requireUserId()
            val settingsRef = db.collection(COLLECTION_USER_SETTINGS).document(currentUid)
            val existingSnap = runCatching { settingsRef.get().await() }.getOrNull()
            val existingLang = existingSnap?.getString("languageCode")
                ?.takeIf { it in listOf("en", "mr", "hi") }
                ?: fallbackLanguage.code

            val batch = db.batch()
            batch.set(
                db.collection(COLLECTION_THEME_PREFS).document(currentUid),
                mapOf(
                    "userId" to currentUid,
                    "themeMode" to theme.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            batch.set(
                settingsRef,
                mapOf(
                    "userId" to currentUid,
                    "languageCode" to existingLang,
                    "themeMode" to theme.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            val privateRef = db.collection("private_user_data").document(currentUid)
            if (runCatching { privateRef.get().await().exists() }.getOrDefault(false)) {
                batch.update(
                    privateRef,
                    mapOf(
                        "themeMode" to theme.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePrivacyPreferences(
        prefs: PrivacyPreferencesDoc,
        gpsConsentGranted: Boolean? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_PRIVACY_PREFERENCES/${uid ?: "anon"}"
        return try {
            val currentUid = requireUserId()
            val visibility = ProfileVisibilityOption.fromCode(prefs.profileVisibility).code
            val batch = db.batch()

            batch.set(
                db.collection(COLLECTION_PRIVACY_PREFERENCES).document(currentUid),
                mapOf(
                    "userId" to currentUid,
                    "profileVisibility" to visibility,
                    "onlineStatusVisible" to prefs.onlineStatusVisible,
                    "lastSeenVisible" to prefs.lastSeenVisible,
                    "profileVisitorsVisible" to prefs.profileVisitorsVisible,
                    "allowIncomingLikesVisibility" to prefs.allowIncomingLikesVisibility,
                    "datingProfileVisible" to prefs.datingProfileVisible,
                    "locationDiscoveryEnabled" to prefs.locationDiscoveryEnabled,
                    "contactSharingConsentOnly" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            val profileRef = db.collection("profiles").document(currentUid)
            if (runCatching { profileRef.get().await().exists() }.getOrDefault(false)) {
                batch.update(
                    profileRef,
                    mapOf(
                        "profileVisibility" to visibility,
                        "onlineStatusVisible" to prefs.onlineStatusVisible,
                        "locationDiscoveryEnabled" to prefs.locationDiscoveryEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val privateRef = db.collection("private_user_data").document(currentUid)
            if (runCatching { privateRef.get().await().exists() }.getOrDefault(false)) {
                val privateMap = buildMap<String, Any> {
                    put("allowIncomingLikesVisibility", prefs.allowIncomingLikesVisibility)
                    if (gpsConsentGranted != null) {
                        put("gpsConsentGranted", gpsConsentGranted)
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(privateRef, privateMap)
            }

            val datingRef = db.collection("dating_profiles").document(currentUid)
            if (runCatching { datingRef.get().await().exists() }.getOrDefault(false)) {
                batch.update(
                    datingRef,
                    mapOf(
                        "showIncomingLikesConsent" to prefs.allowIncomingLikesVisibility,
                        "datingActive" to prefs.datingProfileVisible,
                        "discoveryEnabled" to (prefs.datingProfileVisible && visibility != ProfileVisibilityOption.HIDDEN.code),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLocationSettings(
        district: String,
        city: String,
        village: String,
        preferredDistanceKm: Int,
        locationDiscoveryEnabled: Boolean,
        gpsConsentGranted: Boolean? = null
    ): Result<Unit> {
        val cleanDistrict = district.trim().take(50)
        val cleanCity = city.trim().take(60).ifBlank { cleanDistrict }
        val cleanVillage = village.trim().take(60)
        val cleanCityOrVillage = if (cleanVillage.isNotBlank() && cleanVillage != cleanCity) {
            "$cleanCity ($cleanVillage)".take(80)
        } else {
            cleanCity.take(80)
        }
        val uid = auth.currentUser?.uid
        val path = "profiles/${uid ?: "anon"}"
        return try {
            val currentUid = requireUserId()
            require(cleanDistrict in AppConstants.MAHARASHTRA_DISTRICTS) {
                "Please select a valid Maharashtra district."
            }
            val safeDistanceKm = if (preferredDistanceKm in listOf(0, 5, 10, 25, 50, 100)) {
                preferredDistanceKm
            } else 0
            val approx = MaharashtraGeoHelper.districtCenter(cleanDistrict)
            val batch = db.batch()

            val profileRef = db.collection("profiles").document(currentUid)
            if (runCatching { profileRef.get().await().exists() }.getOrDefault(false)) {
                val pUpdate = buildMap<String, Any> {
                    put("district", cleanDistrict)
                    put("city", cleanCity)
                    put("village", cleanVillage)
                    put("cityOrVillage", cleanCityOrVillage)
                    put("locationDiscoveryEnabled", locationDiscoveryEnabled)
                    if (approx != null) {
                        put("approxLat", approx.lat)
                        put("approxLng", approx.lng)
                        put("locationSource", "DISTRICT_MANUAL")
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(profileRef, pUpdate)
            }

            val privateRef = db.collection("private_user_data").document(currentUid)
            if (runCatching { privateRef.get().await().exists() }.getOrDefault(false)) {
                val privMap = buildMap<String, Any> {
                    put("district", cleanDistrict)
                    put("city", cleanCity)
                    put("village", cleanVillage)
                    put("cityOrVillage", cleanCityOrVillage)
                    put("preferredDistanceKm", safeDistanceKm.toLong())
                    if (gpsConsentGranted != null) {
                        put("gpsConsentGranted", gpsConsentGranted)
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(privateRef, privMap)
            }

            val usersRef = db.collection("users").document(currentUid)
            if (runCatching { usersRef.get().await().exists() }.getOrDefault(false)) {
                batch.update(
                    usersRef,
                    mapOf(
                        "district" to cleanDistrict,
                        "cityOrVillage" to cleanCityOrVillage,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val privacyRef = db.collection(COLLECTION_PRIVACY_PREFERENCES).document(currentUid)
            val existingVis = runCatching { privacyRef.get().await().getString("profileVisibility") }.getOrNull()
                ?.takeIf { it in listOf("PUBLIC", "LIMITED", "HIDDEN") }
                ?: ProfileVisibilityOption.PUBLIC.code
            batch.set(
                privacyRef,
                mapOf(
                    "userId" to currentUid,
                    "profileVisibility" to existingVis,
                    "locationDiscoveryEnabled" to locationDiscoveryEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            val datingRef = db.collection("dating_profiles").document(currentUid)
            if (runCatching { datingRef.get().await().exists() }.getOrDefault(false)) {
                val dMap = buildMap<String, Any> {
                    put("district", cleanDistrict)
                    put("city", cleanCity)
                    if (approx != null) {
                        put("approxLat", approx.lat)
                        put("approxLng", approx.lng)
                        put("locationSource", "DISTRICT_MANUAL")
                    }
                    if (safeDistanceKm > 0) {
                        put("maximumDistance", safeDistanceKm.toLong())
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(datingRef, dMap)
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

    suspend fun saveNotificationPreferences(prefs: NotificationPreferencesDoc): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_NOTIFICATION_PREFERENCES/${uid ?: "anon"}"
        return try {
            val currentUid = requireUserId()
            val batch = db.batch()
            batch.set(
                db.collection(COLLECTION_NOTIFICATION_PREFERENCES).document(currentUid),
                mapOf(
                    "userId" to currentUid,
                    "notificationsEnabled" to prefs.notificationsEnabled,
                    "hideNotificationPreviews" to prefs.hideNotificationPreviews,
                    "friendRequestAlerts" to prefs.friendRequestAlerts,
                    "chatMessageAlerts" to prefs.chatMessageAlerts,
                    "datingAlerts" to prefs.datingAlerts,
                    "matchAlerts" to prefs.matchAlerts,
                    "dateInvitationAlerts" to prefs.dateInvitationAlerts,
                    "profileActivityAlerts" to prefs.profileActivityAlerts,
                    "premiumAlerts" to prefs.premiumAlerts,
                    "securityAlerts" to prefs.securityAlerts,
                    "promotionalAlerts" to prefs.promotionalAlerts,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            val privateRef = db.collection("private_user_data").document(currentUid)
            if (runCatching { privateRef.get().await().exists() }.getOrDefault(false)) {
                batch.update(
                    privateRef,
                    mapOf(
                        "notificationsEnabled" to prefs.notificationsEnabled,
                        "hideNotificationPreviews" to prefs.hideNotificationPreviews,
                        "datingNotificationsEnabled" to prefs.datingAlerts,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveChatAndSecuritySettings(
        languageCode: String,
        themeMode: String,
        readReceiptsEnabled: Boolean,
        typingIndicatorsEnabled: Boolean,
        mediaAutoDownloadWifiOnly: Boolean,
        securityAlertsEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "$COLLECTION_USER_SETTINGS/${uid ?: "anon"}"
        return try {
            val currentUid = requireUserId()
            db.collection(COLLECTION_USER_SETTINGS).document(currentUid).set(
                mapOf(
                    "userId" to currentUid,
                    "languageCode" to languageCode,
                    "themeMode" to themeMode,
                    "readReceiptsEnabled" to readReceiptsEnabled,
                    "typingIndicatorsEnabled" to typingIndicatorsEnabled,
                    "mediaAutoDownloadWifiOnly" to mediaAutoDownloadWifiOnly,
                    "securityAlertsEnabled" to securityAlertsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "anon"}/blocks/$blockedUid"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid)
                .collection("blocks").document(blockedUid)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun changeEmailPassword(
        currentPassword: String,
        newPassword: String
    ): Result<Unit> {
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not signed in.")
            val email = user.email ?: throw IllegalStateException("Password change is only available for Email/Password accounts.")
            require(currentPassword.length >= 6) { "Enter your current password." }
            require(newPassword.length >= 8) { "New password must be at least 8 characters." }

            val cred = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(cred).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun buildAccountDataExportSummary(uid: String): Result<String> {
        return try {
            val profile = db.collection("profiles").document(uid).get().await().data.orEmpty()
            val privateData = db.collection("private_user_data").document(uid).get().await().data.orEmpty()
            val entitlement = db.collection("premium_entitlements").document(uid).get().await().data.orEmpty()
            val dating = db.collection("dating_profiles").document(uid).get().await().data.orEmpty()

            val summary = buildString {
                appendLine("=== S FRIEND GROUP ACCOUNT DATA SUMMARY ===")
                appendLine("Member ID: ${profile["displayUserId"] ?: profile["internalUserId"] ?: uid}")
                appendLine("Display Name: ${profile["displayName"] ?: "-"}")
                appendLine("Full Name: ${privateData["fullName"] ?: "-"}")
                appendLine("District / City: ${profile["cityOrVillage"] ?: "-"}, ${profile["district"] ?: "-"}, Maharashtra")
                appendLine("Age: ${profile["age"] ?: "-"} | Gender: ${profile["gender"] ?: "-"}")
                appendLine("Account Status: ${privateData["accountStatus"] ?: "ACTIVE"}")
                appendLine("Language: ${privateData["languageCode"] ?: "en"} | Theme: ${privateData["themeMode"] ?: "SYSTEM"}")
                appendLine("Premium Active: ${entitlement["isPremium"] == true && entitlement["active"] == true}")
                appendLine("Dating Profile Active: ${dating["datingActive"] == true}")
                appendLine("Privacy: Visibility=${profile["profileVisibility"] ?: "PUBLIC"}, Online=${profile["onlineStatusVisible"] ?: true}")
            }
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
        const val COLLECTION_USER_SETTINGS = "user_settings"
        const val COLLECTION_LANGUAGE_PREFS = "language_preferences"
        const val COLLECTION_THEME_PREFS = "theme_preferences"
        const val COLLECTION_PRIVACY_PREFERENCES = "privacy_preferences"
        const val COLLECTION_NOTIFICATION_PREFERENCES = "notification_preferences"
    }
}
