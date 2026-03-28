package com.thedroiddiv.clawbee.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thedroiddiv.clawbee.shared.domain.repo.BranchModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoRepository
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
    val indexProgress: Pair<Int, Int>? = null, // indexed to total
    val error: String? = null,
)

sealed class AddRepoState {
    data object Idle : AddRepoState()
    data object Loading : AddRepoState()
    data class Success(val repoName: String) : AddRepoState()
    data class Error(val message: String) : AddRepoState()
}

class RepoListViewModel(
    private val repoRepository: RepoRepository,
) : ViewModel() {

    val repos: StateFlow<List<RepoModel>> = repoRepository.getAllRepos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _branchesMap = MutableStateFlow<Map<String, List<BranchModel>>>(emptyMap())
    val branchesMap: StateFlow<Map<String, List<BranchModel>>> = _branchesMap.asStateFlow()

    private val _selectedBranchMap = MutableStateFlow<Map<String, String>>(emptyMap()) // repoId -> branchName
    val selectedBranchMap: StateFlow<Map<String, String>> = _selectedBranchMap.asStateFlow()

    private val _indexingMap = MutableStateFlow<Map<String, Pair<Int, Int>?>>(emptyMap()) // repoId -> progress or null if done
    val indexingMap: StateFlow<Map<String, Pair<Int, Int>?>> = _indexingMap.asStateFlow()

    private val _addRepoState = MutableStateFlow<AddRepoState>(AddRepoState.Idle)
    val addRepoState: StateFlow<AddRepoState> = _addRepoState.asStateFlow()

    private val _errorMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val errorMap: StateFlow<Map<String, String>> = _errorMap.asStateFlow()

    fun loadBranchesFor(repoId: String) {
        viewModelScope.launch {
            repoRepository.getBranchesForRepo(repoId).collect { branches ->
                _branchesMap.value = _branchesMap.value + (repoId to branches)
                // Set default selected branch if not set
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
        // Re-index if not yet indexed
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
            repoRepository.addRepo(url)
                .onSuccess { repo ->
                    _addRepoState.value = AddRepoState.Success(repo.name)
                    loadBranchesFor(repo.id)
                }
                .onFailure { e ->
                    _addRepoState.value = AddRepoState.Error(e.message ?: "Failed to add repository.")
                }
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
}
