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
            colorToken = "sage",
            seasonTagsCsv = "ANY,PMS,FRESH_ENERGY"
        ),
        ActivityTicketEntity(
            title = "Listen to enjoyable music",
            iconKey = "music",
            suggestedMinutes = null,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "slate",
            seasonTagsCsv = "ANY,REST,LOW_ENERGY,PMS"
        ),
        ActivityTicketEntity(
            title = "Meet a friend",
            iconKey = "friend",
            suggestedMinutes = null,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "terracotta",
            seasonTagsCsv = "SOCIAL,FRESH_ENERGY"
        ),
        ActivityTicketEntity(
            title = "Do something creative",
            iconKey = "creative",
            suggestedMinutes = null,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "rose",
            seasonTagsCsv = "FRESH_ENERGY,ANY"
        ),
        ActivityTicketEntity(
            title = "Complete one small achievable task",
            iconKey = "task",
            suggestedMinutes = null,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "brass",
            seasonTagsCsv = "PMS,ANY"
        ),
        ActivityTicketEntity(
            title = "Warm tea or hot water bottle",
            iconKey = "tea",
            suggestedMinutes = 10,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "rose",
            seasonTagsCsv = "REST,LOW_ENERGY"
        ),
        ActivityTicketEntity(
            title = "10 mins guilt-free rest",
            iconKey = "tea",
            suggestedMinutes = 10,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "rose",
            seasonTagsCsv = "REST,LOW_ENERGY"
        ),
        ActivityTicketEntity(
            title = "Sit on the balcony",
            iconKey = "walk",
            suggestedMinutes = 10,
            isCustom = false,
            isBuiltIn = true,
            colorToken = "terracotta",
            seasonTagsCsv = "REST,LOW_ENERGY,PMS"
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
            triggerTitle = "Low-energy boundary",
            body = "I'm low on energy and extra sensitive today. Let's pause and talk gently later.",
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
            isUnlocked = false,
            preferredSeason = "REST_HEARTH"
        ),
        KeepsakeNoteEntity(
            category = CATEGORY_SECRET_LOVE_NOTE,
            triggerTitle = "Open on a tough PMS day",
            body = "Nothing is broken, and you don't have to carry the whole world today. If all you manage is drinking water, resting, or wrapping yourself in a blanket, that is genuinely enough. Be extraordinarily gentle with yourself.",
            cardStyle = "terracotta",
            isUnlocked = false,
            preferredSeason = "SOFT_DUSK"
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
    val cachedLyricsDao = db.cachedLyricsDao()
    val thoughtChecks: Flow<List<ThoughtCheckEntity>> = db.thoughtCheckDao().observeAll()
    val thoughtRecords: Flow<List<ThoughtRecordEntity>> = db.thoughtRecordDao().observeAll()
    val activityTickets: Flow<List<ActivityTicketEntity>> = db.activityTicketDao().observeAll()
    val activityCompletions: Flow<List<ActivityCompletionEntity>> = db.activityCompletionDao().observeAll()
    val regulationSessions: Flow<List<RegulationSessionEntity>> = db.regulationSessionDao().observeAll()
    val calmPhrases: Flow<List<KeepsakeNoteEntity>> =
        db.keepsakeNoteDao().observeByCategory(PaperfoldDefaults.CATEGORY_CALM_PHRASE)
    val secretNotes: Flow<List<KeepsakeNoteEntity>> =
        db.keepsakeNoteDao().observeByCategory(PaperfoldDefaults.CATEGORY_SECRET_LOVE_NOTE)
    val cycleLogs: Flow<List<CycleLogEntity>> = db.cycleLogDao().observeAll()
    val dailyComfortLogs: Flow<List<DailyComfortLogEntity>> = db.dailyComfortLogDao().observeAll()
    val recentSpun: Flow<List<RecentSpunEntity>> = db.recentSpunDao().observeRecent(limit = 20)

    suspend fun ensureSeeded() {
        val existingTickets = db.activityTicketDao().getAllSnapshot()
        if (existingTickets.isEmpty()) {
            db.activityTicketDao().insertAll(PaperfoldDefaults.builtInTickets)
        } else {
            val byTitle = existingTickets.associateBy { it.title.lowercase() }
            val missing = PaperfoldDefaults.builtInTickets.filter { it.title.lowercase() !in byTitle }
            if (missing.isNotEmpty()) {
                db.activityTicketDao().insertAll(missing)
            }
            // Gently backfill seasonal tags on legacy built-in tickets without touching custom ones
            PaperfoldDefaults.builtInTickets.forEach { seed ->
                val current = byTitle[seed.title.lowercase()]
                if (current != null && current.isBuiltIn && current.seasonTagsCsv == "ANY" && seed.seasonTagsCsv != "ANY") {
                    db.activityTicketDao().insert(current.copy(seasonTagsCsv = seed.seasonTagsCsv))
                }
            }
        }

        val existingNotes = db.keepsakeNoteDao().getAllSnapshot()
        val existingCalmBodies = existingNotes
            .filter { it.category == PaperfoldDefaults.CATEGORY_CALM_PHRASE }
            .map { it.body }
            .toSet()
        val missingCalm = PaperfoldDefaults.builtInCalmPhrases.filter { it.body !in existingCalmBodies }
        if (missingCalm.isNotEmpty()) {
            db.keepsakeNoteDao().insertAll(missingCalm)
        }
        if (db.keepsakeNoteDao().countByCategory(PaperfoldDefaults.CATEGORY_SECRET_LOVE_NOTE) == 0) {
            db.keepsakeNoteDao().insertAll(PaperfoldDefaults.builtInSecretNotes)
        } else {
            // Backfill optional preferredSeason gently without touching unlock state or text
            val secretSeedsByTitle = PaperfoldDefaults.builtInSecretNotes.associateBy { it.triggerTitle }
            existingNotes
                .filter { it.category == PaperfoldDefaults.CATEGORY_SECRET_LOVE_NOTE && it.preferredSeason == null }
                .forEach { note ->
                    val seedSeason = secretSeedsByTitle[note.triggerTitle]?.preferredSeason
                    if (seedSeason != null) {
                        db.keepsakeNoteDao().update(note.copy(preferredSeason = seedSeason))
                    }
                }
        }
    }

    suspend fun saveThoughtCheck(entity: ThoughtCheckEntity): Long =
        db.thoughtCheckDao().insert(entity)

    suspend fun deleteThoughtCheck(id: Long) = db.thoughtCheckDao().deleteById(id)

    suspend fun saveThoughtRecord(entity: ThoughtRecordEntity): Long =
        db.thoughtRecordDao().insert(entity)

    suspend fun deleteThoughtRecord(id: Long) = db.thoughtRecordDao().deleteById(id)

    suspend fun addCustomTicket(
        title: String,
        suggestedMinutes: Int?,
        colorToken: String = "terracotta",
        seasonTagsCsv: String = "ANY"
    ) {
        db.activityTicketDao().insert(
            ActivityTicketEntity(
                title = title.trim(),
                iconKey = "custom",
                suggestedMinutes = suggestedMinutes,
                isCustom = true,
                isBuiltIn = false,
                colorToken = colorToken,
                seasonTagsCsv = seasonTagsCsv.ifBlank { "ANY" }
            )
        )
    }

    suspend fun deleteTicket(id: Long) = db.activityTicketDao().deleteById(id)

    suspend fun recordPeriodStart(startEpochDay: Long) {
        val existing = db.cycleLogDao().getAllSnapshot()
        if (existing.any { it.startEpochDay == startEpochDay }) return
        db.cycleLogDao().insert(
            CycleLogEntity(startEpochDay = startEpochDay, endEpochDay = null, isActive = true)
        )
    }

    suspend fun saveCycleLog(entity: CycleLogEntity): Long = db.cycleLogDao().insert(entity)

    suspend fun replaceCycleLogs(logs: List<CycleLogEntity>) {
        db.cycleLogDao().clearAll()
        if (logs.isNotEmpty()) {
            db.cycleLogDao().insertAll(logs)
        }
    }

    suspend fun deleteCycleLog(id: Long) = db.cycleLogDao().deleteById(id)

    suspend fun getDailyComfortLog(epochDay: Long): DailyComfortLogEntity? =
        db.dailyComfortLogDao().getByDay(epochDay)

    suspend fun upsertDailyComfortLog(entity: DailyComfortLogEntity) =
        db.dailyComfortLogDao().upsert(entity)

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

    suspend fun recordSpunTrack(
        uri: String,
        trackId: String,
        title: String,
        artist: String,
        artworkUrl: String? = null,
        source: String = "SPOTIFY",
        durationMs: Long = 0L,
        playedAtMs: Long = System.currentTimeMillis()
    ) {
        if (uri.isBlank() || title.isBlank()) return
        // Playback-state callbacks often have no HTTP artwork URL. Never let that
        // sparse callback erase cover art already learned from Spotify's Web API
        // or from the catalogue item the user selected.
        val existing = db.recentSpunDao().getRecentSnapshot(limit = 20)
            .firstOrNull { it.uri == uri }
        val resolvedArtwork = artworkUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: existing?.artworkUrl
        db.recentSpunDao().upsert(
            RecentSpunEntity(
                uri = uri,
                trackId = trackId.ifBlank { uri.substringAfterLast(':') },
                title = title.trim(),
                artist = artist.trim(),
                artworkUrl = resolvedArtwork,
                source = source,
                durationMs = durationMs.takeIf { it > 0L } ?: (existing?.durationMs ?: 0L),
                playedAtMs = playedAtMs
            )
        )
        db.recentSpunDao().trimToLatest(keepCount = 20)
    }

    suspend fun mergeRemoteRecentlyPlayed(items: List<com.example.data.music.MusicCatalogItem>) {
        if (items.isEmpty()) return
        val existing = db.recentSpunDao().getRecentSnapshot(limit = 20).associateBy { it.uri }
        val baseNow = System.currentTimeMillis()
        val toInsert = items.take(20).mapIndexedNotNull { idx, item ->
            if (item.uri.isBlank() || item.title.isBlank()) return@mapIndexedNotNull null
            val existingRow = existing[item.uri]
            RecentSpunEntity(
                uri = item.uri,
                trackId = item.id.ifBlank { item.uri.substringAfterLast(':') },
                title = item.title,
                artist = item.subtitle,
                artworkUrl = item.artworkUrl ?: existingRow?.artworkUrl,
                source = if (item.uri.startsWith("spotify:")) "SPOTIFY" else "LOCAL",
                durationMs = if (item.durationMs > 0L) item.durationMs else (existingRow?.durationMs ?: 0L),
                playedAtMs = existingRow?.playedAtMs ?: (baseNow - idx * 1_000L)
            )
        }
        if (toInsert.isNotEmpty()) {
            db.recentSpunDao().upsertAll(toInsert)
            db.recentSpunDao().trimToLatest(keepCount = 20)
        }
    }

    suspend fun getRecentSpunSnapshot(limit: Int = 20): List<RecentSpunEntity> =
        db.recentSpunDao().getRecentSnapshot(limit)

    suspend fun exportBackupJson(cycleSettings: PaperfoldSettings? = null): String {
        val root = JSONObject()
        root.put("app", "Paperfold")
        root.put("version", 2)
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
                if (it.cycleDay != null) put("cycleDay", it.cycleDay)
                if (!it.cycleSeason.isNullOrBlank()) put("cycleSeason", it.cycleSeason)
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
                if (it.cycleDay != null) put("cycleDay", it.cycleDay)
                if (!it.cycleSeason.isNullOrBlank()) put("cycleSeason", it.cycleSeason)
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
                if (it.cycleDay != null) put("cycleDay", it.cycleDay)
                if (!it.cycleSeason.isNullOrBlank()) put("cycleSeason", it.cycleSeason)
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
                if (it.cycleDay != null) put("cycleDay", it.cycleDay)
                if (!it.cycleSeason.isNullOrBlank()) put("cycleSeason", it.cycleSeason)
            })
        }
        root.put("regulationSessions", sessionsArr)

        val customTicketsArr = JSONArray()
        db.activityTicketDao().getAllSnapshot().filter { it.isCustom }.forEach {
            customTicketsArr.put(JSONObject().apply {
                put("title", it.title)
                put("suggestedMinutes", it.suggestedMinutes ?: -1)
                put("colorToken", it.colorToken)
                put("seasonTagsCsv", it.seasonTagsCsv)
            })
        }
        root.put("customTickets", customTicketsArr)

        val cycleLogsArr = JSONArray()
        db.cycleLogDao().getAllSnapshot().forEach {
            cycleLogsArr.put(JSONObject().apply {
                put("startEpochDay", it.startEpochDay)
                if (it.endEpochDay != null) put("endEpochDay", it.endEpochDay)
                put("isActive", it.isActive)
            })
        }
        root.put("cycleLogs", cycleLogsArr)

        val comfortLogsArr = JSONArray()
        db.dailyComfortLogDao().getAllSnapshot().forEach {
            comfortLogsArr.put(JSONObject().apply {
                put("epochDay", it.epochDay)
                put("flowLevel", it.flowLevel ?: "")
                put("comfortTagsCsv", it.comfortTagsCsv)
                put("manualSeasonOverride", it.manualSeasonOverride ?: "")
            })
        }
        root.put("dailyComfortLogs", comfortLogsArr)

        if (cycleSettings != null) {
            root.put("cycleSettings", JSONObject().apply {
                put("cycleModeEnabled", cycleSettings.cycleModeEnabled)
                put("lastPeriodStartEpochDay", cycleSettings.lastPeriodStartEpochDay)
                put("typicalCycleLength", cycleSettings.typicalCycleLength)
                put("typicalPeriodLength", cycleSettings.typicalPeriodLength)
                put("irregularCycleMode", cycleSettings.irregularCycleMode)
                put("autoAdaptDeskAndCards", cycleSettings.autoAdaptDeskAndCards)
                put("subtleSeasonalTint", cycleSettings.subtleSeasonalTint)
                put("gentleUpcomingReminder", cycleSettings.gentleUpcomingReminder)
            })
        }

        return root.toString(2)
    }

    suspend fun importBackupJson(
        rawJson: String,
        onRestoreCycleSettings: (suspend (JSONObject) -> Unit)? = null
    ): Int {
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
                        alternativeThought = o.optString("alternativeThought"),
                        cycleDay = if (o.has("cycleDay")) o.optInt("cycleDay").takeIf { it > 0 } else null,
                        cycleSeason = o.optString("cycleSeason").ifBlank { null }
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
                        newIntensity = o.optInt("newIntensity", 5).coerceIn(1, 10),
                        cycleDay = if (o.has("cycleDay")) o.optInt("cycleDay").takeIf { it > 0 } else null,
                        cycleSeason = o.optString("cycleSeason").ifBlank { null }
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
                        flowerStickerKey = o.optString("flowerStickerKey", "daisy"),
                        cycleDay = if (o.has("cycleDay")) o.optInt("cycleDay").takeIf { it > 0 } else null,
                        cycleSeason = o.optString("cycleSeason").ifBlank { null }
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
                        outcome = o.optString("outcome", "Calmer"),
                        cycleDay = if (o.has("cycleDay")) o.optInt("cycleDay").takeIf { it > 0 } else null,
                        cycleSeason = o.optString("cycleSeason").ifBlank { null }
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
                    addCustomTicket(
                        title = title,
                        suggestedMinutes = mins,
                        colorToken = o.optString("colorToken", "terracotta"),
                        seasonTagsCsv = o.optString("seasonTagsCsv", "ANY").ifBlank { "ANY" }
                    )
                    count++
                }
            }
        }

        root.optJSONArray("cycleLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val startDay = o.optLong("startEpochDay", 0L)
                if (startDay > 0L) {
                    val endDay = if (o.has("endEpochDay")) o.optLong("endEpochDay", 0L).takeIf { it >= startDay } else null
                    db.cycleLogDao().insert(
                        CycleLogEntity(
                            startEpochDay = startDay,
                            endEpochDay = endDay,
                            isActive = o.optBoolean("isActive", endDay == null)
                        )
                    )
                    count++
                }
            }
        }

        root.optJSONArray("dailyComfortLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val day = o.optLong("epochDay", 0L)
                if (day > 0L) {
                    db.dailyComfortLogDao().upsert(
                        DailyComfortLogEntity(
                            epochDay = day,
                            flowLevel = o.optString("flowLevel").ifBlank { null },
                            comfortTagsCsv = o.optString("comfortTagsCsv"),
                            manualSeasonOverride = o.optString("manualSeasonOverride").ifBlank { null }
                        )
                    )
                    count++
                }
            }
        }

        root.optJSONObject("cycleSettings")?.let { obj ->
            onRestoreCycleSettings?.invoke(obj)
        }

        return count
    }
}
