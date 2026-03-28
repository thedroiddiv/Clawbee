package com.thedroiddiv.clawbee.shared.network

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    val isOnline: Flow<Boolean>
}

expect fun createNetworkMonitor(): NetworkMonitor
