package com.unblocker.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.unblocker.data.db.converter.DateConverters
import com.unblocker.data.db.dao.BlockRuleDao
import com.unblocker.data.db.dao.DailyListHitDao
import com.unblocker.data.db.dao.DailyStatDao
import com.unblocker.data.db.dao.DnsLogDao
import com.unblocker.data.db.dao.DomainLogDao
import com.unblocker.data.db.dao.UserRuleDao
import com.unblocker.data.db.dao.WhitelistDao
import com.unblocker.data.db.entity.BlockRuleEntity
import com.unblocker.data.db.entity.DailyListHitEntity
import com.unblocker.data.db.entity.DailyStatEntity
import com.unblocker.data.db.entity.DnsLogEntity
import com.unblocker.data.db.entity.DomainEventEntity
import com.unblocker.data.db.entity.DomainStatEntity
import com.unblocker.data.db.entity.UserRuleEntity
import com.unblocker.data.db.entity.WhitelistEntity

/**
 * Room schema version 6 for library rules, legacy DNS logs, readable domain statistics,
 * user exceptions, daily traffic aggregates, and daily per-list hit counters.
 */
@Database(
    entities = [
        DnsLogEntity::class,
        BlockRuleEntity::class,
        WhitelistEntity::class,
        DomainStatEntity::class,
        DomainEventEntity::class,
        UserRuleEntity::class,
        DailyStatEntity::class,
        DailyListHitEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
@TypeConverters(DateConverters::class)
abstract class UnblockerDatabase : RoomDatabase() {
    /**
     * Accesses legacy DNS logs.
     *
     * @return DAO owned by this database instance.
     */
    abstract fun dnsLogDao(): DnsLogDao

    /**
     * Accesses domain aggregates and events.
     *
     * @return DAO owned by this database instance.
     */
    abstract fun domainLogDao(): DomainLogDao

    /**
     * Accesses block rules.
     *
     * @return DAO owned by this database instance.
     */
    abstract fun blockRuleDao(): BlockRuleDao

    /**
     * Accesses readable allow entries.
     *
     * @return DAO owned by this database instance.
     */
    abstract fun whitelistDao(): WhitelistDao

    /**
     * Accesses readable user exceptions (WP-20 / D2).
     *
     * @return DAO owned by this database instance.
     */
    abstract fun userRuleDao(): UserRuleDao

    /**
     * Accesses daily traffic aggregate rows (WP-40 / F40).
     *
     * @return DAO owned by this database instance.
     */
    abstract fun dailyStatDao(): DailyStatDao

    /**
     * Accesses daily per-list hit counters (WP-42 / F42).
     *
     * @return DAO attached to this database instance.
     */
    abstract fun dailyListHitDao(): DailyListHitDao

    /**
     * Stable database file identifier.
     */
    companion object {
        /**
         * Default database filename used by the library Hilt provider.
         */
        const val DATABASE_NAME = "unblocker_v2.db"
    }
}
