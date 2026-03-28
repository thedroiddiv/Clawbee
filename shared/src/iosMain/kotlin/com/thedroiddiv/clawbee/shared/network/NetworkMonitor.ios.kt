package com.thedroiddiv.clawbee.shared.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

// TODO: Replace with NWPathMonitor (Network.framework) for production use.
class IosNetworkMonitor : NetworkMonitor {
    override val isOnline: Flow<Boolean> = MutableStateFlow(true)
}

actual fun createNetworkMonitor(): NetworkMonitor = IosNetworkMonitor()
