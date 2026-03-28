package com.thedroiddiv.clawbee.shared.data.chat

import com.thedroiddiv.clawbee.shared.data.claude.ClaudeApiClient
import com.thedroiddiv.clawbee.shared.data.claude.ClaudeMessageRequest
import com.thedroiddiv.clawbee.shared.data.db.ChatDao
import com.thedroiddiv.clawbee.shared.data.repo.currentTimeMs
import com.thedroiddiv.clawbee.shared.domain.chat.ChatMessageModel
import com.thedroiddiv.clawbee.shared.domain.chat.ChatRepository
import com.thedroiddiv.clawbee.shared.domain.chat.ChatSessionModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ChatRepositoryImpl(
    private val claudeApiClient: ClaudeApiClient,
    private val chatDao: ChatDao,
    private val repoRepository: RepoRepository,
    private val contextBuilder: ContextBuilder,
) : ChatRepository {

    override suspend fun getOrCreateSession(repoId: String, branchName: String): ChatSessionModel {
        val existing = chatDao.getSessionsForRepo(repoId).first()
            .firstOrNull { it.branchName == branchName }
        if (existing != null) return existing

        val now = currentTimeMs()
        val session = ChatSessionModel(
            id = generateId(),
            repoId = repoId,
            branchName = branchName,
            createdAt = now,
            updatedAt = now,
        )
        chatDao.insertSession(session)
        return session
    }

    override fun getSessionsForRepo(repoId: String): Flow<List<ChatSessionModel>> =
        chatDao.getSessionsForRepo(repoId)

    override fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageModel>> =
        chatDao.getMessagesForSession(sessionId)

    override suspend fun sendMessage(
        sessionId: String,
        userText: String,
        attachedFiles: List<RepoFileModel>,
        repoContext: RepoModel,
        branchName: String,
    ): Result<ChatMessageModel> = runCatching {
        val now = currentTimeMs()

        // Fetch content for each attached file
        val filesWithContent = attachedFiles.mapNotNull { file ->
            repoRepository.getFileContent(repoContext.id, branchName, file.path)
                .getOrNull()
                ?.let { content -> file to content }
        }

        // Load conversation history
        val history = chatDao.getMessagesForSession(sessionId).first()

        // Build context
        val context = contextBuilder.build(
            userText = userText,
            attachedFiles = filesWithContent,
            history = history,
            repoContext = repoContext,
            branchName = branchName,
        )

        // Persist user message first
        val userMessage = ChatMessageModel(
            id = generateId(),
            sessionId = sessionId,
            role = "user",
            content = userText, // store clean text, not the file-augmented version
            createdAt = now,
            attachedFileIds = attachedFiles.map { "${ repoContext.id}|$branchName|${it.path}" },
        )
        chatDao.insertMessage(userMessage)

        // Send to Claude
        val response = claudeApiClient.sendMessage(
            ClaudeMessageRequest(
                system = context.systemPrompt,
                messages = context.messages,
            )
        )

        val assistantContent = response.content.firstOrNull()?.text
            ?: throw Exception("Empty response from Claude.")

        // Persist assistant message
        val assistantMessage = ChatMessageModel(
            id = generateId(),
            sessionId = sessionId,
            role = "assistant",
            content = assistantContent,
            createdAt = currentTimeMs(),
        )
        chatDao.insertMessage(assistantMessage)
        chatDao.updateSessionUpdatedAt(sessionId, currentTimeMs())

        assistantMessage
    }
}
