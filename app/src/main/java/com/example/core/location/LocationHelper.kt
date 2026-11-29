package com.example.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

sealed interface GpsLocationResult {
    data class Success(
        val approxPoint: ApproxPoint,
        val nearestDistrict: String,
        val isWithinMaharashtra: Boolean
    ) : GpsLocationResult

    data object PermissionDenied : GpsLocationResult
    data object GpsDisabled : GpsLocationResult
    data class Unavailable(val reason: String) : GpsLocationResult
}

/**
 * Privacy-first on-demand Android location helper.
 * Requests only a single coarse/balanced location fix when invoked by the user,
 * never runs continuous background tracking, and immediately quantizes coordinates.
 */
object LocationHelper {

    val REQUIRED_LOCATION_PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun isLocationServiceEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    fun openLocationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchSingleApproximateLocation(context: Context): GpsLocationResult {
        if (!hasLocationPermission(context)) {
            return GpsLocationResult.PermissionDenied
        }
        if (!isLocationServiceEnabled(context)) {
            return GpsLocationResult.GpsDisabled
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        return try {
            val fresh = runCatching {
                fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
            }.getOrNull()

            val location = fresh ?: runCatching {
                fusedClient.lastLocation.await()
            }.getOrNull()

            if (location == null) {
                GpsLocationResult.Unavailable("Could not determine approximate GPS signal. Please try again or choose your Maharashtra district manually.")
            } else {
                val insideMh = MaharashtraGeoHelper.isWithinMaharashtra(location.latitude, location.longitude)
                val quantized = if (insideMh) {
                    MaharashtraGeoHelper.quantizeForPrivacy(location.latitude, location.longitude)
                } else {
                    // Never store or expose out-of-Maharashtra coordinates
                    MaharashtraGeoHelper.districtCenter("Pune") ?: ApproxPoint(18.52, 73.86)
                }
                val nearestDistrict = MaharashtraGeoHelper.nearestDistrict(location.latitude, location.longitude)
                GpsLocationResult.Success(
                    approxPoint = quantized,
                    nearestDistrict = nearestDistrict,
                    isWithinMaharashtra = insideMh
                )
            }
        } catch (e: Exception) {
            GpsLocationResult.Unavailable(e.localizedMessage ?: "Location temporarily unavailable.")
        } finally {
            cts.cancel()
        }
    }
}
