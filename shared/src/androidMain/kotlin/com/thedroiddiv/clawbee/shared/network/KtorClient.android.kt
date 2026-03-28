package com.thedroiddiv.clawbee.shared.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

actual fun createKtorClient(): HttpClient = HttpClient(OkHttp) {
    install(ContentNegotiation) {
        json(
            json = Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }
        )
    }
    install(Auth)
    install(Logging) { level = LogLevel.INFO }
}
