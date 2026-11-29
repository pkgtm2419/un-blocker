package com.unblocker.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies [ThemeMode] state resolution and checks that every curated [AppAccent] satisfies
 * WCAG 2.1 AA contrast (`>= 4.5:1`) for text on primary, container, background, surface, and error slots
 * in Light, Dark, and AMOLED color schemes (WP-50 / F44).
 */
class ThemeContrastTest {
    @Test
    fun themeModeResolutionHandlesSystemAndOverrides() {
        assertEquals(false to false, resolveThemeFlags(ThemeMode.SYSTEM, isSystemDark = false))
        assertEquals(true to false, resolveThemeFlags(ThemeMode.SYSTEM, isSystemDark = true))
        assertEquals(false to false, resolveThemeFlags(ThemeMode.LIGHT, isSystemDark = true))
        assertEquals(true to false, resolveThemeFlags(ThemeMode.DARK, isSystemDark = false))
        assertEquals(true to true, resolveThemeFlags(ThemeMode.AMOLED, isSystemDark = false))
    }

    @Test
    fun everyAccentMeetsWcagAaTextContrastAcrossAllSchemes() {
        val schemesToCheck =
            listOf(
                Triple(false, false, "Light"),
                Triple(true, false, "Dark"),
                Triple(true, true, "AMOLED"),
            )

        for (accent in AppAccent.entries) {
            for ((isDark, isAmoled, modeName) in schemesToCheck) {
                val scheme = buildStaticColorScheme(isDark = isDark, isAmoled = isAmoled, accent = accent)
                assertContrastAtLeast(4.5, scheme.onPrimary, scheme.primary, "$accent/$modeName onPrimary/primary")
                assertContrastAtLeast(
                    4.5,
                    scheme.onPrimaryContainer,
                    scheme.primaryContainer,
                    "$accent/$modeName onPrimaryContainer/primaryContainer",
                )
                assertContrastAtLeast(
                    4.5,
                    scheme.onBackground,
                    scheme.background,
                    "$accent/$modeName onBackground/background",
                )
                assertContrastAtLeast(4.5, scheme.onSurface, scheme.surface, "$accent/$modeName onSurface/surface")
                assertContrastAtLeast(
                    4.5,
                    scheme.onSurfaceVariant,
                    scheme.surface,
                    "$accent/$modeName onSurfaceVariant/surface",
                )
                assertContrastAtLeast(4.5, scheme.onError, scheme.error, "$accent/$modeName onError/error")
                assertContrastAtLeast(
                    4.5,
                    scheme.onErrorContainer,
                    scheme.errorContainer,
                    "$accent/$modeName onErrorContainer/errorContainer",
                )
            }
        }
    }

    private fun assertContrastAtLeast(
        minRatio: Double,
        fg: androidx.compose.ui.graphics.Color,
        bg: androidx.compose.ui.graphics.Color,
        label: String,
    ) {
        val actual = ThemeContrastCalculator.contrastRatio(fg, bg)
        assertTrue(
            "Expected WCAG AA contrast >= $minRatio for $label, got ${"%.2f".format(actual)}",
            actual >= minRatio,
        )
    }
}
