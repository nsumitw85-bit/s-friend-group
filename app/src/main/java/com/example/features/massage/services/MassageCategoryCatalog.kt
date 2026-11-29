package com.example.features.massage.services

import com.example.features.massage.models.MassageServiceCategory

/**
 * Strictly non-sexual, lawful therapeutic wellness categories only.
 */
object MassageCategoryCatalog {

    val OFFICIAL_CATEGORIES: List<MassageServiceCategory> = listOf(
        MassageServiceCategory(
            id = "thai_massage",
            serviceId = "thai_massage",
            title = "Thai Massage",
            description = "Traditional assisted stretching and acupressure wellness session for flexibility and posture relief.",
            durationMinutes = 60,
            startingPriceInr = 1299
        ),
        MassageServiceCategory(
            id = "foot_massage",
            serviceId = "foot_massage",
            title = "Foot Massage",
            description = "Targeted reflexology and lower-leg relaxation therapy to relieve daily fatigue.",
            durationMinutes = 45,
            startingPriceInr = 799
        ),
        MassageServiceCategory(
            id = "full_body_massage",
            serviceId = "full_body_massage",
            title = "Full Body Massage",
            description = "Complete head-to-toe muscle recovery massage performed in a licensed wellness setup.",
            durationMinutes = 75,
            startingPriceInr = 1499
        ),
        MassageServiceCategory(
            id = "oil_massage",
            serviceId = "oil_massage",
            title = "Oil Massage",
            description = "Warm herbal & Ayurvedic aromatic oil therapy for deep tissue soothing.",
            durationMinutes = 60,
            startingPriceInr = 1199
        ),
        MassageServiceCategory(
            id = "head_massage",
            serviceId = "head_massage",
            title = "Head Massage",
            description = "Champi-inspired scalp, neck, and shoulder tension-release therapy.",
            durationMinutes = 30,
            startingPriceInr = 599
        ),
        MassageServiceCategory(
            id = "back_massage",
            serviceId = "back_massage",
            title = "Back Massage",
            description = "Focused upper/lower back and lumbar ergonomic muscle relief.",
            durationMinutes = 45,
            startingPriceInr = 899
        ),
        MassageServiceCategory(
            id = "relaxation_massage",
            serviceId = "relaxation_massage",
            title = "Relaxation Massage",
            description = "Calm rhythmic Swedish-style stress reduction massage for mental & physical rest.",
            durationMinutes = 60,
            startingPriceInr = 1099
        )
    )

    /**
     * Phase 8 initial 10 administrator-manageable lawful wellness categories.
     * Used to seed or fallback `massage_categories` without duplicating hardcoded lists across UI screens.
     */
    val PHASE_8_DEFAULT_CATEGORIES: List<com.example.features.massage.models.MassageCategoryModel> = listOf(
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_relaxation",
            categoryId = "cat_relaxation",
            name = "Relaxation Massage",
            description = "Gentle rhythmic stress-relief wellness session for daily mental and physical recovery.",
            active = true,
            safetyInfo = "Lawful non-sexual wellness therapy only. Maharashtra 18+ adults.",
            defaultDurationMinutes = 60,
            guideStartingPriceInr = 999,
            displayOrder = 1
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_swedish",
            categoryId = "cat_swedish",
            name = "Swedish Massage",
            description = "Classic long-stroke circulation and relaxation massage in a licensed studio.",
            active = true,
            safetyInfo = "Performed strictly by verified wellness therapists.",
            defaultDurationMinutes = 60,
            guideStartingPriceInr = 1199,
            displayOrder = 2
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_deep_tissue",
            categoryId = "cat_deep_tissue",
            name = "Deep Tissue Massage",
            description = "Targeted deep-layer muscular tension release for chronic stiffness.",
            active = true,
            safetyInfo = "Communicate pressure comfort and medical conditions before session.",
            defaultDurationMinutes = 60,
            guideStartingPriceInr = 1499,
            displayOrder = 3
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_sports",
            categoryId = "cat_sports",
            name = "Sports Massage",
            description = "Athletic recovery, mobility stretching, and post-training muscle care.",
            active = true,
            safetyInfo = "Trained sports recovery therapy; non-medical wellness support.",
            defaultDurationMinutes = 60,
            guideStartingPriceInr = 1399,
            displayOrder = 4
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_head",
            categoryId = "cat_head",
            name = "Head Massage",
            description = "Traditional Indian champi scalp, neck, and temple relaxation.",
            active = true,
            safetyInfo = "Seated or wellness table scalp therapy; lawful professional conduct.",
            defaultDurationMinutes = 30,
            guideStartingPriceInr = 599,
            displayOrder = 5
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_foot",
            categoryId = "cat_foot",
            name = "Foot Massage",
            description = "Foot reflexology and lower-leg fatigue relief.",
            active = true,
            safetyInfo = "Focuses strictly on feet and lower calves.",
            defaultDurationMinutes = 45,
            guideStartingPriceInr = 799,
            displayOrder = 6
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_back_shoulder",
            categoryId = "cat_back_shoulder",
            name = "Back and Shoulder Massage",
            description = "Ergonomic neck, shoulder, and lumbar desk-posture relief.",
            active = true,
            safetyInfo = "Targeted upper-body wellness therapy.",
            defaultDurationMinutes = 45,
            guideStartingPriceInr = 899,
            displayOrder = 7
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_ayurvedic",
            categoryId = "cat_ayurvedic",
            name = "Ayurvedic Wellness Massage",
            description = "Traditional Ayurvedic herbal oil wellness therapy (only where legally permitted and properly qualified).",
            active = true,
            safetyInfo = "Offered only by verified, properly trained Ayurvedic wellness practitioners.",
            defaultDurationMinutes = 60,
            guideStartingPriceInr = 1599,
            requiresQualificationNote = "Requires verified Ayurvedic wellness qualification where legally permitted.",
            displayOrder = 8
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_spa_wellness",
            categoryId = "cat_spa_wellness",
            name = "Professional Spa Wellness Services",
            description = "Licensed spa body care, aromatherapy, and calm rejuvenation packages.",
            active = true,
            safetyInfo = "Strict non-sexual spa wellness standards enforced.",
            defaultDurationMinutes = 75,
            guideStartingPriceInr = 1799,
            displayOrder = 9
        ),
        com.example.features.massage.models.MassageCategoryModel(
            id = "cat_other_wellness",
            categoryId = "cat_other_wellness",
            name = "Other Approved Wellness Services",
            description = "Admin-reviewed lawful wellness therapies meeting S Friend Group safety guidelines.",
            active = true,
            safetyInfo = "Subject to Admin review and verification prior to listing.",
            defaultDurationMinutes = 60,
            guideStartingPriceInr = 999,
            displayOrder = 10
        )
    )
}
