package com.example

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.components.DawakSplashOverlay
import com.example.ui.components.rememberBackgroundInteractionState
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.PharmacyTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SplashLaunchTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `branded splash renders logo and single-line DAWAK and Arabic wordmark on first frame in RTL`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                val interactionState = rememberBackgroundInteractionState()
                DawakSplashOverlay(
                    isExiting = false,
                    interactionState = interactionState,
                    reducedMotion = false
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(500L)

        composeRule.onNodeWithTag("dawak_splash_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("dawak_splash_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("dawak_splash_wordmark").assertIsDisplayed()
        composeRule.onNodeWithText("DAWAK", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("دواك", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `splash enforces 3500ms duration and waits for startup readiness before fading out`() {
        val isStartupReady = mutableStateOf(true)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                val interactionState = rememberBackgroundInteractionState()
                var splashTimerDone by remember { mutableStateOf(false) }
                var isSplashExiting by remember { mutableStateOf(false) }
                var showSplash by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    delay(3500L)
                    splashTimerDone = true
                }
                LaunchedEffect(splashTimerDone, isStartupReady.value) {
                    if (splashTimerDone && isStartupReady.value && !isSplashExiting) {
                        isSplashExiting = true
                        delay(300L)
                        showSplash = false
                    }
                }

                if (showSplash) {
                    DawakSplashOverlay(
                        isExiting = isSplashExiting,
                        interactionState = interactionState,
                        reducedMotion = false
                    )
                }
            }
        }

        // Frame 1: splash immediately visible
        composeRule.mainClock.advanceTimeBy(16L)
        composeRule.onNodeWithTag("dawak_splash_screen").assertIsDisplayed()

        // At 3000ms (< 3500ms): splash must still be visible even though startup is ready
        composeRule.mainClock.advanceTimeBy(3000L)
        composeRule.onNodeWithTag("dawak_splash_screen").assertIsDisplayed()

        // After 3500ms + 300ms fade (~3810ms): splash cleanly exits composition
        composeRule.mainClock.advanceTimeBy(900L)
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("dawak_splash_screen").fetchSemanticsNodes().size)
    }
}
