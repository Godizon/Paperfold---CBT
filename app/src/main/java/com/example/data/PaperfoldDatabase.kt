package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.music.CachedLyricsDao
import com.example.data.music.CachedLyricsEntity
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ThoughtCheckEntity::class,
        ThoughtRecordEntity::class,
        ActivityTicketEntity::class,
        ActivityCompletionEntity::class,
        RegulationSessionEntity::class,
        KeepsakeNoteEntity::class,
        CycleLogEntity::class,
        DailyComfortLogEntity::class,
        RecentSpunEntity::class,
        CachedLyricsEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class PaperfoldDatabase : RoomDatabase() {
    abstract fun thoughtCheckDao(): ThoughtCheckDao
    abstract fun thoughtRecordDao(): ThoughtRecordDao
    abstract fun activityTicketDao(): ActivityTicketDao
    abstract fun activityCompletionDao(): ActivityCompletionDao
    abstract fun regulationSessionDao(): RegulationSessionDao
    abstract fun keepsakeNoteDao(): KeepsakeNoteDao
    abstract fun cycleLogDao(): CycleLogDao
    abstract fun dailyComfortLogDao(): DailyComfortLogDao
    abstract fun recentSpunDao(): RecentSpunDao
    abstract fun cachedLyricsDao(): CachedLyricsDao

    companion object {
        @Volatile
        private var INSTANCE: PaperfoldDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cycle_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `startEpochDay` INTEGER NOT NULL,
                        `endEpochDay` INTEGER,
                        `isActive` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_comfort_logs` (
                        `epochDay` INTEGER PRIMARY KEY NOT NULL,
                        `flowLevel` TEXT,
                        `comfortTagsCsv` TEXT NOT NULL,
                        `manualSeasonOverride` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE `thought_records` ADD COLUMN `cycleDay` INTEGER")
                db.execSQL("ALTER TABLE `thought_records` ADD COLUMN `cycleSeason` TEXT")
                db.execSQL("ALTER TABLE `regulation_sessions` ADD COLUMN `cycleDay` INTEGER")
                db.execSQL("ALTER TABLE `regulation_sessions` ADD COLUMN `cycleSeason` TEXT")
                db.execSQL("ALTER TABLE `activity_tickets` ADD COLUMN `seasonTagsCsv` TEXT NOT NULL DEFAULT 'ANY'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `thought_checks` ADD COLUMN `cycleDay` INTEGER")
                db.execSQL("ALTER TABLE `thought_checks` ADD COLUMN `cycleSeason` TEXT")
                db.execSQL("ALTER TABLE `activity_completions` ADD COLUMN `cycleDay` INTEGER")
                db.execSQL("ALTER TABLE `activity_completions` ADD COLUMN `cycleSeason` TEXT")
                db.execSQL("ALTER TABLE `keepsake_notes` ADD COLUMN `preferredSeason` TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recent_spun` (
                        `uri` TEXT NOT NULL,
                        `trackId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `artworkUrl` TEXT,
                        `source` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `playedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`uri`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `cached_lyrics` (`trackKey` TEXT NOT NULL, `syncedLrc` TEXT, `plainLyrics` TEXT, `isInstrumental` INTEGER NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`trackKey`))")
            }
        }

        fun getInstance(context: Context): PaperfoldDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PaperfoldDatabase::class.java,
                    "paperfold_keepsake.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
