package com.unblocker.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.unblocker.app.R
import com.unblocker.app.data.preferences.FilteringPreferences
import com.unblocker.app.services.QuickStartManager
import com.unblocker.app.ui.adaptive.ProvideAdaptiveWindow
import com.unblocker.app.ui.settings.SettingsScreen
import com.unblocker.app.ui.theme.UnblockerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumentation layout tests at 360 dp, 600 dp, and 840 dp container widths verifying
 * NavigationRail vs FloatingPillNavBar and single-pane vs two-pane Settings (WP-52).
 */
@RunWith(AndroidJUnit4::class)
class AdaptiveWidthLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mainScreenUsesFloatingPillAt360AndNavigationRailAt600And840() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)

        composeRule.setContent {
            UnblockerTheme {
                Box(modifier = Modifier.size(360.dp, 720.dp)) {
                    ProvideAdaptiveWindow {
                        MainScreen(preferences = prefs, quickStartManager = qsm)
                    }
                }
            }
        }
        composeRule.onNodeWithTag("compact_bottom_nav").assertIsDisplayed()

        composeRule.setContent {
            UnblockerTheme {
                Box(modifier = Modifier.size(600.dp, 720.dp)) {
                    ProvideAdaptiveWindow {
                        MainScreen(preferences = prefs, quickStartManager = qsm)
                    }
                }
            }
        }
        composeRule.onNodeWithTag("adaptive_nav_rail").assertIsDisplayed()

        composeRule.setContent {
            UnblockerTheme {
                Box(modifier = Modifier.size(840.dp, 720.dp)) {
                    ProvideAdaptiveWindow {
                        MainScreen(preferences = prefs, quickStartManager = qsm)
                    }
                }
            }
        }
        composeRule.onNodeWithTag("adaptive_nav_rail").assertIsDisplayed()
    }

    @Test
    fun settingsShowsTwoPaneListAndDetailAt600And840Dp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)

        for (width in listOf(600.dp, 840.dp)) {
            composeRule.setContent {
                UnblockerTheme {
                    Box(modifier = Modifier.size(width, 720.dp)) {
                        ProvideAdaptiveWindow {
                            SettingsScreen(
                                preferences = prefs,
                                quickStartManager = qsm,
                                onNavigateToExtensions = {},
                            )
                        }
                    }
                }
            }

            // Both the overview title and the default Protection detail toggle are visible together
            composeRule.onAllNodesWithText(context.getString(R.string.settings_title)).onFirst().assertIsDisplayed()
            composeRule
                .onAllNodesWithText(context.getString(R.string.settings_ad_blocking_title))
                .onFirst()
                .assertIsDisplayed()
        }
    }
}
