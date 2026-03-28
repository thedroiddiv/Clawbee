package com.thedroiddiv.clawbee.shared.data.db

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thedroiddiv.clawbee.shared.db.ClawbeeDatabase
import com.thedroiddiv.clawbee.shared.domain.repo.BranchModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BranchDao(private val db: ClawbeeDatabase) {

    fun selectForRepo(repoId: String): Flow<List<BranchModel>> =
        db.branchQueries.selectBranchesForRepo(repoId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toModel() } }

    fun selectOne(repoId: String, name: String): BranchModel? =
        db.branchQueries.selectBranch(repoId, name).executeAsOneOrNull()?.toModel()

    fun upsert(model: BranchModel) {
        db.branchQueries.upsertBranch(
            repo_id = model.repoId,
            name = model.name,
            head_sha = model.headSha,
            synced_at = model.syncedAt,
            commit_author = model.commitAuthor,
            commit_timestamp = model.commitTimestamp,
            commit_message = model.commitMessage,
        )
    }

    fun deleteForRepo(repoId: String) {
        db.branchQueries.deleteBranchesForRepo(repoId)
    }

    private fun com.thedroiddiv.clawbee.shared.db.Branch.toModel() = BranchModel(
        repoId = repo_id,
        name = name,
        headSha = head_sha,
        syncedAt = synced_at,
        commitAuthor = commit_author,
        commitTimestamp = commit_timestamp,
        commitMessage = commit_message,
    )
}
