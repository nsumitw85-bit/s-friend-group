package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pure Kotlin domain helper for S Friend Group private chat security, privacy redaction,
 * anti-spam rate limiting, attachment validation, and conversation formatting.
 */
object ChatSecurityHelper {

    const val MAX_MESSAGE_LENGTH = 2000
    const val MAX_PREVIEW_LENGTH = 160
    const val MAX_IMAGE_SIZE_BYTES = 5L * 1024L * 1024L // 5 MB
    const val MAX_MESSAGES_PER_WINDOW = 15
    const val RATE_LIMIT_WINDOW_MS = 10_000L
    const val DUPLICATE_GUARD_WINDOW_MS = 2_000L

    private val ALLOWED_IMAGE_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    )

    private val INDIAN_MOBILE_PATTERN = Regex("(\\+91[\\s\\-]?|0)?[6-9][0-9]{9}")

    /**
     * Deterministic canonical pair ID matching Firestore security rules (`canonicalPairId`).
     */
    fun canonicalConversationId(uidA: String, uidB: String): String {
        require(uidA.isNotBlank() && uidB.isNotBlank()) { "Participant UIDs must not be blank" }
        require(uidA != uidB) { "Cannot start a conversation with yourself" }
        return if (uidA < uidB) "${uidA}__${uidB}" else "${uidB}__${uidA}"
    }

    fun sortedParticipants(uidA: String, uidB: String): List<String> =
        if (uidA < uidB) listOf(uidA, uidB) else listOf(uidB, uidA)

    fun userChatSettingsId(userId: String, conversationId: String): String =
        "${userId}__${conversationId}"

    fun containsMobileNumber(text: String): Boolean =
        INDIAN_MOBILE_PATTERN.containsMatchIn(text)

    /**
     * Redacts raw Indian mobile numbers from conversation previews and push/in-app notifications
     * so mobile numbers never leak in inbox summaries or lock-screen alerts.
     */
    fun redactMobileNumbers(text: String): String =
        INDIAN_MOBILE_PATTERN.replace(text, "[number hidden]")

    fun sanitizeMessageText(raw: String): String =
        raw.trim().take(MAX_MESSAGE_LENGTH)

    fun buildSafePreview(rawText: String, isImage: Boolean): String {
        val base = when {
            isImage && rawText.isBlank() -> "Photo"
            isImage -> "Photo: ${rawText.trim()}"
            else -> rawText.trim()
        }
        return redactMobileNumbers(base).take(MAX_PREVIEW_LENGTH)
    }

    /**
     * Detects emoji-only short messages (1..8 code points with no ASCII letters or digits)
     * so they can be tagged as EMOJI and rendered larger in chat bubbles.
     */
    fun isEmojiOnlyMessage(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > 24) return false
        var hasSymbolOrEmoji = false
        var i = 0
        while (i < trimmed.length) {
            val cp = trimmed.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isWhitespace = Character.isWhitespace(cp)
            val isJoinerOrSelector = cp == 0x200D || cp == 0xFE0F || cp == 0xFE0E
            val isLetterOrDigit = Character.isLetterOrDigit(cp)
            if (isLetterOrDigit) return false
            if (!isWhitespace && !isJoinerOrSelector) {
                val type = Character.getType(cp)
                if (type == Character.OTHER_SYMBOL.toInt() || cp >= 0x1F000) {
                    hasSymbolOrEmoji = true
                } else {
                    return false
                }
            }
            i += charCount
        }
        return hasSymbolOrEmoji
    }

    /**
     * Validates an image attachment MIME type and byte size before uploading to Firebase Storage.
     * Returns null if valid, or a clear user-facing error message if invalid.
     */
    fun validateImageAttachment(mimeType: String?, sizeBytes: Long): String? {
        val cleanMime = mimeType?.lowercase(Locale.US)?.trim().orEmpty()
        if (cleanMime !in ALLOWED_IMAGE_MIME_TYPES) {
            return "Only JPG, PNG, or WEBP images are supported."
        }
        if (sizeBytes <= 0L) {
            return "Selected image appears empty."
        }
        if (sizeBytes > MAX_IMAGE_SIZE_BYTES) {
            return "Image exceeds the 5 MB safety limit."
        }
        return null
    }

    fun formatChatTime(date: Date?): String {
        if (date == null) return ""
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date)
    }

    fun formatInboxTime(date: Date?, nowMillis: Long = System.currentTimeMillis()): String {
        if (date == null) return ""
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val calMsg = Calendar.getInstance().apply { time = date }
        return when {
            isSameCalendarDay(calNow, calMsg) ->
                SimpleDateFormat("hh:mm a", Locale.getDefault()).format(date)
            isYesterday(calNow, calMsg) -> "Yesterday"
            calNow.get(Calendar.YEAR) == calMsg.get(Calendar.YEAR) ->
                SimpleDateFormat("dd MMM", Locale.getDefault()).format(date)
            else ->
                SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(date)
        }
    }

    fun formatDateSeparator(date: Date, nowMillis: Long = System.currentTimeMillis()): String {
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val calMsg = Calendar.getInstance().apply { time = date }
        return when {
            isSameCalendarDay(calNow, calMsg) -> "Today"
            isYesterday(calNow, calMsg) -> "Yesterday"
            else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
        }
    }

    fun dayBucketKey(date: Date?): String {
        val d = date ?: Date()
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d)
    }

    private fun isSameCalendarDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun isYesterday(now: Calendar, target: Calendar): Boolean {
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        return isSameCalendarDay(yesterday, target)
    }
}

sealed interface RateLimitDecision {
    data object Allowed : RateLimitDecision
    data class Blocked(val reason: String) : RateLimitDecision
}

/**
 * Sliding-window client-side anti-spam & duplicate message guard.
 */
class ChatRateLimiter(
    private val maxMessagesPerWindow: Int = ChatSecurityHelper.MAX_MESSAGES_PER_WINDOW,
    private val windowMillis: Long = ChatSecurityHelper.RATE_LIMIT_WINDOW_MS,
    private val duplicateWindowMillis: Long = ChatSecurityHelper.DUPLICATE_GUARD_WINDOW_MS
) {
    private val timestamps = ArrayDeque<Long>()
    private var lastText: String? = null
    private var lastTextTimeMs: Long = 0L

    @Synchronized
    fun checkAndRecord(
        normalizedText: String,
        nowMillis: Long = System.currentTimeMillis()
    ): RateLimitDecision {
        while (timestamps.isNotEmpty() && nowMillis - timestamps.first() > windowMillis) {
            timestamps.removeFirst()
        }
        if (normalizedText.isNotEmpty() &&
            normalizedText == lastText &&
            nowMillis - lastTextTimeMs < duplicateWindowMillis
        ) {
            return RateLimitDecision.Blocked("Duplicate message blocked. Please wait a moment.")
        }
        if (timestamps.size >= maxMessagesPerWindow) {
            return RateLimitDecision.Blocked("You are sending messages too fast. Please wait a few seconds.")
        }
        timestamps.addLast(nowMillis)
        lastText = normalizedText
        lastTextTimeMs = nowMillis
        return RateLimitDecision.Allowed
    }
}
