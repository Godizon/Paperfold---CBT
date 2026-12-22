package com.example

import com.example.data.ActivityCompletionEntity
import com.example.data.ActivityTicketEntity
import com.example.data.CycleLogEntity
import com.example.data.DailyComfortLogEntity
import com.example.data.KeepsakeNoteEntity
import com.example.data.PaperfoldSettings
import com.example.data.RegulationSessionEntity
import com.example.data.ThoughtCheckEntity
import com.example.data.cycle.CycleCalculator
import com.example.data.cycle.CycleDateUtils
import com.example.data.cycle.CyclePatternAnalyzer
import com.example.data.cycle.CyclePeriodHelper
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.notifications.CycleReminderPlanner
import com.example.ui.cycle.SeasonalAdaptationHelper
import com.example.ui.cycle.computeSeasonArcs
import com.example.ui.cycle.resolveWheelSubtitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleEngineTest {

    private val today = 20_500L

    @Test
    fun `cycle mode off always returns classic disabled state`() {
        val state = CycleCalculator.calculate(
            settings = PaperfoldSettings(
                cycleModeEnabled = false,
                lastPeriodStartEpochDay = today - 2L,
                typicalCycleLength = 28,
                typicalPeriodLength = 5
            ),
            cycleLogs = listOf(CycleLogEntity(id = 1, startEpochDay = today - 2L, isActive = true)),
            todayLog = DailyComfortLogEntity(epochDay = today, manualSeasonOverride = CycleSeason.SOFT_DUSK.name),
            todayEpochDay = today
        )

        assertFalse(state.isEnabled)
        assertEquals(CycleSeason.CLASSIC, state.season)
        assertNull(state.cycleDay)
        assertNull(state.daysUntilNextPeriod)
        assertFalse(state.isOnPeriod)
        assertFalse(state.isLateLutealPms)
    }

    @Test
    fun `standard 28 day cycle maps all four seasons and late luteal window accurately`() {
        val settings = PaperfoldSettings(
            cycleModeEnabled = true,
            typicalCycleLength = 28,
            typicalPeriodLength = 5
        )

        fun stateForDay(cycleDay: Int) = CycleCalculator.calculate(
            settings = settings.copy(lastPeriodStartEpochDay = today - (cycleDay - 1)),
            cycleLogs = emptyList(),
            todayLog = null,
            todayEpochDay = today
        )

        // Days 1..5: Rest & Hearth (on period)
        val day1 = stateForDay(1)
        assertEquals(CycleSeason.REST_HEARTH, day1.season)
        assertTrue(day1.isOnPeriod)
        assertFalse(day1.isLateLutealPms)
        assertEquals(28, day1.daysUntilNextPeriod)

        val day5 = stateForDay(5)
        assertEquals(CycleSeason.REST_HEARTH, day5.season)
        assertTrue(day5.isOnPeriod)

        // Days 6..12: Fresh Sheet
        val day6 = stateForDay(6)
        assertEquals(CycleSeason.FRESH_SHEET, day6.season)
        assertFalse(day6.isOnPeriod)
        val day12 = stateForDay(12)
        assertEquals(CycleSeason.FRESH_SHEET, day12.season)

        // Days 13..16: Full Bloom
        assertEquals(CycleSeason.FULL_BLOOM, stateForDay(13).season)
        assertEquals(CycleSeason.FULL_BLOOM, stateForDay(16).season)

        // Days 17..23: Soft Dusk (not yet late luteal PMS window)
        val day17 = stateForDay(17)
        assertEquals(CycleSeason.SOFT_DUSK, day17.season)
        assertFalse(day17.isLateLutealPms)
        assertFalse(stateForDay(23).isLateLutealPms)

        // Days 24..28: Soft Dusk late luteal PMS window (last 5 days)
        val day24 = stateForDay(24)
        assertEquals(CycleSeason.SOFT_DUSK, day24.season)
        assertTrue(day24.isLateLutealPms)
        assertEquals(5, day24.daysUntilNextPeriod)

        val day28 = stateForDay(28)
        assertEquals(CycleSeason.SOFT_DUSK, day28.season)
        assertTrue(day28.isLateLutealPms)
        assertEquals(1, day28.daysUntilNextPeriod)
    }

    @Test
    fun `auto averages cycle and period lengths after two or more complete entries`() {
        val logs = listOf(
            // Interval 1: 30 days; period length: 4 days
            CycleLogEntity(id = 1, startEpochDay = today - 70L, endEpochDay = today - 67L, isActive = false),
            // Interval 2: 34 days; period length: 6 days
            CycleLogEntity(id = 2, startEpochDay = today - 40L, endEpochDay = today - 35L, isActive = false),
            // Active current cycle starting 6 days ago
            CycleLogEntity(id = 3, startEpochDay = today - 6L, isActive = true)
        )
        val state = CycleCalculator.calculate(
            settings = PaperfoldSettings(
                cycleModeEnabled = true,
                typicalCycleLength = 28,
                typicalPeriodLength = 5
            ),
            cycleLogs = logs,
            todayLog = null,
            todayEpochDay = today
        )

        assertEquals(32, state.avgCycleLength)
        assertEquals(5, state.avgPeriodLength)
        assertEquals(7, state.cycleDay)
    }

    @Test
    fun `irregular cycle mode hides countdown and honors manual season override`() {
        val baseSettings = PaperfoldSettings(
            cycleModeEnabled = true,
            irregularCycleMode = true,
            lastPeriodStartEpochDay = today - 14L,
            typicalCycleLength = 28,
            typicalPeriodLength = 5
        )

        val withoutOverride = CycleCalculator.calculate(
            settings = baseSettings,
            cycleLogs = emptyList(),
            todayLog = null,
            todayEpochDay = today
        )
        assertNull(withoutOverride.daysUntilNextPeriod)
        assertEquals(CycleSeason.CLASSIC, withoutOverride.season)
        assertFalse(withoutOverride.isManualOverride)

        val withOverride = CycleCalculator.calculate(
            settings = baseSettings,
            cycleLogs = emptyList(),
            todayLog = DailyComfortLogEntity(
                epochDay = today,
                manualSeasonOverride = CycleSeason.SOFT_DUSK.name
            ),
            todayEpochDay = today
        )
        assertNull(withOverride.daysUntilNextPeriod)
        assertEquals(CycleSeason.SOFT_DUSK, withOverride.season)
        assertTrue(withOverride.isManualOverride)
        assertTrue(withOverride.isLateLutealPms)
    }

    @Test
    fun `missing future or very long cycle dates never crash`() {
        val settings = PaperfoldSettings(cycleModeEnabled = true)

        // Missing date
        val missing = CycleCalculator.calculate(settings, emptyList(), null, todayEpochDay = today)
        assertTrue(missing.isEnabled)
        assertNull(missing.cycleDay)
        assertNull(missing.daysUntilNextPeriod)
        assertEquals(CycleSeason.CLASSIC, missing.season)

        // Future date ignored safely
        val future = CycleCalculator.calculate(
            settings = settings.copy(lastPeriodStartEpochDay = today + 10L),
            cycleLogs = listOf(CycleLogEntity(id = 1, startEpochDay = today + 5L, isActive = true)),
            todayLog = null,
            todayEpochDay = today
        )
        assertNull(future.cycleDay)
        assertEquals(CycleSeason.CLASSIC, future.season)

        // Very long cycle (day 90) stays safe and flags late luteal / zero countdown
        val veryLong = CycleCalculator.calculate(
            settings = settings.copy(lastPeriodStartEpochDay = today - 89L),
            cycleLogs = emptyList(),
            todayLog = null,
            todayEpochDay = today
        )
        assertEquals(90, veryLong.cycleDay)
        assertEquals(0, veryLong.daysUntilNextPeriod)
        assertEquals(CycleSeason.SOFT_DUSK, veryLong.season)
        assertTrue(veryLong.isLateLutealPms)
    }

    @Test
    fun `explicitly ended period log flips isOnPeriod to false even inside default length window`() {
        val state = CycleCalculator.calculate(
            settings = PaperfoldSettings(
                cycleModeEnabled = true,
                lastPeriodStartEpochDay = today - 2L,
                typicalCycleLength = 28,
                typicalPeriodLength = 5
            ),
            cycleLogs = listOf(
                CycleLogEntity(id = 1, startEpochDay = today - 2L, endEpochDay = today, isActive = false)
            ),
            todayLog = null,
            todayEpochDay = today
        )
        assertFalse(state.isOnPeriod)
        assertEquals(3, state.cycleDay)
    }

    @Test
    fun `toggleDay merges adjacent period days and splits interior day cleanly`() {
        // Mark day-5 and day-4, verify merge into one range
        val afterFirst = CyclePeriodHelper.toggleDay(today - 5L, emptyList(), 5, today)
        assertEquals(1, afterFirst.size)
        assertEquals(today - 5L, afterFirst.first().startEpochDay)
        assertEquals(today - 5L, afterFirst.first().endEpochDay)

        val afterSecond = CyclePeriodHelper.toggleDay(today - 4L, afterFirst, 5, today)
        assertEquals(1, afterSecond.size)
        assertEquals(today - 5L, afterSecond.first().startEpochDay)
        assertEquals(today - 4L, afterSecond.first().endEpochDay)

        // Extend to day-3 then split by toggling day-4 off
        val afterThird = CyclePeriodHelper.toggleDay(today - 3L, afterSecond, 5, today)
        assertEquals(1, afterThird.size)
        val afterSplit = CyclePeriodHelper.toggleDay(today - 4L, afterThird, 5, today)
        assertEquals(2, afterSplit.size)
        assertEquals(today - 5L, afterSplit[0].startEpochDay)
        assertEquals(today - 5L, afterSplit[0].endEpochDay)
        assertEquals(today - 3L, afterSplit[1].startEpochDay)
        assertEquals(today - 3L, afterSplit[1].endEpochDay)
    }

    @Test
    fun `season arcs sum to 360 degrees and irregular wheel subtitle hides countdown`() {
        val arcs = computeSeasonArcs(avgCycleLength = 28, avgPeriodLength = 5)
        assertEquals(4, arcs.size)
        val totalSweep = arcs.sumOf { it.sweepDeg.toDouble() }
        assertEquals(360.0, totalSweep, 0.01)

        val irregularSubtitle = resolveWheelSubtitle(
            state = CycleState(
                isEnabled = true,
                season = CycleSeason.CLASSIC,
                cycleDay = 18,
                daysUntilNextPeriod = null,
                isOnPeriod = false
            ),
            irregularMode = true
        )
        assertEquals("Manual rhythm — pick how today feels below", irregularSubtitle)
    }

    @Test
    fun `seasonal adaptation flags are always false when cycle mode or auto adapt is off`() {
        val restState = CycleState(isEnabled = true, season = CycleSeason.REST_HEARTH, isOnPeriod = true)
        val bloomState = CycleState(isEnabled = true, season = CycleSeason.FULL_BLOOM)
        val pmsState = CycleState(isEnabled = true, season = CycleSeason.SOFT_DUSK, isLateLutealPms = true)
        val offState = CycleState(isEnabled = false, season = CycleSeason.REST_HEARTH, isOnPeriod = true, isLateLutealPms = true)

        assertFalse(SeasonalAdaptationHelper.shouldSpotlightBreather(offState, autoAdapt = true))
        assertFalse(SeasonalAdaptationHelper.shouldHighlightSteps(offState, autoAdapt = true))
        assertFalse(SeasonalAdaptationHelper.shouldSuggestGentleExhale(offState, autoAdapt = true))

        assertFalse(SeasonalAdaptationHelper.shouldSpotlightBreather(restState, autoAdapt = false))
        assertFalse(SeasonalAdaptationHelper.shouldHighlightSteps(bloomState, autoAdapt = false))
        assertFalse(SeasonalAdaptationHelper.shouldSuggestGentleExhale(pmsState, autoAdapt = false))

        assertTrue(SeasonalAdaptationHelper.shouldSpotlightBreather(restState, autoAdapt = true))
        assertTrue(SeasonalAdaptationHelper.shouldSpotlightBreather(pmsState, autoAdapt = true))
        assertTrue(SeasonalAdaptationHelper.shouldHighlightSteps(bloomState, autoAdapt = true))
        assertTrue(SeasonalAdaptationHelper.shouldSuggestGentleExhale(restState, autoAdapt = true))
        assertTrue(SeasonalAdaptationHelper.shouldSuggestGentleExhale(pmsState, autoAdapt = true))
        assertFalse(SeasonalAdaptationHelper.shouldSuggestGentleExhale(bloomState, autoAdapt = true))
    }

    @Test
    fun `filterTicketsForSeason matches phase tags and falls back safely`() {
        val restTicket = ActivityTicketEntity(id = 1, title = "Warm tea", iconKey = "tea", suggestedMinutes = 10, colorToken = "rose", seasonTagsCsv = "REST,LOW_ENERGY")
        val freshTicket = ActivityTicketEntity(id = 2, title = "Sketch idea", iconKey = "task", suggestedMinutes = 15, colorToken = "sage", seasonTagsCsv = "FRESH_ENERGY,SOCIAL")
        val anyTicket = ActivityTicketEntity(id = 3, title = "Sit quietly", iconKey = "rest", suggestedMinutes = null, colorToken = "slate", seasonTagsCsv = "ANY")
        val all = listOf(freshTicket, anyTicket, restTicket)

        val restFiltered = SeasonalAdaptationHelper.filterTicketsForSeason(all, CycleSeason.REST_HEARTH, isLateLutealPms = false)
        assertEquals(listOf("Warm tea"), restFiltered.map { it.title })

        val freshFiltered = SeasonalAdaptationHelper.filterTicketsForSeason(all, CycleSeason.FRESH_SHEET, isLateLutealPms = false)
        assertEquals(listOf("Sketch idea", "Sit quietly"), freshFiltered.map { it.title })

        val emptyFallback = SeasonalAdaptationHelper.filterTicketsForSeason(listOf(freshTicket), CycleSeason.REST_HEARTH, isLateLutealPms = false)
        assertEquals(listOf("Sketch idea"), emptyFallback.map { it.title })
    }

    @Test
    fun `sortCalmPhrasesForSeason floats low-energy boundary first in rest and soft dusk`() {
        val generic = KeepsakeNoteEntity(id = 1, category = "CALM_PHRASE", triggerTitle = "Short pause", body = "Give me a minute to catch my breath.")
        val boundary = KeepsakeNoteEntity(id = 2, category = "CALM_PHRASE", triggerTitle = "Low-energy boundary", body = "I'm low on energy and extra sensitive today. Let's pause and talk gently later.")
        val list = listOf(generic, boundary)

        val inRest = SeasonalAdaptationHelper.sortCalmPhrasesForSeason(list, CycleSeason.REST_HEARTH, isLateLutealPms = false)
        assertEquals(boundary.id, inRest.first().id)

        val inDusk = SeasonalAdaptationHelper.sortCalmPhrasesForSeason(list, CycleSeason.SOFT_DUSK, isLateLutealPms = true)
        assertEquals(boundary.id, inDusk.first().id)

        val inBloom = SeasonalAdaptationHelper.sortCalmPhrasesForSeason(list, CycleSeason.FULL_BLOOM, isLateLutealPms = false)
        assertEquals(generic.id, inBloom.first().id)
    }

    @Test
    fun `pattern memory shows placeholder with fewer than two cycles and kind observations with two or more`() {
        val singleCycle = CyclePatternAnalyzer.analyze(
            cycleLogs = listOf(CycleLogEntity(id = 1, startEpochDay = today - 10L, isActive = true)),
            comfortLogs = emptyList(),
            checks = emptyList(),
            records = emptyList(),
            completions = emptyList(),
            sessions = emptyList(),
            todayEpochDay = today
        )
        assertFalse(singleCycle.hasEnoughCycles)
        assertEquals(listOf(CyclePatternAnalyzer.PLACEHOLDER_MESSAGE), singleCycle.observations)

        val recentStartMs = CycleDateUtils.epochDayToMillis(today - 3L)
        val twoCycles = CyclePatternAnalyzer.analyze(
            cycleLogs = listOf(
                CycleLogEntity(id = 1, startEpochDay = today - 31L, endEpochDay = today - 27L, isActive = false),
                CycleLogEntity(id = 2, startEpochDay = today - 3L, isActive = true)
            ),
            comfortLogs = listOf(
                DailyComfortLogEntity(epochDay = today - 33L, comfortTagsCsv = "Cramps,Sleepy"),
                DailyComfortLogEntity(epochDay = today - 5L, comfortTagsCsv = "Tender")
            ),
            checks = listOf(
                ThoughtCheckEntity(
                    id = 1,
                    createdAt = recentStartMs,
                    situation = "Quiet evening",
                    automaticThought = "I should be doing more",
                    assumingWithoutEvidence = "Yes",
                    necessarilyTrue = "No",
                    alternativeThought = "Rest is okay tonight",
                    cycleDay = 1,
                    cycleSeason = CycleSeason.REST_HEARTH.name
                )
            ),
            records = emptyList(),
            completions = listOf(
                ActivityCompletionEntity(
                    id = 1,
                    ticketId = 1,
                    ticketTitle = "Warm tea",
                    completedAt = recentStartMs,
                    flowerStickerKey = "rose",
                    cycleDay = 1,
                    cycleSeason = CycleSeason.REST_HEARTH.name
                ),
                ActivityCompletionEntity(
                    id = 2,
                    ticketId = 2,
                    ticketTitle = "Slow stretch",
                    completedAt = recentStartMs,
                    flowerStickerKey = "fern",
                    cycleDay = 2,
                    cycleSeason = CycleSeason.REST_HEARTH.name
                )
            ),
            sessions = listOf(
                RegulationSessionEntity(
                    id = 1,
                    createdAt = recentStartMs,
                    breathCyclesCompleted = 4,
                    outcome = "Calmer",
                    cycleDay = 1,
                    cycleSeason = CycleSeason.REST_HEARTH.name
                )
            ),
            todayEpochDay = today
        )
        assertTrue(twoCycles.hasEnoughCycles)
        assertTrue(twoCycles.observations.any { it.contains("heavier around 2 days before") })
        assertTrue(twoCycles.observations.any { it.contains("2 gentle steps on rest days") })
        assertTrue(twoCycles.observations.any { it.contains("2 quiet pauses during softer days") })
    }

    @Test
    fun `cycle reminder planner returns null when disabled irregular or missing dates and schedules future nudge when enabled`() {
        val enabledSettings = PaperfoldSettings(
            cycleModeEnabled = true,
            gentleUpcomingReminder = true,
            irregularCycleMode = false
        )
        val day10State = CycleState(
            isEnabled = true,
            season = CycleSeason.FRESH_SHEET,
            cycleDay = 10,
            avgCycleLength = 28,
            daysUntilNextPeriod = 19,
            isOnPeriod = false
        )

        assertNull(CycleReminderPlanner.computeTriggerMillis(enabledSettings.copy(cycleModeEnabled = false), day10State, 1_700_000_000_000L))
        assertNull(CycleReminderPlanner.computeTriggerMillis(enabledSettings.copy(gentleUpcomingReminder = false), day10State, 1_700_000_000_000L))
        assertNull(CycleReminderPlanner.computeTriggerMillis(enabledSettings.copy(irregularCycleMode = true), day10State, 1_700_000_000_000L))
        assertNull(CycleReminderPlanner.computeTriggerMillis(enabledSettings, day10State.copy(daysUntilNextPeriod = null), 1_700_000_000_000L))

        val now = 1_700_000_000_000L
        val trigger = CycleReminderPlanner.computeTriggerMillis(enabledSettings, day10State, now)
        assertTrue(trigger != null && trigger > now)

        // Already inside late luteal (3 days left) should roll to next cycle smoothly
        val lateLutealState = day10State.copy(cycleDay = 26, daysUntilNextPeriod = 3, isLateLutealPms = true)
        val nextCycleTrigger = CycleReminderPlanner.computeTriggerMillis(enabledSettings, lateLutealState, now)
        assertTrue(nextCycleTrigger != null && nextCycleTrigger > trigger!!)
    }
}
