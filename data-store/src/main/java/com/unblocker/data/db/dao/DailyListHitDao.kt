package com.unblocker.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import com.unblocker.data.db.entity.DailyListHitEntity
import kotlinx.coroutines.flow.Flow

/**
 * Queries and updates for daily per-list block hit counters (WP-42 / F42).
 */
@Dao
interface DailyListHitDao {
    /**
     * Increments the daily block hit count for [listId] on [dayEpoch], inserting if absent.
     *
     * @param dayEpoch UTC midnight epoch in seconds.
     * @param listId Matched catalog list identifier or policy source label.
     * @param delta Number of newly observed blocks to add.
     */
    @Query(
        """
        INSERT INTO daily_list_hit (day_epoch, list_id, hit_count)
        VALUES (:dayEpoch, :listId, :delta)
        ON CONFLICT(day_epoch, list_id) DO UPDATE SET
            hit_count = hit_count + excluded.hit_count
        """,
    )
    suspend fun upsertHitCount(
        dayEpoch: Long,
        listId: String,
        delta: Long,
    )

    /**
     * Observes hit rows for a specific UTC [dayEpoch] ordered by descending hit count.
     *
     * @param dayEpoch UTC midnight epoch in seconds (typically today).
     * @return Reactive list of daily list counters.
     */
    @Query("SELECT * FROM daily_list_hit WHERE day_epoch = :dayEpoch ORDER BY hit_count DESC")
    fun getHitsForDayFlow(dayEpoch: Long): Flow<List<DailyListHitEntity>>

    /**
     * Observes summed hit counts per list from [fromDayEpoch] inclusive through today.
     *
     * @param fromDayEpoch Inclusive start UTC midnight epoch in seconds.
     * @return Reactive list of per-list hit totals ordered highest-first.
     */
    @Query(
        """
        SELECT list_id AS listId, SUM(hit_count) AS hitCount
        FROM daily_list_hit
        WHERE day_epoch >= :fromDayEpoch
        GROUP BY list_id
        ORDER BY hitCount DESC
        """,
    )
    fun getWindowListHitsFlow(fromDayEpoch: Long): Flow<List<ListHitTotal>>

    /**
     * Deletes per-list hit rows strictly older than [cutoffDayEpoch].
     *
     * @param cutoffDayEpoch Earliest retained UTC midnight epoch in seconds.
     */
    @Query("DELETE FROM daily_list_hit WHERE day_epoch < :cutoffDayEpoch")
    suspend fun pruneOlderThan(cutoffDayEpoch: Long)

    /**
     * Deletes all per-list hit counter rows; used when the user clears local data.
     */
    @Query("DELETE FROM daily_list_hit")
    suspend fun clearAll()
}

/**
 * Aggregated hit count for one filter list over a time window.
 *
 * @property listId Catalog identifier or source label.
 * @property hitCount Total blocked queries attributed to [listId].
 */
data class ListHitTotal(
    val listId: String,
    val hitCount: Long,
)
