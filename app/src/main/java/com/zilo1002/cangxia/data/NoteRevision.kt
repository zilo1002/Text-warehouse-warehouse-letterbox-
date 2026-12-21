package com.zilo1002.cangxia.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import org.json.JSONArray
import org.json.JSONObject

/** A durable point-in-time copy of a note, including its attached-media references. */
@Entity(tableName = "note_revisions", indices = [Index("noteId")])
data class NoteRevision(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val savedAt: Long,
    val title: String,
    val body: String,
    val snapshotJson: String,
)

@Dao
interface NoteRevisionDao {
    @Query("SELECT * FROM note_revisions WHERE noteId = :noteId ORDER BY savedAt DESC, id DESC")
    suspend fun forNote(noteId: Long): List<NoteRevision>

    @Query("SELECT * FROM note_revisions WHERE id = :revisionId AND noteId = :noteId")
    suspend fun get(noteId: Long, revisionId: Long): NoteRevision?

    @Insert
    suspend fun insert(revision: NoteRevision): Long

    @Query("DELETE FROM note_revisions WHERE noteId = :noteId")
    suspend fun deleteForNote(noteId: Long)
}

/** JSON codec kept in the data layer so restored versions are independent of UI state. */
internal object NoteRevisionSnapshot {
    fun encode(note: Note, attachments: List<Attachment>): String = JSONObject()
        .put("note", note.toJson())
        .put("attachments", JSONArray().also { array -> attachments.forEach { a ->
            array.put(JSONObject().put("kind", a.kind).put("path", a.path).put("extra", a.extra)
                .put("position", a.position).put("createdAt", a.createdAt))
        } })
        .toString()

    fun decode(value: String): Pair<Note, List<PendingAttachment>> {
        val root = JSONObject(value)
        val noteJson = root.getJSONObject("note")
        val note = Note(
            id = noteJson.getLong("id"), title = noteJson.optString("title"), body = noteJson.optString("body"),
            envelopeStyle = noteJson.optString("envelopeStyle", "plain"), createdAt = noteJson.getLong("createdAt"),
            updatedAt = noteJson.optLong("updatedAt", noteJson.getLong("createdAt")), mood = noteJson.optString("mood"),
            tags = noteJson.optString("tags"), backgroundKey = noteJson.optString("backgroundKey", "paper"),
            fontFamily = noteJson.optString("fontFamily", "default"), fontSizeSp = noteJson.optDouble("fontSizeSp", 18.0).toFloat(),
            fontColorHex = noteJson.optString("fontColorHex", "#1F1E1D"), textAlign = noteJson.optString("textAlign", "left"),
            fold = noteJson.optString("fold", "none"), foldPaperSize = noteJson.optString("foldPaperSize", "a4"),
            envelopeColorHex = noteJson.optString("envelopeColorHex", "#FFFFFF"),
            envelopeBackgroundPath = noteJson.optString("envelopeBackgroundPath"),
            envelopeCropX = noteJson.optDouble("envelopeCropX", .5).toFloat(), envelopeCropY = noteJson.optDouble("envelopeCropY", .5).toFloat(),
            envelopePatternKey = noteJson.optString("envelopePatternKey", "none"),
            paraStyle = noteJson.optString("paraStyle", ""),
            stickers = noteJson.optString("stickers", ""),
            templateId = noteJson.optString("templateId", ""),
            locationLat = noteJson.optDouble("locationLat", 0.0).coerceIn(-90.0, 90.0),
            locationLng = noteJson.optDouble("locationLng", 0.0).coerceIn(-180.0, 180.0),
            locationName = noteJson.optString("locationName", ""),
            weatherText = noteJson.optString("weatherText", ""),
            weatherTempC = noteJson.optDouble("weatherTempC", 0.0),
            warehouseId = noteJson.optLong("warehouseId", 0L),
        )
        val array = root.optJSONArray("attachments") ?: JSONArray()
        val attachments = (0 until array.length()).map { i -> array.getJSONObject(i) }.map { a ->
            PendingAttachment(a.optString("kind", "photo"), a.optString("path"), a.optString("extra"), a.optInt("position"))
        }
        return note to attachments
    }

    private fun Note.toJson() = JSONObject()
        .put("id", id).put("title", title).put("body", body).put("envelopeStyle", envelopeStyle)
        .put("createdAt", createdAt).put("updatedAt", updatedAt).put("mood", mood).put("tags", tags)
        .put("backgroundKey", backgroundKey).put("fontFamily", fontFamily).put("fontSizeSp", fontSizeSp)
        .put("fontColorHex", fontColorHex).put("textAlign", textAlign).put("fold", fold)
        .put("foldPaperSize", foldPaperSize).put("envelopeColorHex", envelopeColorHex)
        .put("envelopeBackgroundPath", envelopeBackgroundPath).put("envelopeCropX", envelopeCropX)
        .put("envelopeCropY", envelopeCropY).put("envelopePatternKey", envelopePatternKey)
        .put("paraStyle", paraStyle)
        .put("stickers", stickers)
        .put("templateId", templateId)
        .put("locationLat", locationLat).put("locationLng", locationLng).put("locationName", locationName)
        .put("weatherText", weatherText).put("weatherTempC", weatherTempC).put("warehouseId", warehouseId)
}
