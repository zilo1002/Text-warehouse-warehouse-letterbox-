package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.5.1.1: GIF recognition — mime type or file extension, and old photos whose file is a GIF. */
class MediaKindTest {
    @Test
    fun gifExtensionIsRecognisedInAnyCase() {
        assertTrue(MediaKinds.isGifPath("a.gif"))
        assertTrue(MediaKinds.isGifPath("photo.GIF"))
        assertTrue(MediaKinds.isGifPath("dir/clip.Gif"))
        assertFalse(MediaKinds.isGifPath("a.jpg"))
        assertFalse(MediaKinds.isGifPath("a.gifx"))
        assertFalse(MediaKinds.isGifPath("noextension"))
        assertFalse(MediaKinds.isGifPath(""))
    }

    @Test
    fun oldPhotoRowsPointingAtGifFilesBehaveAsGif() {
        assertEquals(MediaKinds.GIF, MediaKinds.effectiveKind("photo", "old.GIF"))
        assertEquals("photo", MediaKinds.effectiveKind("photo", "still.jpg"))
        assertEquals(MediaKinds.GIF, MediaKinds.effectiveKind("gif", "anim.jpg"))
        assertEquals("video", MediaKinds.effectiveKind("video", "movie.gif"))
        assertEquals("drawing", MediaKinds.effectiveKind("drawing", "sketch.png"))
    }

    @Test
    fun newlyPickedFilesAreClassifiedByMimeThenExtension() {
        assertEquals(MediaKinds.GIF, MediaKinds.kindForPicked("image/gif", "anything.bin"))
        assertEquals(MediaKinds.GIF, MediaKinds.kindForPicked("IMAGE/GIF", "anything"))
        assertEquals(MediaKinds.GIF, MediaKinds.kindForPicked("image/png", "picked.gif"))
        assertEquals(MediaKinds.GIF, MediaKinds.kindForPicked("", "picked.GIF"))
        assertEquals("video", MediaKinds.kindForPicked("video/mp4", "clip.gif"))
        assertEquals("photo", MediaKinds.kindForPicked("image/jpeg", "photo.jpg"))
        assertEquals("photo", MediaKinds.kindForPicked("", "photo.png"))
    }
}
