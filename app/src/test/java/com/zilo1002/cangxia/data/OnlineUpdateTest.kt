package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric: org.json is part of the Android framework (1.6.9 检查更新).
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnlineUpdateTest {
    @Test
    fun readsTagAndFirstApkAssetFromGiteeRelease() {
        val json = """{"tag_name":"v1.6.9","name":"1.6.9","assets":[
            {"name":"1.6.9.zip","browser_download_url":"https://gitee.com/zilozarael/cangxia/archive/refs/tags/1.6.9.zip"},
            {"name":"cangxia-1.6.9.apk","browser_download_url":"https://gitee.com/zilozarael/cangxia/releases/download/1.6.9/cangxia-1.6.9.apk"}]}"""
        val release = parseLatestRelease(json)!!
        assertEquals("1.6.9", release.versionName)
        assertEquals("cangxia-1.6.9.apk", release.apkName)
        assertTrue(release.apkUrl.endsWith("/cangxia-1.6.9.apk"))
    }

    @Test
    fun releaseWithoutApkOrTagOrBadJsonGivesNull() {
        assertNull(parseLatestRelease("""{"tag_name":"1.6.9","assets":[]}"""))
        assertNull(parseLatestRelease("""{"assets":[{"name":"a.apk","browser_download_url":"https://x/a.apk"}]}"""))
        assertNull(parseLatestRelease("""{"tag_name":"1.6.9","assets":[{"name":"a.apk","browser_download_url":"http://x/a.apk"}]}"""))
        assertNull(parseLatestRelease("not json"))
    }

    @Test
    fun versionNamesCompareNumerically() {
        assertTrue(compareVersionNames("1.7.0", "1.6.9") > 0)
        assertTrue(compareVersionNames("1.6.9", "1.6.10") < 0)
        assertEquals(0, compareVersionNames("1.6.9", "v1.6.9"))
        assertEquals(0, compareVersionNames("1.7", "1.7.0"))
        assertTrue(compareVersionNames("1.6.8", "1.6.9") < 0)
    }

    @Test
    fun readsGithubLatestReleaseJson() {
        val json = """{"tag_name":"v1.7.2","prerelease":false,"assets":[
            {"name":"cangxia-1.7.2.apk","browser_download_url":"https://github.com/zilo1002/cangxia/releases/download/v1.7.2/cangxia-1.7.2.apk"}]}"""
        val release = parseLatestRelease(json)!!
        assertEquals("1.7.2", release.versionName)
        assertTrue(release.apkUrl.startsWith("https://github.com/zilo1002/cangxia/"))
    }

    @Test
    fun mainlandUsesGiteeFirstAndAbroadUsesGithubFirst() {
        assertEquals(listOf(DownloadSource.GITEE, DownloadSource.GITHUB), DownloadSource.order("cn", "cn", "Asia/Shanghai"))
        // A mainland SIM roaming abroad follows the network it is on.
        assertEquals(listOf(DownloadSource.GITHUB, DownloadSource.GITEE), DownloadSource.order("ca", "cn", "Asia/Shanghai"))
        assertEquals(listOf(DownloadSource.GITHUB, DownloadSource.GITEE), DownloadSource.order("us", "us", "America/Los_Angeles"))
        // No mobile network: SIM, then time zone.
        assertEquals(DownloadSource.GITEE, DownloadSource.order("", "CN", "UTC").first())
        assertEquals(DownloadSource.GITEE, DownloadSource.order(null, null, "Asia/Shanghai").first())
        assertEquals(DownloadSource.GITHUB, DownloadSource.order(null, "", "Europe/London").first())
        // Hong Kong / Macau / Taiwan are not mainland.
        assertEquals(DownloadSource.GITHUB, DownloadSource.order("hk", "cn", "Asia/Hong_Kong").first())
    }

    @Test
    fun version250IsNewerThan2499AndEqualIsNotNewer() {
        assertTrue(compareVersionNames("2.5.0", "2.4.9.9") > 0)
        assertTrue(compareVersionNames("2.4.9.9", "2.5.0") < 0)
        assertEquals(0, compareVersionNames("2.5.0", "2.5.0"))
        assertEquals(0, compareVersionNames("v2.5.0", "2.5.0"))
        assertTrue(compareVersionNames("2.4.9.9", "2.4.9.9") == 0)
        assertTrue(compareVersionNames("2.4.9.8", "2.4.9.9") < 0)
    }

    @Test
    fun redDotStaysLitUntilTheInstalledAppCatchesUp() {
        // 2.5.1.1: viewing the update dialog no longer extinguishes the dots; only installing the
        // discovered version does. `seen` never hides a still-newer pending version.
        assertTrue(UpdateNotice.shouldShowRedDot("2.4.9.9", "2.5.0", null))
        assertTrue(UpdateNotice.shouldShowRedDot("2.4.9.9", "2.5.0", "2.5.0"))
        assertTrue(UpdateNotice.shouldShowRedDot("2.4.9.9", "2.5.0", "2.5.1"))
        assertTrue(UpdateNotice.shouldShowRedDot("2.4.9.9", "2.5.0", "2.4.9.9"))
        // Once the installed app has caught up (or passed) the discovered version: out.
        assertFalse(UpdateNotice.shouldShowRedDot("2.5.0", "2.5.0", "2.5.0"))
        assertFalse(UpdateNotice.shouldShowRedDot("2.5.1", "2.5.0", null))
        assertFalse(UpdateNotice.shouldShowRedDot("2.5.0", "2.4.9.9", null))
        // Nothing discovered (no successful check yet, or cleared by an up-to-date check): out.
        assertFalse(UpdateNotice.shouldShowRedDot("2.4.9.9", null, null))
        assertFalse(UpdateNotice.shouldShowRedDot("2.4.9.9", "", ""))
    }

    @Test
    fun redDotSeenChoiceSurvivesRestartViaPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        // Fresh install: nothing pending or seen, no dot.
        assertFalse(
            UpdateNotice.shouldShowRedDot("2.4.9.9", UpdateNotice.pendingVersion(context), UpdateNotice.seenVersion(context)),
        )
        // A silent check discovers 2.5.0: dot lights from the persisted pending version alone.
        UpdateNotice.recordDiscovered(context, "2.5.0")
        assertEquals("2.5.0", UpdateNotice.pendingVersion(context))
        assertTrue(
            UpdateNotice.shouldShowRedDot("2.4.9.9", UpdateNotice.pendingVersion(context), UpdateNotice.seenVersion(context)),
        )
        // 2.5.1.1: opening the update dialog records `seen` but no longer clears `pending`, so the
        // dot stays lit after a restart (re-read straight from prefs) until the new version is installed.
        UpdateNotice.recordSeen(context, "2.5.0")
        assertEquals("2.5.0", UpdateNotice.seenVersion(context))
        assertEquals("2.5.0", UpdateNotice.pendingVersion(context))
        assertTrue(
            UpdateNotice.shouldShowRedDot("2.4.9.9", UpdateNotice.pendingVersion(context), UpdateNotice.seenVersion(context)),
        )
        // Installed 2.5.0 now: the same persisted values light nothing any more.
        assertFalse(
            UpdateNotice.shouldShowRedDot("2.5.0", UpdateNotice.pendingVersion(context), UpdateNotice.seenVersion(context)),
        )
        // A still newer release lights it again, against the stored seen version.
        UpdateNotice.recordDiscovered(context, "2.5.1")
        assertTrue(
            UpdateNotice.shouldShowRedDot("2.4.9.9", UpdateNotice.pendingVersion(context), UpdateNotice.seenVersion(context)),
        )
        // Silent-check throttle: once a day.
        UpdateNotice.recordSilentCheck(context, 20_000L)
        assertFalse(UpdateNotice.shouldRunSilentCheck(context, 20_000L))
        assertTrue(UpdateNotice.shouldRunSilentCheck(context, 20_001L))
        prefs.edit().clear().commit()
    }

    @Test
    fun downloadProgressFractionAndPercentBoundaries() {
        assertEquals(0f, downloadFraction(0L, 100L))
        assertEquals(0.5f, downloadFraction(50L, 100L))
        assertEquals(1f, downloadFraction(100L, 100L))
        // Overshoot (server sent more than Content-Length promised) clamps, never exceeds the bar.
        assertEquals(1f, downloadFraction(150L, 100L))
        assertEquals(0f, downloadFraction(-5L, 100L))
        // Unknown total: no fraction, caller shows the indeterminate bar.
        assertNull(downloadFraction(50L, -1L))
        assertNull(downloadFraction(50L, 0L))
        assertEquals(0, downloadPercent(0L, 100L))
        assertEquals(50, downloadPercent(50L, 100L))
        assertEquals(99, downloadPercent(99L, 100L))
        assertEquals(100, downloadPercent(100L, 100L))
        assertEquals(100, downloadPercent(150L, 100L))
        assertNull(downloadPercent(50L, -1L))
    }

    @Test
    fun downloadSizeFormattingBoundaries() {
        assertEquals("0 B", formatDownloadSize(0L))
        assertEquals("512 B", formatDownloadSize(512L))
        assertEquals("1023 B", formatDownloadSize(1023L))
        assertEquals("1.0 KB", formatDownloadSize(1024L))
        assertEquals("1.5 KB", formatDownloadSize(1536L))
        assertEquals("1.0 MB", formatDownloadSize(1024L * 1024L))
        assertEquals("50.0 MB", formatDownloadSize(50L * 1024L * 1024L))
        assertEquals("0 B", formatDownloadSize(-1L))
    }
}
