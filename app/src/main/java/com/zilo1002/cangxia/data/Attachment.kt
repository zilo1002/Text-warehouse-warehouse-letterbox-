package com.zilo1002.cangxia.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * One media item attached to a letter: voice, drawing, photo, video
 * or sticker. The file itself lives in the app's private "media" folder
 * (see MediaFiles); [path] is only the file name, never an absolute path.
 * Everything stays on this device: nothing is ever uploaded.
 */
@Entity(
    tableName = "attachments",
    indices = [Index("noteId")],
)
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    /** "voice" | "drawing" | "photo" | "video" | "gif" | "sticker". */
    val kind: String,
    /** File name relative to the app files dir ("media" folder). */
    val path: String,
    /**
     * Voice: duration in seconds as plain digits.
     * Drawing: "sticker" or "picture".
     * Sticker: the emoji/text itself.
     * Photo/video: "".
     */
    @ColumnInfo(defaultValue = "''")
    val extra: String = "",
    /** Order within the note. */
    @ColumnInfo(defaultValue = "0")
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

/** An attachment to write when saving a note (no id yet, not yet stored). */
data class PendingAttachment(
    val kind: String,
    val path: String,
    val extra: String = "",
    val position: Int = 0,
)

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY position ASC")
    fun observeByNote(noteId: Long): Flow<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE kind IN ('drawing', 'photo', 'video', 'gif') AND noteId IN (SELECT id FROM notes WHERE deletedAt = 0) ORDER BY createdAt DESC")
    fun observeGallery(): Flow<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE noteId IN (SELECT id FROM notes WHERE deletedAt = 0) ORDER BY createdAt DESC")
    fun observeAllAttachments(): Flow<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY position ASC")
    suspend fun getByNote(noteId: Long): List<Attachment>

    /** 2.2.0 月度回顾: every photo of the letters that are not in the trash. */
    @Query("SELECT * FROM attachments WHERE kind IN ('photo', 'gif') AND noteId IN (SELECT id FROM notes WHERE deletedAt = 0)")
    suspend fun getLivePhotosOnce(): List<Attachment>

    @Insert
    suspend fun insert(attachment: Attachment): Long

    @Update
    suspend fun update(attachment: Attachment)

    @Delete
    suspend fun delete(attachment: Attachment)

    @Query("DELETE FROM attachments WHERE noteId = :noteId")
    suspend fun deleteByNote(noteId: Long)
}
