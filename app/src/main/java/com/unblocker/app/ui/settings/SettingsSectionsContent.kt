package com.unblocker.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unblocker.app.R
import com.unblocker.app.data.preferences.BlockingMode
import com.unblocker.app.data.preferences.FilteringTier
import com.unblocker.app.services.HardeningPosture
import com.unblocker.app.services.ServiceStatus
import com.unblocker.app.services.UnblockerVpnService
import com.unblocker.app.ui.components.AgentStatusPanel
import com.unblocker.app.ui.components.FilteringTierCard
import com.unblocker.app.ui.components.SkeuomorphicCard
import com.unblocker.app.ui.components.SystemHardeningWizard
import com.unblocker.app.ui.theme.Slate700
import com.unblocker.app.ui.theme.Slate800
import com.unblocker.app.ui.theme.TealPrimary

@Composable
internal fun ProtectionSectionContent(
    filteringTier: FilteringTier,
    onTierSelected: (FilteringTier) -> Unit,
    adBlockingEnabled: Boolean,
    onAdBlockingChanged: (Boolean) -> Unit,
    adultBlockingEnabled: Boolean,
    onAdultBlockingChanged: (Boolean) -> Unit,
    blockingMode: BlockingMode,
    onBlockingModeSelected: (BlockingMode) -> Unit,
    autoPauseOnWifi: Boolean = false,
    onAutoPauseOnWifiChanged: (Boolean) -> Unit = {},
    autoPauseOnCellular: Boolean = false,
    onAutoPauseOnCellularChanged: (Boolean) -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FilteringTierCard(
            currentTier = filteringTier,
            onTierSelected = onTierSelected,
        )

        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_ad_blocking_title),
                    subtitle = stringResource(R.string.settings_ad_blocking_subtitle),
                    checked = adBlockingEnabled,
                    onCheckedChange = onAdBlockingChanged,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsToggleRow(
                    title = stringResource(R.string.home_adult_block_title),
                    subtitle = stringResource(R.string.home_adult_block_subtitle),
                    checked = adultBlockingEnabled,
                    onCheckedChange = onAdultBlockingChanged,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = stringResource(R.string.settings_policy_mode_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                PolicyModeOptionRow(
                    selected = blockingMode == BlockingMode.SMART,
                    title = stringResource(R.string.settings_policy_mode_smart),
                    description = stringResource(R.string.settings_policy_mode_smart_desc),
                    onClick = { onBlockingModeSelected(BlockingMode.SMART) },
                )

                PolicyModeOptionRow(
                    selected = blockingMode == BlockingMode.APPROVED_ONLY,
                    title = stringResource(R.string.settings_policy_mode_approved_only),
                    description = stringResource(R.string.settings_policy_mode_approved_only_desc),
                    onClick = { onBlockingModeSelected(BlockingMode.APPROVED_ONLY) },
                )
            }
        }

        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.settings_autopause_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                SettingsToggleRow(
                    title = stringResource(R.string.settings_autopause_wifi_title),
                    subtitle = stringResource(R.string.settings_autopause_wifi_subtitle),
                    checked = autoPauseOnWifi,
                    onCheckedChange = onAutoPauseOnWifiChanged,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsToggleRow(
                    title = stringResource(R.string.settings_autopause_cellular_title),
                    subtitle = stringResource(R.string.settings_autopause_cellular_subtitle),
                    checked = autoPauseOnCellular,
                    onCheckedChange = onAutoPauseOnCellularChanged,
                )
            }
        }
    }
}

@Composable
internal fun FiltersSectionContent(onNavigateToExtensions: () -> Unit) {
    SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_hosts_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TealPrimary.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = stringResource(R.string.settings_hosts_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.settings_hosts_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onNavigateToExtensions,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.settings_manage_filters),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
internal fun RulesSectionContent(
    onNavigateToExceptions: () -> Unit,
    excludedAppsCount: Int = 0,
    onManageExcludedApps: () -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Rule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_section_rules_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.settings_rules_card_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onNavigateToExceptions,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.settings_rules_open_button),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_excluded_apps_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TealPrimary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_excluded_apps_count_badge, excludedAppsCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.settings_excluded_apps_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onManageExcludedApps,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.settings_excluded_apps_button),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
internal fun LearningSectionContent(
    daysSinceInstall: Int,
    blockAnalyticsBreakage: Boolean,
    onBlockAnalyticsBreakageChanged: (Boolean) -> Unit,
    onNavigateToStatistics: () -> Unit,
) {
    OnDeviceLearningCard(
        daysSinceInstall = daysSinceInstall,
        blockAnalyticsBreakage = blockAnalyticsBreakage,
        onBlockAnalyticsBreakageChanged = onBlockAnalyticsBreakageChanged,
        modifier = Modifier.fillMaxWidth(),
        onNavigateToStatistics = onNavigateToStatistics,
    )
}

/**
 * Displays the active on-device learning window age, Strict Analytics Blocking toggle,
 * and an optional button to open the Protection Statistics dashboard.
 *
 * @param daysSinceInstall One-based age of the current on-device learning window.
 * @param blockAnalyticsBreakage Whether strict analytics blocking is enabled.
 * @param onBlockAnalyticsBreakageChanged Callback invoked when the toggle changes.
 * @param modifier Layout modifier applied to the root card container.
 * @param onNavigateToStatistics Optional callback showing the Statistics shortcut when non-null.
 */
@Composable
internal fun OnDeviceLearningCard(
    daysSinceInstall: Int,
    blockAnalyticsBreakage: Boolean,
    onBlockAnalyticsBreakageChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToStatistics: (() -> Unit)? = null,
) {
    SkeuomorphicCard(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_section_learning_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = stringResource(R.string.settings_learning_age, daysSinceInstall),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsToggleRow(
                title = stringResource(R.string.settings_learning_breakage_title),
                subtitle = stringResource(R.string.settings_learning_breakage_subtitle),
                checked = blockAnalyticsBreakage,
                onCheckedChange = onBlockAnalyticsBreakageChanged,
            )

            if (onNavigateToStatistics != null) {
                OutlinedButton(
                    onClick = onNavigateToStatistics,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_stats_open_button),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PrivacySectionContent(
    isQueryLoggingPaused: Boolean,
    onQueryLoggingPausedChanged: (Boolean) -> Unit,
    hideFromRecents: Boolean = false,
    onHideFromRecentsChanged: (Boolean) -> Unit = {},
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onRequestClearHistory: () -> Unit,
    onBackupSettings: () -> Unit,
    onRestoreSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_privacy_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_pause_logging_title),
                    subtitle = stringResource(R.string.settings_pause_logging_subtitle),
                    checked = isQueryLoggingPaused,
                    onCheckedChange = onQueryLoggingPausedChanged,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                SettingsToggleRow(
                    title = stringResource(R.string.settings_hide_recents_title),
                    subtitle = stringResource(R.string.settings_hide_recents_subtitle),
                    checked = hideFromRecents,
                    onCheckedChange = onHideFromRecentsChanged,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onExportCsv,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.logs_export_csv),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    OutlinedButton(
                        onClick = onExportJson,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.logs_export_json),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onRequestClearHistory,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.logs_clear_history),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_backup_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_backup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onBackupSettings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_backup_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Button(
                        onClick = onRestoreSettings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_restore_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AutomationSectionContent(
    isDark: Boolean,
    autoRestartOnBoot: Boolean,
    onAutoRestartOnBootChanged: (Boolean) -> Unit,
    healthCheckMinutes: Int,
    automationEnabled: Boolean = false,
    onAutomationEnabledChanged: (Boolean) -> Unit = {},
    automationToken: String = "",
    onCopyAutomationToken: () -> Unit = {},
    onRegenerateAutomationToken: () -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_automation_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_auto_boot_title),
                    subtitle = stringResource(R.string.settings_auto_boot_subtitle),
                    checked = autoRestartOnBoot,
                    onCheckedChange = onAutoRestartOnBootChanged,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_watchdog_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_watchdog_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDark) Slate800 else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isDark) Slate700 else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_watchdog_interval, healthCheckMinutes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_automation_api_title),
                    subtitle = stringResource(R.string.settings_automation_api_subtitle),
                    checked = automationEnabled,
                    onCheckedChange = onAutomationEnabledChanged,
                )
                if (automationEnabled && automationToken.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.settings_automation_token_label, automationToken),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_automation_actions_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onCopyAutomationToken,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_automation_copy_token),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        TextButton(
                            onClick = onRegenerateAutomationToken,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.settings_automation_regenerate_token))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppearanceSectionContent(
    themeMode: com.unblocker.app.ui.theme.ThemeMode = com.unblocker.app.ui.theme.ThemeMode.SYSTEM,
    onThemeModeSelected: (com.unblocker.app.ui.theme.ThemeMode) -> Unit = {},
    dynamicColorEnabled: Boolean = false,
    onDynamicColorChanged: (Boolean) -> Unit = {},
    accentPalette: com.unblocker.app.ui.theme.AppAccent = com.unblocker.app.ui.theme.AppAccent.TEAL,
    onAccentSelected: (com.unblocker.app.ui.theme.AppAccent) -> Unit = {},
    appLanguage: String = "",
    onAppLanguageSelected: (String) -> Unit = {},
    onOpenBeyondDnsGuide: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.unblocker.app.ui.theme.ThemeMode.entries.forEach { mode ->
                        val titleRes =
                            when (mode) {
                                com.unblocker.app.ui.theme.ThemeMode.SYSTEM -> R.string.settings_theme_system
                                com.unblocker.app.ui.theme.ThemeMode.LIGHT -> R.string.settings_theme_light
                                com.unblocker.app.ui.theme.ThemeMode.DARK -> R.string.settings_theme_dark
                                com.unblocker.app.ui.theme.ThemeMode.AMOLED -> R.string.settings_theme_amoled
                            }
                        val descRes =
                            when (mode) {
                                com.unblocker.app.ui.theme.ThemeMode.SYSTEM -> R.string.settings_theme_system_desc
                                com.unblocker.app.ui.theme.ThemeMode.LIGHT -> R.string.settings_theme_light_desc
                                com.unblocker.app.ui.theme.ThemeMode.DARK -> R.string.settings_theme_dark_desc
                                com.unblocker.app.ui.theme.ThemeMode.AMOLED -> R.string.settings_theme_amoled_desc
                            }
                        PolicyModeOptionRow(
                            selected = themeMode == mode,
                            title = stringResource(titleRes),
                            description = stringResource(descRes),
                            onClick = { onThemeModeSelected(mode) },
                        )
                    }
                }

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_dynamic_color_title),
                        subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
                        checked = dynamicColorEnabled,
                        onCheckedChange = onDynamicColorChanged,
                    )
                }

                if (!dynamicColorEnabled || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = stringResource(R.string.settings_accent_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val isDark = com.unblocker.app.ui.theme.LocalIsDarkTheme.current
                        com.unblocker.app.ui.theme.AppAccent.entries.forEach { accent ->
                            val selected = accentPalette == accent
                            val swatch = if (isDark) accent.darkPrimary else accent.lightPrimary
                            val labelRes =
                                when (accent) {
                                    com.unblocker.app.ui.theme.AppAccent.TEAL -> R.string.settings_accent_teal
                                    com.unblocker.app.ui.theme.AppAccent.BLUE -> R.string.settings_accent_blue
                                    com.unblocker.app.ui.theme.AppAccent.INDIGO -> R.string.settings_accent_indigo
                                    com.unblocker.app.ui.theme.AppAccent.EMERALD -> R.string.settings_accent_emerald
                                    com.unblocker.app.ui.theme.AppAccent.AMBER -> R.string.settings_accent_amber
                                    com.unblocker.app.ui.theme.AppAccent.ROSE -> R.string.settings_accent_rose
                                }
                            val swatchLabel = stringResource(labelRes)
                            Surface(
                                onClick = { onAccentSelected(accent) },
                                shape = CircleShape,
                                color = swatch,
                                border =
                                    if (selected) {
                                        BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                modifier =
                                    Modifier
                                        .size(48.dp)
                                        .weight(1f)
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = swatchLabel
                                        },
                            ) {
                                if (selected) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (isDark) accent.darkOnPrimary else accent.lightOnPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    Box(contentAlignment = Alignment.Center) {}
                                }
                            }
                        }
                    }
                }
            }
        }

        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_language_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                com.unblocker.app.data.preferences.AppLanguageOption.entries.forEach { option ->
                    PolicyModeOptionRow(
                        selected = appLanguage == option.tag,
                        title = stringResource(option.titleRes),
                        description =
                            if (option == com.unblocker.app.data.preferences.AppLanguageOption.SYSTEM) {
                                stringResource(R.string.settings_language_system_desc)
                            } else {
                                option.tag
                            },
                        onClick = { onAppLanguageSelected(option.tag) },
                    )
                }
            }
        }

        BeyondDnsCompanionCard(onOpenGuide = onOpenBeyondDnsGuide)

        SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onNavigateToOnboarding,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_onboarding_open_button),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
internal fun HealthSectionContent(
    isDark: Boolean,
    serviceStatus: ServiceStatus,
    isPrivateDnsActive: Boolean,
    privateDnsServerName: String?,
    posture: HardeningPosture,
    onRefreshPosture: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onOpenVpnSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AgentStatusPanel(
            serviceStatus = serviceStatus,
            isPrivateDnsActive = isPrivateDnsActive,
            privateDnsServerName = privateDnsServerName,
            onOpenSettings = onOpenNetworkSettings,
        )

        if (UnblockerVpnService.shouldWarn(isPrivateDnsActive, privateDnsServerName)) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            if (isDark) {
                                androidx.compose.ui.graphics
                                    .Color(0xFF451A03)
                            } else {
                                androidx.compose.ui.graphics
                                    .Color(0xFFFFFBEB)
                            },
                    ),
                border =
                    BorderStroke(
                        1.dp,
                        if (isDark) {
                            androidx.compose.ui.graphics
                                .Color(0xFFD97706)
                        } else {
                            androidx.compose.ui.graphics
                                .Color(0xFFF59E0B)
                        },
                    ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.settings_private_dns_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            if (isDark) {
                                androidx.compose.ui.graphics
                                    .Color(0xFFFDE68A)
                            } else {
                                androidx.compose.ui.graphics
                                    .Color(0xFF92400E)
                            },
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onOpenNetworkSettings) {
                        Text(
                            text = stringResource(R.string.settings_open_network_settings),
                            color =
                                if (isDark) {
                                    androidx.compose.ui.graphics
                                        .Color(0xFFFBBF24)
                                } else {
                                    androidx.compose.ui.graphics
                                        .Color(0xFFB45309)
                                },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenVpnSettings,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Default.VpnKey,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_always_on_vpn),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        SystemHardeningWizard(
            posture = posture,
            onRefreshRequested = onRefreshPosture,
        )
    }
}

@Composable
internal fun AboutSectionContent(
    versionName: String,
    onNavigateToAbout: () -> Unit,
    onOpenRepository: () -> Unit,
) {
    SkeuomorphicCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_brand_version, versionName),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.app_privacy_pillars),
                style = MaterialTheme.typography.labelSmall,
                color = TealPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_about_desc),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onNavigateToAbout,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_about_open_button),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onOpenRepository,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_github_license),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
        )
    }
}

@Composable
private fun PolicyModeOptionRow(
    selected: Boolean,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color =
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            },
        border =
            BorderStroke(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
