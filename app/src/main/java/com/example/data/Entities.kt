package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "thought_checks")
data class ThoughtCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val situation: String,
    val automaticThought: String,
    val assumingWithoutEvidence: String, // "Yes" | "Maybe" | "Unsure" | "No"
    val assumptionNote: String? = null,
    val necessarilyTrue: String, // "Yes" | "Maybe" | "Unsure" | "No"
    val necessarilyTrueNote: String? = null,
    val alternativeThought: String,
    val cycleDay: Int? = null,
    val cycleSeason: String? = null
)

@Entity(tableName = "thought_records")
data class ThoughtRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val situation: String,
    val emotion: String,
    val initialIntensity: Int,          // 1..10
    val automaticThought: String,
    val evidenceForJson: String,        // JSON array of short bullet slips
    val evidenceAgainstJson: String,    // JSON array of short bullet slips
    val balancedThought: String,
    val newIntensity: Int,              // 1..10
    val isExample: Boolean = false,
    val cycleDay: Int? = null,
    val cycleSeason: String? = null
)

@Entity(tableName = "activity_tickets")
data class ActivityTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val iconKey: String,                // "walk" | "music" | "friend" | "creative" | "task" | "tea" | "custom"
    val suggestedMinutes: Int? = null,
    val isCustom: Boolean = false,
    val isBuiltIn: Boolean = true,
    val colorToken: String = "terracotta",
    val seasonTagsCsv: String = "ANY"
)

@Entity(tableName = "activity_completions")
data class ActivityCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketId: Long,
    val ticketTitle: String,
    val completedAt: Long,
    val specificTaskNote: String? = null,
    val moodBefore: String? = null,     // "Low" | "Meh" | "Okay"
    val moodAfter: String? = null,      // "Lighter" | "Same" | "Glad I tried"
    val flowerStickerKey: String,
    val cycleDay: Int? = null,
    val cycleSeason: String? = null
)

@Entity(tableName = "regulation_sessions")
data class RegulationSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val emotionTag: String? = null,
    val breathCyclesCompleted: Int = 0,
    val phraseUsed: String? = null,
    val parkedDecisionNote: String? = null,
    val parkedUntilAt: Long? = null,
    val outcome: String = "Calmer",     // "Calmer" | "NeededMoreTime" | "MovedToRecord"
    val cycleDay: Int? = null,
    val cycleSeason: String? = null
)

@Entity(tableName = "keepsake_notes")
data class KeepsakeNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,               // "CALM_PHRASE" | "SECRET_LOVE_NOTE"
    val triggerTitle: String,
    val body: String,
    val cardStyle: String = "rose",     // "rose" | "sage" | "slate" | "terracotta"
    val isUnlocked: Boolean = false,
    val preferredSeason: String? = null // Optional CycleSeason.name for warm desk whisper
)

@Entity(tableName = "cycle_logs")
data class CycleLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startEpochDay: Long,
    val endEpochDay: Long? = null,
    val isActive: Boolean = true
)

@Entity(tableName = "daily_comfort_logs")
data class DailyComfortLogEntity(
    @PrimaryKey val epochDay: Long,
    val flowLevel: String? = null,          // "LIGHT" | "MEDIUM" | "HEAVY" | "SPOTTING"
    val comfortTagsCsv: String = "",
    val manualSeasonOverride: String? = null // CycleSeason.name
)

@Entity(tableName = "recent_spun")
data class RecentSpunEntity(
    @PrimaryKey val uri: String,
    val trackId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String? = null,
    val source: String = "SPOTIFY",
    val durationMs: Long = 0L,
    val playedAtMs: Long
)
