package com.zilo1002.cangxia.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 2.5.1.7 碎碎念（评论）：挂在某篇笔记下，在朋友圈视图编辑，并在朋友圈与单篇阅读页显示。
 * [mediaPath] 是应用 media 目录内的文件名（复制进来，绝不存外部 uri），
 * [mediaKind] 为 photo / gif / video，空 = 纯文字；可文字与媒体并存，也可只有媒体。
 */
@Entity(tableName = "note_comments", indices = [Index("noteId")])
data class NoteComment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    @ColumnInfo(defaultValue = "''")
    val text: String = "",
    @ColumnInfo(defaultValue = "''")
    val mediaPath: String = "",
    @ColumnInfo(defaultValue = "''")
    val mediaKind: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface NoteCommentDao {
    @Query("SELECT * FROM note_comments WHERE noteId = :noteId ORDER BY createdAt ASC, id ASC")
    fun observeByNote(noteId: Long): Flow<List<NoteComment>>

    @Query("SELECT * FROM note_comments ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<NoteComment>>

    @Query("SELECT * FROM note_comments WHERE noteId = :noteId ORDER BY createdAt ASC, id ASC")
    suspend fun getByNote(noteId: Long): List<NoteComment>

    @Query("SELECT * FROM note_comments ORDER BY createdAt ASC, id ASC")
    suspend fun getAllOnce(): List<NoteComment>

    @Insert
    suspend fun insert(comment: NoteComment): Long

    @Query("DELETE FROM note_comments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM note_comments WHERE id = :id")
    suspend fun getById(id: Long): NoteComment?

    @Query("DELETE FROM note_comments WHERE noteId = :noteId")
    suspend fun deleteByNote(noteId: Long)
}

/** Pure grouping used by the Moments and single-note reading views. */
object CommentGroups {
    fun byNote(comments: List<NoteComment>): Map<Long, List<NoteComment>> =
        comments.groupBy { it.noteId }.mapValues { (_, list) -> list.sortedWith(compareBy({ it.createdAt }, { it.id })) }

    fun forNote(comments: List<NoteComment>, noteId: Long): List<NoteComment> =
        byNote(comments)[noteId].orEmpty()
}
