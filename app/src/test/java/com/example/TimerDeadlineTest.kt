package com.example

import com.example.data.computeRemainingTimerSeconds
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerDeadlineTest {

    @Test
    fun `returns zero immediately after phone locked past 15 minute timer`() {
        val startElapsed = 10_000L
        val startEpoch = 1_700_000_000_000L
        val endElapsed = startElapsed + 15 * 60 * 1000L
        val endEpoch = startEpoch + 15 * 60 * 1000L

        val afterLockElapsed = startElapsed + 15 * 60 * 1000L + 500L
        val afterLockEpoch = startEpoch + 15 * 60 * 1000L + 500L

        assertEquals(
            0,
            computeRemainingTimerSeconds(endElapsed, endEpoch, afterLockElapsed, afterLockEpoch)
        )
    }

    @Test
    fun `tracks exact remaining seconds while phone slept for 4 minutes`() {
        val startElapsed = 50_000L
        val startEpoch = 1_700_000_000_000L
        val endElapsed = startElapsed + 15 * 60 * 1000L
        val endEpoch = startEpoch + 15 * 60 * 1000L

        val afterSleepElapsed = startElapsed + 4 * 60 * 1000L
        val afterSleepEpoch = startEpoch + 4 * 60 * 1000L

        assertEquals(
            11 * 60,
            computeRemainingTimerSeconds(endElapsed, endEpoch, afterSleepElapsed, afterSleepEpoch)
        )
    }

    @Test
    fun `falls back to wall clock epoch after device reboot resets elapsedRealtime`() {
        val startElapsed = 900_000_000L
        val startEpoch = 1_700_000_000_000L
        val endElapsed = startElapsed + 15 * 60 * 1000L
        val endEpoch = startEpoch + 15 * 60 * 1000L

        // Simulated reboot: elapsedRealtime jumped back to 20s while wall clock advanced 10 min
        val afterRebootElapsed = 20_000L
        val afterRebootEpoch = startEpoch + 10 * 60 * 1000L

        assertEquals(
            5 * 60,
            computeRemainingTimerSeconds(endElapsed, endEpoch, afterRebootElapsed, afterRebootEpoch)
        )
    }

    @Test
    fun `rounds partial remaining second upward cleanly`() {
        val remaining = computeRemainingTimerSeconds(
            endElapsedMs = 10_150L,
            endEpochMs = 1_700_000_010_150L,
            nowElapsedMs = 10_000L,
            nowEpochMs = 1_700_000_010_000L
        )
        assertEquals(1, remaining)
    }
}
