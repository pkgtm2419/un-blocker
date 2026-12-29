package com.unblocker.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unblocker.app.R
import com.unblocker.app.data.preferences.FilteringPreferences
import com.unblocker.app.services.NetworkTransportKind
import com.unblocker.app.services.QuickStartManager
import com.unblocker.app.services.ServiceStatus
import com.unblocker.app.services.TransportAutoPausePolicy
import com.unblocker.app.services.UnblockerVpnService
import com.unblocker.app.ui.adaptive.LocalWindowDimensions
import com.unblocker.app.ui.adaptive.WindowWidthClass
import com.unblocker.app.ui.components.HaikeiAtmosphericBackground
import com.unblocker.app.ui.components.SkeuomorphicCard
import com.unblocker.app.ui.motion.rememberBreathingPulse
import com.unblocker.app.ui.theme.AdultBlockedPurple
import com.unblocker.app.ui.theme.LocalIsDarkTheme
import com.unblocker.app.ui.theme.LocalVpnStateColors
import com.unblocker.app.ui.theme.Slate400
import com.unblocker.app.ui.theme.Slate800
import com.unblocker.app.ui.theme.TealAccent
import com.unblocker.app.ui.theme.rememberVpnStateColors
import kotlinx.coroutines.delay

/**
 * Renders the home shield start/stop control, adult-domain filtering toggle,
 * and screen capture protection toggle.
 *
 * @param preferences Source of filtering state and destination for user preference changes.
 * @param quickStartManager Service status source and stop controller.
 * @param onRequestVpnPermission Callback that requests consent and starts protection when appropriate.
 * @param contentPadding Parent navigation padding; its bottom inset is applied to scrolling content.
 * @param onOpenSettings Reserved settings navigation callback, currently unused by this screen.
 * @param onNavigateToLogs Reserved logs navigation callback, currently unused by this screen.
 */
@Composable
fun UnblockerScreen(
    preferences: FilteringPreferences,
    quickStartManager: QuickStartManager,
    onRequestVpnPermission: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onOpenSettings: () -> Unit = {},
    onNavigateToLogs: () -> Unit = {},
) {
    val dimensions = LocalWindowDimensions.current
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current

    val serviceStatus by quickStartManager.status.collectAsState()
    val isRunning = serviceStatus == ServiceStatus.RUNNING

    val adultBlockingEnabled by preferences.adultBlockingEnabled.collectAsState()
    val screenProtectionEnabled by preferences.screenProtectionEnabled.collectAsState()
    val pausedUntil by preferences.pausedUntil.collectAsState()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(pausedUntil) {
        nowMillis = System.currentTimeMillis()
        while (pausedUntil > nowMillis) {
            delay((pausedUntil - nowMillis).coerceAtMost(60_000L) + 50L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val autoPauseOnWifi by preferences.autoPauseOnWifi.collectAsState()
    val autoPauseOnCellular by preferences.autoPauseOnCellular.collectAsState()
    val activeTransport by preferences.activeTransport.collectAsState()
    val autoPausedTransport =
        TransportAutoPausePolicy.activePausedTransport(
            effectiveTransport = activeTransport,
            pauseOnWifi = autoPauseOnWifi,
            pauseOnCellular = autoPauseOnCellular,
        )

    // Private DNS (system DoT) bypasses the local DNS filter entirely. When active, ads and
    // trackers can leak through even with every extension enabled. Surface an actionable warning.
    val isPrivateDnsActive by UnblockerVpnService.isPrivateDnsActive.collectAsState()
    val privateDnsServer by UnblockerVpnService.privateDnsServerName.collectAsState()

    // Dynamic state-reactive colors
    val stateColors =
        rememberVpnStateColors(
            serviceStatus = serviceStatus,
            isDarkTheme = isDark,
        )

    // Breathing pulse motion primitive: active only when protection is running
    val pulseGlowScale =
        rememberBreathingPulse(
            enabled = isRunning,
            minScale = 0.96f,
            maxScale = 1.08f,
            durationMillis = 1800,
        )

    // Press interaction state and physics-based spring bounce
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        label = "pressScale",
    )

    val buttonSize = if (dimensions.widthClass == WindowWidthClass.COMPACT) 320.dp else 360.dp
    val outerGlowSize = if (dimensions.widthClass == WindowWidthClass.COMPACT) 380.dp else 420.dp

    // Status color transition tracking with outward radial wave animation
    var currentRenderStatus by remember { mutableStateOf(serviceStatus) }
    var previousRenderStatus by remember { mutableStateOf(serviceStatus) }
    val animProgress = remember { Animatable(1f) }

    LaunchedEffect(serviceStatus) {
        if (serviceStatus != currentRenderStatus) {
            previousRenderStatus = currentRenderStatus
            currentRenderStatus = serviceStatus
            animProgress.snapTo(0f)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            )
        }
    }

    val currentPainter = painterResource(id = getLogoResForStatus(currentRenderStatus))
    val previousPainter = painterResource(id = getLogoResForStatus(previousRenderStatus))

    CompositionLocalProvider(LocalVpnStateColors provides stateColors) {
        HaikeiAtmosphericBackground {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(
                            horizontal = if (dimensions.widthClass == WindowWidthClass.COMPACT) 24.dp else 48.dp,
                            vertical = 24.dp,
                        ).padding(bottom = contentPadding.calculateBottomPadding() + 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // CENTRAL HERO: SHIELD LOGO START/STOP BUTTON
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(outerGlowSize),
                ) {
                    // Ambient atmospheric breathing aura
                    Box(
                        modifier =
                            Modifier
                                .size(outerGlowSize)
                                .graphicsLayer {
                                    val glowScale = if (isRunning) pulseGlowScale else 1.0f
                                    scaleX = glowScale
                                    scaleY = glowScale
                                }.background(
                                    brush =
                                        Brush.radialGradient(
                                            colors =
                                                listOf(
                                                    stateColors.glowColor,
                                                    Color.Transparent,
                                                ),
                                        ),
                                    shape = CircleShape,
                                ),
                    )

                    // Interactive shield logo container without background border/card
                    val timedPauseActive = pausedUntil > nowMillis
                    val shieldActionDesc =
                        stringResource(
                            if (isRunning) {
                                R.string.home_shield_action_stop
                            } else {
                                R.string.home_shield_action_start
                            },
                        )
                    val shieldStateLabel =
                        when {
                            isRunning && autoPausedTransport == NetworkTransportKind.WIFI -> {
                                stringResource(R.string.home_shield_state_autopause_wifi)
                            }

                            isRunning && autoPausedTransport == NetworkTransportKind.CELLULAR -> {
                                stringResource(R.string.home_shield_state_autopause_cellular)
                            }

                            isRunning && timedPauseActive -> {
                                stringResource(R.string.home_shield_state_paused)
                            }

                            isRunning -> {
                                stringResource(R.string.home_shield_state_running)
                            }

                            serviceStatus == ServiceStatus.STARTING || serviceStatus == ServiceStatus.STOPPING -> {
                                stringResource(R.string.home_shield_state_transitional)
                            }

                            else -> {
                                stringResource(R.string.home_shield_state_stopped)
                            }
                        }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(buttonSize)
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }.semantics {
                                    role = Role.Button
                                    contentDescription = shieldActionDesc
                                    stateDescription = shieldStateLabel
                                }.clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = false, radius = buttonSize / 2),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (isRunning) {
                                            preferences.setProtectionEnabled(false)
                                            quickStartManager.stopBlockingServices()
                                        } else {
                                            onRequestVpnPermission()
                                        }
                                    },
                                ),
                    ) {
                        // Dynamic state-reactive logo with outward radial color animation
                        Canvas(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            val maxWaveRadius = size.minDimension * 0.44f
                            val progress = animProgress.value

                            if (progress >= 1f) {
                                with(currentPainter) {
                                    draw(size = size)
                                }
                            } else {
                                // 1. Base previous status image
                                with(previousPainter) {
                                    draw(size = size)
                                }

                                val currentRadius = progress * maxWaveRadius
                                if (currentRadius > 0f) {
                                    // 2. Target status image clipped to outward expanding circular wave from center
                                    val clipPath =
                                        Path().apply {
                                            addOval(
                                                Rect(
                                                    center = center,
                                                    radius = currentRadius,
                                                ),
                                            )
                                        }
                                    clipPath(clipPath) {
                                        with(currentPainter) {
                                            draw(size = size)
                                        }
                                    }

                                    // 3. Glowing energy wavefront expanding from center -> circle -> lines
                                    val waveColor =
                                        when (currentRenderStatus) {
                                            ServiceStatus.RUNNING -> TealAccent
                                            ServiceStatus.STARTING, ServiceStatus.STOPPING -> Color(0xFFFFB703)
                                            else -> Slate400
                                        }

                                    val waveAlpha = (1f - (progress * 0.35f)).coerceIn(0f, 1f)
                                    drawCircle(
                                        brush =
                                            Brush.radialGradient(
                                                colors =
                                                    listOf(
                                                        Color.Transparent,
                                                        waveColor.copy(alpha = 0.65f * waveAlpha),
                                                        waveColor.copy(alpha = 0.25f * waveAlpha),
                                                        Color.Transparent,
                                                    ),
                                                center = center,
                                                radius = (currentRadius + 14.dp.toPx()).coerceAtLeast(1f),
                                            ),
                                        radius = currentRadius + 10.dp.toPx(),
                                        center = center,
                                    )

                                    // Crisp bright leading edge ring
                                    drawCircle(
                                        color = waveColor.copy(alpha = 0.85f * waveAlpha),
                                        radius = currentRadius,
                                        center = center,
                                        style = Stroke(width = 2.5.dp.toPx()),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Accessible Live-Region VPN Status Pill (never relies on color alone)
                val timedPauseNow = pausedUntil > nowMillis
                val liveStatusText =
                    when {
                        isRunning && autoPausedTransport == NetworkTransportKind.WIFI -> {
                            stringResource(R.string.home_shield_state_autopause_wifi)
                        }

                        isRunning && autoPausedTransport == NetworkTransportKind.CELLULAR -> {
                            stringResource(R.string.home_shield_state_autopause_cellular)
                        }

                        isRunning && timedPauseNow -> {
                            stringResource(R.string.home_shield_state_paused)
                        }

                        isRunning -> {
                            stringResource(R.string.home_shield_state_running)
                        }

                        serviceStatus == ServiceStatus.STARTING || serviceStatus == ServiceStatus.STOPPING -> {
                            stringResource(R.string.home_shield_state_transitional)
                        }

                        else -> {
                            stringResource(R.string.home_shield_state_stopped)
                        }
                    }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier =
                        Modifier.semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                            heading()
                        },
                ) {
                    Text(
                        text = liveStatusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Private DNS bypass warning: when system Private DNS (DoT) is active, the local
                // DNS filter cannot see or block those queries. Ads and trackers leak through.
                if (isRunning && autoPausedTransport != null) {
                    SkeuomorphicCard(
                        modifier = Modifier.widthIn(max = 420.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text =
                                        if (autoPausedTransport == NetworkTransportKind.WIFI) {
                                            stringResource(R.string.qs_tile_subtitle_autopause_wifi)
                                        } else {
                                            stringResource(R.string.qs_tile_subtitle_autopause_cellular)
                                        },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.home_autopause_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (isRunning && isPrivateDnsActive) {
                    SkeuomorphicCard(
                        modifier = Modifier.widthIn(max = 420.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = stringResource(R.string.home_private_dns_active_chip),
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.home_private_dns_warning_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text =
                                        stringResource(
                                            R.string.home_private_dns_warning_body,
                                            privateDnsServer ?: stringResource(R.string.home_private_dns_system_resolver),
                                        ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 3. BELOW LOGO: ONLY THE 18+ CONTENT TOGGLE
                SkeuomorphicCard(
                    modifier = Modifier.widthIn(max = 420.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.home_adult_block_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = AdultBlockedPurple.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, AdultBlockedPurple.copy(alpha = 0.35f)),
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_adult_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AdultBlockedPurple,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.home_adult_block_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Switch(
                            checked = adultBlockingEnabled,
                            onCheckedChange = { enable ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                preferences.setAdultBlockingEnabled(enable)
                            },
                            colors =
                                SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = AdultBlockedPurple,
                                    uncheckedThumbColor = if (isDark) Slate400 else Color(0xFF64748B),
                                    uncheckedTrackColor = if (isDark) Slate800 else Color(0xFFE2E8F0),
                                ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. SCREEN CAPTURE PROTECTION TOGGLE
                SkeuomorphicCard(
                    modifier = Modifier.widthIn(max = 420.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_screen_protection_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.home_screen_protection_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Switch(
                            checked = screenProtectionEnabled,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                preferences.setScreenProtectionEnabled(enabled)
                            },
                            colors =
                                SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = if (isDark) Slate400 else Color(0xFF64748B),
                                    uncheckedTrackColor = if (isDark) Slate800 else Color(0xFFE2E8F0),
                                ),
                        )
                    }
                }
            }
        }
    }
}

private fun getLogoResForStatus(status: ServiceStatus): Int =
    when (status) {
        ServiceStatus.RUNNING -> com.unblocker.app.R.drawable.app_logo
        ServiceStatus.STARTING, ServiceStatus.STOPPING -> com.unblocker.app.R.drawable.app_logo_amber
        else -> com.unblocker.app.R.drawable.app_logo_off
    }
