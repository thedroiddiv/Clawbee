package com.thedroiddiv.clawbee.shared.data.chat

import com.thedroiddiv.clawbee.shared.data.claude.ClaudeMessageDto
import com.thedroiddiv.clawbee.shared.domain.chat.ChatMessageModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel

private const val CHARS_PER_TOKEN = 4
private const val MAX_CONTEXT_TOKENS = 180_000          // conservative limit
private const val RESPONSE_RESERVE_TOKENS = 8_096
private const val AVAILABLE_TOKENS = MAX_CONTEXT_TOKENS - RESPONSE_RESERVE_TOKENS
private const val AVAILABLE_CHARS = AVAILABLE_TOKENS * CHARS_PER_TOKEN
private const val WARNING_THRESHOLD_CHARS = (AVAILABLE_CHARS * 0.80).toInt()
private const val MAX_PER_FILE_CHARS = 50_000            // truncate individual files above this
private const val MAX_HISTORY_MESSAGES = 20              // cap conversation history

data class BuiltContext(
    val systemPrompt: String,
    val messages: List<ClaudeMessageDto>,
    val contextWarning: String?,
)

class ContextBuilder {

    fun build(
        userText: String,
        attachedFiles: List<Pair<RepoFileModel, String>>, // model + content
        history: List<ChatMessageModel>,
        repoContext: RepoModel,
        branchName: String,
    ): BuiltContext {
        val systemPrompt = buildSystemPrompt(repoContext, branchName)

        // Build file attachment block
        val fileBlock = if (attachedFiles.isNotEmpty()) buildFileBlock(attachedFiles) else ""
        val userContent = if (fileBlock.isNotEmpty()) "$userText\n\n$fileBlock" else userText

        // Build history messages (capped)
        val recentHistory = history.takeLast(MAX_HISTORY_MESSAGES)
        val historyMessages = recentHistory.map {
            ClaudeMessageDto(role = it.role, content = it.content)
        }

        val currentMessage = ClaudeMessageDto(role = "user", content = userContent)
        val allMessages = historyMessages + currentMessage

        // Calculate total chars
        val totalChars = systemPrompt.length + allMessages.sumOf { it.content.length }
        val warning = when {
            totalChars > AVAILABLE_CHARS ->
                "Context is very large (${totalChars / 1000}k chars). Some history may be trimmed."
            totalChars > WARNING_THRESHOLD_CHARS ->
                "Context is approaching the limit (${totalChars / 1000}k / ${AVAILABLE_CHARS / 1000}k chars)."
            else -> null
        }

        return BuiltContext(systemPrompt, allMessages, warning)
    }

    private fun buildSystemPrompt(repo: RepoModel, branch: String): String = """
        You are an expert software developer helping analyze and explain the "${repo.fullName}" codebase.
        Current branch: $branch
        Repository: ${if (repo.isPrivate) "private" else "public"}

        Answer questions clearly and concisely. When referencing code, always specify the file path.
        Format code examples using markdown code blocks with the appropriate language identifier.
        If you are shown file contents in the user's message, analyze them in context of the full repository.
    """.trimIndent()

    private fun buildFileBlock(files: List<Pair<RepoFileModel, String>>): String {
        val sb = StringBuilder("<attached_files>\n")
        files.forEach { (fileModel, content) ->
            val truncated = if (content.length > MAX_PER_FILE_CHARS) {
                content.take(MAX_PER_FILE_CHARS) + "\n\n[... file truncated at $MAX_PER_FILE_CHARS chars ...]"
            } else {
                content
            }
            sb.append("<file path=\"${fileModel.path}\">\n")
            sb.append(truncated)
            sb.append("\n</file>\n")
        }
        sb.append("</attached_files>")
        return sb.toString()
    }
}
