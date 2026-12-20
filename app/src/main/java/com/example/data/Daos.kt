package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ThoughtCheckDao {
    @Query("SELECT * FROM thought_checks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ThoughtCheckEntity>>

    @Query("SELECT * FROM thought_checks ORDER BY createdAt DESC")
    suspend fun getAllSnapshot(): List<ThoughtCheckEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ThoughtCheckEntity): Long

    @Query("DELETE FROM thought_checks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM thought_checks")
    suspend fun clearAll()
}

@Dao
interface ThoughtRecordDao {
    @Query("SELECT * FROM thought_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ThoughtRecordEntity>>

    @Query("SELECT * FROM thought_records ORDER BY createdAt DESC")
    suspend fun getAllSnapshot(): List<ThoughtRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ThoughtRecordEntity): Long

    @Query("DELETE FROM thought_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM thought_records")
    suspend fun clearAll()
}

@Dao
interface ActivityTicketDao {
    @Query("SELECT * FROM activity_tickets ORDER BY isBuiltIn DESC, id ASC")
    fun observeAll(): Flow<List<ActivityTicketEntity>>

    @Query("SELECT * FROM activity_tickets ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<ActivityTicketEntity>

    @Query("SELECT COUNT(*) FROM activity_tickets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ActivityTicketEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ActivityTicketEntity>)

    @Query("DELETE FROM activity_tickets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ActivityCompletionDao {
    @Query("SELECT * FROM activity_completions ORDER BY completedAt DESC")
    fun observeAll(): Flow<List<ActivityCompletionEntity>>

    @Query("SELECT * FROM activity_completions ORDER BY completedAt DESC")
    suspend fun getAllSnapshot(): List<ActivityCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ActivityCompletionEntity): Long

    @Query("DELETE FROM activity_completions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM activity_completions")
    suspend fun clearAll()
}

@Dao
interface RegulationSessionDao {
    @Query("SELECT * FROM regulation_sessions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RegulationSessionEntity>>

    @Query("SELECT * FROM regulation_sessions ORDER BY createdAt DESC")
    suspend fun getAllSnapshot(): List<RegulationSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RegulationSessionEntity): Long

    @Query("DELETE FROM regulation_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM regulation_sessions")
    suspend fun clearAll()
}

@Dao
interface KeepsakeNoteDao {
    @Query("SELECT * FROM keepsake_notes WHERE category = :category ORDER BY id ASC")
    fun observeByCategory(category: String): Flow<List<KeepsakeNoteEntity>>

    @Query("SELECT * FROM keepsake_notes ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<KeepsakeNoteEntity>

    @Query("SELECT COUNT(*) FROM keepsake_notes WHERE category = :category")
    suspend fun countByCategory(category: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: KeepsakeNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<KeepsakeNoteEntity>)

    @Update
    suspend fun update(entity: KeepsakeNoteEntity)

    @Query("DELETE FROM keepsake_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
