package com.example.data.cycle

import com.example.data.CycleLogEntity
import com.example.data.DailyComfortLogEntity
import com.example.data.PaperfoldSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Handcrafted seasonal framing for the optional offline period & cycle-aware mode.
 * CLASSIC is always used when Cycle Mode is OFF so the app stays 100% unchanged.
 */
enum class CycleSeason(
    val displayName: String,
    val botanicalName: String,
    val subtitle: String
) {
    CLASSIC(
        displayName = "Classic",
        botanicalName = "Fern",
        subtitle = "Your quiet desk is always here."
    ),
    REST_HEARTH(
        displayName = "Rest & Hearth",
        botanicalName = "Dried Rose",
        subtitle = "Slow, warm days for extra softness."
    ),
    FRESH_SHEET(
        displayName = "Fresh Sheet",
        botanicalName = "Fern & Eucalyptus",
        subtitle = "Lighter energy & unhurried fresh starts."
    ),
    FULL_BLOOM(
        displayName = "Full Bloom",
        botanicalName = "Chamomile",
        subtitle = "Steady warmth & open skies."
    ),
    SOFT_DUSK(
        displayName = "Soft Dusk",
        botanicalName = "Lavender",
        subtitle = "Lower bandwidth — one gentle step at a time."
    );

    companion object {
        fun fromStored(raw: String?): CycleSeason? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.name == raw }
        }
    }
}

data class CycleState(
    val isEnabled: Boolean = false,
    val season: CycleSeason = CycleSeason.CLASSIC,
    val cycleDay: Int? = null,
    val daysUntilNextPeriod: Int? = null,
    val isOnPeriod: Boolean = false,
    val isLateLutealPms: Boolean = false,
    val isManualOverride: Boolean = false,
    val avgCycleLength: Int = 28,
    val avgPeriodLength: Int = 5
)

/**
 * Local-calendar epoch-day utilities that avoid API 26 java.time desugaring issues (minSdk 24+).
 */
object CycleDateUtils {
    private const val MS_PER_DAY = 86_400_000L

    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long =
        millisToEpochDay(nowMillis)

    fun millisToEpochDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = cal.timeZone.getOffset(cal.timeInMillis)
        return Math.floorDiv(cal.timeInMillis + offset, MS_PER_DAY)
    }

    fun epochDayToMillis(epochDay: Long): Long {
        val approxUtc = epochDay * MS_PER_DAY
        val cal = Calendar.getInstance().apply {
            timeInMillis = approxUtc
        }
        val offset = cal.timeZone.getOffset(approxUtc)
        return Calendar.getInstance().apply {
            timeInMillis = approxUtc - offset
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun utcPickerMillisToEpochDay(utcMillis: Long): Long =
        Math.floorDiv(utcMillis, MS_PER_DAY)

    fun epochDayToUtcPickerMillis(epochDay: Long): Long =
        epochDay * MS_PER_DAY

    fun formatEpochDay(epochDay: Long): String {
        if (epochDay <= 0L) return "Not set yet"
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            .format(Date(epochDayToMillis(epochDay)))
    }

    fun dayOfMonth(epochDay: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = epochDayToMillis(epochDay) }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun shortWeekday(epochDay: Long): String =
        SimpleDateFormat("EEE", Locale.getDefault())
            .format(Date(epochDayToMillis(epochDay)))
            .take(1)
            .uppercase(Locale.getDefault())

    fun shortMonth(epochDay: Long): String =
        SimpleDateFormat("MMM", Locale.getDefault())
            .format(Date(epochDayToMillis(epochDay)))
            .uppercase(Locale.getDefault())
}

/**
 * Deterministic, offline-only cycle phase calculator.
 * Never guesses countdowns when irregular mode is enabled and never crashes on missing/future dates.
 */
object CycleCalculator {
    const val MIN_CYCLE_LENGTH = 21
    const val MAX_CYCLE_LENGTH = 45
    const val MIN_PERIOD_LENGTH = 2
    const val MAX_PERIOD_LENGTH = 10
    const val LATE_LUTEAL_WINDOW_DAYS = 5

    fun calculate(
        settings: PaperfoldSettings,
        cycleLogs: List<CycleLogEntity>,
        todayLog: DailyComfortLogEntity?,
        todayEpochDay: Long = CycleDateUtils.todayEpochDay()
    ): CycleState {
        val fallbackCycle = settings.typicalCycleLength.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        val fallbackPeriod = settings.typicalPeriodLength.coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)

        if (!settings.cycleModeEnabled) {
            return CycleState(
                isEnabled = false,
                season = CycleSeason.CLASSIC,
                avgCycleLength = fallbackCycle,
                avgPeriodLength = fallbackPeriod
            )
        }

        // Ignore impossible future period starts safely
        val sortedLogs = cycleLogs
            .filter { it.startEpochDay > 0L && it.startEpochDay <= todayEpochDay }
            .sortedBy { it.startEpochDay }

        // Auto-average cycle length once 2+ complete cycle intervals (in 21..45d) are logged
        val validIntervals = sortedLogs
            .zipWithNext { prev, next -> (next.startEpochDay - prev.startEpochDay).toInt() }
            .filter { it in MIN_CYCLE_LENGTH..MAX_CYCLE_LENGTH }
        val avgCycleLength = if (validIntervals.size >= 2) {
            validIntervals.average().roundToInt().coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        } else {
            fallbackCycle
        }

        // Auto-average period length once 2+ completed bleed windows (in 2..10d) are logged
        val validPeriodLengths = sortedLogs
            .mapNotNull { log ->
                val end = log.endEpochDay ?: return@mapNotNull null
                if (end < log.startEpochDay) null else (end - log.startEpochDay + 1L).toInt()
            }
            .filter { it in MIN_PERIOD_LENGTH..MAX_PERIOD_LENGTH }
        val avgPeriodLength = if (validPeriodLengths.size >= 2) {
            validPeriodLengths.average().roundToInt().coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)
        } else {
            fallbackPeriod
        }

        // Determine effective latest start day from logs or DataStore fallback
        val latestLog = sortedLogs.lastOrNull()
        val effectiveStartDay = when {
            latestLog != null && settings.lastPeriodStartEpochDay in (latestLog.startEpochDay + 1)..todayEpochDay ->
                settings.lastPeriodStartEpochDay
            latestLog != null -> latestLog.startEpochDay
            settings.lastPeriodStartEpochDay in 1L..todayEpochDay -> settings.lastPeriodStartEpochDay
            else -> 0L
        }

        val manualOverride = CycleSeason.fromStored(todayLog?.manualSeasonOverride)

        // Check if user is explicitly in an active period window today
        val activePeriodLog = sortedLogs.lastOrNull { it.isActive && (it.endEpochDay == null || it.endEpochDay >= todayEpochDay) }
        val cycleDay = if (effectiveStartDay > 0L) {
            (todayEpochDay - effectiveStartDay + 1L).toInt().coerceAtLeast(1)
        } else {
            null
        }

        val isInsideLoggedEnd = activePeriodLog != null &&
            (activePeriodLog.endEpochDay != null && todayEpochDay in activePeriodLog.startEpochDay..activePeriodLog.endEpochDay)
        val isInsideOpenPeriod = activePeriodLog != null &&
            activePeriodLog.endEpochDay == null &&
            (todayEpochDay - activePeriodLog.startEpochDay + 1L) in 1L..avgPeriodLength.toLong()
        val isInsideEstimatedPeriod = !settings.irregularCycleMode &&
            latestLog == null &&
            cycleDay != null &&
            cycleDay in 1..avgPeriodLength

        val isOnPeriod = isInsideLoggedEnd || isInsideOpenPeriod || isInsideEstimatedPeriod

        // Irregular mode: never guess countdowns, honor manual season selection for today
        if (settings.irregularCycleMode) {
            val resolvedSeason = when {
                manualOverride != null -> manualOverride
                isOnPeriod -> CycleSeason.REST_HEARTH
                else -> CycleSeason.CLASSIC
            }
            return CycleState(
                isEnabled = true,
                season = resolvedSeason,
                cycleDay = cycleDay,
                daysUntilNextPeriod = null,
                isOnPeriod = isOnPeriod,
                isLateLutealPms = manualOverride == CycleSeason.SOFT_DUSK,
                isManualOverride = manualOverride != null,
                avgCycleLength = avgCycleLength,
                avgPeriodLength = avgPeriodLength
            )
        }

        // Standard predictable cycle calculation
        if (cycleDay == null) {
            val resolvedSeason = manualOverride ?: CycleSeason.CLASSIC
            return CycleState(
                isEnabled = true,
                season = resolvedSeason,
                cycleDay = null,
                daysUntilNextPeriod = null,
                isOnPeriod = false,
                isLateLutealPms = manualOverride == CycleSeason.SOFT_DUSK,
                isManualOverride = manualOverride != null,
                avgCycleLength = avgCycleLength,
                avgPeriodLength = avgPeriodLength
            )
        }

        val ovulationStart = ((avgCycleLength / 2) - 1).coerceAtLeast(avgPeriodLength + 2)
        val ovulationEnd = (ovulationStart + 3).coerceAtMost((avgCycleLength - 3).coerceAtLeast(ovulationStart))

        val daysUntilNext = (avgCycleLength - cycleDay + 1).coerceAtLeast(0)
        val autoSeason = when {
            isOnPeriod -> CycleSeason.REST_HEARTH
            cycleDay < ovulationStart -> CycleSeason.FRESH_SHEET
            cycleDay in ovulationStart..ovulationEnd -> CycleSeason.FULL_BLOOM
            else -> CycleSeason.SOFT_DUSK
        }
        val isLateLuteal = !isOnPeriod && (
            (autoSeason == CycleSeason.SOFT_DUSK && daysUntilNext <= LATE_LUTEAL_WINDOW_DAYS) ||
                cycleDay > avgCycleLength
            )

        val finalSeason = manualOverride ?: autoSeason
        return CycleState(
            isEnabled = true,
            season = finalSeason,
            cycleDay = cycleDay,
            daysUntilNextPeriod = daysUntilNext,
            isOnPeriod = isOnPeriod,
            isLateLutealPms = if (manualOverride != null) manualOverride == CycleSeason.SOFT_DUSK else isLateLuteal,
            isManualOverride = manualOverride != null,
            avgCycleLength = avgCycleLength,
            avgPeriodLength = avgPeriodLength
        )
    }
}

/**
 * Pure, deterministic helpers for editing period days on the perforated date-stamp strip
 * and computing comfort-tag CSV updates.
 */
object CyclePeriodHelper {
    val flowOptions = listOf("LIGHT" to "Light", "MEDIUM" to "Medium", "HEAVY" to "Heavy", "SPOTTING" to "Spotting")

    val comfortOptions = listOf(
        "Cramps",
        "Headache",
        "Bloated",
        "Sleepy",
        "Tender",
        "Craving comfort",
        "Clear-headed",
        "Energetic"
    )

    val gentleSuggestionTriggers = setOf("Cramps", "Headache", "Sleepy", "Tender")

    fun parseComfortTags(csv: String): Set<String> =
        csv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    fun formatComfortTags(tags: Set<String>): String =
        tags.filter { it.isNotBlank() }.sorted().joinToString(",")

    fun effectiveEndDay(log: CycleLogEntity, avgPeriodLength: Int, todayEpochDay: Long): Long =
        log.endEpochDay ?: if (log.isActive) {
            minOf(todayEpochDay, log.startEpochDay + avgPeriodLength - 1L)
        } else {
            log.startEpochDay
        }

    fun loggedPeriodDaysSet(
        cycleLogs: List<CycleLogEntity>,
        avgPeriodLength: Int,
        todayEpochDay: Long,
        rangeStart: Long,
        rangeEnd: Long
    ): Set<Long> {
        val result = mutableSetOf<Long>()
        val clampedLen = avgPeriodLength.coerceIn(
            CycleCalculator.MIN_PERIOD_LENGTH,
            CycleCalculator.MAX_PERIOD_LENGTH
        )
        cycleLogs.forEach { log ->
            if (log.startEpochDay <= 0L) return@forEach
            val end = effectiveEndDay(log, clampedLen, todayEpochDay)
            val from = maxOf(log.startEpochDay, rangeStart)
            val to = minOf(end, rangeEnd)
            if (from <= to) {
                var d = from
                while (d <= to) {
                    result.add(d)
                    d++
                }
            }
        }
        return result
    }

    /**
     * Computes the normalized list of CycleLogEntity rows after toggling a single epochDay on/off.
     * Merges adjacent days when marking ON; trims or splits ranges cleanly when marking OFF.
     */
    fun toggleDay(
        targetDay: Long,
        existingLogs: List<CycleLogEntity>,
        avgPeriodLength: Int,
        todayEpochDay: Long
    ): List<CycleLogEntity> {
        val clampedLen = avgPeriodLength.coerceIn(
            CycleCalculator.MIN_PERIOD_LENGTH,
            CycleCalculator.MAX_PERIOD_LENGTH
        )
        val sorted = existingLogs
            .filter { it.startEpochDay > 0L && it.startEpochDay <= todayEpochDay }
            .sortedBy { it.startEpochDay }

        // Expand into explicit closed/open intervals
        val ranges = sorted.map { log ->
            val end = effectiveEndDay(log, clampedLen, todayEpochDay)
            Triple(log.startEpochDay, end, log.isActive && log.endEpochDay == null)
        }

        val coveringIndex = ranges.indexOfFirst { (start, end, _) -> targetDay in start..end }
        val updatedRanges = if (coveringIndex >= 0) {
            buildList {
                ranges.forEachIndexed { idx, (start, end, wasOpen) ->
                    if (idx != coveringIndex) {
                        add(Triple(start, end, wasOpen))
                    } else {
                        when {
                            start == end -> Unit // Remove single-day mark
                            targetDay == start -> add(Triple(start + 1L, end, wasOpen))
                            targetDay == end -> add(Triple(start, end - 1L, false))
                            else -> {
                                add(Triple(start, targetDay - 1L, false))
                                add(Triple(targetDay + 1L, end, wasOpen))
                            }
                        }
                    }
                }
            }
        } else {
            val all = (ranges + Triple(targetDay, targetDay, targetDay == todayEpochDay))
                .sortedBy { it.first }
            val merged = mutableListOf<Triple<Long, Long, Boolean>>()
            for (r in all) {
                val last = merged.lastOrNull()
                if (last != null && r.first <= last.second + 1L) {
                    merged[merged.lastIndex] = Triple(
                        last.first,
                        maxOf(last.second, r.second),
                        last.third || r.third
                    )
                } else {
                    merged.add(r)
                }
            }
            merged
        }

        return updatedRanges.map { (start, end, openToday) ->
            CycleLogEntity(
                startEpochDay = start,
                endEpochDay = if (openToday && end >= todayEpochDay) null else end,
                isActive = openToday || (end >= todayEpochDay && start <= todayEpochDay)
            )
        }
    }
}
