package com.example.asanquran.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.asanquran.domain.dao.BookmarkDao
import com.example.asanquran.domain.dao.DownloadedSurahDao
import com.example.asanquran.domain.dao.ReadingDayDao
import com.example.asanquran.domain.dao.RecentSurahDao
import com.example.asanquran.domain.model.BookmarkEntity
import com.example.asanquran.domain.model.DownloadedSurahEntity
import com.example.asanquran.domain.model.ReadingDayEntity
import com.example.asanquran.domain.model.RecentSurahEntity

@Database(
    entities = [
        RecentSurahEntity::class,
        BookmarkEntity::class,
        ReadingDayEntity::class,
        DownloadedSurahEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recentSurahDao(): RecentSurahDao

    abstract fun bookmarkDao(): BookmarkDao

    abstract fun readingDayDao(): ReadingDayDao

    abstract fun downloadedSurahDao(): DownloadedSurahDao

    companion object {
        /**
         * Adds `reading_day`. Purely additive — no existing table is touched, so bookmarks
         * and notes survive the upgrade.
         *
         * This replaces `fallbackToDestructiveMigration()`, which would have wiped the
         * user's saved work on any version bump.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reading_day` (
                        `date` TEXT NOT NULL,
                        `seconds` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent(),
                )
            }
        }

        /**
         * Drops the tables of features the app no longer has: notes, and the `ayahs` /
         * `surahs` / `juz` cache that predates reading the Quran straight from the bundled
         * assets.
         *
         * `ayahs` goes first — it carries the foreign key onto `surahs`, and SQLite will
         * refuse to drop a parent while a child still references it.
         *
         * This one DOES destroy data: any notes the user saved are gone after it runs.
         * That is the point of the migration, not an accident.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `ayahs`")
                db.execSQL("DROP TABLE IF EXISTS `surahs`")
                db.execSQL("DROP TABLE IF EXISTS `juz`")
                db.execSQL("DROP TABLE IF EXISTS `notes`")
            }
        }

        /**
         * Adds `downloaded_surah` for the offline-audio downloader. Purely additive.
         *
         * Any mp3 files already sitting in `filesDir/quran_audio` predate this table and
         * are therefore unrecorded. That is deliberate and harmless: playback still finds
         * them on disk, and re-downloading a surah simply rewrites files that already
         * match. Inventing rows for files this app never wrote would be the riskier guess.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `downloaded_surah` (
                        `surahId` INTEGER NOT NULL,
                        `reciterKey` TEXT NOT NULL,
                        `ayahCount` INTEGER NOT NULL,
                        `bytes` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`surahId`, `reciterKey`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATIONS = arrayOf(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
    }
}
