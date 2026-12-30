package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import com.zilo1002.cangxia.ui.theme.CHRISTMAS_B_DOWNLOAD_DEADLINE_EPOCH_MS
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.GlobalThemeStore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupManagerRoundTripTest {
    private lateinit var context: Context
    private lateinit var sourceDb: AppDatabase
    private lateinit var restoredDb: AppDatabase
    private lateinit var workDir: File
    private val createdMedia = mutableListOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        sourceDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        restoredDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        workDir = File(context.cacheDir, "backup-tests-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        sourceDb.close()
        restoredDb.close()
        workDir.deleteRecursively()
        createdMedia.forEach { MediaFiles.delete(context, it) }
    }

    @Test
    fun exportAndRestorePreservesNoteFieldsAttachmentMetadataAndMediaBytes() = runBlocking {
        val backgroundBytes = byteArrayOf(0, 1, 2, 3, 4, -1)
        val photoBytes = byteArrayOf(11, 22, 33, 44, 55)
        val voiceBytes = byteArrayOf(90, 80, 70, 60)
        val backgroundPath = MediaFiles.saveBytes(context, backgroundBytes, "png").also(createdMedia::add)
        val photoPath = MediaFiles.saveBytes(context, photoBytes, "jpg").also(createdMedia::add)
        val voicePath = MediaFiles.saveBytes(context, voiceBytes, "m4a").also(createdMedia::add)
        val createdAt = 1_700_000_001_234L
        val updatedAt = 1_700_000_009_876L
        val note = Note(
            id = 42,
            title = "旧信标题",
            body = "第一段\n${InlineMediaAnchors.token("photo", "abcdef123456")}第二段\n${InlineMediaAnchors.token("voice", "123456abcdef")}含中文与 emoji 🌱",
            envelopeStyle = "retro",
            createdAt = createdAt,
            updatedAt = updatedAt,
            mood = "calm",
            tags = "读书,旅行",
            backgroundKey = "classic",
            fontFamily = "serif",
            fontSizeSp = 21.5f,
            fontColorHex = "#334455",
            textAlign = "center",
            fold = "tri",
            foldPaperSize = "letter",
            envelopeColorHex = "#E8D4B8",
            envelopeBackgroundPath = backgroundPath,
            envelopeCropX = 0.23f,
            envelopeCropY = 0.81f,
            locationLat = 31.23,
            locationLng = 121.47,
            locationName = "上海市",
            weatherText = "多云",
            weatherTempC = 12.5,
            importance = 4,
        )
        sourceDb.noteDao().insert(note)
        sourceDb.attachmentDao().insert(
            Attachment(noteId = note.id, kind = "photo", path = photoPath, extra = "portrait|anchor=abcdef123456|xfm=1.25,13.0,22.0,-8.0", position = 3, createdAt = 1_700_000_010_001L),
        )
        sourceDb.attachmentDao().insert(
            Attachment(noteId = note.id, kind = "voice", path = voicePath, extra = "17|anchor=123456abcdef", position = 7, createdAt = 1_700_000_010_002L),
        )

        val archive = File(workDir, "roundtrip.cangxia")
        BackupManager.export(context, sourceDb, Uri.fromFile(archive))
        val summary = BackupManager.inspect(context, restoredDb, Uri.fromFile(archive))
        assertEquals(1, summary.noteCount)
        assertEquals(3, summary.mediaCount)

        val result = BackupManager.restore(context, restoredDb, Uri.fromFile(archive))
        assertEquals(1, result.imported)
        assertEquals(0, result.skipped)
        assertEquals(0, result.replaced)

        val actual = restoredDb.noteDao().getById(note.id)
        assertNotNull(actual)
        assertEquals(note.copy(envelopeBackgroundPath = actual!!.envelopeBackgroundPath), actual)
        val attachments = restoredDb.attachmentDao().getByNote(note.id)
        assertEquals(2, attachments.size)
        assertEquals(listOf("photo", "voice"), attachments.map { it.kind })
        assertEquals(listOf(3, 7), attachments.map { it.position })
        assertEquals(listOf("portrait|anchor=abcdef123456|xfm=1.25,13.0,22.0,-8.0", "17|anchor=123456abcdef"), attachments.map { it.extra })
        assertEquals(listOf(1_700_000_010_001L, 1_700_000_010_002L), attachments.map { it.createdAt })
        createdMedia += actual.envelopeBackgroundPath
        createdMedia += attachments.map { it.path }
        assertArrayEquals(backgroundBytes, MediaFiles.file(context, actual.envelopeBackgroundPath).readBytes())
        assertArrayEquals(photoBytes, MediaFiles.file(context, attachments[0].path).readBytes())
        assertArrayEquals(voiceBytes, MediaFiles.file(context, attachments[1].path).readBytes())
        val restoredRevisions = restoredDb.noteRevisionDao().forNote(note.id)
        assertEquals(1, restoredRevisions.size)
        val (historicalNote, historicalAttachments) = NoteRevisionSnapshot.decode(restoredRevisions.single().snapshotJson)
        assertEquals(note.title, historicalNote.title)
        assertEquals(note.body, historicalNote.body)
        assertEquals(listOf("photo", "voice"), historicalAttachments.map { it.kind })
        assertTrue(MediaFiles.file(context, historicalAttachments[0].path).isFile)
    }

    @Test
    fun invalidArchiveMissingReferencedMediaLeavesDatabaseAndFilesUnchanged() = runBlocking {
        val existingMedia = MediaFiles.saveBytes(context, byteArrayOf(4, 3, 2, 1), "bin").also(createdMedia::add)
        val existingNote = Note(id = 9, title = "保留", body = "不得改动", createdAt = 123L, updatedAt = 456L)
        restoredDb.noteDao().insert(existingNote)
        restoredDb.attachmentDao().insert(
            Attachment(noteId = existingNote.id, kind = "photo", path = existingMedia, extra = "stay", position = 2, createdAt = 789L),
        )
        val beforeNotes = restoredDb.noteDao().getAllOnce()
        val beforeAttachments = restoredDb.attachmentDao().getByNote(existingNote.id)
        val beforeFiles = MediaFiles.dir(context).listFiles()!!.associate { it.name to it.readBytes() }

        val manifest = JSONObject()
            .put("formatVersion", 1)
            .put("notes", JSONArray().put(
                JSONObject()
                    .put("id", 10).put("title", "坏档").put("body", "无效")
                    .put("createdAt", 1000L).put("updatedAt", 1001L)
                    .put("envelopeBackgroundFileEntry", "media/not-in-archive.png")
                    .put("attachments", JSONArray()),
            ))
        val invalidArchive = File(workDir, "missing-media.zip")
        ZipOutputStream(invalidArchive.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val failure = runCatching {
            BackupManager.restore(context, restoredDb, Uri.fromFile(invalidArchive), replaceConflicts = true)
        }.exceptionOrNull()
        assertNotNull("Archive with a missing referenced file must be rejected", failure)
        assertTrue(failure!!.message.orEmpty().contains(context.getString(com.zilo1002.cangxia.R.string.backup_err_media_missing)))
        assertEquals(beforeNotes, restoredDb.noteDao().getAllOnce())
        assertEquals(beforeAttachments, restoredDb.attachmentDao().getByNote(existingNote.id))
        val afterFiles = MediaFiles.dir(context).listFiles()!!.associate { it.name to it.readBytes() }
        assertEquals(beforeFiles.keys, afterFiles.keys)
        beforeFiles.forEach { (name, bytes) -> assertArrayEquals(bytes, afterFiles[name]) }
        assertFalse("Invalid archive must not install the new note's media", afterFiles.keys.any { it.startsWith("restore_") })
    }

    @Test
    fun gifAttachmentAndNotePlaceSurviveRoundTrip() = runBlocking {
        val gifBytes = byteArrayOf(71, 73, 70, 56, 57, 97)
        val gifPath = MediaFiles.saveBytes(context, gifBytes, "gif").also(createdMedia::add)
        val note = Note(
            id = 77,
            title = "动图",
            body = "带定位的动图笔记",
            createdAt = 1_700_000_100_000L,
            updatedAt = 1_700_000_100_500L,
            locationLat = 23.139,
            locationLng = 113.289,
            locationName = "广州市",
            weatherText = "小雨",
            weatherTempC = 19.0,
        )
        sourceDb.noteDao().insert(note)
        sourceDb.attachmentDao().insert(
            Attachment(noteId = note.id, kind = "gif", path = gifPath, extra = "anim|anchor=abcdef123456", position = 1, createdAt = 1_700_000_100_001L),
        )

        val archive = File(workDir, "gif-roundtrip.cangxia")
        BackupManager.export(context, sourceDb, Uri.fromFile(archive))
        assertEquals(1, BackupManager.inspect(context, restoredDb, Uri.fromFile(archive)).mediaCount)

        val result = BackupManager.restore(context, restoredDb, Uri.fromFile(archive))
        assertEquals(1, result.imported)

        val actual = restoredDb.noteDao().getById(note.id)
        assertNotNull(actual)
        assertEquals(23.139, actual!!.locationLat, 0.0)
        assertEquals(113.289, actual.locationLng, 0.0)
        assertEquals("广州市", actual.locationName)
        assertEquals("小雨", actual.weatherText)
        assertEquals(19.0, actual.weatherTempC, 0.0)
        val attachments = restoredDb.attachmentDao().getByNote(note.id)
        assertEquals(1, attachments.size)
        assertEquals("gif", attachments[0].kind)
        createdMedia += attachments[0].path
        assertArrayEquals(gifBytes, MediaFiles.file(context, attachments[0].path).readBytes())
    }

    @Test
    fun downloadedGlobalThemePackSurvivesBackupRoundTripAfterDeadline() = runBlocking {
        val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        try {
            GlobalThemeStore.dir(context).deleteRecursively()
            prefs.edit().remove("global_theme_downloaded").commit()
            CangxiaPalettes.downloadedGlobalThemes = emptySet()
            assertTrue(GlobalThemeStore.download(context, "christmas_b", CHRISTMAS_B_DOWNLOAD_DEADLINE_EPOCH_MS - 1000))
            sourceDb.noteDao().insert(Note(id = 88, title = "主题备份", body = "备份已下载主题", createdAt = 1000L, updatedAt = 1001L))

            val archive = File(workDir, "theme-backup.cangxia")
            BackupManager.export(context, sourceDb, Uri.fromFile(archive))
            ZipFile(archive).use { zip ->
                val manifest = JSONObject(zip.getInputStream(zip.getEntry("manifest.json")).readBytes().toString(Charsets.UTF_8))
                val globalThemes = manifest.getJSONArray("globalThemes")
                assertEquals(1, globalThemes.length())
                assertEquals("christmas_b", globalThemes.getJSONObject(0).getString("key"))
                assertEquals("global_themes/christmas_b.json", globalThemes.getJSONObject(0).getString("fileEntry"))
                assertNotNull(zip.getEntry("global_themes/christmas_b.json"))
            }

            // Simulate a fresh device after the download window closed: no pack, no recorded state.
            GlobalThemeStore.dir(context).deleteRecursively()
            prefs.edit().remove("global_theme_downloaded").commit()
            CangxiaPalettes.downloadedGlobalThemes = emptySet()
            assertEquals(1, BackupManager.restore(context, restoredDb, Uri.fromFile(archive)).imported)
            assertTrue("christmas_b" in GlobalThemeStore.downloadedKeys(context))
            assertTrue(GlobalThemeStore.packFile(context, "christmas_b").isFile)
            assertTrue(!GlobalThemeStore.canDownload("christmas_b", CHRISTMAS_B_DOWNLOAD_DEADLINE_EPOCH_MS + 1000))
            assertTrue(CangxiaPalettes.options.first { it.key == "christmas_b" }.isUsable(GlobalThemeStore.downloadedKeys(context)))
        } finally {
            GlobalThemeStore.dir(context).deleteRecursively()
            prefs.edit().remove("global_theme_downloaded").commit()
            CangxiaPalettes.downloadedGlobalThemes = emptySet()
            CangxiaPalettes.select("warm")
        }
    }

    @Test
    fun downloadedLighthousePackSurvivesBackupRoundTrip() = runBlocking {
        // 2.5.5.3: 深海灯塔信改为可下载全局主题后与圣诞同口径进备份（无截止日，这里不断言下架规则）。
        val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        try {
            GlobalThemeStore.dir(context).deleteRecursively()
            prefs.edit().remove("global_theme_downloaded").commit()
            CangxiaPalettes.downloadedGlobalThemes = emptySet()
            assertTrue(GlobalThemeStore.download(context, "lighthouse_letter"))
            sourceDb.noteDao().insert(Note(id = 89, title = "灯塔备份", body = "备份已下载灯塔主题", createdAt = 1000L, updatedAt = 1001L))

            val archive = File(workDir, "lighthouse-backup.cangxia")
            BackupManager.export(context, sourceDb, Uri.fromFile(archive))
            ZipFile(archive).use { zip ->
                val manifest = JSONObject(zip.getInputStream(zip.getEntry("manifest.json")).readBytes().toString(Charsets.UTF_8))
                val globalThemes = manifest.getJSONArray("globalThemes")
                assertEquals(1, globalThemes.length())
                assertEquals("lighthouse_letter", globalThemes.getJSONObject(0).getString("key"))
                assertEquals("global_themes/lighthouse_letter.json", globalThemes.getJSONObject(0).getString("fileEntry"))
                assertNotNull(zip.getEntry("global_themes/lighthouse_letter.json"))
            }

            // Simulate a fresh device: no pack, no recorded state.
            GlobalThemeStore.dir(context).deleteRecursively()
            prefs.edit().remove("global_theme_downloaded").commit()
            CangxiaPalettes.downloadedGlobalThemes = emptySet()
            assertEquals(1, BackupManager.restore(context, restoredDb, Uri.fromFile(archive)).imported)
            assertTrue("lighthouse_letter" in GlobalThemeStore.downloadedKeys(context))
            assertTrue(GlobalThemeStore.packFile(context, "lighthouse_letter").isFile)
            assertTrue(CangxiaPalettes.options.first { it.key == "lighthouse_letter" }.isUsable(GlobalThemeStore.downloadedKeys(context)))
        } finally {
            GlobalThemeStore.dir(context).deleteRecursively()
            prefs.edit().remove("global_theme_downloaded").commit()
            CangxiaPalettes.downloadedGlobalThemes = emptySet()
            CangxiaPalettes.select("warm")
        }
    }

    @Test
    fun legacyBackupWithoutNewFieldsRestoresWithDefaults() = runBlocking {
        val manifest = JSONObject()
            .put("formatVersion", 1)
            .put("notes", JSONArray().put(
                JSONObject()
                    .put("id", 55).put("title", "旧档").put("body", "没有定位字段的旧备份")
                    .put("createdAt", 1000L).put("updatedAt", 1001L)
                    .put("attachments", JSONArray()),
            ))
        val archive = File(workDir, "legacy.cangxia")
        ZipOutputStream(archive.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val result = BackupManager.restore(context, restoredDb, Uri.fromFile(archive))
        assertEquals(1, result.imported)
        val actual = restoredDb.noteDao().getById(55)
        assertNotNull(actual)
        assertEquals("旧档", actual!!.title)
        assertEquals(0.0, actual.locationLat, 0.0)
        assertEquals(0.0, actual.locationLng, 0.0)
        assertEquals("", actual.locationName)
        assertEquals("", actual.weatherText)
        assertEquals(0.0, actual.weatherTempC, 0.0)
    }

    @Test
    fun avatarAndSignatureSurviveBackupRoundTrip() = runBlocking {
        // 2.5.6.7: 头像和署名进本地备份, 恢复到新设备后一起回来。
        val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        val avatarBytes = byteArrayOf(21, 22, 23, 24, 25)
        val avatarPath = MediaFiles.saveBytes(context, avatarBytes, "jpg").also(createdMedia::add)
        try {
            prefs.edit().putString("author_signature", "小仓").putString("profile_avatar_media", avatarPath).commit()
            sourceDb.noteDao().insert(Note(id = 90, title = "头像备份", body = "备份头像和署名", createdAt = 1000L, updatedAt = 1001L))
            val archive = File(workDir, "profile-backup.cangxia")
            BackupManager.export(context, sourceDb, Uri.fromFile(archive))
            ZipFile(archive).use { zip ->
                val manifest = JSONObject(zip.getInputStream(zip.getEntry("manifest.json")).readBytes().toString(Charsets.UTF_8))
                val profile = manifest.getJSONObject("profile")
                assertEquals("小仓", profile.getString("signature"))
                assertTrue(profile.getString("avatarEntry").startsWith("profile/"))
                assertNotNull(zip.getEntry(profile.getString("avatarEntry")))
            }
            // Simulate a fresh device: no signature, no avatar.
            prefs.edit().remove("author_signature").remove("profile_avatar_media").commit()
            assertEquals(1, BackupManager.restore(context, restoredDb, Uri.fromFile(archive)).imported)
            assertEquals("小仓", prefs.getString("author_signature", null))
            val restoredAvatar = prefs.getString("profile_avatar_media", null)
            assertNotNull(restoredAvatar)
            createdMedia += restoredAvatar!!
            assertArrayEquals(avatarBytes, MediaFiles.file(context, restoredAvatar).readBytes())
        } finally {
            prefs.edit().remove("author_signature").remove("profile_avatar_media").commit()
        }
    }

    @Test
    fun momentsBackgroundSurvivesBackupRoundTripAndEmptyBackupClearsIt() = runBlocking {
        // 2.5.8.3: 朋友圈背景（封面文件+帧+kind+视频取景+动态开关）随备份往返；
        // 没有背景的备份恢复后清掉现有背景（与头像语义一致）。
        val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        val coverBytes = byteArrayOf(31, 32, 33, 34)
        val frameBytes = byteArrayOf(41, 42, 43)
        val coverPath = MediaFiles.saveBytes(context, coverBytes, "mp4").also(createdMedia::add)
        val framePath = MediaFiles.saveBytes(context, frameBytes, "jpg").also(createdMedia::add)
        val transformPrefix = "moments_cover_video_transform_$coverPath"
        fun wipeCoverPrefs() {
            prefs.edit().remove("moments_profile_cover_path").remove("moments_profile_cover_kind")
                .remove("moments_profile_cover_frame_path").remove("moments_dynamic_background_enabled")
                .remove("$transformPrefix.scale").remove("$transformPrefix.x").remove("$transformPrefix.y")
                .commit()
        }
        try {
            prefs.edit().putString("moments_profile_cover_path", coverPath)
                .putString("moments_profile_cover_kind", "video")
                .putString("moments_profile_cover_frame_path", framePath)
                .putBoolean("moments_dynamic_background_enabled", true)
                .putFloat("$transformPrefix.scale", 2f)
                .putFloat("$transformPrefix.x", 0.25f)
                .putFloat("$transformPrefix.y", -0.25f)
                .commit()
            sourceDb.noteDao().insert(Note(id = 91, title = "背景备份", body = "备份朋友圈背景", createdAt = 1000L, updatedAt = 1001L))
            val archive = File(workDir, "moments-cover-backup.cangxia")
            BackupManager.export(context, sourceDb, Uri.fromFile(archive))
            ZipFile(archive).use { zip ->
                val manifest = JSONObject(zip.getInputStream(zip.getEntry("manifest.json")).readBytes().toString(Charsets.UTF_8))
                val momentsCover = manifest.getJSONObject("profile").getJSONObject("momentsCover")
                assertEquals("video", momentsCover.getString("kind"))
                assertNotNull(zip.getEntry(momentsCover.getString("coverEntry")))
                assertNotNull(zip.getEntry(momentsCover.getString("frameEntry")))
                assertTrue(momentsCover.getBoolean("dynamicBackground"))
            }
            // Simulate a fresh device: no moments background at all.
            wipeCoverPrefs()
            assertEquals(1, BackupManager.restore(context, restoredDb, Uri.fromFile(archive)).imported)
            val restoredCover = prefs.getString("moments_profile_cover_path", null)
            assertNotNull(restoredCover)
            createdMedia += restoredCover!!
            assertArrayEquals(coverBytes, MediaFiles.file(context, restoredCover).readBytes())
            assertEquals("video", prefs.getString("moments_profile_cover_kind", null))
            val restoredFrame = prefs.getString("moments_profile_cover_frame_path", null)
            assertNotNull(restoredFrame)
            createdMedia += restoredFrame!!
            assertArrayEquals(frameBytes, MediaFiles.file(context, restoredFrame).readBytes())
            assertTrue(prefs.getBoolean("moments_dynamic_background_enabled", false))
            val restoredPrefix = "moments_cover_video_transform_$restoredCover"
            assertEquals(2f, prefs.getFloat("$restoredPrefix.scale", 1f), 0.001f)
            assertEquals(0.25f, prefs.getFloat("$restoredPrefix.x", 0f), 0.001f)
            assertEquals(-0.25f, prefs.getFloat("$restoredPrefix.y", 0f), 0.001f)

            // A backup made with no background clears the restored one.
            wipeCoverPrefs()
            val emptyArchive = File(workDir, "moments-cover-empty-backup.cangxia")
            BackupManager.export(context, sourceDb, Uri.fromFile(emptyArchive))
            prefs.edit().putString("moments_profile_cover_path", restoredCover)
                .putString("moments_profile_cover_kind", "video")
                .putString("moments_profile_cover_frame_path", restoredFrame)
                .putBoolean("moments_dynamic_background_enabled", true)
                .commit()
            BackupManager.restore(context, restoredDb, Uri.fromFile(emptyArchive))
            assertEquals(null, prefs.getString("moments_profile_cover_path", null))
            assertEquals(null, prefs.getString("moments_profile_cover_frame_path", null))
            assertFalse(prefs.getBoolean("moments_dynamic_background_enabled", true))
        } finally {
            wipeCoverPrefs()
        }
    }

    @Test
    fun splashSettingsAndMediaSurviveBackupRoundTrip() = runBlocking {
        // 2.6.5.3: 开屏动画设置与图片随备份往返；恢复时换成新文件名并保留设置。
        val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        val splashBytes = byteArrayOf(7, 8, 9, 10)
        val dir = com.zilo1002.cangxia.ui.splash.SplashStore.dir(context)
        try {
            File(dir, "splash_img_1.img").writeBytes(splashBytes)
            val cfg = com.zilo1002.cangxia.ui.splash.SplashConfig(enabled = true, type = "image", file = "splash_img_1.img", durationSec = 5, text = "你好")
            prefs.edit().putString("splash_config", cfg.encode()).commit()
            sourceDb.noteDao().insert(Note(id = 92, title = "开屏备份", body = "备份开屏动画", createdAt = 1000L, updatedAt = 1001L))
            val archive = File(workDir, "splash-backup.cangxia")
            BackupManager.export(context, sourceDb, Uri.fromFile(archive))
            ZipFile(archive).use { zip ->
                val manifest = JSONObject(zip.getInputStream(zip.getEntry("manifest.json")).readBytes().toString(Charsets.UTF_8))
                assertNotNull(zip.getEntry(manifest.getJSONObject("splash").getString("fileEntry")))
            }
            // Fresh device: no splash.
            prefs.edit().remove("splash_config").commit()
            dir.listFiles().orEmpty().forEach { it.delete() }
            assertEquals(1, BackupManager.restore(context, restoredDb, Uri.fromFile(archive)).imported)
            val restored = com.zilo1002.cangxia.ui.splash.SplashStore.load(context)
            assertTrue(restored.enabled)
            assertEquals(5, restored.durationSec)
            assertEquals("你好", restored.text)
            assertArrayEquals(splashBytes, File(dir, restored.file).readBytes())
        } finally {
            prefs.edit().remove("splash_config").commit()
            dir.listFiles().orEmpty().forEach { it.delete() }
        }
    }
}
