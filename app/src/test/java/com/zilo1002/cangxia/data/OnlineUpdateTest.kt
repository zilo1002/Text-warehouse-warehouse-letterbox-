package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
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
}
