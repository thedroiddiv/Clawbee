package com.thedroiddiv.clawbee.shared.network

import kotlinx.serialization.json.Json

val clawJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}