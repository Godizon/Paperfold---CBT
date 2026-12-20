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
    val alternativeThought: String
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
    val isExample: Boolean = false
)

@Entity(tableName = "activity_tickets")
data class ActivityTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val iconKey: String,                // "walk" | "music" | "friend" | "creative" | "task" | "tea" | "custom"
    val suggestedMinutes: Int? = null,
    val isCustom: Boolean = false,
    val isBuiltIn: Boolean = true,
    val colorToken: String = "terracotta"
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
    val flowerStickerKey: String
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
    val outcome: String = "Calmer"      // "Calmer" | "NeededMoreTime" | "MovedToRecord"
)

@Entity(tableName = "keepsake_notes")
data class KeepsakeNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,               // "CALM_PHRASE" | "SECRET_LOVE_NOTE"
    val triggerTitle: String,
    val body: String,
    val cardStyle: String = "rose",     // "rose" | "sage" | "slate" | "terracotta"
    val isUnlocked: Boolean = false
)
