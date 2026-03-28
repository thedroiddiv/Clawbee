package com.thedroiddiv.clawbee.shared.data.db

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.thedroiddiv.clawbee.shared.db.ClawbeeDatabase
import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FileDao(private val db: ClawbeeDatabase) {

    fun selectForRepoBranch(repoId: String, branchName: String): Flow<List<RepoFileModel>> =
        db.repoFileQueries.selectFilesForRepoBranch(repoId, branchName)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toModel() } }

    fun search(repoId: String, branchName: String, query: String): Flow<List<RepoFileModel>> {
        val pattern = "%$query%"
        return db.repoFileQueries.searchFiles(repoId, branchName, pattern, pattern)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toModel() } }
    }

    fun insert(model: RepoFileModel) {
        db.repoFileQueries.insertRepoFile(
            id = model.id,
            repo_id = model.repoId,
            branch_name = model.branchName,
            path = model.path,
            name = model.name,
            content = model.content,
            is_dir = if (model.isDir) 1L else 0L,
            size_bytes = model.sizeBytes,
            sha = model.sha,
        )
    }

    fun deleteForRepoBranch(repoId: String, branchName: String) {
        db.repoFileQueries.deleteFilesForRepoBranch(repoId, branchName)
    }

    fun selectById(id: String): RepoFileModel? =
        db.repoFileQueries.selectFileById(id).executeAsOneOrNull()?.toModel()

    fun updateContent(id: String, content: String) {
        // Use SQLDelight to update only the content field
        // Since there's no update query, use insert-or-replace with existing data
        val existing = selectById(id) ?: return
        insert(existing.copy(content = content))
    }

    private fun com.thedroiddiv.clawbee.shared.db.RepoFile.toModel() = RepoFileModel(
        id = id,
        repoId = repo_id,
        branchName = branch_name,
        path = path,
        name = name,
        content = content,
        isDir = is_dir != 0L,
        sizeBytes = size_bytes,
        sha = sha,
    )
}
