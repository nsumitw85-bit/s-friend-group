package com.example.features.massage.services

import com.example.features.massage.models.MassageCategoryModel
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for Admin-managed `massage_categories`.
 * Falls back gracefully to `MassageCategoryCatalog.PHASE_8_DEFAULT_CATEGORIES` if collection is not yet seeded.
 */
class MassageCategoryRepository(
    private val db: FirebaseFirestore
) {
    fun observeCategories(includeInactive: Boolean = false): Flow<List<MassageCategoryModel>> =
        db.collection(COLLECTION_CATEGORIES)
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(MassageCategoryModel::class.java)
                val base = if (remote.isNotEmpty()) remote else MassageCategoryCatalog.PHASE_8_DEFAULT_CATEGORIES
                base.filter { includeInactive || it.active }
                    .sortedWith(compareBy<MassageCategoryModel> { it.displayOrder }.thenBy { it.name })
            }
            .catch {
                emit(MassageCategoryCatalog.PHASE_8_DEFAULT_CATEGORIES.filter { includeInactive || it.active })
            }

    suspend fun seedDefaultCategoriesIfEmpty(): Result<Unit> {
        return try {
            val snap = db.collection(COLLECTION_CATEGORIES).limit(1).get().await()
            if (snap.isEmpty) {
                val batch = db.batch()
                MassageCategoryCatalog.PHASE_8_DEFAULT_CATEGORIES.forEach { cat ->
                    val payload = mapOf(
                        "categoryId" to cat.categoryId,
                        "name" to cat.name,
                        "description" to cat.description,
                        "imageUrl" to cat.imageUrl,
                        "active" to cat.active,
                        "safetyInfo" to cat.safetyInfo,
                        "defaultDurationMinutes" to cat.defaultDurationMinutes,
                        "guideStartingPriceInr" to cat.guideStartingPriceInr,
                        "requiresQualificationNote" to cat.requiresQualificationNote,
                        "displayOrder" to cat.displayOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(db.collection(COLLECTION_CATEGORIES).document(cat.categoryId), payload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_CATEGORIES = "massage_categories"
    }
}
