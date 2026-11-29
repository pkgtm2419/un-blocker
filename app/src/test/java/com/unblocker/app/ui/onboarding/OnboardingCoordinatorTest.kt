package com.unblocker.app.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import com.unblocker.app.data.model.ExtensionFilter
import com.unblocker.app.data.model.ExtensionPreset
import com.unblocker.app.data.model.FilterCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Unit tests for WP-41 onboarding state machine, process-death restore, and dynamic locale matching.
 */
class OnboardingCoordinatorTest {
    private val sampleRegional =
        listOf(
            ExtensionFilter(
                id = "fanboy_indian",
                name = "Fanboy's Indian filter",
                url = "https://example.com/indian.txt",
                category = FilterCategories.REGIONAL,
                description = "Specific ad and tracking filters for Indian websites",
                isEnabled = false,
            ),
            ExtensionFilter(
                id = "adguard_german",
                name = "AdGuard German filter",
                url = "https://example.com/german.txt",
                category = FilterCategories.REGIONAL,
                description = "Enables ad blocking on websites and apps in German language",
                isEnabled = false,
            ),
            ExtensionFilter(
                id = "easylist",
                name = "EasyList",
                url = "https://example.com/easylist.txt",
                category = FilterCategories.RECOMMENDED,
                description = "Primary filter list",
                isEnabled = true,
            ),
        )

    @Test
    fun regionalMatcherSuggestsWithoutAutoEnablingAndIgnoresNonRegional() {
        val indianMatches = RegionalListMatcher.suggestForLocale(sampleRegional, Locale("hi", "IN"))
        assertEquals(listOf("fanboy_indian"), indianMatches.map { it.id })

        val germanMatches = RegionalListMatcher.suggestForLocale(sampleRegional, Locale("de", "DE"))
        assertEquals(listOf("adguard_german"), germanMatches.map { it.id })

        val englishUsMatches = RegionalListMatcher.suggestForLocale(sampleRegional, Locale.US)
        assertTrue(englishUsMatches.isEmpty())
    }

    @Test
    fun coordinatorSupportsStepProgressionProcessDeathRestoreAndSelections() {
        val savedState = SavedStateHandle()
        var appliedPreset: ExtensionPreset? = null
        var appliedRegional: Set<String> = emptySet()
        var skipped = false

        val coordinator =
            OnboardingCoordinator(
                savedStateHandle = savedState,
                defaultPreset = ExtensionPreset.RECOMMENDED,
                regionalSuggestions = sampleRegional.take(1),
                onApplyAndFinish = { preset, regional ->
                    appliedPreset = preset
                    appliedRegional = regional
                },
                onSkip = { skipped = true },
            )

        // Starts at PRIVACY_PROMISE, nothing pre-accepted in regional suggestions
        assertEquals(OnboardingStep.PRIVACY_PROMISE, coordinator.uiState.value.currentStep)
        assertFalse(coordinator.previousStep())
        assertTrue(
            coordinator.uiState.value.acceptedRegionalIds
                .isEmpty(),
        )

        // Advance to PRESET_PICKER and choose AGGRESSIVE + opt into fanboy_indian
        repeat(4) { coordinator.nextStep() }
        assertEquals(OnboardingStep.PRESET_PICKER, coordinator.uiState.value.currentStep)
        coordinator.selectPreset(ExtensionPreset.AGGRESSIVE)
        coordinator.toggleRegionalSuggestion("fanboy_indian", true)

        // Simulate process death & recreation with same SavedStateHandle
        val restored =
            OnboardingCoordinator(
                savedStateHandle = savedState,
                defaultPreset = ExtensionPreset.RECOMMENDED,
                regionalSuggestions = sampleRegional.take(1),
                onApplyAndFinish = { preset, regional ->
                    appliedPreset = preset
                    appliedRegional = regional
                },
                onSkip = { skipped = true },
            )

        assertEquals(OnboardingStep.PRESET_PICKER, restored.uiState.value.currentStep)
        assertEquals(ExtensionPreset.AGGRESSIVE, restored.uiState.value.selectedPreset)
        assertEquals(setOf("fanboy_indian"), restored.uiState.value.acceptedRegionalIds)

        // Finish remaining steps -> READY_TO_START within 7 taps total
        restored.nextStep()
        restored.nextStep()
        assertEquals(OnboardingStep.READY_TO_START, restored.uiState.value.currentStep)

        restored.completeOnboardingAndApplySelections()
        assertEquals(ExtensionPreset.AGGRESSIVE, appliedPreset)
        assertEquals(setOf("fanboy_indian"), appliedRegional)
        assertFalse(skipped)

        restored.skipOnboarding()
        assertTrue(skipped)
    }
}
