package com.zilo1002.cangxia.data

/** 2.4.0 笔记信息: everything the reader's info panel shows, aggregated purely so it can be unit-tested. */
data class NoteInfo(
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val wordCount: Int,
    val tags: List<String>,
    val templateId: String,
    val foldPaperSize: String,
    val mood: String,
    /** Attachment counts by kind ("photo", "video", "voice", "drawing", "sticker"). */
    val counts: Map<String, Int>,
    val pinned: Boolean,
    val locked: Boolean,
) {
    val attachmentTotal: Int get() = counts.values.sum()

    companion object {
        fun build(note: Note, attachments: List<Attachment>): NoteInfo = NoteInfo(
            title = note.title,
            createdAt = note.createdAt,
            updatedAt = note.updatedAt,
            wordCount = WordCount.of(note),
            tags = note.tags.split(",").map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() },
            templateId = note.templateId,
            foldPaperSize = note.foldPaperSize,
            mood = note.mood,
            counts = attachments.groupingBy { MediaKinds.effectiveKind(it.kind, it.path) }.eachCount(),
            pinned = note.pinnedAt > 0,
            locked = note.lockHash.isNotEmpty(),
        )
    }
}
