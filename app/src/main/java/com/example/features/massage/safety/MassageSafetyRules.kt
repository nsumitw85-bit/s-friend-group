package com.example.features.massage.safety

/**
 * Content safety, Maharashtra 18+ compliance, anti-exploitation, and privacy guards
 * for the isolated Massage Services module.
 */
object MassageSafetyRules {

    private val PROHIBITED_TERMS = listOf(
        "sexual", "escort", "erotic", "happy ending", "nude", "sensual",
        "adult service", "prostitution", "fetish", "body to body", "b2b",
        "lingam", "yoni", "hookup", "sex"
    )

    private val PHONE_LIKE_REGEX = Regex("(?:\\+?91[\\s\\-]?)?[6-9][0-9]{9}")
    private val ADDRESS_HINT_REGEX = Regex("(?i)\\b(flat\\s*no|house\\s*no|bungalow|apartment\\s*no|room\\s*no|home\\s*address)\\b")

    fun containsProhibitedContent(text: String): Boolean {
        val lower = text.lowercase()
        return PROHIBITED_TERMS.any { lower.contains(it) }
    }

    fun containsPersonalPhoneNumber(text: String): Boolean =
        PHONE_LIKE_REGEX.containsMatchIn(text)

    fun containsPrivateAddressHint(text: String): Boolean =
        ADDRESS_HINT_REGEX.containsMatchIn(text)

    fun validateProviderApplicationText(
        displayName: String,
        bio: String,
        district: String,
        state: String
    ): Result<Unit> {
        if (displayName.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Enter provider display name."))
        }
        if (!state.equals("Maharashtra", ignoreCase = true) || district.isBlank()) {
            return Result.failure(IllegalArgumentException("Maharashtra district is required."))
        }
        if (containsProhibitedContent(displayName) || containsProhibitedContent(bio)) {
            return Result.failure(IllegalArgumentException("Only lawful, non-sexual wellness services are permitted."))
        }
        if (containsPersonalPhoneNumber(bio) || containsPersonalPhoneNumber(displayName)) {
            return Result.failure(IllegalArgumentException("Do not include personal phone numbers in public therapist profiles."))
        }
        if (containsPrivateAddressHint(bio)) {
            return Result.failure(IllegalArgumentException("Do not include private residential house/flat addresses publicly."))
        }
        return Result.success(Unit)
    }

    fun validateServiceListing(
        title: String,
        description: String,
        priceInr: Int,
        durationMinutes: Int,
        serviceArea: String
    ): Result<Unit> {
        if (title.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Enter a clear service title (at least 3 characters)."))
        }
        if (description.trim().length < 10) {
            return Result.failure(IllegalArgumentException("Enter a clear professional service description."))
        }
        if (containsProhibitedContent(title) || containsProhibitedContent(description)) {
            return Result.failure(IllegalArgumentException("Listing rejected: only lawful, non-sexual wellness services are allowed."))
        }
        if (containsPersonalPhoneNumber(title) || containsPersonalPhoneNumber(description) || containsPersonalPhoneNumber(serviceArea)) {
            return Result.failure(IllegalArgumentException("Personal mobile numbers cannot appear in public service listings."))
        }
        if (containsPrivateAddressHint(description) || containsPrivateAddressHint(serviceArea)) {
            return Result.failure(IllegalArgumentException("Private residential addresses cannot be publicly exposed."))
        }
        if (priceInr !in 199..50000) {
            return Result.failure(IllegalArgumentException("Service price must be between ₹199 and ₹50,000."))
        }
        if (durationMinutes !in 15..240) {
            return Result.failure(IllegalArgumentException("Session duration must be between 15 and 240 minutes."))
        }
        return Result.success(Unit)
    }

    fun validateReviewText(rating: Int, text: String): Result<Unit> {
        if (rating !in 1..5) {
            return Result.failure(IllegalArgumentException("Rating must be between 1 and 5 stars."))
        }
        if (containsProhibitedContent(text)) {
            return Result.failure(IllegalArgumentException("Review violates S Friend Group safety guidelines."))
        }
        if (containsPersonalPhoneNumber(text)) {
            return Result.failure(IllegalArgumentException("Personal phone numbers are not permitted in reviews."))
        }
        return Result.success(Unit)
    }
}
