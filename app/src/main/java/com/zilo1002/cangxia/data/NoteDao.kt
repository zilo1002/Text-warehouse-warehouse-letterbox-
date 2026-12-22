package com.zilo1002.cangxia.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    /** Newest first by creation time. Editing never changes createdAt. */
    @Query("SELECT * FROM notes WHERE deletedAt = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Note>>

    /** 回收站: letters in the trash, most recently deleted first. */
    @Query("SELECT * FROM notes WHERE deletedAt > 0 ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<Note>>

    /** 1.8.6 置顶: does not touch updatedAt (pinning is not an edit). */
    @Query("UPDATE notes SET pinnedAt = :pinnedAt WHERE id = :id")
    suspend fun setPinnedAt(id: Long, pinnedAt: Long): Int

    /** 2.5.1.7 邮仓归属: moving a letter between warehouses is not an edit (updatedAt kept). */
    @Query("UPDATE notes SET warehouseId = :warehouseId WHERE id = :id")
    suspend fun setWarehouse(id: Long, warehouseId: Long): Int

    /** 2.2.9 笔记连线密码: set / change / remove a letter's own lock ("" = none); not an edit (updatedAt kept). */
    @Query("UPDATE notes SET lockHash = :hash WHERE id = :id")
    suspend fun setLockHash(id: Long, hash: String): Int

    @Query("UPDATE notes SET importance = :importance WHERE id = :id")
    suspend fun setImportance(id: Long, importance: Int): Int

    @Query("UPDATE notes SET tags = :tags, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setTags(id: Long, tags: String, updatedAt: Long): Int

    /** 2.5.1.1 笔记天气缓存补写 (保存后的异步天气查询落盘, 不动 updatedAt). */
    @Query("UPDATE notes SET weatherText = :text, weatherTempC = :tempC WHERE id = :id")
    suspend fun setWeather(id: Long, text: String, tempC: Double): Int

    /** 2.0.0: ticking a ☐ / ○ in the reader swaps one character of the body. */
    @Query("UPDATE notes SET body = :body WHERE id = :id")
    suspend fun setBody(id: Long, body: String): Int

    @Query("SELECT * FROM notes WHERE deletedAt > 0")
    suspend fun getTrashOnce(): List<Note>

    @Query("UPDATE notes SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun setDeletedAt(id: Long, deletedAt: Long): Int

    /** Letters that are not in the trash (what backups export). */
    @Query("SELECT * FROM notes WHERE deletedAt = 0 ORDER BY createdAt DESC")
    suspend fun getLiveOnce(): List<Note>

    @Query("SELECT * FROM notes WHERE deletedAt = 0 AND createdAt >= :startMs AND createdAt < :endMs ORDER BY createdAt DESC")
    fun observeOnDay(startMs: Long, endMs: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): Note?

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<Note>

    @Query("SELECT COUNT(*) FROM notes WHERE deletedAt = 0")
    suspend fun count(): Int

    @Query("SELECT DISTINCT date(createdAt / 1000, 'unixepoch', 'localtime') FROM notes WHERE deletedAt = 0")
    suspend fun getDaysWithNotes(): List<String>

    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)
}
