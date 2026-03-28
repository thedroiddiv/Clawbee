package com.thedroiddiv.clawbee.shared.data.github

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubRepoDto(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    val owner: GitHubOwnerDto,
    @SerialName("private") val isPrivate: Boolean,
    @SerialName("default_branch") val defaultBranch: String,
    val size: Int // in KB
)

@Serializable
data class GitHubOwnerDto(val login: String)

@Serializable
data class GitHubBranchDto(
    val name: String,
    val commit: GitHubRefCommitDto
)

@Serializable
data class GitHubRefCommitDto(val sha: String)

@Serializable
data class GitHubCommitDto(
    val sha: String,
    val commit: GitHubCommitDetailDto
)

@Serializable
data class GitHubCommitDetailDto(
    val author: GitHubCommitAuthorDto,
    val message: String
)

@Serializable
data class GitHubCommitAuthorDto(
    val name: String,
    val date: String
)

@Serializable
data class GitHubTreeResponseDto(
    val sha: String,
    val tree: List<GitHubTreeEntryDto>,
    val truncated: Boolean
)

@Serializable
data class GitHubTreeEntryDto(
    val path: String,
    val type: String, // "blob" | "tree"
    val sha: String,
    val size: Long? = null
)

@Serializable
data class GitHubContentDto(
    val name: String,
    val path: String,
    val sha: String,
    val size: Long,
    val type: String,
    val content: String? = null, // base64-encoded, null for dirs
    val encoding: String? = null
)

@Serializable
data class GitHubCompareDto(
    val status: String, // "ahead" | "behind" | "identical" | "diverged"
    @SerialName("ahead_by") val aheadBy: Int,
    @SerialName("behind_by") val behindBy: Int,
)
