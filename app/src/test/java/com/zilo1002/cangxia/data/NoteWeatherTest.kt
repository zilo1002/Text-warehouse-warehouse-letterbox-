package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 2.5.1.1: WMO weather words, archive parsing and the timeline group weather+place line. */
class NoteWeatherTest {
    @Test
    fun wmoCodesMapToChineseWordsAndUnknownStaysEmpty() {
        assertEquals("晴", NoteWeatherStore.textForCode(0))
        assertEquals("晴", NoteWeatherStore.textForCode(1))
        assertEquals("多云", NoteWeatherStore.textForCode(2))
        assertEquals("阴", NoteWeatherStore.textForCode(3))
        assertEquals("雾", NoteWeatherStore.textForCode(45))
        assertEquals("雾", NoteWeatherStore.textForCode(48))
        assertEquals("小雨", NoteWeatherStore.textForCode(61))
        assertEquals("中雨", NoteWeatherStore.textForCode(63))
        assertEquals("大雨", NoteWeatherStore.textForCode(65))
        assertEquals("小雪", NoteWeatherStore.textForCode(71))
        assertEquals("大雪", NoteWeatherStore.textForCode(75))
        assertEquals("阵雨", NoteWeatherStore.textForCode(80))
        assertEquals("暴雨", NoteWeatherStore.textForCode(82))
        assertEquals("雷阵雨", NoteWeatherStore.textForCode(95))
        assertEquals("雷阵雨伴冰雹", NoteWeatherStore.textForCode(96))
        assertEquals("", NoteWeatherStore.textForCode(4))
        assertEquals("", NoteWeatherStore.textForCode(-1))
    }

    @Test
    fun weatherFormatsAsWordPlusRoundedTemp() {
        assertEquals("小雨 19°", NoteWeatherStore.formatWeather("小雨", 19.2))
        assertEquals("小雨 20°", NoteWeatherStore.formatWeather(" 小雨 ", 19.5))
        assertEquals("", NoteWeatherStore.formatWeather("", 19.2))
        assertEquals("", NoteWeatherStore.formatWeather("  ", 19.2))
    }

    @Test
    fun archiveDailyParsesOneDayAndMissesStayNull() {
        val json = """{"latitude":23.14,"daily":{"time":["2025-02-20"],"weather_code":[61],"temperature_2m_max":[19.2]}}"""
        assertEquals(NoteWeather("小雨", 19.2), NoteWeatherStore.parseArchiveDaily(json, "2025-02-20"))
        assertNull(NoteWeatherStore.parseArchiveDaily(json, "2025-02-21"))
        val unknownCode = """{"daily":{"time":["2025-02-20"],"weather_code":[4],"temperature_2m_max":[19.2]}}"""
        assertNull(NoteWeatherStore.parseArchiveDaily(unknownCode, "2025-02-20"))
        assertNull(NoteWeatherStore.parseArchiveDaily("not json", "2025-02-20"))
        val noTemp = """{"daily":{"time":["2025-02-20"],"weather_code":[61]}}"""
        assertNull(NoteWeatherStore.parseArchiveDaily(noTemp, "2025-02-20"))
    }

    private fun note(
        id: Long,
        lat: Double = 0.0,
        lng: Double = 0.0,
        place: String = "",
        weather: String = "",
        temp: Double = 0.0,
    ) = Note(
        id = id,
        locationLat = lat,
        locationLng = lng,
        locationName = place,
        weatherText = weather,
        weatherTempC = temp,
    )

    @Test
    fun groupLinePrefersDeviceThenFirstWeatheredThenFirstPlaced() {
        val placedOnly = note(1, lat = 22.0, lng = 114.0, place = "深圳市")
        val weathered = note(2, lat = 23.14, lng = 113.29, place = "广州市", weather = "小雨", temp = 19.2)
        val laterWeathered = note(3, lat = 24.0, lng = 115.0, place = "汕头市", weather = "晴", temp = 25.0)

        // The device-synced line wins over everything cached on the notes.
        assertEquals("多云 18° · 佛山市", NoteWeatherStore.groupLine(listOf(placedOnly, weathered), deviceLine = "多云 18° · 佛山市"))
        // Otherwise the first note in the group carrying weather — even when an earlier note only has a place.
        assertEquals("小雨 19° · 广州市", NoteWeatherStore.groupLine(listOf(placedOnly, weathered, laterWeathered)))
        // Weather without a place shows the weather alone.
        assertEquals("晴 25°", NoteWeatherStore.groupLine(listOf(note(4, weather = "晴", temp = 25.0))))
        // Place only: the place label, coordinates when there is no readable name.
        assertEquals("深圳市", NoteWeatherStore.groupLine(listOf(placedOnly)))
        assertEquals("22.0000, 114.0000", NoteWeatherStore.groupLine(listOf(note(5, lat = 22.0, lng = 114.0))))
        // Nothing cached anywhere: no line at all, and a blank device line falls through.
        assertNull(NoteWeatherStore.groupLine(listOf(note(6))))
        assertNull(NoteWeatherStore.groupLine(emptyList()))
        assertNull(NoteWeatherStore.groupLine(listOf(note(6)), deviceLine = "  "))
    }

    @Test
    fun deviceLineJoinsWeatherAndPlace() {
        assertEquals("小雨 19° · 广州市", NoteWeatherStore.deviceLine("广州市", NoteWeather("小雨", 19.2)))
        assertEquals("广州市", NoteWeatherStore.deviceLine("广州市", null))
        assertEquals("广州市", NoteWeatherStore.deviceLine("广州市", NoteWeather("", 19.2)))
        assertEquals("小雨 19°", NoteWeatherStore.deviceLine("", NoteWeather("小雨", 19.2)))
        assertNull(NoteWeatherStore.deviceLine("", null))
        assertNull(NoteWeatherStore.deviceLine("  ", NoteWeather("", 0.0)))
    }

@Test
    fun representativeDateIsTheNewestNotesLocalDate() {
        val zone = java.time.ZoneId.of("Asia/Shanghai")
        fun at(date: java.time.LocalDate) = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val older = note(1).copy(createdAt = at(java.time.LocalDate.of(2026, 4, 18)))
        val newer = note(2).copy(createdAt = at(java.time.LocalDate.of(2026, 4, 20)))
        assertEquals("2026-04-20", NoteWeatherStore.representativeDateIso(listOf(older, newer), zone))
        assertEquals("2026-04-20", NoteWeatherStore.representativeDateIso(listOf(newer, older), zone))
        assertNull(NoteWeatherStore.representativeDateIso(emptyList(), zone))
    }

    @Test
    fun deviceWeatherCacheKeyRoundsCoordinatesToThreeDecimals() {
        assertEquals(
            "device_weather_2026-04-20@23.129,113.264",
            DeviceWeatherCache.keyFor(23.1291, 113.2644, "2026-04-20"),
        )
        assertEquals(
            "device_weather_2026-04-20@23.129,113.264",
            DeviceWeatherCache.keyFor(23.1294, 113.2636, "2026-04-20"),
        )
    }
}
