package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File

class UserFontStoreTest {
    @Test
    fun userFontIdsAreStableUuidKeysThatNeverCollideWithBuiltInKeys() {
        assertTrue(UserFontStore.isUserFontId("user:123e4567-e89b-12d3-a456-426614174000"))
        assertFalse(UserFontStore.isUserFontId("default"))
        assertFalse(UserFontStore.isUserFontId("maShanZheng"))
        assertFalse(UserFontStore.isUserFontId("user:../../etc"))
        assertFalse(UserFontStore.isUserFontId("user:"))
    }

    @Test
    fun onlySfntFontsAreAccepted() {
        assertEquals("ttf", UserFontStore.sniffFontKind(byteArrayOf(0, 1, 0, 0)))
        assertEquals("ttf", UserFontStore.sniffFontKind("true".toByteArray()))
        assertEquals("otf", UserFontStore.sniffFontKind("OTTO".toByteArray()))
        assertEquals("ttc", UserFontStore.sniffFontKind("ttcf".toByteArray()))
        assertNull(UserFontStore.sniffFontKind("wOFF".toByteArray()))
        assertNull(UserFontStore.sniffFontKind("wOF2".toByteArray()))
        assertNull(UserFontStore.sniffFontKind("PK\u0003\u0004".toByteArray()))
        assertNull(UserFontStore.sniffFontKind(byteArrayOf(0, 1)))
    }

    @Test
    fun displayNamePrefersTheChineseFamilyName() {
        val file = File.createTempFile("font", ".ttf")
        try {
            file.writeBytes(fontWithNames(listOf(0x0409 to "Hello Font", 0x0804 to "你好字体")))
            assertEquals("你好字体", UserFontStore.readFontName(file))
            file.writeBytes(fontWithNames(listOf(0x0409 to "Hello Font")))
            assertEquals("Hello Font", UserFontStore.readFontName(file))
            file.writeBytes(ByteArray(64))
            assertNull(UserFontStore.readFontName(file))
        } finally {
            file.delete()
        }
    }

    /** A minimal sfnt with just a `name` table holding Windows family names (nameID 1). */
    private fun fontWithNames(names: List<Pair<Int, String>>): ByteArray {
        val strings = names.map { it.second.toByteArray(Charsets.UTF_16BE) }
        val name = ByteArrayOutputStream()
        DataOutputStream(name).apply {
            writeShort(0)
            writeShort(names.size)
            writeShort(6 + names.size * 12)
            var offset = 0
            names.forEachIndexed { i, (lang, _) ->
                writeShort(3); writeShort(1); writeShort(lang); writeShort(1)
                writeShort(strings[i].size); writeShort(offset)
                offset += strings[i].size
            }
            strings.forEach { write(it) }
        }
        val table = name.toByteArray()
        val out = ByteArrayOutputStream()
        DataOutputStream(out).apply {
            writeInt(0x00010000); writeShort(1); writeShort(16); writeShort(0); writeShort(0)
            write("name".toByteArray()); writeInt(0); writeInt(28); writeInt(table.size)
            write(table)
        }
        return out.toByteArray()
    }
}
