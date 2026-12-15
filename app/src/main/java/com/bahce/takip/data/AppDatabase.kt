package com.bahce.takip.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Tree::class,
        TreePhoto::class,
        MaintenanceRecord::class,
        ReminderLog::class,
        Species::class,
        SpeciesTask::class,
        PlantNote::class,
        GardenCell::class,
        GeneralNote::class
    ],
    version = 9,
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

        /**
         * v0.5.0: türler ve tür bakım şablonları. Ağaçlardaki mevcut yazılı türler
         * otomatik olarak tür listesine taşınır, hiçbir veri kaybolmaz.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `species` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`latinName` TEXT, " +
                        "`notes` TEXT, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `species_tasks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`speciesId` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`intervalValue` INTEGER NOT NULL, " +
                        "`intervalUnit` TEXT NOT NULL, " +
                        "`productName` TEXT, " +
                        "`dose` TEXT, " +
                        "FOREIGN KEY(`speciesId`) REFERENCES `species`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_species_tasks_speciesId` " +
                        "ON `species_tasks` (`speciesId`)"
                )
                db.execSQL("ALTER TABLE `trees` ADD COLUMN `speciesId` INTEGER")
                db.execSQL(
                    "INSERT INTO species (name, latinName, notes, createdAt) " +
                        "SELECT MIN(TRIM(type)), NULL, NULL, " +
                        "CAST(strftime('%s','now') AS INTEGER) * 1000 " +
                        "FROM trees WHERE TRIM(type) <> '' GROUP BY LOWER(TRIM(type))"
                )
                db.execSQL(
                    "UPDATE trees SET speciesId = " +
                        "(SELECT s.id FROM species s WHERE LOWER(s.name) = LOWER(TRIM(trees.type))) " +
                        "WHERE TRIM(type) <> ''"
                )
            }
        }

        /** v0.7.0: bitkiye serbest metin konum alanı eklendi. Mevcut veriler korunur. */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `trees` ADD COLUMN `location` TEXT")
            }
        }

        /** v0.11.0: bitki kategorisi (varsayılan Ağaç) ve bitki notları tablosu. Mevcut veriler korunur. */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `trees` ADD COLUMN `category` TEXT NOT NULL DEFAULT 'AGAC'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `plant_notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`treeId` INTEGER NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`treeId`) REFERENCES `trees`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_plant_notes_treeId` ON `plant_notes` (`treeId`)")
            }
        }

        /** v0.12.0: bahçe oyunu ızgarası. Mevcut veriler korunur. */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `garden_cells` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`gridX` INTEGER NOT NULL, " +
                        "`gridY` INTEGER NOT NULL, " +
                        "`treeId` INTEGER, " +
                        "`extraName` TEXT, " +
                        "`extraSpecies` TEXT, " +
                        "FOREIGN KEY(`treeId`) REFERENCES `trees`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_garden_cells_gridX_gridY` " +
                        "ON `garden_cells` (`gridX`, `gridY`)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_garden_cells_treeId` ON `garden_cells` (`treeId`)")
            }
        }

        /** v0.15.0: genel notlar ve planlar tablosu. Mevcut veriler korunur. */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `general_notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`kind` TEXT NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "`photoPath` TEXT, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "bahce.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                .build()
    }
}
