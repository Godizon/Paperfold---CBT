package com.example.data.cycle

import com.example.data.ActivityCompletionEntity
import com.example.data.CycleLogEntity
import com.example.data.DailyComfortLogEntity
import com.example.data.RegulationSessionEntity
import com.example.data.ThoughtCheckEntity
import com.example.data.ThoughtRecordEntity

data class PatternMemoryResult(
    val hasEnoughCycles: Boolean,
    val observations: List<String>
)

/**
 * Pure offline pattern calculator for the Cycle Almanac.
 * Always warm, neutral, observational, and non-clinical.
 */
object CyclePatternAnalyzer {
    const val PLACEHOLDER_MESSAGE =
        "Log a couple of cycles and gentle personal patterns will appear here — only on your phone."

    fun analyze(
        cycleLogs: List<CycleLogEntity>,
        comfortLogs: List<DailyComfortLogEntity>,
        checks: List<ThoughtCheckEntity>,
        records: List<ThoughtRecordEntity>,
        completions: List<ActivityCompletionEntity>,
        sessions: List<RegulationSessionEntity>,
        todayEpochDay: Long = CycleDateUtils.todayEpochDay()
    ): PatternMemoryResult {
        val sortedLogs = cycleLogs
            .filter { it.startEpochDay > 0L && it.startEpochDay <= todayEpochDay }
            .sortedBy { it.startEpochDay }

        if (sortedLogs.size < 2) {
            return PatternMemoryResult(
                hasEnoughCycles = false,
                observations = listOf(PLACEHOLDER_MESSAGE)
            )
        }

        val recentTwoStarts = sortedLogs.takeLast(2).map { it.startEpochDay }
        val observations = mutableListOf<String>()

        // 1. Check gentle pre-period comfort / intensity patterns (1..5 days before logged period starts)
        val prePeriodLogs = comfortLogs.filter { c ->
            recentTwoStarts.any { start ->
                val daysBefore = start - c.epochDay
                daysBefore in 1L..5L
            }
        }
        val prePeriodHeavySignals = prePeriodLogs.filter { log ->
            val tags = CyclePeriodHelper.parseComfortTags(log.comfortTagsCsv)
            tags.any { it in setOf("Cramps", "Headache", "Sleepy", "Tender", "Craving comfort") }
        }
        if (prePeriodHeavySignals.isNotEmpty()) {
            val avgDaysBefore = prePeriodHeavySignals.mapNotNull { log ->
                recentTwoStarts.firstOrNull { (it - log.epochDay) in 1L..5L }?.let { (it - log.epochDay).toInt() }
            }.average().toInt().coerceIn(1, 5)
            observations.add(
                "Last 2 cycles, things felt heavier around $avgDaysBefore ${if (avgDaysBefore == 1) "day" else "days"} before your period. Extra-soft breathing & rest tickets can be ready then."
            )
        } else {
            val duskRecords = records.filter { it.cycleSeason == CycleSeason.SOFT_DUSK.name }
            if (duskRecords.size >= 2) {
                observations.add(
                    "Across your recent Soft Dusk days, pausing to unfold a thought helped bring average tension down gently."
                )
            }
        }

        // 2. Gentle steps completed during Rest & Hearth / period days across last 2 cycles
        val windowStartEpochMs = CycleDateUtils.epochDayToMillis(recentTwoStarts.first() - 7L)
        val restStepsCount = completions.count { c ->
            c.completedAt >= windowStartEpochMs &&
                c.cycleSeason == CycleSeason.REST_HEARTH.name
        }
        if (restStepsCount > 0) {
            observations.add(
                "You completed $restStepsCount gentle ${if (restStepsCount == 1) "step" else "steps"} on rest days across your last 2 cycles."
            )
        }

        // 3. Breathing / calm check-in appreciation in softer seasons
        val softerBreathCount = sessions.count { s ->
            s.createdAt >= windowStartEpochMs &&
                (s.cycleSeason == CycleSeason.REST_HEARTH.name || s.cycleSeason == CycleSeason.SOFT_DUSK.name)
        } + checks.count { c ->
            c.createdAt >= windowStartEpochMs &&
                (c.cycleSeason == CycleSeason.REST_HEARTH.name || c.cycleSeason == CycleSeason.SOFT_DUSK.name)
        }
        if (softerBreathCount > 0) {
            observations.add(
                "You gave yourself $softerBreathCount quiet ${if (softerBreathCount == 1) "pause" else "pauses"} during softer days — small care adds up."
            )
        }

        // 4. Frequent comfort cue during period days
        val restComfortCounts = mutableMapOf<String, Int>()
        comfortLogs.forEach { log ->
            val onLoggedPeriod = sortedLogs.any { p ->
                val end = p.endEpochDay ?: (p.startEpochDay + 4L)
                log.epochDay in p.startEpochDay..end
            }
            if (onLoggedPeriod) {
                CyclePeriodHelper.parseComfortTags(log.comfortTagsCsv).forEach { tag ->
                    restComfortCounts[tag] = (restComfortCounts[tag] ?: 0) + 1
                }
            }
        }
        val topTag = restComfortCounts.maxByOrNull { it.value }
        if (topTag != null && topTag.value >= 2 && observations.size < 3) {
            observations.add(
                "\"${topTag.key}\" showed up a couple of times on rest days — keeping warm tea and low-pressure steps nearby helps."
            )
        }

        if (observations.isEmpty()) {
            observations.add(
                "2 cycles logged locally. Keep tapping comfort stamps or completing cards whenever you feel like it — gentle observations will grow right here."
            )
        }

        return PatternMemoryResult(
            hasEnoughCycles = true,
            observations = observations.take(3)
        )
    }
}
