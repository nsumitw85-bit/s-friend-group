package com.example.features.massage.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MassageCategoryModel(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val name: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val active: Boolean = true,
    val safetyInfo: String = "Strictly lawful, professional, non-sexual wellness therapy for Maharashtra adults 18+.",
    val defaultDurationMinutes: Int = 60,
    val guideStartingPriceInr: Int = 999,
    val requiresQualificationNote: String = "",
    val displayOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
