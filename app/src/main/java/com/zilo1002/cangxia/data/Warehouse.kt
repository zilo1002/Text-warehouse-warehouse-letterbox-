package com.zilo1002.cangxia.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 2.5.1.7 邮仓：用户自建的本子（分组）。只有两级：
 * 一级邮仓的 [parentId] 为 0；二级邮仓的 [parentId] 指向其一级邮仓。
 * 「全部记录」不是邮仓（warehouseId = 0），其下不能建二级仓。
 * 笔记归属只存一层 [Note.warehouseId]（0 / 一级仓 / 二级仓三选一）。
 */
@Entity(tableName = "warehouses", indices = [Index("parentId")])
data class Warehouse(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parentId: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface WarehouseDao {
    @Query("SELECT * FROM warehouses ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<Warehouse>>

    @Query("SELECT * FROM warehouses ORDER BY createdAt ASC, id ASC")
    suspend fun getAllOnce(): List<Warehouse>

    @Query("SELECT * FROM warehouses WHERE id = :id")
    suspend fun getById(id: Long): Warehouse?

    @Insert
    suspend fun insert(warehouse: Warehouse): Long

    @Update
    suspend fun update(warehouse: Warehouse)

    @Query("DELETE FROM warehouses WHERE id = :id")
    suspend fun deleteById(id: Long)
}

/** Pure hierarchy helpers for 邮仓 (unit-tested without Android). */
object WarehouseTree {
    /** Direct children of [parentId] (0 = all first-level warehouses), creation order kept. */
    fun childrenOf(all: List<Warehouse>, parentId: Long): List<Warehouse> =
        all.filter { it.parentId == parentId }

    fun byId(all: List<Warehouse>, id: Long): Warehouse? = all.firstOrNull { it.id == id }

    /** A warehouse may host a second level only when it is itself first-level. */
    fun canHostChild(warehouse: Warehouse?): Boolean = warehouse != null && warehouse.parentId == 0L

    /** Root plus every descendant (with the two-level cap this is root + its children). */
    fun subtreeIds(all: List<Warehouse>, rootId: Long): List<Long> {
        if (rootId <= 0L) return emptyList()
        val out = mutableListOf(rootId)
        val queue = ArrayDeque<Long>().apply { add(rootId) }
        while (queue.isNotEmpty()) {
            val parent = queue.removeFirst()
            for (child in all.filter { it.parentId == parent }) {
                if (child.id !in out) { out += child.id; queue.add(child.id) }
            }
        }
        return out
    }

    /** Notes shown for the selected warehouse: 0 = 全部记录 (everything), else direct members only. */
    fun visibleNotes(notes: List<Note>, selectedWarehouseId: Long): List<Note> =
        if (selectedWarehouseId <= 0L) notes else notes.filter { it.warehouseId == selectedWarehouseId }

    /** Note ids living in the subtree of [rootId] (used by whole-warehouse delete; 0 = none). */
    fun noteIdsInSubtree(notes: List<Note>, all: List<Warehouse>, rootId: Long): List<Long> {
        val ids = subtreeIds(all, rootId).toSet()
        return notes.filter { it.warehouseId in ids }.map { it.id }
    }
}
