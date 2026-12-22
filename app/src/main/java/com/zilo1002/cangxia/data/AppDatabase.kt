package com.zilo1002.cangxia.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 1 -> 2: the milestone-2 letter fields land on [Note], and the
 * [Attachment] table is created. Every new column has a DEFAULT, so
 * existing letters migrate with their data intact — no destructive fallback.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN mood TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE notes ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE notes ADD COLUMN backgroundKey TEXT NOT NULL DEFAULT 'paper'")
        db.execSQL("ALTER TABLE notes ADD COLUMN fontFamily TEXT NOT NULL DEFAULT 'default'")
        db.execSQL("ALTER TABLE notes ADD COLUMN fontSizeSp REAL NOT NULL DEFAULT 18.0")
        db.execSQL("ALTER TABLE notes ADD COLUMN fontColorHex TEXT NOT NULL DEFAULT '#1F1E1D'")
        db.execSQL("ALTER TABLE notes ADD COLUMN textAlign TEXT NOT NULL DEFAULT 'left'")
        db.execSQL("ALTER TABLE notes ADD COLUMN fold TEXT NOT NULL DEFAULT 'none'")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `attachments` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`noteId` INTEGER NOT NULL, " +
                "`kind` TEXT NOT NULL, " +
                "`path` TEXT NOT NULL, " +
                "`extra` TEXT NOT NULL DEFAULT '', " +
                "`position` INTEGER NOT NULL DEFAULT 0, " +
                "`createdAt` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_attachments_noteId` " +
                "ON `attachments` (`noteId`)",
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE drafts ADD COLUMN richJson TEXT NOT NULL DEFAULT '{}'" )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN envelopeColorHex TEXT NOT NULL DEFAULT '#FFFFFF'")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN envelopeBackgroundPath TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN envelopeCropX REAL NOT NULL DEFAULT 0.5")
        db.execSQL("ALTER TABLE notes ADD COLUMN envelopeCropY REAL NOT NULL DEFAULT 0.5")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN foldPaperSize TEXT NOT NULL DEFAULT 'a4'")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN envelopePatternKey TEXT NOT NULL DEFAULT 'none'")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `note_revisions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `noteId` INTEGER NOT NULL, `savedAt` INTEGER NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `snapshotJson` TEXT NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_revisions_noteId` ON `note_revisions` (`noteId`)")
    }
}

/** 1.8.0 回收站: deleted letters stay in the trash for 30 days before they are removed for good. */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN deletedAt INTEGER NOT NULL DEFAULT 0")
    }
}

/** 1.8.6: 段落格式 (indent / paragraph background / highlight) and 置顶. */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN paraStyle TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE notes ADD COLUMN pinnedAt INTEGER NOT NULL DEFAULT 0")
    }
}

/** 1.8.9: 贴纸层 (stickers that float over the letter). */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN stickers TEXT NOT NULL DEFAULT ''")
    }
}

/** 2.2.0: 模板市集 (the template a letter is laid out with; "" for every existing letter). */
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN templateId TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * 2.2.9: 笔记连线密码 (each letter's own pattern lock, "" for every existing letter); the removed papers 方格纸 and
 * 田字格纸 become 横线 (the letters keep everything else).
 */
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN lockHash TEXT NOT NULL DEFAULT ''")
        db.execSQL("UPDATE notes SET backgroundKey = 'lined' WHERE backgroundKey IN ('gridPaper', 'tianzige')")
    }
}

/** 2.5.2.6: discreet importance marker for ordinary notes. */
val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) { db.execSQL("ALTER TABLE notes ADD COLUMN importance INTEGER NOT NULL DEFAULT 0") }
}

/**
 * Every migration, in order. Room must never fall back to a destructive migration:
 * a missing step should crash loudly in testing rather than silently wipe letters.
 * MigrationChainTest builds a version-1 database by hand and runs this whole chain.
 */
/** 2.5.1.1 照片定位: each letter may carry the place of a photo kept with it (0/0 + "" = no place). */
val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN locationLat REAL NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE notes ADD COLUMN locationLng REAL NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE notes ADD COLUMN locationName TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE notes ADD COLUMN weatherText TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE notes ADD COLUMN weatherTempC REAL NOT NULL DEFAULT 0")
    }
}

/** 2.5.1.7: 邮仓（两级）+ 笔记归属 + 碎碎念评论。全部带默认值，老数据原样保留。 */
val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN warehouseId INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE TABLE IF NOT EXISTS `warehouses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `parentId` INTEGER NOT NULL DEFAULT 0, `createdAt` INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_warehouses_parentId` ON `warehouses` (`parentId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `note_comments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `noteId` INTEGER NOT NULL, `text` TEXT NOT NULL DEFAULT '', `mediaPath` TEXT NOT NULL DEFAULT '', `mediaKind` TEXT NOT NULL DEFAULT '', `createdAt` INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_comments_noteId` ON `note_comments` (`noteId`)")
    }
}

val ALL_MIGRATIONS: Array<Migration> = arrayOf(
    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5,
    MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
    MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13,
    MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17,
)

/**
 * The schema JSON for each version is exported to app/schemas (see room.schemaLocation
 * in app/build.gradle.kts) so future migrations can be checked against it.
 */
@Database(
    entities = [Note::class, Draft::class, Attachment::class, NoteRevision::class, Warehouse::class, NoteComment::class],
    version = 17,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun draftDao(): DraftDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun noteRevisionDao(): NoteRevisionDao
    abstract fun warehouseDao(): WarehouseDao
    abstract fun noteCommentDao(): NoteCommentDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cangxia.db",
                ).addMigrations(*ALL_MIGRATIONS).build().also { instance = it }
            }
        }
    }
}
