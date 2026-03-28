package com.thedroiddiv.clawbee.shared.data.auth

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpStatusCode

sealed class ValidationResult {
    data object Success : ValidationResult()
    data class Error(val message: String) : ValidationResult()
}

class CredentialValidator(private val httpClient: HttpClient) {

    suspend fun validateClaudeApiKey(apiKey: String): ValidationResult {
        return try {
            val response = httpClient.get("https://api.anthropic.com/v1/models") {
                header("x-api-key", apiKey)
                header("anthropic-version", "2023-06-01")
            }
            when (response.status) {
                HttpStatusCode.OK -> ValidationResult.Success
                HttpStatusCode.Unauthorized -> ValidationResult.Error("Invalid API key. Check your key and try again.")
                HttpStatusCode.Forbidden -> ValidationResult.Error("API key lacks required permissions.")
                else -> ValidationResult.Error("Unexpected response: ${response.status.value}")
            }
        } catch (e: Exception) {
            ValidationResult.Error("Network error: ${e.message ?: "Unknown error"}")
        }
    }

    suspend fun validateGitHubPat(pat: String): ValidationResult {
        return try {
            val response = httpClient.get("https://api.github.com/user") {
                header("Authorization", "token $pat")
                header("Accept", "application/vnd.github.v3+json")
            }
            when (response.status) {
                HttpStatusCode.OK -> ValidationResult.Success
                HttpStatusCode.Unauthorized -> ValidationResult.Error("Invalid token. Check your PAT and try again.")
                HttpStatusCode.Forbidden -> ValidationResult.Error("Token lacks required scopes (repo, read:user).")
                else -> ValidationResult.Error("Unexpected response: ${response.status.value}")
            }
        } catch (e: Exception) {
            ValidationResult.Error("Network error: ${e.message ?: "Unknown error"}")
        }
    }
}
