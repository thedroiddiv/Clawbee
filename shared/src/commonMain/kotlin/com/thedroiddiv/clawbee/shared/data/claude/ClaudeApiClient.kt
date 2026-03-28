package com.thedroiddiv.clawbee.shared.data.claude

import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

class ClaudeApiException(val statusCode: Int, message: String) : Exception(message)

class ClaudeApiClient(
    private val httpClient: HttpClient,
    private val authRepository: AuthRepository,
) {
    private val baseUrl = "https://api.anthropic.com/v1"
    private val apiVersion = "2023-06-01"

    suspend fun sendMessage(request: ClaudeMessageRequest): ClaudeMessageResponse {
        val apiKey = authRepository.getClaudeApiKey()
            ?: throw ClaudeApiException(401, "Claude API key not configured. Please set it in Settings.")

        val response = httpClient.post("$baseUrl/messages") {
            header("x-api-key", apiKey)
            header("anthropic-version", apiVersion)
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        return when (response.status) {
            HttpStatusCode.OK -> response.body()
            HttpStatusCode.Unauthorized -> throw ClaudeApiException(401, "Invalid API key. Update it in Settings.")
            HttpStatusCode.TooManyRequests -> throw ClaudeApiException(429, "Rate limit reached. Please wait a moment and try again.")
            HttpStatusCode(529, "Overloaded") -> throw ClaudeApiException(529, "Claude is currently overloaded. Please try again shortly.")
            else -> {
                val errorBody = runCatching { response.body<ClaudeErrorResponse>() }.getOrNull()
                throw ClaudeApiException(
                    response.status.value,
                    errorBody?.error?.message ?: "Claude API error: ${response.status.value}"
                )
            }
        }
    }
}
