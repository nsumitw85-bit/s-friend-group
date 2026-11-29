package com.example.core.firebase

import android.util.Log
import com.example.core.config.AppConstants
import com.example.data.model.PremiumEntitlement
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Singleton entitlement manager backed by Firestore `premium_entitlements/{uid}`.
 * Provides strict client-side gating matching the Firestore security rules (`isPremiumMember`).
 * Never relies on client-modifiable booleans; validates server-approved entitlement and expiry.
 */
object PremiumAccessManager {

    private const val TAG = "PremiumAccessManager"
    const val COLLECTION_PREMIUM_ENTITLEMENTS = "premium_entitlements"

    private val _entitlementFlow = MutableStateFlow<PremiumEntitlement?>(null)
    val entitlementFlow: StateFlow<PremiumEntitlement?> = _entitlementFlow.asStateFlow()

    private val _isPremiumFlow = MutableStateFlow(false)
    val isPremiumFlow: StateFlow<Boolean> = _isPremiumFlow.asStateFlow()

    @Volatile
    private var currentUid: String? = null

    @Volatile
    private var accountSuspended: Boolean = false

    @Volatile
    private var listenerRegistration: ListenerRegistration? = null

    /**
     * Binds live snapshot observation for the signed-in user's authoritative entitlement document.
     */
    fun bindUser(
        db: FirebaseFirestore,
        uid: String,
        isAccountSuspended: Boolean = false
    ) {
        if (uid.isBlank()) {
            clear()
            return
        }
        accountSuspended = isAccountSuspended
        if (currentUid == uid && listenerRegistration != null) {
            recomputeActiveFlag()
            return
        }
        clearListenerOnly()
        currentUid = uid

        listenerRegistration = db.collection(COLLECTION_PREMIUM_ENTITLEMENTS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Entitlement listener error for $uid", error)
                    return@addSnapshotListener
                }
                val parsed = snapshot?.let { PremiumEntitlement.fromSnapshot(it) }
                _entitlementFlow.value = parsed
                recomputeActiveFlag()
            }
    }

    fun updateAccountSuspended(suspended: Boolean) {
        accountSuspended = suspended
        recomputeActiveFlag()
    }

    /**
     * Fetches the latest server-verified entitlement state directly from Firestore.
     */
    suspend fun refreshEntitlement(
        db: FirebaseFirestore,
        uid: String
    ): Boolean {
        if (uid.isBlank()) return false
        return try {
            val docRef = db.collection(COLLECTION_PREMIUM_ENTITLEMENTS).document(uid)
            val snap = try {
                docRef.get(Source.SERVER).await()
            } catch (_: Exception) {
                docRef.get().await()
            }
            val parsed = PremiumEntitlement.fromSnapshot(snap)
            _entitlementFlow.value = parsed
            recomputeActiveFlag()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to refresh Premium entitlement for $uid", e)
            isPremium()
        }
    }

    /**
     * Returns true ONLY if the user holds an approved, active, non-suspended entitlement
     * whose server expiry timestamp is strictly in the future.
     */
    fun isPremium(): Boolean {
        val active = evaluateEntitlement(
            entitlement = _entitlementFlow.value,
            accountSuspended = accountSuspended,
            nowMillis = System.currentTimeMillis()
        )
        if (_isPremiumFlow.value != active) {
            _isPremiumFlow.value = active
        }
        return active
    }

    /**
     * Checks whether the current user is permitted to access the given Premium featureId.
     * Unknown feature IDs or expired/unapproved/suspended memberships strictly return false.
     */
    fun checkFeatureAccess(featureId: String): Boolean {
        if (featureId !in AppConstants.ALL_PREMIUM_FEATURE_IDS) return false
        return isPremium()
    }

    /**
     * Pure deterministic evaluator suitable for unit testing without Android/Firebase runtime.
     */
    fun evaluateEntitlement(
        entitlement: PremiumEntitlement?,
        accountSuspended: Boolean,
        nowMillis: Long
    ): Boolean {
        if (entitlement == null || accountSuspended) return false
        if (!entitlement.isPremium || !entitlement.approved || !entitlement.active || entitlement.suspended) {
            return false
        }
        val expiryMillis = entitlement.expiryTimestamp?.toDate()?.time ?: return false
        return nowMillis < expiryMillis
    }

    fun remainingDays(nowMillis: Long = System.currentTimeMillis()): Long {
        val expiryMillis = _entitlementFlow.value?.expiryTimestamp?.toDate()?.time ?: return 0L
        val diff = expiryMillis - nowMillis
        if (diff <= 0L) return 0L
        return ((diff + TimeUnit.DAYS.toMillis(1) - 1) / TimeUnit.DAYS.toMillis(1))
    }

    fun isExpiredWithinRecord(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val ent = _entitlementFlow.value ?: return false
        val expiryMillis = ent.expiryTimestamp?.toDate()?.time ?: return false
        return ent.approved && expiryMillis <= nowMillis
    }

    fun clear() {
        clearListenerOnly()
        currentUid = null
        accountSuspended = false
        _entitlementFlow.value = null
        _isPremiumFlow.value = false
    }

    private fun clearListenerOnly() {
        listenerRegistration?.remove()
        listenerRegistration = null
    }

    private fun recomputeActiveFlag(): Boolean {
        val active = evaluateEntitlement(
            entitlement = _entitlementFlow.value,
            accountSuspended = accountSuspended,
            nowMillis = System.currentTimeMillis()
        )
        _isPremiumFlow.value = active
        return active
    }
}
