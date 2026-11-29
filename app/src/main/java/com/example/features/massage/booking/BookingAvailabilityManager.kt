package com.example.features.massage.booking

import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageProviderAvailability

/**
 * Pure Kotlin availability and double-booking conflict checker.
 * Pairs with deterministic Firestore document `massage_slot_locks/{lockId}` inside transactions.
 */
object BookingAvailabilityManager {

    val DEFAULT_SLOTS = listOf(
        "09:00 AM",
        "10:30 AM",
        "12:00 PM",
        "02:00 PM",
        "04:00 PM",
        "06:00 PM"
    )

    private val BLOCKING_STATUSES = setOf(
        "REQUESTED",
        "AWAITING_PROVIDER_CONFIRMATION",
        "CONFIRMED",
        "PAYMENT_PENDING",
        "PAID",
        "IN_PROGRESS"
    )

    fun buildSlotLockId(providerId: String, bookingDate: String, bookingTime: String): String {
        val dateSlug = bookingDate.trim().replace(Regex("[^A-Za-z0-9]"), "_")
        val timeSlug = bookingTime.trim().uppercase().replace(Regex("[^A-Z0-9]"), "_")
        return "${providerId.trim()}_${dateSlug}_${timeSlug}".take(120)
    }

    fun isSlotOccupied(
        existingBookings: List<MassageBookingModel>,
        providerId: String,
        bookingDate: String,
        bookingTime: String
    ): Boolean {
        return existingBookings.any { b ->
            b.providerId == providerId &&
                b.bookingDate == bookingDate &&
                b.bookingTime.equals(bookingTime, ignoreCase = true) &&
                b.bookingStatus in BLOCKING_STATUSES
        }
    }

    fun getAvailableSlotsForDate(
        availability: MassageProviderAvailability?,
        existingBookings: List<MassageBookingModel>,
        providerId: String,
        bookingDate: String
    ): List<String> {
        if (bookingDate.isBlank()) return emptyList()
        if (availability != null && !availability.active) return emptyList()
        if (availability != null && bookingDate in availability.blockedDates) return emptyList()

        val candidateSlots = availability?.timeSlots?.takeIf { it.isNotEmpty() } ?: DEFAULT_SLOTS
        return candidateSlots.filterNot { slot ->
            isSlotOccupied(existingBookings, providerId, bookingDate, slot)
        }
    }
}
