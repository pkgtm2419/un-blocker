package com.unblocker.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import com.unblocker.data.db.entity.DailyStatEntity
import kotlinx.coroutines.flow.Flow

/**
 * Queries and updates for daily DNS traffic aggregate rows (WP-40 / F40).
 *
 * All counts are stored as cumulative daily totals keyed by [DailyStatEntity.dayEpoch].
 * Callers supply UTC-midnight epoch seconds as the row key.
 */
@Dao
interface DailyStatDao {
    /**
     * Increments all counters for an existing day row, or inserts a new row if absent.
     *
     * @param dayEpoch UTC midnight epoch in seconds for the target day.
     * @param totalDelta Additional queries to add to the daily total.
     * @param blockedDelta Additional blocked queries to add.
     * @param allowedDelta Additional allowed queries to add.
     * @param failedDelta Additional upstream failures to add.
     */
    @Query(
        """
        INSERT INTO daily_stat (day_epoch, total, blocked, allowed, failed)
        VALUES (:dayEpoch, :totalDelta, :blockedDelta, :allowedDelta, :failedDelta)
        ON CONFLICT(day_epoch) DO UPDATE SET
            total   = total   + excluded.total,
            blocked = blocked + excluded.blocked,
            allowed = allowed + excluded.allowed,
            failed  = failed  + excluded.failed
        """,
    )
    suspend fun upsertCounters(
        dayEpoch: Long,
        totalDelta: Long,
        blockedDelta: Long,
        allowedDelta: Long,
        failedDelta: Long,
    )

    /**
     * Observes all daily rows ordered by ascending day, limited to the most recent [limit] days.
     *
     * @param limit Maximum number of day rows to return; use 7 or 30 for chart windows.
     * @return Reactive list of daily aggregates for chart rendering.
     */
    @Query("SELECT * FROM daily_stat ORDER BY day_epoch DESC LIMIT :limit")
    fun getDailyStatsFlow(limit: Int): Flow<List<DailyStatEntity>>

    /**
     * Observes the aggregate totals across the most recent [limit] days.
     *
     * @param limit Window in days (typically 7 or 30).
     * @return Summed totals, or zero counts when no rows are present in the window.
     */
    @Query(
        """
        SELECT
            COALESCE(SUM(total),   0) AS total,
            COALESCE(SUM(blocked), 0) AS blocked,
            COALESCE(SUM(allowed), 0) AS allowed,
            COALESCE(SUM(failed),  0) AS failed
        FROM (SELECT * FROM daily_stat ORDER BY day_epoch DESC LIMIT :limit)
        """,
    )
    fun getWindowTotalsFlow(limit: Int): Flow<DailyWindowTotals>

    /**
     * Deletes rows whose day epoch is strictly older than [cutoffDayEpoch].
     *
     * @param cutoffDayEpoch Rows with [DailyStatEntity.dayEpoch] below this value are removed.
     */
    @Query("DELETE FROM daily_stat WHERE day_epoch < :cutoffDayEpoch")
    suspend fun pruneOlderThan(cutoffDayEpoch: Long)

    /**
     * Deletes all daily stat rows; used when the user clears local data.
     */
    @Query("DELETE FROM daily_stat")
    suspend fun clearAll()
}

/**
 * Summed query counts across a configured number of days.
 *
 * @property total Sum of [DailyStatEntity.total] across the queried window.
 * @property blocked Sum of [DailyStatEntity.blocked] across the queried window.
 * @property allowed Sum of [DailyStatEntity.allowed] across the queried window.
 * @property failed Sum of [DailyStatEntity.failed] across the queried window.
 */
data class DailyWindowTotals(
    val total: Long,
    val blocked: Long,
    val allowed: Long,
    val failed: Long,
)
