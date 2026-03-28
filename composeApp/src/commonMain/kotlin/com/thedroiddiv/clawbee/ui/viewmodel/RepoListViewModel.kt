package com.thedroiddiv.clawbee.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import com.thedroiddiv.clawbee.shared.domain.auth.AutoRefreshInterval
import com.thedroiddiv.clawbee.shared.domain.repo.BranchModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoPreview
import com.thedroiddiv.clawbee.shared.domain.repo.RepoRepository
import com.thedroiddiv.clawbee.shared.domain.repo.SyncBranchUseCase
import com.thedroiddiv.clawbee.shared.domain.repo.SyncResult
import com.thedroiddiv.clawbee.shared.network.NetworkMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RepoUiItem(
    val repo: RepoModel,
    val branches: List<BranchModel> = emptyList(),
    val selectedBranch: BranchModel? = null,
    val isIndexing: Boolean = false,
    val indexProgress: Pair<Int, Int>? = null,
    val error: String? = null,
)

sealed class AddRepoState {
    data object Idle : AddRepoState()
    data object Loading : AddRepoState()
    data class LargeRepoWarning(val preview: RepoPreview, val url: String) : AddRepoState()
    data class Success(val repoName: String) : AddRepoState()
    data class Error(val message: String) : AddRepoState()
}

data class ForcePushAlert(
    val repoId: String,
    val branchName: String,
    val remoteHeadSha: String,
)

class RepoListViewModel(
    private val repoRepository: RepoRepository,
    private val syncBranchUseCase: SyncBranchUseCase,
    private val networkMonitor: NetworkMonitor,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val repos: StateFlow<List<RepoModel>> = repoRepository.getAllRepos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _branchesMap = MutableStateFlow<Map<String, List<BranchModel>>>(emptyMap())
    val branchesMap: StateFlow<Map<String, List<BranchModel>>> = _branchesMap.asStateFlow()

    private val _selectedBranchMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val selectedBranchMap: StateFlow<Map<String, String>> = _selectedBranchMap.asStateFlow()

    private val _indexingMap = MutableStateFlow<Map<String, Pair<Int, Int>?>>(emptyMap())
    val indexingMap: StateFlow<Map<String, Pair<Int, Int>?>> = _indexingMap.asStateFlow()

    private val _addRepoState = MutableStateFlow<AddRepoState>(AddRepoState.Idle)
    val addRepoState: StateFlow<AddRepoState> = _addRepoState.asStateFlow()

    private val _errorMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val errorMap: StateFlow<Map<String, String>> = _errorMap.asStateFlow()

    private val _forcePushAlert = MutableStateFlow<ForcePushAlert?>(null)
    val forcePushAlert: StateFlow<ForcePushAlert?> = _forcePushAlert.asStateFlow()

    private val _rateLimitMessage = MutableStateFlow<String?>(null)
    val rateLimitMessage: StateFlow<String?> = _rateLimitMessage.asStateFlow()

    private val _autoRefreshInterval = MutableStateFlow(authRepository.getAutoRefreshInterval())
    val autoRefreshInterval: StateFlow<AutoRefreshInterval> = _autoRefreshInterval.asStateFlow()

    private val autoRefreshJob: Job

    init {
        // Polling loop reads the interval each iteration so Settings changes are picked up
        autoRefreshJob = viewModelScope.launch {
            while (true) {
                val interval = authRepository.getAutoRefreshInterval()
                _autoRefreshInterval.value = interval
                val delayMs = interval.delayMs ?: 60_000L // re-check every minute when disabled
                delay(delayMs)
                if (interval.delayMs != null && isOnline.value) {
                    repos.value.forEach { repo ->
                        val branchName = _selectedBranchMap.value[repo.id] ?: repo.defaultBranch
                        syncBranch(repo.id, branchName)
                    }
                }
            }
        }
    }

    fun setAutoRefreshInterval(interval: AutoRefreshInterval) {
        authRepository.setAutoRefreshInterval(interval)
        _autoRefreshInterval.value = interval
    }

    fun loadBranchesFor(repoId: String) {
        viewModelScope.launch {
            repoRepository.getBranchesForRepo(repoId).collect { branches ->
                _branchesMap.value = _branchesMap.value + (repoId to branches)
                if (_selectedBranchMap.value[repoId] == null && branches.isNotEmpty()) {
                    val defaultBranch = repoRepository.getRepo(repoId)?.defaultBranch
                    val toSelect = branches.firstOrNull { it.name == defaultBranch } ?: branches.first()
                    _selectedBranchMap.value = _selectedBranchMap.value + (repoId to toSelect.name)
                }
            }
        }
    }

    fun selectBranch(repoId: String, branchName: String) {
        _selectedBranchMap.value = _selectedBranchMap.value + (repoId to branchName)
        viewModelScope.launch {
            val branch = repoRepository.getBranch(repoId, branchName)
            if (branch != null && branch.syncedAt == 0L) {
                indexBranch(repoId, branchName)
            }
        }
    }

    fun addRepo(url: String) {
        _addRepoState.value = AddRepoState.Loading
        viewModelScope.launch {
            repoRepository.previewRepo(url)
                .onSuccess { preview ->
                    if (preview.isLarge) {
                        _addRepoState.value = AddRepoState.LargeRepoWarning(preview, url)
                    } else {
                        performAddRepo(url)
                    }
                }
                .onFailure { e ->
                    _addRepoState.value = AddRepoState.Error(e.message ?: "Failed to add repository.")
                }
        }
    }

    fun confirmAddLargeRepo() {
        val state = _addRepoState.value as? AddRepoState.LargeRepoWarning ?: return
        viewModelScope.launch { performAddRepo(state.url) }
    }

    private suspend fun performAddRepo(url: String) {
        _addRepoState.value = AddRepoState.Loading
        repoRepository.addRepo(url)
            .onSuccess { repo ->
                _addRepoState.value = AddRepoState.Success(repo.name)
                loadBranchesFor(repo.id)
            }
            .onFailure { e ->
                _addRepoState.value = AddRepoState.Error(e.message ?: "Failed to add repository.")
            }
    }

    fun deleteRepo(repoId: String) {
        viewModelScope.launch {
            repoRepository.deleteRepo(repoId)
            _branchesMap.value = _branchesMap.value - repoId
            _selectedBranchMap.value = _selectedBranchMap.value - repoId
            _indexingMap.value = _indexingMap.value - repoId
        }
    }

    fun syncBranch(repoId: String, branchName: String) {
        viewModelScope.launch {
            _indexingMap.value = _indexingMap.value + (repoId to (0 to 0))
            when (val result = syncBranchUseCase(repoId, branchName) { indexed, total ->
                _indexingMap.value = _indexingMap.value + (repoId to (indexed to total))
            }) {
                is SyncResult.UpToDate -> {
                    _indexingMap.value = _indexingMap.value - repoId
                }
                is SyncResult.Synced -> {
                    _indexingMap.value = _indexingMap.value - repoId
                }
                is SyncResult.ForcePushDetected -> {
                    _indexingMap.value = _indexingMap.value - repoId
                    _forcePushAlert.value = ForcePushAlert(result.repoId, result.branchName, result.remoteHeadSha)
                }
                is SyncResult.RateLimited -> {
                    _indexingMap.value = _indexingMap.value - repoId
                    _rateLimitMessage.value = "GitHub rate limit exceeded. Retry in ${result.retryAfterSeconds}s."
                }
                is SyncResult.Error -> {
                    _indexingMap.value = _indexingMap.value - repoId
                    _errorMap.value = _errorMap.value + (repoId to result.message)
                }
            }
        }
    }

    fun confirmForceSync() {
        val alert = _forcePushAlert.value ?: return
        _forcePushAlert.value = null
        viewModelScope.launch {
            _indexingMap.value = _indexingMap.value + (alert.repoId to (0 to 0))
            repoRepository.forceReindex(alert.repoId, alert.branchName) { indexed, total ->
                _indexingMap.value = _indexingMap.value + (alert.repoId to (indexed to total))
            }
                .onSuccess { _indexingMap.value = _indexingMap.value - alert.repoId }
                .onFailure { e ->
                    _indexingMap.value = _indexingMap.value - alert.repoId
                    _errorMap.value = _errorMap.value + (alert.repoId to (e.message ?: "Force sync failed"))
                }
        }
    }

    fun dismissForcePushAlert() {
        _forcePushAlert.value = null
    }

    fun indexBranch(repoId: String, branchName: String) {
        viewModelScope.launch {
            _indexingMap.value = _indexingMap.value + (repoId to (0 to 0))
            repoRepository.indexBranch(repoId, branchName) { indexed, total ->
                _indexingMap.value = _indexingMap.value + (repoId to (indexed to total))
            }
                .onSuccess { _indexingMap.value = _indexingMap.value - repoId }
                .onFailure { e ->
                    _indexingMap.value = _indexingMap.value - repoId
                    _errorMap.value = _errorMap.value + (repoId to (e.message ?: "Indexing failed"))
                }
        }
    }

    fun resetAddRepoState() {
        _addRepoState.value = AddRepoState.Idle
    }

    fun clearError(repoId: String) {
        _errorMap.value = _errorMap.value - repoId
    }

    fun clearRateLimitMessage() {
        _rateLimitMessage.value = null
    }
}
