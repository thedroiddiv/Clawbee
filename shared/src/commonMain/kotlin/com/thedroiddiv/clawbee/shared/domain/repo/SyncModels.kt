package com.thedroiddiv.clawbee.shared.domain.repo

sealed class SyncCheckResult {
    data object UpToDate : SyncCheckResult()
    data class FastForwardAvailable(val remoteHeadSha: String) : SyncCheckResult()
    data class ForcePushDetected(val remoteHeadSha: String) : SyncCheckResult()
}

sealed class SyncResult {
    data object UpToDate : SyncResult()
    data object Synced : SyncResult()
    data class ForcePushDetected(
        val repoId: String,
        val branchName: String,
        val remoteHeadSha: String,
    ) : SyncResult()
    data class RateLimited(val retryAfterSeconds: Int) : SyncResult()
    data class Error(val message: String) : SyncResult()
}
