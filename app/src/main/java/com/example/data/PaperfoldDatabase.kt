package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ThoughtCheckEntity::class,
        ThoughtRecordEntity::class,
        ActivityTicketEntity::class,
        ActivityCompletionEntity::class,
        RegulationSessionEntity::class,
        KeepsakeNoteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PaperfoldDatabase : RoomDatabase() {
    abstract fun thoughtCheckDao(): ThoughtCheckDao
    abstract fun thoughtRecordDao(): ThoughtRecordDao
    abstract fun activityTicketDao(): ActivityTicketDao
    abstract fun activityCompletionDao(): ActivityCompletionDao
    abstract fun regulationSessionDao(): RegulationSessionDao
    abstract fun keepsakeNoteDao(): KeepsakeNoteDao

    companion object {
        @Volatile
        private var INSTANCE: PaperfoldDatabase? = null

        fun getInstance(context: Context): PaperfoldDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PaperfoldDatabase::class.java,
                    "paperfold_keepsake.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
