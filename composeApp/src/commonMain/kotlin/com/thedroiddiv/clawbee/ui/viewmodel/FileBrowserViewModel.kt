package com.thedroiddiv.clawbee.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thedroiddiv.clawbee.shared.domain.repo.FileTreeNode
import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoRepository
import com.thedroiddiv.clawbee.shared.domain.repo.buildFileTree
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class FileBrowserViewModel(
    private val repoId: String,
    private val branchName: String,
    private val repoRepository: RepoRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _expandedPaths = MutableStateFlow<Set<String>>(emptySet())
    val expandedPaths: StateFlow<Set<String>> = _expandedPaths.asStateFlow()

    private val _selectedFiles = MutableStateFlow<Set<RepoFileModel>>(emptySet())
    val selectedFiles: StateFlow<Set<RepoFileModel>> = _selectedFiles.asStateFlow()

    // Flat file list — either all files or search results
    private val flatFiles: StateFlow<List<RepoFileModel>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repoRepository.getFilesForBranch(repoId, branchName)
            } else {
                repoRepository.searchFiles(repoId, branchName, query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Built tree — only shown when not searching
    val fileTree: StateFlow<List<FileTreeNode>> = combine(flatFiles, _searchQuery) { files, query ->
        if (query.isBlank()) buildFileTree(files) else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Flat search results — shown when searching
    val searchResults: StateFlow<List<RepoFileModel>> = combine(flatFiles, _searchQuery) { files, query ->
        if (query.isNotBlank()) files.filter { !it.isDir } else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun toggleExpand(path: String) {
        val current = _expandedPaths.value
        _expandedPaths.value = if (path in current) current - path else current + path
    }

    fun toggleSelectFile(file: RepoFileModel) {
        val current = _selectedFiles.value
        _selectedFiles.value = if (current.any { it.id == file.id }) {
            current.filter { it.id != file.id }.toSet()
        } else {
            current + file
        }
    }

    fun clearSelection() {
        _selectedFiles.value = emptySet()
    }

    fun isExpanded(path: String): Boolean = path in _expandedPaths.value
}
