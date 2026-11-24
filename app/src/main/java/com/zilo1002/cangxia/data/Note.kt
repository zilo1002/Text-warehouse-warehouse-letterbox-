package com.zilo1002.cangxia.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One letter in the bucket.
 *
 * createdAt is set once when the letter is first saved and NEVER changes,
 * not even when the letter is edited later — editing must not change the
 * creation time or the sort order (newest first by createdAt).
 */
@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val body: String = "",
    /** "plain" (pure white) or "lace" (white lace-inspired). */
    val envelopeStyle: String = "plain",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
