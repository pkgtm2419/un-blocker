package com.unblocker.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlin.math.pow

/**
 * User-selectable application brightness modes persisted across sessions (WP-50 / F44).
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED,
}

/**
 * Curated WCAG-AA verified accent palettes preserving Teal as the default brand identity (WP-50 / F44).
 */
enum class AppAccent(
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
) {
    TEAL(
        lightPrimary = Color(0xFF0F766E),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFCCFBF1),
        lightOnPrimaryContainer = Color(0xFF115E59),
        darkPrimary = Color(0xFF2DD4BF),
        darkOnPrimary = Color(0xFF042F2E),
        darkPrimaryContainer = Color(0xFF115E59),
        darkOnPrimaryContainer = Color(0xFFCCFBF1),
    ),
    BLUE(
        lightPrimary = Color(0xFF1D4ED8),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFDBEAFE),
        lightOnPrimaryContainer = Color(0xFF1E3A8A),
        darkPrimary = Color(0xFF60A5FA),
        darkOnPrimary = Color(0xFF0B1F44),
        darkPrimaryContainer = Color(0xFF1E3A8A),
        darkOnPrimaryContainer = Color(0xFFDBEAFE),
    ),
    INDIGO(
        lightPrimary = Color(0xFF4338CA),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFE0E7FF),
        lightOnPrimaryContainer = Color(0xFF312E81),
        darkPrimary = Color(0xFF818CF8),
        darkOnPrimary = Color(0xFF141046),
        darkPrimaryContainer = Color(0xFF312E81),
        darkOnPrimaryContainer = Color(0xFFE0E7FF),
    ),
    EMERALD(
        lightPrimary = Color(0xFF047857),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFD1FAE5),
        lightOnPrimaryContainer = Color(0xFF064E3B),
        darkPrimary = Color(0xFF34D399),
        darkOnPrimary = Color(0xFF022C22),
        darkPrimaryContainer = Color(0xFF064E3B),
        darkOnPrimaryContainer = Color(0xFFD1FAE5),
    ),
    AMBER(
        lightPrimary = Color(0xFFB45309),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFFEF3C7),
        lightOnPrimaryContainer = Color(0xFF78350F),
        darkPrimary = Color(0xFFFBBF24),
        darkOnPrimary = Color(0xFF2E1503),
        darkPrimaryContainer = Color(0xFF78350F),
        darkOnPrimaryContainer = Color(0xFFFEF3C7),
    ),
    ROSE(
        lightPrimary = Color(0xFFBE123C),
        lightOnPrimary = Color.White,
        lightPrimaryContainer = Color(0xFFFFE4E6),
        lightOnPrimaryContainer = Color(0xFF881337),
        darkPrimary = Color(0xFFFB7185),
        darkOnPrimary = Color(0xFF3B0514),
        darkPrimaryContainer = Color(0xFF881337),
        darkOnPrimaryContainer = Color(0xFFFFE4E6),
    ),
}

/**
 * Exposes the effective resolved dark-mode state (including explicit Light/Dark/AMOLED overrides)
 * to custom surfaces such as [com.unblocker.app.ui.components.SkeuomorphicCard].
 */
val LocalIsDarkTheme = compositionLocalOf { false }

/**
 * Exposes whether pure-black AMOLED surface mode is active.
 */
val LocalIsAmoledTheme = compositionLocalOf { false }

/**
 * Resolves the effective `(isDark, isAmoled)` flags for a [ThemeMode] and system dark state.
 */
fun resolveThemeFlags(
    themeMode: ThemeMode,
    isSystemDark: Boolean,
): Pair<Boolean, Boolean> =
    when (themeMode) {
        ThemeMode.SYSTEM -> isSystemDark to false
        ThemeMode.LIGHT -> false to false
        ThemeMode.DARK -> true to false
        ThemeMode.AMOLED -> true to true
    }

/**
 * Builds the Material 3 [ColorScheme] for a given [isDark], [isAmoled], and [accent] palette.
 */
fun buildStaticColorScheme(
    isDark: Boolean,
    isAmoled: Boolean,
    accent: AppAccent,
): ColorScheme =
    if (isDark) {
        darkColorScheme(
            primary = accent.darkPrimary,
            onPrimary = accent.darkOnPrimary,
            primaryContainer = accent.darkPrimaryContainer,
            onPrimaryContainer = accent.darkOnPrimaryContainer,
            secondary = accent.darkPrimary,
            onSecondary = accent.darkOnPrimary,
            secondaryContainer = accent.darkPrimaryContainer,
            onSecondaryContainer = accent.darkOnPrimaryContainer,
            background = if (isAmoled) Color.Black else Slate950,
            onBackground = Color(0xFFF1F5F9),
            surface = if (isAmoled) Color.Black else Slate900,
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = if (isAmoled) Color(0xFF121212) else Slate800,
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF475569),
            outlineVariant = if (isAmoled) Color(0xFF262626) else Slate800,
            error = Color(0xFFEF4444),
            onError = Color.Black,
            errorContainer = Color(0xFF451A03),
            onErrorContainer = Color(0xFFFDE68A),
        )
    } else {
        lightColorScheme(
            primary = accent.lightPrimary,
            onPrimary = accent.lightOnPrimary,
            primaryContainer = accent.lightPrimaryContainer,
            onPrimaryContainer = accent.lightOnPrimaryContainer,
            secondary = accent.lightPrimary,
            onSecondary = accent.lightOnPrimary,
            secondaryContainer = accent.lightPrimaryContainer,
            onSecondaryContainer = accent.lightOnPrimaryContainer,
            background = Color(0xFFF8FAFC),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
        )
    }

/**
 * Pure WCAG 2.1 contrast calculation utilities for theme regression verification.
 */
object ThemeContrastCalculator {
    /** Computes WCAG 2.1 relative luminance in `[0.0, 1.0]`. */
    fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double =
            if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    /** Computes WCAG 2.1 contrast ratio `(L1 + 0.05) / (L2 + 0.05)`. */
    fun contrastRatio(
        foreground: Color,
        background: Color,
    ): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val brighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (brighter + 0.05) / (darker + 0.05)
    }
}

/**
 * Applies the app Material color and typography theme to descendants.
 *
 * @param darkTheme Fallback dark-mode flag when [themeMode] is [ThemeMode.SYSTEM].
 * @param themeMode Explicit user brightness override (System / Light / Dark / AMOLED).
 * @param dynamicColor Whether to use Android dynamic colors on API 31 and later.
 * @param accent Selected curated accent palette when [dynamicColor] is off or unavailable.
 * @param content Content rendered with the selected theme.
 */
@Composable
fun UnblockerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    accent: AppAccent = AppAccent.TEAL,
    content: @Composable () -> Unit,
) {
    val (resolvedDark, resolvedAmoled) = resolveThemeFlags(themeMode, darkTheme)
    val baseScheme = buildStaticColorScheme(resolvedDark, resolvedAmoled, accent)

    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                val dyn = if (resolvedDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                if (resolvedAmoled) {
                    dyn.copy(
                        background = Color.Black,
                        surface = Color.Black,
                        surfaceVariant = Color(0xFF121212),
                    )
                } else {
                    dyn
                }
            }

            else -> {
                baseScheme
            }
        }

    CompositionLocalProvider(
        LocalIsDarkTheme provides resolvedDark,
        LocalIsAmoledTheme provides resolvedAmoled,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
