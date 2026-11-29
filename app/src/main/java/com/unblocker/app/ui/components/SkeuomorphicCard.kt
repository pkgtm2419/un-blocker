package com.unblocker.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unblocker.app.ui.theme.LocalIsAmoledTheme
import com.unblocker.app.ui.theme.LocalIsDarkTheme
import com.unblocker.app.ui.theme.LocalVpnStateColors
import com.unblocker.app.ui.theme.Slate800
import com.unblocker.app.ui.theme.Slate900

/**
 * Renders a raised or inset gradient card with highlighted edges and padded column content.
 *
 * @param modifier Modifier for the outer card.
 * @param shape Shape used for clipping, borders, and shadows.
 * @param elevation Shadow elevation when the card is raised.
 * @param highlightColor Optional edge highlight override; null uses the state palette.
 * @param shadowColor Optional shadow override; null uses theme defaults.
 * @param isInset Whether to use inset shading and minimal shadow elevation.
 * @param content Padded content rendered in the column scope.
 */
@Composable
fun SkeuomorphicCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 6.dp,
    highlightColor: Color? = null,
    shadowColor: Color? = null,
    isInset: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val isAmoled = LocalIsAmoledTheme.current
    val stateColors = LocalVpnStateColors.current
    val actualHighlight =
        highlightColor ?: (if (isDark) stateColors.surfaceHighlight else Color.White.copy(alpha = 0.9f))
    val actualShadow = shadowColor ?: (if (isDark) stateColors.surfaceShadow else Color(0xFFCBD5E1).copy(alpha = 0.7f))

    val surfaceGradient =
        if (isDark) {
            if (isAmoled) {
                Brush.verticalGradient(
                    colors =
                        if (isInset) {
                            listOf(Color(0xFF0A0A0A), Color.Black)
                        } else {
                            listOf(Color(0xFF141414), Color(0xFF090909))
                        },
                )
            } else if (isInset) {
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color(0xFF0F172A),
                            Slate900,
                        ),
                )
            } else {
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Slate800.copy(alpha = 0.95f),
                            Slate900.copy(alpha = 0.98f),
                        ),
                )
            }
        } else {
            if (isInset) {
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color(0xFFF1F5F9),
                            Color(0xFFE2E8F0),
                        ),
                )
            } else {
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color.White,
                            Color(0xFFF8FAFC),
                        ),
                )
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isInset) 1.dp else elevation,
                    shape = shape,
                    ambientColor = actualShadow,
                    spotColor = actualShadow,
                ).clip(shape)
                .background(surfaceGradient)
                // Tactile dual-specular border (top-left specular rim, bottom shadow bevel)
                .border(
                    width = 1.dp,
                    brush =
                        Brush.verticalGradient(
                            colors =
                                if (isInset) {
                                    listOf(actualShadow, actualHighlight.copy(alpha = 0.2f))
                                } else {
                                    listOf(actualHighlight, actualShadow)
                                },
                        ),
                    shape = shape,
                ),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (isDark) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onSurface,
            ) {
                content()
            }
        }
    }
}

/**
 * Renders a gradient surface whose shading reflects a caller-owned press state.
 *
 * @param modifier Modifier for the outer surface.
 * @param shape Shape used for clipping, borders, and shadows.
 * @param isPressed Whether to render depressed shading.
 * @param accentColor Border accent; transparent selects the normal highlight.
 * @param content Content placed inside the surface.
 */
@Composable
fun SkeuomorphicTactileSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    isPressed: Boolean = false,
    accentColor: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val stateColors = LocalVpnStateColors.current
    val elevation = if (isPressed) 1.dp else 4.dp
    val shadowColor = if (isDark) stateColors.surfaceShadow else Color(0xFF64748B).copy(alpha = 0.2f)
    val highlightColor = if (isDark) stateColors.surfaceHighlight else Color.White.copy(alpha = 0.9f)

    val surfaceGradient =
        if (isDark) {
            if (isPressed) {
                listOf(Slate900, Slate800)
            } else {
                listOf(Slate800, Slate900)
            }
        } else {
            if (isPressed) {
                listOf(Color(0xFFE2E8F0), Color(0xFFF1F5F9))
            } else {
                listOf(Color.White, Color(0xFFF1F5F9))
            }
        }

    Box(
        modifier =
            modifier
                .shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                ).clip(shape)
                .background(
                    brush = Brush.verticalGradient(colors = surfaceGradient),
                ).border(
                    width = 1.dp,
                    brush =
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    if (accentColor !=
                                        Color.Transparent
                                    ) {
                                        accentColor.copy(alpha = 0.6f)
                                    } else {
                                        highlightColor
                                    },
                                    shadowColor,
                                ),
                        ),
                    shape = shape,
                ),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (isDark) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onSurface,
        ) {
            content()
        }
    }
}
