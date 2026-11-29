package com.unblocker.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Daily aggregate row for a single UTC day (WP-40 / F40).
 *
 * Counts are written from [QueryLogSink] in batches and pruned at 30-day retention.
 * Rows are keyed by [dayEpoch], the UTC midnight epoch-second for each day.
 *
 * @property dayEpoch UTC midnight epoch in seconds for the day this row represents.
 * @property total Total DNS query count observed on this day.
 * @property blocked Count of queries returned a block response on this day.
 * @property allowed Count of queries forwarded (not blocked) on this day.
 * @property failed Count of upstream resolution failures recorded on this day.
 */
@Entity(tableName = "daily_stat")
data class DailyStatEntity(
    @PrimaryKey
    @ColumnInfo(name = "day_epoch")
    val dayEpoch: Long,
    @ColumnInfo(name = "total", defaultValue = "0")
    val total: Long = 0L,
    @ColumnInfo(name = "blocked", defaultValue = "0")
    val blocked: Long = 0L,
    @ColumnInfo(name = "allowed", defaultValue = "0")
    val allowed: Long = 0L,
    @ColumnInfo(name = "failed", defaultValue = "0")
    val failed: Long = 0L,
)
