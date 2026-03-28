package com.thedroiddiv.clawbee.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thedroiddiv.clawbee.shared.domain.chat.ChatMessageModel
import com.thedroiddiv.clawbee.shared.domain.chat.ChatRepository
import com.thedroiddiv.clawbee.shared.domain.chat.ChatSessionModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoRepository
import com.thedroiddiv.clawbee.shared.network.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val repoId: String,
    private val branchName: String,
    private val chatRepository: ChatRepository,
    private val repoRepository: RepoRepository,
    private val networkMonitor: NetworkMonitor,
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _session = MutableStateFlow<ChatSessionModel?>(null)
    val session: StateFlow<ChatSessionModel?> = _session.asStateFlow()

    private val _repo = MutableStateFlow<RepoModel?>(null)
    val repo: StateFlow<RepoModel?> = _repo.asStateFlow()

    val messages: StateFlow<List<ChatMessageModel>> = _session
        .flatMapLatest { session ->
            if (session != null) chatRepository.getMessagesForSession(session.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _attachedFiles = MutableStateFlow<List<RepoFileModel>>(emptyList())
    val attachedFiles: StateFlow<List<RepoFileModel>> = _attachedFiles.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _contextWarning = MutableStateFlow<String?>(null)
    val contextWarning: StateFlow<String?> = _contextWarning.asStateFlow()

    private val _mentionQuery = MutableStateFlow<String?>(null)

    val mentionSuggestions: StateFlow<List<RepoFileModel>> = _mentionQuery
        .flatMapLatest { query ->
            if (query.isNullOrBlank()) flowOf(emptyList())
            else repoRepository.searchFiles(repoId, branchName, query)
                .map { files -> files.filter { !it.isDir }.take(6) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _repo.value = repoRepository.getRepo(repoId)
            _session.value = chatRepository.getOrCreateSession(repoId, branchName)
        }
    }

    fun sendMessage(text: String) {
        val session = _session.value ?: return
        val repo = _repo.value ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            _isSending.value = true
            _error.value = null

            chatRepository.sendMessage(
                sessionId = session.id,
                userText = text,
                attachedFiles = _attachedFiles.value,
                repoContext = repo,
                branchName = branchName,
            ).onSuccess {
                _attachedFiles.value = emptyList() // clear after send
            }.onFailure { e ->
                _error.value = e.message ?: "Failed to send message."
            }

            _isSending.value = false
        }
    }

    fun attachFile(file: RepoFileModel) {
        if (_attachedFiles.value.none { it.id == file.id }) {
            _attachedFiles.value = _attachedFiles.value + file
        }
    }

    fun detachFile(fileId: String) {
        _attachedFiles.value = _attachedFiles.value.filter { it.id != fileId }
    }

    fun clearError() {
        _error.value = null
    }

    fun clearContextWarning() {
        _contextWarning.value = null
    }

    fun updateMentionQuery(query: String?) {
        _mentionQuery.value = query
    }
}
