package com.thedroiddiv.clawbee.shared.domain.repo

import kotlinx.coroutines.flow.Flow

interface RepoRepository {
    fun getAllRepos(): Flow<List<RepoModel>>
    suspend fun getRepo(repoId: String): RepoModel?
    suspend fun previewRepo(url: String): Result<RepoPreview>
    suspend fun addRepo(url: String): Result<RepoModel>
    suspend fun deleteRepo(repoId: String)

    fun getBranchesForRepo(repoId: String): Flow<List<BranchModel>>
    suspend fun getBranch(repoId: String, branchName: String): BranchModel?
    suspend fun refreshBranchList(repoId: String): Result<List<BranchModel>>

    suspend fun indexBranch(
        repoId: String,
        branchName: String,
        onProgress: (indexed: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<Unit>

    /**
     * Fetches the latest branch HEAD from remote, updates local Branch record,
     * deletes stale RepoFile rows, and re-indexes. Preserves ChatSession/ChatMessage rows.
     */
    suspend fun forceReindex(
        repoId: String,
        branchName: String,
        onProgress: (indexed: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<Unit>

    fun getFilesForBranch(repoId: String, branchName: String): Flow<List<RepoFileModel>>
    fun searchFiles(repoId: String, branchName: String, query: String): Flow<List<RepoFileModel>>
    suspend fun getFileContent(repoId: String, branchName: String, filePath: String): Result<String>
}
