package com.thedroiddiv.clawbee.shared.domain.chat

import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun getOrCreateSession(repoId: String, branchName: String): ChatSessionModel
    fun getSessionsForRepo(repoId: String): Flow<List<ChatSessionModel>>
    fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageModel>>
    suspend fun sendMessage(
        sessionId: String,
        userText: String,
        attachedFiles: List<RepoFileModel>,
        repoContext: RepoModel,
        branchName: String,
    ): Result<ChatMessageModel>
}
