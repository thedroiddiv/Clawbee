package com.thedroiddiv.clawbee.shared.data.claude

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClaudeMessageRequest(
    val model: String = "claude-sonnet-4-6",
    @SerialName("max_tokens") val maxTokens: Int = 8096,
    val system: String,
    val messages: List<ClaudeMessageDto>,
)

@Serializable
data class ClaudeMessageDto(
    val role: String, // "user" | "assistant"
    val content: String,
)

@Serializable
data class ClaudeMessageResponse(
    val id: String,
    val type: String,
    val role: String,
    val content: List<ClaudeContentBlock>,
    val model: String,
    @SerialName("stop_reason") val stopReason: String?,
    val usage: ClaudeUsage,
)

@Serializable
data class ClaudeContentBlock(
    val type: String, // "text"
    val text: String,
)

@Serializable
data class ClaudeUsage(
    @SerialName("input_tokens") val inputTokens: Int,
    @SerialName("output_tokens") val outputTokens: Int,
)

@Serializable
data class ClaudeErrorResponse(
    val type: String,
    val error: ClaudeErrorDetail,
)

@Serializable
data class ClaudeErrorDetail(
    val type: String,
    val message: String,
)
