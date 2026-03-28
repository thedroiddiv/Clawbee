package com.thedroiddiv.clawbee.shared.data.repo

data class ParsedGitHubUrl(val owner: String, val repo: String)

fun parseGitHubUrl(url: String): ParsedGitHubUrl? {
    // Accept: https://github.com/owner/repo or https://github.com/owner/repo.git
    val cleaned = url.trim().trimEnd('/')
    val regex = Regex("https?://github\\.com/([^/]+)/([^/\\.]+)(\\.git)?$")
    val match = regex.find(cleaned) ?: return null
    return ParsedGitHubUrl(
        owner = match.groupValues[1],
        repo = match.groupValues[2]
    )
}
