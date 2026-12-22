package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.5.1.7 邮仓 hierarchy, unit-tested without Android: two levels max, 全部记录 (0) is not a warehouse. */
class WarehouseTreeTest {
    private val root = Warehouse(id = 1, name = "旅行", parentId = 0, createdAt = 10)
    private val childA = Warehouse(id = 2, name = "日本", parentId = 1, createdAt = 20)
    private val childB = Warehouse(id = 3, name = "欧洲", parentId = 1, createdAt = 30)
    private val otherRoot = Warehouse(id = 4, name = "工作", parentId = 0, createdAt = 40)
    private val all = listOf(root, childA, childB, otherRoot)

    private fun note(id: Long, warehouseId: Long) =
        Note(id = id, title = "n$id", body = "b", envelopeStyle = "plain", createdAt = id, updatedAt = id, warehouseId = warehouseId)

    @Test fun childrenOfKeepsCreationOrderAndLevels() {
        assertEquals(listOf(root, otherRoot), WarehouseTree.childrenOf(all, 0))
        assertEquals(listOf(childA, childB), WarehouseTree.childrenOf(all, 1))
        assertEquals(emptyList<Warehouse>(), WarehouseTree.childrenOf(all, 2))
    }

    @Test fun onlyFirstLevelCanHostSecondLevel() {
        assertTrue(WarehouseTree.canHostChild(root))
        assertFalse(WarehouseTree.canHostChild(childA))
        assertFalse(WarehouseTree.canHostChild(null))
    }

    @Test fun subtreeIdsCoversRootAndChildrenOnly() {
        assertEquals(listOf(1L, 2L, 3L), WarehouseTree.subtreeIds(all, 1))
        assertEquals(listOf(2L), WarehouseTree.subtreeIds(all, 2))
        assertEquals(emptyList<Long>(), WarehouseTree.subtreeIds(all, 0))
        assertEquals(listOf(99L), WarehouseTree.subtreeIds(all, 99))
    }

    @Test fun visibleNotesAllRecordsSeesEverythingWarehouseSeesDirectOnly() {
        val notes = listOf(note(11, 0), note(12, 1), note(13, 2), note(14, 4))
        assertEquals(notes, WarehouseTree.visibleNotes(notes, 0))
        assertEquals(listOf(12L), WarehouseTree.visibleNotes(notes, 1).map { it.id })
        assertEquals(listOf(13L), WarehouseTree.visibleNotes(notes, 2).map { it.id })
        assertEquals(emptyList<Note>(), WarehouseTree.visibleNotes(notes, 99))
    }

    @Test fun noteIdsInSubtreeSpansChildren() {
        val notes = listOf(note(11, 0), note(12, 1), note(13, 2), note(14, 3), note(15, 4))
        assertEquals(listOf(12L, 13L, 14L), WarehouseTree.noteIdsInSubtree(notes, all, 1))
        assertEquals(listOf(13L), WarehouseTree.noteIdsInSubtree(notes, all, 2))
        assertEquals(emptyList<Long>(), WarehouseTree.noteIdsInSubtree(notes, all, 0))
    }

    @Test fun readerCommentsSelectOnlyThisNoteInChronologicalOrder() {
        val comments = listOf(
            NoteComment(id = 4, noteId = 9, text = "later", createdAt = 200),
            NoteComment(id = 2, noteId = 8, text = "other", createdAt = 100),
            NoteComment(id = 3, noteId = 9, text = "same time higher id", createdAt = 100),
            NoteComment(id = 1, noteId = 9, text = "first", createdAt = 100),
        )
        val selected = CommentGroups.forNote(comments, 9)
        assertEquals(listOf("first", "same time higher id", "later"), selected.map { it.text })
        assertEquals(listOf(100L, 100L, 200L), selected.map { it.createdAt })
        assertTrue(CommentGroups.forNote(comments, 99).isEmpty())
    }

    @Test fun commentsGroupByNoteSortedByTimeThenId() {
        val comments = listOf(
            NoteComment(id = 5, noteId = 7, text = "晚", createdAt = 300),
            NoteComment(id = 3, noteId = 7, text = "早", createdAt = 100),
            NoteComment(id = 4, noteId = 7, text = "中", createdAt = 100),
            NoteComment(id = 6, noteId = 8, text = "别的笔记", createdAt = 50),
        )
        val grouped = CommentGroups.byNote(comments)
        assertEquals(listOf(3L, 4L, 5L), grouped[7].orEmpty().map { it.id })
        assertEquals(listOf("早", "中", "晚"), grouped[7].orEmpty().map { it.text })
        assertEquals(listOf(6L), grouped[8].orEmpty().map { it.id })
        assertEquals(emptyMap<Long, List<NoteComment>>(), CommentGroups.byNote(emptyList()))
    }
}
