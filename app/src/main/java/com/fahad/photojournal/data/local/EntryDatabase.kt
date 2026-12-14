package com.fahad.photojournal.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * exportSchema = true: كل ترقية تُولّد مخططاً في app/schemas يُراجع ويُقارن،
 * فتصبح الترقية المستقبلية قابلة للتحقق بدل أن تُختبر على بيانات المستخدم.
 */
@Database(entities = [EntryEntity::class, TripEntity::class], version = 2, exportSchema = true)
@TypeConverters(Converters::class)
abstract class EntryDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao
    abstract fun tripDao(): TripDao

    companion object {
        const val NAME = "photojournal.db"

        /**
         * ترقية حقيقية لا مدمّرة: نضيف جدول الرحلات وعمود الانتماء
         * ونحافظ على كل الذكريات الموجودة. (هنا كان fallbackToDestructiveMigration
         * سيمسح بيانات المستخدم عند أول تحديث.)
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trips` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitleEn` TEXT,
                        `intro` TEXT,
                        `coverPhotoPath` TEXT,
                        `startDay` INTEGER NOT NULL,
                        `endDay` INTEGER NOT NULL,
                        `archived` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trips_startDay` ON `trips` (`startDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trips_endDay` ON `trips` (`endDay`)")

                db.execSQL("ALTER TABLE `entries` ADD COLUMN `tripId` INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_tripId` ON `entries` (`tripId`)")
            }
        }
    }
}
