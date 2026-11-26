package com.zilo1002.cangxia.ui.home

/** Pure selection operations shared by the list and calendar browsing views. */
internal fun toggleSelectedNote(selectedIds: Set<Long>, noteId: Long): Set<Long> =
    if (noteId in selectedIds) selectedIds - noteId else selectedIds + noteId

internal fun selectAllNotes(noteIds: Collection<Long>): Set<Long> = noteIds.toSet()
