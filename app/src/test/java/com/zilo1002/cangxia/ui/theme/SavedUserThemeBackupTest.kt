package com.zilo1002.cangxia.ui.theme

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.BackupManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

/**
 * 2.5.5.7 真机断点回归：用户在 2.5.5.6 真机找不到「另存」入口、副本没进备份。
 * 这条不再只测纯逻辑：真实 prefs + 真实图片文件走 saveAs → BackupManager.export
 * （查 zip 里 manifest 的 savedUserThemes 与 user_theme_media 图片字节）→ 清空 →
 * BackupManager.restore，断言名称、整套配置与背景图都回来。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SavedUserThemeBackupTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        cleanState()
    }

    @After
    fun tearDown() {
        cleanState()
    }

    private fun cleanState() {
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit().clear().commit()
        UserTheme.dir(context).deleteRecursively()
        runCatching { UserTheme.load(context) }
    }

    @Test
    fun saveAsCopiesSurviveRealBackupRoundTripWithPicture() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dir = UserTheme.dir(context)
            dir.mkdirs()
            val imgBytes = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
            File(dir, "bg_test.img").writeBytes(imgBytes)
            val cfg = UserThemeConfig(base = "warm", image = "bg_test.img", transparency = .7f)
            UserTheme.save(context, cfg)
            val first = UserTheme.saveAs(context, cfg)
            val second = UserTheme.saveAs(context, cfg.copy(transparency = .2f))
            assertEquals(2, UserTheme.savedThemes.size)
            assertTrue(first.name != second.name)
            // 自动编号不撞名：两份名字不同（自定义主题1/2 或本地化同理）。
            assertEquals(2, UserTheme.savedThemes.map { it.name }.distinct().size)

            val zipFile = File.createTempFile("cangxia-backup-test", ".zip").apply { deleteOnExit() }
            runBlocking { BackupManager.export(context, db, Uri.fromFile(zipFile)) }

            var manifestHasCopies = false
            var mediaBytesInZip = false
            ZipFile(zipFile).use { zip ->
                val manifestEntry = zip.getEntry("manifest.json")
                assertTrue("manifest missing", manifestEntry != null)
                val manifestText = zip.getInputStream(manifestEntry).readBytes().decodeToString()
                // org.json escapes "/" as "\\/" in toString(), so substring matching on the raw
                // manifest would miss a correct entry; parse it and check the structure instead.
                val parsed = org.json.JSONObject(manifestText)
                val copies = parsed.optJSONArray("savedUserThemes")
                manifestHasCopies = copies != null && copies.length() == 2 &&
                    (0 until copies.length()).all { i ->
                        copies.optJSONObject(i)?.optString("imageEntry")?.startsWith("user_theme_media/") == true
                    }
                val media = zip.entries().toList().firstOrNull { it.name.startsWith("user_theme_media/") }
                mediaBytesInZip = media != null &&
                    zip.getInputStream(media).readBytes().contentEquals(imgBytes)
            }
            assertTrue("backup manifest must carry savedUserThemes", manifestHasCopies)
            assertTrue("backup zip must carry the picture bytes", mediaBytesInZip)

            // 清空设备侧：prefs 与文件都没了，只剩备份 zip。
            cleanState()
            assertEquals(0, UserTheme.savedThemes.size)

            runBlocking { BackupManager.restore(context, db, Uri.fromFile(zipFile)) }

            assertEquals(2, UserTheme.savedThemes.size)
            assertEquals(setOf(first.name, second.name), UserTheme.savedThemes.map { it.name }.toSet())
            val restoredFirst = UserTheme.savedThemes.first { it.id == first.id }
            assertEquals(.7f, restoredFirst.config.transparency, .001f)
            val restoredImg = File(dir, restoredFirst.config.image.substringAfterLast('/'))
            assertTrue("restored picture file must exist", restoredImg.isFile)
            assertTrue(restoredImg.readBytes().contentEquals(imgBytes))
            // 正在用的自定义主题也回来了。
            assertTrue(UserTheme.config != null)
        } finally {
            db.close()
        }
    }
}
