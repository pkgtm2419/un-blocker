package com.unblocker.app.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unblocker.data.db.dao.DailyListHitDao
import com.unblocker.data.db.dao.DailyStatDao
import com.unblocker.data.db.dao.DailyWindowTotals
import com.unblocker.data.db.dao.DomainLogDao
import com.unblocker.data.db.dao.ListHitTotal
import com.unblocker.data.db.entity.DailyStatEntity
import com.unblocker.data.db.entity.DomainStatEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * UI state for the statistics dashboard (WP-40 / F40).
 *
 * @property windowDays Currently selected chart window (7 or 30).
 * @property windowTotals Summed query counters across [windowDays].
 * @property dailyBars Bar-chart rows ordered by ascending day epoch, capped to [windowDays].
 * @property topBlocked Top 10 blocked domain aggregates from the lifetime domain_stats table.
 * @property isLoading Whether the UI is still waiting for the first emission.
 */
data class StatisticsUiState(
    val windowDays: Int = 7,
    val windowTotals: DailyWindowTotals = DailyWindowTotals(0L, 0L, 0L, 0L),
    val dailyBars: List<DailyStatEntity> = emptyList(),
    val topBlocked: List<DomainStatEntity> = emptyList(),
    val perListHits: List<ListHitTotal> = emptyList(),
    val isLoading: Boolean = true,
)

/**
 * ViewModel for the Statistics destination (WP-40 / F40, WP-42 / F42).
 *
 * Sources data from [DailyStatDao] (per-day counts), [DailyListHitDao] (per-list hit counts),
 * and [DomainLogDao] (top blocked domains).
 *
 * @property dailyStatDao Per-day aggregate DAO.
 * @property domainLogDao Domain-level aggregate DAO used for the top-blocked list.
 * @property dailyListHitDao Per-list hit counter DAO.
 */
@HiltViewModel
class StatisticsViewModel
    @Inject
    constructor(
        private val dailyStatDao: DailyStatDao,
        private val domainLogDao: DomainLogDao,
        private val dailyListHitDao: DailyListHitDao,
    ) : ViewModel() {
        private val _windowDays = MutableStateFlow(7)

        /** Currently selected chart window in days (7 or 30). */
        val windowDays: StateFlow<Int> = _windowDays.asStateFlow()

        /**
         * Reactive daily bar rows for the currently selected window, ordered ascending by day.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val dailyBarsFlow =
            _windowDays.flatMapLatest { days ->
                dailyStatDao.getDailyStatsFlow(days)
            }

        /**
         * Reactive summed totals for the currently selected window.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        private val windowTotalsFlow =
            _windowDays.flatMapLatest { days ->
                dailyStatDao.getWindowTotalsFlow(days)
            }

        /**
         * Top 10 most-blocked domains (counts only label; domain names shown in Logs).
         */
        private val topBlockedFlow =
            domainLogDao.getDomainStatsFlow(
                filter = 1,
                query = null,
                sortByCalls = 1,
                limit = 10,
            )

        @OptIn(ExperimentalCoroutinesApi::class)
        private val perListHitsFlow =
            _windowDays.flatMapLatest { days ->
                val todaySec = (System.currentTimeMillis() / 86_400_000L) * 86_400L
                val fromEpochSec = todaySec - (days - 1).coerceAtLeast(0) * 86_400L
                dailyListHitDao.getWindowListHitsFlow(fromEpochSec)
            }

        /**
         * Combined statistics UI state.
         *
         * Re-emits on any DAO change or window selection change.
         */
        val uiState: StateFlow<StatisticsUiState> =
            combine(
                _windowDays,
                dailyBarsFlow,
                windowTotalsFlow,
                topBlockedFlow,
                perListHitsFlow,
            ) { days, bars, totals, topBlocked, listHits ->
                StatisticsUiState(
                    windowDays = days,
                    windowTotals = totals,
                    // bars from DAO are DESC; reverse for ascending left-to-right chart display.
                    dailyBars = bars.asReversed(),
                    topBlocked = topBlocked,
                    perListHits = listHits.take(10),
                    isLoading = false,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = StatisticsUiState(isLoading = true),
            )

        /**
         * Toggles the chart window between 7 days and 30 days.
         */
        fun toggleWindow() {
            _windowDays.value = if (_windowDays.value == 7) 30 else 7
        }
    }
