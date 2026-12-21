package com.zilo1002.cangxia.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 2.5.1.1 phone-synced place for the timeline. Only used when the writer turned the
 * 「时间轴同步手机位置」 setting on (which is also the only place the location permission is
 * ever asked for — the timeline itself never prompts). [refresh] is best effort: no
 * permission / no fix simply leaves the cached place (or nothing) in place.
 */
object DevicePlaceStore {
    const val PREFS = "cangxia_preferences"
    const val KEY_SYNC_ENABLED = "timeline_sync_device_place"
    private const val KEY_LAT = "device_place_lat"
    private const val KEY_LNG = "device_place_lng"
    private const val KEY_NAME = "device_place_name"
    private const val KEY_AT = "device_place_at"

    fun syncEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SYNC_ENABLED, false)

    fun setSyncEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SYNC_ENABLED, enabled).apply()
    }

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun cached(context: Context): PhotoLocation? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lat = prefs.getFloat(KEY_LAT, 0f).toDouble()
        val lng = prefs.getFloat(KEY_LNG, 0f).toDouble()
        if (lat == 0.0 && lng == 0.0) return null
        return PhotoLocation(lat, lng, prefs.getString(KEY_NAME, "").orEmpty())
    }

    fun cachedAt(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_AT, 0L)

    private fun save(context: Context, location: PhotoLocation, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_LAT, location.lat.toFloat()).putFloat(KEY_LNG, location.lng.toFloat())
            .putString(KEY_NAME, name).putLong(KEY_AT, System.currentTimeMillis()).apply()
    }

    /** Reads the phone's current position (last-known first, then a short current-location wait)
     *  and caches coordinates + a readable place name. Returns the cached place, or the previous
     *  cache when nothing new could be read. Call off the main thread. */
    fun refresh(context: Context): PhotoLocation? {
        if (!hasPermission(context)) return cached(context)
        val found = lastKnown(context) ?: currentLocation(context)
        if (found == null) return cached(context)
        val place = PhotoLocation(found.latitude, found.longitude)
        val name = runCatching { PhotoLocationStore.resolvePlaceName(context, place) }.getOrDefault("")
        save(context, place, name)
        return PhotoLocation(place.lat, place.lng, name)
    }

    private fun lastKnown(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationManager.FUSED_PROVIDER else "",
        ).filter { it.isNotEmpty() }
        for (provider in providers) {
            try {
                @Suppress("MissingPermission")
                manager.getLastKnownLocation(provider)?.let { return it }
            } catch (_: Exception) { /* try the next provider */ }
        }
        return null
    }

    private fun currentLocation(context: Context): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        var result: Location? = null
        val latch = CountDownLatch(1)
        try {
            @Suppress("MissingPermission")
            manager.getCurrentLocation(LocationManager.GPS_PROVIDER, null, context.mainExecutor) { location ->
                result = location; latch.countDown()
            }
            latch.await(6, TimeUnit.SECONDS)
        } catch (_: Exception) { /* fall through to the cache */ }
        return result
    }
}
