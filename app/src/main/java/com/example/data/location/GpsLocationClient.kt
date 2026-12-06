package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.domain.calculator.PrayerTimeCalculator
import com.example.domain.model.LocationSource
import com.example.domain.model.OfflineCityGazetteer
import com.example.domain.model.UserLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed interface GpsResult {
  data class Success(val location: UserLocation) : GpsResult

  data object PermissionDenied : GpsResult

  data object LocationServicesDisabled : GpsResult

  data class Error(val message: String) : GpsResult
}

class GpsLocationClient(private val context: Context) {

  private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

  fun hasLocationPermission(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  fun isLocationEnabled(): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      lm.isLocationEnabled
    } else {
      @Suppress("DEPRECATION")
      lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
  }

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentGpsLocation(): GpsResult {
    if (!hasLocationPermission()) {
      return GpsResult.PermissionDenied
    }
    if (!isLocationEnabled()) {
      return GpsResult.LocationServicesDisabled
    }

    // 1. Try FusedLocationProviderClient (works offline via cached/GNSS satellites)
    val fusedFresh = withTimeoutOrNull(7_000L) { awaitCurrentLocation() }
    val resolved: Location? =
      fusedFresh
        ?: awaitLastLocation()
        // 2. Pure hardware LocationManager GPS_PROVIDER fallback for strictly offline / AOSP devices
        ?: withTimeoutOrNull(7_000L) { awaitHardwareGpsLocation() }
        ?: getBestLastKnownPlatformLocation()

    if (resolved == null) {
      return GpsResult.Error(
        "Unable to obtain a GPS satellite fix yet. Try moving outdoors or pick a city offline."
      )
    }

    val placeName =
      resolvePlaceNameOfflineFirst(resolved.latitude, resolved.longitude)
        ?: PrayerTimeCalculator.formatCoordinates(resolved.latitude, resolved.longitude)

    return GpsResult.Success(
      UserLocation(
        latitude = resolved.latitude,
        longitude = resolved.longitude,
        placeName = placeName,
        timezoneId = TimeZone.getDefault().id,
        source = LocationSource.GPS,
        accuracyMeters = if (resolved.hasAccuracy()) resolved.accuracy else null,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun resolvePlaceNameOfflineFirst(latitude: Double, longitude: Double): String? {
    // Try online Geocoder quickly if present, then immediately fall back to bundled offline gazetteer
    val geocoded = reverseGeocode(latitude, longitude)
    if (!geocoded.isNullOrBlank()) return geocoded
    return OfflineCityGazetteer.findNearestCityLabel(latitude, longitude)
  }

  @SuppressLint("MissingPermission")
  private suspend fun awaitCurrentLocation(): Location? =
    suspendCancellableCoroutine { cont ->
      val cts = CancellationTokenSource()
      cont.invokeOnCancellation { cts.cancel() }
      try {
        fusedClient
          .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
          .addOnSuccessListener { location ->
            if (cont.isActive) cont.resume(location)
          }
          .addOnFailureListener {
            if (cont.isActive) cont.resume(null)
          }
      } catch (_: Exception) {
        if (cont.isActive) cont.resume(null)
      }
    }

  @SuppressLint("MissingPermission")
  private suspend fun awaitLastLocation(): Location? =
    suspendCancellableCoroutine { cont ->
      try {
        fusedClient.lastLocation
          .addOnSuccessListener { location ->
            if (cont.isActive) cont.resume(location)
          }
          .addOnFailureListener {
            if (cont.isActive) cont.resume(null)
          }
      } catch (_: Exception) {
        if (cont.isActive) cont.resume(null)
      }
    }

  @SuppressLint("MissingPermission")
  private suspend fun awaitHardwareGpsLocation(): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val provider =
      when {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        else -> return null
      }

    return suspendCancellableCoroutine { cont ->
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val signal = android.os.CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        try {
          lm.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
            if (cont.isActive) cont.resume(location)
          }
        } catch (_: Exception) {
          if (cont.isActive) cont.resume(null)
        }
      } else {
        val listener =
          object : LocationListener {
            override fun onLocationChanged(location: Location) {
              lm.removeUpdates(this)
              if (cont.isActive) cont.resume(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit
          }
        cont.invokeOnCancellation { lm.removeUpdates(listener) }
        try {
          @Suppress("DEPRECATION")
          lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
        } catch (_: Exception) {
          if (cont.isActive) cont.resume(null)
        }
      }
    }
  }

  @SuppressLint("MissingPermission")
  private fun getBestLastKnownPlatformLocation(): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers =
      listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
      )
    return providers
      .mapNotNull { provider ->
        runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
      }
      .maxByOrNull { it.time }
  }

  suspend fun reverseGeocode(latitude: Double, longitude: Double): String? {
    if (!Geocoder.isPresent()) return null
    val geocoder = Geocoder(context, Locale.getDefault())
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        withTimeoutOrNull(2_000L) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(
              latitude,
              longitude,
              1,
              object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                  if (cont.isActive) {
                    cont.resume(formatAddress(addresses.firstOrNull()))
                  }
                }

                override fun onError(errorMessage: String?) {
                  if (cont.isActive) cont.resume(null)
                }
              },
            )
          }
        }
      } else {
        withContext(Dispatchers.IO) {
          @Suppress("DEPRECATION")
          val addresses = geocoder.getFromLocation(latitude, longitude, 1)
          formatAddress(addresses?.firstOrNull())
        }
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun formatAddress(address: Address?): String? {
    if (address == null) return null
    val city = address.locality ?: address.subAdminArea ?: address.adminArea
    val country = address.countryName
    return when {
      !city.isNullOrBlank() && !country.isNullOrBlank() -> "$city, $country"
      !city.isNullOrBlank() -> city
      !country.isNullOrBlank() -> country
      else -> null
    }
  }
}
