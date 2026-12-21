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
    private const val KEY_SOURCE = "timeline_place_source"
    // 2.5.1.2: the stored source is a FIXED string ("device"/"manual"), never an enum name —
    // release obfuscation may rename enum constants, and a renamed read would silently lose a
    // hand-entered place. Old values written by the unreleased 2.5.1.2 builds ("DEVICE"/"MANUAL")
    // are still read, so an existing manual choice survives the upgrade.
    private const val SOURCE_DEVICE = "device"
    private const val SOURCE_MANUAL = "manual"
    private const val KEY_MANUAL_LAT = "timeline_place_manual_lat"
    private const val KEY_MANUAL_LNG = "timeline_place_manual_lng"
    private const val KEY_MANUAL_NAME = "timeline_place_manual_name"
    private const val KEY_LAT = "device_place_lat"
    private const val KEY_LNG = "device_place_lng"
    private const val KEY_NAME = "device_place_name"
    private const val KEY_AT = "device_place_at"

    fun syncEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SYNC_ENABLED, false)

    fun setSyncEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SYNC_ENABLED, enabled).apply()
    }

    /** 2.5.1.2: turning the phone source on (settings switch or timeline chooser) also makes it
     *  the chosen source and drops any hand-entered place, so manual never silently outlives it. */
    fun setDeviceEnabled(context: Context, enabled: Boolean) {
        setSyncEnabled(context, enabled)
        if (enabled) chooseDevice(context)
    }

    /** The writer's timeline place choice (2.5.1.2); DEVICE until a manual place is chosen. */
    fun choice(context: Context): TimelinePlaceChoice {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_SOURCE, "")
        val source = if (stored == SOURCE_MANUAL || stored == TimelinePlaceSource.MANUAL.name)
            TimelinePlaceSource.MANUAL else TimelinePlaceSource.DEVICE
        val lat = prefs.getFloat(KEY_MANUAL_LAT, 0f).toDouble()
        val lng = prefs.getFloat(KEY_MANUAL_LNG, 0f).toDouble()
        val name = prefs.getString(KEY_MANUAL_NAME, "").orEmpty()
        val manual = if (name.isNotBlank() && (lat != 0.0 || lng != 0.0)) PhotoLocation(lat, lng, name) else null
        return TimelinePlaceChoice(source, manual)
    }

    /** Switch back to the phone source and forget the hand-entered place. */
    fun chooseDevice(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SOURCE, SOURCE_DEVICE)
            .remove(KEY_MANUAL_LAT).remove(KEY_MANUAL_LNG).remove(KEY_MANUAL_NAME)
            .apply()
    }

    /** Store the hand-entered place (already resolved to coordinates) as the chosen source. */
    fun chooseManual(context: Context, place: PhotoLocation) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SOURCE, SOURCE_MANUAL)
            .putFloat(KEY_MANUAL_LAT, place.lat.toFloat())
            .putFloat(KEY_MANUAL_LNG, place.lng.toFloat())
            .putString(KEY_MANUAL_NAME, place.name)
            .apply()
    }

    /** Outcome of resolving a typed place name: found / nothing matched / resolver unavailable. */
    sealed class GeocodeOutcome {
        data class Found(val place: PhotoLocation) : GeocodeOutcome()
        object NotFound : GeocodeOutcome()
        object Unavailable : GeocodeOutcome()
    }

    /** Resolves a hand-typed place name to coordinates with the system Geocoder (on-device
     *  service; no endpoint of ours). Prefers the matched locality name, falling back to the
     *  text the writer typed. Call off the main thread; never throws. The writer's previous
     *  choice is untouched unless the caller saves a Found result. */
    fun geocodeName(context: Context, typed: String): GeocodeOutcome {
        val query = typed.trim()
        if (query.isEmpty()) return GeocodeOutcome.NotFound
        val geocoder = try {
            android.location.Geocoder(context, java.util.Locale.getDefault())
        } catch (_: Exception) {
            return GeocodeOutcome.Unavailable
        }
        val addresses: List<android.location.Address>? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val latch = CountDownLatch(1)
                var got: List<android.location.Address>? = null
                var failed = false
                geocoder.getFromLocationName(query, 1, object : android.location.Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: List<android.location.Address>) { got = addresses; latch.countDown() }
                    override fun onError(errorMessage: String?) { failed = true; latch.countDown() }
                })
                latch.await(8, TimeUnit.SECONDS)
                if (failed) null else got
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 1)
            }
        } catch (_: Exception) {
            return GeocodeOutcome.Unavailable
        }
        val first = addresses?.firstOrNull() ?: return GeocodeOutcome.NotFound
        val canonical = listOfNotNull(
            first.locality, first.subAdminArea, first.adminArea,
            first.getAddressLine(0)?.substringBefore(",")?.trim()?.takeIf { it.isNotEmpty() },
        ).firstOrNull()?.trim().orEmpty()
        return GeocodeOutcome.Found(PhotoLocation(first.latitude, first.longitude, canonical.ifBlank { query }))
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
