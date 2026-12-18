package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.data.model.GeoPointData
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.security.SecureRandom
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.tasks.await

object LocationHelper {
  private val secureRandom = SecureRandom()

  fun hasLocationPermission(context: Context): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  /**
   * Shifts coordinates within an approximate ring (250m..450m) using SecureRandom
   * so personal home addresses cannot be pinpointed on public maps.
   */
  fun obscureCoordinates(
    latitude: Double,
    longitude: Double,
    minMeters: Double = 250.0,
    maxMeters: Double = 450.0,
  ): GeoPointData {
    val distance = minMeters + secureRandom.nextDouble() * (maxMeters - minMeters)
    val angle = secureRandom.nextDouble() * 2.0 * PI
    val earthRadiusMeters = 6_371_000.0

    val dLat = (distance * cos(angle) / earthRadiusMeters) * (180.0 / PI)
    val cosLat = cos(Math.toRadians(latitude)).coerceAtLeast(0.1)
    val dLng = (distance * sin(angle) / (earthRadiusMeters * cosLat)) * (180.0 / PI)

    return GeoPointData(
      latitude = (latitude + dLat).coerceIn(-89.9, 89.9),
      longitude = (longitude + dLng).coerceIn(-179.9, 179.9),
    )
  }

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentLocation(context: Context): GeoPointData? {
    if (!hasLocationPermission(context)) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    return try {
      val tokenSource = CancellationTokenSource()
      val current =
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token).await()
      if (current != null) {
        GeoPointData(current.latitude, current.longitude)
      } else {
        val last = client.lastLocation.await()
        last?.let { GeoPointData(it.latitude, it.longitude) }
      }
    } catch (_: Exception) {
      try {
        val last = client.lastLocation.await()
        last?.let { GeoPointData(it.latitude, it.longitude) }
      } catch (_: Exception) {
        null
      }
    }
  }
}
