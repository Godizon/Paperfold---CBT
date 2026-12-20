package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

object PaperfoldDefaults {
    const val CATEGORY_CALM_PHRASE = "CALM_PHRASE"
    const val CATEGORY_SECRET_LOVE_NOTE = "SECRET_LOVE_NOTE"

    val builtInTickets = listOf(
        ActivityTicketEntity(
            title = "Take a 15-minute walk",
            iconKey = "walk",
            suggestedMinutes = 15,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "sage"
        ),
        ActivityTicketEntity(
            title = "Listen to enjoyable music",
            iconKey = "music",
            suggestedMinutes = null,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "slate"
        ),
        ActivityTicketEntity(
            title = "Meet a friend",
            iconKey = "friend",
            suggestedMinutes = null,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "terracotta"
        ),
        ActivityTicketEntity(
            title = "Do something creative",
            iconKey = "creative",
            suggestedMinutes = null,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "rose"
        ),
        ActivityTicketEntity(
            title = "Complete one small achievable task",
            iconKey = "task",
            suggestedMinutes = null,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "brass"
        )
    )

    val builtInCalmPhrases = listOf(
        KeepsakeNoteEntity(
            category = CATEGORY_CALM_PHRASE,
            triggerTitle = "Primary pause note",
            body = "I'm feeling unusually overwhelmed right now. I need some time before discussing this.",
            cardStyle = "rose",
            isUnlocked = true
        ),
        KeepsakeNoteEntity(
            category = CATEGORY_CALM_PHRASE,
            triggerTitle = "Gentle delay",
            body = "I care about sorting this out with you, and I want to come back when I feel calmer.",
            cardStyle = "sage",
            isUnlocked = true
        ),
        KeepsakeNoteEntity(
            category = CATEGORY_CALM_PHRASE,
            triggerTitle = "Quiet space",
            body = "My mind is a bit loud right now. Could we pause for ten minutes and revisit this gently?",
            cardStyle = "slate",
            isUnlocked = true
        )
    )

    val builtInSecretNotes = listOf(
        KeepsakeNoteEntity(
            category = CATEGORY_SECRET_LOVE_NOTE,
            triggerTitle = "Open when you miss me",
            body = "Close your eyes for three quiet seconds and imagine a warm hug waiting right on the other side of today. Distance or busy hours never change how deeply you're loved. I'm always cheering for you.",
            cardStyle = "rose",
            isUnlocked = false
        ),
        KeepsakeNoteEntity(
            category = CATEGORY_SECRET_LOVE_NOTE,
            triggerTitle = "Open on a tough PMS day",
            body = "Nothing is broken, and you don't have to carry the whole world today. If all you manage is drinking water, resting, or wrapping yourself in a blanket, that is genuinely enough. Be extraordinarily gentle with yourself.",
            cardStyle = "terracotta",
            isUnlocked = false
        ),
        KeepsakeNoteEntity(
            category = CATEGORY_SECRET_LOVE_NOTE,
            triggerTitle = "Open when we just disagreed",
            body = "A hard moment is just one weather cloud passing through—never the whole sky. Even when we see things differently for a minute, we're still on the exact same team. Take all the quiet time you need.",
            cardStyle = "slate",
            isUnlocked = false
        ),
        KeepsakeNoteEntity(
            category = CATEGORY_SECRET_LOVE_NOTE,
            triggerTitle = "Things I admire about you",
            body = "The kindness you offer without keeping score, the way your laugh softens an entire room, how thoughtfully you notice tiny details, and the quiet courage you show even on tired days. Thank you for being you.",
            cardStyle = "sage",
            isUnlocked = false
        )
    )
}

fun List<String>.toJsonArrayString(): String {
    val array = JSONArray()
    forEach { if (it.isNotBlank()) array.put(it.trim()) }
    return array.toString()
}

fun String.fromJsonArrayString(): List<String> {
    if (isBlank()) return emptyList()
    return try {
        val array = JSONArray(this)
        buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

class PaperfoldRepository(private val db: PaperfoldDatabase) {
    val thoughtChecks: Flow<List<ThoughtCheckEntity>> = db.thoughtCheckDao().observeAll()
    val thoughtRecords: Flow<List<ThoughtRecordEntity>> = db.thoughtRecordDao().observeAll()
    val activityTickets: Flow<List<ActivityTicketEntity>> = db.activityTicketDao().observeAll()
    val activityCompletions: Flow<List<ActivityCompletionEntity>> = db.activityCompletionDao().observeAll()
    val regulationSessions: Flow<List<RegulationSessionEntity>> = db.regulationSessionDao().observeAll()
    val calmPhrases: Flow<List<KeepsakeNoteEntity>> =
        db.keepsakeNoteDao().observeByCategory(PaperfoldDefaults.CATEGORY_CALM_PHRASE)
    val secretNotes: Flow<List<KeepsakeNoteEntity>> =
        db.keepsakeNoteDao().observeByCategory(PaperfoldDefaults.CATEGORY_SECRET_LOVE_NOTE)

    suspend fun ensureSeeded() {
        if (db.activityTicketDao().count() == 0) {
            db.activityTicketDao().insertAll(PaperfoldDefaults.builtInTickets)
        }
        if (db.keepsakeNoteDao().countByCategory(PaperfoldDefaults.CATEGORY_CALM_PHRASE) == 0) {
            db.keepsakeNoteDao().insertAll(PaperfoldDefaults.builtInCalmPhrases)
        }
        if (db.keepsakeNoteDao().countByCategory(PaperfoldDefaults.CATEGORY_SECRET_LOVE_NOTE) == 0) {
            db.keepsakeNoteDao().insertAll(PaperfoldDefaults.builtInSecretNotes)
        }
    }

    suspend fun saveThoughtCheck(entity: ThoughtCheckEntity): Long =
        db.thoughtCheckDao().insert(entity)

    suspend fun deleteThoughtCheck(id: Long) = db.thoughtCheckDao().deleteById(id)

    suspend fun saveThoughtRecord(entity: ThoughtRecordEntity): Long =
        db.thoughtRecordDao().insert(entity)

    suspend fun deleteThoughtRecord(id: Long) = db.thoughtRecordDao().deleteById(id)

    suspend fun addCustomTicket(title: String, suggestedMinutes: Int?, colorToken: String = "terracotta") {
        db.activityTicketDao().insert(
            ActivityTicketEntity(
                title = title.trim(),
                iconKey = "custom",
                suggestedMinutes = suggestedMinutes,
                isCustom = true,
                isBuiltIn = false,
                colorToken = colorToken
            )
        )
    }

    suspend fun deleteTicket(id: Long) = db.activityTicketDao().deleteById(id)

    suspend fun saveActivityCompletion(entity: ActivityCompletionEntity): Long =
        db.activityCompletionDao().insert(entity)

    suspend fun deleteActivityCompletion(id: Long) = db.activityCompletionDao().deleteById(id)

    suspend fun saveRegulationSession(entity: RegulationSessionEntity): Long =
        db.regulationSessionDao().insert(entity)

    suspend fun deleteRegulationSession(id: Long) = db.regulationSessionDao().deleteById(id)

    suspend fun addCalmPhrase(title: String, body: String) {
        db.keepsakeNoteDao().insert(
            KeepsakeNoteEntity(
                category = PaperfoldDefaults.CATEGORY_CALM_PHRASE,
                triggerTitle = title.trim().ifBlank { "Personal note" },
                body = body.trim(),
                cardStyle = "rose",
                isUnlocked = true
            )
        )
    }

    suspend fun deleteKeepsakeNote(id: Long) = db.keepsakeNoteDao().deleteById(id)

    suspend fun markSecretNoteUnlocked(note: KeepsakeNoteEntity) {
        if (!note.isUnlocked) {
            db.keepsakeNoteDao().update(note.copy(isUnlocked = true))
        }
    }

    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "Paperfold")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val checksArr = JSONArray()
        db.thoughtCheckDao().getAllSnapshot().forEach {
            checksArr.put(JSONObject().apply {
                put("createdAt", it.createdAt)
                put("situation", it.situation)
                put("automaticThought", it.automaticThought)
                put("assumingWithoutEvidence", it.assumingWithoutEvidence)
                put("assumptionNote", it.assumptionNote ?: "")
                put("necessarilyTrue", it.necessarilyTrue)
                put("necessarilyTrueNote", it.necessarilyTrueNote ?: "")
                put("alternativeThought", it.alternativeThought)
            })
        }
        root.put("thoughtChecks", checksArr)

        val recordsArr = JSONArray()
        db.thoughtRecordDao().getAllSnapshot().forEach {
            recordsArr.put(JSONObject().apply {
                put("createdAt", it.createdAt)
                put("situation", it.situation)
                put("emotion", it.emotion)
                put("initialIntensity", it.initialIntensity)
                put("automaticThought", it.automaticThought)
                put("evidenceForJson", it.evidenceForJson)
                put("evidenceAgainstJson", it.evidenceAgainstJson)
                put("balancedThought", it.balancedThought)
                put("newIntensity", it.newIntensity)
            })
        }
        root.put("thoughtRecords", recordsArr)

        val completionsArr = JSONArray()
        db.activityCompletionDao().getAllSnapshot().forEach {
            completionsArr.put(JSONObject().apply {
                put("ticketId", it.ticketId)
                put("ticketTitle", it.ticketTitle)
                put("completedAt", it.completedAt)
                put("specificTaskNote", it.specificTaskNote ?: "")
                put("moodBefore", it.moodBefore ?: "")
                put("moodAfter", it.moodAfter ?: "")
                put("flowerStickerKey", it.flowerStickerKey)
            })
        }
        root.put("activityCompletions", completionsArr)

        val sessionsArr = JSONArray()
        db.regulationSessionDao().getAllSnapshot().forEach {
            sessionsArr.put(JSONObject().apply {
                put("createdAt", it.createdAt)
                put("emotionTag", it.emotionTag ?: "")
                put("breathCyclesCompleted", it.breathCyclesCompleted)
                put("phraseUsed", it.phraseUsed ?: "")
                put("parkedDecisionNote", it.parkedDecisionNote ?: "")
                put("parkedUntilAt", it.parkedUntilAt ?: 0L)
                put("outcome", it.outcome)
            })
        }
        root.put("regulationSessions", sessionsArr)

        val customTicketsArr = JSONArray()
        db.activityTicketDao().getAllSnapshot().filter { it.isCustom }.forEach {
            customTicketsArr.put(JSONObject().apply {
                put("title", it.title)
                put("suggestedMinutes", it.suggestedMinutes ?: -1)
                put("colorToken", it.colorToken)
            })
        }
        root.put("customTickets", customTicketsArr)

        return root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Int {
        val root = JSONObject(rawJson)
        var count = 0

        root.optJSONArray("thoughtChecks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.thoughtCheckDao().insert(
                    ThoughtCheckEntity(
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        situation = o.optString("situation"),
                        automaticThought = o.optString("automaticThought"),
                        assumingWithoutEvidence = o.optString("assumingWithoutEvidence", "Unsure"),
                        assumptionNote = o.optString("assumptionNote").ifBlank { null },
                        necessarilyTrue = o.optString("necessarilyTrue", "Unsure"),
                        necessarilyTrueNote = o.optString("necessarilyTrueNote").ifBlank { null },
                        alternativeThought = o.optString("alternativeThought")
                    )
                )
                count++
            }
        }

        root.optJSONArray("thoughtRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.thoughtRecordDao().insert(
                    ThoughtRecordEntity(
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        situation = o.optString("situation"),
                        emotion = o.optString("emotion", "Overwhelmed"),
                        initialIntensity = o.optInt("initialIntensity", 5).coerceIn(1, 10),
                        automaticThought = o.optString("automaticThought"),
                        evidenceForJson = o.optString("evidenceForJson", "[]"),
                        evidenceAgainstJson = o.optString("evidenceAgainstJson", "[]"),
                        balancedThought = o.optString("balancedThought"),
                        newIntensity = o.optInt("newIntensity", 5).coerceIn(1, 10)
                    )
                )
                count++
            }
        }

        root.optJSONArray("activityCompletions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.activityCompletionDao().insert(
                    ActivityCompletionEntity(
                        ticketId = o.optLong("ticketId", 0L),
                        ticketTitle = o.optString("ticketTitle", "Gentle step"),
                        completedAt = o.optLong("completedAt", System.currentTimeMillis()),
                        specificTaskNote = o.optString("specificTaskNote").ifBlank { null },
                        moodBefore = o.optString("moodBefore").ifBlank { null },
                        moodAfter = o.optString("moodAfter").ifBlank { null },
                        flowerStickerKey = o.optString("flowerStickerKey", "daisy")
                    )
                )
                count++
            }
        }

        root.optJSONArray("regulationSessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.regulationSessionDao().insert(
                    RegulationSessionEntity(
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        emotionTag = o.optString("emotionTag").ifBlank { null },
                        breathCyclesCompleted = o.optInt("breathCyclesCompleted", 0),
                        phraseUsed = o.optString("phraseUsed").ifBlank { null },
                        parkedDecisionNote = o.optString("parkedDecisionNote").ifBlank { null },
                        parkedUntilAt = o.optLong("parkedUntilAt", 0L).takeIf { it > 0L },
                        outcome = o.optString("outcome", "Calmer")
                    )
                )
                count++
            }
        }

        root.optJSONArray("customTickets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val title = o.optString("title")
                if (title.isNotBlank()) {
                    val mins = o.optInt("suggestedMinutes", -1).takeIf { it > 0 }
                    addCustomTicket(title, mins, o.optString("colorToken", "terracotta"))
                    count++
                }
            }
        }

        return count
    }
}
