package com.zilo1002.cangxia.ui.manual

import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.preview.EXPORT_CHOICES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2.3.1: the 使用手册 is grouped by feature; 导出 offers PDF and Word only. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ManualGroupsTest {
    @Test fun manualIsGroupedByFeature() {
        assertEquals(
            listOf(R.string.manual_group_write, R.string.manual_group_templates, R.string.manual_group_browse, R.string.manual_group_export,
                R.string.manual_group_privacy, R.string.manual_group_backup, R.string.manual_group_personal, R.string.manual_group_countdown,
                R.string.manual_group_other),
            MANUAL_GROUPS.map { it.title },
        )
        assertTrue(MANUAL_GROUPS.all { it.items.isNotEmpty() })
        val items = MANUAL_GROUPS.flatMap { it.items }
        assertEquals("no feature listed twice", items.size, items.toSet().size)
        assertTrue((R.string.manual_countdown_title to R.string.manual_countdown_body) in MANUAL_GROUPS.first { it.title == R.string.manual_group_countdown }.items)
    }

    @Test fun exportOffersPdfWordEpubAndPlainText() {
        assertEquals(listOf(R.string.export_pdf, R.string.save_as_docx, R.string.export_epub, R.string.export_txt), EXPORT_CHOICES)
    }
}
