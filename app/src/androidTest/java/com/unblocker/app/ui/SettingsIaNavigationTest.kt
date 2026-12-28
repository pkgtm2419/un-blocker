package com.unblocker.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.unblocker.app.R
import com.unblocker.app.data.preferences.FilteringPreferences
import com.unblocker.app.services.QuickStartManager
import com.unblocker.app.ui.settings.OnDeviceLearningCard
import com.unblocker.app.ui.settings.SettingsScreen
import com.unblocker.app.ui.theme.UnblockerTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI instrumentation test verifying searchable Settings overview, section drilldown, and initialSection routing (WP-13).
 */
@RunWith(AndroidJUnit4::class)
class SettingsIaNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun searchFiltersGroupsAndOpensSectionDetail() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)

        composeRule.setContent {
            UnblockerTheme {
                SettingsScreen(
                    preferences = prefs,
                    quickStartManager = qsm,
                    onNavigateToExtensions = {},
                )
            }
        }

        val searchHint = context.getString(R.string.settings_search_placeholder)
        val privacyTitle = context.getString(R.string.settings_section_privacy_title)
        val pauseLogging = context.getString(R.string.settings_pause_logging_title)
        val backDesc = context.getString(R.string.action_back)

        composeRule.onNodeWithText(searchHint).performTextInput("privacy")
        composeRule.onNodeWithText(privacyTitle).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(pauseLogging).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(backDesc).performClick()
        composeRule.onNodeWithText(context.getString(R.string.settings_title)).assertIsDisplayed()
    }

    @Test
    fun initialSectionDeepLinkOpensSectionDirectly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)

        composeRule.setContent {
            UnblockerTheme {
                SettingsScreen(
                    preferences = prefs,
                    quickStartManager = qsm,
                    initialSection = "automation",
                    onNavigateToExtensions = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_auto_boot_title)).assertIsDisplayed()
    }

    @Test
    fun tappingFiltersSectionNavigatesDirectlyToExtensions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)
        var navigatedToExtensions = false

        composeRule.setContent {
            UnblockerTheme {
                SettingsScreen(
                    preferences = prefs,
                    quickStartManager = qsm,
                    onNavigateToExtensions = { navigatedToExtensions = true },
                )
            }
        }

        val filtersTitle = context.getString(R.string.settings_section_filters_title)
        composeRule.onNodeWithText(filtersTitle).assertIsDisplayed().performClick()

        assertTrue(navigatedToExtensions)
    }

    @Test
    fun tappingLearningSectionNavigatesDirectlyToStatistics() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)
        var navigatedToStatistics = false

        composeRule.setContent {
            UnblockerTheme {
                SettingsScreen(
                    preferences = prefs,
                    quickStartManager = qsm,
                    onNavigateToExtensions = {},
                    onNavigateToStatistics = { navigatedToStatistics = true },
                )
            }
        }

        val learningTitle = context.getString(R.string.settings_section_learning_title)
        composeRule.onNodeWithText(learningTitle).assertIsDisplayed().performClick()

        assertTrue(navigatedToStatistics)
    }

    @Test
    fun onDeviceLearningCardDisplaysAgeAndTogglesBreakageWithoutStatsButton() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var latestBreakage = true

        composeRule.setContent {
            UnblockerTheme {
                var breakage by remember { mutableStateOf(true) }
                OnDeviceLearningCard(
                    daysSinceInstall = 4,
                    blockAnalyticsBreakage = breakage,
                    onBlockAnalyticsBreakageChanged = { enabled ->
                        breakage = enabled
                        latestBreakage = enabled
                    },
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_learning_age, 4)).assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.settings_stats_open_button))
            .assertDoesNotExist()

        composeRule
            .onNodeWithText(context.getString(R.string.settings_learning_breakage_title))
            .assertIsDisplayed()
        composeRule
            .onNode(isToggleable())
            .assertIsOn()
            .performClick()

        assertFalse(latestBreakage)
    }
}
