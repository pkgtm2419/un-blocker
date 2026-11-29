package com.unblocker.app.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for [AppLocaleHelper] BCP-47 tag normalization and supported locale options (WP-53 / F46).
 */
class AppLocalePolicyTest {
    @Test
    fun normalizeLanguageTagSupportsEnglishHindiAndSystemFallback() {
        assertEquals("", AppLocaleHelper.normalizeLanguageTag(null))
        assertEquals("", AppLocaleHelper.normalizeLanguageTag(""))
        assertEquals("", AppLocaleHelper.normalizeLanguageTag("   "))
        assertEquals("en", AppLocaleHelper.normalizeLanguageTag("en"))
        assertEquals("en", AppLocaleHelper.normalizeLanguageTag("en-US"))
        assertEquals("hi", AppLocaleHelper.normalizeLanguageTag("hi"))
        assertEquals("hi", AppLocaleHelper.normalizeLanguageTag("hi_IN"))
        assertEquals("", AppLocaleHelper.normalizeLanguageTag("fr"))
        assertEquals("", AppLocaleHelper.normalizeLanguageTag("ar-XB"))
    }

    @Test
    fun languageOptionsMatchSupportedTags() {
        assertEquals(listOf("", "en", "hi"), AppLanguageOption.entries.map { it.tag })
    }
}
