package com.thedroiddiv.clawbee.shared.data.github

import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpStatusCode

class GitHubApiException(val statusCode: Int, message: String) : Exception(message)

class GitHubApiClient(
    private val httpClient: HttpClient,
    private val authRepository: AuthRepository,
) {
    private val baseUrl = "https://api.github.com"

    private fun authHeader(): String? = authRepository.getGitHubPat()?.let { "token $it" }

    private suspend inline fun <reified T> get(path: String): T {
        val response = httpClient.get("$baseUrl$path") {
            authHeader()?.let { header("Authorization", it) }
            header("Accept", "application/vnd.github.v3+json")
        }
        return when (response.status) {
            HttpStatusCode.OK -> response.body()
            HttpStatusCode.NotFound -> throw GitHubApiException(404, "Repository not found or not accessible.")
            HttpStatusCode.Unauthorized -> throw GitHubApiException(401, "Invalid or missing GitHub token.")
            HttpStatusCode.Forbidden -> throw GitHubApiException(403, "Access forbidden. Check token scopes.")
            else -> throw GitHubApiException(response.status.value, "GitHub API error: ${response.status.value}")
        }
    }

    suspend fun getRepo(owner: String, repo: String): GitHubRepoDto =
        get("/repos/$owner/$repo")

    suspend fun getBranches(owner: String, repo: String): List<GitHubBranchDto> =
        get("/repos/$owner/$repo/branches?per_page=100")

    suspend fun getCommit(owner: String, repo: String, sha: String): GitHubCommitDto =
        get("/repos/$owner/$repo/commits/$sha")

    suspend fun getTree(owner: String, repo: String, sha: String): GitHubTreeResponseDto =
        get("/repos/$owner/$repo/git/trees/$sha?recursive=1")

    suspend fun getFileContent(owner: String, repo: String, path: String, ref: String): GitHubContentDto =
        get("/repos/$owner/$repo/contents/$path?ref=$ref")
}
