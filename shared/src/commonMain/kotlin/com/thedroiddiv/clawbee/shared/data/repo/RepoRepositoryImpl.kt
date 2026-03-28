package com.thedroiddiv.clawbee.shared.data.repo

import com.thedroiddiv.clawbee.shared.data.db.BranchDao
import com.thedroiddiv.clawbee.shared.util.decodeBase64Content
import com.thedroiddiv.clawbee.shared.data.db.FileDao
import com.thedroiddiv.clawbee.shared.data.db.RepoDao
import com.thedroiddiv.clawbee.shared.data.github.GitHubApiClient
import com.thedroiddiv.clawbee.shared.data.github.GitHubApiException
import com.thedroiddiv.clawbee.shared.domain.repo.BranchModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoPreview
import com.thedroiddiv.clawbee.shared.domain.repo.RepoRepository
import kotlinx.coroutines.flow.Flow


class RepoRepositoryImpl(
    private val gitHubApiClient: GitHubApiClient,
    private val repoDao: RepoDao,
    private val branchDao: BranchDao,
    private val fileDao: FileDao,
) : RepoRepository {

    override suspend fun previewRepo(url: String): Result<RepoPreview> = runCatching {
        val parsed = parseGitHubUrl(url)
            ?: throw IllegalArgumentException("Invalid GitHub URL. Expected: https://github.com/owner/repo")
        val dto = try {
            gitHubApiClient.getRepo(parsed.owner, parsed.repo)
        } catch (e: GitHubApiException) {
            throw Exception(e.message)
        }
        RepoPreview(
            name = dto.name,
            fullName = dto.fullName,
            sizeKb = dto.size,
            isPrivate = dto.isPrivate,
        )
    }

    override fun getAllRepos(): Flow<List<RepoModel>> = repoDao.selectAll()

    override suspend fun getRepo(repoId: String): RepoModel? = repoDao.selectById(repoId)

    override suspend fun addRepo(url: String): Result<RepoModel> = runCatching {
        val parsed = parseGitHubUrl(url)
            ?: throw IllegalArgumentException("Invalid GitHub URL. Expected: https://github.com/owner/repo")

        val repoDto = try {
            gitHubApiClient.getRepo(parsed.owner, parsed.repo)
        } catch (e: GitHubApiException) {
            throw Exception(e.message)
        }

        val repoId = repoDto.id.toString()
        val now = currentTimeMs()

        val repoModel = RepoModel(
            id = repoId,
            owner = repoDto.owner.login,
            name = repoDto.name,
            fullName = repoDto.fullName,
            isPrivate = repoDto.isPrivate,
            defaultBranch = repoDto.defaultBranch,
            addedAt = now,
        )
        repoDao.insert(repoModel)

        // Fetch branches and persist with commit info
        val branches = gitHubApiClient.getBranches(parsed.owner, parsed.repo)
        branches.forEach { branchDto ->
            val commitDto = runCatching {
                gitHubApiClient.getCommit(parsed.owner, parsed.repo, branchDto.commit.sha)
            }.getOrNull()

            branchDao.upsert(
                BranchModel(
                    repoId = repoId,
                    name = branchDto.name,
                    headSha = branchDto.commit.sha,
                    syncedAt = now,
                    commitAuthor = commitDto?.commit?.author?.name,
                    commitTimestamp = commitDto?.commit?.author?.date,
                    commitMessage = commitDto?.commit?.message?.lines()?.firstOrNull(),
                )
            )
        }

        // Index the default branch
        indexBranch(repoId, repoDto.defaultBranch)

        repoModel
    }

    override suspend fun deleteRepo(repoId: String) {
        fileDao.deleteForRepoBranch(repoId, "") // covered by cascade in practice
        branchDao.deleteForRepo(repoId)
        repoDao.delete(repoId)
    }

    override fun getBranchesForRepo(repoId: String): Flow<List<BranchModel>> =
        branchDao.selectForRepo(repoId)

    override suspend fun getBranch(repoId: String, branchName: String): BranchModel? =
        branchDao.selectOne(repoId, branchName)

    override suspend fun refreshBranchList(repoId: String): Result<List<BranchModel>> = runCatching {
        val repo = repoDao.selectById(repoId)
            ?: throw Exception("Repo not found")
        val now = currentTimeMs()
        val branches = gitHubApiClient.getBranches(repo.owner, repo.name)
        branches.map { branchDto ->
            val existing = branchDao.selectOne(repoId, branchDto.name)
            val commitDto = runCatching {
                gitHubApiClient.getCommit(repo.owner, repo.name, branchDto.commit.sha)
            }.getOrNull()

            val model = BranchModel(
                repoId = repoId,
                name = branchDto.name,
                headSha = branchDto.commit.sha,
                syncedAt = existing?.syncedAt ?: now,
                commitAuthor = commitDto?.commit?.author?.name ?: existing?.commitAuthor,
                commitTimestamp = commitDto?.commit?.author?.date ?: existing?.commitTimestamp,
                commitMessage = commitDto?.commit?.message?.lines()?.firstOrNull() ?: existing?.commitMessage,
            )
            branchDao.upsert(model)
            model
        }
    }

    override suspend fun indexBranch(
        repoId: String,
        branchName: String,
        onProgress: (Int, Int) -> Unit,
    ): Result<Unit> = runCatching {
        val repo = repoDao.selectById(repoId) ?: throw Exception("Repo not found")
        val branch = branchDao.selectOne(repoId, branchName)
            ?: throw Exception("Branch '$branchName' not found locally")

        val treeResponse = gitHubApiClient.getTree(repo.owner, repo.name, branch.headSha)

        val entries = treeResponse.tree
        val total = entries.size
        fileDao.deleteForRepoBranch(repoId, branchName)

        entries.forEachIndexed { index, entry ->
            val isDir = entry.type == "tree"
            if (!isDir && isBinaryPath(entry.path)) {
                onProgress(index + 1, total)
                return@forEachIndexed
            }
            val fileModel = RepoFileModel(
                id = "$repoId|$branchName|${entry.path}",
                repoId = repoId,
                branchName = branchName,
                path = entry.path,
                name = entry.path.substringAfterLast('/'),
                content = null, // fetched lazily
                isDir = isDir,
                sizeBytes = entry.size,
                sha = entry.sha,
            )
            fileDao.insert(fileModel)
            onProgress(index + 1, total)
        }

        // Update synced_at on branch
        branch.copy(syncedAt = currentTimeMs()).also { branchDao.upsert(it) }
    }

    override suspend fun forceReindex(
        repoId: String,
        branchName: String,
        onProgress: (Int, Int) -> Unit,
    ): Result<Unit> = runCatching {
        val repo = repoDao.selectById(repoId) ?: throw Exception("Repo not found")

        // Fetch fresh branch info from remote
        val branchDto = gitHubApiClient.getBranchConditional(repo.owner, repo.name, branchName)
        val now = currentTimeMs()

        if (branchDto != null) {
            // Remote returned new data — update branch record
            val commitDto = runCatching {
                gitHubApiClient.getCommit(repo.owner, repo.name, branchDto.commit.sha)
            }.getOrNull()

            branchDao.upsert(
                BranchModel(
                    repoId = repoId,
                    name = branchName,
                    headSha = branchDto.commit.sha,
                    syncedAt = now,
                    commitAuthor = commitDto?.commit?.author?.name,
                    commitTimestamp = commitDto?.commit?.author?.date,
                    commitMessage = commitDto?.commit?.message?.lines()?.firstOrNull(),
                )
            )
        }

        // Delete stale files and re-index (chat history is NOT touched)
        fileDao.deleteForRepoBranch(repoId, branchName)

        val branch = branchDao.selectOne(repoId, branchName)
            ?: throw Exception("Branch not found after update")
        val treeResponse = gitHubApiClient.getTree(repo.owner, repo.name, branch.headSha)
        val entries = treeResponse.tree
        val total = entries.size

        entries.forEachIndexed { index, entry ->
            val isDir = entry.type == "tree"
            if (!isDir && isBinaryPath(entry.path)) {
                onProgress(index + 1, total)
                return@forEachIndexed
            }
            fileDao.insert(
                RepoFileModel(
                    id = "$repoId|$branchName|${entry.path}",
                    repoId = repoId,
                    branchName = branchName,
                    path = entry.path,
                    name = entry.path.substringAfterLast('/'),
                    content = null,
                    isDir = isDir,
                    sizeBytes = entry.size,
                    sha = entry.sha,
                )
            )
            onProgress(index + 1, total)
        }

        branchDao.upsert(branch.copy(syncedAt = currentTimeMs()))
    }

    override fun getFilesForBranch(repoId: String, branchName: String): Flow<List<RepoFileModel>> =
        fileDao.selectForRepoBranch(repoId, branchName)

    override fun searchFiles(repoId: String, branchName: String, query: String): Flow<List<RepoFileModel>> =
        fileDao.search(repoId, branchName, query)

    override suspend fun getFileContent(repoId: String, branchName: String, filePath: String): Result<String> = runCatching {
        val repo = repoDao.selectById(repoId) ?: throw Exception("Repo not found")

        // Check cache first
        val fileId = "$repoId|$branchName|$filePath"
        val cached = fileDao.selectById(fileId)
        if (cached?.content != null) return@runCatching cached.content

        // Fetch from GitHub
        val contentDto = gitHubApiClient.getFileContent(repo.owner, repo.name, filePath, branchName)
        val rawContent = contentDto.content ?: throw Exception("No content returned for $filePath")
        val decoded = decodeBase64Content(rawContent)

        // Cache in DB
        if (cached != null) {
            fileDao.updateContent(fileId, decoded)
        }

        decoded
    }
}

expect fun currentTimeMs(): Long
