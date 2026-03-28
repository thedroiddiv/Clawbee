package com.thedroiddiv.clawbee.shared.domain.chat

data class ChatSessionModel(
    val id: String,
    val repoId: String,
    val branchName: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class ChatMessageModel(
    val id: String,
    val sessionId: String,
    val role: String, // "user" | "assistant"
    val content: String,
    val createdAt: Long,
    val attachedFileIds: List<String> = emptyList(),
)
