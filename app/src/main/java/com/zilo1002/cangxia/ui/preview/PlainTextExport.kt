package com.zilo1002.cangxia.ui.preview

import android.content.Context
import android.net.Uri
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteLock
import com.zilo1002.cangxia.data.NoteTableData
import com.zilo1002.cangxia.R
import java.io.OutputStreamWriter

/**
 * Plain-text export contains readable note text; tables are rendered as text grids
 * (2.5.7.6 — before, a table exported as its raw body token and showed nothing).
 * Other media keep their existing behaviour (the body token text).
 */
object PlainTextExport {
    suspend fun exportToUri(context: Context, db: AppDatabase, ids: Set<Long>, destination: Uri) {
        val notes = db.noteDao().getLiveOnce().filter { it.id in ids && (!NoteLock.isLocked(it) || NoteLock.isOpen(it)) }
        require(notes.isNotEmpty()) { "No exportable notes" }
        val attachmentsByNote = notes.associate { note -> note.id to db.attachmentDao().getByNote(note.id) }
        val stream = context.contentResolver.openOutputStream(destination, "w") ?: error("Cannot write selected file")
        stream.use { raw -> OutputStreamWriter(raw, Charsets.UTF_8).use { it.write(render(notes, context.getString(R.string.untitled), attachmentsByNote)) } }
    }

    internal fun render(
        notes: List<Note>,
        untitled: String = "Untitled",
        attachmentsByNote: Map<Long, List<Attachment>> = emptyMap(),
    ): String = buildString {
        notes.forEachIndexed { index, note ->
            if (index > 0) append("\n\n${"=".repeat(32)}\n\n")
            append(note.title.ifBlank { untitled }).append('\n')
            append(bodyText(note, attachmentsByNote[note.id].orEmpty()).trimEnd('\n'))
            if (index == notes.lastIndex) append('\n')
        }
    }

    /** Body with table tokens replaced by text grids; everything else verbatim. */
    private fun bodyText(note: Note, attachments: List<Attachment>): String {
        if (!note.body.contains("〔媒体:表格:")) return note.body
        val byAnchor = attachments.mapNotNull { a ->
            InlineMediaAnchors.anchorIdFromExtra(a.extra)?.let { it to a }
        }.toMap()
        return buildString {
            for (segment in InlineMediaAnchors.parse(note.body)) {
                when {
                    segment.divider != null -> append(segment.token.orEmpty())
                    segment.anchorId != null -> {
                        val attachment = byAnchor[segment.anchorId]
                        val table = attachment?.takeIf { it.kind == "table" }
                            ?.let { NoteTableData.decode(InlineMediaAnchors.semanticExtra(it.extra)) }
                        if (table != null) {
                            append('\n').append(DocxExport.tableTextLines(table).joinToString("\n")).append('\n')
                        } else {
                            append(segment.token.orEmpty())
                        }
                    }
                    else -> append(segment.text.orEmpty())
                }
            }
        }
    }
}
