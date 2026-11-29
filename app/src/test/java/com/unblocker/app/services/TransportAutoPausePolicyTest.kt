package com.unblocker.app.services

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for [TransportTopologyTracker] and [TransportAutoPausePolicy] across Wi-Fi/cellular
 * handoffs, simultaneous multi-network transitions, and auto-pause preferences (WP-43 / F43).
 */
class TransportAutoPausePolicyTest {
    @Test
    fun trackerHandlesWifiCellularFlapsAndMultipleSimultaneousNetworks() {
        val tracker = TransportTopologyTracker<String>()

        // Initial cellular active
        tracker.onUsableNetworkUpdated("cell-1", NetworkTransportKind.CELLULAR, isActiveNetwork = true)
        assertEquals(NetworkTransportKind.CELLULAR, tracker.effectiveTransport())

        // Wi-Fi comes up simultaneously, not primary active yet -> active cellular remains effective
        tracker.onUsableNetworkUpdated("wifi-1", NetworkTransportKind.WIFI, isActiveNetwork = false)
        assertEquals(NetworkTransportKind.CELLULAR, tracker.effectiveTransport())

        // Wi-Fi becomes active
        tracker.onUsableNetworkUpdated("wifi-1", NetworkTransportKind.WIFI, isActiveNetwork = true)
        assertEquals(NetworkTransportKind.WIFI, tracker.effectiveTransport())

        // Wi-Fi lost with cellular still tracked -> falls back to cellular
        tracker.onNetworkLost("wifi-1", newActiveKey = "cell-1")
        assertEquals(NetworkTransportKind.CELLULAR, tracker.effectiveTransport())

        // Cellular lost -> no usable network
        tracker.onNetworkLost("cell-1", newActiveKey = null)
        assertNull(tracker.effectiveTransport())
    }

    @Test
    fun policyClassifiesAndEvaluatesPauseFlagsWithoutLocationPermission() {
        assertEquals(NetworkTransportKind.WIFI, TransportAutoPausePolicy.classify(hasWifi = true, hasCellular = true))
        assertEquals(NetworkTransportKind.CELLULAR, TransportAutoPausePolicy.classify(hasWifi = false, hasCellular = true))
        assertEquals(NetworkTransportKind.OTHER, TransportAutoPausePolicy.classify(hasWifi = false, hasCellular = false))

        assertEquals(
            NetworkTransportKind.WIFI,
            TransportAutoPausePolicy.activePausedTransport(
                effectiveTransport = NetworkTransportKind.WIFI,
                pauseOnWifi = true,
                pauseOnCellular = false,
            ),
        )
        assertNull(
            TransportAutoPausePolicy.activePausedTransport(
                effectiveTransport = NetworkTransportKind.WIFI,
                pauseOnWifi = false,
                pauseOnCellular = true,
            ),
        )
        assertEquals(
            NetworkTransportKind.CELLULAR,
            TransportAutoPausePolicy.activePausedTransport(
                effectiveTransport = NetworkTransportKind.CELLULAR,
                pauseOnWifi = false,
                pauseOnCellular = true,
            ),
        )
        assertNull(
            TransportAutoPausePolicy.activePausedTransport(
                effectiveTransport = NetworkTransportKind.OTHER,
                pauseOnWifi = true,
                pauseOnCellular = true,
            ),
        )
    }
}
