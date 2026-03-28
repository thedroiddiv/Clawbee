package com.thedroiddiv.clawbee.shared.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class DesktopNetworkMonitor : NetworkMonitor {
    override val isOnline: Flow<Boolean> = MutableStateFlow(true)
}

actual fun createNetworkMonitor(): NetworkMonitor = DesktopNetworkMonitor()
