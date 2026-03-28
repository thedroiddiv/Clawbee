package com.thedroiddiv.clawbee.shared.data.github

import com.thedroiddiv.clawbee.shared.data.db.ETagDao
import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import kotlin.time.Clock

class GitHubApiException(val statusCode: Int, message: String) : Exception(message)
class GitHubRateLimitException(val retryAfterSeconds: Int) : Exception(
    "GitHub rate limit exceeded. Retry after $retryAfterSeconds seconds."
)

/**
 * Result of a conditional GET. [body] is null when server returned 304 Not Modified.
 */
data class ConditionalGetResult<T>(val body: T?, val newEtag: String?)

class GitHubApiClient(
    private val httpClient: HttpClient,
    private val authRepository: AuthRepository,
    private val eTagDao: ETagDao,
) {
    private val baseUrl = "https://api.github.com"

    private fun authHeader(): String? = authRepository.getGitHubPat()?.let { "token $it" }

    private fun checkRateLimit(response: HttpResponse) {
        if (response.status == HttpStatusCode.TooManyRequests ||
            response.status.value == 403
        ) {
            val retryAfter = response.headers["Retry-After"]?.toIntOrNull()
                ?: response.headers["X-RateLimit-Reset"]?.toLongOrNull()?.let {
                    ((it - Clock.System.now().toEpochMilliseconds() / 1000).coerceAtLeast(0)).toInt()
                } ?: 60
            throw GitHubRateLimitException(retryAfter)
        }
    }

    private suspend inline fun <reified T> get(path: String): T {
        val url = "$baseUrl$path"
        val response = httpClient.get(url) {
            authHeader()?.let { header("Authorization", it) }
            header("Accept", "application/vnd.github.v3+json")
        }
        checkRateLimit(response)
        return when (response.status) {
            HttpStatusCode.OK -> {
                response.headers["ETag"]?.let { eTagDao.upsertETag(url, it) }
                response.body()
            }
            HttpStatusCode.NotFound -> throw GitHubApiException(404, "Repository not found or not accessible.")
            HttpStatusCode.Unauthorized -> throw GitHubApiException(401, "Invalid or missing GitHub token.")
            HttpStatusCode.Forbidden -> throw GitHubApiException(403, "Access forbidden. Check token scopes.")
            else -> throw GitHubApiException(response.status.value, "GitHub API error: ${response.status.value}")
        }
    }

    private suspend inline fun <reified T> getConditional(path: String): ConditionalGetResult<T> {
        val url = "$baseUrl$path"
        val cachedETag = eTagDao.getETag(url)
        val response = httpClient.get(url) {
            authHeader()?.let { header("Authorization", it) }
            header("Accept", "application/vnd.github.v3+json")
            cachedETag?.let { header("If-None-Match", it) }
        }
        checkRateLimit(response)
        return when (response.status) {
            HttpStatusCode.OK -> {
                val newEtag = response.headers["ETag"]
                newEtag?.let { eTagDao.upsertETag(url, it) }
                ConditionalGetResult(response.body<T>(), newEtag)
            }
            HttpStatusCode.NotModified -> ConditionalGetResult(null, cachedETag)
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

    /**
     * Fetches the branch info using a conditional GET. Returns null if remote is unchanged (304).
     */
    suspend fun getBranchConditional(owner: String, repo: String, branch: String): GitHubBranchDto? =
        getConditional<GitHubBranchDto>("/repos/$owner/$repo/branches/$branch").body

    suspend fun getCommit(owner: String, repo: String, sha: String): GitHubCommitDto =
        get("/repos/$owner/$repo/commits/$sha")

    suspend fun getTree(owner: String, repo: String, sha: String): GitHubTreeResponseDto =
        get("/repos/$owner/$repo/git/trees/$sha?recursive=1")

    suspend fun getFileContent(owner: String, repo: String, path: String, ref: String): GitHubContentDto =
        get("/repos/$owner/$repo/contents/$path?ref=$ref")

    suspend fun compareCommits(owner: String, repo: String, base: String, head: String): GitHubCompareDto =
        get("/repos/$owner/$repo/compare/$base...$head")
}
