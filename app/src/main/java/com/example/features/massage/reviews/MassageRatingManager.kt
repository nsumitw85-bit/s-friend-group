package com.example.features.massage.reviews

import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.models.MassageReviewModel

/**
 * Pure Kotlin rating & eligibility calculator for verified completed Massage bookings.
 */
object MassageRatingManager {

    fun isEligibleForReview(
        booking: MassageBookingModel?,
        currentUid: String,
        existingReviewsForBooking: List<MassageReviewModel>
    ): Boolean {
        if (booking == null || currentUid.isBlank()) return false
        if (booking.customerUid != currentUid) return false
        if (MassageBookingStatus.fromCode(booking.bookingStatus) != MassageBookingStatus.COMPLETED) return false
        if (booking.reviewSubmitted) return false
        return existingReviewsForBooking.none { it.bookingId == booking.bookingId && it.reviewerUid == currentUid }
    }

    fun calculateAverageRating(reviews: List<MassageReviewModel>): Pair<Double, Int> {
        val visible = reviews.filter { it.moderatedStatus.equals("VISIBLE", ignoreCase = true) }
        if (visible.isEmpty()) return 0.0 to 0
        val avg = visible.map { it.rating.coerceIn(1, 5) }.average()
        return (Math.round(avg * 10.0) / 10.0) to visible.size
    }
}
