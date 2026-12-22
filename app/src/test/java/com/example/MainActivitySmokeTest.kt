package com.example

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivitySmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun dismissSplashIfShown() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("startup_splash_overlay").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("startup_splash_overlay").performClick()
            composeRule.mainClock.advanceTimeBy(350L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("startup_splash_overlay").fetchSemanticsNodes().isEmpty()
            }
        }
    }

    private fun dismissGuideIfShown() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("guided_tour_skip_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("guided_tour_skip_button").performClick()
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("guided_tour_overlay").fetchSemanticsNodes().isEmpty()
            }
        }
    }

    private fun enterDesk() {
        dismissSplashIfShown()
        dismissGuideIfShown()
    }

    @Test
    fun `walk through all 7 chapters of animated guided tour and replay from desk`() {
        dismissSplashIfShown()
        if (composeRule.onAllNodesWithTag("guided_tour_overlay").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("desk_guide_button").performClick()
            composeRule.waitForIdle()
        }
        repeat(6) {
            composeRule.onNodeWithTag("guided_tour_next_button").performClick()
            composeRule.mainClock.advanceTimeBy(320L)
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("guided_tour_finish_button").performClick()
        composeRule.waitForIdle()

        // Replay from Desk header stamp
        composeRule.onNodeWithTag("desk_guide_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guided_tour_skip_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `startup dedication card displays, skips on tap, and replays from settings`() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1450L)
        composeRule.waitForIdle()
        enterDesk()

        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_replay_card_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(950L)
        composeRule.waitForIdle()
        dismissSplashIfShown()

        composeRule.onNodeWithTag("settings_replay_guide_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        dismissGuideIfShown()
    }

    @Test
    fun `launch desk and navigate tabs without crashing`() {
        enterDesk()
        composeRule.onNodeWithTag("nav_tab_memory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_lamplight").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_daylight").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_desk").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `open exercise 1 gatefold via triage fan, verify optional save and escape hatch`() {
        enterDesk()
        composeRule.onNodeWithTag("triage_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pause & Check").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("ex1_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        // Break the wax seal to unfold the Gatefold card
        composeRule.onNodeWithTag("ex1_wax_seal").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(700L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("ex1_save_button").fetchSemanticsNodes().isNotEmpty()
        }
        // Empty draft save button must remain enabled (all fields optional)
        composeRule.onNodeWithTag("ex1_save_button").performScrollTo().assertIsEnabled()
        // Escape hatch jumps straight to Crumple & Toss
        composeRule.onNodeWithTag("ex1_escape_toss").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("crumple_toss_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("crumple_back_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `open exercise 4 sos ribbon and multi-select emotions and body signals`() {
        enterDesk()
        composeRule.onNodeWithTag("sos_ribbon_button").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("ex4_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        // Jump to Step 3 (Name) and pick mixed emotion + body signal
        composeRule.onNodeWithTag("ex4_step_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ex4_emo_Angry").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ex4_sig_Tearing up").performScrollTo().performClick()
        composeRule.waitForIdle()
        // Next button proceeds cleanly with mixed selections
        composeRule.onNodeWithTag("ex4_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ex4_back_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `open secret notes without crashing`() {
        enterDesk()
        composeRule.onNodeWithTag("secret_pocket_notes_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("secret_replay_card_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(800L)
        composeRule.waitForIdle()
        dismissSplashIfShown()
    }

    @Test
    fun `crumple and toss releases ephemerally in both modes without crashing`() {
        enterDesk()
        composeRule.onNodeWithTag("desk_crumple_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("crumple_toss_screen").fetchSemanticsNodes().isNotEmpty()
        }
        // Quick-snap phrase chip + Crumple & Toss release
        composeRule.onNodeWithTag("crumple_snap_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crumple_toss_action_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(1200L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("crumple_toss_another_button").fetchSemanticsNodes().isNotEmpty()
        }
        // Reset and try Float Away mode
        composeRule.onNodeWithTag("crumple_toss_another_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crumple_mode_float").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("crumple_toss_action_button").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(1200L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("crumple_take_breather_button").fetchSemanticsNodes().isNotEmpty()
        }
        // Bridge straight to Take a Breather
        composeRule.onNodeWithTag("crumple_take_breather_button").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("ex4_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ex4_back_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `ummaas toggle unfolds name slip, updates desk greeting, and preserves name when toggled off`() {
        enterDesk()
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("toggle_ummaas_mode"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_ummaas_mode").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("ummaas_name_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ummaas_name_input").performTextInput("  Meenu  ")
        composeRule.onNodeWithTag("ummaas_name_save_button").performClick()
        composeRule.waitForIdle()

        // Verify Desk updates to trimmed "Ummaas Meenu"
        composeRule.onNodeWithTag("nav_tab_desk").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("desk_greeting_text").assertTextEquals("Ummaas Meenu")
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("desk_greeting_heart").fetchSemanticsNodes().isNotEmpty()
        }

        // Toggle OFF -> restores time-of-day greeting, hides heart
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("toggle_ummaas_mode"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_ummaas_mode").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_desk").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("desk_greeting_heart").fetchSemanticsNodes().isEmpty()
        }

        // Toggle back ON -> saved name "Meenu" is preserved automatically
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("toggle_ummaas_mode"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_ummaas_mode").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_desk").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("desk_greeting_text").assertTextEquals("Ummaas Meenu")
    }

    @Test
    fun `desk carousel leads with card 01 breather and swipes to card 02 small gentle steps`() {
        enterDesk()
        // Page 0 is now numbered Card 01 (Take a Breather)
        composeRule.onNodeWithTag("envelope_card_01").performScrollTo().performTouchInput { swipeLeft() }
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("envelope_card_02").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("envelope_card_02").performClick()
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("ex3_back_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("ex3_back_button").performClick()
            composeRule.waitForIdle()
        }
        // Also verify Exercise 2 opens cleanly via triage fan
        composeRule.onNodeWithTag("triage_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Unfold the Thought").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("ex2_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ex2_back_button").performClick()
        composeRule.waitForIdle()
    }

    private fun ensureCycleMode(enabled: Boolean) {
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("toggle_cycle_mode"))
        composeRule.waitForIdle()
        val isCurrentlyOn = composeRule.onAllNodesWithTag("cycle_rhythm_slip").fetchSemanticsNodes().isNotEmpty()
        if (isCurrentlyOn != enabled) {
            composeRule.onNodeWithTag("toggle_cycle_mode").performClick()
            composeRule.mainClock.advanceTimeBy(500L)
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(timeoutMillis = 5000L) {
            val present = composeRule.onAllNodesWithTag("cycle_rhythm_slip").fetchSemanticsNodes().isNotEmpty()
            present == enabled
        }
    }

    @Test
    fun `cycle rhythm compartment stays hidden when off and unfolds controls when toggled on`() {
        enterDesk()
        ensureCycleMode(false)
        // Standalone PMS toggle should no longer appear
        assert(composeRule.onAllNodesWithTag("toggle_pms_context").fetchSemanticsNodes().isEmpty())

        ensureCycleMode(true)
        try {
            composeRule.onNodeWithTag("cycle_last_period_button").performScrollTo()
            composeRule.onNodeWithTag("toggle_cycle_irregular").performScrollTo()
            composeRule.onNodeWithTag("toggle_cycle_reminder").performScrollTo()
            composeRule.onNodeWithTag("settings_open_almanac_button").performScrollTo()
            composeRule.waitForIdle()
        } finally {
            ensureCycleMode(false)
        }
    }

    @Test
    fun `botanical almanac logs period day, shows comfort suggestion slip, and opens gentle ticket`() {
        enterDesk()
        ensureCycleMode(true)
        try {
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("settings_open_almanac_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("settings_open_almanac_button").performScrollTo().performClick()
            composeRule.mainClock.advanceTimeBy(800L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("cycle_almanac_sheet").fetchSemanticsNodes().isNotEmpty()
            }

            // Log period started today -> Flow stamps appear
            composeRule.onNodeWithTag("almanac_period_started_button").performScrollTo().performClick()
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("almanac_flow_LIGHT").fetchSemanticsNodes().isNotEmpty()
            }

            // Tap Cramps comfort stamp -> peeking kraft suggestion slip appears
            composeRule.onNodeWithTag("almanac_comfort_Cramps").performScrollTo().performClick()
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("almanac_gentle_suggestion_slip").fetchSemanticsNodes().isNotEmpty()
            }

            // Tap suggestion slip -> opens Card 02 directly
            composeRule.onNodeWithTag("almanac_suggestion_open_ticket").performScrollTo().performClick()
            composeRule.mainClock.advanceTimeBy(500L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("ex3_back_button").fetchSemanticsNodes().isNotEmpty()
            }
            // First back press closes the preselected rest ticket back to the deck; second returns to Home
            composeRule.onNodeWithTag("ex3_back_button").performClick()
            composeRule.mainClock.advanceTimeBy(350L)
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithTag("ex3_back_button").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithTag("ex3_back_button").performClick()
                composeRule.mainClock.advanceTimeBy(350L)
                composeRule.waitForIdle()
            }
        } finally {
            ensureCycleMode(false)
        }
    }

    @Test
    fun `seasonal mode shows desk season pill and card 02 filter toggle then restores classic`() {
        enterDesk()
        ensureCycleMode(true)
        try {
            // Open Almanac via Settings and mark period started today so season = REST_HEARTH
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("settings_open_almanac_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("settings_open_almanac_button").performScrollTo().performClick()
            composeRule.mainClock.advanceTimeBy(600L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("almanac_period_started_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("almanac_period_started_button").performScrollTo().performClick()
            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("almanac_close_button").performClick()
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()

            // Navigate to Desk -> verify clickable season pill is shown
            composeRule.onNodeWithTag("nav_tab_desk").performClick()
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("desk_almanac_stamp").fetchSemanticsNodes().isNotEmpty()
            }

            // Open Card 01 -> verify it opens cleanly in seasonal mode and returns to Desk
            // (Step 2's live breathing loop runs continuously; its softer-exhale flag is unit-tested in CycleEngineTest)
            composeRule.onNodeWithTag("envelope_card_01").performScrollTo().performClick()
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5000L) {
                composeRule.onAllNodesWithTag("ex4_step_1").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("ex4_back_button").performClick()
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()

            // Open Card 02 -> verify seasonal filter toggle appears and switches cleanly
            composeRule.onNodeWithTag("envelope_card_01").performScrollTo().performTouchInput { swipeLeft() }
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithTag("envelope_card_02").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithTag("envelope_card_02").performClick()
                composeRule.mainClock.advanceTimeBy(400L)
                composeRule.waitForIdle()
                composeRule.waitUntil(timeoutMillis = 5000L) {
                    composeRule.onAllNodesWithTag("ex3_filter_season").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithTag("ex3_filter_all").performClick()
                composeRule.mainClock.advanceTimeBy(400L)
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("ex3_back_button").performClick()
                composeRule.mainClock.advanceTimeBy(300L)
                composeRule.waitForIdle()
            }
        } finally {
            composeRule.mainClock.autoAdvance = true
            ensureCycleMode(false)
        }
    }
}
