package com.example.core.config

import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale

object AppConstants {
    const val APP_NAME = "S Friend Group"
    const val ADMIN_NAME = "Sumit Wankhade"
    const val ADMIN_EMAIL = "nsumitw85@gmail.com"
    const val TARGET_STATE = "Maharashtra"
    const val INDIA_COUNTRY_CODE = "+91"
    const val DEFAULT_PREMIUM_PRICE_INR = 199
    const val DEFAULT_PREMIUM_DURATION_DAYS = 30
    const val PREMIUM_PLAN_NAME = "S Friend Group Premium"
    const val MAX_FREE_PHOTOS = 1
    const val MAX_PREMIUM_PHOTOS = 6
    const val MIN_ADULT_AGE = 18

    object PremiumFeatureIds {
        const val PREMIUM_BADGE = "PREMIUM_BADGE"
        const val WHO_LIKED_ME = "WHO_LIKED_ME"
        const val ADVANCED_FRIEND_SEARCH = "ADVANCED_FRIEND_SEARCH"
        const val ADVANCED_DATING_FILTERS = "ADVANCED_DATING_FILTERS"
        const val PROFILE_VISITORS = "PROFILE_VISITORS"
        const val PRIORITY_DISCOVERY = "PRIORITY_DISCOVERY"
        const val ADDITIONAL_PHOTOS = "ADDITIONAL_PHOTOS"
        const val PROFILE_CUSTOMIZATION = "PROFILE_CUSTOMIZATION"
        const val CONTACT_SHARING_REQUEST = "CONTACT_SHARING_REQUEST"
        const val PREMIUM_SUPPORT = "PREMIUM_SUPPORT"
    }

    val ALL_PREMIUM_FEATURE_IDS = setOf(
        PremiumFeatureIds.PREMIUM_BADGE,
        PremiumFeatureIds.WHO_LIKED_ME,
        PremiumFeatureIds.ADVANCED_FRIEND_SEARCH,
        PremiumFeatureIds.ADVANCED_DATING_FILTERS,
        PremiumFeatureIds.PROFILE_VISITORS,
        PremiumFeatureIds.PRIORITY_DISCOVERY,
        PremiumFeatureIds.ADDITIONAL_PHOTOS,
        PremiumFeatureIds.PROFILE_CUSTOMIZATION,
        PremiumFeatureIds.CONTACT_SHARING_REQUEST,
        PremiumFeatureIds.PREMIUM_SUPPORT
    )

    private val UTR_REGEX = Regex("^[A-Za-z0-9_\\-]{6,32}$")

    fun normalizeUtrNumber(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(" ", "")

    fun isValidUtrNumber(raw: String): Boolean =
        UTR_REGEX.matches(normalizeUtrNumber(raw))

    fun hashUtrNumber(raw: String): String {
        val normalized = normalizeUtrNumber(raw)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("sfg_utr_v1:$normalized".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "utr_${hex.take(40)}"
    }

    // All 36 official districts of Maharashtra, India
    val MAHARASHTRA_DISTRICTS = listOf(
        "Amravati",
        "Akola",
        "Nagpur",
        "Mumbai",
        "Mumbai Suburban",
        "Pune",
        "Nashik",
        "Yavatmal",
        "Wardha",
        "Buldhana",
        "Washim",
        "Chandrapur",
        "Gondia",
        "Bhandara",
        "Jalgaon",
        "Chhatrapati Sambhajinagar (Aurangabad)",
        "Kolhapur",
        "Satara",
        "Sangli",
        "Solapur",
        "Thane",
        "Palghar",
        "Raigad",
        "Ratnagiri",
        "Sindhudurg",
        "Latur",
        "Beed",
        "Nanded",
        "Parbhani",
        "Hingoli",
        "Dharashiv (Osmanabad)",
        "Ahilyanagar (Ahmednagar)",
        "Gadchiroli",
        "Dhule",
        "Nandurbar",
        "Jalna"
    ).sorted()

    val MASSAGE_SERVICE_CATEGORIES = listOf(
        "Thai Massage",
        "Foot Massage",
        "Full Body Massage",
        "Oil Massage",
        "Head Massage",
        "Back Massage",
        "Relaxation Massage"
    )

    private val INDIAN_MOBILE_REGEX = Regex("^[6-9][0-9]{9}$")

    fun extractIndianTenDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits.take(10)
        }
    }

    fun isValidIndianMobile(raw: String): Boolean {
        val tenDigits = extractIndianTenDigits(raw)
        return INDIAN_MOBILE_REGEX.matches(tenDigits)
    }

    fun formatIndianE164(raw: String): String {
        val tenDigits = extractIndianTenDigits(raw)
        return "$INDIA_COUNTRY_CODE$tenDigits"
    }

    /**
     * Non-reversible SHA-256 hash of normalized +91 mobile number for privacy-safe duplicate prevention.
     */
    fun hashPhoneNumber(e164Phone: String): String {
        val normalized = formatIndianE164(e164Phone)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("sfg_mh_v1:$normalized".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "ph_${hex.take(40)}"
    }

    /**
     * Deterministic unique internal member ID (e.g. SFG-MH-8F3A9C2D) used instead of phone numbers in chat/social features.
     */
    fun generateInternalUserId(firebaseUid: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("sfg_uid:$firebaseUid".toByteArray(Charsets.UTF_8))
        val code = digest.take(4).joinToString("") { "%02X".format(it) }
        return "SFG-MH-$code"
    }

    /**
     * Deterministic short S Friend Group ID (e.g. SFG10482) suitable for member lookup without exposing mobile numbers.
     */
    fun generateDisplayUserId(firebaseUid: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("sfg_display_v1:$firebaseUid".toByteArray(Charsets.UTF_8))
        val rawInt = ((digest[0].toInt() and 0x7F) shl 24) or
            ((digest[1].toInt() and 0xFF) shl 16) or
            ((digest[2].toInt() and 0xFF) shl 8) or
            (digest[3].toInt() and 0xFF)
        val numericSuffix = 10000 + (rawInt % 90000)
        return "SFG$numericSuffix"
    }

    fun normalizeSfgIdQuery(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(" ", "")

    fun isValidSfgIdQuery(raw: String): Boolean {
        val normalized = normalizeSfgIdQuery(raw)
        return Regex("^SFG[0-9]{5,8}$").matches(normalized) ||
            Regex("^SFG-MH-[A-Z0-9]{6,16}$").matches(normalized)
    }

    /**
     * Formats epoch millis (UTC from Material3 DatePicker) into YYYY-MM-DD.
     */
    fun formatIsoDateFromMillis(utcMillis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /**
     * Parses ISO YYYY-MM-DD and returns exact completed years of age, or null if invalid.
     */
    fun calculateAgeFromIsoDate(isoDate: String): Int? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (year < 1920 || month !in 1..12 || day !in 1..31) return null

        val today = Calendar.getInstance()
        val birth = Calendar.getInstance().apply {
            isLenient = false
            try {
                set(year, month - 1, day)
                time
            } catch (_: Exception) {
                return null
            }
        }
        if (birth.after(today)) return null

        var age = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
        val todayMonth = today.get(Calendar.MONTH)
        val birthMonth = birth.get(Calendar.MONTH)
        val todayDay = today.get(Calendar.DAY_OF_MONTH)
        val birthDay = birth.get(Calendar.DAY_OF_MONTH)
        if (todayMonth < birthMonth || (todayMonth == birthMonth && todayDay < birthDay)) {
            age -= 1
        }
        return age
    }

    /**
     * Generates a valid ISO YYYY-MM-DD date of birth that evaluates to the exact provided adult age.
     */
    fun estimateIsoDobFromAge(age: Int): String {
        val safeAge = age.coerceIn(MIN_ADULT_AGE, 100)
        val cal = Calendar.getInstance().apply {
            add(Calendar.YEAR, -safeAge)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
