package com.thedroiddiv.clawbee.shared.network

import io.ktor.client.HttpClient

expect fun createKtorClient(): HttpClient
