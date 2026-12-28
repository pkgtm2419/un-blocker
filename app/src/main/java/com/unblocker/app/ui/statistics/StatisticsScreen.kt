package com.unblocker.app.ui.statistics

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.unblocker.app.R
import com.unblocker.app.data.preferences.FilteringPreferences
import com.unblocker.app.ui.components.SkeuomorphicCard
import com.unblocker.app.ui.settings.OnDeviceLearningCard
import com.unblocker.app.ui.theme.AdBlockedRed
import com.unblocker.app.ui.theme.AllowedGreen
import com.unblocker.app.ui.theme.LocalIsDarkTheme
import com.unblocker.app.ui.theme.TealAccent
import com.unblocker.data.db.entity.DailyStatEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full statistics dashboard destination (WP-40 / F40).
 *
 * Displays a 7/30-day bar chart (Compose Canvas), block rate summary, today's totals,
 * top 10 blocked domains from lifetime domain_stats aggregates, and (when [preferences] is
 * supplied) the On-Device Learning window age and Strict Analytics Blocking toggle.
 * No chart dependency is added; rendering uses only Compose Canvas primitives.
 *
 * @param onNavigateBack Called when the user taps the back navigation icon.
 * @param preferences Optional persisted preferences used to display on-device learning controls.
 * @param viewModel Hilt-injected [StatisticsViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    onNavigateBack: () -> Unit,
    preferences: FilteringPreferences? = null,
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = LocalIsDarkTheme.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.stats_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    // Window toggle chip (7d / 30d)
                    FilterChip(
                        selected = uiState.windowDays == 7,
                        onClick = { if (uiState.windowDays != 7) viewModel.toggleWindow() },
                        label = { Text(stringResource(R.string.stats_window_7d)) },
                        modifier = Modifier.padding(end = 4.dp),
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealAccent.copy(alpha = 0.18f),
                                selectedLabelColor = TealAccent,
                            ),
                    )
                    FilterChip(
                        selected = uiState.windowDays == 30,
                        onClick = { if (uiState.windowDays != 30) viewModel.toggleWindow() },
                        label = { Text(stringResource(R.string.stats_window_30d)) },
                        modifier = Modifier.padding(end = 8.dp),
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealAccent.copy(alpha = 0.18f),
                                selectedLabelColor = TealAccent,
                            ),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = TealAccent)
            }
            return@Scaffold
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // — Summary totals card
            SkeuomorphicCard(modifier = Modifier.widthIn(max = 420.dp)) {
                val totals = uiState.windowTotals
                val blockRate = if (totals.total > 0) (totals.blocked * 100L / totals.total) else 0L
                val windowLabel =
                    if (uiState.windowDays == 7) {
                        stringResource(R.string.stats_window_7d)
                    } else {
                        stringResource(R.string.stats_window_30d)
                    }
                Text(
                    text = stringResource(R.string.stats_summary_title, windowLabel),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatMetric(
                        label = stringResource(R.string.stats_total_queries),
                        value = totals.total.toString(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    StatMetric(
                        label = stringResource(R.string.stats_blocked),
                        value = totals.blocked.toString(),
                        color = AdBlockedRed,
                    )
                    StatMetric(
                        label = stringResource(R.string.stats_allowed),
                        value = totals.allowed.toString(),
                        color = AllowedGreen,
                    )
                    StatMetric(
                        label = stringResource(R.string.stats_block_rate),
                        value = "$blockRate%",
                        color = TealAccent,
                    )
                }
                if (totals.total == 0L) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.stats_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // — On-device learning controls card
            if (preferences != null) {
                val blockAnalyticsBreakage by preferences.blockAnalyticsBreakage.collectAsState()
                OnDeviceLearningCard(
                    daysSinceInstall = preferences.getDaysSinceInstall(),
                    blockAnalyticsBreakage = blockAnalyticsBreakage,
                    onBlockAnalyticsBreakageChanged = { preferences.setBlockAnalyticsBreakage(it) },
                    modifier = Modifier.widthIn(max = 420.dp),
                )
            }

            // — Bar chart card
            if (uiState.dailyBars.isNotEmpty()) {
                SkeuomorphicCard(modifier = Modifier.widthIn(max = 420.dp)) {
                    Text(
                        text = stringResource(R.string.stats_chart_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val chartCd = stringResource(R.string.stats_chart_content_description)
                    DnsBarChart(
                        bars = uiState.dailyBars,
                        isDark = isDark,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .semantics {
                                    contentDescription = chartCd
                                },
                    )
                    // Date range caption + Legend
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = dayEpochToLabel(uiState.dailyBars.first().dayEpoch),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (uiState.dailyBars.size > 1) {
                            Text(
                                text = dayEpochToLabel(uiState.dailyBars.last().dayEpoch),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ChartLegendItem(
                            color = AdBlockedRed,
                            label = stringResource(R.string.stats_blocked),
                        )
                        ChartLegendItem(
                            color = AllowedGreen,
                            label = stringResource(R.string.stats_allowed),
                        )
                        ChartLegendItem(
                            color = Color(0xFFF59E0B),
                            label = stringResource(R.string.stats_failed),
                        )
                    }
                }
            }

            // — Top blocked domains
            if (uiState.topBlocked.isNotEmpty()) {
                SkeuomorphicCard(modifier = Modifier.widthIn(max = 420.dp)) {
                    Text(
                        text = stringResource(R.string.stats_top_blocked_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    uiState.topBlocked.forEachIndexed { index, stat ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(24.dp),
                            )
                            Text(
                                text = stat.domain,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AdBlockedRed.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = stat.blockedCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdBlockedRed,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.stats_top_blocked_footnote),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // — Per-list block counters (WP-42 / F42)
            if (uiState.perListHits.isNotEmpty()) {
                SkeuomorphicCard(modifier = Modifier.widthIn(max = 420.dp)) {
                    Text(
                        text = stringResource(R.string.stats_per_list_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    uiState.perListHits.forEach { hit ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = hit.listId,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = TealAccent.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = hit.hitCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp)) // bottom nav clearance
        }
    }
}

/** Single stat label + value column used in the summary card. */
@Composable
private fun StatMetric(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Small colored dot + label for the chart legend. */
@Composable
private fun ChartLegendItem(
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            modifier = Modifier.size(8.dp),
            shape = CircleShape,
            color = color,
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Compose Canvas bar chart rendering blocked (red) and allowed (green) stacked bars per day.
 *
 * Uses only standard `androidx.compose.foundation.Canvas`; no chart library dependency.
 * Bars are drawn in ascending day order (oldest left, newest right). The chart is purely visual;
 * the accessible text summary is provided via [Modifier.semantics] contentDescription on the caller.
 *
 * @param bars Daily aggregate rows, expected in ascending day order.
 * @param isDark Whether the current theme is dark (affects bar opacity).
 * @param modifier Layout modifier for the Canvas.
 */
@Composable
private fun DnsBarChart(
    bars: List<DailyStatEntity>,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val blockedColor = AdBlockedRed
    val allowedColor = AllowedGreen
    val failedColor = Color(0xFFF59E0B)
    val gridColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)

    Canvas(modifier = modifier) {
        if (bars.isEmpty()) return@Canvas

        val maxTotal = bars.maxOf { it.total }.coerceAtLeast(1L).toFloat()
        val barCount = bars.size
        val chartWidth = size.width
        val chartHeight = size.height
        val barSpacing = 4.dp.toPx()
        val barWidth = ((chartWidth - (barCount - 1) * barSpacing) / barCount).coerceAtLeast(4f)
        val cornerR = CornerRadius(2.dp.toPx(), 2.dp.toPx())

        // Draw 3 horizontal grid lines
        val gridLines = 3
        repeat(gridLines) { i ->
            val y = chartHeight * (1f - (i + 1f) / gridLines)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(chartWidth, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        // Draw bars
        bars.forEachIndexed { index, stat ->
            val x = index * (barWidth + barSpacing)
            val blockedFraction = (stat.blocked.toFloat() / maxTotal)
            val allowedFraction = (stat.allowed.toFloat() / maxTotal)
            val failedFraction = (stat.failed.toFloat() / maxTotal)

            val blockedH = (blockedFraction * chartHeight).coerceAtLeast(if (stat.blocked > 0) 2f else 0f)
            val allowedH = (allowedFraction * chartHeight).coerceAtLeast(if (stat.allowed > 0) 2f else 0f)
            val failedH = (failedFraction * chartHeight).coerceAtLeast(if (stat.failed > 0) 2f else 0f)

            var stackTop = chartHeight

            // Allowed (bottom)
            if (allowedH > 0f) {
                stackTop -= allowedH
                drawRoundRect(
                    color = allowedColor.copy(alpha = 0.85f),
                    topLeft = Offset(x, stackTop),
                    size = Size(barWidth, allowedH),
                    cornerRadius = cornerR,
                )
            }

            // Blocked (middle)
            if (blockedH > 0f) {
                stackTop -= blockedH
                drawRoundRect(
                    color = blockedColor.copy(alpha = 0.85f),
                    topLeft = Offset(x, stackTop),
                    size = Size(barWidth, blockedH),
                    cornerRadius = cornerR,
                )
            }

            // Failed (top)
            if (failedH > 0f) {
                stackTop -= failedH
                drawRoundRect(
                    color = failedColor.copy(alpha = 0.75f),
                    topLeft = Offset(x, stackTop),
                    size = Size(barWidth, failedH),
                    cornerRadius = cornerR,
                )
            }
        }
    }
}

/** Returns a short UTC date label (e.g. "Nov 29") from a UTC day epoch in seconds. */
private fun dayEpochToLabel(dayEpochSec: Long): String {
    val sdf =
        SimpleDateFormat("MMM d", Locale.getDefault()).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
    return sdf.format(Date(dayEpochSec * 1000L))
}
