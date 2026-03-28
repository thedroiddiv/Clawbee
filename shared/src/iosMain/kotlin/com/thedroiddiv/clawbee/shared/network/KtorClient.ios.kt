package com.thedroiddiv.clawbee.shared.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json

actual fun createKtorClient(): HttpClient = HttpClient(Darwin) {
    install(ContentNegotiation) { json(json = clawJson) }
    install(Auth)
    install(Logging) { level = LogLevel.INFO }
}
