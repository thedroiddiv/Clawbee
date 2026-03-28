package com.thedroiddiv.clawbee.shared.domain.repo

import com.thedroiddiv.clawbee.shared.data.github.GitHubApiClient
import com.thedroiddiv.clawbee.shared.data.github.GitHubRateLimitException

class SyncBranchUseCase(
    private val repoRepository: RepoRepository,
    private val gitHubApiClient: GitHubApiClient,
    private val detectForcePush: DetectForcePushUseCase,
) {

    suspend operator fun invoke(
        repoId: String,
        branchName: String,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): SyncResult {
        return try {
            val repo = repoRepository.getRepo(repoId)
                ?: return SyncResult.Error("Repository not found.")
            val localBranch = repoRepository.getBranch(repoId, branchName)
                ?: return SyncResult.Error("Branch '$branchName' not found locally.")

            // Fetch remote HEAD with conditional GET
            val remoteBranch = gitHubApiClient.getBranchConditional(repo.owner, repo.name, branchName)

            if (remoteBranch == null) {
                // 304 Not Modified — already up to date
                return SyncResult.UpToDate
            }

            val remoteHeadSha = remoteBranch.commit.sha

            when (detectForcePush(repo.owner, repo.name, localBranch.headSha, remoteHeadSha)) {
                is SyncCheckResult.UpToDate -> SyncResult.UpToDate

                is SyncCheckResult.FastForwardAvailable -> {
                    repoRepository.forceReindex(repoId, branchName, onProgress)
                        .fold(
                            onSuccess = { SyncResult.Synced },
                            onFailure = { SyncResult.Error(it.message ?: "Sync failed.") }
                        )
                }

                is SyncCheckResult.ForcePushDetected -> SyncResult.ForcePushDetected(
                    repoId = repoId,
                    branchName = branchName,
                    remoteHeadSha = remoteHeadSha,
                )
            }
        } catch (e: GitHubRateLimitException) {
            SyncResult.RateLimited(e.retryAfterSeconds)
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Sync failed.")
        }
    }
}
