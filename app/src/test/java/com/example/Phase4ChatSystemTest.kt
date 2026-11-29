package com.example

import com.example.core.config.AppConstants
import com.example.data.model.Conversation
import com.example.domain.ChatRateLimiter
import com.example.domain.ChatSecurityHelper
import com.example.domain.RateLimitDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for Phase 4 Complete Private Real-Time Chat System:
 * - Privacy-safe S Friend Group display IDs (SFG10000..SFG99999)
 * - Canonical pair conversation IDs & self-chat rejection
 * - Indian mobile number leak detection & redaction
 * - Emoji-only detection & safe preview generation
 * - Image attachment MIME & 5 MB size validation
 * - Anti-spam sliding-window & duplicate rate limiter
 * - Conversation helper accessors
 */
class Phase4ChatSystemTest {

    @Test
    fun displayUserId_isDeterministicAndFormattedSfg5Digits() {
        val uid = "firebase_uid_maharashtra_pune_01"
        val first = AppConstants.generateDisplayUserId(uid)
        val second = AppConstants.generateDisplayUserId(uid)

        assertEquals(first, second)
        assertTrue("Expected ^SFG[1-9][0-9]{4}\$ but got $first", Regex("^SFG[1-9][0-9]{4}$").matches(first))
        assertTrue(AppConstants.isValidSfgIdQuery(first))
        assertTrue(AppConstants.isValidSfgIdQuery("  sfg10482 "))
        assertEquals("SFG10482", AppConstants.normalizeSfgIdQuery("  sfg10482 "))
        assertFalse(AppConstants.isValidSfgIdQuery("9876543210"))
        assertFalse(AppConstants.isValidSfgIdQuery("SFG123"))
    }

    @Test
    fun canonicalConversationId_isSymmetricAndRejectsSelfChat() {
        val ab = ChatSecurityHelper.canonicalConversationId("uid_zoya", "uid_aarav")
        val ba = ChatSecurityHelper.canonicalConversationId("uid_aarav", "uid_zoya")
        assertEquals("uid_aarav__uid_zoya", ab)
        assertEquals(ab, ba)
        assertEquals(listOf("uid_aarav", "uid_zoya"), ChatSecurityHelper.sortedParticipants("uid_zoya", "uid_aarav"))
        assertEquals("uid_aarav__uid_aarav__uid_zoya", ChatSecurityHelper.userChatSettingsId("uid_aarav", ab))

        var threw = false
        try {
            ChatSecurityHelper.canonicalConversationId("uid_same", "uid_same")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Self-chat must throw IllegalArgumentException", threw)
    }

    @Test
    fun mobileNumberDetectionAndRedaction_protectsAllIndianFormats() {
        assertTrue(ChatSecurityHelper.containsMobileNumber("Call me on 9876543210"))
        assertTrue(ChatSecurityHelper.containsMobileNumber("WhatsApp +91 9823456789"))
        assertTrue(ChatSecurityHelper.containsMobileNumber("Number: +91-7012345678"))
        assertTrue(ChatSecurityHelper.containsMobileNumber("Alt 08876543210"))
        assertFalse(ChatSecurityHelper.containsMobileNumber("My S Friend Group ID is SFG10482 from Pune"))
        assertFalse(ChatSecurityHelper.containsMobileNumber("Meet at 5 PM near Shivajinagar"))

        val redacted = ChatSecurityHelper.redactMobileNumbers("Reach me at +91 9876543210 anytime")
        assertFalse(ChatSecurityHelper.containsMobileNumber(redacted))
        assertTrue(redacted.contains("[number hidden]"))

        val preview = ChatSecurityHelper.buildSafePreview("Hey call 9876543210", isImage = false)
        assertFalse(ChatSecurityHelper.containsMobileNumber(preview))
        assertEquals("Photo", ChatSecurityHelper.buildSafePreview("", isImage = true))
    }

    @Test
    fun emojiOnlyDetection_distinguishesEmojisFromRegularText() {
        assertTrue(ChatSecurityHelper.isEmojiOnlyMessage("🙏"))
        assertTrue(ChatSecurityHelper.isEmojiOnlyMessage("😊🔥❤️"))
        assertFalse(ChatSecurityHelper.isEmojiOnlyMessage("Namaskar 🙏"))
        assertFalse(ChatSecurityHelper.isEmojiOnlyMessage("Hello friend"))
        assertFalse(ChatSecurityHelper.isEmojiOnlyMessage("   "))
    }

    @Test
    fun imageAttachmentValidation_enforcesMimeTypeAnd5MbLimit() {
        assertNull(ChatSecurityHelper.validateImageAttachment("image/jpeg", 512_000L))
        assertNull(ChatSecurityHelper.validateImageAttachment("image/png", 2_000_000L))
        assertNull(ChatSecurityHelper.validateImageAttachment("image/webp", ChatSecurityHelper.MAX_IMAGE_SIZE_BYTES))

        assertNotNull(ChatSecurityHelper.validateImageAttachment("image/gif", 100_000L))
        assertNotNull(ChatSecurityHelper.validateImageAttachment("application/pdf", 100_000L))
        assertNotNull(ChatSecurityHelper.validateImageAttachment("image/jpeg", 0L))
        assertNotNull(ChatSecurityHelper.validateImageAttachment("image/jpeg", ChatSecurityHelper.MAX_IMAGE_SIZE_BYTES + 1L))
    }

    @Test
    fun chatRateLimiter_blocksRapidDuplicatesAndBurstSpam() {
        val limiter = ChatRateLimiter(
            maxMessagesPerWindow = 5,
            windowMillis = 10_000L,
            duplicateWindowMillis = 2_000L
        )
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord("Namaskar", nowMillis = 1_000L))
        // Immediate duplicate within 2s must be blocked
        assertTrue(limiter.checkAndRecord("Namaskar", nowMillis = 1_500L) is RateLimitDecision.Blocked)
        // Same text after 2s is allowed
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord("Namaskar", nowMillis = 3_100L))
        // 3 more distinct messages hit window cap of 5
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord("m3", nowMillis = 3_500L))
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord("m4", nowMillis = 4_000L))
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord("m5", nowMillis = 4_500L))
        // 6th message within 10s window must be blocked
        assertTrue(limiter.checkAndRecord("m6", nowMillis = 5_000L) is RateLimitDecision.Blocked)
        // After window elapses, sending is allowed again
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord("m6", nowMillis = 16_000L))
    }

    @Test
    fun conversationModelHelpers_resolveOtherParticipantAndUnreadCounts() {
        val conv = Conversation(
            id = "uid_a__uid_b",
            conversationId = "uid_a__uid_b",
            participants = listOf("uid_a", "uid_b"),
            participantNames = mapOf("uid_a" to "Aarav", "uid_b" to "Priya"),
            participantAges = mapOf("uid_a" to 25L, "uid_b" to 24L),
            participantCities = mapOf("uid_a" to "Pune", "uid_b" to "Nagpur"),
            participantDisplayIds = mapOf("uid_a" to "SFG10111", "uid_b" to "SFG20222"),
            unreadCounts = mapOf("uid_a" to 3L, "uid_b" to 0L),
            typingUsers = mapOf("uid_a" to false, "uid_b" to true)
        )
        assertEquals("uid_b", conv.otherParticipantId("uid_a"))
        assertEquals("Priya", conv.otherDisplayName("uid_a"))
        assertEquals(24L, conv.otherAge("uid_a"))
        assertEquals("Nagpur", conv.otherCity("uid_a"))
        assertEquals("SFG20222", conv.otherDisplayId("uid_a"))
        assertEquals(3, conv.unreadCountFor("uid_a"))
        assertEquals(0, conv.unreadCountFor("uid_b"))
        assertTrue(conv.isOtherTyping("uid_a"))
        assertFalse(conv.isOtherTyping("uid_b"))
    }
}
