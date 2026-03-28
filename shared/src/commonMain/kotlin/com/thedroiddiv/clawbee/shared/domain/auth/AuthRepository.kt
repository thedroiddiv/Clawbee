package com.thedroiddiv.clawbee.shared.domain.auth

interface AuthRepository {
    fun getClaudeApiKey(): String?
    fun saveClaudeApiKey(key: String)
    fun clearClaudeApiKey()

    fun getGitHubPat(): String?
    fun saveGitHubPat(pat: String)
    fun clearGitHubPat()

    fun isClaudeAuthenticated(): Boolean = getClaudeApiKey() != null
    fun isGitHubAuthenticated(): Boolean = getGitHubPat() != null

    fun getAutoRefreshInterval(): AutoRefreshInterval
    fun setAutoRefreshInterval(interval: AutoRefreshInterval)

    fun clearAll()
}
