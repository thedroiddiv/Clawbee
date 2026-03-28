package com.thedroiddiv.clawbee.shared.domain.repo

data class RepoModel(
    val id: String,
    val owner: String,
    val name: String,
    val fullName: String,
    val isPrivate: Boolean,
    val defaultBranch: String,
    val addedAt: Long,
)

data class BranchModel(
    val repoId: String,
    val name: String,
    val headSha: String,
    val syncedAt: Long,
    val commitAuthor: String?,
    val commitTimestamp: String?,
    val commitMessage: String?,
) {
    val shortSha: String get() = headSha.take(7)
}

data class RepoFileModel(
    val id: String,
    val repoId: String,
    val branchName: String,
    val path: String,
    val name: String,
    val content: String?,
    val isDir: Boolean,
    val sizeBytes: Long?,
    val sha: String,
)

data class RepoPreview(
    val name: String,
    val fullName: String,
    val sizeKb: Int,
    val isPrivate: Boolean,
) {
    val isLarge: Boolean get() = sizeKb > LARGE_SIZE_THRESHOLD_KB

    companion object {
        const val LARGE_SIZE_THRESHOLD_KB = 512_000 // 500 MB
    }
}

sealed class IndexingState {
    data object Idle : IndexingState()
    data class InProgress(val indexed: Int, val total: Int) : IndexingState()
    data object Done : IndexingState()
    data class Error(val message: String) : IndexingState()
    data object TruncatedWarning : IndexingState()
}
