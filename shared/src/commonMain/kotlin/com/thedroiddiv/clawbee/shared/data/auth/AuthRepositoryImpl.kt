package com.thedroiddiv.clawbee.shared.data.auth

import com.thedroiddiv.clawbee.shared.data.secure.SecureStorage
import com.thedroiddiv.clawbee.shared.domain.auth.AuthKeys
import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository

class AuthRepositoryImpl(private val storage: SecureStorage) : AuthRepository {

    override fun getClaudeApiKey(): String? = storage.getString(AuthKeys.CLAUDE_API_KEY)

    override fun saveClaudeApiKey(key: String) = storage.putString(AuthKeys.CLAUDE_API_KEY, key)

    override fun clearClaudeApiKey() = storage.remove(AuthKeys.CLAUDE_API_KEY)

    override fun getGitHubPat(): String? = storage.getString(AuthKeys.GITHUB_PAT)

    override fun saveGitHubPat(pat: String) = storage.putString(AuthKeys.GITHUB_PAT, pat)

    override fun clearGitHubPat() = storage.remove(AuthKeys.GITHUB_PAT)

    override fun clearAll() = storage.clear()
}
