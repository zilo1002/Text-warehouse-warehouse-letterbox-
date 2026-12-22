package com.zilo1002.cangxia.ui.home

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.6.3: the remembered list-type layout and the local 署名. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeLayoutPreferenceTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs().edit().clear().commit()
    }

    private fun prefs() = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)

    @Test
    fun defaultsToTheList() {
        assertEquals(HomeViewMode.LIST, HomeLayoutPreference(prefs()).get())
    }

    @Test
    fun remembersListTypeLayoutsOnly() {
        val pref = HomeLayoutPreference(prefs())
        assertTrue(pref.remember(HomeViewMode.FEED))
        assertEquals(HomeViewMode.FEED, HomeLayoutPreference(prefs()).get())
        assertFalse(pref.remember(HomeViewMode.DRAW))
        assertFalse(pref.remember(HomeViewMode.PILE))
        assertFalse(pref.remember(HomeViewMode.MEDIA))
        assertEquals(HomeViewMode.FEED, HomeLayoutPreference(prefs()).get())
        assertTrue(pref.remember(HomeViewMode.TABLE))
        assertEquals(HomeViewMode.TABLE, HomeLayoutPreference(prefs()).get())
    }

    @Test
    fun waterfallAndCardsAreRememberedAcrossLaunches() {
        val pref = HomeLayoutPreference(prefs())
        assertTrue(pref.remember(HomeViewMode.WATERFALL))
        assertEquals(HomeViewMode.WATERFALL, HomeLayoutPreference(prefs()).get())
        assertTrue(pref.remember(HomeViewMode.CARDS))
        assertEquals(HomeViewMode.CARDS, HomeLayoutPreference(prefs()).get())
        assertEquals("cards", prefs().getString(HomeLayoutPreference.KEY, null))
        assertTrue(pref.remember(HomeViewMode.GRID))
        assertEquals(HomeViewMode.GRID, HomeLayoutPreference(prefs()).get())
    }

    @Test
    fun momentsImageGridChoiceDefaultsToNineAndPersistsFourOrNine() {
        val pref = MomentsGridPreference(prefs())
        assertEquals(9, pref.get())
        pref.set(4)
        assertEquals(4, MomentsGridPreference(prefs()).get())
        pref.set(9)
        assertEquals(9, MomentsGridPreference(prefs()).get())
        pref.set(7)
        assertEquals(9, MomentsGridPreference(prefs()).get())
    }

    @Test
    fun selectedAvatarAndCoverKeepTheirAppOwnedFilesAfterPreferenceReopen() {
        val avatarName = com.zilo1002.cangxia.data.MediaFiles.saveBytes(context, byteArrayOf(1, 2, 3), "jpg")
        val coverName = com.zilo1002.cangxia.data.MediaFiles.saveBytes(context, byteArrayOf(4, 5, 6), "mp4")
        try {
            ProfileAvatarPreference(prefs()).set(avatarName)
            val frameName = com.zilo1002.cangxia.data.MediaFiles.saveBytes(context, byteArrayOf(7, 8, 9), "jpg")
            MomentsCoverPreference(prefs()).set(coverName, "video", frameName)
            val reopenedAvatar = ProfileAvatarPreference(prefs()).get()
            val reopenedCover = MomentsCoverPreference(prefs()).path()
            val reopenedFrame = MomentsCoverPreference(prefs()).framePath()
            assertEquals(avatarName, reopenedAvatar)
            assertEquals(coverName, reopenedCover)
            assertEquals(frameName, reopenedFrame)
            assertTrue(com.zilo1002.cangxia.data.MediaFiles.file(context, reopenedAvatar!!).isFile)
            assertTrue(com.zilo1002.cangxia.data.MediaFiles.file(context, reopenedCover!!).isFile)
            assertTrue(com.zilo1002.cangxia.data.MediaFiles.file(context, reopenedFrame!!).isFile)
            com.zilo1002.cangxia.data.MediaFiles.delete(context, frameName)
        } finally {
            com.zilo1002.cangxia.data.MediaFiles.delete(context, avatarName)
            com.zilo1002.cangxia.data.MediaFiles.delete(context, coverName)
        }
    }

    @Test
    fun profileAvatarAndCoverMediaNamesPersistAndCanBeCleared() {
        val avatar = ProfileAvatarPreference(prefs())
        assertEquals(null, avatar.get())
        avatar.set("profile-123.jpg")
        assertEquals("profile-123.jpg", ProfileAvatarPreference(prefs()).get())
        avatar.set(null)
        assertEquals(null, ProfileAvatarPreference(prefs()).get())

        val cover = MomentsCoverPreference(prefs())
        assertEquals(null, cover.path())
        assertEquals("photo", cover.kind())
        cover.set("cover-video-456.mp4", "video", "cover-frame-456.jpg")
        assertEquals("cover-video-456.mp4", MomentsCoverPreference(prefs()).path())
        assertEquals("video", MomentsCoverPreference(prefs()).kind())
        assertEquals("cover-frame-456.jpg", MomentsCoverPreference(prefs()).framePath())
        cover.clear()
        assertEquals(null, MomentsCoverPreference(prefs()).path())
        assertEquals("photo", MomentsCoverPreference(prefs()).kind())
        assertEquals(null, MomentsCoverPreference(prefs()).framePath())
    }

    @Test
    fun momentsCoverUsesStaticPreviewWhenCollapsedAndOnlyOnePlayingVideoWhenExpanded() {
        assertEquals(MomentsCoverDisplayMode.VIDEO_STILL, momentsCoverDisplayMode("video", true, false))
        assertEquals(MomentsCoverDisplayMode.VIDEO_PLAYING, momentsCoverDisplayMode("video", true, true))
        assertEquals(MomentsCoverDisplayMode.PHOTO, momentsCoverDisplayMode("photo", true, false))
        assertEquals(MomentsCoverDisplayMode.EMPTY, momentsCoverDisplayMode("video", false, true))
        // Sound remains independent from playback: it starts muted, toggles only for a real track,
        // toggles off immediately, and is reset when the expanded player closes.
        assertTrue(momentsCoverAudioToggle(false, true, true)) // false -> true
        assertFalse(momentsCoverAudioToggle(true, true, true)) // true -> false
        assertFalse(momentsCoverAudioToggle(false, true, false)) // no track cannot unmute
        assertFalse(momentsCoverAudioToggle(true, false, true)) // collapsed state cannot keep audio on
        val source = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt").readText()
        val header = source.substringAfter("private fun MomentsProfileHeader(").substringBefore("/** Two looping TextureViews")
        assertTrue(header.contains("RenderEffect.createBlurEffect"))
        assertTrue("keyframe backdrop is still, never a second video player", header.contains("coverFramePath?.let { MomentsCoverFrame.read(context, it) }"))
        assertTrue("tap expands cover", header.contains(".clickable(onClick = onToggleExpand)"))
        assertTrue("player is only composed for expanded mode", header.contains("displayMode == MomentsCoverDisplayMode.VIDEO_PLAYING ->"))
        assertTrue("expanded playback is explicitly looping", source.contains("player.isLooping = true"))
        // The call is intentionally formatted on separate lines; match its actual source shape.
        val playerCalls = Regex("LoopingCoverVideo\\s*\\(\\s*coverPath!!").findAll(header).count()
        assertEquals("only one foreground player call", 1, playerCalls)
        assertTrue("collapsed cover is tappable", header.contains(".clickable(onClick = onToggleExpand)"))
        assertTrue("collapsed video selects a still, never a player", source.contains("kind == \"video\" && expanded -> MomentsCoverDisplayMode.VIDEO_PLAYING"))
        assertTrue("unexpanded video remains a static frame", source.contains("kind == \"video\" -> MomentsCoverDisplayMode.VIDEO_STILL"))
        assertTrue(header.contains("MomentsCoverDisplayMode.VIDEO_PLAYING"))
        assertTrue(header.contains("onToggleExpand"))
        assertTrue(header.contains("onToggleAudio"))
        assertTrue(source.contains("MEDIA_TRACK_TYPE_AUDIO"))
        assertTrue(source.contains("setVolume(if (audioEnabled) 1f else 0f"))
        assertTrue(source.contains("available.y > 0f && listState.firstVisibleItemIndex == 0"))
        assertTrue(source.contains("fun closeCover() { coverExpanded = false; coverAudioEnabled = false"))
        assertTrue("cover starts muted", source.contains("mutableStateOf(false)"))
        assertTrue("closing releases the player", source.contains("runCatching { player.stop() }; runCatching { player.release() }"))
        assertTrue("closing disables audio immediately", source.contains("fun closeCover() { coverExpanded = false; coverAudioEnabled = false"))
        assertTrue("replacement persists a representative frame", java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText().contains("MomentsCoverFrame.extractAndStore(context, copied)"))
    }


    @Test
    fun oldAndroidBlurredKeyframeProducesIndependentSameSizeBitmap() {
        val source = android.graphics.Bitmap.createBitmap(24, 12, android.graphics.Bitmap.Config.ARGB_8888)
        source.eraseColor(android.graphics.Color.RED)
        source.setPixel(12, 6, android.graphics.Color.BLUE)
        val result = MomentsCoverFrame.blurredCopy(source)
        assertEquals(source.width, result.width)
        assertEquals(source.height, result.height)
        assertTrue("result must be a separately owned bitmap", source !== result)
        result.recycle()
        source.recycle()
    }

    @Test
    fun unknownStoredValueFallsBackToTheList() {
        prefs().edit().putString(HomeLayoutPreference.KEY, "pile").commit()
        assertEquals(HomeViewMode.LIST, HomeLayoutPreference(prefs()).get())
    }

    @Test
    fun signatureIsStoredLocallyAndCapped() {
        assertEquals("", SignaturePreference(prefs()).get())
        SignaturePreference(prefs()).set("慕瑾")
        assertEquals("慕瑾", SignaturePreference(prefs()).get())
        SignaturePreference(prefs()).set("x".repeat(100))
        assertEquals(SignaturePreference.MAX_LENGTH, SignaturePreference(prefs()).get().length)
    }
    @Test
    fun drawerAndMomentsKeepSignatureImmediatelyBeforeSharedAvatarAtCoverSeam() {
        val drawer = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeDrawer.kt").readText()
        val header = drawer.substringAfter("val title = tr(R.string.drawer_title_postal)").substringBefore("androidx.compose.foundation.layout.Column(")
        val titleIndex = header.indexOf("title, modifier = Modifier.weight(1f)")
        val nameIndex = header.indexOf("signature, modifier = Modifier.widthIn(max = 96.dp)")
        val avatarIndex = header.indexOf("ProfileAvatar(author = signature, fileName = avatarFileName")
        assertTrue("signature is in the right-hand header row", titleIndex >= 0 && nameIndex > titleIndex && avatarIndex > nameIndex)
        assertTrue("long signatures are constrained", header.contains("max = 96.dp") && header.contains("TextOverflow.Ellipsis"))
        assertFalse("signature is not left below the drawer title", header.contains("Column(Modifier.weight(1f))"))
        val topBar = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeTopBar.kt").readText()
        val reservedActions = topBar.substringAfter("if (!drawerOpen) {").substringBefore("\n            }\n        }\n        if (searchOpen)")
        assertTrue("search, calendar, and overflow are hidden behind the profile row", reservedActions.contains("onToggleSearch") && reservedActions.contains("onCalendarClick") && reservedActions.contains("onClick = { menuExpanded = true }"))
        assertTrue(java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText().contains("drawerOpen = drawerState.isOpen"))

        val moments = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt").readText()
        val rowStart = moments.indexOf("modifier = Modifier.align(Alignment.BottomEnd)", moments.indexOf("private fun MomentsProfileHeader("))
        val rowEnd = moments.indexOf("if (expanded && coverKind == \"video\")", rowStart)
        val identityRow = moments.substring(rowStart, rowEnd)
        assertTrue("profile name appears before avatar in one end-aligned row", identityRow.indexOf("author,") in 0 until identityRow.indexOf("ProfileAvatar(author, avatarFileName"))
        assertTrue("identity row stays grouped beside avatar", identityRow.contains("verticalAlignment = Alignment.CenterVertically") && identityRow.contains("Spacer(Modifier.width(8.dp))"))

        val compact = momentsProfileHeaderGeometry(expanded = false)
        val expanded = momentsProfileHeaderGeometry(expanded = true)
        assertEquals(compact.mediaHeightDp, compact.totalHeightDp)
        assertEquals(compact.mediaHeightDp, compact.totalHeightDp - compact.identityBottomPaddingDp - compact.avatarSizeDp / 2 + compact.identityOffsetDp)
        assertEquals(expanded.mediaHeightDp, expanded.totalHeightDp - expanded.identityBottomPaddingDp - expanded.avatarSizeDp / 2 + expanded.identityOffsetDp)
        assertEquals(230, compact.mediaHeightDp)
        assertEquals(30, compact.identityOffsetDp)
        assertEquals(310, expanded.mediaHeightDp)
        val momentsSource = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt").readText()
        assertFalse("compact profile has no dedicated blank surface strip", momentsSource.contains("height(30.dp).background(MaterialTheme.colorScheme.surface)"))
        assertTrue("compact avatar is overlaid onto the seam", momentsSource.contains(".offset(y = geometry.identityOffsetDp.dp)"))
        assertTrue("expanded audio control is below the camera at top end", momentsSource.contains("Alignment.TopEnd).padding(top = 52.dp, end = 8.dp)"))
    }

    @Test
    fun feedRowsReceiveThePersistedProfileAvatarAndRetainAvatarThenNameOrder() {
        val home = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText()
        val feedCall = home.substringAfter("LetterFeed(").substringBefore("} else if (viewMode == HomeViewMode.MOMENTS)")
        assertTrue(feedCall.contains("avatarFileName = profileAvatarFile"))
        assertTrue(feedCall.contains("author = displayAuthor(signature,"))

        val feed = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeLayoutViews.kt").readText()
        val item = feed.substringAfter("private fun FeedItem(")
        val avatar = item.indexOf("ProfileAvatar(author = author, fileName = avatarFileName, size = 40.dp)")
        val name = item.indexOf("ThemeText(author, style = MaterialTheme.typography.titleSmall")
        assertTrue("feed keeps avatar left and author right", avatar >= 0 && name > avatar)

        val shared = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/ProfileAvatar.kt").readText()
        assertTrue("chosen photo is loaded from the persisted app-owned file", shared.contains("MediaFiles.file(context, fileName)"))
        assertTrue("initial appears only when no decodable photo exists", shared.contains("if (bitmap != null)") && shared.contains("avatarInitial(author)"))
    }

    @Test
    fun feedMetadataWrapsAndTimelineGranularityHasOutlinedContrastAwareSurface() {
        val feed = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeLayoutViews.kt").readText()
        val item = feed.substringAfter("private fun FeedItem(")
        val metadata = item.substringAfter("FlowRow(").substringBefore("Spacer(Modifier.height(6.dp))")
        assertTrue(metadata.contains("ThemeText(author") && metadata.contains("ThemeText(date"))
        assertTrue(metadata.contains("tr(R.string.feed_edited)"))
        assertTrue(metadata.contains("word_count"))
        assertFalse("metadata has no one-line ellipsis row", metadata.contains("maxLines = 1"))

        val home = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText()
        val control = home.substringAfter("val granularityShape = RoundedCornerShape(18.dp)").substringBefore("TimelineGranularity.values().forEach")
        assertTrue(control.contains("Modifier.border(1.dp"))
        assertTrue(control.contains("UserTheme.backdropInk()"))
        assertTrue(control.contains("readableInk(CangxiaPalettes.current.ink, menuGround)"))
        assertTrue(control.contains("opaqueOver(menuSurface, UserTheme.currentBackdropEffectiveColor())"))
    }

}
