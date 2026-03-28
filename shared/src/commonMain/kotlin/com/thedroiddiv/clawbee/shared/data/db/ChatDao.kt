package com.thedroiddiv.clawbee.shared.data.db

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thedroiddiv.clawbee.shared.db.ClawbeeDatabase
import com.thedroiddiv.clawbee.shared.domain.chat.ChatMessageModel
import com.thedroiddiv.clawbee.shared.domain.chat.ChatSessionModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatDao(private val db: ClawbeeDatabase) {

    fun getSessionsForRepo(repoId: String): Flow<List<ChatSessionModel>> =
        db.chatQueries.selectSessionsForRepo(repoId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toSessionModel() } }

    fun getSession(sessionId: String): ChatSessionModel? =
        db.chatQueries.selectSessionById(sessionId).executeAsOneOrNull()?.toSessionModel()

    fun insertSession(session: ChatSessionModel) {
        db.chatQueries.insertChatSession(
            id = session.id,
            repo_id = session.repoId,
            branch_name = session.branchName,
            created_at = session.createdAt,
            updated_at = session.updatedAt,
        )
    }

    fun updateSessionUpdatedAt(sessionId: String, updatedAt: Long) {
        db.chatQueries.updateSessionUpdatedAt(updatedAt, sessionId)
    }

    fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageModel>> =
        db.chatQueries.selectMessagesForSession(sessionId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { msg ->
                    val attachments = db.chatQueries
                        .selectAttachmentsForMessage(msg.id)
                        .executeAsList()
                    msg.toMessageModel(attachments)
                }
            }

    fun insertMessage(message: ChatMessageModel) {
        db.chatQueries.insertChatMessage(
            id = message.id,
            session_id = message.sessionId,
            role = message.role,
            content = message.content,
            created_at = message.createdAt,
        )
        message.attachedFileIds.forEach { fileId ->
            db.chatQueries.insertMessageAttachment(message.id, fileId)
        }
    }

    private fun com.thedroiddiv.clawbee.shared.db.ChatSession.toSessionModel() = ChatSessionModel(
        id = id,
        repoId = repo_id,
        branchName = branch_name,
        createdAt = created_at,
        updatedAt = updated_at,
    )

    private fun com.thedroiddiv.clawbee.shared.db.ChatMessage.toMessageModel(
        attachments: List<String>,
    ) = ChatMessageModel(
        id = id,
        sessionId = session_id,
        role = role,
        content = content,
        createdAt = created_at,
        attachedFileIds = attachments,
    )
}
