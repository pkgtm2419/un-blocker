package com.unblocker.app.ui.onboarding

import com.unblocker.app.data.model.ExtensionFilter
import com.unblocker.app.data.model.FilterCategories
import java.util.Locale

/**
 * Matches the device's [Locale] dynamically against `Regional` entries loaded from
 * `extensions_manifest.json` without hardcoding extension IDs or URLs (WP-41 / F41).
 *
 * Results are intended strictly as opt-in user suggestions; callers must never auto-enable
 * returned lists without explicit user confirmation.
 */
object RegionalListMatcher {
    private val LANGUAGE_TO_CATALOG_KEYWORDS: Map<String, List<String>> =
        mapOf(
            "de" to listOf("german", "germany"),
            "fr" to listOf("french"),
            "ja" to listOf("japanese"),
            "nl" to listOf("dutch"),
            "uk" to listOf("ukrainian"),
            "it" to listOf("italian"),
            "pl" to listOf("polish"),
            "hi" to listOf("indian"),
            "tr" to listOf("turkish"),
            "id" to listOf("indonesian"),
            "in" to listOf("indonesian"),
            "ru" to listOf("russian"),
            "es" to listOf("spanish"),
            "pt" to listOf("portuguese"),
        )

    private val COUNTRY_TO_CATALOG_KEYWORDS: Map<String, List<String>> =
        mapOf(
            "DE" to listOf("german", "germany"),
            "AT" to listOf("german"),
            "CH" to listOf("german", "french", "italian"),
            "FR" to listOf("french"),
            "JP" to listOf("japanese"),
            "NL" to listOf("dutch"),
            "UA" to listOf("ukrainian"),
            "IT" to listOf("italian"),
            "PL" to listOf("polish"),
            "IN" to listOf("indian"),
            "TR" to listOf("turkish"),
            "ID" to listOf("indonesian"),
            "RU" to listOf("russian"),
            "ES" to listOf("spanish"),
            "MX" to listOf("spanish"),
            "BR" to listOf("portuguese"),
            "PT" to listOf("portuguese"),
        )

    /**
     * Suggests matching regional filter lists from [catalog] for [locale].
     *
     * @param catalog Catalog loaded dynamically from `extensions_manifest.json`.
     * @param locale Device or user locale used for keyword matching.
     * @return Matching regional [ExtensionFilter] entries ordered by catalog order.
     */
    fun suggestForLocale(
        catalog: List<ExtensionFilter>,
        locale: Locale = Locale.getDefault(),
    ): List<ExtensionFilter> {
        val lang = locale.language.lowercase(Locale.ROOT)
        val country = locale.country.uppercase(Locale.ROOT)
        val keywords =
            buildList {
                LANGUAGE_TO_CATALOG_KEYWORDS[lang]?.let(::addAll)
                COUNTRY_TO_CATALOG_KEYWORDS[country]?.let(::addAll)
            }.distinct()

        if (keywords.isEmpty()) return emptyList()

        return catalog.filter { ext ->
            if (!ext.category.equals(FilterCategories.REGIONAL, ignoreCase = true)) {
                return@filter false
            }
            val searchable = "${ext.name} ${ext.description}".lowercase(Locale.ROOT)
            keywords.any { keyword -> searchable.contains(keyword) }
        }
    }
}
