package com.unblocker.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

/**
 * Daily per-list block counter keyed by UTC day epoch and catalog/source identifier (WP-42 / F42).
 *
 * Counts only — no domain names are persisted in this table.
 *
 * @property dayEpoch UTC midnight epoch in seconds.
 * @property listId Matched catalog extension ID or source label (e.g. `easylist`, `bundled_rules`).
 * @property hitCount Cumulative blocked query count attributed to [listId] on [dayEpoch].
 */
@Entity(
    tableName = "daily_list_hit",
    primaryKeys = ["day_epoch", "list_id"],
)
data class DailyListHitEntity(
    @ColumnInfo(name = "day_epoch")
    val dayEpoch: Long,
    @ColumnInfo(name = "list_id")
    val listId: String,
    @ColumnInfo(name = "hit_count", defaultValue = "0")
    val hitCount: Long = 0L,
)
