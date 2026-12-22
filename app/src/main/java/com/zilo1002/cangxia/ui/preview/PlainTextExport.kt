package com.zilo1002.cangxia.ui.preview

import android.content.Context
import android.net.Uri
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.NoteLock
import com.zilo1002.cangxia.R
import java.io.OutputStreamWriter

/** Plain-text export intentionally contains readable note text only; media and visual layout are omitted. */
object PlainTextExport {
    suspend fun exportToUri(context: Context, db: AppDatabase, ids: Set<Long>, destination: Uri) {
        val notes = db.noteDao().getLiveOnce().filter { it.id in ids && (!NoteLock.isLocked(it) || NoteLock.isOpen(it)) }
        require(notes.isNotEmpty()) { "No exportable notes" }
        val stream = context.contentResolver.openOutputStream(destination, "w") ?: error("Cannot write selected file")
        stream.use { raw -> OutputStreamWriter(raw, Charsets.UTF_8).use { it.write(render(notes, context.getString(R.string.untitled))) } }
    }

    internal fun render(notes: List<com.zilo1002.cangxia.data.Note>, untitled: String = "Untitled"): String = buildString {
        notes.forEachIndexed { index, note ->
            if (index > 0) append("\n\n${"=".repeat(32)}\n\n")
            append(note.title.ifBlank { untitled }).append('\n')
            append(note.body.trimEnd('\n'))
            if (index == notes.lastIndex) append('\n')
        }
    }
}
