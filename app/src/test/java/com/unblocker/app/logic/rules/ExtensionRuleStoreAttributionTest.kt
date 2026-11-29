package com.unblocker.app.logic.rules

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Tests per-list source attribution in [ExtensionRuleStore], verifying the documented
 * first-match attribution policy when multiple lists contain overlapping rules (WP-42 / F42).
 */
class ExtensionRuleStoreAttributionTest {
    @After
    fun tearDown() {
        ExtensionRuleStore.clearForTesting()
    }

    @Test
    fun firstMatchAttributionWinsWhenListsOverlapAndResolvesCatalogId() {
        val builder = ExtensionRuleStore.Builder()
        builder.registerSource(1, "hagezi_multi_pro")
        builder.registerSource(2, "easylist")

        builder.addLine("||ads.example.com^", sourceId = 1)
        builder.addLine("||ads.example.com^", sourceId = 2)
        builder.addLine("||tracker.example.org^", sourceId = 2)
        builder.addLine("@@||ok.example.org^", sourceId = 2)

        ExtensionRuleStore.applyBuilder(builder)

        val firstOverlap = ExtensionRuleStore.matchRule("sub.ads.example.com")
        assertNotNull(firstOverlap)
        assertEquals(RuleAction.BLOCK, firstOverlap!!.action)
        assertEquals(1, firstOverlap.sourceId)
        assertEquals("hagezi_multi_pro", ExtensionRuleStore.resolveCatalogId(firstOverlap.sourceId))

        val secondUnique = ExtensionRuleStore.matchRule("metrics.tracker.example.org")
        assertNotNull(secondUnique)
        assertEquals(2, secondUnique!!.sourceId)
        assertEquals("easylist", ExtensionRuleStore.resolveCatalogId(secondUnique.sourceId))

        val allowRule = ExtensionRuleStore.matchRule("ok.example.org")
        assertNotNull(allowRule)
        assertEquals(RuleAction.ALLOW, allowRule!!.action)
        assertEquals(2, allowRule.sourceId)
        assertEquals("easylist", ExtensionRuleStore.resolveCatalogId(allowRule.sourceId))
    }
}
