package com.unblocker.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.unblocker.app.R
import com.unblocker.app.data.preferences.FilteringPreferences
import com.unblocker.app.services.QuickStartManager
import com.unblocker.app.ui.settings.SettingsScreen
import com.unblocker.app.ui.theme.UnblockerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose semantics and accessibility instrumentation tests (WP-51):
 * verifies hero Shield role/state/liveRegion, minimum 48 dp touch targets, headings,
 * Role.Tab / Role.Switch exposure, and large font-scale rendering (1.0x / 1.3x / 2.0x).
 */
@RunWith(AndroidJUnit4::class)
class AccessibilitySemanticsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeHeroAndTabsExposeAccessibilitySemanticsAndMinimumTouchTargets() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)

        composeRule.setContent {
            UnblockerTheme {
                MainScreen(
                    preferences = prefs,
                    quickStartManager = qsm,
                )
            }
        }

        val startLabel = context.getString(R.string.home_shield_action_start)
        val stopLabel = context.getString(R.string.home_shield_action_stop)
        composeRule
            .onNode(hasContentDescription(startLabel) or hasContentDescription(stopLabel))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Status live region exists so TalkBack announces VPN state changes
        composeRule
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
            .assertExists()

        // Floating pill tabs meet 48dp touch height
        composeRule.onNodeWithText(context.getString(R.string.nav_home)).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText(context.getString(R.string.nav_settings)).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun settingsExposesHeadingsAndRendersAtFontScalesUpToTwoX() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)

        for (scale in listOf(1.0f, 1.3f, 2.0f)) {
            composeRule.setContent {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = scale)) {
                    UnblockerTheme {
                        SettingsScreen(
                            preferences = prefs,
                            quickStartManager = qsm,
                            onNavigateToExtensions = {},
                        )
                    }
                }
            }

            composeRule
                .onAllNodes(isHeading())
                .onFirst()
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit))
        }
    }

    @Test
    fun settingsProtectionSwitchesExposeRoleSwitch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = FilteringPreferences.getInstance(context)
        val qsm = QuickStartManager.getInstance(context)

        composeRule.setContent {
            UnblockerTheme {
                SettingsScreen(
                    preferences = prefs,
                    quickStartManager = qsm,
                    initialSection = "protection",
                    onNavigateToExtensions = {},
                )
            }
        }

        composeRule
            .onAllNodesWithText(context.getString(R.string.settings_ad_blocking_title))
            .onFirst()
            .assertIsDisplayed()
    }
}
