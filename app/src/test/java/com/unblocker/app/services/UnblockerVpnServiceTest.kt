package com.unblocker.app.services

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Regression coverage for unblocker vpn service.
 */
class UnblockerVpnServiceTest {
    /**
     * Verifies that test should warn truth table.
     */
    @Test
    fun testShouldWarnTruthTable() {
        // active = true, serverName = non-null -> warn
        assertEquals(true, UnblockerVpnService.Companion.shouldWarn(true, "dns.google"))

        // active = true, serverName = null -> no warn (fallback mode)
        assertEquals(false, UnblockerVpnService.Companion.shouldWarn(true, null))

        // active = false, serverName = non-null -> warn (user has it set, but not actively used for resolution yet)
        assertEquals(true, UnblockerVpnService.Companion.shouldWarn(false, "dns.google"))

        // active = false, serverName = null -> no warn
        assertEquals(false, UnblockerVpnService.Companion.shouldWarn(false, null))
    }

    /**
     * Verifies that a slow-exiting previous run's finally cleanup cannot clobber a rebuilt active run.
     */
    @Test
    fun rebuildCleanupIdentityGuardPreventsOldRunFromClobberingNewRun() {
        val session = VpnSessionState()
        val coordinator = UnblockerVpnService.TunnelRunCoordinator(Any(), session)

        val firstRun = coordinator.beginRun(startId = 1)
        assertNotNull(firstRun)
        requireNotNull(firstRun)
        assertTrue(session.established(firstRun.owner))
        assertTrue(coordinator.hasRunningTunnel())

        var clearedRunningState = false
        val stopResult =
            coordinator.stopCurrentRun(publishStopped = false) {
                clearedRunningState = true
            }
        assertSame(firstRun, stopResult.previousRun)
        assertTrue(stopResult.shouldClearRunningState)
        assertTrue(clearedRunningState)
        assertFalse(firstRun.running.get())
        assertNull(coordinator.activeRun)
        assertEquals(ServiceStatus.STOPPING, session.status.value)

        // Simulate join timeout before firstRun's worker reaches finally, and rebuild starts secondRun.
        val secondRun = coordinator.beginRun(startId = 2)
        assertNotNull(secondRun)
        requireNotNull(secondRun)
        assertSame(secondRun, coordinator.activeRun)
        assertTrue(session.established(secondRun.owner))
        assertEquals(ServiceStatus.RUNNING, session.status.value)
        assertTrue(session.active.value)

        // Late finally cleanup from firstRun must be ignored for activeRun and session state.
        val staleCleanup = coordinator.cleanupLoopRun(firstRun)
        assertFalse(staleCleanup.isCurrentRun)
        assertFalse(staleCleanup.shouldFailSession)
        assertSame(secondRun, coordinator.activeRun)
        assertTrue(secondRun.running.get())
        assertEquals(ServiceStatus.RUNNING, session.status.value)
        assertTrue(session.active.value)

        // Clean teardown of secondRun works normally.
        coordinator.stopCurrentRun(publishStopped = true)
        secondRun.close()
        assertNull(coordinator.activeRun)
        assertEquals(ServiceStatus.STOPPED, session.status.value)
    }

    /**
     * Verifies that an unexpected loop failure on the active run clears activeRun and marks session failed.
     */
    @Test
    fun activeRunFailureCleanupClearsActiveRunAndFailsSession() {
        val session = VpnSessionState()
        val coordinator = UnblockerVpnService.TunnelRunCoordinator(Any(), session)

        val run = coordinator.beginRun(startId = 7)
        requireNotNull(run)
        assertTrue(session.established(run.owner))

        val cleanup = coordinator.cleanupLoopRun(run)
        assertTrue(cleanup.isCurrentRun)
        assertTrue(cleanup.shouldFailSession)
        assertNull(coordinator.activeRun)
        assertFalse(run.running.get())
        assertEquals(ServiceStatus.ERROR, session.status.value)
        assertFalse(session.active.value)
    }

    /**
     * Verifies that joinPreviousThread waits for exiting worker threads and bounds slow exits.
     */
    @Test
    fun joinPreviousThreadWaitsForExitAndBoundsTimeout() {
        val session = VpnSessionState()
        val coordinator = UnblockerVpnService.TunnelRunCoordinator(Any(), session)

        val quickFinished = CountDownLatch(1)
        val quickThread =
            Thread {
                quickFinished.countDown()
            }.apply { start() }
        assertTrue(quickFinished.await(2, TimeUnit.SECONDS))
        assertTrue(coordinator.joinPreviousThread(quickThread, timeoutMs = 1_500L))

        val releaseSlow = CountDownLatch(1)
        val slowStarted = CountDownLatch(1)
        val slowThread =
            Thread {
                slowStarted.countDown()
                try {
                    releaseSlow.await(5, TimeUnit.SECONDS)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                }
            }.apply { start() }
        try {
            assertTrue(slowStarted.await(2, TimeUnit.SECONDS))
            assertFalse(coordinator.joinPreviousThread(slowThread, timeoutMs = 50L))
        } finally {
            releaseSlow.countDown()
            slowThread.join(2_000L)
        }
    }
}
