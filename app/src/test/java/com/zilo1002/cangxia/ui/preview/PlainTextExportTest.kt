package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteTableData
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class PlainTextExportTest {
    @Test fun plainTextKeepsTitlesAndBodiesInOrderAndSeparatesNotes() {
        val output = PlainTextExport.render(listOf(Note(title = "第一篇", body = "内容一"), Note(title = "", body = "内容二\n")), untitled = "无标题")
        assertEquals("第一篇\n内容一\n\n${"=".repeat(32)}\n\n无标题\n内容二\n", output)
    }

    @Test fun tableTokenExportsAsTextGridNotRawToken() {
        val table = NoteTableData.fromRows(listOf(listOf("甲", "乙"), listOf("丙", "")))
        val anchor = "0123456789ab"
        val note = Note(
            id = 7, title = "带表格",
            body = "前文\n" + InlineMediaAnchors.token("table", anchor) + "\n后文",
        )
        val attachment = Attachment(
            noteId = 7, kind = "table", path = "",
            extra = table.encode() + "|anchor=" + anchor,
        )
        val output = PlainTextExport.render(listOf(note), attachmentsByNote = mapOf(7L to listOf(attachment)))
        assertTrue(output.contains("甲"))
        assertTrue(output.contains("乙"))
        assertTrue(output.contains("丙"))
        assertTrue(output.contains("+---"))
        assertTrue(!output.contains("媒体:表格"))
    }
}
