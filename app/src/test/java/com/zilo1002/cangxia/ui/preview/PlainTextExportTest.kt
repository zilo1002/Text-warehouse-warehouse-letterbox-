package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class PlainTextExportTest {
    @Test fun plainTextKeepsTitlesAndBodiesInOrderAndSeparatesNotes() {
        val output = PlainTextExport.render(listOf(Note(title = "第一篇", body = "内容一"), Note(title = "", body = "内容二\n")), untitled = "无标题")
        assertEquals("第一篇\n内容一\n\n${"=".repeat(32)}\n\n无标题\n内容二\n", output)
    }
}
