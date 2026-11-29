package com.unblocker.app.services

/**
 * Underlying OS network transport categories observed without location permission (WP-43 / F43).
 */
enum class NetworkTransportKind {
    WIFI,
    CELLULAR,
    OTHER,
}

/**
 * Pure Kotlin state machine tracking usable non-VPN networks and resolving the effective
 * transport across Wi-Fi/cellular flaps and simultaneous connections (WP-43 / F43).
 */
class TransportTopologyTracker<K> {
    private val networks = LinkedHashMap<K, NetworkTransportKind>()
    private var activeKey: K? = null

    /**
     * Records or updates a usable underlying network [key] with its [kind].
     */
    @Synchronized
    fun onUsableNetworkUpdated(
        key: K,
        kind: NetworkTransportKind,
        isActiveNetwork: Boolean,
    ) {
        networks[key] = kind
        if (isActiveNetwork) {
            activeKey = key
        }
    }

    /**
     * Removes a network when it loses internet usability or disconnects, optionally updating [newActiveKey].
     */
    @Synchronized
    fun onNetworkLost(
        key: K,
        newActiveKey: K? = null,
    ) {
        networks.remove(key)
        if (activeKey == key || newActiveKey != null) {
            activeKey = newActiveKey
        }
    }

    /**
     * Resolves the effective network transport, preferring the currently active network if usable,
     * and otherwise prioritizing Wi-Fi over cellular when multiple networks remain available.
     */
    @Synchronized
    fun effectiveTransport(): NetworkTransportKind? {
        val active = activeKey?.let { networks[it] }
        if (active != null) return active
        if (NetworkTransportKind.WIFI in networks.values) return NetworkTransportKind.WIFI
        if (NetworkTransportKind.CELLULAR in networks.values) return NetworkTransportKind.CELLULAR
        return networks.values.firstOrNull()
    }

    /** Clears all tracked networks on VPN teardown. */
    @Synchronized
    fun clear() {
        networks.clear()
        activeKey = null
    }
}

/**
 * Pure policy resolving transport classification and auto-pause status (WP-43 / F43).
 */
object TransportAutoPausePolicy {
    /**
     * Maps raw Android capability flags into a coarse [NetworkTransportKind] without location access.
     */
    fun classify(
        hasWifi: Boolean,
        hasCellular: Boolean,
    ): NetworkTransportKind =
        when {
            hasWifi -> NetworkTransportKind.WIFI
            hasCellular -> NetworkTransportKind.CELLULAR
            else -> NetworkTransportKind.OTHER
        }

    /**
     * Returns the transport causing auto-pause, or null when normal filtering applies.
     */
    fun activePausedTransport(
        effectiveTransport: NetworkTransportKind?,
        pauseOnWifi: Boolean,
        pauseOnCellular: Boolean,
    ): NetworkTransportKind? =
        when (effectiveTransport) {
            NetworkTransportKind.WIFI -> if (pauseOnWifi) NetworkTransportKind.WIFI else null
            NetworkTransportKind.CELLULAR -> if (pauseOnCellular) NetworkTransportKind.CELLULAR else null
            NetworkTransportKind.OTHER, null -> null
        }
}
