package com.example.core.location

import com.example.data.model.PublicProfile
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class ApproxPoint(
    val lat: Double,
    val lng: Double
)

/**
 * Privacy-preserving geospatial helper strictly scoped to Maharashtra, India.
 * Never exposes or stores exact GPS coordinates: coordinates are quantized to a ~2.2 km grid
 * and all distance displays are approximate.
 */
object MaharashtraGeoHelper {

    const val MIN_MH_LAT = 15.5
    const val MAX_MH_LAT = 22.2
    const val MIN_MH_LNG = 72.5
    const val MAX_MH_LNG = 81.0
    private const val PRIVACY_GRID_DEGREES = 0.02 // ~2.2 km quantization cell
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Approximate headquarters coordinates for all 36 official districts of Maharashtra.
     */
    val DISTRICT_CENTERS: Map<String, ApproxPoint> = mapOf(
        "Ahilyanagar (Ahmednagar)" to ApproxPoint(19.0948, 74.7480),
        "Akola" to ApproxPoint(20.7002, 77.0082),
        "Amravati" to ApproxPoint(20.9320, 77.7523),
        "Beed" to ApproxPoint(18.9891, 75.7601),
        "Bhandara" to ApproxPoint(21.1702, 79.6552),
        "Buldhana" to ApproxPoint(20.5292, 76.1842),
        "Chandrapur" to ApproxPoint(19.9615, 79.2961),
        "Chhatrapati Sambhajinagar (Aurangabad)" to ApproxPoint(19.8762, 75.3433),
        "Dharashiv (Osmanabad)" to ApproxPoint(18.1861, 76.0419),
        "Dhule" to ApproxPoint(20.9042, 74.7749),
        "Gadchiroli" to ApproxPoint(20.1809, 80.0015),
        "Gondia" to ApproxPoint(21.4624, 80.1960),
        "Hingoli" to ApproxPoint(19.7173, 77.1494),
        "Jalgaon" to ApproxPoint(21.0077, 75.5626),
        "Jalna" to ApproxPoint(19.8347, 75.8816),
        "Kolhapur" to ApproxPoint(16.7050, 74.2433),
        "Latur" to ApproxPoint(18.4088, 76.5604),
        "Mumbai" to ApproxPoint(18.9388, 72.8354),
        "Mumbai Suburban" to ApproxPoint(19.1136, 72.8697),
        "Nagpur" to ApproxPoint(21.1458, 79.0882),
        "Nanded" to ApproxPoint(19.1383, 77.3210),
        "Nandurbar" to ApproxPoint(21.3700, 74.2400),
        "Nashik" to ApproxPoint(19.9975, 73.7898),
        "Palghar" to ApproxPoint(19.6967, 72.7699),
        "Parbhani" to ApproxPoint(19.2608, 76.7748),
        "Pune" to ApproxPoint(18.5204, 73.8567),
        "Raigad" to ApproxPoint(18.5158, 73.1822),
        "Ratnagiri" to ApproxPoint(16.9902, 73.3120),
        "Sangli" to ApproxPoint(16.8524, 74.5815),
        "Satara" to ApproxPoint(17.6805, 74.0183),
        "Sindhudurg" to ApproxPoint(16.1700, 73.7000),
        "Solapur" to ApproxPoint(17.6599, 75.9064),
        "Thane" to ApproxPoint(19.2183, 72.9781),
        "Wardha" to ApproxPoint(20.7453, 78.6022),
        "Washim" to ApproxPoint(20.1119, 77.1317),
        "Yavatmal" to ApproxPoint(20.3888, 78.1204)
    )

    fun isWithinMaharashtra(lat: Double, lng: Double): Boolean {
        return lat in MIN_MH_LAT..MAX_MH_LAT && lng in MIN_MH_LNG..MAX_MH_LNG
    }

    /**
     * Quantizes raw coordinates onto a ~2.2 km privacy grid so exact GPS location is never stored.
     */
    fun quantizeForPrivacy(lat: Double, lng: Double): ApproxPoint {
        val qLat = ((lat / PRIVACY_GRID_DEGREES).roundToInt() * PRIVACY_GRID_DEGREES)
            .coerceIn(MIN_MH_LAT, MAX_MH_LAT)
        val qLng = ((lng / PRIVACY_GRID_DEGREES).roundToInt() * PRIVACY_GRID_DEGREES)
            .coerceIn(MIN_MH_LNG, MAX_MH_LNG)
        // Round to 3 decimal places to keep clean finite doubles
        return ApproxPoint(
            lat = (qLat * 1000.0).roundToInt() / 1000.0,
            lng = (qLng * 1000.0).roundToInt() / 1000.0
        )
    }

    fun districtCenter(district: String): ApproxPoint? = DISTRICT_CENTERS[district.trim()]

    fun nearestDistrict(lat: Double, lng: Double): String {
        return DISTRICT_CENTERS.minByOrNull { (_, pt) ->
            rawDistanceKm(lat, lng, pt.lat, pt.lng)
        }?.key ?: "Pune"
    }

    /**
     * Resolves a profile's coarse location point without ever exposing exact GPS.
     * Falls back seamlessly to the profile's Maharashtra district center if GPS was never granted.
     */
    fun resolveProfileApproxPoint(profile: PublicProfile): ApproxPoint? {
        val lat = profile.approxLat
        val lng = profile.approxLng
        if (lat != null && lng != null && isWithinMaharashtra(lat, lng)) {
            return ApproxPoint(lat, lng)
        }
        return districtCenter(profile.district)
    }

    /**
     * Computes approximate integer distance in km using Haversine formula.
     * Returns at least 1 km when two points fall inside the same coarse bucket to protect privacy.
     */
    fun approximateDistanceKm(from: ApproxPoint, to: ApproxPoint): Int {
        val raw = rawDistanceKm(from.lat, from.lng, to.lat, to.lng)
        return raw.roundToInt().coerceAtLeast(1)
    }

    fun rawDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2.0) * sin(dLng / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    fun formatApproxDistanceLabel(distanceKm: Int?, langCode: String): String {
        if (distanceKm == null) {
            return when (langCode) {
                "mr" -> "महाराष्ट्र"
                "hi" -> "महाराष्ट्र"
                else -> "Maharashtra"
            }
        }
        return when {
            distanceKm <= 2 -> when (langCode) {
                "mr" -> "~2 किमी जवळ"
                "hi" -> "~2 किमी पास"
                else -> "< 2 km away"
            }
            else -> when (langCode) {
                "mr" -> "~$distanceKm किमी"
                "hi" -> "~$distanceKm किमी"
                else -> "~$distanceKm km"
            }
        }
    }
}
