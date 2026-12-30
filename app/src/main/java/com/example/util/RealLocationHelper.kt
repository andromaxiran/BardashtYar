package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class CapturedGpsReading(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val utm: UtmCoordinate,
    val provider: String
)

sealed class GpsFetchResult {
    data class Success(val reading: CapturedGpsReading) : GpsFetchResult()
    data class Failure(val message: String) : GpsFetchResult()
}

object RealLocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): GpsFetchResult = withContext(Dispatchers.Main) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        val netEnabled = locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true

        // 1. Try FusedLocationProviderClient with timeout (works offline via GNSS chip too)
        val fusedResult = withTimeoutOrNull(7000L) {
            tryFusedLocation(context)
        }
        if (fusedResult != null) {
            val utm = GeoUtmConverter.latLonToUtm(fusedResult.latitude, fusedResult.longitude)
            return@withContext GpsFetchResult.Success(
                CapturedGpsReading(
                    latitude = fusedResult.latitude,
                    longitude = fusedResult.longitude,
                    accuracyMeters = fusedResult.accuracy,
                    utm = utm,
                    provider = fusedResult.provider ?: "GNSS"
                )
            )
        }

        // 2. Fallback to native LocationManager (works even without Google Play Services)
        if (locationManager != null && (gpsEnabled || netEnabled)) {
            val nativeResult = withTimeoutOrNull(8000L) {
                tryNativeLocationManager(locationManager, gpsEnabled, netEnabled)
            }
            if (nativeResult != null) {
                val utm = GeoUtmConverter.latLonToUtm(nativeResult.latitude, nativeResult.longitude)
                return@withContext GpsFetchResult.Success(
                    CapturedGpsReading(
                        latitude = nativeResult.latitude,
                        longitude = nativeResult.longitude,
                        accuracyMeters = nativeResult.accuracy,
                        utm = utm,
                        provider = nativeResult.provider ?: "GPS"
                    )
                )
            }

            // 3. Check fresh lastKnownLocation only if genuine from device
            val lastGps = if (gpsEnabled) runCatching {
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            }.getOrNull() else null
            val lastNet = if (netEnabled) runCatching {
                locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            }.getOrNull() else null
            val bestLast = listOfNotNull(lastGps, lastNet).maxByOrNull { it.time }
            if (bestLast != null) {
                val utm = GeoUtmConverter.latLonToUtm(bestLast.latitude, bestLast.longitude)
                return@withContext GpsFetchResult.Success(
                    CapturedGpsReading(
                        latitude = bestLast.latitude,
                        longitude = bestLast.longitude,
                        accuracyMeters = bestLast.accuracy,
                        utm = utm,
                        provider = "${bestLast.provider ?: "GPS"} (آخرین موقعیت)"
                    )
                )
            }
        }

        val reason = if (!gpsEnabled && !netEnabled) {
            "سرویس موقعیت‌یاب (GPS) دستگاه خاموش است. لطفاً GPS گوشی را روشن کرده و دوباره تلاش کنید."
        } else {
            "سیگنال واقعی GPS دریافت نشد. در فضای باز قرار بگیرید یا مختصات را دستی وارد نمایید."
        }
        GpsFetchResult.Failure(reason)
    }

    @SuppressLint("MissingPermission")
    private suspend fun tryFusedLocation(context: Context): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun tryNativeLocationManager(
        lm: LocationManager,
        gpsEnabled: Boolean,
        netEnabled: Boolean
    ): Location? = suspendCancellableCoroutine { cont ->
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                runCatching { lm.removeUpdates(this) }
                if (cont.isActive) cont.resume(location)
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        try {
            if (gpsEnabled) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener, Looper.getMainLooper())
            }
            if (netEnabled) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener, Looper.getMainLooper())
            }
            cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
        } catch (_: Throwable) {
            runCatching { lm.removeUpdates(listener) }
            if (cont.isActive) cont.resume(null)
        }
    }
}
