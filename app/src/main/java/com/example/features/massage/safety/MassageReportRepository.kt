package com.example.features.massage.safety

import com.example.features.massage.models.MassageSafetyReportModel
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
 * Firestore repository for Massage safety reports (`massage_reports`) and blocks (`massage_blocks`).
 */
class MassageReportRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeOwnReports(uid: String): Flow<List<MassageSafetyReportModel>> {
        if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection(COLLECTION_REPORTS)
            .whereEqualTo("reporterUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MassageSafetyReportModel::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }
    }

    fun observeBlockedUids(uid: String): Flow<Set<String>> {
        if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptySet())
        return db.collection(COLLECTION_BLOCKS)
            .whereEqualTo("blockerUid", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.getString("blockedUid") }.toSet()
            }
            .catch { emit(emptySet()) }
    }

    suspend fun submitReport(
        reporterRole: String,
        targetUid: String,
        providerId: String,
        bookingId: String = "",
        reportType: String,
        reason: String,
        details: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))
        if (reason.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Please enter a valid report reason."))
        }
        val reportId = "mr_${UUID.randomUUID().toString().take(12)}"
        val payload = hashMapOf<String, Any>(
            "reportId" to reportId,
            "reporterUid" to uid,
            "reporterRole" to reporterRole,
            "targetUid" to targetUid,
            "providerId" to providerId,
            "bookingId" to bookingId,
            "reportType" to reportType,
            "reason" to reason.trim().take(160),
            "details" to details.trim().take(600),
            "status" to "OPEN",
            "adminNotes" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection(COLLECTION_REPORTS).document(reportId).set(payload).await()
            Result.success(reportId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun blockUser(blockedUid: String, blockedLabel: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))
        if (blockedUid.isBlank() || blockedUid == uid) {
            return Result.failure(IllegalArgumentException("Invalid target to block."))
        }
        val blockId = "${uid}_${blockedUid}"
        val payload = hashMapOf<String, Any>(
            "blockId" to blockId,
            "blockerUid" to uid,
            "blockedUid" to blockedUid,
            "blockedLabel" to blockedLabel.take(80),
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection(COLLECTION_BLOCKS).document(blockId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            db.collection(COLLECTION_BLOCKS).document("${uid}_${blockedUid}").delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_REPORTS = "massage_reports"
        const val COLLECTION_BLOCKS = "massage_blocks"
    }
}
