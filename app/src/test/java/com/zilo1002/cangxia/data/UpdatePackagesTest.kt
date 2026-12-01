package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePackagesTest {
    private val own = "com.zilo1002.cangxia"
    private fun c(pkg: String, code: Long, modified: Long, name: String = "$code") =
        ApkCandidate(pkg, code, "1.6.$code", modified, name)

    @Test
    fun picksHighestVersionCodeOfOurOwnPackageOnly() {
        val latest = pickLatestUpdate(
            listOf(c(own, 46, 100), c(own, 47, 50), c("com.other.app", 999, 999), c(own, 45, 300)),
            own,
        )
        assertEquals(47L, latest?.versionCode)
    }

    @Test
    fun tieGoesToTheNewestFile() {
        val latest = pickLatestUpdate(listOf(c(own, 47, 100, "old"), c(own, 47, 200, "new"), c(own, 47, 150, "mid")), own)
        assertEquals("new", latest?.displayName)
    }

    @Test
    fun nothingOfOursMeansNull() {
        assertNull(pickLatestUpdate(emptyList(), own))
        assertNull(pickLatestUpdate(listOf(c("com.other.app", 50, 1)), own))
    }

    @Test
    fun verdictComparesWithTheInstalledVersionCode() {
        assertEquals(UpdateVerdict.NONE_FOUND, updateVerdict(null, 47))
        assertEquals(UpdateVerdict.NEWER, updateVerdict(c(own, 48, 0), 47))
        assertEquals(UpdateVerdict.SAME_OR_OLDER, updateVerdict(c(own, 47, 0), 47))
        assertEquals(UpdateVerdict.SAME_OR_OLDER, updateVerdict(c(own, 40, 0), 47))
    }

    @Test
    fun dailyCheckRunsOncePerDay() {
        assertTrue(shouldRunDailyUpdateCheck(Long.MIN_VALUE, 20_000))
        assertTrue(shouldRunDailyUpdateCheck(19_999, 20_000))
        assertFalse(shouldRunDailyUpdateCheck(20_000, 20_000))
    }
}
