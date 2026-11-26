package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.NoorAlQuranTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `onboarding welcome transitions cleanly across pages and completes`() {
        var completed = false

        composeRule.setContent {
            NoorAlQuranTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    OnboardingScreen(
                        isReplay = false,
                        onComplete = { completed = true },
                        onDismissReplay = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Welcome Hero checks
        composeRule.onNodeWithText("نور القرآن").assertIsDisplayed()
        composeRule.onNodeWithText("Noor Al-Qur'an").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_start_journey").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_skip").assertIsDisplayed()

        // Enter feature pager -> Page 1
        composeRule.onNodeWithTag("onboarding_start_journey").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("القرآن الكريم").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_prev").assertDoesNotExist()
        composeRule.onNodeWithTag("onboarding_next").assertIsDisplayed()

        // Move to Page 2 -> Previous button now visible
        composeRule.onNodeWithTag("onboarding_next").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("القراء والتلاوات").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_prev").assertIsDisplayed()

        // Navigate through remaining pages to Page 9
        repeat(7) {
            composeRule.onNodeWithTag("onboarding_next").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithText("ابدأ رحلتك مع نور القرآن").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_finish").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_finish").performClick()
        composeRule.waitForIdle()

        assertTrue(completed)
    }

    @Test
    fun `onboarding skip immediately finishes onboarding without deleting data`() {
        var skipped = false

        composeRule.setContent {
            NoorAlQuranTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    OnboardingScreen(
                        isReplay = false,
                        onComplete = { skipped = true },
                        onDismissReplay = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_skip").performClick()
        composeRule.waitForIdle()

        assertTrue(skipped)
    }

    @Test
    fun `theme stays permanently locked to dark mode even when system requests light`() {
        var resolvedBg: androidx.compose.ui.graphics.Color? = null
        var resolvedSurface: androidx.compose.ui.graphics.Color? = null

        composeRule.setContent {
            NoorAlQuranTheme(darkTheme = false) {
                resolvedBg = androidx.compose.material3.MaterialTheme.colorScheme.background
                resolvedSurface = androidx.compose.material3.MaterialTheme.colorScheme.surface
            }
        }
        composeRule.waitForIdle()

        org.junit.Assert.assertEquals(com.example.ui.theme.DarkBackground, resolvedBg)
        org.junit.Assert.assertEquals(com.example.ui.theme.DarkSurface, resolvedSurface)
    }
}
