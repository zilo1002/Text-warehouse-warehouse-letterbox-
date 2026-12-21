package com.zilo1002.cangxia.data

import android.content.Context
import android.location.Geocoder
import android.os.Build
import java.io.File
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** A place carried by a photo (its EXIF GPS) and/or resolved to a readable name. (0, 0) is "no place". */
data class PhotoLocation(
    val lat: Double,
    val lng: Double,
    val name: String = "",
) {
    val hasCoordinates: Boolean get() = lat != 0.0 || lng != 0.0
}

/** What inserting a located photo should do with its place (2.5.1.1). */
enum class PhotoLocationDecision { FILL, ASK, SKIP }

/**
 * 2.5.1.1 photo-location rules, kept pure (and unit-testable) apart from the small Android reads at
 * the bottom. A note carries at most one place: the first one filled in wins and is never silently
 * overwritten by a later photo. Nothing is written without the writer's say-so: with the auto-fill
 * setting off (the default) the insert asks first; a photo with no GPS is simply skipped.
 */
object PhotoLocationStore {
    const val PREFS = "cangxia_preferences"
    const val KEY_AUTO_FILL = "photo_location_auto_fill"

    fun hasLocation(lat: Double, lng: Double, name: String): Boolean =
        lat != 0.0 || lng != 0.0 || name.isNotBlank()

    /** Existing place if there is one, else [candidate] (clamped, null when the candidate has no place). */
    fun firstWins(existingLat: Double, existingLng: Double, existingName: String, candidate: PhotoLocation?): PhotoLocation? {
        if (hasLocation(existingLat, existingLng, existingName)) return PhotoLocation(existingLat, existingLng, existingName)
        if (candidate == null) return null
        if (!candidate.hasCoordinates && candidate.name.isBlank()) return null
        return PhotoLocation(candidate.lat.coerceIn(-90.0, 90.0), candidate.lng.coerceIn(-180.0, 180.0), candidate.name.trim())
    }

    fun decide(candidate: PhotoLocation?, existingLat: Double, existingLng: Double, existingName: String, autoFill: Boolean): PhotoLocationDecision {
        if (candidate == null || !candidate.hasCoordinates) return PhotoLocationDecision.SKIP
        if (hasLocation(existingLat, existingLng, existingName)) return PhotoLocationDecision.SKIP
        return if (autoFill) PhotoLocationDecision.FILL else PhotoLocationDecision.ASK
    }

    /** Card text when no readable place name was resolved. */
    fun coordinateText(lat: Double, lng: Double): String = String.format(Locale.US, "%.4f, %.4f", lat, lng)

    fun labelFor(lat: Double, lng: Double, name: String): String =
        name.trim().ifBlank { coordinateText(lat, lng) }

    /**
     * Parses one EXIF GPS coordinate: degrees/minutes/seconds rationals ("39/1,15/1,3000/100")
     * with an N/S/E/W [ref], or a plain decimal. Null for anything unreadable.
     */
    fun parseExifCoordinate(value: String?, ref: String?): Double? {
        val text = value?.trim().orEmpty()
        if (text.isEmpty()) return null
        val magnitude = if (',' in text) {
            val parts = text.split(',').map { it.trim() }
            if (parts.size != 3) return null
            val numbers = parts.map { parseRational(it) ?: return null }
            kotlin.math.abs(numbers[0]) + kotlin.math.abs(numbers[1]) / 60.0 + kotlin.math.abs(numbers[2]) / 3600.0
        } else {
            parseRational(text) ?: return null
        }
        if (!magnitude.isFinite()) return null
        val hemisphere = ref?.trim()?.uppercase(Locale.US).orEmpty()
        return if (hemisphere == "S" || hemisphere == "W") -magnitude else magnitude
    }

    private fun parseRational(text: String): Double? {
        val bits = text.split('/')
        return try {
            when (bits.size) {
                1 -> bits[0].trim().toDouble()
                2 -> {
                    val den = bits[1].trim().toDouble()
                    if (den == 0.0) null else bits[0].trim().toDouble() / den
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    // --- Android side: reading the copied file, resolving a name, the setting. ---

    /** GPS from a copied media file's EXIF; null when there is none (never throws, never invents a place). */
    fun readExif(file: File): PhotoLocation? {
        if (!file.isFile) return null
        return try {
            val exif = android.media.ExifInterface(file.absolutePath)
            val lat = parseExifCoordinate(exif.getAttribute(android.media.ExifInterface.TAG_GPS_LATITUDE), exif.getAttribute(android.media.ExifInterface.TAG_GPS_LATITUDE_REF))
            val lng = parseExifCoordinate(exif.getAttribute(android.media.ExifInterface.TAG_GPS_LONGITUDE), exif.getAttribute(android.media.ExifInterface.TAG_GPS_LONGITUDE_REF))
            if (lat == null || lng == null || (lat == 0.0 && lng == 0.0)) null
            else if (lat !in -90.0..90.0 || lng !in -180.0..180.0) null
            else PhotoLocation(lat, lng)
        } catch (_: Exception) {
            null
        }
    }

    fun readExif(context: Context, fileName: String): PhotoLocation? = readExif(MediaFiles.file(context, fileName))

    /** Best readable name for [location] from the system geocoder; "" when it cannot answer. Call off the main thread. */
    fun resolvePlaceName(context: Context, location: PhotoLocation): String {
        if (!location.hasCoordinates) return ""
        // 2.5.1.5: API 33+ uses the listener form (the synchronous getFromLocation is deprecated
        // there and can block/fail silently); below 33 the synchronous call stays. Either way a
        // failure yields "" and callers fall back to coordinates, never a blank place.
        val results: List<android.location.Address>? = try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val latch = CountDownLatch(1)
                var got: List<android.location.Address>? = null
                var failed = false
                geocoder.getFromLocation(location.lat, location.lng, 1, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: List<android.location.Address>) { got = addresses; latch.countDown() }
                    override fun onError(errorMessage: String?) { failed = true; latch.countDown() }
                })
                latch.await(8, TimeUnit.SECONDS)
                if (failed) null else got
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(location.lat, location.lng, 1)
            }
        } catch (_: Exception) {
            null
        }
        val address = results?.firstOrNull() ?: return ""
        return placeLabel(listOf(address.locality, address.subLocality, address.adminArea, address.countryName, address.featureName))
    }

    fun placeLabel(parts: List<String?>): String =
        parts.map { it?.trim().orEmpty() }.filter { it.isNotEmpty() }.distinct().joinToString(", ")

    fun autoFillEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO_FILL, false)

    fun setAutoFillEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO_FILL, enabled).apply()
    }
}

/** Whether this note already carries a place (2.5.1.1). */
fun Note.hasPhotoLocation(): Boolean = PhotoLocationStore.hasLocation(locationLat, locationLng, locationName)
