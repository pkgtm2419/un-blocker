package com.unblocker.app.ui.onboarding

import android.content.Context
import android.net.VpnService
import android.os.Build
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.unblocker.app.data.model.ExtensionFilter
import com.unblocker.app.data.model.ExtensionPreset
import com.unblocker.app.data.preferences.FilteringPreferences
import com.unblocker.app.data.repository.ExtensionRepository
import com.unblocker.app.services.HardeningPosture
import com.unblocker.app.services.SystemHardeningChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import javax.inject.Inject

/**
 * Sequential stages in the 7-step guided onboarding flow (WP-41 / F41).
 */
enum class OnboardingStep {
    PRIVACY_PROMISE,
    VPN_CONSENT,
    NOTIFICATIONS,
    BATTERY_OPTIMIZATION,
    PRESET_PICKER,
    HARDENING_CHECK,
    READY_TO_START,
}

/**
 * UI state backing [OnboardingScreen] across configuration changes and process death.
 *
 * @property currentStep Active step in [OnboardingStep.entries].
 * @property vpnConsentGranted Whether system VPN consent has already been granted.
 * @property notificationsGranted Whether notification runtime permission is granted (or not needed pre-API 33).
 * @property hardeningPosture Current battery optimization and Private DNS diagnostic snapshot.
 * @property selectedPreset User-chosen curated preset, defaulting to [ExtensionPreset.RECOMMENDED].
 * @property suggestedRegionalLists Regional catalog entries matching the device locale (suggest-only).
 * @property acceptedRegionalIds Subset of [suggestedRegionalLists] explicitly opted-in by the user.
 */
data class OnboardingUiState(
    val currentStep: OnboardingStep = OnboardingStep.PRIVACY_PROMISE,
    val vpnConsentGranted: Boolean = false,
    val notificationsGranted: Boolean = true,
    val hardeningPosture: HardeningPosture =
        HardeningPosture(
            isBatteryOptimizationIgnored = false,
            isPrivateDnsActive = false,
            privateDnsServerName = null,
            manufacturer = Build.MANUFACTURER.orEmpty(),
        ),
    val selectedPreset: ExtensionPreset = ExtensionPreset.RECOMMENDED,
    val suggestedRegionalLists: List<ExtensionFilter> = emptyList(),
    val acceptedRegionalIds: Set<String> = emptySet(),
)

/**
 * Pure Kotlin state-machine coordinator for onboarding step transitions, [SavedStateHandle]
 * process-death restoration, and user preset/regional choices (WP-41 / F41).
 */
class OnboardingCoordinator(
    private val savedStateHandle: SavedStateHandle,
    defaultPreset: ExtensionPreset,
    regionalSuggestions: List<ExtensionFilter>,
    private val onApplyAndFinish: (preset: ExtensionPreset, regionalIds: Set<String>) -> Unit,
    private val onSkip: () -> Unit,
) {
    private val _uiState = MutableStateFlow(buildInitialState(defaultPreset, regionalSuggestions))

    /** Current onboarding step, permission posture, preset selection, and regional suggestions. */
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private fun buildInitialState(
        defaultPreset: ExtensionPreset,
        regionalSuggestions: List<ExtensionFilter>,
    ): OnboardingUiState {
        val savedOrdinal = savedStateHandle.get<Int>(KEY_STEP_ORDINAL) ?: 0
        val step = OnboardingStep.entries.getOrElse(savedOrdinal) { OnboardingStep.PRIVACY_PROMISE }
        val savedPresetName = savedStateHandle.get<String>(KEY_SELECTED_PRESET)
        val preset =
            savedPresetName?.let { runCatching { ExtensionPreset.valueOf(it) }.getOrNull() }
                ?: defaultPreset
        val acceptedRegional = savedStateHandle.get<ArrayList<String>>(KEY_ACCEPTED_REGIONAL)?.toSet() ?: emptySet()
        return OnboardingUiState(
            currentStep = step,
            selectedPreset = preset,
            suggestedRegionalLists = regionalSuggestions,
            acceptedRegionalIds = acceptedRegional,
        )
    }

    /** Updates observed permission and hardening posture fields. */
    fun updatePosture(
        vpnConsentGranted: Boolean,
        notificationsGranted: Boolean,
        hardeningPosture: HardeningPosture? = null,
    ) {
        _uiState.update { state ->
            state.copy(
                vpnConsentGranted = vpnConsentGranted,
                notificationsGranted = notificationsGranted,
                hardeningPosture = hardeningPosture ?: state.hardeningPosture,
            )
        }
    }

    /** Advances to the next onboarding step, or stays at [OnboardingStep.READY_TO_START]. */
    fun nextStep() {
        val entries = OnboardingStep.entries
        val nextOrdinal = (_uiState.value.currentStep.ordinal + 1).coerceAtMost(entries.lastIndex)
        setStep(entries[nextOrdinal])
    }

    /** Moves to the previous onboarding step; returns false if already at step 0. */
    fun previousStep(): Boolean {
        val current = _uiState.value.currentStep.ordinal
        if (current <= 0) return false
        setStep(OnboardingStep.entries[current - 1])
        return true
    }

    /** Navigates directly to [step] and persists step ordinal in [SavedStateHandle]. */
    fun setStep(step: OnboardingStep) {
        savedStateHandle[KEY_STEP_ORDINAL] = step.ordinal
        _uiState.update { it.copy(currentStep = step) }
    }

    /** Records user choice of curated [preset] in [SavedStateHandle]. */
    fun selectPreset(preset: ExtensionPreset) {
        savedStateHandle[KEY_SELECTED_PRESET] = preset.name
        _uiState.update { it.copy(selectedPreset = preset) }
    }

    /** Toggles explicit opt-in for a locale-suggested regional list [extensionId]. */
    fun toggleRegionalSuggestion(
        extensionId: String,
        enabled: Boolean,
    ) {
        _uiState.update { state ->
            val updated =
                if (enabled) {
                    state.acceptedRegionalIds + extensionId
                } else {
                    state.acceptedRegionalIds - extensionId
                }
            savedStateHandle[KEY_ACCEPTED_REGIONAL] = ArrayList(updated)
            state.copy(acceptedRegionalIds = updated)
        }
    }

    /** Applies chosen preset + opted-in regional lists and invokes completion callback. */
    fun completeOnboardingAndApplySelections() {
        val state = _uiState.value
        onApplyAndFinish(state.selectedPreset, state.acceptedRegionalIds)
    }

    /** Invokes skip callback without enabling or applying selections. */
    fun skipOnboarding() {
        onSkip()
    }

    companion object {
        private const val KEY_STEP_ORDINAL = "onboarding_step_ordinal"
        private const val KEY_SELECTED_PRESET = "onboarding_selected_preset"
        private const val KEY_ACCEPTED_REGIONAL = "onboarding_accepted_regional"
    }
}

/**
 * ViewModel wrapper delegating onboarding state management to [OnboardingCoordinator] (WP-41 / F41).
 */
@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        @param:ApplicationContext private val appContext: Context,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val preferences: FilteringPreferences by lazy { FilteringPreferences.getInstance(appContext) }
        private val repository: ExtensionRepository by lazy { ExtensionRepository.getInstance(appContext) }

        private val coordinator: OnboardingCoordinator =
            OnboardingCoordinator(
                savedStateHandle = savedStateHandle,
                defaultPreset = repository.appliedPreset.value ?: ExtensionPreset.RECOMMENDED,
                regionalSuggestions =
                    RegionalListMatcher.suggestForLocale(
                        repository.extensions.value,
                        Locale.getDefault(),
                    ),
                onApplyAndFinish = { preset, regionalIds ->
                    repository.applyPreset(preset)
                    for (regionalId in regionalIds) {
                        repository.toggleExtension(regionalId, true)
                    }
                    preferences.setOnboardingCompleted(true)
                },
                onSkip = {
                    preferences.setOnboardingCompleted(true)
                },
            )

        /** Current onboarding step, permission posture, preset selection, and regional suggestions. */
        val uiState: StateFlow<OnboardingUiState> = coordinator.uiState

        /** Refreshes VPN consent, notification grant, and battery/Private DNS posture. */
        fun refreshDevicePosture(
            vpnConsentGranted: Boolean? = null,
            notificationsGranted: Boolean? = null,
        ) {
            val vpnOk = vpnConsentGranted ?: runCatching { VpnService.prepare(appContext) == null }.getOrDefault(false)
            val notifOk =
                notificationsGranted
                    ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            appContext,
                            android.Manifest.permission.POST_NOTIFICATIONS,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    } else {
                        true
                    }
            val posture = runCatching { SystemHardeningChecker.checkPosture(appContext) }.getOrNull()
            coordinator.updatePosture(vpnOk, notifOk, posture)
        }

        /** Advances to the next onboarding step, or stays at [OnboardingStep.READY_TO_START]. */
        fun nextStep() = coordinator.nextStep()

        /** Moves to the previous onboarding step; returns false if already at step 0. */
        fun previousStep(): Boolean = coordinator.previousStep()

        /** Records user choice of curated [preset]. */
        fun selectPreset(preset: ExtensionPreset) = coordinator.selectPreset(preset)

        /** Toggles explicit opt-in for a locale-suggested regional list [extensionId]. */
        fun toggleRegionalSuggestion(
            extensionId: String,
            enabled: Boolean,
        ) = coordinator.toggleRegionalSuggestion(extensionId, enabled)

        /** Applies selected preset and regional lists and marks onboarding complete. */
        fun completeOnboardingAndApplySelections() = coordinator.completeOnboardingAndApplySelections()

        /** Marks onboarding complete without applying changes or starting protection. */
        fun skipOnboarding() = coordinator.skipOnboarding()
    }
