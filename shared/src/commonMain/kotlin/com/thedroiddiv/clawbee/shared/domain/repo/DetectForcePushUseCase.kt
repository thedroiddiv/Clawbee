package com.thedroiddiv.clawbee.shared.domain.repo

import com.thedroiddiv.clawbee.shared.data.github.GitHubApiClient
import com.thedroiddiv.clawbee.shared.data.github.GitHubRateLimitException

class DetectForcePushUseCase(private val gitHubApiClient: GitHubApiClient) {

    /**
     * Compares the local branch HEAD SHA with the remote.
     * Uses the GitHub compare API to classify the relationship.
     */
    suspend operator fun invoke(
        owner: String,
        repoName: String,
        localSha: String,
        remoteSha: String,
    ): SyncCheckResult {
        if (localSha == remoteSha) return SyncCheckResult.UpToDate

        return try {
            val compare = gitHubApiClient.compareCommits(owner, repoName, localSha, remoteSha)
            when (compare.status) {
                "identical" -> SyncCheckResult.UpToDate
                "ahead" -> SyncCheckResult.FastForwardAvailable(remoteSha)
                else -> SyncCheckResult.ForcePushDetected(remoteSha) // "diverged" or "behind"
            }
        } catch (e: GitHubRateLimitException) {
            throw e // propagate rate limit up
        } catch (e: Exception) {
            // If compare fails (e.g., SHAs too far apart), treat as force push to be safe
            SyncCheckResult.ForcePushDetected(remoteSha)
        }
    }
}
