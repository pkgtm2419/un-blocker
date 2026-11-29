package com.unblocker.app.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.unblocker.app.R
import com.unblocker.app.data.model.ExtensionPreset
import com.unblocker.app.services.SystemHardeningChecker
import com.unblocker.app.ui.components.SkeuomorphicCard
import com.unblocker.app.ui.components.SystemHardeningWizard
import com.unblocker.app.ui.theme.AllowedGreen
import java.util.Locale

/**
 * Guided 7-step setup wizard with privacy overview, Android permissions, preset & regional
 * list selection, hardening check, and final START action (WP-41 / F41).
 *
 * @param onNavigateBack Invoked when navigating back from step 0.
 * @param onComplete Invoked after completing or skipping onboarding to land on Home.
 * @param onStartProtection Invoked when tapping the final START button.
 * @param viewModel Hilt-injected [OnboardingViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onNavigateBack: () -> Unit,
    onComplete: () -> Unit,
    onStartProtection: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshDevicePosture()
    }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshDevicePosture()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val vpnLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            viewModel.refreshDevicePosture(vpnConsentGranted = result.resultCode == Activity.RESULT_OK)
        }

    val notificationLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) { granted ->
            viewModel.refreshDevicePosture(notificationsGranted = granted)
        }

    BackHandler {
        if (!viewModel.previousStep()) {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.onboarding_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (!viewModel.previousStep()) {
                                onNavigateBack()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            viewModel.skipOnboarding()
                            onComplete()
                        },
                    ) {
                        Text(text = stringResource(R.string.onboarding_skip))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        bottomBar = {
            OnboardingBottomBar(
                currentStep = uiState.currentStep,
                onBack = {
                    if (!viewModel.previousStep()) {
                        onNavigateBack()
                    }
                },
                onNext = { viewModel.nextStep() },
                onStart = {
                    viewModel.completeOnboardingAndApplySelections()
                    onStartProtection()
                    onComplete()
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OnboardingProgressDots(
                totalSteps = OnboardingStep.entries.size,
                currentIndex = uiState.currentStep.ordinal,
            )

            when (uiState.currentStep) {
                OnboardingStep.PRIVACY_PROMISE -> {
                    OnboardingHeroHeader(
                        icon = Icons.Default.Shield,
                        title = stringResource(R.string.onboarding_step_privacy_title),
                        subtitle = stringResource(R.string.onboarding_step_privacy_body),
                    )
                    SkeuomorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.app_privacy_pillars),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_step_privacy_boundaries),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                OnboardingStep.VPN_CONSENT -> {
                    OnboardingHeroHeader(
                        icon = Icons.Default.VpnKey,
                        title = stringResource(R.string.onboarding_step_vpn_title),
                        subtitle = stringResource(R.string.onboarding_step_vpn_body),
                    )
                    PermissionStatusCard(
                        granted = uiState.vpnConsentGranted,
                        grantedLabel = stringResource(R.string.onboarding_status_granted),
                        neededLabel = stringResource(R.string.onboarding_status_optional_or_needed),
                        actionLabel = stringResource(R.string.onboarding_grant_vpn_button),
                        onAction = {
                            val prepareIntent = VpnService.prepare(context)
                            if (prepareIntent != null) {
                                vpnLauncher.launch(prepareIntent)
                            } else {
                                viewModel.refreshDevicePosture(vpnConsentGranted = true)
                            }
                        },
                    )
                }

                OnboardingStep.NOTIFICATIONS -> {
                    OnboardingHeroHeader(
                        icon = Icons.Default.Notifications,
                        title = stringResource(R.string.onboarding_step_notifications_title),
                        subtitle = stringResource(R.string.onboarding_step_notifications_body),
                    )
                    val isGranted =
                        uiState.notificationsGranted ||
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                    PermissionStatusCard(
                        granted = isGranted,
                        grantedLabel = stringResource(R.string.onboarding_status_granted),
                        neededLabel = stringResource(R.string.onboarding_status_optional_or_needed),
                        actionLabel = stringResource(R.string.onboarding_grant_notifications_button),
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val alreadyGranted =
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) == PackageManager.PERMISSION_GRANTED
                                if (alreadyGranted) {
                                    viewModel.refreshDevicePosture(notificationsGranted = true)
                                } else {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                viewModel.refreshDevicePosture(notificationsGranted = true)
                            }
                        },
                    )
                }

                OnboardingStep.BATTERY_OPTIMIZATION -> {
                    OnboardingHeroHeader(
                        icon = Icons.Default.BatteryChargingFull,
                        title = stringResource(R.string.onboarding_step_battery_title),
                        subtitle = stringResource(R.string.onboarding_step_battery_body),
                    )
                    PermissionStatusCard(
                        granted = uiState.hardeningPosture.isBatteryOptimizationIgnored,
                        grantedLabel = stringResource(R.string.onboarding_status_granted),
                        neededLabel = stringResource(R.string.onboarding_status_optional_or_needed),
                        actionLabel = stringResource(R.string.onboarding_grant_battery_button),
                        onAction = {
                            runCatching {
                                context.startActivity(SystemHardeningChecker.createBatteryOptimizationIntent(context))
                            }
                        },
                    )
                }

                OnboardingStep.PRESET_PICKER -> {
                    OnboardingHeroHeader(
                        icon = Icons.Default.Tune,
                        title = stringResource(R.string.onboarding_step_preset_title),
                        subtitle = stringResource(R.string.onboarding_step_preset_body),
                    )
                    val manufacturer = uiState.hardeningPosture.manufacturer.lowercase(Locale.ROOT)
                    val hasOemSupport =
                        manufacturer.contains("samsung") ||
                            manufacturer.contains("xiaomi") ||
                            manufacturer.contains("redmi") ||
                            manufacturer.contains("poco")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExtensionPreset.entries.forEach { preset ->
                            val selected = uiState.selectedPreset == preset
                            Surface(
                                onClick = { viewModel.selectPreset(preset) },
                                shape = RoundedCornerShape(14.dp),
                                color =
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                border =
                                    BorderStroke(
                                        1.dp,
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                    ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { viewModel.selectPreset(preset) },
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = stringResource(preset.titleRes),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (hasOemSupport && preset == ExtensionPreset.RECOMMENDED) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                ) {
                                                    Text(
                                                        text =
                                                            stringResource(
                                                                R.string.onboarding_oem_suggested_badge,
                                                                uiState.hardeningPosture.manufacturer,
                                                            ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(preset.descriptionRes),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.suggestedRegionalLists.isNotEmpty()) {
                            SkeuomorphicCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Public,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.onboarding_regional_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.onboarding_regional_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    uiState.suggestedRegionalLists.forEach { ext ->
                                        val optedIn = ext.id in uiState.acceptedRegionalIds
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ext.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text = ext.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Switch(
                                                checked = optedIn,
                                                onCheckedChange = { checked ->
                                                    viewModel.toggleRegionalSuggestion(ext.id, checked)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OnboardingStep.HARDENING_CHECK -> {
                    OnboardingHeroHeader(
                        icon = Icons.Default.Security,
                        title = stringResource(R.string.onboarding_step_hardening_title),
                        subtitle = stringResource(R.string.onboarding_step_hardening_body),
                    )
                    SystemHardeningWizard(
                        posture = uiState.hardeningPosture,
                        onRefreshRequested = { viewModel.refreshDevicePosture() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OnboardingStep.READY_TO_START -> {
                    OnboardingHeroHeader(
                        icon = Icons.Default.RocketLaunch,
                        title = stringResource(R.string.onboarding_step_ready_title),
                        subtitle = stringResource(R.string.onboarding_step_ready_body),
                    )
                    SkeuomorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text =
                                    stringResource(
                                        R.string.onboarding_summary_preset,
                                        stringResource(uiState.selectedPreset.shortTitleRes),
                                    ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text =
                                    stringResource(
                                        R.string.onboarding_summary_regional_count,
                                        uiState.acceptedRegionalIds.size,
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingProgressDots(
    totalSteps: Int,
    currentIndex: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalSteps) { index ->
            val active = index == currentIndex
            Box(
                modifier =
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = if (active) 20.dp else 8.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
            )
        }
    }
}

@Composable
private fun OnboardingHeroHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(12.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PermissionStatusCard(
    granted: Boolean,
    grantedLabel: String,
    neededLabel: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    SkeuomorphicCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (granted) AllowedGreen else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (granted) grantedLabel else neededLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (granted) AllowedGreen else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (!granted) {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    currentStep: OnboardingStep,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onStart: () -> Unit,
) {
    Surface(
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (currentStep != OnboardingStep.PRIVACY_PROMISE) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(R.string.action_back))
                }
            }
            if (currentStep == OnboardingStep.READY_TO_START) {
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(R.string.onboarding_start_button), fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(R.string.onboarding_next))
                }
            }
        }
    }
}
