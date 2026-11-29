package com.unblocker.data.db.migration

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

/**
 * Regression coverage for unblocker migrations.
 */
class UnblockerMigrationsTest {
    /**
     * Verifies that test migration1 to2 executes expected schema ddl.
     */
    @Test
    fun testMigration1To2ExecutesExpectedSchemaDdl() {
        assertEquals(1, UnblockerMigrations.MIGRATION_1_2.startVersion)
        assertEquals(2, UnblockerMigrations.MIGRATION_1_2.endVersion)

        val executedSql = mutableListOf<String>()
        val db =
            Proxy.newProxyInstance(
                SupportSQLiteDatabase::class.java.classLoader,
                arrayOf(SupportSQLiteDatabase::class.java),
            ) { _, method, args ->
                if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                    executedSql.add(args[0] as String)
                }
                null
            } as SupportSQLiteDatabase

        UnblockerMigrations.MIGRATION_1_2.migrate(db)

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `domain_stats`") })
        assertTrue(executedSql.any { it.contains("CREATE INDEX IF NOT EXISTS `index_domain_stats_last_seen`") })
        assertTrue(executedSql.any { it.contains("CREATE INDEX IF NOT EXISTS `index_domain_stats_call_count`") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `domain_events`") })
        assertTrue(executedSql.any { it.contains("CREATE INDEX IF NOT EXISTS `index_domain_events_domain_ts`") })
        assertTrue(executedSql.any { it.contains("CREATE INDEX IF NOT EXISTS `index_domain_events_ts`") })
    }

    /**
     * Verifies that migration 2 to 3 creates the readable user_rule table and action index non-destructively.
     */
    @Test
    fun testMigration2To3ExecutesExpectedSchemaDdl() {
        assertEquals(2, UnblockerMigrations.MIGRATION_2_3.startVersion)
        assertEquals(3, UnblockerMigrations.MIGRATION_2_3.endVersion)

        val executedSql = mutableListOf<String>()
        val db =
            Proxy.newProxyInstance(
                SupportSQLiteDatabase::class.java.classLoader,
                arrayOf(SupportSQLiteDatabase::class.java),
            ) { _, method, args ->
                if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                    executedSql.add(args[0] as String)
                }
                null
            } as SupportSQLiteDatabase

        UnblockerMigrations.MIGRATION_2_3.migrate(db)

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `user_rule`") })
        assertTrue(executedSql.any { it.contains("CREATE INDEX IF NOT EXISTS `index_user_rule_action_updated_at`") })
        assertTrue(executedSql.none { it.contains("DROP TABLE", ignoreCase = true) })
    }

    /**
     * Verifies that migration 3 to 4 adds WP-21 explainer and upstream failure columns non-destructively.
     */
    @Test
    fun testMigration3To4AddsExplainerAndFailColumns() {
        assertEquals(3, UnblockerMigrations.MIGRATION_3_4.startVersion)
        assertEquals(4, UnblockerMigrations.MIGRATION_3_4.endVersion)

        val executedSql = mutableListOf<String>()
        val db =
            Proxy.newProxyInstance(
                SupportSQLiteDatabase::class.java.classLoader,
                arrayOf(SupportSQLiteDatabase::class.java),
            ) { _, method, args ->
                if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                    executedSql.add(args[0] as String)
                }
                null
            } as SupportSQLiteDatabase

        UnblockerMigrations.MIGRATION_3_4.migrate(db)

        assertTrue(executedSql.any { it.contains("ADD COLUMN `last_outcome`") })
        assertTrue(executedSql.any { it.contains("ADD COLUMN `last_rule`") })
        assertTrue(executedSql.any { it.contains("ADD COLUMN `last_source`") })
        assertTrue(executedSql.any { it.contains("ADD COLUMN `fail_count`") })
        assertTrue(executedSql.any { it.contains("ADD COLUMN `last_network_type`") })
        assertTrue(executedSql.none { it.contains("DROP TABLE", ignoreCase = true) })
    }

    /**
     * Verifies that migration 4 to 5 creates the daily_stat table non-destructively (WP-40 / F40).
     */
    @Test
    fun testMigration4To5CreatesDailyStatTable() {
        assertEquals(4, UnblockerMigrations.MIGRATION_4_5.startVersion)
        assertEquals(5, UnblockerMigrations.MIGRATION_4_5.endVersion)

        val executedSql = mutableListOf<String>()
        val db =
            Proxy.newProxyInstance(
                SupportSQLiteDatabase::class.java.classLoader,
                arrayOf(SupportSQLiteDatabase::class.java),
            ) { _, method, args ->
                if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                    executedSql.add(args[0] as String)
                }
                null
            } as SupportSQLiteDatabase

        UnblockerMigrations.MIGRATION_4_5.migrate(db)

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `daily_stat`") })
        assertTrue(executedSql.any { it.contains("`day_epoch`") })
        assertTrue(executedSql.any { it.contains("`total`") })
        assertTrue(executedSql.any { it.contains("`blocked`") })
        assertTrue(executedSql.any { it.contains("`allowed`") })
        assertTrue(executedSql.any { it.contains("`failed`") })
        assertTrue(executedSql.none { it.contains("DROP TABLE", ignoreCase = true) })
    }

    /**
     * Verifies that migration 5 to 6 creates the daily_list_hit table non-destructively (WP-42 / F42).
     */
    @Test
    fun testMigration5To6CreatesDailyListHitTable() {
        assertEquals(5, UnblockerMigrations.MIGRATION_5_6.startVersion)
        assertEquals(6, UnblockerMigrations.MIGRATION_5_6.endVersion)

        val executedSql = mutableListOf<String>()
        val db =
            Proxy.newProxyInstance(
                SupportSQLiteDatabase::class.java.classLoader,
                arrayOf(SupportSQLiteDatabase::class.java),
            ) { _, method, args ->
                if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                    executedSql.add(args[0] as String)
                }
                null
            } as SupportSQLiteDatabase

        UnblockerMigrations.MIGRATION_5_6.migrate(db)

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `daily_list_hit`") })
        assertTrue(executedSql.any { it.contains("`day_epoch`") })
        assertTrue(executedSql.any { it.contains("`list_id`") })
        assertTrue(executedSql.any { it.contains("`hit_count`") })
        assertTrue(executedSql.none { it.contains("DROP TABLE", ignoreCase = true) })
    }
}
