package com.lumina.weather.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.lumina.weather.core.model.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

class LocationProvider(private val context: Context) {

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun currentPlace(): Place? = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

        val last = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        val location = if (last != null && System.currentTimeMillis() - last.time < 10 * 60 * 1000L) {
            last
        } else {
            requestFresh(manager, providers) ?: last
        } ?: return@withContext null

        val address = runCatching {
            @Suppress("DEPRECATION")
            Geocoder(context, Locale.SIMPLIFIED_CHINESE)
                .getFromLocation(location.latitude, location.longitude, 1)
                ?.firstOrNull()
        }.getOrNull()

        val name = address?.locality
            ?: address?.subAdminArea
            ?: address?.adminArea
            ?: "当前位置"
        val admin = address?.adminArea
            ?: address?.subAdminArea
            ?: address?.countryName

        Place(
            id = -1L,
            name = name,
            admin1 = admin,
            country = address?.countryName,
            latitude = location.latitude,
            longitude = location.longitude,
            timezone = TimeZone.getDefault().id,
            isCurrent = true
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFresh(manager: LocationManager, providers: List<String>): Location? {
        val provider = providers.firstOrNull() ?: return null
        return withTimeoutOrNull(8_000L) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                suspendCancellableCoroutine { continuation ->
                    val signal = CancellationSignal()
                    manager.getCurrentLocation(
                        provider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->
                        if (continuation.isActive) continuation.resume(location)
                    }
                    continuation.invokeOnCancellation { signal.cancel() }
                }
            } else {
                @Suppress("DEPRECATION")
                suspendCancellableCoroutine { continuation ->
                    val listener = object : android.location.LocationListener {
                        override fun onLocationChanged(location: Location) {
                            if (continuation.isActive) continuation.resume(location)
                        }

                        override fun onProviderEnabled(provider: String) = Unit

                        override fun onProviderDisabled(provider: String) = Unit

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
                    }
                    manager.requestSingleUpdate(provider, listener, android.os.Looper.getMainLooper())
                    continuation.invokeOnCancellation {
                        runCatching { manager.removeUpdates(listener) }
                    }
                }
            }
        }
    }
}
