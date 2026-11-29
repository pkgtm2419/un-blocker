package com.unblocker.app.data.preferences

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import com.unblocker.app.R
import java.util.Locale

/**
 * Supported in-app language selections persisted by [FilteringPreferences] (WP-53 / F46).
 *
 * @property tag BCP-47 language tag, or empty string to follow Android system language.
 * @property titleRes Localized display title string resource.
 */
enum class AppLanguageOption(
    val tag: String,
    @param:StringRes val titleRes: Int,
) {
    SYSTEM("", R.string.settings_language_system),
    ENGLISH("en", R.string.settings_language_en),
    HINDI("hi", R.string.settings_language_hi),
}

/**
 * Normalizes and applies per-app locale selection consistently across API 26–32 (`ComponentActivity`
 * configuration wrapping) and API 33+ platform [LocaleManager] (WP-53 / F46).
 */
object AppLocaleHelper {
    private val supportedTags: Set<String> = setOf("en", "hi")

    /**
     * Normalizes a raw BCP-47 tag to a supported language code (`en`, `hi`), or `""` for system default.
     */
    fun normalizeLanguageTag(raw: String?): String {
        val candidate = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (candidate.isEmpty()) return ""
        val primary = candidate.substringBefore('-').substringBefore('_')
        return if (primary in supportedTags) primary else ""
    }

    /**
     * Persists [rawTag], updates platform [LocaleManager] on API 33+, and recreates [context]
     * when running as an [Activity] on API < 33 so resource changes take effect immediately.
     */
    fun applyLanguage(
        context: Context,
        rawTag: String,
    ) {
        val normalized = normalizeLanguageTag(rawTag)
        val prefs = FilteringPreferences.getInstance(context)
        val previous = prefs.appLanguage.value
        prefs.setAppLanguage(normalized)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            localeManager?.applicationLocales =
                if (normalized.isEmpty()) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(normalized)
                }
        } else if (previous != normalized && context is Activity) {
            context.recreate()
        }
    }

    /**
     * Wraps [base] with the persisted locale override on API < 33 `ComponentActivity` hosts.
     */
    fun wrapBaseContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val stored =
            runCatching {
                base
                    .getSharedPreferences(FilteringPreferences.PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(FilteringPreferences.KEY_APP_LANGUAGE, "")
            }.getOrNull()
        val normalized = normalizeLanguageTag(stored)
        if (normalized.isEmpty()) return base

        val locale = Locale.forLanguageTag(normalized)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
