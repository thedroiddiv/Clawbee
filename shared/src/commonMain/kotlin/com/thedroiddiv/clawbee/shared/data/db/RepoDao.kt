package com.thedroiddiv.clawbee.shared.data.db

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thedroiddiv.clawbee.shared.db.ClawbeeDatabase
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

class RepoDao(private val db: ClawbeeDatabase) {

    fun selectAll(): Flow<List<RepoModel>> =
        db.repoQueries.selectAllRepos()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toModel() } }

    fun selectById(id: String): RepoModel? =
        db.repoQueries.selectRepoById(id).executeAsOneOrNull()?.toModel()

    fun insert(model: RepoModel) {
        db.repoQueries.insertRepo(
            id = model.id,
            owner = model.owner,
            name = model.name,
            full_name = model.fullName,
            is_private = if (model.isPrivate) 1L else 0L,
            default_branch = model.defaultBranch,
            added_at = model.addedAt,
        )
    }

    fun delete(id: String) {
        db.repoQueries.deleteRepo(id)
    }

    private fun com.thedroiddiv.clawbee.shared.db.Repo.toModel() = RepoModel(
        id = id,
        owner = owner,
        name = name,
        fullName = full_name,
        isPrivate = is_private != 0L,
        defaultBranch = default_branch,
        addedAt = added_at,
    )
}
