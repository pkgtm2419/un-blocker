package com.unblocker.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.unblocker.app.data.model.DefaultConfig
import com.unblocker.app.services.HealthCheckPolicy
import com.unblocker.app.services.NetworkTransportKind
import com.unblocker.app.services.TransportAutoPausePolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persisted policy mode. APPROVED_ONLY applies user overrides and allows otherwise unmatched hosts.
 */
enum class BlockingMode {
    SMART,
    APPROVED_ONLY,
}

/**
 * Persisted filtering tier consumed by the filtering policy; BASIC includes compatibility exceptions.
 */
enum class FilteringTier {
    BASIC,
    OPTIMAL,
    COMPLETE,
}

/**
 * Minimal preference boundary for controlling local query logging.
 */
interface FilteringPreferenceStore {
    /**
     * Whether capture of new local query log entries is paused.
     */
    val isQueryLoggingPaused: StateFlow<Boolean>

    /**
     * Persists the local query logging pause flag.
     *
     * @param paused Whether new log capture should be paused.
     */
    fun setQueryLoggingPaused(paused: Boolean)
}

/**
 * Stores filtering preferences and exposes local reactive snapshots of persisted settings.
 *
 * @param context Context used to access the application-private preference file.
 */
class FilteringPreferences(
    context: Context,
) : FilteringPreferenceStore {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("unblocker_preferences", Context.MODE_PRIVATE)

    private val _adBlockingEnabled = MutableStateFlow(prefs.getBoolean(KEY_AD_BLOCKING, true))

    /**
     * Whether ad and tracking rule evaluation is enabled.
     */
    val adBlockingEnabled: StateFlow<Boolean> = _adBlockingEnabled.asStateFlow()

    private val _adultBlockingEnabled = MutableStateFlow(prefs.getBoolean(KEY_ADULT_BLOCKING, true))

    /**
     * Whether the independent adult-domain filtering policy is enabled.
     */
    val adultBlockingEnabled: StateFlow<Boolean> = _adultBlockingEnabled.asStateFlow()

    private val _serviceRunning = MutableStateFlow(prefs.getBoolean(KEY_SERVICE_RUNNING, false))

    /**
     * Last persisted service-running flag; it is not a live tunnel health signal.
     */
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    // User intent is separate from the ephemeral service/process state.
    private val _protectionEnabled =
        MutableStateFlow(
            prefs
                .getBoolean(
                    KEY_PROTECTION_ENABLED,
                    prefs.getBoolean(KEY_SERVICE_RUNNING, false) && prefs.getBoolean(KEY_AD_BLOCKING, true),
                ).also {
                    if (!prefs.contains(KEY_PROTECTION_ENABLED)) {
                        prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, it).apply()
                    }
                },
        )

    /**
     * Persisted user intent to enable protection, separate from current service state.
     */
    val protectionEnabled: StateFlow<Boolean> = _protectionEnabled.asStateFlow()

    /**
     * Persists protection intent without starting or stopping the service.
     *
     * @param enabled Whether the user requests protection.
     */
    fun setProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, enabled).apply()
        _protectionEnabled.value = enabled
    }

    private val _autoRestartOnBoot = MutableStateFlow(prefs.getBoolean(KEY_AUTO_BOOT, true))

    /**
     * Whether protection restart is requested after device boot.
     */
    val autoRestartOnBoot: StateFlow<Boolean> = _autoRestartOnBoot.asStateFlow()

    private val _healthCheckIntervalMinutes =
        MutableStateFlow(
            prefs
                .getInt(KEY_HEALTH_CHECK_INTERVAL, HealthCheckPolicy.DEFAULT_INTERVAL_MINUTES)
                .coerceAtLeast(HealthCheckPolicy.DEFAULT_INTERVAL_MINUTES)
                .also { interval ->
                    if (prefs.getInt(KEY_HEALTH_CHECK_INTERVAL, interval) != interval) {
                        prefs.edit().putInt(KEY_HEALTH_CHECK_INTERVAL, interval).apply()
                    }
                },
        )

    /**
     * Persisted health-check interval in minutes, clamped to the policy minimum.
     */
    val healthCheckIntervalMinutes: StateFlow<Int> = _healthCheckIntervalMinutes.asStateFlow()

    private val _lastHealthCheckTime = MutableStateFlow(prefs.getLong(KEY_LAST_HEALTH_CHECK, 0L))

    /**
     * Last health-check timestamp in Unix epoch milliseconds; zero means unset.
     */
    val lastHealthCheckTime: StateFlow<Long> = _lastHealthCheckTime.asStateFlow()

    private val _learningStartTime =
        MutableStateFlow(
            prefs.getLong(KEY_LEARNING_START_TIME, 0L).let {
                if (it == 0L) {
                    val now = System.currentTimeMillis()
                    prefs.edit().putLong(KEY_LEARNING_START_TIME, now).apply()
                    now
                } else {
                    it
                }
            },
        )

    /**
     * Start timestamp of the current learning period in Unix epoch milliseconds.
     */
    val learningStartTime: StateFlow<Long> = _learningStartTime.asStateFlow()

    private val _blockingMode =
        MutableStateFlow(
            try {
                BlockingMode.valueOf(
                    prefs.getString(KEY_BLOCKING_MODE, BlockingMode.SMART.name) ?: BlockingMode.SMART.name,
                )
            } catch (_: Exception) {
                BlockingMode.SMART
            },
        )

    /**
     * Current persisted domain policy mode.
     */
    val blockingMode: StateFlow<BlockingMode> = _blockingMode.asStateFlow()

    /**
     * Persists the domain policy mode.
     *
     * @param mode Policy mode to select.
     */
    fun setBlockingMode(mode: BlockingMode) {
        prefs.edit().putString(KEY_BLOCKING_MODE, mode.name).apply()
        _blockingMode.value = mode
    }

    private val _filteringTier =
        MutableStateFlow(
            try {
                FilteringTier.valueOf(
                    prefs.getString(KEY_FILTERING_TIER, FilteringTier.OPTIMAL.name) ?: FilteringTier.OPTIMAL.name,
                )
            } catch (_: Exception) {
                FilteringTier.OPTIMAL
            },
        )

    /**
     * Current persisted filtering tier.
     */
    val filteringTier: StateFlow<FilteringTier> = _filteringTier.asStateFlow()

    /**
     * Persists the filtering tier.
     *
     * @param tier Policy tier to select.
     */
    fun setFilteringTier(tier: FilteringTier) {
        prefs.edit().putString(KEY_FILTERING_TIER, tier.name).apply()
        _filteringTier.value = tier
    }

    private val _pausedUntil = MutableStateFlow(prefs.getLong(KEY_PAUSED_UNTIL, 0L))

    /**
     * Protection pause expiry in Unix epoch milliseconds; zero means no requested pause.
     */
    val pausedUntil: StateFlow<Long> = _pausedUntil.asStateFlow()

    /**
     * Sets the pause expiry relative to the current wall clock.
     *
     * @param durationMs Requested pause duration in milliseconds.
     */
    fun pauseProtection(durationMs: Long = 5 * 60 * 1000L) {
        val until = System.currentTimeMillis() + durationMs
        prefs.edit().putLong(KEY_PAUSED_UNTIL, until).apply()
        _pausedUntil.value = until
    }

    /**
     * Clears the persisted protection pause expiry.
     */
    fun resumeProtection() {
        prefs.edit().putLong(KEY_PAUSED_UNTIL, 0L).apply()
        _pausedUntil.value = 0L
    }

    /**
     * Checks whether the current wall clock precedes the pause expiry OR transport-based auto-pause is active.
     *
     * @return True while manual timed pause or transport auto-pause remains active.
     */
    fun isPaused(): Boolean = isTimedPauseActive() || isAutoPaused()

    /**
     * Checks whether a manual timed pause is currently active.
     */
    fun isTimedPauseActive(): Boolean = System.currentTimeMillis() < _pausedUntil.value

    private val _autoPauseOnWifi = MutableStateFlow(prefs.getBoolean(KEY_AUTO_PAUSE_WIFI, false))

    /**
     * Whether DNS filtering should auto-pause on Wi-Fi networks while keeping the VPN tunnel up (WP-43 / F43).
     */
    val autoPauseOnWifi: StateFlow<Boolean> = _autoPauseOnWifi.asStateFlow()

    private val _autoPauseOnCellular = MutableStateFlow(prefs.getBoolean(KEY_AUTO_PAUSE_CELLULAR, false))

    /**
     * Whether DNS filtering should auto-pause on cellular networks while keeping the VPN tunnel up (WP-43 / F43).
     */
    val autoPauseOnCellular: StateFlow<Boolean> = _autoPauseOnCellular.asStateFlow()

    private val _activeTransport = MutableStateFlow<NetworkTransportKind?>(null)

    /**
     * Coarse transport kind observed passively by [com.unblocker.app.services.UnblockerVpnService], if running.
     */
    val activeTransport: StateFlow<NetworkTransportKind?> = _activeTransport.asStateFlow()

    /**
     * Persists whether filtering auto-pauses when on Wi-Fi transport.
     */
    fun setAutoPauseOnWifi(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PAUSE_WIFI, enabled).apply()
        _autoPauseOnWifi.value = enabled
    }

    /**
     * Persists whether filtering auto-pauses when on mobile/cellular transport.
     */
    fun setAutoPauseOnCellular(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PAUSE_CELLULAR, enabled).apply()
        _autoPauseOnCellular.value = enabled
    }

    /**
     * Publishes the current observed network transport from passive [android.net.ConnectivityManager] callbacks.
     */
    fun setActiveTransport(transport: NetworkTransportKind?) {
        _activeTransport.value = transport
    }

    /**
     * Returns the transport currently causing auto-pause, or null when auto-pause does not apply.
     */
    fun currentAutoPausedTransport(): NetworkTransportKind? =
        TransportAutoPausePolicy.activePausedTransport(
            effectiveTransport = _activeTransport.value,
            pauseOnWifi = _autoPauseOnWifi.value,
            pauseOnCellular = _autoPauseOnCellular.value,
        )

    /**
     * Returns true when filtering is automatically paused for the active network transport.
     */
    fun isAutoPaused(): Boolean = currentAutoPausedTransport() != null

    private val _blockAnalyticsBreakage = MutableStateFlow(prefs.getBoolean(KEY_BLOCK_ANALYTICS_BREAKAGE, true))

    /**
     * Persisted preference controlling analytics blocking despite possible app breakage.
     */
    val blockAnalyticsBreakage: StateFlow<Boolean> = _blockAnalyticsBreakage.asStateFlow()

    /**
     * Persists the analytics-blocking preference.
     *
     * @param enabled Whether analytics blocking despite breakage is requested.
     */
    fun setBlockAnalyticsBreakage(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_ANALYTICS_BREAKAGE, enabled).apply()
        _blockAnalyticsBreakage.value = enabled
    }

    /**
     * Reports the one-based age of the current learning period.
     *
     * @return Elapsed whole 24-hour periods plus one, with a minimum of one.
     */
    fun getDaysSinceInstall(): Int {
        val start = _learningStartTime.value
        val now = System.currentTimeMillis()
        val days = ((now - start) / (86_400_000L)).toInt() + 1
        return days.coerceAtLeast(1)
    }

    /**
     * Overrides the persisted learning-period origin for tests.
     *
     * @param startTime Replacement Unix epoch timestamp in milliseconds.
     */
    fun resetLearningStartDateForTesting(startTime: Long) {
        prefs.edit().putLong(KEY_LEARNING_START_TIME, startTime).apply()
        _learningStartTime.value = startTime
    }

    /**
     * Resets the learning-period timestamp after synchronously persisting it.
     *
     * @throws IllegalStateException If the preference commit fails.
     */
    fun resetLearning() {
        val now = System.currentTimeMillis()
        check(prefs.edit().putLong(KEY_LEARNING_START_TIME, now).commit())
        _learningStartTime.value = now
    }

    /**
     * Persists the ad and tracking filtering preference.
     *
     * @param enabled Whether ad and tracking rule evaluation is enabled.
     */
    fun setAdBlockingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AD_BLOCKING, enabled).apply()
        _adBlockingEnabled.value = enabled
    }

    /**
     * Persists the independent adult-domain filtering preference.
     *
     * @param enabled Whether adult-domain evaluation is enabled.
     */
    fun setAdultBlockingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ADULT_BLOCKING, enabled).apply()
        _adultBlockingEnabled.value = enabled
    }

    /**
     * Persists the last reported service state.
     *
     * @param running Whether the service reports itself running.
     */
    fun setServiceRunning(running: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_RUNNING, running).apply()
        _serviceRunning.value = running
    }

    /**
     * Persists protection restart intent for boot handling.
     *
     * @param enabled Whether boot handling should request protection restart.
     */
    fun setAutoRestartOnBoot(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BOOT, enabled).apply()
        _autoRestartOnBoot.value = enabled
    }

    /**
     * Persists the interval after clamping it to the health policy minimum.
     *
     * @param minutes Requested health-check interval in minutes.
     */
    fun setHealthCheckIntervalMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceAtLeast(HealthCheckPolicy.DEFAULT_INTERVAL_MINUTES)
        prefs.edit().putInt(KEY_HEALTH_CHECK_INTERVAL, safeMinutes).apply()
        _healthCheckIntervalMinutes.value = safeMinutes
    }

    /**
     * Persists the latest health-check time.
     *
     * @param time Unix epoch timestamp in milliseconds.
     */
    fun setLastHealthCheckTime(time: Long) {
        prefs.edit().putLong(KEY_LAST_HEALTH_CHECK, time).apply()
        _lastHealthCheckTime.value = time
    }

    /**
     * Applies bundled defaults only when the initialization preference is absent.
     *
     * @param defaultConfig Defaults whose health-check interval is expressed in milliseconds.
     */
    fun loadDefaultConfigIfNeeded(defaultConfig: DefaultConfig) {
        if (!prefs.contains(KEY_INITIALIZED)) {
            prefs
                .edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putBoolean(KEY_AD_BLOCKING, defaultConfig.adBlockingEnabled)
                .putBoolean(KEY_ADULT_BLOCKING, defaultConfig.adultContentBlockingEnabled)
                .putBoolean(KEY_AUTO_BOOT, defaultConfig.autoRestartOnBootEnabled)
                .putInt(
                    KEY_HEALTH_CHECK_INTERVAL,
                    (defaultConfig.healthCheckInterval / 60000)
                        .toInt()
                        .coerceAtLeast(HealthCheckPolicy.DEFAULT_INTERVAL_MINUTES),
                ).putString(KEY_BLOCKING_MODE, BlockingMode.SMART.name)
                .apply()

            _adBlockingEnabled.value = defaultConfig.adBlockingEnabled
            _adultBlockingEnabled.value = defaultConfig.adultContentBlockingEnabled
            _autoRestartOnBoot.value = defaultConfig.autoRestartOnBootEnabled
            _healthCheckIntervalMinutes.value =
                (defaultConfig.healthCheckInterval / 60000)
                    .toInt()
                    .coerceAtLeast(HealthCheckPolicy.DEFAULT_INTERVAL_MINUTES)
            _blockingMode.value = BlockingMode.SMART
        }
    }

    private val _isQueryLoggingPaused = MutableStateFlow(prefs.getBoolean(KEY_QUERY_LOGGING_PAUSED, false))

    /**
     * Persisted pause flag for capture of new local query log entries.
     */
    override val isQueryLoggingPaused: StateFlow<Boolean> = _isQueryLoggingPaused.asStateFlow()

    /**
     * Persists and publishes the query logging pause flag.
     *
     * @param paused Whether new log capture should be paused.
     */
    override fun setQueryLoggingPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_QUERY_LOGGING_PAUSED, paused).apply()
        _isQueryLoggingPaused.value = paused
    }

    private val _isolatedSessionActive = MutableStateFlow(prefs.getBoolean(KEY_ISOLATED_SESSION_ACTIVE, false))

    /**
     * Whether an isolated Learn recording session was active; persisted solely to restore
     * normal full-device VPN filtering after process death or unexpected crash.
     */
    val isolatedSessionActive: StateFlow<Boolean> = _isolatedSessionActive.asStateFlow()

    private val _isolatedSessionPackage = MutableStateFlow(prefs.getString(KEY_ISOLATED_SESSION_PACKAGE, null))

    /**
     * Target package of an isolated Learn session, or null when inactive.
     */
    val isolatedSessionPackage: StateFlow<String?> = _isolatedSessionPackage.asStateFlow()

    /**
     * Persists and publishes whether an isolated Learn session is active.
     *
     * @param active True if an isolated Learn tunnel is running, false when restored to normal mode.
     * @param targetPackage Target application package being learned, or null.
     */
    fun setIsolatedSession(
        active: Boolean,
        targetPackage: String? = null,
    ) {
        val pkg = if (active) targetPackage else null
        prefs
            .edit()
            .putBoolean(KEY_ISOLATED_SESSION_ACTIVE, active)
            .putString(KEY_ISOLATED_SESSION_PACKAGE, pkg)
            .apply()
        _isolatedSessionActive.value = active
        _isolatedSessionPackage.value = pkg
    }

    /**
     * Persists and publishes whether an isolated Learn session is active.
     *
     * @param active True if an isolated Learn tunnel is running, false when restored to normal mode.
     */
    fun setIsolatedSessionActive(active: Boolean) = setIsolatedSession(active, null)

    private val ownPackageName: String = runCatching { context.packageName }.getOrNull().orEmpty()

    private val _excludedPackages =
        MutableStateFlow(
            normalizeExcludedPackages(
                raw = prefs.getStringSet(KEY_EXCLUDED_PACKAGES, emptySet()),
                ownPackage = ownPackageName,
            ),
        )

    /**
     * Normalized package names bypassed from local VPN DNS interception during normal protection.
     */
    val excludedPackages: StateFlow<Set<String>> = _excludedPackages.asStateFlow()

    /**
     * Replaces the persisted excluded-application package set after validation and self-exclusion.
     *
     * @param packages Raw candidate application package names.
     */
    fun setExcludedPackages(packages: Set<String>) {
        val normalized = normalizeExcludedPackages(packages, ownPackageName)
        prefs.edit().putStringSet(KEY_EXCLUDED_PACKAGES, normalized.toSet()).apply()
        _excludedPackages.value = normalized
    }

    /**
     * Adds or removes a single application package from [excludedPackages].
     *
     * @param packageName Android application package identifier.
     * @param excluded True to bypass local VPN DNS routing for [packageName]; false to re-enable filtering.
     */
    fun setPackageExcluded(
        packageName: String,
        excluded: Boolean,
    ) {
        val updated = _excludedPackages.value.toMutableSet()
        if (excluded) {
            updated.add(packageName)
        } else {
            updated.remove(packageName.trim())
        }
        setExcludedPackages(updated)
    }

    private val _hideFromRecents = MutableStateFlow(prefs.getBoolean(KEY_HIDE_FROM_RECENTS, false))

    /**
     * Whether MainActivity should mark its Android recent-tasks card as excluded (WP-34).
     */
    val hideFromRecents: StateFlow<Boolean> = _hideFromRecents.asStateFlow()

    /**
     * Persists and publishes whether MainActivity is hidden from Android Recents.
     */
    fun setHideFromRecents(hidden: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_FROM_RECENTS, hidden).apply()
        _hideFromRecents.value = hidden
    }

    private val _screenProtectionEnabled =
        MutableStateFlow(prefs.getBoolean(KEY_SCREEN_PROTECTION_ENABLED, false))

    /**
     * Whether MainActivity applies `FLAG_SECURE` to block screenshots, screen recording,
     * and non-secure display capture.
     */
    val screenProtectionEnabled: StateFlow<Boolean> = _screenProtectionEnabled.asStateFlow()

    /**
     * Persists and publishes whether window screen protection (`FLAG_SECURE`) is enabled.
     *
     * @param enabled True to block screenshots and screen capture; false to allow them.
     */
    fun setScreenProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCREEN_PROTECTION_ENABLED, enabled).apply()
        _screenProtectionEnabled.value = enabled
    }

    private val _automationEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTOMATION_ENABLED, false))

    /**
     * Opt-in flag controlling third-party local automation broadcasts (disabled by default, WP-33).
     */
    val automationEnabled: StateFlow<Boolean> = _automationEnabled.asStateFlow()

    private val _automationToken = MutableStateFlow(prefs.getString(KEY_AUTOMATION_TOKEN, "").orEmpty())

    /**
     * Local shared secret required in broadcast automation intents; never included in exports/backups.
     */
    val automationToken: StateFlow<String> = _automationToken.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false))

    /**
     * Whether the guided onboarding setup flow has been completed or skipped (WP-41 / F41).
     */
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    /**
     * Persists completion state of the guided onboarding flow.
     *
     * @param completed True once the user finishes or skips onboarding.
     */
    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
        _onboardingCompleted.value = completed
    }

    /**
     * Enables or disables local broadcast automation and generates a random token if enabling for the first time.
     */
    fun setAutomationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTOMATION_ENABLED, enabled).apply()
        _automationEnabled.value = enabled
        if (enabled && _automationToken.value.isBlank()) {
            regenerateAutomationToken()
        }
    }

    /**
     * Generates and persists a fresh 128-bit hex token for broadcast automation authentication.
     */
    fun regenerateAutomationToken(): String {
        val bytes = ByteArray(16)
        java.security.SecureRandom().nextBytes(bytes)
        val token = bytes.joinToString("") { "%02x".format(it) }
        prefs.edit().putString(KEY_AUTOMATION_TOKEN, token).apply()
        _automationToken.value = token
        return token
    }

    private val _themeMode =
        MutableStateFlow(
            prefs.getString(KEY_THEME_MODE, com.unblocker.app.ui.theme.ThemeMode.SYSTEM.name)?.let {
                runCatching {
                    com.unblocker.app.ui.theme.ThemeMode
                        .valueOf(it)
                }.getOrNull()
            } ?: com.unblocker.app.ui.theme.ThemeMode.SYSTEM,
        )

    /** Selected brightness mode override (`SYSTEM`, `LIGHT`, `DARK`, or `AMOLED`). */
    val themeMode: StateFlow<com.unblocker.app.ui.theme.ThemeMode> = _themeMode.asStateFlow()

    /** Persists and emits the user-chosen brightness mode without requiring restart. */
    fun setThemeMode(mode: com.unblocker.app.ui.theme.ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    private val _dynamicColorEnabled = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC_COLOR, false))

    /** Whether Material You dynamic colors (API 31+) are enabled. */
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    /** Persists and emits Material You dynamic color preference. */
    fun setDynamicColorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _dynamicColorEnabled.value = enabled
    }

    private val _accentPalette =
        MutableStateFlow(
            prefs.getString(KEY_ACCENT_PALETTE, com.unblocker.app.ui.theme.AppAccent.TEAL.name)?.let {
                runCatching {
                    com.unblocker.app.ui.theme.AppAccent
                        .valueOf(it)
                }.getOrNull()
            } ?: com.unblocker.app.ui.theme.AppAccent.TEAL,
        )

    /** Selected curated accent palette when dynamic color is disabled or unsupported. */
    val accentPalette: StateFlow<com.unblocker.app.ui.theme.AppAccent> = _accentPalette.asStateFlow()

    /** Persists and emits the user-selected accent palette. */
    fun setAccentPalette(accent: com.unblocker.app.ui.theme.AppAccent) {
        prefs.edit().putString(KEY_ACCENT_PALETTE, accent.name).apply()
        _accentPalette.value = accent
    }

    private val _appLanguage =
        MutableStateFlow(
            AppLocaleHelper.normalizeLanguageTag(prefs.getString(KEY_APP_LANGUAGE, "")),
        )

    /** Persisted BCP-47 per-app language override (`""` = System default, `"en"`, `"hi"`). */
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    /** Persists normalized per-app language preference. */
    fun setAppLanguage(languageTag: String) {
        val normalized = AppLocaleHelper.normalizeLanguageTag(languageTag)
        prefs.edit().putString(KEY_APP_LANGUAGE, normalized).apply()
        _appLanguage.value = normalized
    }

    /**
     * Persisted preference keys and the application-scoped store accessor.
     */
    companion object {
        internal const val PREFS_NAME = "unblocker_preferences"
        internal const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_INITIALIZED = "initialized"
        private const val KEY_AD_BLOCKING = "ad_blocking_enabled"
        private const val KEY_ADULT_BLOCKING = "adult_blocking_enabled"
        private const val KEY_SERVICE_RUNNING = "service_running"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_AUTO_BOOT = "auto_restart_on_boot"
        private const val KEY_HEALTH_CHECK_INTERVAL = "health_check_interval"
        private const val KEY_LAST_HEALTH_CHECK = "last_health_check"
        private const val KEY_LEARNING_START_TIME = "learning_start_time"
        private const val KEY_QUERY_LOGGING_PAUSED = "query_logging_paused"
        private const val KEY_BLOCKING_MODE = "blocking_mode"
        private const val KEY_FILTERING_TIER = "filtering_tier"
        private const val KEY_PAUSED_UNTIL = "paused_until"
        private const val KEY_BLOCK_ANALYTICS_BREAKAGE = "block_analytics_breakage"
        private const val KEY_ISOLATED_SESSION_ACTIVE = "isolated_session_active"
        private const val KEY_ISOLATED_SESSION_PACKAGE = "isolated_session_package"
        private const val KEY_EXCLUDED_PACKAGES = "excluded_packages"
        private const val KEY_HIDE_FROM_RECENTS = "hide_from_recents"
        private const val KEY_SCREEN_PROTECTION_ENABLED = "screen_protection_enabled"
        private const val KEY_AUTOMATION_ENABLED = "automation_enabled"
        private const val KEY_AUTOMATION_TOKEN = "automation_token"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_AUTO_PAUSE_WIFI = "auto_pause_wifi"
        private const val KEY_AUTO_PAUSE_CELLULAR = "auto_pause_cellular"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_ACCENT_PALETTE = "accent_palette"
        private val PACKAGE_NAME_REGEX = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")

        /**
         * Validates and deduplicates candidate Android package names while never retaining [ownPackage].
         */
        fun normalizeExcludedPackages(
            raw: Set<String>?,
            ownPackage: String,
        ): Set<String> {
            if (raw.isNullOrEmpty()) return emptySet()
            val cleanOwn = ownPackage.trim()
            return raw
                .asSequence()
                .map { it.trim() }
                .filter { pkg ->
                    pkg.isNotEmpty() &&
                        pkg != cleanOwn &&
                        pkg.length <= 200 &&
                        PACKAGE_NAME_REGEX.matches(pkg)
                }.toSortedSet()
        }

        @Volatile
        private var INSTANCE: FilteringPreferences? = null

        /**
         * Returns the process-wide preference store.
         *
         * @param context Context whose application context is retained.
         * @return Shared filtering preferences.
         */
        fun getInstance(context: Context): FilteringPreferences =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: FilteringPreferences(context.applicationContext).also { INSTANCE = it }
            }
    }
}
