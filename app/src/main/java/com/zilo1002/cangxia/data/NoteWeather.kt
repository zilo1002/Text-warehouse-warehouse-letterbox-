package com.zilo1002.cangxia.data

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

/** One day's weather, as cached on a note / in the device cache. [text] is the Chinese word ("" = none). */
data class NoteWeather(val text: String, val tempC: Double) {
    val hasWeather: Boolean get() = text.isNotBlank()
}

/**
 * 2.5.1.1 timeline weather: pure rules (WMO code -> Chinese word, archive JSON parsing, the
 * weather+place line for a group) plus a small best-effort Open-Meteo archive fetch. Fetching
 * never throws and never invents data: offline / no answer just leaves the cache empty.
 * The archive endpoint needs no key: daily weather_code + temperature_2m_max for one past date.
 */
object NoteWeatherStore {
    fun textForCode(code: Int): String = when (code) {
        0, 1 -> "晴"
        2 -> "多云"
        3 -> "阴"
        45, 48 -> "雾"
        51, 53, 55 -> "毛毛雨"
        56, 57 -> "冻雨"
        61 -> "小雨"
        63 -> "中雨"
        65 -> "大雨"
        66, 67 -> "冻雨"
        71 -> "小雪"
        73 -> "中雪"
        75 -> "大雪"
        77 -> "雪粒"
        80, 81 -> "阵雨"
        82 -> "暴雨"
        85, 86 -> "阵雪"
        95 -> "雷阵雨"
        96, 99 -> "雷阵雨伴冰雹"
        else -> ""
    }

    /** 「小雨 19°」; "" when there is no weather word. */
    fun formatWeather(text: String, tempC: Double): String {
        val word = text.trim()
        if (word.isEmpty()) return ""
        return "$word ${tempC.roundToInt()}°"
    }

    /**
     * Parses an Open-Meteo archive (or forecast) daily payload for [dateIso] (yyyy-MM-dd):
     * {"daily":{"time":[...],"weather_code":[...],"temperature_2m_max":[...]}}. Pure regex parsing
     * (no org.json) so it runs in plain JVM unit tests. Null when the date / values are absent.
     */
    fun parseArchiveDaily(jsonText: String, dateIso: String): NoteWeather? {
        val timeAt = jsonText.indexOf("\"time\"")
        if (timeAt < 0) return null
        val dateRe = Regex("\"" + Regex.escape(dateIso) + "\"")
        val datePos = dateRe.find(jsonText, timeAt)?.range?.first ?: return null
        val codeAt = jsonText.indexOf("\"weather_code\"", datePos)
        if (codeAt < 0) return null
        val code = Regex("-?\\d+").find(jsonText, codeAt + "\"weather_code\"".length, )?.value?.toIntOrNull() ?: return null
        val word = textForCode(code)
        if (word.isEmpty()) return null
        val tempAt = jsonText.indexOf("\"temperature_2m_max\"", datePos)
        if (tempAt < 0) return null
        val tempText = Regex("-?\\d+(?:\\.\\d+)?").find(jsonText, tempAt + "\"temperature_2m_max\"".length)?.value ?: return null
        val temp = tempText.toDoubleOrNull() ?: return null
        return NoteWeather(word, temp)
    }

/** 2.5.1.2: the group's representative date (yyyy-MM-dd) — the newest note's local date, the
     *  day whose weather the device line shows; null for an empty group. Pure. */
    fun representativeDateIso(notes: List<Note>, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String? =
        notes.maxByOrNull { it.createdAt }?.let {
            java.time.Instant.ofEpochMilli(it.createdAt).atZone(zone).toLocalDate().toString()
        }

    /** Best-effort one-day archive lookup. Call off the main thread; null on any failure. */

    fun fetchArchive(lat: Double, lng: Double, dateIso: String): NoteWeather? {
        if (lat == 0.0 && lng == 0.0) return null
        val url = "https://archive-api.open-meteo.com/v1/archive?latitude=$lat&longitude=$lng&start_date=$dateIso&end_date=$dateIso&daily=weather_code,temperature_2m_max&timezone=auto"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000; requestMethod = "GET"
                setRequestProperty("User-Agent", "Cangxia/2.5.1.1")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseArchiveDaily(body, dateIso)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * The weather+place line under a timeline group header, in priority order:
     * 1) [deviceLine] — the phone-synced place/weather line, when the writer enabled it and the
     *    phone position was readable;
     * 2) the first note in the group carrying a weather cache: 「小雨 19° · 广州市」;
     * 3) the first note in the group carrying only a place: its place label;
     * 4) null — the whole line is omitted, nothing is invented.
     */
    fun groupLine(notes: List<Note>, deviceLine: String? = null): String? {
        deviceLine?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        val weathered = notes.firstOrNull { it.weatherText.isNotBlank() }
        if (weathered != null) {
            val weather = formatWeather(weathered.weatherText, weathered.weatherTempC)
            val place = if (PhotoLocationStore.hasLocation(weathered.locationLat, weathered.locationLng, weathered.locationName))
                PhotoLocationStore.labelFor(weathered.locationLat, weathered.locationLng, weathered.locationName) else ""
            return listOf(weather, place).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotEmpty() }
        }
        val located = notes.firstOrNull { PhotoLocationStore.hasLocation(it.locationLat, it.locationLng, it.locationName) }
            ?: return null
        return PhotoLocationStore.labelFor(located.locationLat, located.locationLng, located.locationName).takeIf { it.isNotBlank() }
    }

    /** 「小雨 19° · 广州市」 from a device place + its weather; place-only when weather is missing. */
    fun deviceLine(cityLabel: String, weather: NoteWeather?): String? {
        val place = cityLabel.trim()
        val weatherText = weather?.let { formatWeather(it.text, it.tempC) }.orEmpty()
        return listOf(weatherText, place).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotEmpty() }
    }
}

/** Per-date device-weather cache in SharedPreferences, keyed by date + rounded coordinates. */
object DeviceWeatherCache {
    private const val PREFS = "cangxia_preferences"
    /** Cache key for one coordinate+date weather entry (rounded to ~100 m; pure). */
    fun keyFor(lat: Double, lng: Double, dateIso: String): String =
        "device_weather_" + dateIso + "@" + String.format(Locale.US, "%.3f,%.3f", lat, lng)

    private fun key(lat: Double, lng: Double, dateIso: String): String = keyFor(lat, lng, dateIso)

    fun get(context: Context, lat: Double, lng: Double, dateIso: String): NoteWeather? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key(lat, lng, dateIso), null) ?: return null
        val bits = raw.split("|")
        val text = bits.getOrNull(0).orEmpty()
        val temp = bits.getOrNull(1)?.toDoubleOrNull() ?: return null
        if (text.isBlank()) return null
        return NoteWeather(text, temp)
    }

    fun put(context: Context, lat: Double, lng: Double, dateIso: String, weather: NoteWeather) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key(lat, lng, dateIso), weather.text + "|" + weather.tempC).apply()
    }
}
