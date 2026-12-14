package com.zilo1002.cangxia.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/**
 * A locally auto-saved draft of a letter being written.
 * Key is "new:<session>" for a letter that has never been saved (one key per 新建, so a new letter never
 * picks up text from an earlier one; 1.5.x used the single key "new"), or "note:<id>"
 * while editing an existing letter. Drafts live only on this device and
 * are deleted as soon as the letter is saved.
 */
@Entity(tableName = "drafts")
data class Draft(
    @PrimaryKey val key: String,
    val title: String = "",
    val body: String = "",
    val envelopeStyle: String = "plain",
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'{}'")
    val richJson: String = "{}",
)

@Dao
interface DraftDao {
    @Query("SELECT * FROM drafts")
    suspend fun getAll(): List<Draft>

    @Query("SELECT * FROM drafts WHERE `key` = :key")
    suspend fun getByKey(key: String): Draft?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(draft: Draft)

    @Query("DELETE FROM drafts WHERE `key` = :key")
    suspend fun deleteByKey(key: String)

    /**
     * Drops leftover drafts of earlier, abandoned 新建 sessions (and 1.5.x's shared "new" draft),
     * keeping [keep]. Drafts of existing notes ("note:<id>") are never touched.
     */
    @Query("DELETE FROM drafts WHERE (`key` = 'new' OR `key` LIKE 'new:%') AND `key` != :keep")
    suspend fun deleteStaleNewDrafts(keep: String)
}
