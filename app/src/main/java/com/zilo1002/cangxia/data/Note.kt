package com.zilo1002.cangxia.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One letter in the bucket.
 *
 * createdAt is set once when the letter is first saved and NEVER changes,
 * not even when the letter is edited later — editing must not change the
 * creation time or the sort order (newest first by createdAt).
 *
 * The @ColumnInfo(defaultValue = ...) annotations mirror the DEFAULTs in
 * MIGRATION_1_2 exactly, so Room's schema check passes for both a fresh
 * install and a database migrated from version 1.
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
    /** Emoji key for the mood, e.g. "happy". Empty means no mood set. */
    @ColumnInfo(defaultValue = "''")
    val mood: String = "",
    /** Tag texts joined with commas, without a leading '#'. */
    @ColumnInfo(defaultValue = "''")
    val tags: String = "",
    /** Background key, e.g. "paper". */
    @ColumnInfo(defaultValue = "'paper'")
    val backgroundKey: String = "paper",
    /** "default" | "bold" | "serif" | "monospace". */
    @ColumnInfo(defaultValue = "'default'")
    val fontFamily: String = "default",
    @ColumnInfo(defaultValue = "18.0")
    val fontSizeSp: Float = 18f,
    /**
     * Hex ink colour of the body text. Defaults to Ink #1F1E1D.
     * Terracotta #D97757 is NEVER body text (only 2.99:1 on paper).
     */
    @ColumnInfo(defaultValue = "'#1F1E1D'")
    val fontColorHex: String = "#1F1E1D",
    /** "left" | "center" | "right". */
    @ColumnInfo(defaultValue = "'left'")
    val textAlign: String = "left",
    /** "none" | "bi" (bi-fold) | "tri" (tri-fold). */
    @ColumnInfo(defaultValue = "'none'")
    val fold: String = "none",
    /** Paper size key for folded sheets: a4, a5, or letter. */
    @ColumnInfo(defaultValue = "'a4'")
    val foldPaperSize: String = "a4",
    @ColumnInfo(defaultValue = "'#FFFFFF'")
    val envelopeColorHex: String = "#FFFFFF",
    @ColumnInfo(defaultValue = "''")
    val envelopeBackgroundPath: String = "",
    @ColumnInfo(defaultValue = "0.5")
    val envelopeCropX: Float = 0.5f,
    @ColumnInfo(defaultValue = "0.5")
    val envelopeCropY: Float = 0.5f,
    @ColumnInfo(defaultValue = "'none'")
    val envelopePatternKey: String = "none",
    /** 1.8.0 回收站: when the letter was moved to the trash (ms); 0 = not in the trash. */
    @ColumnInfo(defaultValue = "0")
    val deletedAt: Long = 0,
    /** 1.8.6 段落格式: 首行缩进 / 段落背景 / 字体高亮, see [ParaStyle]; "" = none. */
    @ColumnInfo(defaultValue = "''")
    val paraStyle: String = "",
    /** 1.8.6 置顶: when the letter was pinned from the reader (ms); 0 = not pinned. Pinned letters list first. */
    @ColumnInfo(defaultValue = "0")
    val pinnedAt: Long = 0,
    /** 1.8.9 贴纸层: stickers floating over the letter, see [StickerLayer]; "" = none. */
    @ColumnInfo(defaultValue = "''")
    val stickers: String = "",
    /** 2.2.0 模板市集: the template the letter is laid out with (e.g. "09"); "" = a plain letter. */
    @ColumnInfo(defaultValue = "''")
    val templateId: String = "",
    /** 2.2.9 笔记连线密码: this letter's own pattern lock as a salted hash (see [NoteLock]); "" = not locked. */
    @ColumnInfo(defaultValue = "''")
    val lockHash: String = "",
    /** 2.5.1.1 照片定位: the place of the first located photo the writer chose to keep (0/0 + blank = none). */
    @ColumnInfo(defaultValue = "0")
    val locationLat: Double = 0.0,
    @ColumnInfo(defaultValue = "0")
    val locationLng: Double = 0.0,
    @ColumnInfo(defaultValue = "''")
    val locationName: String = "",
    /** 2.5.1.1 笔记天气缓存: Chinese weather word for the note date/place ("" = none), high temp in °C. */
    @ColumnInfo(defaultValue = "''")
    val weatherText: String = "",
    @ColumnInfo(defaultValue = "0")
    val weatherTempC: Double = 0.0,
    /** 2.5.1.7 邮仓：所属邮仓 id（0 = 全部记录，不属于任何仓）；二级邮仓的笔记同样直接存其仓 id。 */
    @ColumnInfo(defaultValue = "0")
    val warehouseId: Long = 0,
    /** Hidden quick gesture: 0..5 importance dots, 0 clears. */
    @ColumnInfo(defaultValue = "0")
    val importance: Int = 0,
)
