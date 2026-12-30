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
    fun momentsDynamicBackgroundDefaultsOffAndPersistsExplicitSelection() {
        val preference = MomentsDynamicBackgroundPreference(prefs())
        assertFalse(preference.get())
        preference.set(true)
        assertTrue(MomentsDynamicBackgroundPreference(prefs()).get())
        preference.set(false)
        assertFalse(MomentsDynamicBackgroundPreference(prefs()).get())
    }

    @Test
    fun momentsCoverVideoTransformIsClampedAndSavedPerSelectedVideo() {
        val preference = MomentsCoverVideoTransformPreference(prefs())
        assertEquals(MomentsCoverVideoTransform(), preference.get("video-a.mp4"))
        preference.set("video-a.mp4", MomentsCoverVideoTransform(scale = 8f, offsetXFraction = .8f, offsetYFraction = -.8f))
        assertEquals(MomentsCoverVideoTransform(scale = 5f, offsetXFraction = .8f, offsetYFraction = -.8f), preference.get("video-a.mp4"))
        assertEquals(MomentsCoverVideoTransform(), preference.get("video-b.mp4"))
        preference.set("video-a.mp4", MomentsCoverVideoTransform(scale = Float.NaN, offsetXFraction = Float.POSITIVE_INFINITY))
        assertEquals(MomentsCoverVideoTransform(), preference.get("video-a.mp4"))

        val zoomed = momentsCoverTransformAfterGesture(
            current = MomentsCoverVideoTransform(), boxWidthPx = 1080f, boxHeightPx = 230f,
            centroidXpx = 540f, centroidYpx = 115f, panXpx = 0f, panYpx = 0f, zoom = 1.7f,
        )
        assertEquals(1.7f, zoomed.scale, .001f)
        val dragged = momentsCoverTransformAfterGesture(
            current = zoomed, boxWidthPx = 1080f, boxHeightPx = 230f,
            centroidXpx = 540f, centroidYpx = 115f, panXpx = 900f, panYpx = 300f, zoom = 1f,
        )
        assertTrue(kotlin.math.abs(dragged.offsetXFraction) <= (dragged.scale - 1f) / 2f)
        assertTrue(kotlin.math.abs(dragged.offsetYFraction) <= (dragged.scale - 1f) / 2f)
        assertEquals(zoomed.scale, momentsCoverTransformAfterGesture(zoomed, 0f, 0f, 0f, 0f, 0f, 0f, 1f).scale, .001f)
    }

    @Test
    fun coverGearIsSeparateFromTheExistingGlobalViewMenu() {
        val topBar = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeTopBar.kt").readText()
        val moments = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt").readText()

        // The global toolbar keeps its ordinary overflow menu and its existing view choices;
        // moments-only controls belong to the cover's own gear, never this menu.
        assertTrue("global overflow remains the standard more-options action", topBar.contains("Icons.Default.MoreVert") && topBar.contains("contentDescription = tr(R.string.more_options)"))
        assertFalse(topBar.contains("Icons.Default.Settings"))
        assertFalse(topBar.contains("R.string.moments_dynamic_background"))
        assertTrue(topBar.contains("R.string.view_moments"))
        assertTrue(topBar.contains("R.string.view_timeline"))
        val globalViewMenu = topBar.substringAfter("DropdownMenu(expanded = menuExpanded")
            .substringBefore("HomeSortMenu(")
        assertTrue(
            "the global menu still routes the moments choice through the view-mode callback",
            globalViewMenu.contains("DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.MOMENTS), text = { ThemeText(tr(R.string.view_moments)") &&
                globalViewMenu.contains("onClick = { onViewModeChange(HomeViewMode.MOMENTS); menuExpanded = false }")
        )

        val coverGear = moments.substringAfter("IconButton(onClick = { coverSettingsExpanded = true })")
            .substringBefore("Row(\n            modifier = Modifier.align(Alignment.BottomEnd)")
        assertTrue("the cover gear opens its own menu", coverGear.contains("Icons.Default.Settings"))
        assertTrue("camera action remains in the cover menu", coverGear.contains("R.string.moments_change_cover") && coverGear.contains("Icons.Default.CameraAlt"))
        assertTrue("audio toggle remains in the cover menu", coverGear.contains("R.string.moments_mute_audio") && coverGear.contains("onToggleAudio()"))
        assertTrue("dynamic-background switch is connected to its change callback", coverGear.contains("onCheckedChange = onDynamicBackgroundChange"))
        assertFalse("cover switching is not duplicated as a permanent label", moments.contains("TextButton(onClick = onChangeCover"))
    }

    @Test
    fun momentsDynamicBackgroundPreferencePersistsFromCoverWithoutChangingGlobalMenu() {
        val home = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText()
        val topBar = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeTopBar.kt").readText()
        assertTrue(home.contains("momentsDynamicBackgroundPreference.set(enabled)"))
        assertTrue(home.contains("onDynamicBackgroundChange = { enabled ->") && home.contains("dynamicBackgroundEnabled = momentsDynamicBackgroundEnabled"))
        assertFalse("the top-bar view menu has no moments-only toggle", topBar.contains("onMomentsDynamicBackgroundChange"))
    }

    @Test
    fun momentsCoverUsesClearStaticCoverUntilExpandedAndLiveVideoFramesWhilePlaying() {
        assertEquals(MomentsCoverDisplayMode.VIDEO_STILL, momentsCoverDisplayMode("video", true, false))
        assertEquals(MomentsCoverDisplayMode.VIDEO_PLAYING, momentsCoverDisplayMode("video", true, true))
        assertEquals(MomentsCoverDisplayMode.PHOTO, momentsCoverDisplayMode("photo", true, false))
        assertEquals(MomentsCoverDisplayMode.EMPTY, momentsCoverDisplayMode("video", false, true))
        assertEquals(MomentsCoverBackdropMode.STATIC_COVER, momentsCoverBackdropMode("video", true, false))
        assertEquals(MomentsCoverBackdropMode.LIVE_VIDEO_FRAME, momentsCoverBackdropMode("video", true, true))
        assertEquals(MomentsCoverBackdropMode.STATIC_COVER, momentsCoverBackdropMode("photo", true, true))
        assertEquals(MomentsCoverBackdropMode.EMPTY, momentsCoverBackdropMode("video", false, true))
        assertEquals(MomentsCoverDisplayMode.VIDEO_PLAYING, momentsCoverDisplayMode("video", true, false, dynamicBackgroundEnabled = true))
        assertEquals(MomentsCoverBackdropMode.LIVE_VIDEO_FRAME, momentsCoverBackdropMode("video", true, false, dynamicBackgroundEnabled = true))
        assertEquals(MomentsCoverDisplayMode.VIDEO_STILL, momentsCoverDisplayMode("video", true, false, dynamicBackgroundEnabled = false))
        assertEquals(MomentsCoverBackdropMode.STATIC_COVER, momentsCoverBackdropMode("video", true, false, dynamicBackgroundEnabled = false))
        assertEquals(300L, MOMENTS_LIVE_BACKDROP_SAMPLE_INTERVAL_MS)
        // Sound remains independent from playback: it starts muted, toggles only for a real track,
        // toggles off immediately, and is reset when the expanded player closes.
        assertTrue(momentsCoverAudioToggle(false, true, true)) // false -> true
        assertFalse(momentsCoverAudioToggle(true, true, true)) // true -> false
        assertFalse(momentsCoverAudioToggle(false, true, false)) // no track cannot unmute
        assertFalse(momentsCoverAudioToggle(true, false, true)) // collapsed state cannot keep audio on
        val source = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt").readText()
        val header = source.substringAfter("private fun MomentsProfileHeader(").substringBefore("/** Two looping TextureViews")
        // 2.5.2.7: the decode moved into the shared loader (HomeScreen preloads through it too),
        // but the collapsed cover is still the saved keyframe rendered as a clear static image.
        assertTrue("collapsed keyframe remains a clear static cover", source.contains("fun loadMomentsCoverBitmap(") && source.contains("coverFramePath?.let { MomentsCoverFrame.read(context, it) }") && header.contains("loadMomentsCoverBitmap(context, coverPath, coverKind, coverFramePath)"))
        assertTrue("playing backdrop only renders sampled live frames", header.contains("MomentsCoverBackdropMode.LIVE_VIDEO_FRAME") && header.contains("liveVideoBackdrop?.let"))
        assertFalse("expanded background never falls back to the saved keyframe", header.substringAfter("MomentsCoverBackdropMode.LIVE_VIDEO_FRAME ->").substringBefore("MomentsCoverBackdropMode.STATIC_COVER ->").contains("coverBitmap"))
        assertTrue("live frame capture is throttled and downsampled", source.contains("MOMENTS_LIVE_BACKDROP_SAMPLE_INTERVAL_MS") && source.contains("320f / longestEdge") && source.contains("getBitmap("))
        assertTrue("captured playing frames are blurred before display", source.contains("MomentsCoverFrame.blurredCopy(sampled)"))
        assertTrue("tap expands cover", header.contains(".clickable(onClick = onToggleExpand)"))
        assertTrue("player is composed only in the live-video backdrop branch", header.contains("MomentsCoverBackdropMode.LIVE_VIDEO_FRAME ->") && header.contains("LoopingCoverVideo("))
        assertTrue("expanded playback is explicitly looping", source.contains("player.isLooping = true"))
        assertTrue("the background sampler shares the actual foreground TextureView playback stream", source.contains("onSurfaceTextureUpdated(surface: SurfaceTexture)") && source.contains("playbackTextureView.getBitmap"))
        assertTrue("a delayed sample from the previous cover cannot replace the new cover background", source.contains("onLiveBackdropFrame = { framePath, frame ->") && source.contains("if (framePath == coverPath) liveVideoBackdrop = frame") && source.contains("frameSink(path, image)"))
        assertTrue("changing the selected video recreates the TextureView and rebinds its player", source.contains("key(path, blurred) {") && source.contains("factory = { ctx ->") && source.contains("player.setDataSource(MediaFiles.file(ctx, path).absolutePath)"))
        // The call is intentionally formatted on separate lines; match its actual source shape.
        val playerCalls = Regex("LoopingCoverVideo\\s*\\(\\s*coverPath!!").findAll(header).count()
        assertEquals("only one foreground player call", 1, playerCalls)
        assertTrue("collapsed cover is tappable", header.contains(".clickable(onClick = onToggleExpand)"))
        assertTrue("collapsed video selects a still, never a player", source.contains("kind == \"video\" && (expanded || dynamicBackgroundEnabled) -> MomentsCoverDisplayMode.VIDEO_PLAYING"))
        assertTrue("unexpanded video remains a static frame", source.contains("kind == \"video\" -> MomentsCoverDisplayMode.VIDEO_STILL"))
        assertTrue(header.contains("MomentsCoverBackdropMode.LIVE_VIDEO_FRAME"))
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
        val header = drawer.substringAfter("val title = tr(R.string.drawer_title_postal)").substringBefore("androidx.compose.foundation.lazy.LazyColumn(")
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
        val rowEnd = moments.indexOf("// Cover options live", rowStart)
        val identityRow = moments.substring(rowStart, rowEnd)
        assertTrue("profile name appears before avatar in one end-aligned row", identityRow.indexOf("author,") in 0 until identityRow.indexOf("ProfileAvatar(author, avatarFileName"))
        assertTrue("identity row stays grouped beside avatar", identityRow.contains("verticalAlignment = Alignment.CenterVertically") && identityRow.contains("Spacer(Modifier.width(8.dp))"))
        assertTrue("long profile names wrap beside the avatar", identityRow.contains("maxLines = 3") && identityRow.contains("softWrap = true") && identityRow.contains("TextOverflow.Clip"))

        val compact = momentsProfileHeaderGeometry(expanded = false)
        val expanded = momentsProfileHeaderGeometry(expanded = true)
        fun assertIdentityCrossesSeamAndClearsGridSelector(geometry: MomentsProfileHeaderGeometry) {
            val avatarTop = geometry.totalHeightDp - geometry.identityBottomPaddingDp - geometry.avatarSizeDp + geometry.identityOffsetDp
            val avatarBottom = avatarTop + geometry.avatarSizeDp
            val gridSelectorTop = geometry.totalHeightDp // the next LazyColumn item begins after the complete header.
            assertTrue("avatar begins within the cover", avatarTop >= 0 && avatarTop < geometry.mediaHeightDp)
            assertTrue("avatar crosses the cover/content seam", avatarBottom > geometry.mediaHeightDp)
            assertTrue("avatar clears the following 4/9 controls", avatarBottom <= gridSelectorTop)
        }
        assertIdentityCrossesSeamAndClearsGridSelector(compact)
        assertIdentityCrossesSeamAndClearsGridSelector(expanded)
        assertEquals(230, compact.mediaHeightDp)
        assertEquals(248, compact.totalHeightDp)
        assertEquals(-8, compact.identityOffsetDp)
        assertEquals(-8, expanded.identityOffsetDp)
        assertTrue("the signature and avatar share the same raised identity row", identityRow.contains(".offset(y = geometry.identityOffsetDp.dp)"))
        assertEquals(310, expanded.mediaHeightDp)
        val momentsSource = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt").readText()
        assertFalse("compact profile has no dedicated blank surface strip", momentsSource.contains("height(30.dp).background(MaterialTheme.colorScheme.surface)"))
        assertTrue("compact avatar remains anchored within the cover", momentsSource.contains(".offset(y = geometry.identityOffsetDp.dp)"))
        assertTrue("grid controls are the next LazyColumn item, after the header bounds", momentsSource.indexOf("item(key = \"moments-grid-selector\")") > momentsSource.indexOf("item(key = \"moments-profile-cover\")"))
        assertTrue("cover follows the full available window width", momentsSource.contains("LazyColumn(state = listState, modifier = modifier.fillMaxSize().nestedScroll(coverPullConnection))"))
        assertTrue("cover's video surface fills its measured cover frame without imposing a narrow fixed width", momentsSource.contains("Modifier.fillMaxSize(),") && momentsSource.contains("Box(Modifier.fillMaxWidth().height(totalHeight)"))
        assertTrue("the 4/9 selector and feed cards retain readable-width constraints", momentsSource.contains("Box(Modifier.fillMaxWidth().readableWidth())") && momentsSource.contains("Column(Modifier.fillMaxWidth().readableWidth())"))
        assertTrue("video preserves aspect ratio by center-cropping rather than stretching", momentsSource.contains("val scale = maxOf(vw / mw, vh / mh)"))
        assertFalse("profile identity remains confined to MomentsProfileHeader rather than feed/drawer code", momentsSource.substringAfter("private fun MomentsProfileHeader(").substringBefore("private fun LoopingCoverVideo(").contains("TextButton(onClick = onChangeCover"))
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

    @Test
    fun moodIconIsRenderedOnOnlyTheFivePreviouslyMissingHomeCardModes() {
        val homeLayouts = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeLayoutViews.kt").readText()
        val feedItem = homeLayouts.substringAfter("private fun FeedItem(").substringBefore("private class WaterfallCoverLoad")
        assertTrue("dynamic/feed cards show the mood in their card metadata", feedItem.contains("MoodCardIcon(note.mood"))

        val moments = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt").readText()
        val momentItem = moments.substringAfter("private fun MomentsItem(").substringBefore("private fun MomentsProfileHeader(")
        assertTrue("friends/moments cards show mood in their author row", momentItem.contains("MoodCardIcon(note.mood"))

        val home = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText()
        val timelineItem = home.substringAfter("private fun TimelineNoteRow(").substringBefore("/** Multi-select survives")
        assertTrue("timeline cards show the mood in the card", timelineItem.contains("MoodCardIcon(note.mood"))

        val stackSource = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/EnvelopeStackLayout.kt").readText()
        assertTrue("envelope draw/pile payload carries the selected mood emoji", stackSource.contains("moodEmoji(note.mood)") && stackSource.contains("""append(",\"mood\":")"""))
        val page = java.io.File("src/main/assets/letter_stack/index.html").readText()
        assertTrue("opened envelope card displays the mood marker", page.contains("class=\"lmood\"") && page.contains("letterMood.textContent = l.mood || ''"))
        assertTrue("draw and pile selection reel rows display mood", page.contains("class=\"rmood\"") && page.contains("item.mood.textContent = (l && l.mood) || ''"))
    }

}
