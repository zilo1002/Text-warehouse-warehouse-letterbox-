package com.zilo1002.cangxia.data

/** 2.4.0 护眼模式定时: pure minute-of-day maths, unit-tested in EyeScheduleTest. */
object EyeSchedule {
    /** Minutes since midnight, 0..1439. */
    fun minuteOfDay(hour: Int, minute: Int): Int = (hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59))

    /**
     * Whether eye protection should be on at [minuteOfDay]. An overnight window (start after end, e.g. 21:00-07:00)
     * wraps midnight. start == end is an empty window (never on) by definition.
     */
    fun shouldBeOn(minuteOfDay: Int, enabled: Boolean, startMinute: Int, endMinute: Int): Boolean {
        if (!enabled) return false
        val m = minuteOfDay.coerceIn(0, 1439)
        val s = startMinute.coerceIn(0, 1439)
        val e = endMinute.coerceIn(0, 1439)
        if (s == e) return false
        return if (s < e) m in s until e else m >= s || m < e
    }
}
