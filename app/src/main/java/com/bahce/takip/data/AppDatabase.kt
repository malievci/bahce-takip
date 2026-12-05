package com.bahce.takip.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Tree::class, TreePhoto::class, MaintenanceRecord::class, ReminderLog::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun treeDao(): TreeDao

    companion object {
        /** v0.2.0: fotoğrafa tarih kaynağı (EXIF veya MANUAL) eklendi. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tree_photos ADD COLUMN dateSource TEXT NOT NULL DEFAULT 'MANUAL'"
                )
            }
        }

        /** v0.3.0: bakım kayıtları tablosu eklendi. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `maintenance_records` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`treeId` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`productName` TEXT, " +
                        "`dose` TEXT, " +
                        "`date` TEXT NOT NULL, " +
                        "`nextDueDate` TEXT, " +
                        "`note` TEXT, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`treeId`) REFERENCES `trees`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_maintenance_records_treeId` " +
                        "ON `maintenance_records` (`treeId`)"
                )
            }
        }

        /** v0.4.0: gönderilen hatırlatıcıların kaydı (aynı bildirim iki kez gelmesin). */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminder_log` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`recordId` INTEGER NOT NULL, " +
                        "`kind` TEXT NOT NULL, " +
                        "`sentAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`recordId`) REFERENCES `maintenance_records`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_reminder_log_recordId_kind` " +
                        "ON `reminder_log` (`recordId`, `kind`)"
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "bahce.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
